package com.augustos.augmusic

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

private const val YT_ORIGIN = "https://wmusic.local"

private fun ytHtml(videoId: String): String = """
<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body{margin:0;height:100%;background:#000;overflow:hidden}#p{position:absolute;inset:0;width:100%;height:100%}</style></head>
<body><div id="p"></div>
<script src="https://www.youtube.com/iframe_api"></script>
<script>
var player;
function onYouTubeIframeAPIReady(){
  player = new YT.Player('p',{width:'100%',height:'100%',videoId:'$videoId',
    playerVars:{autoplay:1,playsinline:1,rel:0,origin:'$YT_ORIGIN'},
    events:{onStateChange:function(e){WM.onState(e.data)},onError:function(e){WM.onError(e.data)}}});
}
function wmLoad(id){ if(player&&player.loadVideoById){player.loadVideoById(id);} }
function wmToggle(){ if(!player) return; var s=player.getPlayerState(); if(s==1){player.pauseVideo();}else{player.playVideo();} }
</script></body></html>
"""

private class YtBridge(private val stateCb: (Int) -> Unit, private val errCb: (Int) -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    @JavascriptInterface fun onState(state: Int) { main.post { stateCb.invoke(state) } }
    @JavascriptInterface fun onError(code: Int) { main.post { errCb.invoke(code) } }
}

/**
 * Player do YouTube dentro do app, pelo player oficial incorporado (IFrame API). O vídeo fica visível
 * (regra do YouTube para embeds) e a reprodução vale enquanto este painel está aberto.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun YouTubePlayerSheet(vm: MainViewModel, onDismiss: () -> Unit) {
    val c = WC
    val context = LocalContext.current
    val queue = vm.ytQueue
    val index = vm.ytIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0))
    val track = queue.getOrNull(index) ?: return
    var web by remember { mutableStateOf<WebView?>(null) }
    var playing by remember { mutableStateOf(false) }
    var loadedId by remember { mutableStateOf(track.id) }
    var note by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(track.id, web) {
        val w = web ?: return@LaunchedEffect
        if (track.id != loadedId) {
            loadedId = track.id
            note = null
            w.evaluateJavascript("wmLoad('${track.id}')", null)
        }
    }
    DisposableEffect(Unit) { onDispose { web?.destroy() } }

    GlassModalSheet(onDismiss = onDismiss, skipPartiallyExpanded = true) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(24.dp)).background(androidx.compose.ui.graphics.Color.Black)) {
                AndroidView(
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            webChromeClient = WebChromeClient()
                            webViewClient = WebViewClient()
                            addJavascriptInterface(
                                YtBridge(
                                    stateCb = { st ->
                                        playing = st == 1
                                        if (st == 0) vm.ytStep(1)     // terminou: próxima da fila
                                    },
                                    errCb = { code ->
                                        note = if (code == 101 || code == 150 || code == 153) "Este vídeo não permite reprodução incorporada. Use \"Abrir no YouTube Music\"." else "Erro do player ($code)."
                                    }
                                ),
                                "WM"
                            )
                            loadDataWithBaseURL("$YT_ORIGIN/", ytHtml(track.id), "text/html", "utf-8", null)
                            web = this
                        }
                    }
                )
            }
            Text(track.title, color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 14.dp))
            Text(track.artist, color = c.muted, fontSize = 16.sp, maxLines = 1)
            note?.let { Text(it, color = c.danger, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)) }

            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(onClick = { vm.ytStep(-1) }, icon = Icons.Default.SkipPrevious, contentDescription = "Anterior", size = 62.dp, iconSize = 30.dp)
                Box(
                    Modifier.weight(1f).height(66.dp).clip(RoundedCornerShape(50)).background(c.accent)
                        .clickable { web?.evaluateJavascript("wmToggle()", null) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = c.onAccent, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (playing) "Pausar" else "Tocar", color = c.onAccent, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    }
                }
                GlassIconButton(onClick = { vm.ytStep(1) }, icon = Icons.Default.SkipNext, contentDescription = "Próxima", size = 62.dp, iconSize = 30.dp)
            }
            GlassButton(
                onClick = { openOnlineTrack(context, track) }, prominent = false,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            ) { Text("Abrir no YouTube Music") }

            if (queue.size > 1) {
                Text("Fila", color = c.accent, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 20.dp, bottom = 6.dp))
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    queue.forEachIndexed { i, t ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                                .background(if (i == index) c.container.copy(alpha = 0.6f) else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable { vm.ytSelect(i) }.padding(vertical = 6.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RemoteImage(t.imageUrl, 44.dp, 12.dp)
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(t.title, color = if (i == index) c.onContainer else c.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                                Text(t.artist, color = c.muted, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Mini controle do Spotify (o áudio toca no app do Spotify; o WMusic é o controle remoto). */
@Composable
internal fun SpotifyRemoteBar(vm: MainViewModel, modifier: Modifier = Modifier) {
    val c = WC
    val now = vm.spotifyNow
    val track = now?.track ?: vm.spotifyLast ?: return
    val shape = RoundedCornerShape(36.dp)
    Row(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            .glass(shape, elevation = 14.dp, backdrop = true)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RemoteImage(track.imageUrl, 52.dp, 26.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(track.title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(track.artist.takeIf { it.isNotBlank() }, now?.deviceName).joinToString(" · "),
                color = c.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        GlassIconButton(
            onClick = { vm.spotifyControl("prev") }, icon = Icons.Default.SkipPrevious, contentDescription = "Anterior", size = 46.dp, iconSize = 24.dp
        )
        Spacer(Modifier.width(6.dp))
        GlassIconButton(
            onClick = { vm.spotifyControl("toggle") },
            icon = if (now?.playing == true) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = "Tocar ou pausar", size = 52.dp, iconSize = 28.dp, prominent = true
        )
        Spacer(Modifier.width(6.dp))
        GlassIconButton(
            onClick = { vm.spotifyControl("next") }, icon = Icons.Default.SkipNext, contentDescription = "Próxima", size = 46.dp, iconSize = 24.dp
        )
    }
}
