package com.augustos.augmusic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private fun dbLabel(v: Float): String {
    val r = Math.round(v)
    return if (r > 0) "+$r" else "$r"
}

@Composable
private fun CurveCard(bands: List<Float>, enabled: Boolean) {
    val c = WC
    val line = if (enabled) c.accent else c.muted
    Box(
        Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(28.dp)).background(c.surfaceHigh)
    ) {
        Canvas(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)) {
            if (bands.size < 2) return@Canvas
            val stepX = size.width / (bands.size - 1)
            fun yOf(v: Float) = size.height * (1f - (v.coerceIn(-12f, 12f) + 12f) / 24f)
            // linha central (0 dB)
            drawLine(c.muted.copy(alpha = 0.35f), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 2f)
            val path = Path()
            path.moveTo(0f, yOf(bands[0]))
            for (i in 1 until bands.size) {
                val x0 = (i - 1) * stepX
                val x1 = i * stepX
                val mid = (x0 + x1) / 2f
                path.cubicTo(mid, yOf(bands[i - 1]), mid, yOf(bands[i]), x1, yOf(bands[i]))
            }
            val fill = Path().apply {
                addPath(path)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(fill, Brush.verticalGradient(listOf(line.copy(alpha = 0.32f), Color.Transparent)))
            drawPath(path, line, style = Stroke(width = 6f))
        }
    }
}

@Composable
private fun EffectCard(title: String, value: Float, onChange: (Float) -> Unit) {
    val c = WC
    Column(
        Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(26.dp)).background(c.surfaceHigh)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("${value.toInt()}%", color = c.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = value, onValueChange = onChange, valueRange = 0f..100f, colors = glassSliderColors())
    }
}

/** Equalizador V22.2: curva ao vivo, presets em pílula, 10 faixas e efeitos. Edita só AudioEffects. */
@Composable
internal fun EqualizerDialog(onDismiss: () -> Unit) {
    val c = WC
    val settings by AudioEffects.settings.collectAsStateWithLifecycle()
    val status by AudioEffects.status.collectAsStateWithLifecycle()
    val sliderColors = glassSliderColors()

    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Equalizador", color = c.text, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp)
                    Text(
                        if (settings.enabled) "Ativo · ${settings.preset}" else "Desligado",
                        color = c.muted, fontSize = 15.sp
                    )
                }
                Switch(
                    checked = settings.enabled,
                    onCheckedChange = { on -> AudioEffects.update { it.copy(enabled = on) } },
                    colors = glassSwitchColors()
                )
            }
            Spacer(Modifier.height(14.dp))
            CurveCard(settings.bands, settings.enabled)

            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EQ_PRESETS.forEach { (name, values) ->
                    WChip(name, settings.preset == name, onClick = { AudioEffects.update { it.copy(preset = name, bands = values) } })
                }
            }

            Row(
                Modifier.fillMaxWidth().height(260.dp).padding(top = 14.dp)
                    .clip(RoundedCornerShape(28.dp)).background(c.surfaceHigh).padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                settings.bands.forEachIndexed { index, value ->
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(dbLabel(value), fontSize = 11.sp, color = if (value == 0f) c.muted else c.accent, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Slider(
                                value = value,
                                onValueChange = { v ->
                                    AudioEffects.update { cur ->
                                        val list = cur.bands.toMutableList()
                                        list[index] = Math.round(v * 2f) / 2f
                                        cur.copy(bands = list, preset = "Personalizado")
                                    }
                                },
                                valueRange = -12f..12f,
                                modifier = Modifier.fillMaxSize().verticalSlider(),
                                colors = sliderColors
                            )
                        }
                        Text(EQ_LABELS[index], fontSize = 10.sp, color = c.text, maxLines = 1)
                    }
                }
            }

            EffectCard("Bass Boost", settings.bassBoost) { v -> AudioEffects.update { it.copy(bassBoost = v) } }
            EffectCard("Virtualizer", settings.virtualizer) { v -> AudioEffects.update { it.copy(virtualizer = v) } }
            EffectCard("Reverb", settings.reverb) { v -> AudioEffects.update { it.copy(reverb = v) } }

            val note = when {
                !status.attached -> "Os efeitos serão aplicados assim que a reprodução iniciar. Suas configurações ficam salvas."
                !status.equalizer && !status.bassBoost && !status.virtualizer && !status.reverb ->
                    "Este aparelho não disponibiliza efeitos de áudio para esta reprodução."
                else -> {
                    val missing = buildList {
                        if (!status.equalizer) add("equalizador")
                        if (!status.bassBoost) add("bass boost")
                        if (!status.virtualizer) add("virtualizer")
                        if (!status.reverb) add("reverb")
                    }
                    if (missing.isEmpty()) null else "Não suportado neste aparelho: ${missing.joinToString(", ")}."
                }
            }
            if (note != null) Text(note, color = c.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))

            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton(
                    onClick = {
                        AudioEffects.update {
                            it.copy(bands = List(it.bands.size) { 0f }, bassBoost = 0f, virtualizer = 0f, reverb = 0f, preset = "Personalizado")
                        }
                    },
                    prominent = false, modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Restore, null, modifier = Modifier.width(20.dp).height(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Zerar tudo")
                }
                GlassButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Concluir") }
            }
        }
    }
}
