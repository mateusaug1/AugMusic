package com.augustos.augmusic

import android.content.ComponentName
import androidx.activity.viewModels
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture

class MainActivity : ComponentActivity() {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private val controllerState = mutableStateOf<MediaController?>(null)
    private val openUriState = mutableStateOf<Uri?>(null)
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AudioEffects.init(applicationContext)
        connectController()
        handleViewIntent(intent)

        setContent {
            val settings = vm.settings
            WMusicTheme(settings) {
                // Ícones das barras do sistema acompanham o tema escolhido (claro/escuro/automático).
                val dark = isDarkFor(settings)
                DisposableEffect(dark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { dark },
                        navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { dark }
                    )
                    onDispose { }
                }
                AugMusicApp(
                    controller = controllerState.value, vm = vm,
                    openUri = openUriState.value, onOpenUriHandled = { openUriState.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleViewIntent(intent)
    }

    /** "Abrir com WMusic": guarda o arquivo de áudio para o app tocar assim que o player estiver pronto. */
    private fun handleViewIntent(i: Intent?) {
        if (i?.action != Intent.ACTION_VIEW) return
        val data = i.data ?: return
        // retorno do login oficial do Spotify (wmusic://spotify-callback?code=...)
        if (data.scheme == "wmusic" && data.host == "spotify-callback") vm.handleSpotifyCallback(data)
        else openUriState.value = data
    }

    override fun onStart() {
        super.onStart()
        // Se a conexão inicial com o serviço falhou, tenta de novo ao voltar para o app.
        if (controllerFuture == null) connectController()
    }

    private fun connectController() {
        val token = SessionToken(this, ComponentName(this, MusicService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                controllerState.value = future.get()
            } catch (_: Exception) {
                controllerState.value = null
                if (controllerFuture === future) controllerFuture = null
            }
            // ContextCompat.getMainExecutor: Context.getMainExecutor() só existe a partir da API 28 (minSdk é 26).
        }, ContextCompat.getMainExecutor(this))
    }

    override fun onDestroy() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controllerState.value = null
        super.onDestroy()
    }
}
