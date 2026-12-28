package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.example.MainActivity
import com.example.player.PlaybackService

class IcastsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetPlaybackBridge.refreshAllWidgets(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val serviceAction = when (intent.action) {
            ACTION_PLAY_PAUSE -> PlaybackService.ACTION_WIDGET_PLAY_PAUSE
            ACTION_NEXT -> PlaybackService.ACTION_WIDGET_NEXT
            ACTION_PREV -> PlaybackService.ACTION_WIDGET_PREV
            else -> return
        }

        val serviceIntent = Intent(context, PlaybackService::class.java).apply {
            action = serviceAction
        }
        if (PlaybackService.isServiceRunning) {
            try {
                context.startService(serviceIntent)
                return
            } catch (_: Exception) {
                // Fall through to launching app
            }
        }
        val launch = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        try {
            context.startActivity(launch)
        } catch (_: Exception) {
        }
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.icasts.widget.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.icasts.widget.NEXT"
        const val ACTION_PREV = "com.example.icasts.widget.PREV"
    }
}
