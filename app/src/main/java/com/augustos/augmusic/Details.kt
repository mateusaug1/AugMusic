package com.augustos.augmusic

import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

// ------------------------------------------------------------------ velocidade

private val SPEED_PRESETS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

private fun fmtSpeed(v: Float): String = String.format(Locale.ROOT, "%.2f", v).trimEnd('0').trimEnd('.').let { if (it.contains('.')) it else "$it.0" }

@Composable
private fun RoundStep(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    val c = WC
    Box(
        Modifier.size(54.dp).clip(CircleShape).background(c.onContainer.copy(alpha = 0.22f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, desc, tint = c.onContainer, modifier = Modifier.size(28.dp)) }
}

@Composable
internal fun SpeedSheet(
    speed: Float,
    pitch: Float,
    trackDurationMs: Long,
    onChange: (speed: Float, keepPitch: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val c = WC
    var sp by remember { mutableFloatStateOf(speed) }
    var keep by remember { mutableStateOf(abs(pitch - 1f) < 0.01f) }
    fun apply(v: Float, k: Boolean = keep) {
        val r = (Math.round(v.coerceIn(0.25f, 3f) * 20f) / 20f)
        sp = r
        onChange(r, k)
    }

    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 26.dp)) {
            Text("Velocidade de reprodução", color = c.text, fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
            Text("Vale para todas as músicas até você mudar.", color = c.muted, fontSize = 15.sp)
            Spacer(Modifier.height(16.dp))

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp)).background(c.container).padding(horizontal = 18.dp, vertical = 22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundStep(Icons.Default.Remove, "Diminuir") { apply(sp - 0.05f) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${fmtSpeed(sp)}×", color = c.onContainer, fontSize = 52.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.5).sp)
                    if (trackDurationMs > 0L) {
                        Text(
                            "${formatDuration(trackDurationMs)} → ${formatDuration((trackDurationMs / sp).toLong())}",
                            color = c.onContainer.copy(alpha = 0.75f), fontSize = 15.sp, fontWeight = FontWeight.Medium
                        )
                    }
                }
                RoundStep(Icons.Default.Add, "Aumentar") { apply(sp + 0.05f) }
            }

            Slider(
                value = sp, onValueChange = { apply(it) }, valueRange = 0.25f..3f, steps = 54,
                colors = glassSliderColors(), modifier = Modifier.padding(top = 10.dp)
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
                Text("0.25×", color = c.muted, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                Text("3.0×", color = c.muted, fontSize = 13.sp)
            }

            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SPEED_PRESETS.forEach { p ->
                    WChip("${fmtSpeed(p)}×", abs(sp - p) < 0.01f, onClick = { apply(p) })
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp).clip(RoundedCornerShape(26.dp)).background(c.surfaceHigh)
                    .clickable { keep = !keep; apply(sp, keep) }.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Manter o tom original", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (keep) "A voz continua natural em qualquer velocidade." else "Desligado: o tom sobe e desce junto, como numa fita.",
                        color = c.muted, fontSize = 13.sp
                    )
                }
                Switch(checked = keep, onCheckedChange = { keep = it; apply(sp, it) }, colors = glassSwitchColors())
            }

            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton(onClick = { apply(1f) }, prominent = false, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Restore, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Voltar a 1.0×")
                }
                GlassButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Concluir") }
            }
        }
    }
}

// ------------------------------------------------------------------ detalhes do arquivo

private class DetailItem(val label: String, val value: String)

private class ProbeInfo(val bitrate: Int?, val sampleRate: Int?, val bits: Int?, val mime: String?)

@Composable
private fun DetailSection(title: String, items: List<DetailItem>, onCopy: (String) -> Unit) {
    val c = WC
    if (items.isEmpty()) return
    Text(title, color = c.accent, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp, top = 20.dp, bottom = 8.dp))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.surface.copy(alpha = if (c.dark) 0.9f else 0.95f))) {
        items.forEachIndexed { i, item ->
            Column(
                Modifier.fillMaxWidth().clickable { onCopy(item.value) }.padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(item.label, color = c.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(item.value, color = c.text, fontSize = 17.sp, modifier = Modifier.padding(top = 2.dp))
            }
            if (i < items.lastIndex) Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(1.dp).background(c.muted.copy(alpha = 0.12f)))
        }
    }
}

@Composable
internal fun FileDetailsSheet(
    track: AudioTrack,
    ps: PlayerState,
    playCount: Int,
    lastPlayedMs: Long?,
    isFavorite: Boolean,
    playlists: List<String>,
    hasLyrics: Boolean,
    onDismiss: () -> Unit
) {
    val c = WC
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("pt-BR")) }
    val copy: (String) -> Unit = { text ->
        clipboard.setText(AnnotatedString(text))
        context.toast("Copiado")
    }

    // leitura real do cabeçalho do arquivo (fora da thread principal)
    val probe by produceState<ProbeInfo?>(initialValue = null, track.id) {
        value = withContext(Dispatchers.IO) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(context, android.net.Uri.parse(track.uri.toString()))
                val sr = if (Build.VERSION.SDK_INT >= 31) r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() else null
                val bits = if (Build.VERSION.SDK_INT >= 31) r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITS_PER_SAMPLE)?.toIntOrNull() else null
                ProbeInfo(
                    bitrate = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull(),
                    sampleRate = sr, bits = bits,
                    mime = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                )
            } catch (_: Exception) {
                null
            } finally {
                runCatching { r.release() }
            }
        }
    }
    val live = if (ps.currentMediaId == track.id) ps.audioFormat else null

    val path = track.path
    val fileName = path?.substringAfterLast('/')
    val folder = path?.substringBeforeLast('/', "")?.takeIf { it.isNotBlank() }
    val format = codecLabel(track, live) ?: track.mimeType?.substringAfterLast('/')?.uppercase() ?: "Desconhecido"

    val ident = buildList {
        add(DetailItem("Título", track.title))
        add(DetailItem("Artista", track.artist))
        add(DetailItem("Álbum", track.album.ifBlank { "—" }))
        if (track.albumArtist.isNotBlank()) add(DetailItem("Artista do álbum", track.albumArtist))
        if (track.genre.isNotBlank()) add(DetailItem("Gênero", track.genre))
        if (track.year > 0) add(DetailItem("Ano", track.year.toString()))
        if (track.composer.isNotBlank()) add(DetailItem("Compositor", track.composer))
        if (track.trackNumber > 0) {
            val disc = track.trackNumber / 1000
            add(DetailItem("Faixa", (track.trackNumber % 1000).toString() + if (disc > 0) " · disco $disc" else ""))
        }
    }
    val file = buildList {
        fileName?.let { add(DetailItem("Nome do arquivo", it)) }
        folder?.let { add(DetailItem("Pasta", it)) }
        path?.let { add(DetailItem("Caminho completo", it)) }
        add(DetailItem("Formato", format))
        (probe?.mime ?: track.mimeType)?.let { add(DetailItem("Tipo MIME", it)) }
        add(DetailItem("Tamanho", "${formatBytes(track.size)} (${String.format(Locale("pt", "BR"), "%,d", track.size)} bytes)"))
        add(DetailItem("URI", track.uri.toString()))
        add(DetailItem("ID na biblioteca", track.id.toString()))
    }
    val audio = buildList {
        add(DetailItem("Duração", "${formatDuration(track.duration)} (${String.format(Locale("pt", "BR"), "%,d", track.duration)} ms)"))
        val realKbps = (probe?.bitrate ?: live?.bitrate)?.takeIf { it > 0 }?.let { it / 1000 }
        if (realKbps != null) add(DetailItem("Taxa de bits", "$realKbps kbps"))
        if (track.duration > 0L && track.size > 0L) add(DetailItem("Taxa de bits média (tamanho ÷ duração)", "${track.size * 8L / track.duration} kbps"))
        (probe?.sampleRate ?: live?.sampleRate)?.takeIf { it > 0 }?.let { add(DetailItem("Taxa de amostragem", formatKhzLabel(it))) }
        probe?.bits?.takeIf { it > 0 }?.let { add(DetailItem("Profundidade de bits", "$it bit")) }
        live?.channels?.takeIf { it > 0 }?.let { add(DetailItem("Canais", when (it) { 1 -> "Mono"; 2 -> "Estéreo"; else -> "$it canais" })) }
    }
    val dates = buildList {
        add(DetailItem("Adicionada em", formatDateSeconds(track.dateAdded)))
        add(DetailItem("Modificada em", formatDateSeconds(track.dateModified)))
    }
    val inApp = buildList {
        add(DetailItem("Reproduções no WMusic", if (playCount == 0) "Nenhuma ainda" else playCount.toString()))
        lastPlayedMs?.let { add(DetailItem("Última reprodução", dateFmt.format(Date(it)))) }
        add(DetailItem("Favorita", if (isFavorite) "Sim" else "Não"))
        add(DetailItem("Playlists", if (playlists.isEmpty()) "Nenhuma" else playlists.joinToString(", ")))
        add(DetailItem("Letra salva no app", if (hasLyrics) "Sim" else "Não"))
    }

    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 26.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                ArtworkImage(track, Modifier.size(76.dp), RoundedCornerShape(24.dp), ArtSize.SMALL, elevated = true)
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Text("Detalhes do arquivo", color = c.muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(track.title, color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                    Text("$format · ${formatBytes(track.size)} · ${formatDuration(track.duration)}", color = c.muted, fontSize = 14.sp, maxLines = 1)
                }
            }
            Text("Toque em um item para copiar.", color = c.muted, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp, top = 10.dp))

            DetailSection("Identificação", ident, copy)
            DetailSection("Arquivo", file, copy)
            DetailSection("Áudio", audio, copy)
            DetailSection("Datas", dates, copy)
            DetailSection("No WMusic", inApp, copy)

            Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton(
                    onClick = {
                        val all = listOf("Identificação" to ident, "Arquivo" to file, "Áudio" to audio, "Datas" to dates, "No WMusic" to inApp)
                            .joinToString("\n\n") { (t, list) -> t + "\n" + list.joinToString("\n") { "${it.label}: ${it.value}" } }
                        copy(all)
                    },
                    prominent = false, modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copiar tudo")
                }
                GlassButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Fechar") }
            }
        }
    }
}

private fun formatKhzLabel(hz: Int): String =
    if (hz % 1000 == 0) "${hz / 1000} kHz" else String.format(Locale.ROOT, "%.1f kHz", hz / 1000.0)
