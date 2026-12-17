package com.augustos.augmusic

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.abs
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController

private val NAV_ITEMS = listOf(
    GlassTab("home", Icons.Default.Home, "Início"),
    GlassTab("stats", Icons.Default.BarChart, "Estatísticas"),
    GlassTab("library", Icons.Default.LibraryMusic, "Biblioteca")
)

private val ONLINE_NAV = listOf(
    GlassTab("home", Icons.Default.Home, "Início"),
    GlassTab("online_search", Icons.Default.Search, "Pesquisar"),
    GlassTab("online_library", Icons.Default.LibraryMusic, "Biblioteca")
)

@Composable
internal fun AugMusicApp(
    controller: MediaController?,
    vm: MainViewModel,
    openUri: android.net.Uri? = null,
    onOpenUriHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val c = WC
    val settings = vm.settings
    val ps = rememberPlayerState(controller)
    val nav = remember { AppNav() }

    // ---------------- diálogos / painéis
    var menuTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var detailsTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var editingTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var deleteCandidate by remember { mutableStateOf<AudioTrack?>(null) }
    var pendingDelete by remember { mutableStateOf<AudioTrack?>(null) }
    var pendingPlaylistTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var playlistToDelete by remember { mutableStateOf<String?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showAddToPlaylist by remember { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showFull by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var showTimer by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showQuick by remember { mutableStateOf(false) }
    var showMode by remember { mutableStateOf(false) }
    var showSignal by remember { mutableStateOf(false) }
    var showWrapped by remember { mutableStateOf(false) }
    var radioPool by remember { mutableStateOf<List<AudioTrack>?>(null) }
    var playSource by remember { mutableStateOf("Biblioteca") }
    var lastTab by remember { mutableStateOf("home") }
    var currentTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var lyricsText by remember { mutableStateOf<String?>(null) }
    var lyricsLines by remember { mutableStateOf<List<LyricLine>>(emptyList()) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var lyricsHunting by remember { mutableStateOf(false) }
    var lyricsNotFound by remember { mutableStateOf(false) }
    var showLyricsOptions by remember { mutableStateOf(false) }
    var showLyricsProvider by remember { mutableStateOf(false) }
    val lyricsMisses = remember { mutableSetOf<Long>() }

    val sleepState by SleepTimer.state.collectAsStateWithLifecycle()

    // ---------------- permissões
    var hasPermission by remember { mutableStateOf(hasAudioPermission(context)) }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        if (granted) vm.onPermissionGranted()
        else context.toast("Sem a permissão de áudio o WMusic não consegue listar suas músicas.", true)
    }
    val requestPermission: () -> Unit = {
        // Depois de negar em definitivo o Android não mostra mais o pedido: leva às configurações.
        val activity = context as? Activity
        val runtime = context.getSharedPreferences("wmusic_runtime", 0)
        val asked = runtime.getBoolean("asked_audio", false)
        val permanentlyDenied = activity != null && !hasPermission && asked &&
            !activity.shouldShowRequestPermissionRationale(audioPermissionName())
        runtime.edit().putBoolean("asked_audio", true).apply()
        if (permanentlyDenied) openAppSettings(context) else permissionLauncher.launch(audioPermissionName())
    }
    LaunchedEffect(Unit) {
        if (hasPermission) vm.onPermissionGranted() else requestPermission()
    }
    // Permissão pode ser concedida/revogada nas configurações do sistema.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val granted = hasAudioPermission(context)
        if (granted && !hasPermission) {
            hasPermission = true
            vm.onPermissionGranted()
        } else if (!granted && hasPermission) {
            hasPermission = false
        }
    }
    LaunchedEffect(hasPermission) {
        if (hasPermission && Build.VERSION.SDK_INT >= 33 && !vm.askedNotifications &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            vm.markAskedNotifications()
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    DisposableEffect(controller) {
        if (controller == null) return@DisposableEffect onDispose { }
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                context.toast("Não foi possível reproduzir esta faixa.")
            }
        }
        controller.addListener(listener)
        onDispose { controller.removeListener(listener) }
    }

    // ---------------- dados derivados (memorizados)
    val sortOptions = remember {
        buildList {
            add("Nome"); add("Álbum"); add("Artista")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) { add("Artista do álbum"); add("Gênero") }
            add("Número da faixa"); add("Duração"); add("Ano"); add("Compositor")
            add("Data modificada"); add("Data adicionada")
        }
    }
    val data = remember(vm.tracks, vm.sortBy, vm.sortDescending) {
        buildLibraryData(vm.tracks, vm.sortBy, vm.sortDescending)
    }
    val playlistNames = remember(vm.playlists) { vm.playlists.keys.sortedWith(compareBy<String, String>(AppCollator) { it }) }

    val playCounts = remember(vm.playEvents) {
        val m = HashMap<Long, Int>()
        for (e in vm.playEvents) m[e.id] = (m[e.id] ?: 0) + 1
        m
    }
    LaunchedEffect(nav.destination) {
        if (nav.destination in listOf("home", "stats", "library", "online_search", "online_library")) lastTab = nav.destination
    }

    // ---------------- modo Online (V130): YouTube, player único e persistente
    val yt = remember { YtHost(context, vm) }
    DisposableEffect(Unit) { onDispose { yt.destroy() } }
    var showOnlineFull by remember { mutableStateOf(false) }

    // modo Online substitui o conteúdo local: volta ao início, pausa o player local e, ao sair, encerra o player online
    LaunchedEffect(vm.onlineMode) {
        showFull = false
        showOnlineFull = false
        if (nav.destination != "settings") nav.select("home")
        if (vm.onlineMode) controller?.pause() else vm.closeYt()
    }
    LaunchedEffect(vm.ytCurrent?.id) { vm.ytCurrent?.let { yt.load(it.id) } }
    LaunchedEffect(vm.ytRestartTick) { if (vm.ytRestartTick > 0) yt.restart() }
    LaunchedEffect(vm.ytOpen) { if (!vm.ytOpen) { yt.stop(); showOnlineFull = false } }
    // vídeo bloqueado para incorporação ou com erro: pula para a próxima da fila
    LaunchedEffect(yt.error) {
        if (yt.error != null) {
            delay(2200)
            if (vm.ytIndex < vm.ytQueue.lastIndex) vm.ytAdvance(auto = false)
        }
    }
    // temporizador de sono
    LaunchedEffect(vm.sleepAtMs) {
        val at = vm.sleepAtMs
        if (at > 0L) {
            delay((at - System.currentTimeMillis()).coerceAtLeast(0L))
            yt.pause()
            vm.sleepAtMs = 0L
        }
    }
    // animação de troca de modo (Local <-> Online)
    var modeAnim by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(modeAnim) {
        val target = modeAnim ?: return@LaunchedEffect
        delay(650)                  // o conteúdo troca por trás da animação
        vm.updateOnlineMode(target)
    }

    // ---------------- foto de perfil
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            vm.updateProfilePhoto(uri.toString())
        }
    }

    // ---------------- histórico: conta uma reprodução depois de ~metade da música
    LaunchedEffect(ps.currentMediaId) {
        val id = ps.currentMediaId ?: return@LaunchedEffect
        var listened = 0L
        var counted = false
        var lastPos = ps.positionMs
        while (true) {
            delay(1000)
            val pos = ps.positionMs
            if (counted && pos + 5000L < lastPos) { listened = 0L; counted = false } // repetiu a faixa
            lastPos = pos
            if (ps.isPlaying) listened += 1000L
            val dur = if (ps.durationMs > 0L) ps.durationMs else (data.byId[id]?.duration ?: 0L)
            val threshold = when {
                dur <= 0L -> 30_000L
                dur < 40_000L -> dur * 6 / 10
                else -> minOf(maxOf(dur / 2, 20_000L), 120_000L)
            }
            if (!counted && listened >= threshold) {
                counted = true
                val t = data.byId[id] ?: vm.rawTracks.firstOrNull { it.id == id }
                if (t != null) vm.recordPlay(t, if (dur > 0L) dur else listened)
            }
        }
    }

    // ---------------- rádio infinita: mantém a fila sempre abastecida
    LaunchedEffect(radioPool, ps.currentIndex, ps.queue.size) {
        val pool = radioPool ?: return@LaunchedEffect
        val player = controller ?: return@LaunchedEffect
        val remaining = ps.queue.size - ps.currentIndex - 1
        if (ps.currentIndex >= 0 && remaining < 4) {
            val recent = ps.queue.takeLast(40).mapNotNull { it.mediaId }
            val lastArtist = ps.queue.lastOrNull()?.artist
            val batch = Radio.nextBatch(pool, playCounts, vm.favorites, recent, 10, lastArtist)
            if (batch.isNotEmpty()) player.addMediaItems(batch.map { toMediaItem(context, it) })
        }
    }

    LaunchedEffect(ps.currentMediaId, data) {
        ps.currentMediaId?.let { id ->
            (data.byId[id] ?: vm.rawTracks.firstOrNull { it.id == id })?.let { currentTrack = it }
        }
    }

    // ---------------- letras
    LaunchedEffect(showLyrics, currentTrack?.id, vm.lyricsVersion, settings.lyricsEnabled) {
        val track = currentTrack
        lyricsText = null
        lyricsLines = emptyList()
        lyricsNotFound = false
        if (showLyrics && track != null && settings.lyricsEnabled) {
            lyricsLoading = true
            try {
                lyricsLines = vm.loadLyricLines(track)
                lyricsText = vm.loadLyrics(track)
            } finally {
                lyricsLoading = false
            }
            if (lyricsText == null && lyricsLines.isEmpty()) {
                if (settings.lyricsOnlineSearch && settings.lyricsAutoSearch && track.id !in lyricsMisses) {
                    lyricsHunting = true
                    try {
                        val result = LrcLib.search(track)
                        val secs = (track.duration / 1000L).toInt()
                        val best = result.getOrNull()
                            ?.filter { it.durationSec <= 0 || secs <= 0 || abs(it.durationSec - secs) <= 4 }
                            ?.sortedWith(compareByDescending<LyricsCandidate> { it.synced != null }.thenBy { abs(it.durationSec - secs) })
                            ?.firstOrNull()
                        if (best != null) {
                            vm.saveLyrics(track, best.plain, best.synced)   // lyricsVersion++ recarrega
                        } else {
                            lyricsMisses.add(track.id)
                            lyricsNotFound = true
                        }
                    } finally {
                        lyricsHunting = false
                    }
                } else {
                    lyricsNotFound = true
                }
            }
        }
    }
    val lyricsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val track = currentTrack
        if (uri != null && track != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            vm.setLyricsUri(track.id, uri.toString())
        }
    }

    // ---------------- exclusão
    fun finishDelete(track: AudioTrack) {
        controller?.let { player ->
            for (i in player.mediaItemCount - 1 downTo 0) {
                if (player.getMediaItemAt(i).mediaId == track.id.toString()) player.removeMediaItem(i)
            }
        }
        vm.onTrackDeleted(track.id)
        context.toast("Música excluída")
    }
    val deleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val track = pendingDelete
        pendingDelete = null
        if (track != null && result.resultCode == Activity.RESULT_OK) {
            if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
                try {
                    if (context.contentResolver.delete(track.uri, null, null) > 0) finishDelete(track)
                    else context.toast("Não foi possível excluir.")
                } catch (_: Exception) {
                    context.toast("Não foi possível excluir.")
                }
            } else finishDelete(track)
        }
    }

    // ---------------- reprodução
    fun playTrack(track: AudioTrack, queue: List<AudioTrack>) {
        val player = controller
        if (player == null) {
            context.toast("O player ainda está iniciando. Tente de novo em instantes.")
            return
        }
        radioPool = null
        playSource = when {
            nav.destination == "library" && nav.collectionLabel != null -> nav.collectionLabel ?: "Biblioteca"
            nav.destination == "library" && nav.playlist != null -> nav.playlist ?: "Playlist"
            nav.destination == "search" -> "Pesquisa"
            nav.destination == "stats" -> "Estatísticas"
            nav.destination == "home" -> "Início"
            else -> "Biblioteca"
        }
        val safeQueue = if (queue.any { it.id == track.id }) queue else listOf(track)
        val index = safeQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        player.setMediaItems(safeQueue.map { toMediaItem(context, it) }, index, 0L)
        player.prepare()
        player.play()
        currentTrack = track
    }

    fun playList(list: List<AudioTrack>, shuffled: Boolean) {
        val player = controller
        if (player == null) {
            context.toast("O player ainda está iniciando. Tente de novo em instantes.")
            return
        }
        if (list.isEmpty()) return
        radioPool = null
        playSource = if (shuffled) "Aleatório" else "Início"
        val ordered = if (shuffled) list.shuffled() else list
        player.setMediaItems(ordered.map { toMediaItem(context, it) }, 0, 0L)
        player.prepare()
        player.play()
        currentTrack = ordered.first()
    }

    fun startRadio(pool: List<AudioTrack>) {
        val player = controller
        if (player == null) {
            context.toast("O player ainda está iniciando. Tente de novo em instantes.")
            return
        }
        if (pool.isEmpty()) return
        val first = Radio.nextBatch(pool, playCounts, vm.favorites, emptyList(), 12, null)
        if (first.isEmpty()) return
        player.shuffleModeEnabled = false
        player.setMediaItems(first.map { toMediaItem(context, it) }, 0, 0L)
        player.prepare()
        player.play()
        currentTrack = first.first()
        playSource = "Rádio infinita"
        radioPool = pool
    }

    fun playExternal(uri: android.net.Uri) {
        val player = controller ?: return
        val name = displayNameOf(context, uri) ?: "Áudio"
        val item = androidx.media3.common.MediaItem.Builder()
            .setUri(uri)
            .setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder()
                    .setTitle(name.substringBeforeLast('.'))
                    .setArtist("Arquivo externo")
                    .build()
            )
            .build()
        radioPool = null
        player.shuffleModeEnabled = false
        player.setMediaItem(item)
        player.prepare()
        player.play()
        playSource = "Arquivo externo"
        context.toast("Tocando um arquivo fora da biblioteca")
    }

    // "Abrir com WMusic": toca o arquivo escolhido em outro app e abre o player
    LaunchedEffect(openUri, controller, data, vm.isLoading) {
        val uri = openUri ?: return@LaunchedEffect
        if (controller == null) return@LaunchedEffect
        if (hasPermission && data.tracks.isEmpty() && vm.isLoading) return@LaunchedEffect // espera a biblioteca
        val match = findLibraryTrack(context, uri, data)
        if (match != null) playTrack(match, data.sorted.ifEmpty { listOf(match) }) else playExternal(uri)
        showFull = true
        onOpenUriHandled()
    }

    fun handleGesture(action: GestureAction) {
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.PREVIOUS -> controller?.seekToPrevious()
            GestureAction.NEXT -> controller?.seekToNext()
            GestureAction.VOLUME_UP -> adjustVolume(context, true)
            GestureAction.VOLUME_DOWN -> adjustVolume(context, false)
            GestureAction.PLAY_PAUSE -> controller?.togglePlayPause()
            GestureAction.TOGGLE_FAVORITE -> currentTrack?.let { vm.toggleFavorite(it.id) }
            GestureAction.TOGGLE_SHUFFLE -> controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
            GestureAction.CYCLE_REPEAT -> controller?.cycleRepeatMode()
            GestureAction.OPEN_QUEUE -> showQueue = true
            GestureAction.OPEN_MENU -> menuTrack = currentTrack
        }
    }

    val actions = remember(controller) {
        AppActions(
            play = { t, q -> playTrack(t, q) },
            playList = { l, s -> playList(l, s) },
            menu = { menuTrack = it },
            openFull = { showFull = true },
            startRadio = { startRadio(it) }
        )
    }

    BackHandler(enabled = nav.canGoBack && !showFull && !showWrapped && !showOnlineFull) { nav.back() }

    // ===================================================================== layout (Liquid Glass)

    val backdrop = rememberGlassBackdrop()
    val density = LocalDensity.current
    var barsHeight by remember { mutableStateOf(0.dp) }

    // Enquanto há painel/diálogo aberto o app atrás é desfocado (Android 12+), como nos sheets do iOS 26.
    val anyModal = menuTrack != null || detailsTrack != null || editingTrack != null || deleteCandidate != null ||
        playlistToDelete != null || showCreatePlaylist || showAddToPlaylist || showSort || showQueue ||
        showLyricsOptions || showLyricsProvider || showTimer || showSpeed || showEqualizer || showQuick || showSignal || showMode
    val modalBlur by animateDpAsState(
        targetValue = if (anyModal && GLASS_BLUR_SUPPORTED) 16.dp else 0.dp,
        animationSpec = tween(280), label = "modalBlur"
    )

    val showTop = (nav.destination == "home" || nav.destination == "stats" ||
        nav.destination == "online_search" || nav.destination == "online_library" ||
        (nav.destination == "library" && !nav.inLibraryDetail))
    val topTitle = when (nav.destination) {
        "stats" -> "Estatísticas"
        "library", "online_library" -> "Biblioteca"
        "online_search" -> "Pesquisar"
        else -> null
    }
    val navItems = if (vm.onlineMode) ONLINE_NAV else NAV_ITEMS

    CompositionLocalProvider(
        LocalGlassBackdrop provides backdrop,
        LocalBottomInset provides barsHeight
    ) {
        Box(Modifier.fillMaxSize().then(if (modalBlur > 0.5.dp) Modifier.blur(modalBlur) else Modifier)) {
            Box(Modifier.fillMaxSize().liquidBackground()) {
                Column(Modifier.fillMaxSize()) {
                    if (showTop) {
                        AppTopBar(
                            title = topTitle,
                            photoUri = vm.profilePhoto,
                            onSearch = { if (vm.onlineMode) nav.select("online_search") else nav.openSearch() },
                            onProfile = { showQuick = true },
                            online = vm.onlineMode,
                            onModeClick = { showMode = true }
                        )
                    }
                    // Conteúdo das telas: é a "fonte" do blur das barras, e rola POR BAIXO delas.
                    Box(
                        Modifier.weight(1f).fillMaxWidth()
                            .glassSource(backdrop)
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    if (showTop || nav.destination == "settings") WindowInsetsSides.Horizontal
                                    else WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                                )
                            )
                    ) {
                        Crossfade(targetState = nav.destination, animationSpec = tween(220), label = "destination") { dest ->
                            when {
                                vm.onlineMode && dest == "online_search" -> OnlineSearch(vm, onChangeMode = { showMode = true })
                                vm.onlineMode && dest == "online_library" -> OnlineLibrary(vm, onChangeMode = { showMode = true })
                                vm.onlineMode && dest == "home" -> OnlineHome(
                                    vm, onChangeMode = { showMode = true },
                                    onOpenSearch = { q -> vm.pendingSearch = q; nav.select("online_search") }
                                )
                                else -> when (dest) {
                                "library" -> LibraryScreen(
                                    data = data, vm = vm, nav = nav, ps = ps, actions = actions,
                                    hasPermission = hasPermission, onRequestPermission = requestPermission,
                                    onShowSort = { showSort = true },
                                    onNewPlaylist = { pendingPlaylistTrack = null; showCreatePlaylist = true },
                                    onDeletePlaylist = { playlistToDelete = it }
                                )
                                "stats" -> StatsScreen(data = data, vm = vm, actions = actions, onWrapped = { showWrapped = true })
                                "search" -> SearchScreen(data, vm, nav, ps, actions)
                                "settings" -> SettingsScreen(
                                    vm = vm, nav = nav, hasPermission = hasPermission,
                                    hasCurrentTrack = currentTrack != null,
                                    onOpenPlayer = { showFull = true },
                                    onShowInLibrary = { nav.showTrackInLibrary(it) },
                                    onOpenEqualizer = { showEqualizer = true },
                                    onOpenSignal = { showSignal = true }
                                )
                                else -> HomeScreen(
                                    data = data, vm = vm, nav = nav, ps = ps, current = currentTrack, actions = actions,
                                    hasPermission = hasPermission, onRequestPermission = requestPermission,
                                    playCounts = playCounts
                                )
                                }
                            }
                        }
                    }
                }

                // Barras flutuantes de vidro: mini player + (atualizar | tab bar).
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .onSizeChanged { barsHeight = with(density) { it.height.toDp() } }
                        .navigationBarsPadding()
                ) {
                    val mini = currentTrack
                    if (vm.onlineMode && vm.ytOpen && !showOnlineFull) {
                        OnlineMiniPlayer(yt, vm, videoVisible = true, onExpand = { showOnlineFull = true })
                    }
                    if (!vm.onlineMode && settings.miniEnabled && mini != null) {
                        MiniPlayer(
                            track = mini, ps = ps, controller = controller, settings = settings,
                            onOpenFull = { showFull = true }, onMenu = { menuTrack = mini }
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!vm.onlineMode) {
                            Box(
                                Modifier.size(58.dp)
                                    .glass(CircleShape, elevation = 12.dp, backdrop = true)
                                    .clip(CircleShape)
                                    .clickable { if (hasPermission) vm.refresh() else requestPermission() },
                                contentAlignment = Alignment.Center
                            ) {
                                if (vm.isLoading) {
                                    CircularProgressIndicator(color = c.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
                                } else {
                                    Icon(Icons.Default.Refresh, "Atualizar biblioteca", tint = c.text, modifier = Modifier.size(26.dp))
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                        }
                        GlassTabBar(
                            tabs = navItems,
                            selectedId = if (navItems.any { it.id == nav.destination }) nav.destination else lastTab,
                            onSelect = { nav.select(it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Player Full: sobreposição com transição suave (não é Dialog, respeita áreas seguras e o botão voltar).
            val full = currentTrack
            AnimatedVisibility(
                visible = showFull && full != null,
                enter = slideInVertically(tween(360)) { it } + fadeIn(tween(240)),
                exit = slideOutVertically(tween(280)) { it } + fadeOut(tween(200))
            ) {
                if (full != null) {
                    FullPlayer(
                        track = full, ps = ps, controller = controller, settings = settings,
                        isFavorite = full.id in vm.favorites,
                        sleepActive = sleepState.mode != SleepMode.OFF,
                        sourceLabel = playSource,
                        onClose = { showFull = false },
                        onFavorite = { vm.toggleFavorite(full.id) },
                        lyricsOpen = showLyrics,
                        lyricsUi = LyricsUi(
                            plain = lyricsText, lines = lyricsLines, loading = lyricsLoading,
                            hunting = lyricsHunting, notFound = lyricsNotFound
                        ),
                        onToggleLyrics = { showLyrics = !showLyrics },
                        onLyricsOptions = { showLyricsOptions = true },
                        onLyricsProvider = { showLyricsProvider = true },
                        onEnableLyrics = { vm.updateSettings { it.copy(lyricsEnabled = true) } },
                        onTimer = { showTimer = true },
                        onSpeed = { showSpeed = true },
                        onQueue = { showQueue = true },
                        onEqualizer = { showEqualizer = true },
                        onMenuAction = { a ->
                            when (a) {
                                PlayerMenuAction.DETAILS -> detailsTrack = full
                                PlayerMenuAction.SIGNAL -> showSignal = true
                                PlayerMenuAction.EDIT -> editingTrack = full
                                PlayerMenuAction.SHARE -> shareTrack(context, full)
                                PlayerMenuAction.PLAYLIST -> { pendingPlaylistTrack = full; showAddToPlaylist = true }
                                PlayerMenuAction.RINGTONE -> setAsRingtone(context, full)
                                PlayerMenuAction.LOCATE -> openFileLocation(context, full)
                                PlayerMenuAction.LYRICS -> { showLyrics = true }
                                PlayerMenuAction.SETTINGS -> { showFull = false; nav.openSettings("player") }
                            }
                        },
                        onGesture = { handleGesture(it) }
                    )
                }
            }

            // Player online em tela cheia (mesmo WebView do mini player)
            AnimatedVisibility(
                visible = showOnlineFull && vm.ytOpen,
                enter = slideInVertically(tween(340)) { it } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(260)) { it } + fadeOut(tween(180))
            ) {
                OnlineFullPlayer(yt, vm, onClose = { showOnlineFull = false })
            }

            // Animação de troca de modo
            modeAnim?.let { target ->
                ModeTransitionOverlay(toOnline = target, onFinished = { modeAnim = null })
            }

            // Wrapped: história em telas (sobreposição)
            AnimatedVisibility(
                visible = showWrapped,
                enter = fadeIn(tween(300)) + slideInVertically(tween(360)) { it / 6 },
                exit = fadeOut(tween(220))
            ) {
                WrappedScreen(data = data, events = vm.playEvents, onClose = { showWrapped = false })
            }
        }
    }

    // ===================================================================== painéis e diálogos

    menuTrack?.let { track ->
        val openPlaylist = nav.playlist
        TrackMenuSheet(
            track = track,
            isFavorite = track.id in vm.favorites,
            actions = TrackMenuActions(
                onPlay = { playTrack(track, data.sorted.ifEmpty { listOf(track) }); menuTrack = null },
                onQueue = {
                    controller?.let { player ->
                        val item = toMediaItem(context, track)
                        if (player.mediaItemCount == 0) {
                            player.setMediaItem(item); player.prepare(); player.play(); currentTrack = track
                        } else player.addMediaItem(player.currentMediaItemIndex + 1, item)
                        context.toast("Adicionada à fila")
                    }
                    menuTrack = null
                },
                onFavorite = { vm.toggleFavorite(track.id); menuTrack = null },
                onDetails = { detailsTrack = track; menuTrack = null },
                onShare = { shareTrack(context, track); menuTrack = null },
                onEdit = { editingTrack = track; menuTrack = null },
                onRingtone = { setAsRingtone(context, track); menuTrack = null },
                onPlaylist = { pendingPlaylistTrack = track; showAddToPlaylist = true; menuTrack = null },
                onLocate = { openFileLocation(context, track); menuTrack = null },
                onRemoveFromPlaylist = if (nav.libraryTab == "Playlists" && openPlaylist != null) {
                    { vm.removeFromPlaylist(openPlaylist, track.id); menuTrack = null }
                } else null,
                onDelete = { deleteCandidate = track; menuTrack = null },
                onPlayNext = {
                    controller?.let { player ->
                        val item = toMediaItem(context, track)
                        if (player.mediaItemCount == 0) {
                            player.setMediaItem(item); player.prepare(); player.play(); currentTrack = track
                        } else player.addMediaItem(player.currentMediaItemIndex + 1, item)
                        context.toast("Vai tocar a seguir")
                    }
                    menuTrack = null
                },
                onMix = {
                    // mix: a música escolhida + o que combina (mesmo artista/gênero), via rádio infinita
                    val g = track.genre?.toString()?.trim().orEmpty()
                    val similar = data.tracks.filter {
                        normKey(it.artist) == normKey(track.artist) ||
                            (g.isNotEmpty() && it.genre?.toString()?.trim().equals(g, ignoreCase = true))
                    }
                    startRadio(if (similar.size >= 8) similar else data.tracks)
                    menuTrack = null
                },
                onArtist = { nav.openArtist(track.artistKey, track.artist); menuTrack = null },
                onAlbum = { nav.openAlbum(track.albumKey, track.album); menuTrack = null },
                onVideo = {
                    val q = android.net.Uri.encode("${track.artist} ${track.title}")
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.youtube.com/results?search_query=$q"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    menuTrack = null
                },
                onTimer = { showTimer = true; menuTrack = null },
                onSignal = {
                    if (ps.currentMediaId == track.id) showSignal = true else detailsTrack = track
                    menuTrack = null
                }
            ),
            onDismiss = { menuTrack = null }
        )
    }

    detailsTrack?.let { t ->
        FileDetailsSheet(
            track = t, ps = ps,
            playCount = playCounts[t.id] ?: 0,
            lastPlayedMs = vm.playEvents.lastOrNull { it.id == t.id }?.ts,
            isFavorite = t.id in vm.favorites,
            playlists = vm.playlists.filterValues { ids -> t.id in ids }.keys.toList(),
            hasLyrics = vm.hasSavedLyrics(t.id),
            onDismiss = { detailsTrack = null }
        )
    }

    editingTrack?.let { track ->
        EditTrackDialog(
            track = track,
            onSave = { title, artist, album, cover ->
                vm.saveTrackEdit(track.id, title.trim().ifBlank { null }, artist.trim().ifBlank { null }, album.trim().ifBlank { null }, cover)
                controller?.let { player ->
                    val updated = track.copy(
                        title = title.trim().ifBlank { track.title },
                        artist = artist.trim().ifBlank { track.artist },
                        album = album.trim().ifBlank { track.album }
                    )
                    for (i in 0 until player.mediaItemCount) {
                        if (i != player.currentMediaItemIndex && player.getMediaItemAt(i).mediaId == track.id.toString()) {
                            player.replaceMediaItem(i, toMediaItem(context, updated))
                        }
                    }
                }
                editingTrack = null
            },
            onDismiss = { editingTrack = null }
        )
    }

    deleteCandidate?.let { track ->
        ConfirmDialog(
            title = "Excluir música?",
            message = "\"${track.title}\" será apagada do aparelho. O Android vai pedir uma confirmação final.",
            confirmLabel = "Excluir",
            onConfirm = {
                deleteCandidate = null
                pendingDelete = track
                when (requestDelete(context, track, deleteLauncher)) {
                    DeleteResult.DONE -> { pendingDelete = null; finishDelete(track) }
                    DeleteResult.PENDING -> Unit
                    DeleteResult.FAILED -> {
                        pendingDelete = null
                        context.toast("Não foi possível excluir. Verifique as permissões do app.", true)
                    }
                }
            },
            onDismiss = { deleteCandidate = null }
        )
    }

    playlistToDelete?.let { name ->
        ConfirmDialog(
            title = "Excluir playlist?",
            message = "A playlist \"$name\" será removida. As músicas continuam no aparelho.",
            confirmLabel = "Excluir",
            onConfirm = {
                vm.deletePlaylist(name)
                if (nav.playlist == name) nav.clearDetail()
                playlistToDelete = null
            },
            onDismiss = { playlistToDelete = null }
        )
    }

    if (showCreatePlaylist) {
        CreatePlaylistDialog(
            onCreate = { raw ->
                val created = vm.createPlaylist(raw, pendingPlaylistTrack?.id)
                if (created != null) {
                    if (pendingPlaylistTrack != null) context.toast("Adicionada à playlist $created")
                    pendingPlaylistTrack = null
                }
                showCreatePlaylist = false
            },
            onDismiss = { showCreatePlaylist = false; pendingPlaylistTrack = null }
        )
    }

    if (showAddToPlaylist) {
        AddToPlaylistDialog(
            names = playlistNames,
            onPick = { name ->
                pendingPlaylistTrack?.let { vm.addToPlaylist(name, it.id) }
                showAddToPlaylist = false
                pendingPlaylistTrack = null
                context.toast("Adicionada à playlist $name")
            },
            onCreateNew = { showAddToPlaylist = false; showCreatePlaylist = true },
            onDismiss = { showAddToPlaylist = false; pendingPlaylistTrack = null }
        )
    }

    if (showSort) {
        SortSheet(
            options = sortOptions, sortBy = vm.sortBy, descending = vm.sortDescending,
            onChange = { by, desc -> vm.updateSort(by, desc) },
            onDismiss = { showSort = false }
        )
    }

    if (showLyricsOptions) {
        LyricsOptionsSheet(
            settings = settings,
            hasLyrics = lyricsText != null || lyricsLines.isNotEmpty(),
            onUpdate = { f -> vm.updateSettings(f) },
            onProvider = { showLyricsOptions = false; showLyricsProvider = true },
            onShare = {
                val t = currentTrack
                val body = lyricsText ?: lyricsLines.joinToString("\n") { it.text }
                if (t != null && body.isNotBlank()) {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "${t.title} — ${t.artist}")
                        putExtra(Intent.EXTRA_TEXT, "${t.title} — ${t.artist}\n\n$body")
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, "Compartilhar letra").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            },
            onHide = { showLyricsOptions = false; showLyrics = false },
            onDismiss = { showLyricsOptions = false }
        )
    }

    if (showLyricsProvider) {
        currentTrack?.let { track ->
            LyricsSheet(
                track = track,
                settings = settings,
                lyrics = lyricsText,
                loading = lyricsLoading,
                hasSaved = remember(track.id, vm.lyricsVersion, lyricsText) { vm.hasSavedLyrics(track.id) },
                hasPickedFile = vm.hasCustomLyricsFile(track.id),
                onSave = { plain, synced -> vm.saveLyrics(track, plain, synced) },
                onDelete = { vm.deleteLyrics(track) },
                onPickFile = { lyricsPicker.launch(arrayOf("*/*")) },
                onClearPickedFile = { vm.setLyricsUri(track.id, null) },
                onEnable = { vm.updateSettings { it.copy(lyricsEnabled = true) } },
                onDismiss = { showLyricsProvider = false }
            )
        }
    }

    if (showSpeed) {
        SpeedSheet(
            speed = ps.speed,
            pitch = controller?.playbackParameters?.pitch ?: 1f,
            trackDurationMs = currentTrack?.duration ?: 0L,
            onChange = { sp, keep ->
                controller?.setPlaybackParameters(androidx.media3.common.PlaybackParameters(sp, if (keep) 1f else sp))
            },
            onDismiss = { showSpeed = false }
        )
    }

    if (showTimer) {
        TimerDialog(
            state = sleepState,
            onTimed = { minutes -> SleepTimer.startTimed(minutes); context.toast("Timer de $minutes min ativado"); showTimer = false },
            onEndOfTrack = { SleepTimer.startEndOfTrack(); context.toast("Vai parar no fim da música"); showTimer = false },
            onCancelTimer = { SleepTimer.cancel(); showTimer = false },
            onDismiss = { showTimer = false }
        )
    }

    if (showEqualizer) EqualizerDialog(onDismiss = { showEqualizer = false })
    if (showSignal) {
        currentTrack?.let { cur -> SignalPathSheet(track = cur, ps = ps, onDismiss = { showSignal = false }) }
    }
    if (showQueue) QueueSheet(ps = ps, controller = controller, onDismiss = { showQueue = false })

    if (showMode) {
        ModeSheet(
            online = vm.onlineMode,
            onSwitch = { target -> if (target != vm.onlineMode && modeAnim == null) modeAnim = target },
            onDismiss = { showMode = false }
        )
    }

    if (showQuick) {
        QuickActionsSheet(
            photoUri = vm.profilePhoto,
            year = remember { Calendar.getInstance().get(Calendar.YEAR) },
            onChangePhoto = { photoPicker.launch(arrayOf("image/*")) },
            onResetPhoto = { vm.updateProfilePhoto(null) },
            onWrapped = { showQuick = false; showWrapped = true },
            onSettings = { showQuick = false; nav.openSettings(null) },
            onStats = { showQuick = false; nav.openStats() },
            onCast = { showQuick = false; openCastSettings(context) },
            onRefresh = { showQuick = false; if (hasPermission) vm.refresh() else requestPermission() },
            onDismiss = { showQuick = false }
        )
    }
}
