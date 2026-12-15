package com.augustos.augmusic

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Ícone de onda do WMusic (quatro barras de alturas diferentes). */
@Composable
internal fun WaveLogo(modifier: Modifier = Modifier, color: Color = WC.text) {
    Canvas(modifier.size(width = 34.dp, height = 40.dp)) {
        val heights = listOf(0.45f, 0.85f, 1f, 0.62f)
        val barW = size.width / 7f
        heights.forEachIndexed { i, f ->
            val h = size.height * f
            drawRoundRect(
                color = color,
                topLeft = Offset(i * barW * 2f, (size.height - h) / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f)
            )
        }
    }
}

/** Decodifica a foto de perfil (reduzida) fora da thread principal. */
@Composable
internal fun rememberProfileBitmap(uri: String?, maxPx: Int): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    val state = produceState<ImageBitmap?>(initialValue = null, uri, maxPx) {
        if (uri == null) { value = null; return@produceState }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val u = Uri.parse(uri)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= maxPx && bounds.outHeight / (sample * 2) >= maxPx) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, opts) }
                    ?.asImageBitmap()
            }.getOrNull()
        }
    }
    return state.value
}

@Composable
internal fun ProfileAvatar(photoUri: String?, size: Dp, onClick: (() -> Unit)?) {
    val c = WC
    val bmp = rememberProfileBitmap(photoUri, 256)
    Box(
        Modifier.size(size)
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .glass(CircleShape, tint = c.container, tintAlpha = 0.95f, elevation = 0.dp)
            .border(1.5.dp, c.accent.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(bmp, "Foto de perfil", contentScale = ContentScale.Crop, modifier = Modifier.size(size).clip(CircleShape))
        } else {
            Icon(Icons.Default.Person, "Perfil", tint = c.onContainer, modifier = Modifier.size(size * 0.46f))
        }
    }
}

/**
 * Barra superior: vidro com cantos inferiores arredondados, já abaixo da barra de status.
 * Sem [title], mostra a marca (ícone de onda + WMusic).
 */
@Composable
internal fun AppTopBar(
    title: String?,
    photoUri: String?,
    onSearch: () -> Unit,
    onProfile: () -> Unit,
    online: Boolean = false,
    onModeClick: (() -> Unit)? = null
) {
    val c = WC
    val shape = RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp)
    Box(
        Modifier.fillMaxWidth()
            .glass(shape, elevation = 0.dp)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 22.dp, end = 18.dp, top = 14.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (title == null) {
                Row(
                    Modifier.clip(RoundedCornerShape(24.dp))
                        .then(if (onModeClick != null) Modifier.clickable(onClick = onModeClick) else Modifier)
                        .padding(vertical = 2.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MorphLogo(online, 38.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("WMusic", color = c.text, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp, maxLines = 1)
                    Spacer(Modifier.width(7.dp))
                    ModePill(online)
                }
            } else {
                Text(title, color = c.text, fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
            }
            Spacer(Modifier.weight(1f))
            GlassIconButton(
                onClick = onSearch, icon = Icons.Default.Search, contentDescription = "Pesquisar",
                size = 46.dp, iconSize = 24.dp
            )
            Spacer(Modifier.width(10.dp))
            ProfileAvatar(photoUri, 46.dp, onProfile)
        }
    }
}

/** Faixa de filtros em pílula (selecionado = contêiner profundo da cor de destaque). */
@Composable
internal fun PillChipStrip(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = WC
    Row(
        modifier.fillMaxWidth()
            .glass(RoundedCornerShape(34.dp), elevation = 0.dp)
            .horizontalScroll(rememberScrollState())
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { name ->
            val sel = name == selected
            Box(
                Modifier.clip(RoundedCornerShape(28.dp))
                    .then(
                        if (sel) Modifier.glass(RoundedCornerShape(28.dp), tint = c.container, tintAlpha = 0.95f, elevation = 0.dp)
                        else Modifier
                    )
                    .clickable { onSelect(name) }
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    name, maxLines = 1,
                    color = if (sel) c.onContainer else c.muted,
                    fontSize = 17.sp, fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/** Cabeçalho das telas internas (Configurações etc.): voltar + título + ação opcional. */
@Composable
internal fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    actionIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    actionDescription: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = WC
    val shape = RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp)
    Box(
        Modifier.fillMaxWidth()
            .glass(shape, elevation = 0.dp)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 18.dp, top = 14.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
                onClick = onBack, icon = Icons.Default.ArrowBack,
                contentDescription = "Voltar", size = 50.dp, iconSize = 26.dp
            )
            Spacer(Modifier.width(16.dp))
            Text(
                title, color = c.text, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp,
                maxLines = 1, modifier = Modifier.weight(1f)
            )
            if (actionIcon != null && onAction != null) {
                GlassIconButton(
                    onClick = onAction, icon = actionIcon, contentDescription = actionDescription,
                    size = 50.dp, iconSize = 26.dp
                )
            }
        }
    }
}
