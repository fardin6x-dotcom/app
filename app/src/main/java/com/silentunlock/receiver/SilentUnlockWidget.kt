package com.silentunlock.receiver

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.silentunlock.R
import com.silentunlock.data.PreferencesManager
import com.silentunlock.service.UnlockForegroundService

class SilentUnlockWidget : AppWidgetProvider() {

    companion object {
        const val ACTION_TOGGLE_SERVICE = "com.silentunlock.TOGGLE_SERVICE"
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_SERVICE) {
            val prefs = PreferencesManager(context)
            // Toggle active listening status
            val newStatus = !prefs.isServiceActive
            prefs.isServiceActive = newStatus

            // Control foreground service lifecycle directly
            val serviceIntent = Intent(context, UnlockForegroundService::class.java)
            if (newStatus) {
                serviceIntent.action = UnlockForegroundService.ACTION_START_MONITORING
                context.startForegroundService(serviceIntent)
            } else {
                context.stopService(serviceIntent)
            }

            // Push state notifications to notify homescreens
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisAppWidget = ComponentName(context.packageName, SilentUnlockWidget::class.java.name)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(thisAppWidget)
            for (appWidgetId in appWidgetIds) {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            }
        }
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val prefs = PreferencesManager(context)
        val views = RemoteViews(context.packageName, R.layout.widget_layout)

        val statusText = if (prefs.isServiceActive) "فعال" else "غیرفعال"
        views.setTextViewText(R.id.widgetText, "سکوت: $statusText")

        val intent = Intent(context, SilentUnlockWidget::class.java).apply {
            action = ACTION_TOGGLE_SERVICE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, 
            0, 
            intent, 
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widgetBtnToggle, pendingIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
