package com.augustos.augmusic

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Modo Online (V130): somente YouTube Music/YouTube, pela YouTube Data API v3 oficial (busca, em alta, duração)
 * e pelo player oficial incorporado (IFrame API). Sem login, sem contas, sem download e sem extração de áudio.
 * Tudo o que é pessoal (salvas, playlists, histórico, buscas) fica só neste aparelho, em files/online/.
 */
internal class OnlineTrack(
    val provider: String,
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val imageUrl: String?
) {
    val appUri: String get() = "https://music.youtube.com/watch?v=$id"
    val webUrl: String get() = "https://music.youtube.com/watch?v=$id"
    val key: String get() = "$provider:$id"
    fun withDuration(ms: Long) = OnlineTrack(provider, id, title, artist, album, ms, imageUrl)
}

internal class OnlinePlaylist(val id: String, val name: String, val tracks: List<OnlineTrack>)

internal class OnlineHistoryItem(val ts: Long, val track: OnlineTrack)

/** Preferências do modo online. A chave da API digitada pelo usuário é cifrada ([SecureStore]); arquivo fora do backup. */
internal class OnlineStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("wmusic_online", Context.MODE_PRIVATE)

    init { purgeLegacy() }

    /** V55/V125 tinham login do Spotify: apaga qualquer token ou dado que tenha sobrado. */
    private fun purgeLegacy() {
        val legacyKeys = listOf(
            "sp_access", "sp_refresh", "sp_expires", "sp_name", "sp_uid", "sp_client_id", "provider",
            "pkce_verifier", "pkce_state", "pkce_at", "sp_access_enc", "sp_refresh_enc", "pkce_verifier_enc"
        )
        if (legacyKeys.none { prefs.contains(it) } && !prefs.contains("yt_key")) return
        val e = prefs.edit()
        // chave do YouTube em texto puro (V55/V125) passa a ser cifrada
        prefs.getString("yt_key", null)?.let { old ->
            if (old.isNotBlank() && !prefs.contains("yt_key_enc")) SecureStore.encrypt(old)?.let { e.putString("yt_key_enc", it) }
            e.remove("yt_key")
        }
        legacyKeys.forEach { e.remove(it) }
        e.apply()
    }

    var online: Boolean
        get() = prefs.getBoolean("online", false)
        set(v) { prefs.edit().putBoolean("online", v).apply() }
    /** "music" (categoria Música) ou "video". */
    var youtubeMode: String
        get() = prefs.getString("yt_mode", "music") ?: "music"
        set(v) { prefs.edit().putString("yt_mode", v).apply() }
    var youtubeKey: String
        get() = prefs.getString("yt_key_enc", null)?.let { SecureStore.decrypt(it) } ?: ""
        set(v) {
            val enc = if (v.isBlank()) null else SecureStore.encrypt(v.trim())
            prefs.edit().apply { if (enc == null) remove("yt_key_enc") else putString("yt_key_enc", enc) }.apply()
        }

    fun clearAll() {
        prefs.edit().clear().apply()
        SecureStore.wipeKey()
    }
}

private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

private fun http(method: String, url: String, headers: Map<String, String> = emptyMap()): Pair<Int, String> {
    val conn = URL(url).openConnection() as HttpURLConnection
    try {
        conn.requestMethod = method
        conn.connectTimeout = 12_000
        conn.readTimeout = 20_000
        conn.setRequestProperty("User-Agent", "WMusic/130.0 (Android)")
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        return code to (stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty())
    } finally {
        conn.disconnect()
    }
}

private fun JSONArray?.objects(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

/** YouTube Data API v3 (oficial). Cada pesquisa custa 100 unidades da cota diária; em alta e durações custam 1. */
internal object YouTubeApi {
    private fun ytError(code: Int, body: String): Exception {
        val err = runCatching { JSONObject(body).optJSONObject("error") }.getOrNull()
        val reason = err?.optJSONArray("errors").objects().firstOrNull()?.optString("reason").orEmpty()
        val msg = err?.optString("message").orEmpty()
        return Exception(
            when {
                reason == "quotaExceeded" || reason == "dailyLimitExceeded" || reason == "rateLimitExceeded" ->
                    "A cota diária da API do YouTube acabou. A busca volta amanhã (ou aumente a cota no Google Cloud)."
                reason == "keyInvalid" || msg.contains("API key not valid", true) -> "A chave da API do YouTube é inválida."
                reason == "accessNotConfigured" || (reason == "forbidden" && msg.contains("not been used", true)) ->
                    "A YouTube Data API v3 não está ativada para esta chave."
                msg.contains("blocked", true) || msg.contains("restrict", true) ->
                    "A chave do YouTube está restrita (pacote/SHA-1 não confere). Ajuste as restrições no Google Cloud."
                code == 400 -> "Pedido inválido ao YouTube. $msg".trim()
                code == 403 -> "O YouTube recusou o acesso. $msg".trim()
                else -> "YouTube respondeu $code. $msg".trim()
            }
        )
    }

    private fun isoSeconds(iso: String): Long {
        val m = Regex("PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?").matchEntire(iso) ?: return 0L
        val (h, mi, se) = m.destructured
        return (h.toLongOrNull() ?: 0L) * 3600 + (mi.toLongOrNull() ?: 0L) * 60 + (se.toLongOrNull() ?: 0L)
    }

    private fun title(raw: String) = android.text.Html.fromHtml(raw, android.text.Html.FROM_HTML_MODE_LEGACY).toString()

    suspend fun search(key: String, query: String, musicOnly: Boolean = true): Result<List<OnlineTrack>> = withContext(Dispatchers.IO) {
        runCatching {
            val cacheKey = "yt_search_${if (musicOnly) "m" else "v"}_${query.trim().lowercase()}"
            OnlineCache.get(cacheKey)?.let { return@runCatching it }
            val url = "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video" +
                (if (musicOnly) "&videoCategoryId=10" else "") +
                "&maxResults=25&safeSearch=moderate&q=${enc(query)}&key=${enc(key)}"
            val (code, body) = http("GET", url)
            if (code !in 200..299) throw ytError(code, body)
            val found = JSONObject(body).optJSONArray("items").objects().mapNotNull { item ->
                val id = item.optJSONObject("id")?.optString("videoId").orEmpty()
                val sn = item.optJSONObject("snippet") ?: return@mapNotNull null
                if (id.isBlank()) return@mapNotNull null
                val thumbs = sn.optJSONObject("thumbnails")
                val img = thumbs?.optJSONObject("medium")?.optString("url") ?: thumbs?.optJSONObject("default")?.optString("url")
                OnlineTrack("youtube", id, title(sn.optString("title")), sn.optString("channelTitle").removeSuffix(" - Topic"), "", 0L, img)
            }
            val d = durations(key, found.map { it.id })
            found.map { it.withDuration(d[it.id] ?: 0L) }.also { OnlineCache.put(cacheKey, it) }
        }
    }

    /** Duração dos vídeos (1 unidade de cota para até 50 ids). */
    suspend fun durations(key: String, ids: List<String>): Map<String, Long> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyMap()
        runCatching {
            val (code, body) = http("GET", "https://www.googleapis.com/youtube/v3/videos?part=contentDetails&id=${enc(ids.joinToString(","))}&key=${enc(key)}")
            if (code !in 200..299) return@runCatching emptyMap<String, Long>()
            JSONObject(body).optJSONArray("items").objects().associate {
                it.optString("id") to isoSeconds(it.optJSONObject("contentDetails")?.optString("duration").orEmpty()) * 1000L
            }
        }.getOrDefault(emptyMap())
    }

    /** "Em alta" na categoria Música (1 unidade de cota). */
    suspend fun trending(key: String, region: String): Result<List<OnlineTrack>> = withContext(Dispatchers.IO) {
        runCatching {
            val cacheKey = "yt_trending_$region"
            OnlineCache.get(cacheKey)?.let { return@runCatching it }
            val url = "https://www.googleapis.com/youtube/v3/videos?part=snippet,contentDetails&chart=mostPopular&videoCategoryId=10" +
                "&regionCode=${enc(region)}&maxResults=25&key=${enc(key)}"
            val (code, body) = http("GET", url)
            if (code !in 200..299) throw ytError(code, body)
            JSONObject(body).optJSONArray("items").objects().mapNotNull { item ->
                val id = item.optString("id")
                val sn = item.optJSONObject("snippet") ?: return@mapNotNull null
                if (id.isBlank()) return@mapNotNull null
                val thumbs = sn.optJSONObject("thumbnails")
                val img = thumbs?.optJSONObject("medium")?.optString("url") ?: thumbs?.optJSONObject("default")?.optString("url")
                OnlineTrack(
                    "youtube", id, title(sn.optString("title")), sn.optString("channelTitle").removeSuffix(" - Topic"), "",
                    isoSeconds(item.optJSONObject("contentDetails")?.optString("duration").orEmpty()) * 1000L, img
                )
            }.also { OnlineCache.put(cacheKey, it) }
        }
    }
}

/** Letra sincronizada de uma faixa online (LRCLIB, serviço aberto): envia só título, artista e duração. */
internal object OnlineLyrics {
    suspend fun fetch(title: String, artist: String, durationSec: Int): List<LyricLine> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = title.replace(Regex("\\(.*?\\)|\\[.*?]"), "").substringBefore(" - ").trim().ifBlank { title }
            val url = "https://lrclib.net/api/get?track_name=${enc(clean)}&artist_name=${enc(artist)}" +
                (if (durationSec > 0) "&duration=$durationSec" else "")
            val (code, body) = http("GET", url)
            if (code !in 200..299) return@runCatching emptyList<LyricLine>()
            val synced = JSONObject(body).optString("syncedLyrics")
            if (synced.isBlank() || synced == "null") emptyList() else LyricsLoader.parseLrc(synced)
        }.getOrDefault(emptyList())
    }
}

/** Abre a faixa no app do YouTube Music (ou no navegador). */
internal fun openOnlineTrack(context: Context, track: OnlineTrack) {
    val web = Intent(Intent.ACTION_VIEW, Uri.parse(track.webUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(web) }.isFailure) context.toast("Não foi possível abrir o link.")
}

/**
 * Dados pessoais do modo Online (salvas, playlists, histórico e buscas). Ficam em files/online/ (fora do backup)
 * e pertencem somente ao usuário deste aparelho. Também apaga restos de versões anteriores (dados do Spotify).
 */
internal class OnlineLibraryStore(context: Context) {
    private val root = File(context.applicationContext.filesDir, "online").apply { mkdirs() }
    private val favs = File(root, "favs.json")
    private val lists = File(root, "playlists.json")
    private val hist = File(root, "history.json")
    private val searches = File(root, "searches.json")

    init { migrate(context.applicationContext) }

    private fun migrate(ctx: Context) {
        runCatching {
            // V125: lista única na raiz; V130 pré-lançamento: online/device.json
            val oldRoot = File(ctx.filesDir, "online_favs.json")
            val oldDevice = File(root, "device.json")
            val ytOld = listOf(oldRoot, oldDevice).filter { it.exists() }.flatMap { readTracks(it) }.filter { it.provider == "youtube" }
            if (ytOld.isNotEmpty()) {
                val mine = readTracks(favs)
                writeTracks(favs, mine + ytOld.filter { o -> mine.none { it.id == o.id } })
            }
            oldRoot.delete(); oldDevice.delete()
            // qualquer dado de conta do Spotify (arquivos u_*.json e legacy_spotify.json) é apagado
            root.listFiles()?.filter { it.name.startsWith("u_") || it.name.startsWith("legacy_spotify") }?.forEach { it.delete() }
        }
    }

    private fun trackJson(t: OnlineTrack) = JSONObject().put("provider", t.provider).put("id", t.id).put("title", t.title)
        .put("artist", t.artist).put("album", t.album).put("durationMs", t.durationMs).put("imageUrl", t.imageUrl ?: "")

    private fun trackFrom(o: JSONObject) = OnlineTrack(
        o.optString("provider", "youtube"), o.optString("id"), o.optString("title"), o.optString("artist"),
        o.optString("album"), o.optLong("durationMs"), o.optString("imageUrl").takeIf { it.isNotBlank() }
    )

    private fun readTracks(f: File): List<OnlineTrack> = runCatching {
        if (!f.exists()) return emptyList()
        JSONArray(f.readText(Charsets.UTF_8)).objects().map { trackFrom(it) }.filter { it.id.isNotBlank() && it.provider == "youtube" }
    }.getOrDefault(emptyList())

    private fun writeTracks(f: File, list: List<OnlineTrack>) {
        runCatching { f.writeText(JSONArray().apply { list.forEach { put(trackJson(it)) } }.toString(), Charsets.UTF_8) }
    }

    @Synchronized fun loadFavs(): List<OnlineTrack> = readTracks(favs)
    @Synchronized fun saveFavs(list: List<OnlineTrack>) = writeTracks(favs, list)

    @Synchronized fun loadPlaylists(): List<OnlinePlaylist> = runCatching {
        if (!lists.exists()) return emptyList()
        JSONArray(lists.readText(Charsets.UTF_8)).objects().map { o ->
            OnlinePlaylist(o.optString("id"), o.optString("name"), o.optJSONArray("tracks").objects().map { trackFrom(it) }.filter { it.id.isNotBlank() })
        }.filter { it.id.isNotBlank() }
    }.getOrDefault(emptyList())

    @Synchronized fun savePlaylists(list: List<OnlinePlaylist>) {
        runCatching {
            lists.writeText(
                JSONArray().apply {
                    list.forEach { p -> put(JSONObject().put("id", p.id).put("name", p.name).put("tracks", JSONArray().apply { p.tracks.forEach { put(trackJson(it)) } })) }
                }.toString(), Charsets.UTF_8
            )
        }
    }

    @Synchronized fun loadHistory(): List<OnlineHistoryItem> = runCatching {
        if (!hist.exists()) return emptyList()
        JSONArray(hist.readText(Charsets.UTF_8)).objects().map { OnlineHistoryItem(it.optLong("ts"), trackFrom(it.optJSONObject("track") ?: JSONObject())) }
            .filter { it.track.id.isNotBlank() }
    }.getOrDefault(emptyList())

    @Synchronized fun saveHistory(list: List<OnlineHistoryItem>) {
        runCatching {
            hist.writeText(
                JSONArray().apply { list.forEach { put(JSONObject().put("ts", it.ts).put("track", trackJson(it.track))) } }.toString(), Charsets.UTF_8
            )
        }
    }

    @Synchronized fun loadSearches(): List<String> = runCatching {
        if (!searches.exists()) return emptyList()
        JSONArray(searches.readText(Charsets.UTF_8)).let { a -> (0 until a.length()).map { a.optString(it) } }.filter { it.isNotBlank() }
    }.getOrDefault(emptyList())

    @Synchronized fun saveSearches(list: List<String>) {
        runCatching { searches.writeText(JSONArray(list).toString(), Charsets.UTF_8) }
    }

    @Synchronized fun deleteAll() { runCatching { root.listFiles()?.forEach { it.delete() } } }
}

/** Cache em memória (20 min) para poupar a cota da API. */
internal object OnlineCache {
    private class Entry(val at: Long, val tracks: List<OnlineTrack>)
    private val map = HashMap<String, Entry>()
    @Synchronized fun get(key: String): List<OnlineTrack>? = map[key]?.takeIf { System.currentTimeMillis() - it.at < 20 * 60_000L }?.tracks
    @Synchronized fun put(key: String, tracks: List<OnlineTrack>) { map[key] = Entry(System.currentTimeMillis(), tracks) }
    @Synchronized fun clear() { map.clear() }
}

private val imageCache = LruCache<String, ImageBitmap>(80)

/** Imagem remota simples (capas do YouTube), com cache em memória. */
@Composable
internal fun RemoteImage(url: String?, size: Dp, corner: Dp = 16.dp, modifier: Modifier = Modifier) {
    val c = WC
    val bmp = produceState<ImageBitmap?>(initialValue = url?.let { imageCache.get(it) }, url) {
        if (url == null) return@produceState
        imageCache.get(url)?.let { value = it; return@produceState }
        val loaded = withContext(Dispatchers.IO) {
            runCatching { URL(url).openStream().use { BitmapFactory.decodeStream(it) }?.asImageBitmap() }.getOrNull()
        }
        if (loaded != null) {
            imageCache.put(url, loaded)
            value = loaded
        }
    }.value
    val shape = RoundedCornerShape(corner)
    Box(modifier.then(Modifier.size(size)).clip(shape).background(c.surfaceHigh), contentAlignment = Alignment.Center) {
        if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
    }
}
