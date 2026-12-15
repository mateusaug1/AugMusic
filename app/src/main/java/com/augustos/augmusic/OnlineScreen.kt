package com.augustos.augmusic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.OpenInNew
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

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = WC.text, unfocusedTextColor = WC.text, cursorColor = WC.accent,
    focusedContainerColor = WC.surfaceHigh, unfocusedContainerColor = WC.surfaceHigh,
    focusedBorderColor = WC.accent, unfocusedBorderColor = Color.Transparent
)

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
private fun OnlineTrackRow(t: OnlineTrack, onClick: () -> Unit) {
    val c = WC
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick).padding(vertical = 7.dp, horizontal = 4.dp),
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
        Spacer(Modifier.width(8.dp))
        Icon(Icons.Default.OpenInNew, "Abrir no app", tint = c.accentFg, modifier = Modifier.size(22.dp))
    }
}

/** Início do modo Online: Spotify (conta) ou YouTube Music (busca). Tocar numa faixa abre o app oficial. */
@Composable
internal fun OnlineHome(vm: MainViewModel, onChangeMode: () -> Unit) {
    val c = WC
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bottomInset = LocalBottomInset.current
    val spotify = vm.onlineProvider == "spotify"

    var tab by rememberSaveable { mutableStateOf("Curtidas") }
    var query by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var tracks by remember { mutableStateOf<List<OnlineTrack>>(emptyList()) }
    var playlists by remember { mutableStateOf<List<OnlinePlaylist>>(emptyList()) }
    var openPlaylist by remember { mutableStateOf<OnlinePlaylist?>(null) }
    var clientIdInput by remember { mutableStateOf(vm.spotifyClientId) }
    var keyInput by remember { mutableStateOf(vm.youtubeKey) }

    fun search() {
        val q = query.trim()
        if (q.isEmpty()) return
        scope.launch {
            loading = true; error = null
            val r = if (spotify) {
                val token = vm.spotifyToken()
                if (token == null) Result.failure(Exception("Entre no Spotify novamente.")) else SpotifyApi.search(token, q)
            } else YouTubeApi.search(vm.youtubeKey, q)
            r.onSuccess { tracks = it; if (it.isEmpty()) error = "Nenhum resultado para \"$q\"." }
                .onFailure { error = it.message ?: "Falha na busca." }
            loading = false
        }
    }

    // carrega a biblioteca do Spotify conforme a aba
    LaunchedEffect(spotify, vm.spotifyConnected, tab, openPlaylist) {
        if (!spotify || !vm.spotifyConnected || tab == "Pesquisa") return@LaunchedEffect
        loading = true; error = null
        val token = vm.spotifyToken()
        if (token == null) { error = "Sessão expirada. Entre de novo."; loading = false; return@LaunchedEffect }
        val pl = openPlaylist
        when {
            tab == "Curtidas" -> SpotifyApi.likedTracks(token).onSuccess { tracks = it }.onFailure { error = it.message }
            pl != null -> SpotifyApi.playlistItems(token, pl.id).onSuccess { tracks = it }.onFailure { error = it.message }
            else -> SpotifyApi.playlists(token).onSuccess { playlists = it }.onFailure { error = it.message }
        }
        loading = false
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp + bottomInset)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp, top = 4.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(if (spotify) "Spotify" else "YouTube Music", color = c.text, fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
                    Text(
                        if (spotify) (if (vm.spotifyConnected) "Conectado${vm.spotifyUser?.let { " como $it" } ?: ""}" else "Entre para ver suas músicas")
                        else "Busque qualquer música · sem login",
                        color = c.muted, fontSize = 15.sp
                    )
                }
                GlassButton(onClick = onChangeMode, prominent = false) {
                    Icon(Icons.Default.Cloud, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Trocar")
                }
            }
        }

        vm.onlineMessage?.let { msg ->
            item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(22.dp)).background(c.container)
                        .clickable { vm.onlineMessage = null }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(msg, color = c.onContainer, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text("OK", color = c.onContainer, fontWeight = FontWeight.Bold)
                }
            }
        }

        // ------------------------------------------------ Spotify: login
        if (spotify && !vm.spotifyConnected) {
            item {
                SetupCard(
                    "Entrar no Spotify",
                    "O login é o oficial do Spotify (abre no navegador). Para isso, crie um app gratuito em developer.spotify.com, " +
                        "adicione o Redirect URI abaixo e cole aqui o Client ID. O WMusic não vê sua senha.\n\nRedirect URI: ${SpotifyApi.REDIRECT}"
                ) {
                    OutlinedTextField(
                        value = clientIdInput, onValueChange = { clientIdInput = it; vm.saveSpotifyClientId(it) },
                        singleLine = true, label = { Text("Client ID") }, shape = RoundedCornerShape(22.dp),
                        colors = fieldColors(), modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    GlassButton(onClick = { vm.startSpotifyLogin(context) }, modifier = Modifier.fillMaxWidth()) { Text("Entrar com o Spotify") }
                }
            }
            return@LazyColumn
        }

        // ------------------------------------------------ YouTube Music: chave
        if (!spotify && vm.youtubeKey.isBlank()) {
            item {
                SetupCard(
                    "Chave da API do YouTube",
                    "A busca usa a YouTube Data API oficial, que pede uma chave gratuita sua (Google Cloud Console > ativar " +
                        "\"YouTube Data API v3\" > Credenciais > Chave de API). Sem login."
                ) {
                    OutlinedTextField(
                        value = keyInput, onValueChange = { keyInput = it },
                        singleLine = true, label = { Text("Chave de API") }, shape = RoundedCornerShape(22.dp),
                        colors = fieldColors(), modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    GlassButton(onClick = { vm.saveYoutubeKey(keyInput) }, modifier = Modifier.fillMaxWidth()) { Text("Salvar chave") }
                }
            }
            return@LazyColumn
        }

        // ------------------------------------------------ busca
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                placeholder = { Text(if (spotify) "Pesquisar no Spotify" else "Pesquisar no YouTube Music", color = c.muted) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = c.muted) },
                shape = RoundedCornerShape(28.dp), colors = fieldColors(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { tab = "Pesquisa"; search() }),
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
            )
        }

        if (spotify) {
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Curtidas", "Playlists", "Pesquisa").forEach { name ->
                        WChip(name, tab == name, onClick = { tab = name; openPlaylist = null; tracks = emptyList(); error = null })
                    }
                }
            }
        } else {
            item {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassButton(onClick = { tab = "Pesquisa"; search() }, modifier = Modifier.weight(1f)) { Text("Pesquisar") }
                    Spacer(Modifier.width(10.dp))
                    GlassButton(onClick = { vm.saveYoutubeKey("") ; keyInput = "" }, prominent = false) { Text("Trocar chave") }
                }
            }
        }

        if (loading) item { Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = c.accent) } }
        error?.let { e -> item { Text(e, color = c.danger, fontSize = 14.sp, modifier = Modifier.padding(top = 16.dp, start = 6.dp)) } }

        if (spotify && tab == "Playlists" && openPlaylist == null) {
            itemsIndexed(playlists, key = { i, p -> "${p.id}_$i" }) { _, p ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable { openPlaylist = p; tracks = emptyList() }.padding(vertical = 7.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RemoteImage(p.imageUrl, 58.dp, 16.dp)
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(p.name, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${p.total} músicas", color = c.muted, fontSize = 13.sp)
                    }
                }
            }
        } else {
            if (spotify && tab == "Playlists") {
                item {
                    Text(
                        "← ${openPlaylist?.name ?: ""}", color = c.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp).clip(RoundedCornerShape(12.dp)).clickable { openPlaylist = null; tracks = emptyList() }.padding(8.dp)
                    )
                }
            }
            itemsIndexed(tracks, key = { i, t -> "${t.provider}_${t.id}_$i" }) { _, t ->
                OnlineTrackRow(t) { openOnlineTrack(context, t) }
            }
        }
    }
}
