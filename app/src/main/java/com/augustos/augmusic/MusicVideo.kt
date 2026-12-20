package com.augustos.augmusic

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Videoclipes (V140): para uma música da biblioteca, procura o clipe pela YouTube Data API v3 oficial
 * (somente vídeos que permitem incorporação) e toca no player oficial do YouTube, com o vídeo visível.
 * Sem download e sem extração de áudio. Nada pessoal é enviado: só "artista título" da faixa pedida.
 */
internal class VideoPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("wmusic_video", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean("enabled", true)
        set(v) { prefs.edit().putBoolean("enabled", v).apply() }

    /** Chave digitada pelo usuário, cifrada com o Android Keystore. */
    var key: String
        get() = prefs.getString("key_enc", null)?.let { SecureStore.decrypt(it) } ?: ""
        set(v) {
            val enc = if (v.isBlank()) null else SecureStore.encrypt(v.trim())
            prefs.edit().apply { if (enc == null) remove("key_enc") else putString("key_enc", enc) }.apply()
        }
}

/** Remove os restos do modo Online das versões 55 a 130 (Spotify, YouTube Online): dados, tokens e salvas. */
internal object LegacyCleanup {
    fun run(context: Context) {
        val app = context.applicationContext
        runCatching {
            // a chave do YouTube que o usuário digitou antes continua valendo para os videoclipes
            val old = app.getSharedPreferences("wmusic_online", Context.MODE_PRIVATE)
            val oldKey = old.getString("yt_key_enc", null)?.let { SecureStore.decrypt(it) }
            val prefs = VideoPrefs(app)
            if (!oldKey.isNullOrBlank() && prefs.key.isBlank()) prefs.key = oldKey
            old.edit().clear().apply()
            app.deleteSharedPreferences("wmusic_online")
            java.io.File(app.filesDir, "online").deleteRecursively()
            java.io.File(app.filesDir, "online_favs.json").delete()
        }
    }
}

internal class VideoHit(val id: String, val title: String, val channel: String)

private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

internal object MusicVideoApi {
    private class Entry(val at: Long, val hits: List<VideoHit>)
    private val cache = HashMap<String, Entry>()

    private fun apiError(code: Int, body: String): Exception {
        val err = runCatching { JSONObject(body).optJSONObject("error") }.getOrNull()
        val reason = err?.optJSONArray("errors")?.optJSONObject(0)?.optString("reason").orEmpty()
        val msg = err?.optString("message").orEmpty()
        return Exception(
            when {
                reason == "quotaExceeded" || reason == "dailyLimitExceeded" || reason == "rateLimitExceeded" ->
                    "A cota diária da API do YouTube acabou. Tente amanhã ou aumente a cota no Google Cloud."
                reason == "keyInvalid" || msg.contains("API key not valid", true) -> "A chave da API do YouTube é inválida."
                reason == "accessNotConfigured" || (reason == "forbidden" && msg.contains("not been used", true)) ->
                    "A YouTube Data API v3 não está ativada para esta chave."
                msg.contains("blocked", true) || msg.contains("restrict", true) ->
                    "A chave do YouTube está restrita (pacote/SHA-1 não confere). Ajuste as restrições no Google Cloud."
                else -> "YouTube respondeu $code. $msg".trim()
            }
        )
    }

    /** Cache de buscas por 1 hora para poupar a cota. */
    suspend fun search(key: String, artist: String, title: String): Result<List<VideoHit>> = withContext(Dispatchers.IO) {
        runCatching {
            val known = artist.isNotBlank() && !artist.contains("desconhecido", true) && !artist.contains("unknown", true)
            val q = (if (known) "$artist " else "") + "$title official video"
            val cacheKey = q.lowercase()
            synchronized(cache) { cache[cacheKey]?.takeIf { System.currentTimeMillis() - it.at < 3_600_000L } }?.let { return@runCatching it.hits }
            val url = "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&videoCategoryId=10" +
                "&videoEmbeddable=true&videoSyndicated=true&safeSearch=moderate&maxResults=5&q=${enc(q)}&key=${enc(key)}"
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 12_000
                conn.readTimeout = 20_000
                conn.setRequestProperty("User-Agent", "WMusic/140.0 (Android)")
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (code !in 200..299) throw apiError(code, body)
                val items = JSONObject(body).optJSONArray("items")
                val hits = (0 until (items?.length() ?: 0)).mapNotNull { i ->
                    val o = items!!.optJSONObject(i) ?: return@mapNotNull null
                    val id = o.optJSONObject("id")?.optString("videoId").orEmpty()
                    val sn = o.optJSONObject("snippet") ?: return@mapNotNull null
                    if (id.isBlank()) null else VideoHit(
                        id, android.text.Html.fromHtml(sn.optString("title"), android.text.Html.FROM_HTML_MODE_LEGACY).toString(),
                        sn.optString("channelTitle").removeSuffix(" - Topic")
                    )
                }
                synchronized(cache) { cache[cacheKey] = Entry(System.currentTimeMillis(), hits) }
                hits
            } catch (e: IOException) {
                throw Exception("Sem internet. Verifique a conexão e tente de novo.")
            } finally {
                conn.disconnect()
            }
        }
    }
}

private const val VIDEO_ORIGIN = "https://wmusic.local"

private fun videoHtml(id: String) = """
<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body{margin:0;height:100%;background:#000;overflow:hidden}iframe{position:absolute;inset:0;width:100%;height:100%;border:0}</style></head>
<body><iframe src="https://www.youtube.com/embed/$id?autoplay=1&playsinline=1&rel=0&origin=${enc(VIDEO_ORIGIN)}"
 allow="autoplay; encrypted-media; picture-in-picture" allowfullscreen></iframe></body></html>
"""

@SuppressLint("SetJavaScriptEnabled")
private fun newVideoWebView(context: Context): WebView = WebView(context).apply {
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.mediaPlaybackRequiresUserGesture = false
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.javaScriptCanOpenWindowsAutomatically = false
    settings.setSupportMultipleWindows(false)
    webChromeClient = WebChromeClient()
    webViewClient = object : WebViewClient() {
        /** Só navega dentro do YouTube; links para fora são bloqueados. */
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            val host = request?.url?.host.orEmpty()
            val ok = host.endsWith("youtube.com") || host.endsWith("youtube-nocookie.com") || host.endsWith("ytimg.com") ||
                host.endsWith("googlevideo.com") || host.endsWith("google.com") || host.endsWith("gstatic.com") || host == "wmusic.local"
            return !ok
        }
    }
}

@Composable
internal fun MusicVideoSheet(title: String, artist: String, apiKey: String, onOpenSettings: () -> Unit, onDismiss: () -> Unit) {
    val c = WC
    val context = LocalContext.current
    var hits by remember { mutableStateOf<List<VideoHit>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf(0) }
    var attempt by remember { mutableStateOf(0) }
    val web = remember { newVideoWebView(context) }
    DisposableEffect(Unit) { onDispose { runCatching { (web.parent as? android.view.ViewGroup)?.removeView(web); web.destroy() } } }

    LaunchedEffect(apiKey, title, artist, attempt) {
        hits = null; error = null; selected = 0
        if (apiKey.isBlank()) return@LaunchedEffect
        MusicVideoApi.search(apiKey, artist, title)
            .onSuccess { hits = it }
            .onFailure { error = it.message ?: "Falha na busca." }
    }
    val current = hits?.getOrNull(selected)
    LaunchedEffect(current?.id) {
        current?.let { web.loadDataWithBaseURL("$VIDEO_ORIGIN/", videoHtml(it.id), "text/html", "utf-8", null) }
    }

    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 26.dp)) {
            Text("Videoclipe de $title", color = c.text, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(artist, color = c.muted, fontSize = 15.sp, maxLines = 1, modifier = Modifier.padding(bottom = 12.dp))
            when {
                apiKey.isBlank() -> {
                    Text("Configure a chave do YouTube em Configurações > Videoclipes.", color = c.muted, fontSize = 15.sp)
                    GlassButton(onClick = { onDismiss(); onOpenSettings() }, modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) { Text("Configurações") }
                }
                error != null -> {
                    Text(error ?: "", color = c.danger, fontSize = 15.sp)
                    GlassButton(onClick = { attempt++ }, modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) { Text("Tentar de novo") }
                }
                hits == null -> Row(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = c.accent, modifier = Modifier.height(26.dp))
                    Spacer(Modifier.padding(start = 12.dp))
                    Text("Procurando o videoclipe…", color = c.muted, fontSize = 15.sp)
                }
                hits.isNullOrEmpty() -> Text("Nenhum videoclipe encontrado para esta música.", color = c.muted, fontSize = 15.sp)
                else -> {
                    // o vídeo fica sempre visível (regra do YouTube para players incorporados)
                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(22.dp)).background(Color.Black)) {
                        AndroidView(factory = { (web.parent as? android.view.ViewGroup)?.removeView(web); web }, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                    }
                    current?.let {
                        Text(it.title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
                        Text(it.channel, color = c.muted, fontSize = 13.sp, maxLines = 1)
                    }
                    Text("A música foi pausada enquanto o videoclipe toca.", color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    val others = hits.orEmpty()
                    if (others.size > 1) {
                        Text("Outras opções", color = c.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
                        others.forEachIndexed { i, h ->
                            if (i != selected) Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { selected = i }.padding(vertical = 8.dp, horizontal = 6.dp)
                            ) {
                                Text(h.title, color = c.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(h.channel, color = c.muted, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                    GlassButton(
                        onClick = {
                            val id = current?.id ?: return@GlassButton
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$id")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        },
                        prominent = false, modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
                    ) { Text("Abrir no YouTube") }
                }
            }
            Text("Conteúdo fornecido pelo YouTube.", color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 16.dp))
        }
    }
}
