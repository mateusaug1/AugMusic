package com.augustos.augmusic

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ------------------------------------------------------------------ mini player online

/** Mini player: o vídeo (obrigatoriamente visível) fica à esquerda e os controles à direita. */
@Composable
internal fun OnlineMiniPlayer(host: YtHost, vm: MainViewModel, videoVisible: Boolean, onExpand: () -> Unit, modifier: Modifier = Modifier) {
    val c = WC
    val track = vm.ytCurrent ?: return
    val shape = RoundedCornerShape(30.dp)
    val progress = if (host.durMs > 0L) (host.posMs.toFloat() / host.durMs).coerceIn(0f, 1f) else 0f
    Column(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            .glass(shape, elevation = 14.dp, backdrop = true)
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 176.dp, height = 99.dp).clip(RoundedCornerShape(20.dp)).background(Color.Black)) {
                if (videoVisible) YtVideoView(host, Modifier.fillMaxSize())
                else RemoteImage(track.imageUrl, 99.dp, 0.dp, Modifier.fillMaxSize())
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onExpand)) {
                    Text(track.title, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
                    Text(track.artist, color = c.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassIconButton(onClick = { vm.ytPrevious() }, icon = Icons.Default.SkipPrevious, contentDescription = "Anterior", size = 38.dp, iconSize = 20.dp)
                    GlassIconButton(
                        onClick = { host.toggle() }, icon = if (host.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Tocar ou pausar", size = 46.dp, iconSize = 26.dp, prominent = true
                    )
                    GlassIconButton(onClick = { vm.ytAdvance(auto = false) }, icon = Icons.Default.SkipNext, contentDescription = "Próxima", size = 38.dp, iconSize = 20.dp)
                    GlassIconButton(onClick = { vm.closeYt() }, icon = Icons.Default.Close, contentDescription = "Fechar player", size = 34.dp, iconSize = 18.dp)
                }
            }
        }
        LinearProgressIndicator(
            progress = { progress }, color = c.accent, trackColor = c.surfaceHigh,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp, end = 4.dp).height(3.dp).clip(CircleShape)
        )
    }
}

// ------------------------------------------------------------------ player completo online

@Composable
private fun OptButton(icon: ImageVector, desc: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = WC
    Box(
        modifier.height(58.dp).clip(RoundedCornerShape(24.dp))
            .background(if (active) c.container else c.surfaceHigh).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, desc, tint = if (active) c.onContainer else c.text, modifier = Modifier.size(24.dp)) }
}

@Composable
internal fun OnlineFullPlayer(host: YtHost, vm: MainViewModel, onClose: () -> Unit) {
    // painel escuro, como o player local
    val outer = WC
    val dark = remember(outer.accent, outer.useGradients) { buildColors(true, outer.accent, outer.useGradients) }
    CompositionLocalProvider(LocalWColors provides dark) { OnlineFullPlayerBody(host, vm, onClose) }
}

@Composable
private fun OnlineFullPlayerBody(host: YtHost, vm: MainViewModel, onClose: () -> Unit) {
    val c = WC
    val context = LocalContext.current
    val track = vm.ytCurrent ?: run { LaunchedEffect(Unit) { onClose() }; return }
    var lyricsOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
    var showTimer by remember { mutableStateOf(false) }
    var seeking by remember { mutableStateOf(false) }
    var seekValue by remember { mutableStateOf(0f) }
    BackHandler { if (lyricsOpen) lyricsOpen = false else onClose() }

    val dur = (if (host.durMs > 0L) host.durMs else track.durationMs).coerceAtLeast(1L)
    val pos = if (seeking) seekValue.toLong() else host.posMs
    val lyrics by produceState(emptyList<LyricLine>(), track.id, lyricsOpen) {
        value = if (lyricsOpen) OnlineLyrics.fetch(track.title, track.artist, (dur / 1000L).toInt()) else emptyList()
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1B1018), Color(0xFF050505))))) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(onClick = onClose, icon = Icons.Default.KeyboardArrowDown, contentDescription = "Minimizar", size = 50.dp, iconSize = 28.dp)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("TOCANDO AGORA", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("YouTube Music · ${vm.ytIndex + 1} de ${vm.ytQueue.size}", color = c.muted, fontSize = 14.sp, maxLines = 1)
                }
                Box {
                    GlassIconButton(onClick = { menuOpen = true }, icon = Icons.Default.MoreVert, contentDescription = "Mais opções", size = 50.dp, iconSize = 24.dp)
                    DropdownMenu(
                        expanded = menuOpen, onDismissRequest = { menuOpen = false }, shape = GlassMenuShape,
                        containerColor = glassMenuContainer(), border = glassMenuBorder(), tonalElevation = 0.dp, shadowElevation = 18.dp
                    ) {
                        DropdownMenuItem(text = { Text("Adicionar à playlist") }, leadingIcon = { Icon(Icons.Default.PlaylistAdd, null, tint = c.accentFg) }, onClick = { menuOpen = false; showAdd = true })
                        DropdownMenuItem(text = { Text("Velocidade (${host.rate}×)") }, leadingIcon = { Icon(Icons.Default.Speed, null, tint = c.accentFg) }, onClick = { menuOpen = false; showSpeed = true })
                        DropdownMenuItem(text = { Text(if (vm.sleepAtMs > 0L) "Temporizador (ativo)" else "Temporizador") }, leadingIcon = { Icon(Icons.Default.Timer, null, tint = c.accentFg) }, onClick = { menuOpen = false; showTimer = true })
                        DropdownMenuItem(text = { Text("Abrir no YouTube Music") }, leadingIcon = { Icon(Icons.Default.PlayArrow, null, tint = c.accentFg) }, onClick = { menuOpen = false; openOnlineTrack(context, track) })
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            // o vídeo precisa ficar visível enquanto toca (regra do YouTube para players incorporados)
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(26.dp)).background(Color.Black)) {
                YtVideoView(host, Modifier.fillMaxSize())
            }
            host.error?.let { Text("$it Pulando para a próxima…", color = c.danger, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }

            if (lyricsOpen) {
                Box(Modifier.fillMaxWidth().height(260.dp).padding(top = 8.dp)) {
                    if (lyrics.isEmpty()) {
                        Text("Procurando a letra sincronizada…\n(nem toda música tem)", color = c.muted, fontSize = 16.sp, modifier = Modifier.align(Alignment.Center))
                    } else {
                        SyncedLyrics(lyrics, vm.settings, host.posMs, { ms -> host.seek(ms) }, Modifier.fillMaxSize())
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(track.title, color = c.text, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 28.sp)
                        Text(track.artist, color = c.text.copy(alpha = 0.62f), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    GlassIconButton(
                        onClick = { vm.toggleOnlineFav(track) },
                        icon = if (vm.isOnlineFav(track)) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Salvar", size = 54.dp, iconSize = 26.dp, tint = if (vm.isOnlineFav(track)) c.accent else c.text
                    )
                }
            }

            Slider(
                value = pos.toFloat().coerceIn(0f, dur.toFloat()),
                onValueChange = { seeking = true; seekValue = it },
                onValueChangeFinished = { host.seek(seekValue.toLong()); seeking = false },
                valueRange = 0f..dur.toFloat(), colors = glassSliderColors(), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Text(formatDuration(pos), color = c.text.copy(alpha = 0.78f), fontSize = 14.sp)
                Spacer(Modifier.weight(1f))
                Text("−" + formatDuration((dur - pos).coerceAtLeast(0L)), color = c.text.copy(alpha = 0.78f), fontSize = 14.sp)
            }

            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(onClick = { vm.ytPrevious() }, icon = Icons.Default.SkipPrevious, contentDescription = "Anterior", size = 64.dp, iconSize = 30.dp)
                Box(
                    Modifier.weight(1f).height(68.dp).clip(RoundedCornerShape(50)).background(c.accent).clickable { host.toggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (host.playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = c.onAccent, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (host.playing) "Pausar" else "Tocar", color = c.onAccent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
                GlassIconButton(onClick = { vm.ytAdvance(auto = false) }, icon = Icons.Default.SkipNext, contentDescription = "Próxima", size = 64.dp, iconSize = 30.dp)
            }

            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OptButton(Icons.Default.Shuffle, "Aleatório", vm.ytShuffle, Modifier.weight(1f)) { vm.ytToggleShuffle() }
                OptButton(if (vm.ytRepeat == 2) Icons.Default.RepeatOne else Icons.Default.Repeat, "Repetir", vm.ytRepeat != 0, Modifier.weight(1f)) { vm.ytCycleRepeat() }
                OptButton(Icons.Default.FormatQuote, "Letra", lyricsOpen, Modifier.weight(1f)) { lyricsOpen = !lyricsOpen }
                OptButton(Icons.Default.QueueMusic, "Fila", false, Modifier.weight(1f)) { showQueue = true }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showQueue) OnlineQueueSheet(vm) { showQueue = false }
    if (showAdd) AddToPlaylistSheet(vm, track) { showAdd = false }
    if (showSpeed) YtSpeedSheet(host) { showSpeed = false }
    if (showTimer) SleepTimerSheet(vm) { showTimer = false }
}

// ------------------------------------------------------------------ sheets

@Composable
internal fun OnlineQueueSheet(vm: MainViewModel, onDismiss: () -> Unit) {
    val c = WC
    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 20.dp)) {
            Text("Fila de reprodução", color = c.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("${vm.ytQueue.size} faixas · toque para tocar, ✕ para tirar", color = c.muted, fontSize = 14.sp, modifier = Modifier.padding(bottom = 10.dp))
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                vm.ytQueue.forEachIndexed { i, t ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(if (i == vm.ytIndex) c.container.copy(alpha = 0.6f) else Color.Transparent)
                            .clickable { vm.ytSelect(i) }.padding(vertical = 6.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RemoteImage(t.imageUrl, 48.dp, 12.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(t.title, color = if (i == vm.ytIndex) c.onContainer else c.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                            Text(t.artist, color = c.muted, fontSize = 12.sp, maxLines = 1)
                        }
                        Box(Modifier.size(40.dp).clip(CircleShape).clickable { vm.ytRemoveAt(i) }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Close, "Tirar da fila", tint = c.muted, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

/** Escolhe uma playlist (ou cria uma nova) para a faixa. As playlists ficam só neste aparelho. */
@Composable
internal fun AddToPlaylistSheet(vm: MainViewModel, track: OnlineTrack, onDismiss: () -> Unit) {
    val c = WC
    val context = LocalContext.current
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 24.dp)) {
            Text("Adicionar à playlist", color = c.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(track.title, color = c.muted, fontSize = 14.sp, maxLines = 1, modifier = Modifier.padding(bottom = 12.dp))
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                vm.onlinePlaylists.forEach { p ->
                    val has = p.tracks.any { it.key == track.key }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable {
                            if (!has) { vm.addToPlaylist(p.id, track); context.toast("Adicionada a \"${p.name}\"") }
                            onDismiss()
                        }.padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.QueueMusic, null, tint = c.accentFg)
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(p.name, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (has) "Já está nesta playlist" else "${p.tracks.size} faixas", color = c.muted, fontSize = 13.sp)
                        }
                    }
                }
            }
            if (creating) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Nome da playlist") },
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = c.text, unfocusedTextColor = c.text, cursorColor = c.accent,
                        focusedContainerColor = c.surfaceHigh, unfocusedContainerColor = c.surfaceHigh,
                        focusedBorderColor = c.accent, unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                GlassButton(
                    onClick = { vm.createOnlinePlaylist(name, track); context.toast("Playlist criada"); onDismiss() },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                ) { Text("Criar e adicionar") }
            } else {
                GlassButton(onClick = { creating = true }, prominent = false, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Nova playlist")
                }
            }
        }
    }
}

@Composable
private fun YtSpeedSheet(host: YtHost, onDismiss: () -> Unit) {
    val c = WC
    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 26.dp)) {
            Text("Velocidade", color = c.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("O player do YouTube aceita de 0.25× a 2×.", color = c.muted, fontSize = 14.sp, modifier = Modifier.padding(bottom = 12.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f).forEach { r ->
                    WChip("${r}×", host.rate == r, onClick = { host.changePlaybackRate(r) })
                }
            }
            GlassButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(top = 18.dp)) { Text("Concluir") }
        }
    }
}

@Composable
internal fun SleepTimerSheet(vm: MainViewModel, onDismiss: () -> Unit) {
    val c = WC
    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 26.dp)) {
            Text("Temporizador", color = c.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                if (vm.sleepAtMs > 0L) "A música pausa às ${java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(vm.sleepAtMs))}."
                else "Pausa a música depois de um tempo.",
                color = c.muted, fontSize = 14.sp, modifier = Modifier.padding(bottom = 12.dp)
            )
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 45, 60, 90).forEach { m ->
                    WChip("$m min", false, onClick = { vm.sleepAtMs = System.currentTimeMillis() + m * 60_000L; onDismiss() })
                }
            }
            if (vm.sleepAtMs > 0L) {
                GlassButton(onClick = { vm.sleepAtMs = 0L; onDismiss() }, prominent = false, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) { Text("Desligar temporizador") }
            }
        }
    }
}
