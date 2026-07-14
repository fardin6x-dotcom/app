package com.silentunlock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.widget.Toast
import com.silentunlock.data.HistoryItem
import com.silentunlock.data.PreferencesManager
import com.silentunlock.service.UnlockForegroundService

class SMSReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val prefs = PreferencesManager(context)
        if (!prefs.isServiceActive) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        for (sms in messages) {
            val sender = sms.originatingAddress ?: continue
            val body = sms.messageBody ?: continue

            // Verify if message matches the secret parameters
            val senderNormalized = normalizeNumber(sender)
            val matchedNumber = prefs.getAllowedNumbers().any { allowed ->
                normalizeNumber(allowed) == senderNormalized
            }
            
            val matchedCode = body.trim().equals(prefs.secretCode.trim(), ignoreCase = true)

            if (matchedNumber && matchedCode) {
                // Trigger bypass action inside background service
                val serviceIntent = Intent(context, UnlockForegroundService::class.java).apply {
                    action = UnlockForegroundService.ACTION_TRIGGER_BYPASS
                    putExtra(UnlockForegroundService.EXTRA_SENDER, sender)
                }
                
                context.startForegroundService(serviceIntent)
                
                // Track activation history logs
                HistoryItem.addHistoryItem(
                    context,
                    HistoryItem(
                        sender = sender,
                        timestamp = System.currentTimeMillis(),
                        durationMinutes = prefs.ringerDurationMinutes,
                        isSuccess = true
                    )
                )

                Toast.makeText(context, "بایپس سکوت توسط پیامک فعال شد!", Toast.LENGTH_LONG).show()
                break
            }
        }
    }

    private fun normalizeNumber(num: String): String {
        val digits = num.replace("[^0-9]".toRegex(), "")
        return when {
            digits.startsWith("0098") -> "0" + digits.drop(4)
            digits.startsWith("98") -> "0" + digits.drop(2)
            else -> digits
        }
    }
}
