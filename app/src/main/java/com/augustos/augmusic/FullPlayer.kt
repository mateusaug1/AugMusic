@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.augustos.augmusic

import android.os.Build
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

internal enum class PlayerMenuAction { DETAILS, SIGNAL, VIDEO, EDIT, SHARE, PLAYLIST, RINGTONE, LOCATE, LYRICS, SETTINGS }

// ------------------------------------------------------------------ fundo dinâmico

private val paletteCache = LruCache<Long, Int>(200)

/** Cor predominante da capa; calculada UMA vez por faixa (cache) e fora da thread principal. */
@Composable
private fun rememberDominantColor(track: AudioTrack, enabled: Boolean): Color? {
    val context = LocalContext.current.applicationContext
    val state = produceState<Color?>(
        initialValue = if (enabled) paletteCache.get(track.id)?.let { Color(it) } else null,
        track.id, track.coverOverride, enabled
    ) {
        if (!enabled) { value = null; return@produceState }
        paletteCache.get(track.id)?.let { value = Color(it); return@produceState }
        val bmp = ArtworkLoader.load(context, track, ArtSize.SMALL)
        if (bmp == null) { value = null; return@produceState }
        val rgb = withContext(Dispatchers.Default) {
            try {
                val p = Palette.from(bmp).maximumColorCount(12).generate()
                p.getVibrantColor(p.getMutedColor(p.getDominantColor(0)))
            } catch (_: Exception) {
                0
            }
        }
        if (rgb != 0) { paletteCache.put(track.id, rgb); value = Color(rgb) } else value = null
    }
    return state.value
}

/** Mistura a cor da capa com o fundo do tema até o texto atingir contraste 4,5:1 (legibilidade garantida). */
private fun readableBackdrop(dominant: Color, c: WColors): Color {
    var color = lerp(c.bg, dominant, if (c.dark) 0.55f else 0.45f)
    repeat(8) {
        if (contrastRatio(c.text, color) >= 4.5f) return color
        color = lerp(color, c.bg, 0.2f)
    }
    return c.bg
}

@Composable
private fun PlayerBackdrop(track: AudioTrack, settings: AppSettings) {
    val c = WC
    val mode = settings.backgroundMode
    val dominant = rememberDominantColor(track, mode == BackgroundMode.DYNAMIC)
    val target = remember(dominant, c) {
        dominant?.let { readableBackdrop(it, c) } ?: (if (c.useGradients) c.gradTop else c.bg)
    }
    // Transição suave entre músicas (a cor só muda quando a faixa muda; nada anima continuamente).
    val top by animateColorAsState(target, tween(700), label = "backdrop")
    when (mode) {
        BackgroundMode.SOLID -> Box(Modifier.fillMaxSize().background(c.bg))
        BackgroundMode.GRADIENT ->
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(c.gradTop, c.bg))))
        BackgroundMode.DYNAMIC ->
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(top, lerp(top, c.bg, 0.55f), c.bg))))
        BackgroundMode.BLUR -> {
            val bmp = rememberArtwork(track, ArtSize.SMALL).value
            Box(Modifier.fillMaxSize().background(c.bg)) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp, contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().then(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(28.dp) else Modifier
                        )
                    )
                }
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(c.bg.copy(alpha = 0.55f), c.bg.copy(alpha = 0.86f), c.bg))
                    )
                )
            }
        }
    }
}

// ------------------------------------------------------------------ gestos (Behavior)

/**
 * Gestos da capa configurados em Configurações > Behavior.
 * Só atuam sobre a capa: o slider, os botões e o cabeçalho têm seus próprios toques, e o
 * arrastar para fechar fica restrito ao cabeçalho — por isso não há conflito entre eles.
 */
@Composable
internal fun rememberCoverGestures(settings: AppSettings, onAction: (GestureAction) -> Unit): Modifier {
    val act by rememberUpdatedState(onAction)
    val sr = settings.swipeRight
    val sl = settings.swipeLeft
    val su = settings.swipeUp
    val sd = settings.swipeDown
    val dt = settings.doubleTap
    val lp = settings.longPress
    fun isVolume(a: GestureAction) = a == GestureAction.VOLUME_UP || a == GestureAction.VOLUME_DOWN
    return Modifier
        .pointerInput(dt, lp) {
            detectTapGestures(
                onDoubleTap = { if (dt.enabled) act(dt.action) },
                onLongPress = { if (lp.enabled) act(lp.action) }
            )
        }
        .pointerInput(sr, sl, su, sd) {
            val slop = viewConfiguration.touchSlop * 2f
            val step = 56.dp.toPx()
            val minSwipe = 64.dp.toPx()
            var total = Offset.Zero
            var vertical: Boolean? = null
            var acc = 0f
            detectDragGestures(
                onDragStart = { total = Offset.Zero; vertical = null; acc = 0f },
                onDragEnd = {
                    val isVertical = vertical
                    if (isVertical == false && abs(total.x) >= minSwipe) {
                        val g = if (total.x > 0f) sr else sl
                        if (g.enabled) act(g.action)
                    } else if (isVertical == true && abs(total.y) >= minSwipe) {
                        val g = if (total.y < 0f) su else sd
                        // volume é contínuo (dispara durante o arrasto); as demais ações disparam ao soltar
                        if (g.enabled && !isVolume(g.action)) act(g.action)
                    }
                },
                onDragCancel = { vertical = null },
                onDrag = { _, amount ->
                    total += amount
                    if (vertical == null && (abs(total.x) > slop || abs(total.y) > slop)) {
                        vertical = abs(total.y) > abs(total.x)
                    }
                    if (vertical == true) {
                        acc += amount.y
                        if (acc <= -step) {
                            acc += step
                            if (su.enabled && isVolume(su.action)) act(su.action)
                        } else if (acc >= step) {
                            acc -= step
                            if (sd.enabled && isVolume(sd.action)) act(sd.action)
                        }
                    }
                }
            )
        }
}

// ------------------------------------------------------------------ peças do player (V22)

@Composable
private fun FullBleedArt(t: AudioTrack) {
    val bmp = rememberArtwork(t, ArtSize.LARGE).value
    if (bmp == null) {
        CoverPlaceholder(Modifier.fillMaxSize())
    } else {
        Image(
            bitmap = bmp, contentDescription = "Capa de ${t.title}",
            contentScale = ContentScale.Crop, alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun PlayPill(style: ButtonStyle, showPause: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = WC
    val shape = if (style == ButtonStyle.SQUARE) RoundedCornerShape(28.dp) else RoundedCornerShape(50)
    val outlined = style == ButtonStyle.OUTLINED
    val press = rememberPress(pressedScale = 0.96f)
    Row(
        modifier
            .graphicsLayer { scaleX = press.scale; scaleY = press.scale }
            .clickable(interactionSource = press.source, indication = null, role = Role.Button, onClick = onClick)
            .glass(
                shape, tint = if (outlined) null else c.accent, tintAlpha = if (outlined) 0f else 0.30f,
                elevation = 10.dp, pressed = press.pressed
            )
            .then(if (outlined) Modifier.border(2.dp, c.accent, shape) else Modifier.border(1.dp, c.accent.copy(alpha = 0.35f), shape)),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (showPause) Icons.Default.Pause else Icons.Default.PlayArrow, null,
            tint = c.text, modifier = Modifier.size(30.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(if (showPause) "Pausar" else "Reproduzir", color = c.text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun SegButton(icon: ImageVector, description: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = WC
    val press = rememberPress(pressedScale = 0.95f)
    val glow by animateFloatAsState(if (active) 0.34f else 0f, tween(240), label = "segGlow")
    Box(
        modifier
            .graphicsLayer { scaleX = press.scale; scaleY = press.scale }
            .clickable(interactionSource = press.source, indication = null, role = Role.Button, onClick = onClick)
            .glass(RoundedCornerShape(26.dp), tint = c.accent, tintAlpha = glow, elevation = 0.dp, pressed = press.pressed),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = if (active) c.accent else c.text, modifier = Modifier.size(26.dp))
    }
}

private fun formatKhz(hz: Int): String =
    if (hz % 1000 == 0) "${hz / 1000} kHz" else String.format(java.util.Locale.ROOT, "%.1f kHz", hz / 1000.0)

internal fun codecLabel(track: AudioTrack, fmt: AudioFormatInfo?): String? {
    val mime = (fmt?.mime ?: track.mimeType)?.lowercase()
    val ext = track.path?.substringAfterLast('.', "")?.uppercase()?.takeIf { it.isNotBlank() && it.length <= 5 }
    if (mime == null) return ext
    return when {
        "opus" in mime -> "Opus"
        "flac" in mime -> "FLAC"
        "alac" in mime -> "ALAC"
        "mpeg" in mime || "mp3" in mime -> "MP3"
        "mp4a" in mime || "aac" in mime -> "AAC"
        "vorbis" in mime || "ogg" in mime -> "Vorbis"
        "wav" in mime || "raw" in mime || "pcm" in mime -> "WAV"
        else -> ext ?: mime.substringAfterLast('/').uppercase()
    }
}

/** Somente dados reais do decodificador/arquivo, no formato "Opus • 157 kbps • 48 kHz". */
private fun chipText(track: AudioTrack, fmt: AudioFormatInfo?): String {
    val parts = ArrayList<String>()
    codecLabel(track, fmt)?.let { parts.add(it) }
    val realKbps = fmt?.bitrate?.takeIf { it > 0 }?.let { it / 1000 }
    if (realKbps != null && realKbps > 0) {
        parts.add("$realKbps kbps")
    } else if (track.duration > 0L && track.size > 0L) {
        val approx = (track.size * 8L / track.duration).toInt()
        if (approx > 0) parts.add("~$approx kbps")
    }
    fmt?.sampleRate?.takeIf { it > 0 }?.let { parts.add(formatKhz(it)) }
    return if (parts.isEmpty()) "Arquivo local" else parts.joinToString(" • ")
}

private fun showSystemVolume(context: android.content.Context) {
    runCatching {
        val am = context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
        am.adjustStreamVolume(
            android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.ADJUST_SAME,
            android.media.AudioManager.FLAG_SHOW_UI
        )
    }
}

// ------------------------------------------------------------------ player completo

@Composable
internal fun FullPlayer(
    track: AudioTrack,
    ps: PlayerState,
    controller: MediaController?,
    settings: AppSettings,
    isFavorite: Boolean,
    sleepActive: Boolean,
    sourceLabel: String,
    onClose: () -> Unit,
    onFavorite: () -> Unit,
    lyricsOpen: Boolean,
    lyricsUi: LyricsUi,
    onToggleLyrics: () -> Unit,
    onLyricsOptions: () -> Unit,
    onLyricsProvider: () -> Unit,
    onEnableLyrics: () -> Unit,
    onTimer: () -> Unit,
    onSpeed: () -> Unit,
    onQueue: () -> Unit,
    onEqualizer: () -> Unit,
    onMenuAction: (PlayerMenuAction) -> Unit,
    onGesture: (GestureAction) -> Unit
) {
    // O player tem capa em tela cheia: usa sempre a paleta escura (texto claro sobre a arte).
    val outer = WC
    val darkColors = remember(outer.accent, outer.useGradients) { buildColors(true, outer.accent, outer.useGradients) }
    CompositionLocalProvider(LocalWColors provides darkColors) {
        FullPlayerBody(
            track = track, ps = ps, controller = controller, settings = settings, isFavorite = isFavorite,
            sleepActive = sleepActive, sourceLabel = sourceLabel, onClose = onClose, onFavorite = onFavorite,
            lyricsOpen = lyricsOpen, lyricsUi = lyricsUi, onToggleLyrics = onToggleLyrics,
            onLyricsOptions = onLyricsOptions, onLyricsProvider = onLyricsProvider, onEnableLyrics = onEnableLyrics,
            onTimer = onTimer, onSpeed = onSpeed, onQueue = onQueue, onEqualizer = onEqualizer,
            onMenuAction = onMenuAction, onGesture = onGesture
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FullPlayerBody(
    track: AudioTrack,
    ps: PlayerState,
    controller: MediaController?,
    settings: AppSettings,
    isFavorite: Boolean,
    sleepActive: Boolean,
    sourceLabel: String,
    onClose: () -> Unit,
    onFavorite: () -> Unit,
    lyricsOpen: Boolean,
    lyricsUi: LyricsUi,
    onToggleLyrics: () -> Unit,
    onLyricsOptions: () -> Unit,
    onLyricsProvider: () -> Unit,
    onEnableLyrics: () -> Unit,
    onTimer: () -> Unit,
    onSpeed: () -> Unit,
    onQueue: () -> Unit,
    onEqualizer: () -> Unit,
    onMenuAction: (PlayerMenuAction) -> Unit,
    onGesture: (GestureAction) -> Unit
) {
    val c = WC
    val context = LocalContext.current
    var lyricsFull by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(lyricsOpen) { if (!lyricsOpen) lyricsFull = false }
    BackHandler(onBack = {
        when {
            lyricsFull -> lyricsFull = false
            lyricsOpen -> onToggleLyrics()
            else -> onClose()
        }
    })
    var menuOpen by remember { mutableStateOf(false) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekValue by remember { mutableFloatStateOf(0f) }
    val duration = (if (ps.durationMs > 0L) ps.durationMs else track.duration).coerceAtLeast(1L)
    val gestures = rememberCoverGestures(settings, onGesture)
    val scale = settings.controlsScalePct / 100f
    val shownPos = if (isSeeking) seekValue.toLong() else ps.positionMs
    val artBlur by animateDpAsState(if (lyricsOpen && lyricsUi.hasAny) 26.dp else 0.dp, tween(380), label = "artBlur")
    val dimTarget = when {
        !lyricsOpen -> 0f
        lyricsUi.hasAny -> 0.5f
        else -> 0.9f
    }
    val lyricDim by animateFloatAsState(dimTarget, tween(380), label = "lyricDim")

    Box(Modifier.fillMaxSize()) {
        PlayerBackdrop(track, settings)

        // ---- capa em tela cheia, esmaecendo para o fundo
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxWidth().height(maxHeight * 0.70f)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(0.0f to Color.Black, 0.52f to Color.Black, 1.0f to Color.Transparent),
                            blendMode = BlendMode.DstIn
                        )
                    }
                    .then(gestures)
            ) {
                Box(Modifier.fillMaxSize().then(if (artBlur > 0.dp) Modifier.blur(artBlur) else Modifier)) {
                    if (settings.coverAnimation) {
                        AnimatedContent(
                            targetState = track,
                            transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(450)) },
                            label = "coverSwap"
                        ) { t -> FullBleedArt(t) }
                    } else {
                        FullBleedArt(track)
                    }
                }
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = lyricDim)))
            }
            Box(
                Modifier.fillMaxWidth().height(170.dp)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)))
            )
        }

        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val compact = maxHeight < 640.dp || LocalDensity.current.fontScale > 1.15f
            val panelBottom by animateDpAsState(if (lyricsFull) 20.dp else maxHeight * 0.36f, tween(320), label = "lyricsBottom")
            androidx.compose.animation.AnimatedVisibility(
                visible = lyricsOpen,
                enter = fadeIn(tween(320)), exit = fadeOut(tween(220))
            ) {
                LyricsPanel(
                    track = track, ui = lyricsUi, settings = settings, positionMs = ps.positionMs,
                    onSeek = { ms -> controller?.seekTo(ms); ps.positionMs = ms },
                    onProvider = onLyricsProvider, onEnable = onEnableLyrics,
                    modifier = Modifier.fillMaxSize().padding(top = 92.dp, bottom = panelBottom)
                )
            }
            if (lyricsFull) {
                Box(Modifier.align(Alignment.BottomEnd).padding(end = 22.dp, bottom = 14.dp)) {
                    GlassIconButton(
                        onClick = { lyricsFull = false }, icon = Icons.Default.FullscreenExit,
                        contentDescription = "Sair da tela cheia", size = 58.dp, iconSize = 28.dp
                    )
                }
            }
            Column(
                Modifier.fillMaxSize().padding(horizontal = 22.dp)
                    .then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ---- cabeçalho
                var dragTotal by remember { mutableFloatStateOf(0f) }
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp).pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { if (dragTotal > 60f) onClose(); dragTotal = 0f },
                            onVerticalDrag = { _, amount -> dragTotal += amount }
                        )
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(
                        onClick = onClose, icon = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Minimizar player", size = 52.dp, iconSize = 30.dp
                    )
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "JOGANDO AGORA", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp, textAlign = TextAlign.Center
                        )
                        Text(
                            sourceLabel, color = c.text.copy(alpha = 0.75f), fontSize = 17.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
                        )
                    }
                    Box {
                        GlassIconButton(
                            onClick = { menuOpen = true }, icon = Icons.Default.MoreVert,
                            contentDescription = "Mais opções", size = 52.dp, iconSize = 24.dp
                        )
                        DropdownMenu(
                            expanded = menuOpen, onDismissRequest = { menuOpen = false },
                            shape = GlassMenuShape, containerColor = glassMenuContainer(),
                            border = glassMenuBorder(), tonalElevation = 0.dp, shadowElevation = 18.dp
                        ) {
                            @Composable
                            fun item(label: String, icon: ImageVector, onClick: () -> Unit) {
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    leadingIcon = { Icon(icon, null, tint = c.accentFg) },
                                    onClick = { menuOpen = false; onClick() }
                                )
                            }
                            item(if (isFavorite) "Remover dos favoritos" else "Favoritar", if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder) { onFavorite() }
                            item("Fila de reprodução", Icons.Default.QueueMusic) { onQueue() }
                            item("Equalizador", Icons.Default.Equalizer) { onEqualizer() }
                            item(if (sleepActive) "Temporizador (ativo)" else "Temporizador", Icons.Default.Timer) { onTimer() }
                            item("Velocidade (${ps.speed}×)", Icons.Default.Speed) { onSpeed() }
                            item("Videoclipe", Icons.Default.Videocam) { onMenuAction(PlayerMenuAction.VIDEO) }
                            item("Caminho do sinal", Icons.Default.GraphicEq) { onMenuAction(PlayerMenuAction.SIGNAL) }
                            item("Detalhes da música", Icons.Default.Info) { onMenuAction(PlayerMenuAction.DETAILS) }
                            item("Editar informações", Icons.Default.Edit) { onMenuAction(PlayerMenuAction.EDIT) }
                            item("Compartilhar", Icons.Default.Share) { onMenuAction(PlayerMenuAction.SHARE) }
                            item("Adicionar à playlist", Icons.Default.PlaylistAdd) { onMenuAction(PlayerMenuAction.PLAYLIST) }
                            item("Definir como toque", Icons.Default.PlayCircle) { onMenuAction(PlayerMenuAction.RINGTONE) }
                            item("Abrir localização do arquivo", Icons.Default.FolderOpen) { onMenuAction(PlayerMenuAction.LOCATE) }
                            item("Gerenciar letras", Icons.Default.Subtitles) { onMenuAction(PlayerMenuAction.LYRICS) }
                            item("Configurações do player", Icons.Default.Settings) { onMenuAction(PlayerMenuAction.SETTINGS) }
                        }
                    }
                }

                if (lyricsFull) {
                    Spacer(Modifier.weight(1f))
                } else {
                if (compact) Spacer(Modifier.height(250.dp)) else Spacer(Modifier.weight(1f))

                // ---- título, artista, favorito e letras
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            track.title, color = c.text, fontSize = 34.sp, fontWeight = FontWeight.Bold,
                            lineHeight = 38.sp, letterSpacing = (-0.8).sp, maxLines = 1, softWrap = false,
                            overflow = TextOverflow.Clip, modifier = Modifier.basicMarquee()
                        )
                        if (settings.showArtist) {
                            Text(
                                track.artist, color = c.text.copy(alpha = 0.62f), fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false,
                                overflow = TextOverflow.Clip, modifier = Modifier.basicMarquee()
                            )
                        }
                        if (settings.showAlbum && track.album.isNotBlank()) {
                            Text(track.album, color = c.muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    if (lyricsOpen) {
                        GlassIconButton(
                            onClick = { lyricsFull = !lyricsFull },
                            icon = if (lyricsFull) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            contentDescription = if (lyricsFull) "Sair da tela cheia" else "Letras em tela cheia",
                            size = 58.dp, iconSize = 28.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        GlassIconButton(
                            onClick = onLyricsOptions, icon = Icons.Default.MoreVert, contentDescription = "Opções de letras",
                            size = 58.dp, iconSize = 28.dp
                        )
                    } else {
                        GlassIconButton(
                            onClick = onFavorite,
                            icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remover dos favoritos" else "Adicionar aos favoritos",
                            size = 58.dp, iconSize = 28.dp, tint = if (isFavorite) c.accent else c.text
                        )
                        if (settings.lyricsEnabled) {
                            Spacer(Modifier.width(10.dp))
                            GlassIconButton(
                                onClick = onToggleLyrics, icon = Icons.Default.FormatQuote, contentDescription = "Letras",
                                size = 58.dp, iconSize = 28.dp
                            )
                        }
                    }
                }

                // ---- progresso
                Spacer(Modifier.height(10.dp))
                Slider(
                    value = shownPos.toFloat().coerceIn(0f, duration.toFloat()),
                    onValueChange = { isSeeking = true; seekValue = it },
                    onValueChangeFinished = {
                        controller?.seekTo(seekValue.toLong())
                        ps.positionMs = seekValue.toLong()
                        isSeeking = false
                    },
                    valueRange = 0f..duration.toFloat(),
                    modifier = Modifier.fillMaxWidth(),
                    thumb = {
                        Box(Modifier.width(5.dp).height(46.dp).clip(RoundedCornerShape(3.dp)).background(Color.White))
                    },
                    track = { sliderState ->
                        SliderDefaults.Track(
                            sliderState = sliderState,
                            colors = SliderDefaults.colors(
                                activeTrackColor = Color.White.copy(alpha = 0.96f),
                                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                            ),
                            drawStopIndicator = null,
                            thumbTrackGapSize = 6.dp
                        )
                    }
                )
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    Text(formatDuration(shownPos), color = c.text.copy(alpha = 0.78f), fontSize = 15.sp)
                    Spacer(Modifier.weight(1f))
                    if (settings.showDuration) {
                        Text("−" + formatDuration((duration - shownPos).coerceAtLeast(0L)), color = c.text.copy(alpha = 0.78f), fontSize = 15.sp)
                    }
                }

                // ---- formato do áudio
                if (settings.showTechInfo) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.28f))
                            .clickable { onMenuAction(PlayerMenuAction.SIGNAL) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.GraphicEq, null, tint = c.text.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(chipText(track, ps.audioFormat), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Spacer(Modifier.width(2.dp))
                        Icon(Icons.Default.ChevronRight, null, tint = c.text.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                    }
                }

                // ---- controles principais
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(
                        onClick = { controller?.seekToPrevious() }, icon = Icons.Default.SkipPrevious,
                        contentDescription = "Anterior", size = 68.dp * scale, iconSize = 32.dp * scale
                    )
                    PlayPill(settings.buttonStyle, ps.showPause, Modifier.weight(1f).height(72.dp * scale)) {
                        controller?.togglePlayPause()
                    }
                    GlassIconButton(
                        onClick = { controller?.seekToNext() }, icon = Icons.Default.SkipNext,
                        contentDescription = "Próxima", size = 68.dp * scale, iconSize = 32.dp * scale
                    )
                }

                // ---- controles secundários
                if (settings.showSecondaryControls) {
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SegButton(Icons.Default.Shuffle, "Aleatório", ps.shuffle, Modifier.weight(1f).height(64.dp)) {
                            controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
                        }
                        SegButton(Icons.Default.VolumeUp, "Volume", false, Modifier.weight(1f).height(64.dp)) {
                            showSystemVolume(context)
                        }
                        SegButton(
                            if (ps.repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                            "Repetir", ps.repeatMode != Player.REPEAT_MODE_OFF, Modifier.weight(1f).height(64.dp)
                        ) { controller?.cycleRepeatMode() }
                    }
                }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
