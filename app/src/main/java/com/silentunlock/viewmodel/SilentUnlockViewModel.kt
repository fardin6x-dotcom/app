package com.silentunlock.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.silentunlock.data.PreferencesManager

class SilentUnlockViewModel(application: Application) : AndroidViewModel(application) {
    
    private val prefs = PreferencesManager(application.applicationContext)

    private val _isServiceActive = MutableLiveData<Boolean>()
    val isServiceActive: LiveData<Boolean> get() = _isServiceActive

    private val _allowedNumbers = MutableLiveData<List<String>>()
    val allowedNumbers: LiveData<List<String>> get() = _allowedNumbers

    init {
        _isServiceActive.value = prefs.isServiceActive
        _allowedNumbers.value = prefs.getAllowedNumbers()
    }

    fun toggleService(active: Boolean) {
        prefs.isServiceActive = active
        _isServiceActive.value = active
    }

    fun addAllowedNumber(number: String): Boolean {
        val success = prefs.addAllowedNumber(number)
        if (success) {
            _allowedNumbers.value = prefs.getAllowedNumbers()
        }
        return success
    }

    fun removeAllowedNumber(number: String) {
        prefs.removeAllowedNumber(number)
        _allowedNumbers.value = prefs.getAllowedNumbers()
    }
}
