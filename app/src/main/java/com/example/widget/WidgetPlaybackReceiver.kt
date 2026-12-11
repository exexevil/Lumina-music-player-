package com.example.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.LuminaApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class WidgetPlaybackReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.lumina.WIDGET_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.lumina.WIDGET_NEXT"
        const val ACTION_PREV = "com.example.lumina.WIDGET_PREV"
        const val ACTION_TOGGLE_FAV = "com.example.lumina.WIDGET_TOGGLE_FAV"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? LuminaApp ?: return
        val controller = app.playbackController
        when (intent.action) {
            ACTION_PLAY_PAUSE -> controller.togglePlayPause()
            ACTION_NEXT -> controller.skipNext()
            ACTION_PREV -> controller.skipPrevious()
            ACTION_TOGGLE_FAV -> {
                val snap = controller.snapshot.value
                val current = snap.currentSong ?: return
                val pendingResult = goAsync()
                app.appScope.launch {
                    try {
                        val added = app.dbRepository.toggleFavorite(current)
                        val theme = app.themeRepository.themeConfigFlow.first()
                        val widgetSettings = app.themeRepository.widgetSettingsFlow.first()
                        WidgetStateStore.pushPlaybackSnapshot(
                            context = app,
                            snapshot = snap,
                            theme = theme,
                            widgetSettings = widgetSettings,
                            isFavorite = added
                        )
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
