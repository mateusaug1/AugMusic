package com.augustos.augmusic

import android.content.Context
import java.io.File
import java.util.Calendar
import java.util.Locale

/**
 * Histórico de reprodução do WMusic (V22). Fica só no aparelho, em um arquivo de texto simples
 * (uma linha por reprodução). Uma reprodução conta depois de ~metade da música (máx. 2 min).
 */
internal data class PlayEvent(
    val ts: Long,
    val id: Long,
    val listenedMs: Long,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String
)

private fun clean(s: String): String = s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()

internal class PlayStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, "wmusic_plays.tsv")

    @Synchronized
    fun load(): List<PlayEvent> {
        if (!file.exists()) return emptyList()
        val out = ArrayList<PlayEvent>()
        runCatching {
            file.forEachLine { line ->
                val p = line.split('\t')
                if (p.size >= 7) {
                    val ts = p[0].toLongOrNull()
                    val id = p[1].toLongOrNull()
                    val ms = p[2].toLongOrNull()
                    if (ts != null && id != null && ms != null) {
                        out.add(PlayEvent(ts, id, ms, p[3], p[4], p[5], p[6]))
                    }
                }
            }
        }
        return out
    }

    @Synchronized
    fun append(e: PlayEvent) {
        runCatching {
            file.appendText(
                "${e.ts}\t${e.id}\t${e.listenedMs}\t${clean(e.title)}\t${clean(e.artist)}\t${clean(e.album)}\t${clean(e.genre)}\n"
            )
        }
    }

    @Synchronized
    fun clear() {
        runCatching { file.delete() }
    }
}

internal enum class StatsPeriod(val label: String, val days: Int) {
    TODAY("Hoje", 1), WEEK("7 dias", 7), MONTH("30 dias", 30), YEAR("1 ano", 365), ALL("Sempre", 0)
}

internal class RankItem(val key: String, val title: String, val subtitle: String, val count: Int, val trackId: Long?)

internal class StatsSummary(
    val plays: Int,
    val tracks: Int,
    val artists: Int,
    val albums: Int,
    val listenedMs: Long,
    val topTracks: List<RankItem>,
    val topArtists: List<RankItem>,
    val topAlbums: List<RankItem>,
    val topGenres: List<RankItem>,
    /** Reproduções por dia nos últimos 7 dias (do mais antigo ao mais recente). */
    val last7: List<Int>,
    val last7Labels: List<String>,
    val streakDays: Int
)

internal fun normKey(s: String): String = s.trim().lowercase(Locale.ROOT)

internal fun startOfDay(ts: Long): Long {
    val c = Calendar.getInstance()
    c.timeInMillis = ts
    c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
}

internal fun startOfYear(year: Int): Long {
    val c = Calendar.getInstance()
    c.clear()
    c.set(year, Calendar.JANUARY, 1, 0, 0, 0)
    return c.timeInMillis
}

internal fun periodStart(period: StatsPeriod, now: Long = System.currentTimeMillis()): Long = when (period) {
    StatsPeriod.ALL -> 0L
    StatsPeriod.TODAY -> startOfDay(now)
    else -> startOfDay(now) - (period.days - 1L) * 86_400_000L
}

private fun rank(
    events: List<PlayEvent>,
    keyOf: (PlayEvent) -> String,
    titleOf: (PlayEvent) -> String,
    subOf: (PlayEvent) -> String,
    limit: Int
): List<RankItem> {
    val counts = LinkedHashMap<String, Int>()
    val last = HashMap<String, PlayEvent>()
    for (e in events) {
        val k = keyOf(e)
        if (k.isEmpty()) continue
        counts[k] = (counts[k] ?: 0) + 1
        last[k] = e
    }
    return counts.entries.sortedByDescending { it.value }.take(limit).map { (k, n) ->
        val e = last.getValue(k)
        RankItem(k, titleOf(e), subOf(e), n, e.id)
    }
}

internal fun buildStats(all: List<PlayEvent>, from: Long, to: Long = Long.MAX_VALUE): StatsSummary {
    val ev = all.filter { it.ts in from until to }
    val dayLabels = listOf("D", "S", "T", "Q", "Q", "S", "S")
    val today = startOfDay(System.currentTimeMillis())
    val last7 = IntArray(7)
    val labels = ArrayList<String>(7)
    for (i in 6 downTo 0) {
        val dayStart = today - i * 86_400_000L
        val cal = Calendar.getInstance().apply { timeInMillis = dayStart + 3_600_000L }
        labels.add(dayLabels[cal.get(Calendar.DAY_OF_WEEK) - 1])
    }
    for (e in all) {
        val idx = ((e.ts - (today - 6 * 86_400_000L)) / 86_400_000L).toInt()
        if (e.ts >= today - 6 * 86_400_000L && idx in 0..6) last7[idx]++
    }
    // sequência: dias consecutivos (até hoje/ontem) com pelo menos uma reprodução
    val days = all.map { startOfDay(it.ts) }.toHashSet()
    var streak = 0
    var d = if (today in days) today else today - 86_400_000L
    while (d in days) { streak++; d -= 86_400_000L }

    return StatsSummary(
        plays = ev.size,
        tracks = ev.map { it.id }.toHashSet().size,
        artists = ev.map { normKey(it.artist) }.filter { it.isNotEmpty() }.toHashSet().size,
        albums = ev.map { normKey(it.album) + "|" + normKey(it.artist) }.filter { !it.startsWith("|") }.toHashSet().size,
        listenedMs = ev.sumOf { it.listenedMs },
        topTracks = rank(ev, { it.id.toString() }, { it.title }, { it.artist }, 10),
        topArtists = rank(ev, { normKey(it.artist) }, { it.artist }, { "" }, 10),
        topAlbums = rank(ev, { normKey(it.album) + "|" + normKey(it.artist) }, { it.album }, { it.artist }, 10)
            .filter { it.title.isNotBlank() },
        topGenres = rank(ev, { normKey(it.genre) }, { it.genre.replaceFirstChar { c -> c.uppercase() } }, { "" }, 6),
        last7 = last7.toList(),
        last7Labels = labels,
        streakDays = streak
    )
}

internal fun formatListening(ms: Long): String {
    val totalMin = ms / 60_000L
    val h = totalMin / 60
    val m = totalMin % 60
    return when {
        h >= 1 -> "${h}h ${String.format(Locale.ROOT, "%02d", m)}min"
        totalMin >= 1 -> "${totalMin} min"
        ms > 0 -> "<1 min"
        else -> "0 min"
    }
}

internal fun formatCount(n: Int): String = String.format(Locale("pt", "BR"), "%,d", n)
