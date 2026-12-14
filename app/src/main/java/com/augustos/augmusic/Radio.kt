package com.augustos.augmusic

import java.util.Locale
import kotlin.math.ln
import kotlin.random.Random

/** "Rádio infinita": sorteia faixas da biblioteca, favorecendo o que você mais ouve e curte. */
internal object Radio {

    /**
     * Sorteio ponderado sem repetição. Peso = 1 + favorita + log(plays); faixas tocadas há pouco
     * ficam de fora e o mesmo artista em sequência é desencorajado.
     */
    fun nextBatch(
        pool: List<AudioTrack>,
        plays: Map<Long, Int>,
        favorites: Set<Long>,
        recentIds: Collection<Long>,
        count: Int,
        lastArtist: String?,
        random: Random = Random.Default
    ): List<AudioTrack> {
        if (pool.isEmpty() || count <= 0) return emptyList()
        val recent = recentIds.toHashSet()
        var candidates = pool.filter { it.id !in recent }
        if (candidates.size < count) candidates = pool
        val remaining = candidates.toMutableList()
        val out = ArrayList<AudioTrack>(count)
        var prevArtist = lastArtist?.let { normKey(it) }
        while (out.size < count && remaining.isNotEmpty()) {
            val weights = DoubleArray(remaining.size) { i ->
                val t = remaining[i]
                var w = 1.0
                if (t.id in favorites) w += 2.5
                w += ln(1.0 + (plays[t.id] ?: 0)) * 1.2
                if (prevArtist != null && normKey(t.artist) == prevArtist) w *= 0.12
                w
            }
            var r = random.nextDouble() * weights.sum()
            var pick = remaining.size - 1
            for (i in weights.indices) {
                r -= weights[i]
                if (r <= 0.0) { pick = i; break }
            }
            val chosen = remaining.removeAt(pick)
            out.add(chosen)
            prevArtist = normKey(chosen.artist)
        }
        return out
    }

    /** Gêneros mais frequentes da biblioteca (nome exibido, faixas). */
    fun genres(tracks: List<AudioTrack>, limit: Int = 12): List<Pair<String, List<AudioTrack>>> {
        val groups = LinkedHashMap<String, MutableList<AudioTrack>>()
        for (t in tracks) {
            val g = t.genre?.toString()?.trim().orEmpty()
            if (g.isEmpty() || g.equals("unknown", true) || g.equals("<unknown>", true)) continue
            groups.getOrPut(g.lowercase(Locale.ROOT)) { ArrayList() }.add(t)
        }
        return groups.values
            .sortedByDescending { it.size }
            .take(limit)
            .map { list ->
                val name = list.first().genre?.toString()?.trim().orEmpty()
                name.replaceFirstChar { it.uppercase() } to list
            }
    }

    /** Lista do dia: faixas ainda não ouvidas, embaralhadas com uma semente diária (estável no dia). */
    fun discover(tracks: List<AudioTrack>, plays: Map<Long, Int>, limit: Int = 60): List<AudioTrack> {
        val seed = startOfDay(System.currentTimeMillis()) / 86_400_000L
        val unplayed = tracks.filter { (plays[it.id] ?: 0) == 0 }
        return unplayed.shuffled(Random(seed)).take(limit)
    }

    /** Mix: outras músicas dos artistas que você mais ouve/curte, misturadas a descobertas. */
    fun discoverMix(
        tracks: List<AudioTrack>,
        plays: Map<Long, Int>,
        favorites: Set<Long>,
        limit: Int = 60
    ): List<AudioTrack> {
        val seed = startOfDay(System.currentTimeMillis()) / 86_400_000L + 17L
        val rnd = Random(seed)
        val liked = HashMap<String, Int>()
        for (t in tracks) {
            val s = (plays[t.id] ?: 0) + if (t.id in favorites) 3 else 0
            if (s > 0) liked[normKey(t.artist)] = (liked[normKey(t.artist)] ?: 0) + s
        }
        val top = liked.entries.sortedByDescending { it.value }.take(12).map { it.key }.toHashSet()
        val fromArtists = tracks.filter { normKey(it.artist) in top && (plays[it.id] ?: 0) <= 1 }
            .shuffled(rnd).take(limit / 2)
        val fresh = tracks.filter { (plays[it.id] ?: 0) == 0 && it !in fromArtists }
            .shuffled(rnd).take(limit - fromArtists.size)
        return (fromArtists + fresh).shuffled(rnd)
    }
}
