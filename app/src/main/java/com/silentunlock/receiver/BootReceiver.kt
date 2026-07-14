package com.silentunlock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.silentunlock.data.PreferencesManager
import com.silentunlock.service.UnlockForegroundService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = PreferencesManager(context)
            if (prefs.isServiceActive) {
                // Restart background listener to safeguard persistent state
                val serviceIntent = Intent(context, UnlockForegroundService::class.java).apply {
                    action = UnlockForegroundService.ACTION_START_MONITORING
                }
                context.startForegroundService(serviceIntent)
            }
        }
    }
}
