package com.silentunlock.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.silentunlock.databinding.ActivityLockBinding
import com.silentunlock.data.PreferencesManager

class LockActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLockBinding
    private lateinit var prefs: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLockBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = PreferencesManager(this)

        binding.btnUnlock.setOnClickListener {
            val pin = binding.inputLockPin.text.toString()
            if (pin == prefs.securityPin) {
                setResult(Activity.RESULT_OK)
                finish()
            } else {
                Toast.makeText(this, "پین وارد شده صحیح نمی‌باشد!", Toast.LENGTH_SHORT).show()
                binding.inputLockPin.text?.clear()
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        super.onBackPressed()
        // Lock screen cancellation yields failure intent
        setResult(Activity.RESULT_CANCELED)
        finish()
    }
}
