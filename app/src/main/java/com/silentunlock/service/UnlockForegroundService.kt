package com.silentunlock.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.CountDownTimer
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.silentunlock.R
import com.silentunlock.data.PreferencesManager
import com.silentunlock.ui.MainActivity

class UnlockForegroundService : Service() {

    private lateinit var audioManager: AudioManager
    private lateinit var prefs: PreferencesManager
    private var countdownTimer: CountDownTimer? = null
    private var isBypassingActive = false

    companion object {
        const val CHANNEL_ID = "SilentUnlockServiceChannel"
        const val NOTIFICATION_ID = 4122
        
        const val ACTION_START_MONITORING = "ACTION_START_MONITORING"
        const val ACTION_TRIGGER_BYPASS = "ACTION_TRIGGER_BYPASS"
        const val EXTRA_SENDER = "EXTRA_SENDER"
        
        // Broadcast for live UI updating
        const val ACTION_TIMER_TICK = "com.silentunlock.TIMER_TICK"
        const val EXTRA_TIME_LEFT = "EXTRA_TIME_LEFT"
    }

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        prefs = PreferencesManager(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START_MONITORING
        val sender = intent?.getStringExtra(EXTRA_SENDER) ?: "شماره ناشناس"

        when (action) {
            ACTION_START_MONITORING -> {
                startForeground(NOTIFICATION_ID, buildStatusNotification("سرویس نظارت در پس‌زمینه فعال است"))
            }
            ACTION_TRIGGER_BYPASS -> {
                activateRingerBypass(sender)
            }
        }
        return START_STICKY
    }

    private fun activateRingerBypass(sender: String) {
        // Cancel pre-existing bypass cooldown triggers if receiving SMS again
        countdownTimer?.cancel()

        if (!isBypassingActive) {
            // Store current phone ringer state before overriding
            val currentMode = audioManager.ringerMode
            if (currentMode == AudioManager.RINGER_MODE_SILENT || currentMode == AudioManager.RINGER_MODE_VIBRATE) {
                prefs.previousRingerMode = currentMode
            } else {
                prefs.previousRingerMode = AudioManager.RINGER_MODE_SILENT // Fallback standard
            }
            isBypassingActive = true
        }

        // Change state to standard Ring Mode
        audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
        
        // Elevate ringer volume limits to set thresholds
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING)
        val targetVolume = ((prefs.ringVolume / 100.0) * maxVolume).toInt()
        audioManager.setStreamVolume(AudioManager.STREAM_RING, targetVolume, AudioManager.FLAG_SHOW_UI)

        val durationMillis = prefs.ringerDurationMinutes * 60 * 1000L
        
        // Start countdown cooldown to restore silence
        countdownTimer = object : CountDownTimer(durationMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val secondsLeft = (millisUntilFinished / 1000).toInt()
                sendTimerBroadcast(secondsLeft)
                
                // Update active Notification details
                val minutes = secondsLeft / 60
                val seconds = secondsLeft % 60
                val timeStr = String.format("%02d:%02d", minutes, seconds)
                updateNotification("فعال‌سازی برای: $sender - زمان باقیمانده: $timeStr")
            }

            override fun onFinish() {
                restorePreviousSilence()
            }
        }.start()

        startForeground(NOTIFICATION_ID, buildStatusNotification("حالت زنگ فعال شد توسط فرستنده $sender"))
    }

    private fun restorePreviousSilence() {
        isBypassingActive = false
        val prevMode = prefs.previousRingerMode
        if (prevMode == AudioManager.RINGER_MODE_SILENT || prevMode == AudioManager.RINGER_MODE_VIBRATE) {
            audioManager.ringerMode = prevMode
        } else {
            audioManager.ringerMode = AudioManager.RINGER_MODE_SILENT
        }
        
        sendTimerBroadcast(0)
        updateNotification("سرویس نظارت در پس‌زمینه فعال است")
        stopForeground(STOP_FOREGROUND_DETACH)
        startForeground(NOTIFICATION_ID, buildStatusNotification("سرویس نظارت فعال - برگشت به حالت سکوت"))
    }

    private fun sendTimerBroadcast(secondsLeft: Int) {
        val tickIntent = Intent(ACTION_TIMER_TICK).apply {
            putExtra(EXTRA_TIME_LEFT, secondsLeft)
        }
        sendBroadcast(tickIntent)
    }

    private fun createNotificationChannel() {
        val serviceChannel = NotificationChannel(
            CHANNEL_ID,
            "Silent Unlock Service",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "مربوط به کنترل فعال بودن برنامه در پس‌زمینه"
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(serviceChannel)
    }

    private fun buildStatusNotification(text: String): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            notificationIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Silent Unlock")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(text: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildStatusNotification(text))
    }

    override fun onDestroy() {
        countdownTimer?.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
