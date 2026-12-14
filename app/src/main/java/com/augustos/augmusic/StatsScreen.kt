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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun InfoPill(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val c = WC
    Row(
        Modifier.clip(RoundedCornerShape(28.dp)).background(c.surfaceHigh).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = c.muted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = c.muted, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun MiniStat(value: String, label: String, modifier: Modifier) {
    val c = WC
    Column(
        modifier.clip(RoundedCornerShape(26.dp)).background(c.surface).padding(vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = c.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(label, color = c.muted, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StatsCard(title: String, subtitle: String? = null, content: @Composable () -> Unit) {
    val c = WC
    Column(
        Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(32.dp))
            .background(c.surface.copy(alpha = if (c.dark) 0.8f else 0.92f)).padding(vertical = 18.dp)
    ) {
        Text(title, color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp))
        if (subtitle != null) Text(subtitle, color = c.muted, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun RankRow(index: Int, track: AudioTrack?, title: String, subtitle: String, count: Int, onClick: (() -> Unit)?) {
    val c = WC
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("${index + 1}", color = c.accentFg, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp))
        if (track != null) ArtworkImage(track, Modifier.size(50.dp), RoundedCornerShape(15.dp))
        else CoverPlaceholder(Modifier.size(50.dp).clip(RoundedCornerShape(15.dp)))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, color = c.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(subtitle, color = c.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(if (count == 1) "1 play" else "$count plays", color = c.muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun StatsScreen(
    data: LibraryData,
    vm: MainViewModel,
    actions: AppActions,
    onWrapped: () -> Unit
) {
    val c = WC
    var periodName by rememberSaveable { mutableStateOf(StatsPeriod.WEEK.name) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val period = StatsPeriod.valueOf(periodName)
    val summary = remember(vm.playEvents, period) { buildStats(vm.playEvents, periodStart(period)) }
    val bottomInset = LocalBottomInset.current
    val artistRep = remember(data) { data.artists.associate { normKey(it.title) to it.rep } }
    val albumRep = remember(data) { data.albums.associate { normKey(it.title) to it.rep } }
    val empty = summary.plays == 0
    val dash = "—"

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp + bottomInset)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                InfoPill(Icons.Default.PhoneAndroid, "Neste aparelho")
                InfoPill(Icons.Default.Headphones, if (empty) "--" else formatListening(summary.listenedMs))
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatsPeriod.entries.forEach { p -> WChip(p.label, p == period, onClick = { periodName = p.name }) }
            }
        }

        // ---- cartão principal de plays
        item {
            Box(
                Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(36.dp))
                    .background(Brush.linearGradient(listOf(c.container, lerp(c.container, Color.Black, 0.35f))))
                    .padding(horizontal = 20.dp, vertical = 30.dp)
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (empty) dash else formatCount(summary.plays),
                        color = c.onContainer, fontSize = 52.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp
                    )
                    Text("Plays", color = c.onContainer.copy(alpha = 0.7f), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    Modifier.align(Alignment.CenterEnd).size(56.dp).clip(CircleShape)
                        .background(c.onContainer.copy(alpha = 0.25f)).clickable { showHistory = true },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.ArrowForward, "Histórico", tint = c.onContainer) }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniStat(if (empty) dash else formatCount(summary.tracks), "Músicas", Modifier.weight(1f))
                MiniStat(if (empty) dash else formatCount(summary.artists), "Artistas", Modifier.weight(1f))
                MiniStat(if (empty) dash else formatCount(summary.albums), "Álbuns", Modifier.weight(1f))
            }
        }

        // ---- Wrapped
        item {
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(30.dp))
                    .background(Brush.linearGradient(listOf(c.container2, c.container)))
                    .clickable(onClick = onWrapped).padding(horizontal = 18.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.GraphicEq, null, tint = Color.White)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("Wrapped ${java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)}", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Seu ano em música", color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp)
                }
                Icon(Icons.Default.ChevronRight, null, tint = Color.White)
            }
        }

        if (empty) {
            item {
                EmptyState(
                    Icons.Default.BarChart, "Sem reproduções neste período",
                    "Ouça músicas no WMusic e suas estatísticas aparecem aqui. Uma reprodução conta após cerca de metade da música.",
                    Modifier.padding(top = 18.dp)
                )
            }
            return@LazyColumn
        }

        // ---- atividade
        item {
            val max = (summary.last7.maxOrNull() ?: 0).coerceAtLeast(1)
            StatsCard("Atividade", "Reproduções nos últimos 7 dias" + if (summary.streakDays > 1) " · sequência de ${summary.streakDays} dias" else "") {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom
                ) {
                    summary.last7.forEachIndexed { i, v ->
                        val frac = (v.toFloat() / max).coerceIn(0f, 1f)
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (v > 0) "$v" else "", color = c.muted, fontSize = 12.sp, modifier = Modifier.height(18.dp))
                            Box(
                                Modifier.width(24.dp).height((12f + 84f * frac).dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (i == summary.last7.lastIndex) c.accent else c.container)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(summary.last7Labels[i], color = c.muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }

        // ---- top músicas
        if (summary.topTracks.isNotEmpty()) {
            item {
                val resolved = summary.topTracks.mapNotNull { r -> r.trackId?.let { data.byId[it] } }
                StatsCard("Músicas mais tocadas") {
                    summary.topTracks.take(5).forEachIndexed { i, r ->
                        val t = r.trackId?.let { data.byId[it] }
                        RankRow(i, t, r.title, r.subtitle, r.count, if (t != null) ({ actions.play(t, resolved) }) else null)
                    }
                }
            }
        }

        // ---- top artistas
        if (summary.topArtists.isNotEmpty()) {
            item {
                StatsCard("Artistas mais ouvidos") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(horizontal = 20.dp)) {
                        items(summary.topArtists, key = { it.key }) { r ->
                            val rep = artistRep[r.key]
                            Column(Modifier.width(104.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                if (rep != null) ArtistAvatar(rep, 92.dp)
                                else Box(Modifier.size(92.dp).clip(CircleShape).background(c.surfaceHigh))
                                Spacer(Modifier.height(8.dp))
                                Text(r.title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                                Text("${r.count} plays", color = c.muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // ---- top álbuns
        if (summary.topAlbums.isNotEmpty()) {
            item {
                StatsCard("Álbuns mais ouvidos") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(horizontal = 20.dp)) {
                        items(summary.topAlbums, key = { it.key }) { r ->
                            val rep = albumRep[normKey(r.title)]
                            Column(Modifier.width(112.dp)) {
                                if (rep != null) ArtworkImage(rep, Modifier.size(112.dp), RoundedCornerShape(22.dp), ArtSize.MEDIUM)
                                else CoverPlaceholder(Modifier.size(112.dp).clip(RoundedCornerShape(22.dp)))
                                Spacer(Modifier.height(8.dp))
                                Text(r.title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${r.count} plays", color = c.muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // ---- gêneros
        if (summary.topGenres.isNotEmpty()) {
            item {
                val total = summary.topGenres.sumOf { it.count }.coerceAtLeast(1)
                StatsCard("Gêneros") {
                    summary.topGenres.forEach { r ->
                        val frac = r.count.toFloat() / total
                        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                            Row {
                                Text(r.title, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                Text("${(frac * 100).toInt()}%", color = c.muted, fontSize = 14.sp)
                            }
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(c.surfaceHigh)) {
                                Box(Modifier.fillMaxWidth(frac.coerceAtLeast(0.03f)).height(10.dp).clip(CircleShape).background(c.accent))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHistory) {
        val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.forLanguageTag("pt-BR")) }
        GlassModalSheet(onDismiss = { showHistory = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
                Text("Histórico de reprodução", color = c.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("${formatCount(vm.playEvents.size)} reproduções registradas neste aparelho", color = c.muted, fontSize = 14.sp)
                Spacer(Modifier.height(12.dp))
                Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                    val recent = remember(vm.playEvents) { vm.playEvents.takeLast(60).reversed() }
                    if (recent.isEmpty()) {
                        Text("Nada por aqui ainda.", color = c.muted, modifier = Modifier.padding(vertical = 16.dp))
                    }
                    recent.forEach { e ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(e.title, color = c.text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(e.artist, color = c.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(fmt.format(Date(e.ts)), color = c.muted, fontSize = 12.sp)
                        }
                    }
                }
                if (vm.playEvents.isNotEmpty()) {
                    GlassTextButton(onClick = { confirmClear = true }) { Text("Limpar histórico", color = c.danger) }
                }
            }
        }
    }
    if (confirmClear) {
        ConfirmDialog(
            title = "Limpar histórico?",
            message = "Todas as estatísticas de escuta deste aparelho serão apagadas. Isso não pode ser desfeito.",
            confirmLabel = "Limpar",
            onConfirm = { vm.clearStats(); confirmClear = false; showHistory = false },
            onDismiss = { confirmClear = false }
        )
    }
}
