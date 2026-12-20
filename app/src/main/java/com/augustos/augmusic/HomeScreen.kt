package com.augustos.augmusic

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val HOME_FILTERS = listOf("Tudo", "Favoritas", "Recentes", "Mais ouvidas", "Descobrir", "Playlists")

private fun greeting(): String {
    val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        h < 12 -> "Bom dia"
        h < 18 -> "Boa tarde"
        else -> "Boa noite"
    }
}

private fun dateLine(): String {
    val loc = AppLang.locale()
    val pattern = if (AppLang.current == "en") "EEEE, MMMM d" else "EEEE, d 'DE' MMMM"
    return SimpleDateFormat(pattern, loc).format(Date()).uppercase(loc)
}

// ------------------------------------------------------------------ peças

@Composable
private fun CoverCard(track: AudioTrack, title: String, subtitle: String, circle: Boolean, onClick: () -> Unit) {
    val c = WC
    val press = rememberPress(pressedScale = 0.96f)
    Column(
        Modifier.width(132.dp)
            .graphicsLayer { scaleX = press.scale; scaleY = press.scale }
            .clip(RoundedCornerShape(22.dp))
            .clickable(interactionSource = press.source, indication = null, onClick = onClick)
            .padding(bottom = 4.dp)
    ) {
        if (circle) {
            Box(Modifier.width(132.dp), contentAlignment = Alignment.Center) { ArtistAvatar(track, 112.dp) }
        } else {
            ArtworkImage(track, Modifier.size(132.dp), RoundedCornerShape(24.dp), ArtSize.MEDIUM, elevated = true)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            title, color = c.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, textAlign = if (circle) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
        )
        Text(
            subtitle, color = c.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = if (circle) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
        )
    }
}

@Composable
private fun HeroRadioCard(seed: AudioTrack?, onPlay: () -> Unit) {
    val c = WC
    Box(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(36.dp))) {
        if (seed != null) ArtworkImage(seed, Modifier.fillMaxSize(), RoundedCornerShape(0.dp), ArtSize.LARGE)
        else CoverPlaceholder(Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.40f), Color.Black.copy(alpha = 0.80f)))
            )
        )
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Row(
                Modifier.clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha = 0.14f))
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.AutoAwesome, null, tint = c.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("FEITO PARA VOCÊ", color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(18.dp))
            Text("Rádio infinita", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
            Spacer(Modifier.height(4.dp))
            Text("Uma estação sem fim moldada pelo que você ouve", color = Color.White.copy(alpha = 0.85f), fontSize = 16.sp, lineHeight = 22.sp)
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(c.accent).clickable(onClick = onPlay)
                    .padding(horizontal = 28.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.PlayArrow, null, tint = c.onAccent, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Text("Jogar", color = c.onAccent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun QuickAccessCard(icon: ImageVector, title: String, subtitle: String, container: Color, onClick: () -> Unit) {
    val fg = onColorFor(container)
    val press = rememberPress(pressedScale = 0.97f)
    Column(
        Modifier.width(166.dp)
            .graphicsLayer { scaleX = press.scale; scaleY = press.scale }
            .clip(RoundedCornerShape(32.dp))
            .background(container)
            .clickable(interactionSource = press.source, indication = null, onClick = onClick)
            .padding(10.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().height(142.dp).clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(lerp(container, Color.White, 0.10f), lerp(container, Color.White, 0.42f)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(46.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(title, color = fg, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp))
        Text(subtitle, color = fg.copy(alpha = 0.65f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp))
    }
}

@Composable
private fun VibeChip(label: String, onClick: () -> Unit) {
    val c = WC
    Row(
        Modifier.clip(RoundedCornerShape(30.dp)).background(c.surfaceHigh).clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(c.accent))
        Spacer(Modifier.width(12.dp))
        Text(label, color = c.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun Panel(content: @Composable () -> Unit) {
    val c = WC
    Column(
        Modifier.fillMaxWidth().padding(top = 14.dp)
            .clip(RoundedCornerShape(36.dp))
            .background(c.surface.copy(alpha = if (c.dark) 0.75f else 0.9f))
            .padding(vertical = 18.dp)
    ) { content() }
}

// ------------------------------------------------------------------ tela

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun HomeScreen(
    data: LibraryData,
    vm: MainViewModel,
    nav: AppNav,
    ps: PlayerState,
    current: AudioTrack?,
    actions: AppActions,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    playCounts: Map<Long, Int>
) {
    val c = WC
    val settings = vm.settings
    var filter by rememberSaveable { mutableStateOf("Tudo") }
    var vibesExpanded by rememberSaveable { mutableStateOf(false) }
    val hello = remember { greeting() }
    val dateText = remember(AppLang.current) { dateLine() }
    val bottomInset = LocalBottomInset.current

    val favorites = remember(data, vm.favorites) { data.sorted.filter { it.id in vm.favorites } }
    val topPlayed = remember(data, playCounts) {
        data.tracks.filter { (playCounts[it.id] ?: 0) > 0 }.sortedByDescending { playCounts[it.id] ?: 0 }.take(100)
    }
    val recentlyPlayed = remember(data, vm.playEvents) {
        val seen = LinkedHashSet<Long>()
        for (i in vm.playEvents.indices.reversed()) {
            if (seen.size >= 40) break
            seen.add(vm.playEvents[i].id)
        }
        seen.mapNotNull { data.byId[it] }
    }
    val discover = remember(data, playCounts) { Radio.discover(data.tracks, playCounts) }
    val discoverMix = remember(data, playCounts, vm.favorites) { Radio.discoverMix(data.tracks, playCounts, vm.favorites) }
    val vibes: List<Pair<String, List<AudioTrack>>> = remember(data, favorites, topPlayed, discover) {
        val g = Radio.genres(data.tracks)
        if (g.size >= 2) g else listOf(
            "Favoritas" to favorites,
            "Recentes" to data.recent,
            "Mais ouvidas" to topPlayed,
            "Descobertas" to discover,
            "Tudo" to data.tracks
        ).filter { it.second.isNotEmpty() }
    }
    val seed = current ?: topPlayed.firstOrNull() ?: favorites.firstOrNull() ?: data.recent.firstOrNull() ?: data.tracks.firstOrNull()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp + bottomInset)
    ) {
        item { PillChipStrip(HOME_FILTERS, filter, { filter = it }) }

        item {
            Column(Modifier.padding(start = 8.dp, top = 22.dp, bottom = 14.dp)) {
                Text(hello, color = c.text, fontSize = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.5).sp)
                Text(dateText, color = c.muted, fontSize = 15.sp, fontWeight = FontWeight.Medium, letterSpacing = 2.sp)
            }
        }

        if (data.tracks.isEmpty()) {
            item {
                val (title, subtitle) = emptyLibraryHint(vm, hasPermission)
                EmptyState(
                    icon = Icons.Default.MusicOff, title = title, subtitle = subtitle,
                    modifier = Modifier.padding(top = 24.dp)
                ) {
                    if (!hasPermission) {
                        GlassButton(onClick = onRequestPermission) { Text("Permitir acesso") }
                    } else if (!vm.isLoading) {
                        GlassButton(onClick = { vm.refresh() }) { Text("Atualizar biblioteca") }
                    }
                }
            }
            return@LazyColumn
        }

        // ------------------------------------------------ filtros (listas)
        if (filter != "Tudo") {
            if (filter == "Playlists") {
                val names = vm.playlists.keys.sortedWith(compareBy<String, String>(AppCollator) { it })
                if (names.isEmpty()) {
                    item {
                        EmptyState(Icons.Default.PlaylistPlay, "Nenhuma playlist", "Crie playlists pelo menu de uma música ou na Biblioteca.")
                    }
                }
                items(names, key = { it }) { name ->
                    val ids = vm.playlists[name].orEmpty()
                    GlassCard(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        shape = RoundedCornerShape(26.dp),
                        onClick = { nav.openPlaylist(name) },
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(46.dp).glass(RoundedCornerShape(16.dp), tint = c.accent, tintAlpha = 0.2f, elevation = 0.dp),
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Default.PlaylistPlay, null, tint = c.accentFg) }
                            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                                Text(name, color = c.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (ids.size == 1) "1 música" else "${ids.size} músicas", color = c.muted, fontSize = 12.sp)
                            }
                            Icon(Icons.Default.ChevronRight, null, tint = c.muted)
                        }
                    }
                }
                return@LazyColumn
            }

            val list = when (filter) {
                "Favoritas" -> favorites
                "Recentes" -> recentlyPlayed
                "Mais ouvidas" -> topPlayed
                else -> discover
            }
            if (list.isEmpty()) {
                item {
                    val (t, s) = when (filter) {
                        "Favoritas" -> "Sem favoritas ainda" to "Toque no coração de uma música para ela aparecer aqui."
                        "Recentes" -> "Nada tocado ainda" to "As músicas que você ouvir aparecem aqui."
                        "Mais ouvidas" -> "Sem dados ainda" to "Ouça algumas músicas para montar seu ranking."
                        else -> "Nada novo por enquanto" to "Você já ouviu tudo da biblioteca."
                    }
                    EmptyState(Icons.Default.MusicOff, t, s)
                }
            } else {
                item {
                    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(onClick = { actions.playList(list, false) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp)); Text("Tocar")
                        }
                        GlassButton(onClick = { actions.playList(list, true) }, prominent = false, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Shuffle, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp)); Text("Aleatório")
                        }
                    }
                }
                items(list, key = { it.id }) { t ->
                    TrackRow(
                        track = t, isCurrent = ps.currentMediaId == t.id, isPlaying = ps.showPause,
                        isFavorite = t.id in vm.favorites, settings = settings,
                        onClick = { actions.play(t, list) }, onLongClick = { actions.menu(t) },
                        onFavorite = { vm.toggleFavorite(t.id) }
                    )
                }
            }
            return@LazyColumn
        }

        // ------------------------------------------------ "Tudo"
        item { HeroRadioCard(seed) { actions.startRadio(data.tracks) } }

        item {
            Panel {
                Text("Acesso rápido", color = c.text, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, modifier = Modifier.padding(horizontal = 22.dp))
                Spacer(Modifier.height(14.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(horizontal = 18.dp)) {
                    item {
                        QuickAccessCard(Icons.Default.Favorite, "Músicas curtidas", "Sua coleção", c.container) {
                            if (favorites.isNotEmpty()) actions.playList(favorites, false) else nav.openLibrary("Favoritos")
                        }
                    }
                    item {
                        QuickAccessCard(Icons.Default.Explore, "Descobrir", "Feito para você", c.container2) {
                            if (discover.isNotEmpty()) actions.playList(discover, false) else actions.playList(data.tracks, true)
                        }
                    }
                    item {
                        QuickAccessCard(Icons.Default.AutoAwesome, "Mix descoberta", "Novas descobertas", c.container3) {
                            if (discoverMix.isNotEmpty()) actions.playList(discoverMix, false) else actions.playList(data.tracks, true)
                        }
                    }
                }
            }
        }

        item {
            Panel {
                Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Seu som", color = c.text, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
                        Text(
                            "Toque em uma vibração para iniciar o rádio instantâneo",
                            color = c.muted, fontSize = 15.sp, maxLines = if (vibesExpanded) 3 else 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        Modifier.size(52.dp).clip(CircleShape).background(c.container)
                            .clickable { vibesExpanded = !vibesExpanded },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (vibesExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.ChevronRight,
                            if (vibesExpanded) "Recolher" else "Ver todas", tint = c.onContainer
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (vibesExpanded) {
                    FlowRow(
                        Modifier.padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        vibes.forEach { (name, list) -> VibeChip(name) { actions.startRadio(list) } }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 18.dp)) {
                        items(vibes, key = { it.first }) { (name, list) -> VibeChip(name) { actions.startRadio(list) } }
                    }
                }
            }
        }

        if (recentlyPlayed.isNotEmpty()) {
            item { SectionTitle("Tocadas recentemente", "Ver tudo") { filter = "Recentes" } }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                    items(recentlyPlayed.take(20), key = { it.id }) { t ->
                        CoverCard(t, t.title, t.artist, false) { actions.play(t, recentlyPlayed) }
                    }
                }
            }
        }
        if (data.recent.isNotEmpty()) {
            item { SectionTitle("Adicionadas recentemente", "Ver tudo") { nav.openLibrary("Músicas") } }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                    items(data.recent, key = { it.id }) { t ->
                        CoverCard(t, t.title, t.artist, false) { actions.play(t, data.recent) }
                    }
                }
            }
        }
        if (favorites.isNotEmpty()) {
            item { SectionTitle("Suas favoritas", "Ver tudo") { nav.openLibrary("Favoritos") } }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                    items(favorites.take(20), key = { it.id }) { t ->
                        CoverCard(t, t.title, t.artist, false) { actions.play(t, favorites) }
                    }
                }
            }
        }
        if (data.albums.isNotEmpty()) {
            item { SectionTitle("Álbuns", "Ver tudo") { nav.openLibrary("Álbuns") } }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                    items(data.albums.take(20), key = { it.key }) { g ->
                        CoverCard(g.rep, g.title, g.subtitle, false) { nav.openAlbum(g.key, g.title) }
                    }
                }
            }
        }
        if (data.artists.isNotEmpty()) {
            item { SectionTitle("Artistas", "Ver tudo") { nav.openLibrary("Artistas") } }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                    items(data.artists.take(20), key = { it.key }) { g ->
                        CoverCard(g.rep, g.title, g.subtitle, true) { nav.openArtist(g.key, g.title) }
                    }
                }
            }
        }
    }
}
