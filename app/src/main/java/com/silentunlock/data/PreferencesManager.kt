package com.silentunlock.data

import android.content.Context
import android.content.SharedPreferences

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "silent_unlock_preferences"
        private const val KEY_SERVICE_ACTIVE = "service_active"
        private const val KEY_SECRET_CODE = "secret_code"
        private const val KEY_RINGER_DURATION = "ringer_duration" // In minutes
        private const val KEY_RING_VOLUME = "ring_volume" // 0-100
        private const val KEY_SECURITY_PIN = "security_pin" // 4 digit string
        private const val KEY_ALLOWED_NUMBERS = "allowed_numbers" // Semi-colon separated
        private const val KEY_PREVIOUS_RINGER_MODE = "prev_ringer_mode" // Vibrate/Silent
    }

    var isServiceActive: Boolean
        get() = prefs.getBoolean(KEY_SERVICE_ACTIVE, true)
        set(value) = prefs.edit().putBoolean(KEY_SERVICE_ACTIVE, value).apply()

    var secretCode: String
        get() = prefs.getString(KEY_SECRET_CODE, "#unlock") ?: "#unlock"
        set(value) = prefs.edit().putString(KEY_SECRET_CODE, value).apply()

    var ringerDurationMinutes: Int
        get() = prefs.getInt(KEY_RINGER_DURATION, 5)
        set(value) = prefs.edit().putInt(KEY_RINGER_DURATION, value).apply()

    var ringVolume: Int
        get() = prefs.getInt(KEY_RING_VOLUME, 80)
        set(value) = prefs.edit().putInt(KEY_RING_VOLUME, value).apply()

    var securityPin: String
        get() = prefs.getString(KEY_SECURITY_PIN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SECURITY_PIN, value).apply()

    var previousRingerMode: Int
        get() = prefs.getInt(KEY_PREVIOUS_RINGER_MODE, -1)
        set(value) = prefs.edit().putInt(KEY_PREVIOUS_RINGER_MODE, value).apply()

    fun getAllowedNumbers(): List<String> {
        val numbersString = prefs.getString(KEY_ALLOWED_NUMBERS, "") ?: ""
        if (numbersString.isEmpty()) return emptyList()
        return numbersString.split(";").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun addAllowedNumber(number: String): Boolean {
        val cleanNumber = number.trim()
        if (cleanNumber.isEmpty()) return false
        val current = getAllowedNumbers().toMutableList()
        if (current.contains(cleanNumber)) return false
        current.add(cleanNumber)
        prefs.edit().putString(KEY_ALLOWED_NUMBERS, current.joinToString(";")).apply()
        return true
    }

    fun removeAllowedNumber(number: String) {
        val current = getAllowedNumbers().toMutableList()
        current.remove(number.trim())
        prefs.edit().putString(KEY_ALLOWED_NUMBERS, current.joinToString(";")).apply()
    }
}
