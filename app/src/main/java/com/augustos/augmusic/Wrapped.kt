package com.augustos.augmusic

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

private fun shareWrapped(context: Context, year: Int, s: StatsSummary) {
    val text = buildString {
        append("Meu Wrapped $year no WMusic\n")
        append("• ${formatCount(s.plays)} reproduções · ${formatListening(s.listenedMs)} de música\n")
        s.topArtists.firstOrNull()?.let { append("• Artista #1: ${it.title}\n") }
        s.topTracks.firstOrNull()?.let { append("• Música #1: ${it.title} — ${it.subtitle}\n") }
        s.topGenres.firstOrNull()?.let { append("• Gênero favorito: ${it.title}\n") }
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { context.startActivity(Intent.createChooser(send, "Compartilhar Wrapped").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Composable
private fun StoryPage(top: Color, bottom: Color, content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(top, bottom))).padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) { content() }
    }
}

@Composable
internal fun WrappedScreen(
    data: LibraryData,
    events: List<PlayEvent>,
    onClose: () -> Unit
) {
    val c = WC
    val context = LocalContext.current
    val year = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val s = remember(events) { buildStats(events, startOfYear(year), startOfYear(year + 1)) }
    val artistRep = remember(data) { data.artists.associate { normKey(it.title) to it.rep } }
    val trackOne = s.topTracks.firstOrNull()?.trackId?.let { data.byId[it] }
    val pageCount = if (s.plays == 0) 2 else 7
    val pager = rememberPagerState { pageCount }
    BackHandler(onBack = onClose)

    val h = remember(c.accent) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(c.accent.toArgb(), hsv)
        hsv[0]
    }
    fun tone(shift: Float, v: Float) = Color.hsv((h + shift) % 360f, 0.78f, v)
    val dark = Color(0xFF070607)

    Box(Modifier.fillMaxSize().background(dark)) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            if (s.plays == 0) {
                when (page) {
                    0 -> StoryPage(tone(0f, 0.55f), dark) {
                        Text("Wrapped $year", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        Text("Seu ano em música", color = Color.White.copy(alpha = 0.8f), fontSize = 20.sp)
                    }
                    else -> StoryPage(tone(40f, 0.45f), dark) {
                        Text("Ainda não há dados de $year", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Ouça músicas no WMusic e volte aqui. O histórico começa a ser registrado a partir da V22.",
                            color = Color.White.copy(alpha = 0.8f), fontSize = 17.sp, textAlign = TextAlign.Center
                        )
                    }
                }
            } else when (page) {
                0 -> StoryPage(tone(0f, 0.60f), dark) {
                    Text("Wrapped", color = Color.White.copy(alpha = 0.85f), fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                    Text("$year", color = Color.White, fontSize = 88.sp, fontWeight = FontWeight.Black, letterSpacing = (-3).sp)
                    Spacer(Modifier.height(10.dp))
                    Text("Seu ano em música", color = Color.White.copy(alpha = 0.85f), fontSize = 22.sp)
                    Spacer(Modifier.height(36.dp))
                    Text("Deslize para ver →", color = Color.White.copy(alpha = 0.6f), fontSize = 15.sp)
                }
                1 -> StoryPage(tone(40f, 0.55f), dark) {
                    Text("Você ouviu", color = Color.White.copy(alpha = 0.85f), fontSize = 24.sp)
                    Text(formatCount((s.listenedMs / 60_000L).toInt()), color = Color.White, fontSize = 84.sp, fontWeight = FontWeight.Black, letterSpacing = (-2).sp)
                    Text("minutos de música", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(16.dp))
                    Text("≈ ${formatListening(s.listenedMs)} em ${formatCount(s.plays)} reproduções", color = Color.White.copy(alpha = 0.75f), fontSize = 17.sp, textAlign = TextAlign.Center)
                }
                2 -> {
                    val top = s.topArtists.firstOrNull()
                    val rep = top?.let { artistRep[it.key] }
                    StoryPage(tone(-40f, 0.55f), dark) {
                        Text("Seu artista nº 1", color = Color.White.copy(alpha = 0.85f), fontSize = 22.sp)
                        Spacer(Modifier.height(22.dp))
                        if (rep != null) ArtistAvatar(rep, 190.dp)
                        Spacer(Modifier.height(22.dp))
                        Text(top?.title ?: "—", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${top?.count ?: 0} reproduções", color = Color.White.copy(alpha = 0.8f), fontSize = 18.sp)
                    }
                }
                3 -> {
                    val top = s.topTracks.firstOrNull()
                    StoryPage(tone(80f, 0.5f), dark) {
                        Text("Sua música nº 1", color = Color.White.copy(alpha = 0.85f), fontSize = 22.sp)
                        Spacer(Modifier.height(22.dp))
                        if (trackOne != null) ArtworkImage(trackOne, Modifier.size(220.dp), RoundedCornerShape(30.dp), ArtSize.LARGE, elevated = true)
                        Spacer(Modifier.height(22.dp))
                        Text(top?.title ?: "—", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(top?.subtitle ?: "", color = Color.White.copy(alpha = 0.8f), fontSize = 18.sp, textAlign = TextAlign.Center)
                        Text("${top?.count ?: 0} reproduções", color = Color.White.copy(alpha = 0.65f), fontSize = 16.sp)
                    }
                }
                4 -> StoryPage(tone(120f, 0.5f), dark) {
                    Text("Seu top 5", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(18.dp))
                    s.topTracks.take(5).forEachIndexed { i, r ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${i + 1}", color = Color.White.copy(alpha = 0.7f), fontSize = 26.sp, fontWeight = FontWeight.Black, modifier = Modifier.size(width = 40.dp, height = 34.dp))
                            Column(Modifier.weight(1f)) {
                                Text(r.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(r.subtitle, color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text("${r.count}×", color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                5 -> {
                    val g = s.topGenres.firstOrNull()
                    val alb = s.topAlbums.firstOrNull()
                    StoryPage(tone(-80f, 0.5f), dark) {
                        if (g != null) {
                            Text("Seu gênero favorito", color = Color.White.copy(alpha = 0.85f), fontSize = 22.sp)
                            Spacer(Modifier.height(12.dp))
                            Text(g.title, color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(28.dp))
                        }
                        if (alb != null) {
                            Text("Álbum mais ouvido", color = Color.White.copy(alpha = 0.85f), fontSize = 20.sp)
                            Text(alb.title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(alb.subtitle, color = Color.White.copy(alpha = 0.75f), fontSize = 16.sp)
                        }
                        if (g == null && alb == null) {
                            Text("${s.artists} artistas diferentes", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                        }
                    }
                }
                else -> StoryPage(tone(0f, 0.6f), dark) {
                    Text("Seu $year em números", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(22.dp))
                    listOf(
                        formatCount(s.plays) to "reproduções",
                        formatCount(s.tracks) to "músicas diferentes",
                        formatCount(s.artists) to "artistas",
                        formatListening(s.listenedMs) to "ouvindo"
                    ).forEach { (v, l) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(v, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                            Text(l, color = Color.White.copy(alpha = 0.8f), fontSize = 17.sp)
                        }
                    }
                    Spacer(Modifier.height(26.dp))
                    GlassButton(onClick = { shareWrapped(context, year, s) }) {
                        Icon(Icons.Default.Share, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Compartilhar")
                    }
                }
            }
        }

        // barra de progresso + fechar
        Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (i in 0 until pageCount) {
                    Box(
                        Modifier.weight(1f).height(4.dp).clip(CircleShape)
                            .background(Color.White.copy(alpha = if (i <= pager.currentPage) 0.95f else 0.28f))
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                GlassIconButton(onClick = onClose, icon = Icons.Default.Close, contentDescription = "Fechar", size = 42.dp)
            }
        }
    }
}
