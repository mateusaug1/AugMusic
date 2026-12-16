package com.augustos.augmusic

import android.app.Application
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Dono do estado do app. A leitura do MediaStore acontece em Dispatchers.IO.
 * rawTracks = tudo que o MediaStore devolveu; tracks = rawTracks já filtrado por Whitelist/Blacklist.
 * Trocar o modo/pastas só refaz o filtro em memória (sem nova varredura).
 */
internal class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val store = UserData(application)

    var settings by mutableStateOf(store.loadSettings())
        private set
    var rawTracks by mutableStateOf<List<AudioTrack>>(emptyList())
        private set
    var tracks by mutableStateOf<List<AudioTrack>>(emptyList())
        private set
    var isLoading by mutableStateOf(false)
        private set
    var hasLoadedOnce by mutableStateOf(false)
        private set
    var favorites by mutableStateOf(store.loadFavorites())
        private set
    var playlists by mutableStateOf(store.loadPlaylists())
        private set
    var sortBy by mutableStateOf(store.sortBy)
        private set
    var sortDescending by mutableStateOf(store.sortDescending)
        private set
    var lyricsVersion by mutableIntStateOf(0)
        private set
    var profilePhoto by mutableStateOf(store.profilePhoto)
        private set

    // ---- histórico de reprodução (V22)
    private val playStore = PlayStore(application)
    var playEvents by mutableStateOf<List<PlayEvent>>(emptyList())
        private set

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { playStore.load() }
            // junta o que já foi registrado enquanto o arquivo carregava
            playEvents = loaded + playEvents
        }
    }

    fun recordPlay(track: AudioTrack, listenedMs: Long) {
        val e = PlayEvent(
            ts = System.currentTimeMillis(), id = track.id, listenedMs = listenedMs,
            title = track.title, artist = track.artist, album = track.album,
            genre = track.genre?.toString().orEmpty()
        )
        playEvents = playEvents + e
        viewModelScope.launch(Dispatchers.IO) { playStore.append(e) }
    }

    // ---- modo online (V55)
    private val onlineStore = OnlineStore(application)
    var onlineMode by mutableStateOf(onlineStore.online)
        private set
    var onlineProvider by mutableStateOf(onlineStore.provider)
        private set
    var spotifyClientId by mutableStateOf(onlineStore.spotifyClientId)
        private set
    var youtubeKey by mutableStateOf(onlineStore.youtubeKey)
        private set
    var spotifyUser by mutableStateOf(onlineStore.spotifyName)
        private set
    var spotifyConnected by mutableStateOf(!onlineStore.spotifyRefresh.isNullOrBlank())
        private set
    var onlineMessage by mutableStateOf<String?>(null)

    /** Chaves embutidas no build (BuildConfig) têm prioridade; senão vale a digitada pelo usuário. */
    val ytKey: String get() = BuildConfig.YOUTUBE_API_KEY.ifBlank { youtubeKey }
    val spClientId: String get() = BuildConfig.SPOTIFY_CLIENT_ID.ifBlank { spotifyClientId }
    val keysEmbedded: Boolean get() = BuildConfig.YOUTUBE_API_KEY.isNotBlank() && BuildConfig.SPOTIFY_CLIENT_ID.isNotBlank()

    // ---- favoritas online
    private val onlineFavStore = OnlineFavorites(application)
    var onlineFavs by mutableStateOf<List<OnlineTrack>>(emptyList())
        private set
    fun isOnlineFav(t: OnlineTrack) = onlineFavs.any { it.key == t.key }
    fun toggleOnlineFav(t: OnlineTrack) {
        val next = if (isOnlineFav(t)) onlineFavs.filterNot { it.key == t.key } else listOf(t) + onlineFavs
        onlineFavs = next
        viewModelScope.launch(Dispatchers.IO) { onlineFavStore.save(next) }
    }
    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { onlineFavStore.load() }
            if (onlineFavs.isEmpty()) onlineFavs = loaded
        }
    }

    // ---- player online: YouTube (dentro do app, pelo player oficial incorporado) e Spotify (controle remoto)
    var ytQueue by mutableStateOf<List<OnlineTrack>>(emptyList())
        private set
    var ytIndex by mutableIntStateOf(0)
        private set
    val ytOpen: Boolean get() = ytQueue.isNotEmpty()
    var spotifyNow by mutableStateOf<SpotifyNow?>(null)
        private set
    var spotifyLast by mutableStateOf<OnlineTrack?>(null)
        private set

    fun playOnline(context: android.content.Context, queue: List<OnlineTrack>, index: Int) {
        val t = queue.getOrNull(index) ?: return
        if (t.provider == "youtube") {
            ytQueue = queue.filter { it.provider == "youtube" }
            ytIndex = ytQueue.indexOfFirst { it.id == t.id }.coerceAtLeast(0)
        } else {
            val uris = queue.drop(index).filter { it.provider == "spotify" }.take(30).map { it.appUri }
            spotifyLast = t
            viewModelScope.launch {
                val token = spotifyToken()
                if (token == null) { onlineMessage = "Entre no Spotify novamente."; return@launch }
                var r = SpotifyPlayer.play(token, uris)
                if (r.isFailure && r.exceptionOrNull()?.message?.contains("Nenhum aparelho") == true) {
                    // acorda o app do Spotify e tenta de novo
                    runCatching {
                        context.startActivity(
                            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("spotify:"))
                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    kotlinx.coroutines.delay(2500)
                    r = SpotifyPlayer.play(token, uris)
                }
                r.onFailure { onlineMessage = it.message }
                refreshSpotifyState()
            }
        }
    }

    fun clearOnlineFavs() {
        onlineFavs = emptyList()
        viewModelScope.launch(Dispatchers.IO) { onlineFavStore.save(emptyList()) }
    }

    fun ytStep(delta: Int) {
        if (ytQueue.isEmpty()) return
        ytIndex = (ytIndex + delta).coerceIn(0, ytQueue.lastIndex)
    }
    fun ytSelect(i: Int) { if (i in ytQueue.indices) ytIndex = i }
    fun closeYt() { ytQueue = emptyList(); ytIndex = 0 }

    fun refreshSpotifyState() {
        viewModelScope.launch {
            val token = spotifyToken() ?: return@launch
            spotifyNow = SpotifyPlayer.state(token)
        }
    }

    fun spotifyControl(action: String) {
        viewModelScope.launch {
            val token = spotifyToken() ?: return@launch
            val playing = spotifyNow?.playing == true
            val r = when (action) {
                "toggle" -> if (playing) SpotifyPlayer.pause(token) else SpotifyPlayer.resume(token)
                "next" -> SpotifyPlayer.next(token)
                else -> SpotifyPlayer.previous(token)
            }
            r.onFailure { onlineMessage = it.message }
            kotlinx.coroutines.delay(700)
            spotifyNow = SpotifyPlayer.state(token)
        }
    }

    fun updateOnlineMode(on: Boolean) { onlineStore.online = on; onlineMode = on }
    fun updateOnlineProvider(p: String) { onlineStore.provider = p; onlineProvider = p }
    fun saveSpotifyClientId(id: String) { onlineStore.spotifyClientId = id; spotifyClientId = onlineStore.spotifyClientId }
    fun saveYoutubeKey(key: String) { onlineStore.youtubeKey = key; youtubeKey = onlineStore.youtubeKey }

    /** Abre o login oficial do Spotify no navegador (PKCE). O retorno chega por wmusic://spotify-callback. */
    fun startSpotifyLogin(context: android.content.Context): Boolean {
        val id = spClientId
        if (id.isBlank()) {
            onlineMessage = "Informe o Client ID do seu app do Spotify primeiro."
            return false
        }
        val verifier = SpotifyApi.newVerifier()
        val state = SpotifyApi.newVerifier().take(24)
        onlineStore.pkceVerifier = verifier
        onlineStore.pkceState = state
        val url = SpotifyApi.authorizeUrl(id, SpotifyApi.challenge(verifier), state)
        val ok = runCatching {
            context.startActivity(
                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.isSuccess
        if (!ok) onlineMessage = "Não foi possível abrir o navegador para o login."
        return ok
    }

    fun handleSpotifyCallback(uri: android.net.Uri) {
        val error = uri.getQueryParameter("error")
        val code = uri.getQueryParameter("code")
        val state = uri.getQueryParameter("state")
        val verifier = onlineStore.pkceVerifier
        if (error != null) { onlineMessage = "Login cancelado no Spotify."; return }
        if (code == null || verifier == null || state != onlineStore.pkceState) {
            onlineMessage = "Resposta de login inválida. Tente entrar de novo."
            return
        }
        viewModelScope.launch {
            val r = SpotifyApi.exchange(spClientId, code, verifier)
            val tokens = r.getOrNull()
            if (tokens == null) {
                onlineMessage = r.exceptionOrNull()?.message ?: "Falha ao entrar no Spotify."
                return@launch
            }
            onlineStore.spotifyAccess = tokens.access
            onlineStore.spotifyRefresh = tokens.refresh
            onlineStore.spotifyExpires = tokens.expiresAtMs
            onlineStore.pkceVerifier = null
            onlineStore.pkceState = null
            spotifyConnected = true
            val name = SpotifyApi.displayName(tokens.access)
            onlineStore.spotifyName = name
            spotifyUser = name
            updateOnlineProvider("spotify")
            updateOnlineMode(true)
            onlineMessage = "Conectado ao Spotify${name?.let { " como $it" } ?: ""}."
        }
    }

    suspend fun spotifyToken(): String? {
        val access = onlineStore.spotifyAccess
        if (access != null && System.currentTimeMillis() < onlineStore.spotifyExpires - 60_000L) return access
        val refresh = onlineStore.spotifyRefresh ?: return null
        val t = SpotifyApi.refresh(spClientId, refresh).getOrNull() ?: return null
        onlineStore.spotifyAccess = t.access
        onlineStore.spotifyRefresh = t.refresh
        onlineStore.spotifyExpires = t.expiresAtMs
        return t.access
    }

    fun spotifyLogout() {
        onlineStore.clearSpotify()
        spotifyConnected = false
        spotifyUser = null
    }

    fun clearStats() {
        playEvents = emptyList()
        viewModelScope.launch(Dispatchers.IO) { playStore.clear() }
    }

    fun updateProfilePhoto(uri: String?) {
        store.profilePhoto = uri
        profilePhoto = uri
    }

    private var loadJob: Job? = null
    private var debounceJob: Job? = null
    private var observer: ContentObserver? = null

    val askedNotifications: Boolean get() = store.askedNotifications
    fun markAskedNotifications() { store.askedNotifications = true }

    private val app: Application get() = getApplication<Application>()

    // ---------------------------------------------------------------- configurações
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val old = settings
        val next = transform(old)
        if (next == old) return
        settings = next
        store.saveSettings(next)
        val filterChanged = next.libraryMode != old.libraryMode ||
            next.whitelist != old.whitelist || next.blacklist != old.blacklist
        if (filterChanged) applyFilter()
    }

    private fun applyFilter() {
        tracks = LibraryFilter.apply(rawTracks, settings)
    }

    // ---------------------------------------------------------------- biblioteca
    fun onPermissionGranted() {
        startObserving()
        if (!hasLoadedOnce && !isLoading) refresh()
    }

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            isLoading = true
            try {
                ArtworkLoader.invalidateNegativeCaches()
                val result = withContext(Dispatchers.IO) {
                    runCatching { LibraryRepository.loadTracks(app, store) }
                }
                // Em caso de erro (ex.: permissão revogada) mantém a lista atual em vez de zerá-la.
                result.onSuccess {
                    rawTracks = it
                    applyFilter()
                }
                hasLoadedOnce = true
            } finally {
                isLoading = false
            }
        }
    }

    /** Atualiza a lista sozinho quando músicas são adicionadas/removidas no aparelho. */
    private fun startObserving() {
        if (observer != null) return
        val obs = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { scheduleRefresh() }
        }
        observer = obs
        runCatching {
            app.contentResolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, obs)
        }
    }

    private fun scheduleRefresh() {
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(1500)
            refresh()
        }
    }

    override fun onCleared() {
        observer?.let { runCatching { app.contentResolver.unregisterContentObserver(it) } }
        observer = null
        super.onCleared()
    }

    /** Verifica, uma a uma, quais faixas do MediaStore já não podem ser abertas. */
    suspend fun findUnavailable(): List<AudioTrack> = withContext(Dispatchers.IO) {
        rawTracks.filter { t ->
            try {
                app.contentResolver.openFileDescriptor(t.uri, "r")?.use { false } ?: true
            } catch (_: Exception) {
                true
            }
        }
    }

    suspend fun isAvailable(t: AudioTrack): Boolean = withContext(Dispatchers.IO) {
        try {
            app.contentResolver.openFileDescriptor(t.uri, "r")?.use { true } ?: false
        } catch (_: Exception) {
            false
        }
    }

    // ---------------------------------------------------------------- pastas
    /** Retorna false se o URI não corresponde a uma pasta real. */
    fun addFolder(mode: LibraryMode, treeUri: Uri): Boolean {
        val path = LibraryFilter.treeUriToPath(treeUri) ?: return false
        updateSettings { s ->
            when (mode) {
                LibraryMode.WHITELIST -> s.copy(whitelist = (s.whitelist + path).distinct())
                LibraryMode.BLACKLIST -> s.copy(blacklist = (s.blacklist + path).distinct())
            }
        }
        return true
    }

    fun removeFolder(mode: LibraryMode, path: String) {
        updateSettings { s ->
            when (mode) {
                LibraryMode.WHITELIST -> s.copy(whitelist = s.whitelist - path)
                LibraryMode.BLACKLIST -> s.copy(blacklist = s.blacklist - path)
            }
        }
    }

    // ---------------------------------------------------------------- ordenação
    fun updateSort(by: String, descending: Boolean) {
        sortBy = by
        sortDescending = descending
        store.sortBy = by
        store.sortDescending = descending
    }

    // ---------------------------------------------------------------- favoritos
    fun toggleFavorite(id: Long) {
        favorites = if (id in favorites) favorites - id else favorites + id
        store.saveFavorites(favorites)
    }

    // ---------------------------------------------------------------- playlists
    private fun findPlaylistKey(name: String): String? =
        playlists.keys.firstOrNull { it.equals(name.trim(), ignoreCase = true) }

    fun createPlaylist(rawName: String, firstTrackId: Long? = null): String? {
        val name = rawName.trim().take(60)
        if (name.isEmpty()) return null
        val key = findPlaylistKey(name) ?: name
        val current = playlists[key].orEmpty()
        val next = if (firstTrackId != null && firstTrackId !in current) current + firstTrackId else current
        playlists = playlists + (key to next)
        store.savePlaylists(playlists)
        return key
    }

    fun addToPlaylist(name: String, id: Long) {
        val current = playlists[name] ?: return
        if (id in current) return
        playlists = playlists + (name to (current + id))
        store.savePlaylists(playlists)
    }

    fun removeFromPlaylist(name: String, id: Long) {
        val current = playlists[name] ?: return
        playlists = playlists + (name to (current - id))
        store.savePlaylists(playlists)
    }

    fun deletePlaylist(name: String) {
        playlists = playlists - name
        store.savePlaylists(playlists)
    }

    // ---------------------------------------------------------------- edição / exclusão
    fun saveTrackEdit(id: Long, title: String?, artist: String?, album: String?, cover: String?) {
        store.saveTrackEdit(id, title, artist, album, cover)
        refresh()
    }

    fun onTrackDeleted(id: Long) {
        rawTracks = rawTracks.filterNot { it.id == id }
        applyFilter()
        favorites = favorites - id
        store.saveFavorites(favorites)
        playlists = playlists.mapValues { (_, ids) -> ids - id }
        store.savePlaylists(playlists)
        store.clearTrackData(id)
        LyricsStorage.delete(app, id)
    }

    // ---------------------------------------------------------------- letras
    fun setLyricsUri(id: Long, uri: String?) {
        store.setLyricsUri(id, uri)
        lyricsVersion++
    }

    fun hasCustomLyricsFile(id: Long): Boolean = store.lyricsUri(id) != null
    fun hasSavedLyrics(id: Long): Boolean = LyricsStorage.has(app, id)

    suspend fun loadLyrics(track: AudioTrack): String? = LyricsLoader.load(app, store, track)

    suspend fun loadLyricLines(track: AudioTrack): List<LyricLine> = LyricsLoader.loadLines(app, store, track)

    suspend fun saveLyrics(track: AudioTrack, plain: String, synced: String? = null) {
        withContext(Dispatchers.IO) { LyricsStorage.save(app, track.id, plain.trim(), synced) }
        lyricsVersion++
    }

    suspend fun deleteLyrics(track: AudioTrack) {
        withContext(Dispatchers.IO) { LyricsStorage.delete(app, track.id) }
        store.setLyricsUri(track.id, null)
        lyricsVersion++
    }

    suspend fun savedLyricsCount(): Int = withContext(Dispatchers.IO) { LyricsStorage.count(app) }

    suspend fun clearAllLyrics() {
        withContext(Dispatchers.IO) { LyricsStorage.clearAll(app) }
        lyricsVersion++
    }

    // ---------------------------------------------------------------- backup
    private fun versionName(): String = try {
        @Suppress("DEPRECATION")
        app.packageManager.getPackageInfo(app.packageName, 0).versionName.orEmpty()
    } catch (_: Exception) {
        "55.0.0"
    }

    suspend fun exportBackup(uri: Uri, sections: BackupSections): Result<Unit> {
        val json = BackupManager.build(
            versionName(), sections, settings, AudioEffects.settings.value, sortBy, sortDescending,
            playlists, favorites, rawTracks.associateBy { it.id }
        )
        return BackupManager.write(app, uri, json)
    }

    suspend fun readBackup(uri: Uri): Result<ParsedBackup> = BackupManager.read(app, uri)

    /** Substitui os dados atuais pelos do backup (a confirmação é feita pela UI). */
    fun restoreBackup(backup: ParsedBackup, sections: BackupSections): RestoreReport {
        val warnings = ArrayList<String>()
        var notFound = 0
        var playlistsRestored = 0
        var favoritesRestored = 0
        val matcher = BackupManager.Matcher(rawTracks)

        if (sections.settings) {
            backup.settings?.let { s ->
                warnings += BackupManager.folderWarnings(s)
                // Substitui direto (inclui pastas); o filtro é refeito em memória.
                settings = s
                store.saveSettings(s)
                applyFilter()
            }
            backup.equalizer?.let { eq -> AudioEffects.update { eq } }
            backup.sortBy?.let { by -> updateSort(by, backup.sortDescending ?: false) }
        }
        if ((sections.playlists || sections.favorites) && rawTracks.isEmpty()) {
            warnings += "A biblioteca ainda não foi carregada (permissão de áudio?). Playlists e favoritos não puderam ser vinculados às músicas."
        } else {
            if (sections.playlists) backup.playlists?.let { list ->
                val restored = LinkedHashMap<String, List<Long>>()
                for ((name, refs) in list) {
                    val ids = refs.mapNotNull { r -> matcher.resolve(r).also { if (it == null) notFound++ } }.distinct()
                    restored[name] = ids
                }
                playlists = restored
                store.savePlaylists(restored)
                playlistsRestored = restored.size
            }
            if (sections.favorites) backup.favorites?.let { refs ->
                val ids = refs.mapNotNull { r -> matcher.resolve(r).also { if (it == null) notFound++ } }.toSet()
                favorites = ids
                store.saveFavorites(ids)
                favoritesRestored = ids.size
            }
        }
        if (notFound > 0) warnings += "$notFound música(s) do backup não existem neste aparelho e foram ignoradas."
        return RestoreReport(warnings, playlistsRestored, favoritesRestored, notFound)
    }
}
