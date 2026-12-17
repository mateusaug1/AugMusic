package com.augustos.augmusic

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

private const val YT_ORIGIN = "https://wmusic.local"

private val YT_HTML = """
<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body{margin:0;height:100%;background:#000;overflow:hidden}#p{position:absolute;inset:0;width:100%;height:100%}</style></head>
<body><div id="p"></div>
<script src="https://www.youtube.com/iframe_api"></script>
<script>
var player;
function onYouTubeIframeAPIReady(){
  player = new YT.Player('p',{width:'100%',height:'100%',
    playerVars:{autoplay:1,playsinline:1,rel:0,origin:'ORIGIN'},
    events:{onReady:function(){WM.onReady();},onStateChange:function(e){WM.onState(e.data);},onError:function(e){WM.onError(e.data);}}});
  setInterval(function(){
    try{ if(player&&player.getCurrentTime){ WM.onTime(Math.floor(player.getCurrentTime()*1000), Math.floor((player.getDuration()||0)*1000)); } }catch(e){}
  },500);
}
function wmLoad(id){ player.loadVideoById(id); }
function wmToggle(){ var s=player.getPlayerState(); if(s==1){player.pauseVideo();}else{player.playVideo();} }
function wmPlay(){ player.playVideo(); }
function wmPause(){ player.pauseVideo(); }
function wmSeek(sec){ player.seekTo(sec,true); }
function wmRate(r){ player.setPlaybackRate(r); }
function wmStop(){ player.stopVideo(); }
</script></body></html>
""".replace("ORIGIN", YT_ORIGIN)

/**
 * Único player do YouTube do app (player oficial incorporado, IFrame API). Vive no AppRoot para a música continuar
 * enquanto o usuário navega; o vídeo fica sempre visível (mini player ou player completo), como exigem as regras do YouTube.
 */
@SuppressLint("SetJavaScriptEnabled")
internal class YtHost(context: Context, private val vm: MainViewModel) {
    val web = WebView(context)
    var playing by mutableStateOf(false)
        private set
    var buffering by mutableStateOf(false)
        private set
    var posMs by mutableLongStateOf(0L)
        private set
    var durMs by mutableLongStateOf(0L)
        private set
    var rate by mutableFloatStateOf(1f)
        private set
    var error by mutableStateOf<String?>(null)

    private var loadedId: String? = null
    private var pending: String? = null
    private var ready = false
    private var startedFor: String? = null
    private val main = Handler(Looper.getMainLooper())

    inner class Bridge {
        @JavascriptInterface fun onReady() { main.post { ready = true; pending?.let { eval("wmLoad('$it')"); pending = null; if (rate != 1f) eval("wmRate($rate)") } } }
        @JavascriptInterface fun onState(s: Int) { main.post { handleState(s) } }
        @JavascriptInterface fun onTime(cur: Long, dur: Long) { main.post { posMs = cur; durMs = dur } }
        @JavascriptInterface fun onError(code: Int) { main.post { handleError(code) } }
    }

    init {
        web.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        with(web.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            // endurecimento: o player só precisa de rede; sem arquivos locais, sem janelas, sem geolocalização
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            setGeolocationEnabled(false)
        }
        web.webChromeClient = WebChromeClient()
        web.webViewClient = object : WebViewClient() {
            /** Bloqueia navegação para fora do YouTube (links, redirecionamentos). */
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val host = request?.url?.host.orEmpty()
                val ok = host.endsWith("youtube.com") || host.endsWith("youtube-nocookie.com") ||
                    host.endsWith("ytimg.com") || host.endsWith("googlevideo.com") || host == "wmusic.local"
                return !ok
            }
        }
        web.addJavascriptInterface(Bridge(), "WM")
        web.loadDataWithBaseURL("$YT_ORIGIN/", YT_HTML, "text/html", "utf-8", null)
    }

    private fun eval(js: String) { web.evaluateJavascript(js, null) }

    private fun handleState(s: Int) {
        when (s) {
            0 -> { playing = false; buffering = false; vm.onYtEnded() }
            1 -> {
                playing = true; buffering = false; error = null
                val id = loadedId
                if (id != null && startedFor != id) { startedFor = id; vm.onYtStarted(id) }
            }
            2 -> playing = false
            3 -> buffering = true
        }
    }

    private fun handleError(code: Int) {
        playing = false
        error = if (code == 101 || code == 150 || code == 153) "Este vídeo não permite reprodução incorporada." else "Erro do player ($code)."
    }

    fun load(id: String) {
        if (id == loadedId && error == null) return
        loadedId = id
        startedFor = null
        error = null
        posMs = 0L
        durMs = 0L
        if (ready) eval("wmLoad('$id')") else pending = id
    }

    fun play() { eval("wmPlay()") }
    fun pause() { eval("wmPause()") }
    fun toggle() { eval("wmToggle()") }
    fun seek(ms: Long) { posMs = ms; eval("wmSeek(${ms / 1000.0})") }
    fun restart() { seek(0L); play() }
    fun changePlaybackRate(r: Float) {
        rate = r.coerceIn(0.25f, 2f)
        eval("wmRate($rate)")
    }

    /** Para o vídeo e esquece a faixa (usado ao sair do modo Online). */
    fun stop() {
        eval("wmStop()")
        loadedId = null
        pending = null
        playing = false
        posMs = 0L
        durMs = 0L
    }

    fun destroy() {
        runCatching { web.removeJavascriptInterface("WM") }
        (web.parent as? ViewGroup)?.removeView(web)
        runCatching { web.destroy() }
    }
}

/** Mostra o WebView do [YtHost]. Só pode haver uma instância visível por vez (o WebView é único). */
@Composable
internal fun YtVideoView(host: YtHost, modifier: Modifier = Modifier) {
    AndroidView(
        factory = {
            (host.web.parent as? ViewGroup)?.removeView(host.web)
            host.web
        },
        modifier = modifier,
        onRelease = { v -> (v.parent as? ViewGroup)?.removeView(v) }
    )
}
