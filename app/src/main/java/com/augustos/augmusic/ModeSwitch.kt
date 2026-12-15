package com.augustos.augmusic

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private val LOCAL_BARS = floatArrayOf(0.45f, 0.85f, 1f, 0.62f)
private val ONLINE_BARS = floatArrayOf(0.30f, 0.55f, 0.80f, 1f)

/**
 * Logo do WMusic que muda de modo: as barras de onda (Local) viram barras de sinal (Online),
 * giram uma volta, ganham a cor de destaque e um anel de busca que gira enquanto está online.
 */
@Composable
internal fun MorphLogo(online: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val c = WC
    val p by animateFloatAsState(
        if (online) 1f else 0f,
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow), label = "logoMorph"
    )
    val spin by animateFloatAsState(if (online) 360f else 0f, tween(800, easing = FastOutSlowInEasing), label = "logoSpin")
    val sweep by rememberInfiniteTransition(label = "logoSweep").animateFloat(
        0f, 360f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "sweep"
    )
    val bump = 1f + 0.16f * sin(PI.toFloat() * p.coerceIn(0f, 1f))
    val base = c.text
    val accent = c.accent
    Canvas(
        modifier.size(size).graphicsLayer { rotationZ = spin; scaleX = bump; scaleY = bump }
    ) {
        val col = lerp(base, accent, p.coerceIn(0f, 1f))
        val barW = this.size.width / 9f
        val total = barW * 7f
        val startX = (this.size.width - total) / 2f
        val h0 = this.size.height * 0.62f
        for (i in 0 until 4) {
            val f = LOCAL_BARS[i] + (ONLINE_BARS[i] - LOCAL_BARS[i]) * p
            val h = h0 * f
            drawRoundRect(
                color = col,
                topLeft = Offset(startX + i * barW * 2f, (this.size.height - h) / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f)
            )
        }
        val ringAlpha = p.coerceIn(0f, 1f)
        if (ringAlpha > 0.02f) {
            val stroke = Stroke(width = this.size.width * 0.06f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            val inset = this.size.width * 0.04f
            rotate(sweep) {
                drawArc(accent.copy(alpha = ringAlpha), 0f, 80f, false, Offset(inset, inset), Size(this.size.width - inset * 2, this.size.height - inset * 2), style = stroke)
                drawArc(accent.copy(alpha = ringAlpha * 0.6f), 180f, 50f, false, Offset(inset, inset), Size(this.size.width - inset * 2, this.size.height - inset * 2), style = stroke)
            }
        }
    }
}

/** Selo "LOCAL" / "ONLINE" ao lado do logo. */
@OptIn(ExperimentalAnimationApi::class)
@Composable
internal fun ModePill(online: Boolean) {
    val c = WC
    AnimatedContent(
        targetState = online,
        transitionSpec = { (fadeIn(tween(260)) + scaleIn(initialScale = 0.7f)) togetherWith (fadeOut(tween(160)) + scaleOut(targetScale = 0.7f)) },
        label = "modePill"
    ) { on ->
        Row(
            Modifier.clip(RoundedCornerShape(20.dp))
                .background(if (on) c.container else c.surfaceHigh)
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(if (on) Icons.Default.Cloud else Icons.Default.PhoneAndroid, null, tint = if (on) c.onContainer else c.muted, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (on) "ONLINE" else "LOCAL", color = if (on) c.onContainer else c.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
        }
    }
}

@Composable
private fun ModeCard(icon: ImageVector, title: String, subtitle: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = WC
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier.clip(shape)
            .background(if (selected) c.container else c.surfaceHigh)
            .then(if (selected) Modifier.border(2.dp, c.accent, shape) else Modifier)
            .clickable(onClick = onClick).padding(18.dp)
    ) {
        Icon(icon, null, tint = if (selected) c.onContainer else c.text, modifier = Modifier.size(30.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, color = if (selected) c.onContainer else c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = if (selected) c.onContainer.copy(alpha = 0.8f) else c.muted, fontSize = 14.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun ProviderCard(title: String, subtitle: String, badge: String, selected: Boolean, onClick: () -> Unit) {
    val c = WC
    val shape = RoundedCornerShape(26.dp)
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp).clip(shape)
            .background(c.surfaceHigh)
            .then(if (selected) Modifier.border(2.dp, c.accent, shape) else Modifier)
            .clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(c.container), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.PlayCircle, null, tint = c.onContainer, modifier = Modifier.size(26.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(title, color = c.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = c.muted, fontSize = 14.sp)
        }
        Text(badge, color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

/** Escolha do modo (Local/Online) e do provedor online, com o logo animado mudando de modo. */
@Composable
internal fun ModeSheet(vm: MainViewModel, onDismiss: () -> Unit) {
    val c = WC
    val context = LocalContext.current
    var closing by remember { mutableStateOf(false) }
    LaunchedEffect(closing) {
        if (closing) {
            delay(1000)   // deixa a animação do logo terminar
            onDismiss()
        }
    }
    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MorphLogo(vm.onlineMode, 96.dp, Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(10.dp))
            Text(if (vm.onlineMode) "Modo Online" else "Modo Local", color = c.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(
                if (vm.onlineMode) "Spotify ou YouTube Music" else "Músicas guardadas neste aparelho",
                color = c.muted, fontSize = 15.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ModeCard(Icons.Default.PhoneAndroid, "Local", "Arquivos do aparelho, sem internet", !vm.onlineMode, Modifier.weight(1f)) {
                    vm.updateOnlineMode(false)
                    closing = true
                }
                ModeCard(Icons.Default.Cloud, "Online", "Escolha Spotify ou YouTube Music", vm.onlineMode, Modifier.weight(1f)) {
                    vm.updateOnlineMode(true)
                }
            }
            if (vm.onlineMode) {
                Text("Provedor", color = c.accent, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(top = 22.dp))
                ProviderCard(
                    "Spotify",
                    if (vm.spotifyConnected) "Conectado${vm.spotifyUser?.let { " como $it" } ?: ""}" else "Login com a sua conta Spotify",
                    if (vm.spotifyConnected) "CONECTADO" else "REQUER LOGIN",
                    vm.onlineProvider == "spotify"
                ) {
                    vm.updateOnlineProvider("spotify")
                    if (!vm.spotifyConnected && vm.spotifyClientId.isNotBlank()) vm.startSpotifyLogin(context)
                    closing = true
                }
                ProviderCard(
                    "YouTube Music", "Sem login · busca de músicas", "SEM LOGIN",
                    vm.onlineProvider == "youtube"
                ) {
                    vm.updateOnlineProvider("youtube")
                    closing = true
                }
                if (vm.spotifyConnected) {
                    Text(
                        "Sair do Spotify", color = c.danger, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 16.dp).clip(RoundedCornerShape(14.dp)).clickable { vm.spotifyLogout() }.padding(12.dp)
                    )
                }
            }
        }
    }
}
