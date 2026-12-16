package com.augustos.augmusic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = WC.text, unfocusedTextColor = WC.text, cursorColor = WC.accent,
    focusedContainerColor = WC.surfaceHigh, unfocusedContainerColor = WC.surfaceHigh,
    focusedBorderColor = WC.accent, unfocusedBorderColor = Color.Transparent
)

private class LoadState(val tracks: List<OnlineTrack>, val loading: Boolean, val error: String?)

/** Carrega uma lista (com cache de 20 min quando [cacheKey] é informado). */
@Composable
private fun rememberLoad(vararg keys: Any?, cacheKey: String?, loader: suspend () -> Result<List<OnlineTrack>>): LoadState {
    val cached = cacheKey?.let { OnlineCache.get(it) }
    var st by remember(*keys) { mutableStateOf(LoadState(cached ?: emptyList(), cached == null, null)) }
    LaunchedEffect(*keys) {
        if (cached != null) return@LaunchedEffect
        loader()
            .onSuccess { list -> cacheKey?.let { OnlineCache.put(it, list) }; st = LoadState(list, false, null) }
            .onFailure { e -> st = LoadState(emptyList(), false, e.message ?: "Falha ao carregar.") }
    }
    return st
}

@Composable
private fun OnlineHeader(vm: MainViewModel, title: String, subtitle: String, onChangeMode: () -> Unit) {
    val c = WC
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp, top = 4.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, color = c.text, fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
            Text(subtitle, color = c.muted, fontSize = 15.sp)
        }
        GlassButton(onClick = onChangeMode, prominent = false) {
            Icon(Icons.Default.Cloud, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (vm.onlineProvider == "spotify") "Spotify" else "YouTube")
        }
    }
}

@Composable
private fun OnlineMessage(vm: MainViewModel) {
    val c = WC
    val msg = vm.onlineMessage ?: return
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(22.dp)).background(c.container)
            .clickable { vm.onlineMessage = null }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(msg, color = c.onContainer, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text("OK", color = c.onContainer, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SetupCard(title: String, body: String, content: @Composable () -> Unit) {
    val c = WC
    Column(
        Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(30.dp))
            .background(c.surface.copy(alpha = if (c.dark) 0.85f else 0.95f)).padding(20.dp)
    ) {
        Text(title, color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(body, color = c.muted, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 6.dp, bottom = 14.dp))
        content()
    }
}

@Composable
private fun SpotifyLoginCard(vm: MainViewModel) {
    val context = LocalContext.current
    var idInput by remember { mutableStateOf(vm.spotifyClientId) }
    val embedded = BuildConfig.SPOTIFY_CLIENT_ID.isNotBlank()
    SetupCard(
        "Entrar no Spotify",
        if (embedded) "Toque para entrar com a sua conta Spotify (login oficial, no navegador). O WMusic nunca vê a sua senha."
        else "Login oficial do Spotify (no navegador). Informe o Client ID do app criado em developer.spotify.com " +
            "e cadastre este Redirect URI nele:\n${SpotifyApi.REDIRECT}\n(Quem compila o app pode embutir o Client ID para ninguém precisar digitar.)"
    ) {
        if (!embedded) {
            OutlinedTextField(
                value = idInput, onValueChange = { idInput = it; vm.saveSpotifyClientId(it) },
                singleLine = true, label = { Text("Client ID") }, shape = RoundedCornerShape(22.dp),
                colors = fieldColors(), modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
        }
        GlassButton(onClick = { vm.startSpotifyLogin(context) }, modifier = Modifier.fillMaxWidth()) { Text("Entrar com o Spotify") }
    }
}

@Composable
private fun YoutubeKeyCard(vm: MainViewModel) {
    var keyInput by remember { mutableStateOf(vm.youtubeKey) }
    SetupCard(
        "Chave da API do YouTube",
        "A busca usa a YouTube Data API oficial. Quem compila o app pode embutir a chave (YOUTUBE_API_KEY) para ninguém precisar digitar. " +
            "Sem isso, cole aqui uma chave gratuita do Google Cloud Console (YouTube Data API v3)."
    ) {
        OutlinedTextField(
            value = keyInput, onValueChange = { keyInput = it }, singleLine = true, label = { Text("Chave de API") },
            shape = RoundedCornerShape(22.dp), colors = fieldColors(), modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        GlassButton(onClick = { vm.saveYoutubeKey(keyInput) }, modifier = Modifier.fillMaxWidth()) { Text("Salvar chave") }
    }
}

@Composable
private fun OnlineTrackRow(t: OnlineTrack, fav: Boolean, onPlay: () -> Unit, onFav: () -> Unit) {
    val c = WC
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable(onClick = onPlay).padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RemoteImage(t.imageUrl, 58.dp, 16.dp)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(t.title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOf(t.artist, t.album).filter { it.isNotBlank() }.joinToString(" · "),
                color = c.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        if (t.durationMs > 0L) Text(formatDuration(t.durationMs), color = c.muted, fontSize = 13.sp)
        Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onFav), contentAlignment = Alignment.Center) {
            Icon(
                if (fav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                if (fav) "Remover das salvas" else "Salvar",
                tint = if (fav) c.accent else c.muted, modifier = Modifier.size(22.dp)
            )
        }
    }
}


@Composable
private fun TrackSection(vm: MainViewModel, title: String, st: LoadState, limit: Int = 10) {
    val c = WC
    val context = LocalContext.current
    Text(title, color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp, top = 22.dp, bottom = 6.dp))
    if (st.loading) Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = c.accent, modifier = Modifier.size(28.dp)) }
    st.error?.let { Text(it, color = c.danger, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp, top = 4.dp)) }
    val list = st.tracks.take(limit)
    list.forEachIndexed { i, t ->
        OnlineTrackRow(t, vm.isOnlineFav(t), onPlay = { vm.playOnline(context, st.tracks, i) }, onFav = { vm.toggleOnlineFav(t) })
    }
}

// ------------------------------------------------------------------ Início online

@Composable
internal fun OnlineHome(vm: MainViewModel, onChangeMode: () -> Unit) {
    val spotify = vm.onlineProvider == "spotify"
    val bottomInset = LocalBottomInset.current
    val needLogin = spotify && !vm.spotifyConnected
    val needKey = !spotify && vm.ytKey.isBlank()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp + bottomInset)
    ) {
        item {
            OnlineHeader(
                vm, if (spotify) "Spotify" else "YouTube Music",
                if (spotify) (if (vm.spotifyConnected) "Conectado${vm.spotifyUser?.let { " como $it" } ?: ""}" else "Entre para ver sua música") else "Em alta e busca · sem login",
                onChangeMode
            )
        }
        item { OnlineMessage(vm) }
        if (needLogin) { item { SpotifyLoginCard(vm) }; return@LazyColumn }
        if (needKey) { item { YoutubeKeyCard(vm) }; return@LazyColumn }

        if (spotify) {
            item {
                val recent = rememberLoad(vm.spotifyConnected, cacheKey = "sp_recent") { vm.spotifyToken()?.let { SpotifyApi.recentlyPlayed(it) } ?: Result.failure<List<OnlineTrack>>(Exception("Entre no Spotify novamente.")) }
                TrackSection(vm, "Tocadas recentemente", recent)
            }
            item {
                val top = rememberLoad(vm.spotifyConnected, cacheKey = "sp_top") { vm.spotifyToken()?.let { SpotifyApi.topTracks(it) } ?: Result.failure<List<OnlineTrack>>(Exception("Entre no Spotify novamente.")) }
                TrackSection(vm, "Suas mais ouvidas", top)
            }
        } else {
            item {
                val region = Locale.getDefault().country.ifBlank { "BR" }
                val trending = rememberLoad(vm.ytKey, cacheKey = "yt_trending_$region") { YouTubeApi.trending(vm.ytKey, region) }
                TrackSection(vm, "Em alta na música", trending, limit = 25)
            }
        }
    }
}

// ------------------------------------------------------------------ Pesquisa online

@Composable
internal fun OnlineSearch(vm: MainViewModel, onChangeMode: () -> Unit) {
    val c = WC
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val spotify = vm.onlineProvider == "spotify"
    val bottomInset = LocalBottomInset.current
    var query by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<OnlineTrack>>(emptyList()) }
    var offset by remember { mutableStateOf(0) }
    val needLogin = spotify && !vm.spotifyConnected
    val needKey = !spotify && vm.ytKey.isBlank()

    fun run(more: Boolean) {
        val q = query.trim()
        if (q.isEmpty()) return
        scope.launch {
            loading = true; error = null
            val off = if (more) offset + 10 else 0
            val r = if (spotify) {
                val token = vm.spotifyToken()
                if (token == null) Result.failure<List<OnlineTrack>>(Exception("Entre no Spotify novamente.")) else SpotifyApi.search(token, q, off)
            } else YouTubeApi.search(vm.ytKey, q)
            r.onSuccess { list ->
                results = if (more) results + list else list
                offset = off
                if (results.isEmpty()) error = "Nenhum resultado para \"$q\"."
            }.onFailure { error = it.message ?: "Falha na busca." }
            loading = false
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp + bottomInset)
    ) {
        item { OnlineHeader(vm, "Pesquisar", if (spotify) "No catálogo do Spotify" else "No YouTube Music", onChangeMode) }
        item { OnlineMessage(vm) }
        if (needLogin) { item { SpotifyLoginCard(vm) }; return@LazyColumn }
        if (needKey) { item { YoutubeKeyCard(vm) }; return@LazyColumn }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                placeholder = { Text("Música, artista ou álbum", color = c.muted) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = c.muted) },
                shape = RoundedCornerShape(28.dp), colors = fieldColors(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { run(false) }),
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
            )
        }
        item { GlassButton(onClick = { run(false) }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) { Text("Pesquisar") } }
        if (loading) item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = c.accent) } }
        error?.let { e -> item { Text(e, color = c.danger, fontSize = 14.sp, modifier = Modifier.padding(top = 16.dp, start = 6.dp)) } }
        itemsIndexed(results, key = { i, t -> "${t.key}_$i" }) { i, t ->
            OnlineTrackRow(t, vm.isOnlineFav(t), onPlay = { vm.playOnline(context, results, i) }, onFav = { vm.toggleOnlineFav(t) })
        }
        if (spotify && results.isNotEmpty() && !loading) {
            item { GlassButton(onClick = { run(true) }, prominent = false, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Mais resultados") } }
        }
    }
}

// ------------------------------------------------------------------ Biblioteca online

@Composable
internal fun OnlineLibrary(vm: MainViewModel, onChangeMode: () -> Unit) {
    val c = WC
    val context = LocalContext.current
    val spotify = vm.onlineProvider == "spotify"
    val bottomInset = LocalBottomInset.current
    val tabs = if (spotify && vm.spotifyConnected) listOf("Curtidas", "Playlists", "Salvas") else listOf("Salvas")
    var tab by rememberSaveable { mutableStateOf("Salvas") }
    if (tab !in tabs) tab = tabs.first()
    var playlist by remember { mutableStateOf<OnlinePlaylist?>(null) }

    val liked = if (tab == "Curtidas") rememberLoad(vm.spotifyConnected, tab, cacheKey = "sp_liked") { vm.spotifyToken()?.let { SpotifyApi.likedTracks(it) } ?: Result.failure<List<OnlineTrack>>(Exception("Entre no Spotify novamente.")) } else null
    val lists = if (tab == "Playlists" && playlist == null) {
        var st by remember { mutableStateOf<List<OnlinePlaylist>?>(null) }
        var err by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(vm.spotifyConnected) {
            val token = vm.spotifyToken()
            if (token == null) err = "Entre no Spotify novamente." else SpotifyApi.playlists(token).onSuccess { st = it }.onFailure { err = it.message }
        }
        st to err
    } else null
    val plItems = playlist?.let { pl ->
        rememberLoad(pl.id, cacheKey = "sp_pl_${pl.id}") { vm.spotifyToken()?.let { SpotifyApi.playlistItems(it, pl.id) } ?: Result.failure<List<OnlineTrack>>(Exception("Entre no Spotify novamente.")) }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp + bottomInset)
    ) {
        item { OnlineHeader(vm, "Biblioteca", if (spotify) "Spotify e suas salvas" else "Suas músicas salvas", onChangeMode) }
        item { OnlineMessage(vm) }
        if (tabs.size > 1) {
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tabs.forEach { name -> WChip(name, tab == name, onClick = { tab = name; playlist = null }) }
                }
            }
        }
        when {
            tab == "Salvas" -> {
                if (vm.onlineFavs.isEmpty()) {
                    item { EmptyState(Icons.Default.FavoriteBorder, "Nada salvo ainda", "Toque no coração de uma música para guardá-la aqui.") }
                }
                itemsIndexed(vm.onlineFavs, key = { i, t -> "${t.key}_$i" }) { i, t ->
                    OnlineTrackRow(t, true, onPlay = { vm.playOnline(context, vm.onlineFavs, i) }, onFav = { vm.toggleOnlineFav(t) })
                }
            }
            tab == "Curtidas" && liked != null -> {
                item { TrackSection(vm, "Músicas curtidas", liked, limit = 50) }
            }
            tab == "Playlists" && playlist == null && lists != null -> {
                lists.second?.let { e -> item { Text(e, color = c.danger, fontSize = 14.sp, modifier = Modifier.padding(top = 16.dp, start = 6.dp)) } }
                if (lists.first == null && lists.second == null) item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = c.accent) } }
                itemsIndexed(lists.first.orEmpty(), key = { i, p -> "${p.id}_$i" }) { _, p ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable { playlist = p }.padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RemoteImage(p.imageUrl, 58.dp, 16.dp)
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(p.name, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${p.total} músicas", color = c.muted, fontSize = 13.sp)
                        }
                        Icon(Icons.Default.PlaylistPlay, null, tint = c.muted)
                    }
                }
            }
            tab == "Playlists" && playlist != null && plItems != null -> {
                item {
                    Text(
                        "← ${playlist?.name ?: ""}", color = c.accent, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 14.dp).clip(RoundedCornerShape(12.dp)).clickable { playlist = null }.padding(8.dp)
                    )
                }
                item { TrackSection(vm, "", plItems, limit = 200) }
            }
        }
    }
}
