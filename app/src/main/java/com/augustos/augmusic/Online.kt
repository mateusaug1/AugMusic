package com.augustos.augmusic

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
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
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Modo Online (V55): Spotify (login oficial OAuth + Web API) e YouTube Music (busca pela YouTube Data API).
 * Escrito do zero sobre APIs documentadas; não reaproveita código de terceiros nem contorna proteções.
 * A reprodução é entregue ao app oficial (Spotify / YouTube Music) por link.
 */
internal class OnlineTrack(
    val provider: String,          // "spotify" | "youtube"
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val imageUrl: String?
) {
    val appUri: String get() = if (provider == "spotify") "spotify:track:$id" else "https://music.youtube.com/watch?v=$id"
    fun withDuration(ms: Long) = OnlineTrack(provider, id, title, artist, album, ms, imageUrl)
    val key: String get() = "$provider:$id"
    val webUrl: String get() = if (provider == "spotify") "https://open.spotify.com/track/$id" else "https://music.youtube.com/watch?v=$id"
}

internal class OnlinePlaylist(val id: String, val name: String, val total: Int, val imageUrl: String?)

internal class SpotifyTokens(val access: String, val refresh: String?, val expiresAtMs: Long)

/** Preferências do modo online (arquivo próprio; não entra no backup, pois guarda tokens e chaves). */
internal class OnlineStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("wmusic_online", Context.MODE_PRIVATE)

    var online: Boolean
        get() = prefs.getBoolean("online", false)
        set(v) { prefs.edit().putBoolean("online", v).apply() }
    var provider: String
        get() = prefs.getString("provider", "youtube") ?: "youtube"
        set(v) { prefs.edit().putString("provider", v).apply() }
    var spotifyClientId: String
        get() = prefs.getString("sp_client_id", "") ?: ""
        set(v) { prefs.edit().putString("sp_client_id", v.trim()).apply() }
    var youtubeKey: String
        get() = prefs.getString("yt_key", "") ?: ""
        set(v) { prefs.edit().putString("yt_key", v.trim()).apply() }
    var spotifyAccess: String?
        get() = prefs.getString("sp_access", null)
        set(v) { prefs.edit().putString("sp_access", v).apply() }
    var spotifyRefresh: String?
        get() = prefs.getString("sp_refresh", null)
        set(v) { prefs.edit().putString("sp_refresh", v).apply() }
    var spotifyExpires: Long
        get() = prefs.getLong("sp_expires", 0L)
        set(v) { prefs.edit().putLong("sp_expires", v).apply() }
    var spotifyName: String?
        get() = prefs.getString("sp_name", null)
        set(v) { prefs.edit().putString("sp_name", v).apply() }
    var pkceVerifier: String?
        get() = prefs.getString("pkce_verifier", null)
        set(v) { prefs.edit().putString("pkce_verifier", v).apply() }
    var pkceState: String?
        get() = prefs.getString("pkce_state", null)
        set(v) { prefs.edit().putString("pkce_state", v).apply() }

    fun clearSpotify() {
        prefs.edit().remove("sp_access").remove("sp_refresh").remove("sp_expires").remove("sp_name")
            .remove("pkce_verifier").remove("pkce_state").apply()
    }
}

private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

private fun http(method: String, url: String, headers: Map<String, String> = emptyMap(), form: String? = null, json: String? = null): Pair<Int, String> {
    val conn = URL(url).openConnection() as HttpURLConnection
    try {
        conn.requestMethod = method
        conn.connectTimeout = 12_000
        conn.readTimeout = 20_000
        conn.setRequestProperty("User-Agent", "WMusic/55.0")
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        if (form != null) {
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            conn.outputStream.use { it.write(form.toByteArray(Charsets.UTF_8)) }
        }
        if (json != null) {
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        return code to (stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty())
    } finally {
        conn.disconnect()
    }
}

private fun JSONArray?.objects(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

private fun spotifyError(code: Int, body: String): Exception {
    val msg = runCatching {
        val o = JSONObject(body)
        o.optJSONObject("error")?.optString("message").takeUnless { it.isNullOrBlank() } ?: o.optString("error_description")
    }.getOrNull().orEmpty()
    return Exception(
        when (code) {
            401 -> "Sessão do Spotify expirada. Entre de novo."
            403 -> "O Spotify recusou o acesso (conta fora da lista do app ou dono sem Premium). $msg".trim()
            429 -> "Muitas requisições ao Spotify. Aguarde um pouco."
            else -> "Spotify respondeu $code. $msg".trim()
        }
    )
}

/** Cliente da Web API oficial do Spotify (OAuth 2.0 com PKCE; sem segredo do app no aparelho). */
internal object SpotifyApi {
    const val REDIRECT = "wmusic://spotify-callback"
    private const val SCOPES = "user-library-read playlist-read-private playlist-read-collaborative user-read-private " +
        "user-read-recently-played user-top-read user-read-playback-state user-modify-playback-state"

    fun newVerifier(): String {
        val bytes = ByteArray(64)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
    }

    fun challenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
    }

    fun authorizeUrl(clientId: String, challenge: String, state: String): String =
        "https://accounts.spotify.com/authorize?response_type=code" +
            "&client_id=${enc(clientId)}&scope=${enc(SCOPES)}&redirect_uri=${enc(REDIRECT)}" +
            "&code_challenge_method=S256&code_challenge=${enc(challenge)}&state=${enc(state)}"

    private fun parseTokens(body: String, oldRefresh: String?): SpotifyTokens {
        val o = JSONObject(body)
        return SpotifyTokens(
            access = o.getString("access_token"),
            refresh = o.optString("refresh_token").takeIf { it.isNotBlank() } ?: oldRefresh,
            expiresAtMs = System.currentTimeMillis() + o.optLong("expires_in", 3600L) * 1000L
        )
    }

    suspend fun exchange(clientId: String, code: String, verifier: String): Result<SpotifyTokens> = withContext(Dispatchers.IO) {
        runCatching {
            val form = "grant_type=authorization_code&code=${enc(code)}&redirect_uri=${enc(REDIRECT)}" +
                "&client_id=${enc(clientId)}&code_verifier=${enc(verifier)}"
            val (c, b) = http("POST", "https://accounts.spotify.com/api/token", form = form)
            if (c !in 200..299) throw spotifyError(c, b)
            parseTokens(b, null)
        }
    }

    suspend fun refresh(clientId: String, refreshToken: String): Result<SpotifyTokens> = withContext(Dispatchers.IO) {
        runCatching {
            val form = "grant_type=refresh_token&refresh_token=${enc(refreshToken)}&client_id=${enc(clientId)}"
            val (c, b) = http("POST", "https://accounts.spotify.com/api/token", form = form)
            if (c !in 200..299) throw spotifyError(c, b)
            parseTokens(b, refreshToken)
        }
    }

    private fun get(token: String, path: String): String {
        val (c, b) = http("GET", "https://api.spotify.com/v1$path", mapOf("Authorization" to "Bearer $token"))
        if (c !in 200..299) throw spotifyError(c, b)
        return b
    }

    internal fun parseTrack(t: JSONObject?): OnlineTrack? {
        if (t == null || t.optBoolean("is_local", false)) return null
        val id = t.optString("id")
        if (id.isBlank() || t.optString("type", "track") != "track") return null
        val artists = t.optJSONArray("artists").objects().map { it.optString("name") }.filter { it.isNotBlank() }.joinToString(", ")
        val album = t.optJSONObject("album")
        val images = album?.optJSONArray("images").objects()
        val img = images.getOrNull(1)?.optString("url") ?: images.firstOrNull()?.optString("url")
        return OnlineTrack("spotify", id, t.optString("name"), artists, album?.optString("name").orEmpty(), t.optLong("duration_ms"), img)
    }

    suspend fun displayName(token: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val o = JSONObject(get(token, "/me"))
            o.optString("display_name").takeIf { it.isNotBlank() } ?: o.optString("id")
        }.getOrNull()
    }

    suspend fun likedTracks(token: String): Result<List<OnlineTrack>> = withContext(Dispatchers.IO) {
        runCatching {
            JSONObject(get(token, "/me/tracks?limit=50")).optJSONArray("items").objects()
                .mapNotNull { parseTrack(it.optJSONObject("track") ?: it.optJSONObject("item")) }
        }
    }

    suspend fun playlists(token: String): Result<List<OnlinePlaylist>> = withContext(Dispatchers.IO) {
        runCatching {
            JSONObject(get(token, "/me/playlists?limit=50")).optJSONArray("items").objects().map { p ->
                val total = p.optJSONObject("items")?.optInt("total") ?: p.optJSONObject("tracks")?.optInt("total") ?: 0
                OnlinePlaylist(p.optString("id"), p.optString("name"), total, p.optJSONArray("images").objects().firstOrNull()?.optString("url"))
            }
        }
    }

    /** Desde fev/2026 o caminho é /items (o antigo /tracks foi removido). */
    suspend fun playlistItems(token: String, id: String): Result<List<OnlineTrack>> = withContext(Dispatchers.IO) {
        runCatching {
            JSONObject(get(token, "/playlists/${enc(id)}/items?limit=50")).optJSONArray("items").objects()
                .mapNotNull { parseTrack(it.optJSONObject("item") ?: it.optJSONObject("track")) }
        }
    }


    suspend fun recentlyPlayed(token: String): Result<List<OnlineTrack>> = withContext(Dispatchers.IO) {
        runCatching {
            val seen = HashSet<String>()
            JSONObject(get(token, "/me/player/recently-played?limit=30")).optJSONArray("items").objects()
                .mapNotNull { parseTrack(it.optJSONObject("track")) }.filter { seen.add(it.id) }
        }
    }

    suspend fun topTracks(token: String): Result<List<OnlineTrack>> = withContext(Dispatchers.IO) {
        runCatching {
            JSONObject(get(token, "/me/top/tracks?limit=20&time_range=short_term")).optJSONArray("items").objects()
                .mapNotNull { parseTrack(it) }
        }
    }

    /** Busca limitada a 10 resultados por página (regra da API desde fev/2026). */
    suspend fun search(token: String, query: String, offset: Int = 0): Result<List<OnlineTrack>> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(get(token, "/search?type=track&limit=10&offset=$offset&q=${enc(query)}"))
            val arr = root.optJSONObject("tracks")?.optJSONArray("items") ?: root.optJSONObject("items")?.optJSONArray("items")
            arr.objects().mapNotNull { parseTrack(it.optJSONObject("item") ?: it) }
        }
    }
}

/** Busca no YouTube Music pela YouTube Data API v3 oficial (exige uma chave de API gratuita do usuário). */
internal object YouTubeApi {
    suspend fun search(key: String, query: String): Result<List<OnlineTrack>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&videoCategoryId=10" +
                "&maxResults=25&q=${enc(query)}&key=${enc(key)}"
            val (code, body) = http("GET", url)
            if (code !in 200..299) {
                val msg = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull().orEmpty()
                throw Exception(if (code == 403) "A chave do YouTube foi recusada ou a cota acabou. $msg".trim() else "YouTube respondeu $code. $msg".trim())
            }
            val found = JSONObject(body).optJSONArray("items").objects().mapNotNull { item ->
                val id = item.optJSONObject("id")?.optString("videoId").orEmpty()
                val sn = item.optJSONObject("snippet") ?: return@mapNotNull null
                if (id.isBlank()) return@mapNotNull null
                val thumbs = sn.optJSONObject("thumbnails")
                val img = thumbs?.optJSONObject("medium")?.optString("url") ?: thumbs?.optJSONObject("default")?.optString("url")
                val title = android.text.Html.fromHtml(sn.optString("title"), android.text.Html.FROM_HTML_MODE_LEGACY).toString()
                val channel = sn.optString("channelTitle").removeSuffix(" - Topic")
                OnlineTrack("youtube", id, title, channel, "", 0L, img)
            }
            val d = durations(key, found.map { it.id })
            found.map { it.withDuration(d[it.id] ?: 0L) }
        }
    }

    private fun isoSeconds(iso: String): Long {
        val m = Regex("PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?").matchEntire(iso) ?: return 0L
        val (h, mi, se) = m.destructured
        return (h.toLongOrNull() ?: 0L) * 3600 + (mi.toLongOrNull() ?: 0L) * 60 + (se.toLongOrNull() ?: 0L)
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

    /** "Em alta" na categoria Música (custa só 1 unidade de cota). */
    suspend fun trending(key: String, region: String): Result<List<OnlineTrack>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://www.googleapis.com/youtube/v3/videos?part=snippet,contentDetails&chart=mostPopular&videoCategoryId=10" +
                "&regionCode=${enc(region)}&maxResults=25&key=${enc(key)}"
            val (code, body) = http("GET", url)
            if (code !in 200..299) {
                val msg = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull().orEmpty()
                throw Exception(if (code == 403) "A chave do YouTube foi recusada ou a cota acabou. $msg".trim() else "YouTube respondeu $code. $msg".trim())
            }
            JSONObject(body).optJSONArray("items").objects().mapNotNull { item ->
                val id = item.optString("id")
                val sn = item.optJSONObject("snippet") ?: return@mapNotNull null
                if (id.isBlank()) return@mapNotNull null
                val thumbs = sn.optJSONObject("thumbnails")
                val img = thumbs?.optJSONObject("medium")?.optString("url") ?: thumbs?.optJSONObject("default")?.optString("url")
                val title = android.text.Html.fromHtml(sn.optString("title"), android.text.Html.FROM_HTML_MODE_LEGACY).toString()
                OnlineTrack(
                    "youtube", id, title, sn.optString("channelTitle").removeSuffix(" - Topic"), "",
                    isoSeconds(item.optJSONObject("contentDetails")?.optString("duration").orEmpty()) * 1000L, img
                )
            }
        }
    }
}

// ------------------------------------------------------------------ controle remoto do Spotify (Web API oficial)

internal class SpotifyNow(val track: OnlineTrack?, val playing: Boolean, val progressMs: Long, val deviceName: String?)

private class NoActiveDevice : Exception("Nenhum aparelho Spotify ativo. Abra o app do Spotify e tente de novo.")

/** Controla o app do Spotify (Spotify Connect) pela Web API oficial. Exige Spotify Premium. */
internal object SpotifyPlayer {
    private fun call(token: String, method: String, path: String, json: String? = null): Pair<Int, String> =
        http(method, "https://api.spotify.com/v1$path", mapOf("Authorization" to "Bearer $token"), json = json)

    private fun check(c: Int, b: String) {
        when {
            c in 200..299 -> Unit
            c == 404 -> throw NoActiveDevice()
            c == 403 -> throw Exception("O controle remoto do Spotify exige Premium. Se você é Premium, saia e entre de novo para conceder o acesso.")
            else -> throw spotifyError(c, b)
        }
    }

    private suspend fun firstDeviceId(token: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val (c, b) = call(token, "GET", "/me/player/devices")
            if (c !in 200..299) null
            else JSONObject(b).optJSONArray("devices").objects().let { list ->
                (list.firstOrNull { it.optBoolean("is_active") } ?: list.firstOrNull())?.optString("id")
            }
        }.getOrNull()
    }

    /** Toca a lista começando pela primeira URI no aparelho ativo (ou no primeiro disponível). */
    suspend fun play(token: String, uris: List<String>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().put("uris", JSONArray(uris)).toString()
            val (c, b) = call(token, "PUT", "/me/player/play", body)
            if (c == 404) {
                val dev = firstDeviceId(token) ?: throw NoActiveDevice()
                val (c2, b2) = call(token, "PUT", "/me/player/play?device_id=${enc(dev)}", body)
                check(c2, b2)
            } else check(c, b)
        }
    }

    suspend fun pause(token: String): Result<Unit> = withContext(Dispatchers.IO) { runCatching { val (c, b) = call(token, "PUT", "/me/player/pause", ""); check(c, b) } }
    suspend fun resume(token: String): Result<Unit> = withContext(Dispatchers.IO) { runCatching { val (c, b) = call(token, "PUT", "/me/player/play", ""); check(c, b) } }
    suspend fun next(token: String): Result<Unit> = withContext(Dispatchers.IO) { runCatching { val (c, b) = call(token, "POST", "/me/player/next", ""); check(c, b) } }
    suspend fun previous(token: String): Result<Unit> = withContext(Dispatchers.IO) { runCatching { val (c, b) = call(token, "POST", "/me/player/previous", ""); check(c, b) } }

    suspend fun state(token: String): SpotifyNow? = withContext(Dispatchers.IO) {
        runCatching {
            val (c, b) = call(token, "GET", "/me/player")
            if (c != 200 || b.isBlank()) return@runCatching null
            val o = JSONObject(b)
            SpotifyNow(
                SpotifyApi.parseTrack(o.optJSONObject("item")), o.optBoolean("is_playing"),
                o.optLong("progress_ms"), o.optJSONObject("device")?.optString("name")
            )
        }.getOrNull()
    }
}

/** Faixas salvas pelo usuário no modo Online (vale para Spotify e YouTube), guardadas só no aparelho. */
internal class OnlineFavorites(context: Context) {
    private val file = java.io.File(context.applicationContext.filesDir, "online_favs.json")

    @Synchronized
    fun load(): List<OnlineTrack> = runCatching {
        if (!file.exists()) return emptyList()
        JSONArray(file.readText(Charsets.UTF_8)).objects().map {
            OnlineTrack(
                it.optString("provider"), it.optString("id"), it.optString("title"), it.optString("artist"),
                it.optString("album"), it.optLong("durationMs"), it.optString("imageUrl").takeIf { u -> u.isNotBlank() }
            )
        }
    }.getOrDefault(emptyList())

    @Synchronized
    fun save(list: List<OnlineTrack>) {
        runCatching {
            val arr = JSONArray()
            list.forEach { t ->
                arr.put(
                    JSONObject().put("provider", t.provider).put("id", t.id).put("title", t.title).put("artist", t.artist)
                        .put("album", t.album).put("durationMs", t.durationMs).put("imageUrl", t.imageUrl ?: "")
                )
            }
            file.writeText(arr.toString(), Charsets.UTF_8)
        }
    }
}

/** Cache em memória (20 min) para poupar a cota das APIs. */
internal object OnlineCache {
    private class Entry(val at: Long, val tracks: List<OnlineTrack>)
    private val map = HashMap<String, Entry>()
    @Synchronized fun get(key: String): List<OnlineTrack>? = map[key]?.takeIf { System.currentTimeMillis() - it.at < 20 * 60_000L }?.tracks
    @Synchronized fun put(key: String, tracks: List<OnlineTrack>) { map[key] = Entry(System.currentTimeMillis(), tracks) }
}

/** Entrega a faixa ao app oficial (ou ao navegador, se o app não estiver instalado). */
internal fun openOnlineTrack(context: Context, track: OnlineTrack) {
    val first = Intent(Intent.ACTION_VIEW, Uri.parse(track.appUri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(first) }.isSuccess) return
    val web = Intent(Intent.ACTION_VIEW, Uri.parse(track.webUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(web) }.isFailure) context.toast("Não foi possível abrir o link.")
}

private val imageCache = LruCache<String, ImageBitmap>(80)

/** Imagem remota simples (capas do Spotify/YouTube), com cache em memória. */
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
