package com.augustos.augmusic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.session.MediaController
import kotlinx.coroutines.launch

// ------------------------------------------------------------------ menu contextual da música

internal class TrackMenuActions(
    val onPlay: () -> Unit,
    val onQueue: () -> Unit,
    val onFavorite: () -> Unit,
    val onDetails: () -> Unit,
    val onShare: () -> Unit,
    val onEdit: () -> Unit,
    val onRingtone: () -> Unit,
    val onPlaylist: () -> Unit,
    val onLocate: () -> Unit,
    val onRemoveFromPlaylist: (() -> Unit)?,
    val onDelete: () -> Unit,
    val onPlayNext: () -> Unit = {},
    val onMix: () -> Unit = {},
    val onArtist: () -> Unit = {},
    val onAlbum: () -> Unit = {},
    val onVideo: () -> Unit = {},
    val onTimer: () -> Unit = {},
    val onSignal: () -> Unit = {}
)

@Composable
private fun QuickTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = WC
    Column(
        modifier.clip(RoundedCornerShape(28.dp))
            .background(if (active) c.container else c.surfaceHigh)
            .clickable(onClick = onClick)
            .padding(vertical = 18.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = if (active) c.onContainer else c.text, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(8.dp))
        Text(label, color = if (active) c.onContainer else c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MenuCell(
    icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier,
    destructive: Boolean = false, onClick: () -> Unit
) {
    val c = WC
    Row(
        modifier.clip(RoundedCornerShape(26.dp)).background(c.surface.copy(alpha = if (c.dark) 0.9f else 0.95f))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(if (destructive) c.danger.copy(alpha = 0.22f) else c.surfaceHigh),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = if (destructive) c.danger else c.text, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.width(14.dp))
        Text(
            label, color = if (destructive) c.danger else c.text, fontSize = 17.sp, maxLines = 2,
            overflow = TextOverflow.Ellipsis, lineHeight = 21.sp, modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TrackMenuSheet(
    track: AudioTrack,
    isFavorite: Boolean,
    actions: TrackMenuActions,
    onDismiss: () -> Unit
) {
    val c = WC
    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
            Row(Modifier.padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                ArtworkImage(track, Modifier.size(70.dp), RoundedCornerShape(22.dp), ArtSize.SMALL, elevated = true)
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Text(track.title, color = c.text, fontWeight = FontWeight.Bold, fontSize = 22.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, color = c.muted, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (track.album.isNotBlank()) {
                Row(Modifier.padding(start = 8.dp, top = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Album, null, tint = c.muted, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(track.album, color = c.muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(40.dp)).background(c.accent)
                    .clickable(onClick = actions.onMix).padding(horizontal = 22.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Shuffle, null, tint = c.onAccent, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(16.dp))
                Text("Iniciar um mix", color = c.onAccent, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Icon(Icons.Default.ArrowForward, null, tint = c.onAccent, modifier = Modifier.size(22.dp))
            }

            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickTile(
                    if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    if (isFavorite) "Favoritada" else "Favoritar", isFavorite, Modifier.weight(1f), actions.onFavorite
                )
                QuickTile(Icons.Default.QueuePlayNext, "Jogue a seguir", false, Modifier.weight(1f), actions.onPlayNext)
                QuickTile(Icons.Default.PlaylistAdd, "Adic. à lista", false, Modifier.weight(1f), actions.onPlaylist)
            }

            val cells = buildList<Triple<androidx.compose.ui.graphics.vector.ImageVector, String, () -> Unit>> {
                add(Triple(Icons.Default.PlayArrow, "Tocar agora", actions.onPlay))
                add(Triple(Icons.Default.Timer, "Temporizador", actions.onTimer))
                add(Triple(Icons.Default.QueueMusic, "Adicionar à fila", actions.onQueue))
                add(Triple(Icons.Default.Person, "Artista", actions.onArtist))
                add(Triple(Icons.Default.Album, "Álbum", actions.onAlbum))
                add(Triple(Icons.Default.OndemandVideo, "Vídeo de música", actions.onVideo))
                add(Triple(Icons.Default.Share, "Compartilhar", actions.onShare))
                add(Triple(Icons.Default.Edit, "Editar informações", actions.onEdit))
                add(Triple(Icons.Default.PlayCircle, "Definir como toque", actions.onRingtone))
                add(Triple(Icons.Default.FolderOpen, "Abrir localização", actions.onLocate))
                add(Triple(Icons.Default.Info, "Detalhes do arquivo", actions.onDetails))
                actions.onRemoveFromPlaylist?.let { add(Triple(Icons.Default.Close, "Remover desta playlist", it)) }
            }
            Spacer(Modifier.height(10.dp))
            cells.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pair.forEach { (icon, label, click) -> MenuCell(icon, label, Modifier.weight(1f), onClick = click) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            MenuCell(Icons.Default.GraphicEq, "Detalhes do áudio", Modifier.fillMaxWidth().padding(top = 3.dp), onClick = actions.onSignal)
            MenuCell(Icons.Default.Delete, "Excluir música (remove o arquivo)", Modifier.fillMaxWidth().padding(top = 9.dp), destructive = true, onClick = actions.onDelete)
            Spacer(Modifier.height(28.dp))
        }
    }
}

// ------------------------------------------------------------------ fila de reprodução

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QueueSheet(ps: PlayerState, controller: MediaController?, onDismiss: () -> Unit) {
    val c = WC
    GlassModalSheet(onDismiss = onDismiss) {
        val queue = ps.queue
        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Fila de reprodução", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = c.text)
                Text("${queue.size} faixas", color = c.muted, fontSize = 12.sp)
            }
            val hasNext = controller != null && ps.currentIndex in 0 until queue.size - 1
            if (hasNext) {
                GlassTextButton(onClick = {
                    controller?.removeMediaItems(ps.currentIndex + 1, queue.size)
                }) { Text("Limpar a seguir", color = c.accentFg) }
            }
        }
        if (controller == null || queue.isEmpty()) {
            Text("A fila está vazia.", Modifier.padding(22.dp), color = c.muted)
        } else {
            val listState = rememberLazyListState(
                initialFirstVisibleItemIndex = (ps.currentIndex - 2).coerceIn(0, queue.lastIndex)
            )
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 460.dp), state = listState) {
                itemsIndexed(queue) { index, item ->
                    val current = index == ps.currentIndex
                    GlassRowItem(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        selected = current,
                        contentPadding = PaddingValues(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        onClick = { controller.seekToDefaultPosition(index); controller.play() }
                    ) {
                        Icon(Icons.Default.MusicNote, null, tint = if (current) c.accentFg else c.muted)
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (current) c.accentFg else c.text, fontWeight = if (current) FontWeight.Bold else FontWeight.Normal)
                            Text(item.artist, color = c.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (!current) {
                            IconButton(onClick = { controller.removeMediaItem(index) }) {
                                Icon(Icons.Default.Close, "Remover da fila", tint = c.muted)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ------------------------------------------------------------------ letras

private enum class LyricsMode { VIEW, SEARCH, EDIT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LyricsSheet(
    track: AudioTrack,
    settings: AppSettings,
    lyrics: String?,
    loading: Boolean,
    hasSaved: Boolean,
    hasPickedFile: Boolean,
    onSave: suspend (plain: String, synced: String?) -> Unit,
    onDelete: suspend () -> Unit,
    onPickFile: () -> Unit,
    onClearPickedFile: () -> Unit,
    onEnable: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = WC
    val scope = rememberCoroutineScope()
    var mode by remember(track.id) { mutableStateOf(LyricsMode.VIEW) }
    var draft by remember(track.id) { mutableStateOf("") }
    var searching by remember(track.id) { mutableStateOf(false) }
    var results by remember(track.id) { mutableStateOf<List<LyricsCandidate>?>(null) }
    var error by remember(track.id) { mutableStateOf<String?>(null) }

    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp)) {
            Text("Letra", color = c.muted, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Text(track.title, color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = c.muted, fontSize = 13.sp, maxLines = 1)
            Spacer(Modifier.height(12.dp))

            if (!settings.lyricsEnabled) {
                Text("A exibição de letras está desativada.", color = c.muted)
                GlassTextButton(onClick = onEnable) { Text("Ativar letras", color = c.accentFg) }
            } else when (mode) {
                LyricsMode.VIEW -> {
                    Column(Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 380.dp).verticalScroll(rememberScrollState())) {
                        when {
                            loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = c.accent)
                                Spacer(Modifier.width(10.dp))
                                Text("Carregando…", color = c.muted)
                            }
                            lyrics != null -> Text(
                                lyrics, color = c.text,
                                fontSize = settings.lyricsTextSize.sp, lineHeight = (settings.lyricsTextSize * 1.5f).sp
                            )
                            else -> Text(
                                "Nenhuma letra encontrada para esta música.\n\n" +
                                    "Você pode pesquisar online, colar a letra, ou escolher um arquivo .lrc/.txt. " +
                                    "A letra fica salva no app e associada a esta faixa.",
                                color = c.muted
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (settings.lyricsOnlineSearch) {
                        MenuRow(Icons.Default.Cloud, "Pesquisar online", "Busca no LRCLIB (usa a internet)") {
                            mode = LyricsMode.SEARCH
                            if (results == null && !searching) {
                                searching = true; error = null
                                scope.launch {
                                    val r = LrcLib.search(track)
                                    searching = false
                                    r.onSuccess { results = it }
                                    r.onFailure { error = "Não foi possível pesquisar: ${it.message ?: "sem conexão"}" }
                                }
                            }
                        }
                    }
                    MenuRow(Icons.Default.ContentPaste, "Colar ou editar letra") {
                        draft = lyrics.orEmpty(); mode = LyricsMode.EDIT
                    }
                    MenuRow(Icons.Default.Subtitles, "Escolher arquivo .lrc / .txt", onClick = onPickFile)
                    if (hasPickedFile) MenuRow(Icons.Default.Close, "Desvincular arquivo escolhido", onClick = onClearPickedFile)
                    if (hasSaved) MenuRow(Icons.Default.Delete, "Remover letra salva", destructive = true) {
                        scope.launch { onDelete() }
                    }
                }

                LyricsMode.SEARCH -> {
                    Text("Resultados", color = c.text, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Column(Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 400.dp).verticalScroll(rememberScrollState())) {
                        when {
                            searching -> Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = c.accent)
                                Spacer(Modifier.width(10.dp)); Text("Pesquisando…", color = c.muted)
                            }
                            error != null -> Text(error!!, color = c.danger)
                            results.isNullOrEmpty() -> Text("Nenhuma letra encontrada online para esta música.", color = c.muted)
                            else -> results!!.forEach { cand ->
                                Column(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            scope.launch {
                                                onSave(cand.plain, cand.synced)
                                                mode = LyricsMode.VIEW
                                            }
                                        }
                                        .padding(vertical = 10.dp, horizontal = 4.dp)
                                ) {
                                    Text("${cand.title} — ${cand.artist}", color = c.text, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val dur = if (cand.durationSec > 0) " · ${formatDuration(cand.durationSec * 1000L)}" else ""
                                    Text(
                                        cand.album + dur + (if (cand.synced != null) " · com versão sincronizada (exibida como texto)" else ""),
                                        color = c.muted, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                                    )
                                    Text(cand.plain.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty(), color = c.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    GlassTextButton(onClick = { mode = LyricsMode.VIEW }) { Text("Voltar", color = c.accentFg) }
                }

                LyricsMode.EDIT -> {
                    OutlinedTextField(
                        value = draft, onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 360.dp),
                        placeholder = { Text("Cole a letra aqui") },
                        shape = RoundedCornerShape(20.dp),
                        colors = glassTextFieldColors()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        GlassTextButton(onClick = { mode = LyricsMode.VIEW }) { Text("Cancelar", color = c.muted) }
                        GlassTextButton(
                            enabled = draft.isNotBlank(),
                            onClick = { scope.launch { onSave(draft, null); mode = LyricsMode.VIEW } }
                        ) { Text("Salvar", color = c.accentFg) }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}
