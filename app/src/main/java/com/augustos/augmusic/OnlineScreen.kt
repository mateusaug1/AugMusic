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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val EXPLORE = listOf("Pop", "Rock", "Funk", "Sertanejo", "Hip Hop", "Eletrônica", "MPB", "Lo-fi", "Treino", "Relax", "Pagode", "Reggaeton")

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = WC.text, unfocusedTextColor = WC.text, cursorColor = WC.accent,
    focusedContainerColor = WC.surfaceHigh, unfocusedContainerColor = WC.surfaceHigh,
    focusedBorderColor = WC.accent, unfocusedBorderColor = Color.Transparent
)

private class LoadState(val tracks: List<OnlineTrack>, val loading: Boolean, val error: String?)

@Composable
private fun rememberLoad(vararg keys: Any?, loader: suspend () -> Result<List<OnlineTrack>>): LoadState {
    var st by remember(*keys) { mutableStateOf(LoadState(emptyList(), true, null)) }
    LaunchedEffect(*keys) {
        loader()
            .onSuccess { list -> st = LoadState(list, false, null) }
            .onFailure { e -> st = LoadState(emptyList(), false, e.message ?: "Falha ao carregar.") }
    }
    return st
}

@Composable
private fun OnlineHeader(title: String, subtitle: String, onChangeMode: () -> Unit) {
    val c = WC
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp, top = 4.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, color = c.text, fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
            Text(subtitle, color = c.muted, fontSize = 15.sp)
        }
        GlassButton(onClick = onChangeMode, prominent = false) {
            Icon(Icons.Default.PhoneAndroid, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Modo")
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
private fun YoutubeKeyCard(vm: MainViewModel) {
    val c = WC
    var keyInput by remember { mutableStateOf(vm.youtubeKey) }
    Column(
        Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(30.dp))
            .background(c.surface.copy(alpha = if (c.dark) 0.85f else 0.95f)).padding(20.dp)
    ) {
        Text("Chave da API do YouTube", color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(
            "A busca usa a YouTube Data API oficial. Quem compila o app pode embutir a chave (YOUTUBE_API_KEY) para ninguém digitar. " +
                "Sem isso, cole uma chave gratuita do Google Cloud Console (YouTube Data API v3). Ela fica cifrada neste aparelho.",
            color = c.muted, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
        )
        OutlinedTextField(
            value = keyInput, onValueChange = { keyInput = it }, singleLine = true, label = { Text("Chave de API") },
            shape = RoundedCornerShape(22.dp), colors = fieldColors(), modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        GlassButton(onClick = { vm.saveYoutubeKey(keyInput) }, modifier = Modifier.fillMaxWidth()) { Text("Salvar chave") }
    }
}

@Composable
private fun OnlineTrackRow(t: OnlineTrack, fav: Boolean, subtitleExtra: String? = null, onPlay: () -> Unit, onFav: () -> Unit, onMore: () -> Unit) {
    val c = WC
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable(onClick = onPlay).padding(vertical = 5.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RemoteImage(t.imageUrl, 58.dp, 16.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(t.title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(t.artist.takeIf { it.isNotBlank() }, t.durationMs.takeIf { it > 0L }?.let { formatDuration(it) }, subtitleExtra).joinToString(" · "),
                color = c.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Box(Modifier.size(42.dp).clip(CircleShape).clickable(onClick = onFav), contentAlignment = Alignment.Center) {
            Icon(if (fav) Icons.Default.Favorite else Icons.Default.FavoriteBorder, if (fav) "Remover das salvas" else "Salvar", tint = if (fav) c.accent else c.muted, modifier = Modifier.size(21.dp))
        }
        Box(Modifier.size(42.dp).clip(CircleShape).clickable(onClick = onMore), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.MoreVert, "Mais opções", tint = c.muted, modifier = Modifier.size(21.dp))
        }
    }
}

@Composable
private fun SheetAction(icon: ImageVector, label: String, destructive: Boolean = false, onClick: () -> Unit) {
    val c = WC
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick).padding(vertical = 14.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (destructive) c.danger else c.accentFg)
        Spacer(Modifier.width(16.dp))
        Text(label, color = if (destructive) c.danger else c.text, fontSize = 17.sp)
    }
}

/** Ações de uma faixa (fila, playlist, abrir no app). [extra] adiciona uma ação própria da tela (ex.: tirar da playlist). */
@Composable
private fun OnlineTrackSheet(vm: MainViewModel, t: OnlineTrack, extraLabel: String? = null, onExtra: (() -> Unit)? = null, onDismiss: () -> Unit) {
    val c = WC
    val context = LocalContext.current
    var addOpen by remember { mutableStateOf(false) }
    if (addOpen) { AddToPlaylistSheet(vm, t) { addOpen = false; onDismiss() }; return }
    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = false) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                RemoteImage(t.imageUrl, 62.dp, 18.dp)
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(t.title, color = c.text, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(t.artist, color = c.muted, fontSize = 14.sp, maxLines = 1)
                }
            }
            SheetAction(Icons.Default.QueueMusic, "Tocar a seguir") { vm.ytPlayNext(t); context.toast("Vai tocar a seguir"); onDismiss() }
            SheetAction(Icons.Default.Add, "Adicionar à fila") { vm.ytEnqueue(t); context.toast("Adicionada à fila"); onDismiss() }
            SheetAction(Icons.Default.PlaylistAdd, "Adicionar à playlist") { addOpen = true }
            SheetAction(Icons.Default.PlayArrow, "Abrir no YouTube Music") { openOnlineTrack(context, t); onDismiss() }
            if (extraLabel != null && onExtra != null) SheetAction(Icons.Default.Delete, extraLabel, destructive = true) { onExtra(); onDismiss() }
        }
    }
}

@Composable
private fun PlayAllRow(list: List<OnlineTrack>, vm: MainViewModel) {
    if (list.isEmpty()) return
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassButton(onClick = { vm.playOnline(list, 0) }, modifier = Modifier.weight(1f)) {
            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(6.dp)); Text("Tocar")
        }
        GlassButton(onClick = { vm.playOnline(list.shuffled(), 0) }, prominent = false, modifier = Modifier.weight(1f)) {
            Icon(Icons.Default.Shuffle, null, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(6.dp)); Text("Aleatório")
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = WC.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp, top = 22.dp, bottom = 6.dp))
}

// ------------------------------------------------------------------ Início online

@Composable
internal fun OnlineHome(vm: MainViewModel, onChangeMode: () -> Unit, onOpenSearch: (String) -> Unit) {
    val c = WC
    val bottomInset = LocalBottomInset.current
    val needKey = vm.ytKey.isBlank()
    var sheet by remember { mutableStateOf<OnlineTrack?>(null) }
    val region = remember { Locale.getDefault().country.ifBlank { "BR" } }

    val recent = remember(vm.onlineHistory) { vm.onlineHistory.map { it.track }.distinctBy { it.id }.take(12) }
    val top = remember(vm.onlineHistory) {
        vm.onlineHistory.groupBy { it.track.id }.entries.sortedByDescending { it.value.size }.take(10).map { it.value.first().track }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp + bottomInset)
    ) {
        item { OnlineHeader("Início", "YouTube Music · sem login", onChangeMode) }
        item { OnlineMessage(vm) }
        if (needKey) item { YoutubeKeyCard(vm) }

        if (recent.isNotEmpty()) {
            item { SectionLabel("Tocadas recentemente") }
            itemsIndexed(recent.take(6), key = { i, t -> "r_${t.id}_$i" }) { i, t ->
                OnlineTrackRow(t, vm.isOnlineFav(t), onPlay = { vm.playOnline(recent, i) }, onFav = { vm.toggleOnlineFav(t) }, onMore = { sheet = t })
            }
        }
        if (top.size >= 3) {
            item { SectionLabel("Suas mais ouvidas") }
            itemsIndexed(top.take(5), key = { i, t -> "t_${t.id}_$i" }) { i, t ->
                OnlineTrackRow(t, vm.isOnlineFav(t), onPlay = { vm.playOnline(top, i) }, onFav = { vm.toggleOnlineFav(t) }, onMore = { sheet = t })
            }
        }
        if (vm.onlineFavs.isNotEmpty()) {
            item { SectionLabel("Suas salvas") }
            itemsIndexed(vm.onlineFavs.take(4), key = { i, t -> "f_${t.id}_$i" }) { i, t ->
                OnlineTrackRow(t, true, onPlay = { vm.playOnline(vm.onlineFavs, i) }, onFav = { vm.toggleOnlineFav(t) }, onMore = { sheet = t })
            }
        }
        if (!needKey) {
            item {
                Column {
                    SectionLabel("Explorar")
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EXPLORE.forEach { g -> WChip(g, false, onClick = { onOpenSearch("$g músicas") }) }
                    }
                }
            }
            item {
                val trending = rememberLoad(vm.ytKey, region) { YouTubeApi.trending(vm.ytKey, region) }
                Column {
                    SectionLabel("Em alta na música")
                    if (trending.loading) Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = c.accent, modifier = Modifier.size(28.dp)) }
                    trending.error?.let { Text(it, color = c.danger, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp)) }
                    PlayAllRow(trending.tracks, vm)
                    trending.tracks.forEachIndexed { i, t ->
                        OnlineTrackRow(t, vm.isOnlineFav(t), onPlay = { vm.playOnline(trending.tracks, i) }, onFav = { vm.toggleOnlineFav(t) }, onMore = { sheet = t })
                    }
                }
            }
        }
    }
    sheet?.let { OnlineTrackSheet(vm, it) { sheet = null } }
}

// ------------------------------------------------------------------ Pesquisa online

@Composable
internal fun OnlineSearch(vm: MainViewModel, onChangeMode: () -> Unit) {
    val c = WC
    val scope = rememberCoroutineScope()
    val bottomInset = LocalBottomInset.current
    var query by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<OnlineTrack>>(emptyList()) }
    var sheet by remember { mutableStateOf<OnlineTrack?>(null) }
    val needKey = vm.ytKey.isBlank()

    fun run(q: String) {
        val text = q.trim()
        if (text.isEmpty() || vm.ytKey.isBlank()) return
        query = text
        vm.addSearch(text)
        scope.launch {
            loading = true; error = null
            YouTubeApi.search(vm.ytKey, text, musicOnly = vm.youtubeMode == "music")
                .onSuccess { results = it; if (it.isEmpty()) error = "Nenhum resultado para \"$text\"." }
                .onFailure { error = it.message ?: "Falha na busca." }
            loading = false
        }
    }

    // buscas pedidas por outras telas (ex.: gênero no Início)
    LaunchedEffect(vm.pendingSearch) {
        vm.pendingSearch?.let { q -> vm.pendingSearch = null; run(q) }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp + bottomInset)
    ) {
        item { OnlineHeader("Pesquisar", "No YouTube Music", onChangeMode) }
        item { OnlineMessage(vm) }
        if (needKey) { item { YoutubeKeyCard(vm) }; return@LazyColumn }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                placeholder = { Text("Música, artista ou álbum", color = c.muted) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = c.muted) },
                shape = RoundedCornerShape(28.dp), colors = fieldColors(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { run(query) }),
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
            )
        }
        item {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                WChip("Músicas", vm.youtubeMode == "music", onClick = { vm.updateYoutubeMode("music") })
                WChip("Vídeos", vm.youtubeMode == "video", onClick = { vm.updateYoutubeMode("video") })
                Spacer(Modifier.weight(1f))
                GlassButton(onClick = { run(query) }) { Text("Pesquisar") }
            }
        }
        if (results.isEmpty() && !loading && vm.recentSearches.isNotEmpty()) {
            item {
                Column {
                    Row(Modifier.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.History, null, tint = c.muted, modifier = Modifier.size(20.dp))
                        Text("Buscas recentes", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 8.dp))
                        Text("Limpar", color = c.accentFg, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { vm.clearSearches() }.padding(8.dp))
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        vm.recentSearches.forEach { q -> WChip(q, false, onClick = { run(q) }) }
                    }
                }
            }
        }
        if (loading) item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = c.accent) } }
        error?.let { e -> item { Text(e, color = c.danger, fontSize = 14.sp, modifier = Modifier.padding(top = 16.dp, start = 6.dp)) } }
        if (results.isNotEmpty()) item { PlayAllRow(results, vm) }
        itemsIndexed(results, key = { i, t -> "${t.key}_$i" }) { i, t ->
            OnlineTrackRow(t, vm.isOnlineFav(t), onPlay = { vm.playOnline(results, i) }, onFav = { vm.toggleOnlineFav(t) }, onMore = { sheet = t })
        }
    }
    sheet?.let { OnlineTrackSheet(vm, it) { sheet = null } }
}

// ------------------------------------------------------------------ Biblioteca online

@Composable
private fun NamePlaylistSheet(title: String, initial: String, confirm: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    val c = WC
    var name by remember { mutableStateOf(initial) }
    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 26.dp)) {
            Text(title, color = c.text, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
            OutlinedTextField(
                value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Nome") },
                shape = RoundedCornerShape(22.dp), colors = fieldColors(), modifier = Modifier.fillMaxWidth()
            )
            GlassButton(onClick = { onConfirm(name); onDismiss() }, modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) { Text(confirm) }
        }
    }
}

@Composable
internal fun OnlineLibrary(vm: MainViewModel, onChangeMode: () -> Unit) {
    val c = WC
    val bottomInset = LocalBottomInset.current
    val tabs = listOf("Salvas", "Playlists", "Histórico", "Mais tocadas")
    var tab by rememberSaveable { mutableStateOf("Salvas") }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var sheet by remember { mutableStateOf<OnlineTrack?>(null) }
    var sheetRemove by remember { mutableStateOf<(() -> Unit)?>(null) }
    var creating by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.forLanguageTag("pt-BR")) }
    val curList = vm.onlinePlaylists.firstOrNull { it.id == openId }
    val counts = remember(vm.onlineHistory) {
        vm.onlineHistory.groupBy { it.track.id }.entries.sortedByDescending { it.value.size }.map { it.value.first().track to it.value.size }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp + bottomInset)
    ) {
        item { OnlineHeader("Biblioteca", "Tudo guardado só neste aparelho", onChangeMode) }
        item { OnlineMessage(vm) }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEach { name -> WChip(name, tab == name, onClick = { tab = name; openId = null }) }
            }
        }
        when (tab) {
            "Salvas" -> {
                if (vm.onlineFavs.isEmpty()) item { EmptyState(Icons.Default.FavoriteBorder, "Nada salvo ainda", "Toque no coração de uma música para guardá-la aqui.") }
                item { PlayAllRow(vm.onlineFavs, vm) }
                itemsIndexed(vm.onlineFavs, key = { i, t -> "${t.key}_$i" }) { i, t ->
                    OnlineTrackRow(t, true, onPlay = { vm.playOnline(vm.onlineFavs, i) }, onFav = { vm.toggleOnlineFav(t) }, onMore = { sheet = t; sheetRemove = null })
                }
            }
            "Playlists" -> {
                if (curList == null) {
                    item {
                        GlassButton(onClick = { creating = true }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text("Nova playlist")
                        }
                    }
                    if (vm.onlinePlaylists.isEmpty()) item { EmptyState(Icons.Default.QueueMusic, "Nenhuma playlist", "Crie uma e adicione músicas pelo menu ⋮ de qualquer faixa.") }
                    itemsIndexed(vm.onlinePlaylists, key = { _, p -> p.id }) { _, p ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable { openId = p.id }.padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(58.dp).clip(RoundedCornerShape(16.dp)).background(c.container), contentAlignment = Alignment.Center) {
                                if (p.tracks.isNotEmpty()) RemoteImage(p.tracks.first().imageUrl, 58.dp, 16.dp) else Icon(Icons.Default.QueueMusic, null, tint = c.onContainer)
                            }
                            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                                Text(p.name, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (p.tracks.size == 1) "1 faixa" else "${p.tracks.size} faixas", color = c.muted, fontSize = 13.sp)
                            }
                        }
                    }
                } else {
                    item {
                      Column {
                        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("← Playlists", color = c.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { openId = null }.padding(8.dp))
                            Spacer(Modifier.weight(1f))
                            GlassIconButton(onClick = { renaming = true }, icon = Icons.Default.Edit, contentDescription = "Renomear", size = 44.dp, iconSize = 22.dp)
                            Spacer(Modifier.width(8.dp))
                            GlassIconButton(onClick = { vm.deleteOnlinePlaylist(curList.id); openId = null }, icon = Icons.Default.Delete, contentDescription = "Excluir playlist", size = 44.dp, iconSize = 22.dp)
                        }
                        Text(curList.name, color = c.text, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp, top = 6.dp))
                      }
                    }
                    if (curList.tracks.isEmpty()) item { EmptyState(Icons.Default.QueueMusic, "Playlist vazia", "Adicione músicas pelo menu ⋮ de qualquer faixa.") }
                    item { PlayAllRow(curList.tracks, vm) }
                    itemsIndexed(curList.tracks, key = { i, t -> "${t.key}_$i" }) { i, t ->
                        OnlineTrackRow(t, vm.isOnlineFav(t), onPlay = { vm.playOnline(curList.tracks, i) }, onFav = { vm.toggleOnlineFav(t) },
                            onMore = { sheet = t; sheetRemove = { vm.removeFromPlaylist(curList.id, t) } })
                    }
                }
            }
            "Histórico" -> {
                if (vm.onlineHistory.isEmpty()) item { EmptyState(Icons.Default.History, "Sem histórico", "As músicas que você ouvir no modo Online aparecem aqui.") }
                else item {
                    Text(
                        "Limpar histórico", color = c.danger, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).clickable { vm.clearOnlineHistory() }.padding(8.dp)
                    )
                }
                val tracks = vm.onlineHistory.map { it.track }
                itemsIndexed(vm.onlineHistory.take(100), key = { i, h -> "${h.ts}_${h.track.id}_$i" }) { i, h ->
                    OnlineTrackRow(h.track, vm.isOnlineFav(h.track), subtitleExtra = dateFmt.format(Date(h.ts)),
                        onPlay = { vm.playOnline(tracks, i) }, onFav = { vm.toggleOnlineFav(h.track) }, onMore = { sheet = h.track; sheetRemove = null })
                }
            }
            else -> {
                if (counts.isEmpty()) item { EmptyState(Icons.Default.History, "Sem dados ainda", "Ouça músicas para montar o seu ranking.") }
                val tracks = counts.map { it.first }
                itemsIndexed(counts.take(50), key = { i, p -> "${p.first.id}_$i" }) { i, (t, n) ->
                    OnlineTrackRow(t, vm.isOnlineFav(t), subtitleExtra = if (n == 1) "1 play" else "$n plays",
                        onPlay = { vm.playOnline(tracks, i) }, onFav = { vm.toggleOnlineFav(t) }, onMore = { sheet = t; sheetRemove = null })
                }
            }
        }
    }
    sheet?.let { OnlineTrackSheet(vm, it, if (sheetRemove != null) "Tirar desta playlist" else null, sheetRemove) { sheet = null; sheetRemove = null } }
    if (creating) NamePlaylistSheet("Nova playlist", "", "Criar", { n -> openId = vm.createOnlinePlaylist(n) }) { creating = false }
    if (renaming && curList != null) NamePlaylistSheet("Renomear playlist", curList.name, "Salvar", { n -> vm.renamePlaylist(curList.id, n) }) { renaming = false }
}
