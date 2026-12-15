package com.augustos.augmusic

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale

private class PathLine(val label: String?, val value: String)

@Composable
private fun PathNode(icon: ImageVector, title: String, last: Boolean, lines: List<PathLine>) {
    val c = WC
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Column(Modifier.width(48.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(c.container), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = c.onContainer, modifier = Modifier.size(22.dp))
            }
            if (!last) Box(Modifier.padding(top = 4.dp).width(2.dp).weight(1f).background(c.muted.copy(alpha = 0.35f)))
        }
        Column(Modifier.weight(1f).padding(start = 12.dp, bottom = if (last) 4.dp else 22.dp)) {
            Text(title, color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
            lines.forEach { l ->
                if (l.label != null) Text(l.label, color = c.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                Text(l.value, color = c.text, fontSize = 17.sp, modifier = Modifier.padding(top = if (l.label != null) 0.dp else 6.dp))
            }
        }
    }
}

private fun outputDeviceLabel(context: Context): String {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return "Desconhecido"
    val devices = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList() }.getOrDefault(emptyList())
    fun pick(vararg types: Int) = devices.firstOrNull { it.type in types }
    val d = pick(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
        ?: pick(AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE)
        ?: pick(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET)
        ?: pick(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)
    val kind = when (d?.type) {
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth"
        AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE -> "USB"
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Fone com fio"
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Alto-falante do aparelho"
        else -> return "Saída padrão do Android"
    }
    val name = d?.productName?.toString()?.takeIf { it.isNotBlank() }
    return if (name != null && kind != "Alto-falante do aparelho") "$kind · $name" else kind
}

/** "Caminho do sinal": só dados reais do arquivo, dos efeitos e do Android (nada estimado como se fosse medido). */
@Composable
internal fun SignalPathSheet(track: AudioTrack, ps: PlayerState, onDismiss: () -> Unit) {
    val c = WC
    val context = LocalContext.current
    val fx by AudioEffects.settings.collectAsStateWithLifecycle()
    val fxStatus by AudioEffects.status.collectAsStateWithLifecycle()
    val fmt = ps.audioFormat
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    val source = buildList {
        add(PathLine(null, codecLabel(track, fmt) ?: "Arquivo local"))
        fmt?.sampleRate?.takeIf { it > 0 }?.let { add(PathLine(null, "${it / 1000.0} kHz".replace(".0 kHz", " kHz"))) }
        fmt?.channels?.takeIf { it > 0 }?.let {
            add(PathLine("Canais", when (it) { 1 -> "Mono"; 2 -> "Estéreo"; else -> "$it canais" }))
        }
        val kbps = fmt?.bitrate?.takeIf { it > 0 }?.let { it / 1000 }
        if (kbps != null && kbps > 0) add(PathLine("Taxa de bits", "$kbps kbps"))
        else if (track.duration > 0L && track.size > 0L) add(PathLine("Taxa de bits (média do arquivo)", "~${track.size * 8L / track.duration} kbps"))
    }

    val eqActive = fx.enabled
    val maxBoost = fx.bands.maxOrNull() ?: 0f
    val minCut = fx.bands.minOrNull() ?: 0f
    val dsp = buildList {
        add(PathLine("Equalizador", if (eqActive) "Ligado · ${fx.preset} (${Math.round(minCut)} a +${Math.round(maxBoost)} dB)" else "Desligado"))
        add(PathLine("Efeitos", "Bass ${fx.bassBoost.toInt()}% · Virtualizer ${fx.virtualizer.toInt()}% · Reverb ${fx.reverb.toInt()}%"))
        add(PathLine("Velocidade", "${ps.speed}×"))
        add(PathLine("Estado", if (fxStatus.attached) "Efeitos conectados ao player" else "Aguardando a reprodução"))
    }

    val vol = am?.let { m ->
        val cur = m.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = m.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        "Volume do sistema · $cur de $max (${cur * 100 / max}%)"
    } ?: "Volume do sistema"

    val outSr = am?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()
    val frames = am?.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull()
    val output = buildList {
        add(PathLine(null, "Android AudioTrack (Media3)"))
        if (outSr != null && outSr > 0) add(PathLine(null, "Taxa nativa do aparelho: ${outSr / 1000.0} kHz".replace(".0 kHz", " kHz")))
        if (outSr != null && frames != null && outSr > 0 && frames > 0) {
            add(PathLine("Buffer nativo", String.format(Locale.ROOT, "%d frames (%.1f ms)", frames, frames * 1000f / outSr)))
        }
    }

    val state = when {
        ps.isPlaying -> "Tocando"
        ps.showPause -> "Carregando"
        else -> "Pausado"
    }

    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 30.dp)) {
            Text("Caminho do sinal", color = c.text, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp)
            Text(
                "${track.title} · $state",
                color = c.muted, fontSize = 15.sp, maxLines = 1,
                modifier = Modifier.padding(bottom = 18.dp)
            )
            PathNode(Icons.Default.MusicNote, "Fonte", false, source)
            PathNode(Icons.Default.Tune, "DSP", false, dsp)
            PathNode(Icons.Default.VolumeUp, "Controle de volume", false, listOf(PathLine(null, vol)))
            PathNode(Icons.Default.GraphicEq, "Saída", false, output)
            PathNode(
                if (outputDeviceLabel(context).startsWith("Alto-falante") || outputDeviceLabel(context).startsWith("Saída")) Icons.Default.Speaker else Icons.Default.Headphones,
                "Dispositivo de saída", true,
                listOf(
                    PathLine(null, outputDeviceLabel(context)),
                    PathLine("Observação", "O Android não informa o bit depth nem a rota exata; o dispositivo mostrado é o mais provável.")
                )
            )
        }
    }
}
