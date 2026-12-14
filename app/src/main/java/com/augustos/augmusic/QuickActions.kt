package com.augustos.augmusic

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Abre o seletor de saída de áudio / transmissão do Android (TV, caixa de som, Bluetooth). */
internal fun openCastSettings(context: Context) {
    val attempts = listOf(
        Intent(Settings.ACTION_CAST_SETTINGS),
        Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
    )
    for (intent in attempts) {
        val ok = runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
        if (ok) return
    }
    context.toast("Não foi possível abrir as opções de transmissão.")
}

@Composable
private fun ActionCard(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val c = WC
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(c.surfaceHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(iconBg), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = onColorFor(iconBg), modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = c.muted, fontSize = 15.sp)
        }
    }
}

@Composable
internal fun QuickActionsSheet(
    photoUri: String?,
    year: Int,
    onChangePhoto: () -> Unit,
    onResetPhoto: () -> Unit,
    onWrapped: () -> Unit,
    onSettings: () -> Unit,
    onStats: () -> Unit,
    onCast: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = WC
    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text("Ações rápidas", color = c.text, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
            Spacer(Modifier.height(18.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                ProfileAvatar(photoUri, 76.dp, onChangePhoto)
                Spacer(Modifier.width(20.dp))
                Column {
                    Text(
                        "Alterar foto de perfil", color = c.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onChangePhoto).padding(vertical = 4.dp)
                    )
                    if (photoUri != null) {
                        Text(
                            "Redefinir", color = c.muted, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onResetPhoto).padding(vertical = 4.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            // Wrapped
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))
                    .background(Brush.linearGradient(listOf(c.container, lerp(c.container, c.container2, 0.85f))))
                    .clickable(onClick = onWrapped)
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.GraphicEq, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text("Wrapped $year", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Seu ano em música", color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp)
                }
                Icon(Icons.Default.ChevronRight, null, tint = Color.White)
            }
            Spacer(Modifier.height(10.dp))

            ActionCard(Icons.Default.Settings, c.surface, "Configurações", "Preferências do app e opções de áudio", onSettings)
            ActionCard(Icons.Default.BarChart, c.container2, "Estatísticas de escuta", "Suas melhores músicas, artistas e resumos", onStats)
            ActionCard(Icons.Default.Refresh, c.container3, "Atualizar biblioteca", "Procurar músicas novas no aparelho", onRefresh)
            ActionCard(Icons.Default.Cast, c.container3, "Transmitir", "Enviar para TV, caixa de som ou fone", onCast)
        }
    }
}
