package com.augustos.augmusic

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

/**
 * Widget da tela inicial (V140): mostra a música atual e controla anterior / tocar-pausar / próxima.
 * Os botões falam com o MusicService por um MediaController (funciona com o app fechado); a faixa exibida
 * é guardada pelo app a cada troca de música.
 */
class WMusicWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { manager.updateAppWidget(it, build(context)) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == ACTION_TOGGLE || action == ACTION_NEXT || action == ACTION_PREV) {
            control(context, action, goAsync())
        }
    }

    private fun control(context: Context, action: String, pending: PendingResult?) {
        val token = SessionToken(context, ComponentName(context, MusicService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            val c = runCatching { future.get() }.getOrNull()
            if (c == null) {
                pending?.finish()
            } else {
                when (action) {
                    ACTION_TOGGLE -> {
                        if (c.isPlaying) c.pause() else c.play()
                        val prefs = prefs(context)
                        push(context, prefs.getString("title", null), prefs.getString("artist", null), !c.isPlaying)
                    }
                    ACTION_NEXT -> c.seekToNext()
                    ACTION_PREV -> c.seekToPrevious()
                }
                // dá tempo de o comando chegar ao serviço antes de soltar o controlador
                Handler(Looper.getMainLooper()).postDelayed({ c.release(); pending?.finish() }, 700)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    companion object {
        private const val ACTION_TOGGLE = "com.augustos.augmusic.widget.TOGGLE"
        private const val ACTION_NEXT = "com.augustos.augmusic.widget.NEXT"
        private const val ACTION_PREV = "com.augustos.augmusic.widget.PREV"

        private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("wmusic_widget", Context.MODE_PRIVATE)

        /** Guarda a faixa atual e atualiza todos os widgets na tela inicial. */
        fun push(context: Context, title: String?, artist: String?, playing: Boolean) {
            val app = context.applicationContext
            prefs(app).edit().putString("title", title).putString("artist", artist).putBoolean("playing", playing).apply()
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, WMusicWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, build(app))
        }

        private fun button(context: Context, code: Int, action: String): PendingIntent =
            PendingIntent.getBroadcast(
                context, code, Intent(context, WMusicWidget::class.java).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        private fun build(context: Context): RemoteViews {
            AppLang.init(context)
            val p = prefs(context)
            val title = p.getString("title", null)
            val artist = p.getString("artist", null)
            val playing = p.getBoolean("playing", false)
            val views = RemoteViews(context.packageName, R.layout.widget_player)
            views.setTextViewText(R.id.widget_title, title ?: tr("Nada tocando"))
            views.setTextViewText(R.id.widget_artist, artist ?: tr("Toque para abrir"))
            views.setImageViewResource(R.id.widget_play, if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play)
            views.setContentDescription(R.id.widget_play, tr(if (playing) "Pausar" else "Reproduzir"))
            views.setContentDescription(R.id.widget_prev, tr("Anterior"))
            views.setContentDescription(R.id.widget_next, tr("Próxima"))
            views.setOnClickPendingIntent(R.id.widget_prev, button(context, 1, ACTION_PREV))
            views.setOnClickPendingIntent(R.id.widget_play, button(context, 2, ACTION_TOGGLE))
            views.setOnClickPendingIntent(R.id.widget_next, button(context, 3, ACTION_NEXT))
            val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_root, open)
            return views
        }
    }
}
