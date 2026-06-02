package com.example.widget

import android.app.PendingIntent
import android.app.Service
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.player.PlayerControllerHolder

class PlayerWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.widget.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.widget.ACTION_NEXT"
        const val ACTION_UPDATE = "com.example.action.UPDATE_WIDGET"
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val player = PlayerControllerHolder.get(context)

        when (intent.action) {
            ACTION_PLAY_PAUSE -> {
                player.togglePlayPause()
                pushWidgetUpdate(context)
            }
            ACTION_NEXT -> {
                player.next()
                pushWidgetUpdate(context)
            }
            ACTION_UPDATE, Intent.ACTION_BOOT_COMPLETED -> {
                pushWidgetUpdate(context)
            }
        }
    }

    private fun pushWidgetUpdate(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val thisWidget = ComponentName(context, PlayerWidgetProvider::class.java)
        val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
        for (widgetId in allWidgetIds) {
            updateAppWidget(context, appWidgetManager, widgetId)
        }
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val player = PlayerControllerHolder.get(context)
        val song = player.currentSong.value
        val isPlaying = player.isPlaying.value

        val views = RemoteViews(context.packageName, com.example.R.layout.widget_player)

        // Bind Text Fields
        if (song != null) {
            views.setTextViewText(com.example.R.id.widget_song_title, song.title)
            views.setTextViewText(com.example.R.id.widget_artist, "${song.artist} • ${song.format}")
        } else {
            views.setTextViewText(com.example.R.id.widget_song_title, "KaleidoPlayer")
            views.setTextViewText(com.example.R.id.widget_artist, "Elige una pista de música")
        }

        // Play/Pause button graphic swap
        val playIconRes = if (isPlaying) {
            android.media.session.PlaybackState.STATE_PLAYING // Wait, do not use raw ints if possible. Or simple standard system IDs
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        views.setImageViewResource(com.example.R.id.widget_btn_play_pause, playIconRes)

        // Setup click intents
        views.setOnClickPendingIntent(
            com.example.R.id.widget_btn_play_pause,
            getPendingSelfIntent(context, ACTION_PLAY_PAUSE)
        )
        views.setOnClickPendingIntent(
            com.example.R.id.widget_btn_next,
            getPendingSelfIntent(context, ACTION_NEXT)
        )

        // Clicking on the text details should launch the App's main player screen!
        val mainPageIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val mainPendingIntent = PendingIntent.getActivity(
            context,
            0,
            mainPageIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )
        views.setOnClickPendingIntent(com.example.R.id.widget_container, mainPendingIntent)

        // Tell manager on update
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun getPendingSelfIntent(context: Context, action: String): PendingIntent {
        val intent = Intent(context, PlayerWidgetProvider::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            action.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )
    }
}
