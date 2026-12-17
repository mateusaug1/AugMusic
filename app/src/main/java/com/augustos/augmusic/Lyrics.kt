package com.augustos.augmusic

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/** Estado das letras da faixa atual (montado no AppRoot). */
internal class LyricsUi(
    val plain: String? = null,
    val lines: List<LyricLine> = emptyList(),
    val loading: Boolean = false,
    val hunting: Boolean = false,
    val notFound: Boolean = false
) {
    val hasAny: Boolean get() = lines.isNotEmpty() || !plain.isNullOrBlank()
}

internal fun lyricsStyleLabel(style: String): String = when (style) {
    "focus" -> "Foco"
    "simple" -> "Simples"
    else -> "Wave"
}

internal fun nextLyricsStyle(style: String): String = when (style) {
    "wave" -> "focus"
    "focus" -> "simple"
    else -> "wave"
}

// ------------------------------------------------------------------ painel de letras (dentro do player)

@Composable
internal fun LyricsPanel(
    track: AudioTrack,
    ui: LyricsUi,
    settings: AppSettings,
    positionMs: Long,
    onSeek: (Long) -> Unit,
    onProvider: () -> Unit,
    onEnable: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = WC
    when {
        !settings.lyricsEnabled -> Column(
            modifier.padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("A exibição de letras está desativada.", color = c.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            GlassButton(onClick = onEnable) { Text("Ativar letras") }
        }
        ui.lines.isNotEmpty() -> SyncedLyrics(ui.lines, settings, positionMs, onSeek, modifier)
        !ui.plain.isNullOrBlank() -> PlainLyrics(ui.plain, settings, modifier)
        else -> LyricsEmpty(track, ui, onProvider, modifier)
    }
}

@Composable
internal fun SyncedLyrics(
    lines: List<LyricLine>,
    settings: AppSettings,
    positionMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier
) {
    val scale = settings.lyricsTextSize / 18f
    val pos = positionMs + settings.lyricsOffsetMs
    val active = lines.indexOfLast { it.timeMs <= pos }
    val listState = rememberLazyListState()
    val center = settings.lyricsAlign == "center"
    val style = settings.lyricsStyle

    BoxWithConstraints(modifier) {
        LaunchedEffect(active, lines) {
            if (active >= 0) listState.animateScrollToItem(active) else listState.scrollToItem(0)
        }
        LazyColumn(
            Modifier.fillMaxSize(), state = listState,
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = maxHeight * 0.16f, bottom = maxHeight * 0.7f)
        ) {
            itemsIndexed(lines) { i, line ->
                val d = abs(i - active)
                val target = when {
                    style == "simple" -> if (d == 0) 1f else 0.55f
                    d == 0 -> 1f
                    d == 1 -> 0.5f
                    d == 2 -> 0.36f
                    else -> 0.26f
                }
                val alpha by animateFloatAsState(target, tween(320), label = "lyricAlpha")
                val blurDp = if (style == "focus" && d > 0) (d.coerceAtMost(3) * 1.6f).dp else 0.dp
                Text(
                    line.text.ifBlank { "♪" },
                    color = Color.White.copy(alpha = alpha),
                    fontSize = (32f * scale).sp, lineHeight = (38f * scale).sp, fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    textAlign = if (center) TextAlign.Center else TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            onSeek((line.timeMs - settings.lyricsOffsetMs).coerceAtLeast(0L))
                        }
                        .padding(vertical = 10.dp)
                        .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier)
                )
            }
        }
    }
}

@Composable
private fun PlainLyrics(text: String, settings: AppSettings, modifier: Modifier) {
    val scale = settings.lyricsTextSize / 18f
    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp)) {
        Text(
            text, color = Color.White.copy(alpha = 0.92f),
            fontSize = (26f * scale).sp, lineHeight = (34f * scale).sp, fontWeight = FontWeight.Bold,
            textAlign = if (settings.lyricsAlign == "center") TextAlign.Center else TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(160.dp))
    }
}

@Composable
private fun BarsLoader(color: Color) {
    val t = rememberInfiniteTransition(label = "bars")
    Row(Modifier.height(22.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        listOf(0, 160, 320).forEach { delayMs ->
            val h by t.animateFloat(
                0.35f, 1f,
                infiniteRepeatable(tween(520, delayMillis = delayMs, easing = LinearEasing), RepeatMode.Reverse),
                label = "bar$delayMs"
            )
            Box(Modifier.width(5.dp).height((22f * h).dp).clip(RoundedCornerShape(3.dp)).background(color))
        }
    }
}

/** Sem letra: título centralizado, marca WMusic e o estado da busca ("Caçando cada palavra…"). */
@Composable
private fun LyricsEmpty(track: AudioTrack, ui: LyricsUi, onProvider: () -> Unit, modifier: Modifier) {
    val c = WC
    Column(
        modifier.padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            track.title, color = Color.White, fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis, letterSpacing = (-1).sp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            track.album.ifBlank { track.artist }, color = Color.White.copy(alpha = 0.6f), fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(26.dp))
        Text("WMusic", color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Black, letterSpacing = (-4).sp)
        Spacer(Modifier.height(22.dp))
        if (ui.loading || ui.hunting || !ui.notFound) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BarsLoader(Color.White.copy(alpha = 0.55f))
                Spacer(Modifier.width(14.dp))
                Text(
                    if (ui.hunting) "Caçando cada palavra…" else "Procurando a letra…",
                    color = Color.White.copy(alpha = 0.6f), fontSize = 19.sp
                )
            }
        } else {
            Text("Nenhuma letra encontrada para esta música.", color = Color.White.copy(alpha = 0.65f), fontSize = 17.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            GlassButton(onClick = onProvider) {
                Icon(Icons.Default.Subtitles, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pesquisar, colar ou importar")
            }
        }
    }
}

// ------------------------------------------------------------------ opções de letras

@Composable
private fun OptionButton(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    val c = WC
    Row(
        modifier.clip(RoundedCornerShape(28.dp)).background(c.surfaceHigh).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = c.text, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun OptionLine(icon: ImageVector, label: String, value: String, onClick: () -> Unit) {
    val c = WC
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = c.text, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(18.dp))
        Text(label, color = c.text, fontSize = 19.sp, modifier = Modifier.weight(1f))
        Text(value, color = c.muted, fontSize = 17.sp)
        Spacer(Modifier.width(6.dp))
        Icon(Icons.Default.ChevronRight, null, tint = c.muted)
    }
}

@Composable
internal fun LyricsOptionsSheet(
    settings: AppSettings,
    hasLyrics: Boolean,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onProvider: () -> Unit,
    onShare: () -> Unit,
    onHide: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = WC
    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 26.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(c.container), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Subtitles, null, tint = c.onContainer)
                }
                Spacer(Modifier.width(16.dp))
                Text("Opções de letras", color = c.text, fontSize = 24.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, "Fechar", tint = c.text)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OptionButton(Icons.Default.Subtitles, "Provedor", Modifier.weight(1f), onProvider)
                OptionButton(Icons.Default.Share, "Compartilhar", Modifier.weight(1f)) { if (hasLyrics) onShare() }
            }

            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tamanho do texto", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(16.dp))
                Text("${settings.lyricsTextSize * 100 / 18}%", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("A", color = c.muted, fontSize = 14.sp)
                Slider(
                    value = settings.lyricsTextSize.toFloat(),
                    onValueChange = { v -> onUpdate { it.copy(lyricsTextSize = v.toInt()) } },
                    valueRange = 12f..30f, colors = glassSliderColors(), modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                )
                Text("A", color = c.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }

            Text("Alinhamento", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("auto" to "Automático", "center" to "Centralizar").forEach { (key, label) ->
                    val sel = settings.lyricsAlign == key
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(28.dp))
                            .background(if (sel) c.accent else c.surfaceHigh)
                            .clickable { onUpdate { it.copy(lyricsAlign = key) } }
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (sel) c.onAccent else c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            OptionLine(Icons.Default.Palette, "Estilo da letra", lyricsStyleLabel(settings.lyricsStyle)) {
                onUpdate { it.copy(lyricsStyle = nextLyricsStyle(it.lyricsStyle)) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Timer, null, tint = c.text, modifier = Modifier.size(26.dp).padding(start = 6.dp))
                Spacer(Modifier.width(18.dp))
                Text("Sincronizar deslocamento", color = c.text, fontSize = 19.sp, modifier = Modifier.weight(1f))
                Text("${settings.lyricsOffsetMs} ms", color = c.muted, fontSize = 17.sp)
            }
            Slider(
                value = settings.lyricsOffsetMs.toFloat(),
                onValueChange = { v -> onUpdate { it.copy(lyricsOffsetMs = Math.round(v / 50f) * 50) } },
                valueRange = -3000f..3000f, colors = glassSliderColors()
            )
            Text(
                "Positivo adianta a letra; negativo atrasa. Toque numa linha para ir direto àquele trecho.",
                color = c.muted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 6.dp)
            )

            Spacer(Modifier.height(8.dp))
            OptionLine(Icons.Default.VisibilityOff, "Ocultar letras", "Voltar à capa", onHide)

            Spacer(Modifier.height(10.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(c.accent).clickable(onClick = onDismiss).padding(vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) { Text("Concluir", color = c.onAccent, fontSize = 19.sp, fontWeight = FontWeight.Bold) }
        }
    }
}
