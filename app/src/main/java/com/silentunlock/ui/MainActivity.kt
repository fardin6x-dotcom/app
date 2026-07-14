package com.silentunlock.ui

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.silentunlock.R
import com.silentunlock.databinding.ActivityMainBinding
import com.silentunlock.databinding.ItemPhoneNumberBinding
import com.silentunlock.data.PreferencesManager
import com.silentunlock.service.UnlockForegroundService
import com.silentunlock.viewmodel.SilentUnlockViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: SilentUnlockViewModel
    private lateinit var prefs: PreferencesManager
    private lateinit var numbersAdapter: NumbersAdapter

    private var isPinVerified = false

    // Duration Spinner Mapping
    private val durationLabels = listOf("۱ دقیقه", "۳ دقیقه", "۵ دقیقه", "۱۰ دقیقه", "۱۵ دقیقه", "۳۰ دقیقه", "۱ ساعت")
    private val durationValues = listOf(1, 3, 5, 10, 15, 30, 60)

    // SMS timer tick receiver
    private val timerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val secondsLeft = intent.getIntExtra(UnlockForegroundService.EXTRA_TIME_LEFT, 0)
            if (secondsLeft > 0) {
                val min = secondsLeft / 60
                val sec = secondsLeft % 60
                binding.textActiveTimerCountdown.visibility = View.VISIBLE
                binding.textActiveTimerCountdown.text = String.format("زمان فعال بودن زنگ: %02d:%02d", min, sec)
            } else {
                binding.textActiveTimerCountdown.visibility = View.GONE
            }
        }
    }

    // Permission Verification Helpers
    private val requestSmsLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        binding.checkPermissionSms.isChecked = isGranted
        if (!isGranted) {
            Toast.makeText(this, "مجوز پیامک برای تشخیص کدهای پیامکی ضروری است!", Toast.LENGTH_LONG).show()
        }
    }

    private val requestNotificationsLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        binding.checkPermissionNotifications.isChecked = isGranted
    }

    private val securityLockLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            isPinVerified = true
            enableSettingsInteractions(true)
        } else {
            // Re-lock or redirect
            Toast.makeText(this, "عدم انطباق پین امنیتی! تنظیمات قفل ماند.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = PreferencesManager(this)
        viewModel = ViewModelProvider(this)[SilentUnlockViewModel::class.java]

        setupSecurityCheck()
        setupUI()
        verifyPermissions()
        startActiveBackgroundService()
    }

    private fun setupSecurityCheck() {
        if (prefs.securityPin.isNotEmpty() && !isPinVerified) {
            enableSettingsInteractions(false)
            val intent = Intent(this, LockActivity::class.java)
            securityLockLauncher.launch(intent)
        } else {
            enableSettingsInteractions(true)
        }
    }

    private fun enableSettingsInteractions(enabled: Boolean) {
        binding.inputSecretCode.isEnabled = enabled
        binding.spinnerDuration.isEnabled = enabled
        binding.sliderVolume.isEnabled = enabled
        binding.inputSecurityPin.isEnabled = enabled
        binding.btnSaveSettings.isEnabled = enabled
    }

    private fun setupUI() {
        // Toggle Switch Service
        viewModel.isServiceActive.observe(this) { isActive ->
            binding.switchService.isChecked = isActive
            binding.textStatusLabel.text = if (isActive) getString(R.string.service_status_active) else getString(R.string.service_status_inactive)
            
            // Start or stop background lifecycle depending on switch status
            val serviceIntent = Intent(this, UnlockForegroundService::class.java)
            if (isActive) {
                serviceIntent.action = UnlockForegroundService.ACTION_START_MONITORING
                startForegroundService(serviceIntent)
            } else {
                stopService(serviceIntent)
            }
        }

        binding.switchService.setOnCheckedChangeListener { _, isChecked ->
            viewModel.toggleService(isChecked)
        }

        // Restore saved settings into the form
        binding.inputSecretCode.setText(prefs.secretCode)
        binding.sliderVolume.value = prefs.ringVolume.toFloat()
        binding.textVolumeLabel.text = "میزان صدای زنگ هنگام لغو سکوت: ${prefs.ringVolume}%"
        binding.inputSecurityPin.setText(prefs.securityPin)

        // Duration Spinner Setup
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, durationLabels)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerDuration.adapter = spinnerAdapter
        
        // Match selection to saved duration
        val savedDuration = prefs.ringerDurationMinutes
        val selectedIndex = durationValues.indexOf(savedDuration).coerceAtLeast(0)
        binding.spinnerDuration.setSelection(selectedIndex)

        // Volume slider update callback
        binding.sliderVolume.addOnChangeListener { _, value, _ ->
            binding.textVolumeLabel.text = "میزان صدای زنگ هنگام لغو سکوت: ${value.toInt()}%"
        }

        // Allowed Numbers Recycler Setup
        binding.recyclerAllowedNumbers.layoutManager = LinearLayoutManager(this)
        numbersAdapter = NumbersAdapter(emptyList()) { numberToDelete ->
            viewModel.removeAllowedNumber(numberToDelete)
            Toast.makeText(this, "شماره حذف شد.", Toast.LENGTH_SHORT).show()
        }
        binding.recyclerAllowedNumbers.adapter = numbersAdapter

        viewModel.allowedNumbers.observe(this) { numbers ->
            numbersAdapter.updateNumbers(numbers)
        }

        // Add Number Event
        binding.btnAddNumber.setOnClickListener {
            val rawNum = binding.inputPhoneNumber.text.toString().trim()
            if (rawNum.isEmpty()) {
                binding.layoutPhoneNumber.error = "لطفا شماره تلفن معتبری وارد کنید"
                return@setOnClickListener
            }
            binding.layoutPhoneNumber.error = null
            val success = viewModel.addAllowedNumber(rawNum)
            if (success) {
                binding.inputPhoneNumber.text?.clear()
                Toast.makeText(this, "شماره با موفقیت افزوده شد", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "این شماره قبلا اضافه شده است!", Toast.LENGTH_SHORT).show()
            }
        }

        // Save Settings Actions
        binding.btnSaveSettings.setOnClickListener {
            val code = binding.inputSecretCode.text.toString().trim()
            if (code.isEmpty()) {
                binding.inputSecretCode.error = "کد مخفی نمی‌تواند خالی باشد"
                return@setOnClickListener
            }
            
            val selectedDurationValue = durationValues[binding.spinnerDuration.selectedItemPosition]
            val volumeValue = binding.sliderVolume.value.toInt()
            val pin = binding.inputSecurityPin.text.toString().trim()
            if (pin.isNotEmpty() && (pin.length != 4 || !pin.all { it.isDigit() })) {
                binding.inputSecurityPin.error = "پین باید دقیقاً ۴ رقم باشد یا خالی بماند"
                return@setOnClickListener
            }
            binding.inputSecurityPin.error = null

            prefs.secretCode = code
            prefs.ringerDurationMinutes = selectedDurationValue
            prefs.ringVolume = volumeValue
            prefs.securityPin = pin

            Toast.makeText(this, getString(R.string.msg_save_success), Toast.LENGTH_SHORT).show()
        }

        // Simulation bypass trigger helper
        binding.btnTestRing.setOnClickListener {
            val firstNum = viewModel.allowedNumbers.value?.firstOrNull() ?: "+989120000000"
            val testIntent = Intent(this, UnlockForegroundService::class.java).apply {
                action = UnlockForegroundService.ACTION_TRIGGER_BYPASS
                putExtra(UnlockForegroundService.EXTRA_SENDER, "$firstNum (تستی)")
            }
            startForegroundService(testIntent)
            Toast.makeText(this, "سیگنال تستی پیامک شبیه‌سازی شد!", Toast.LENGTH_SHORT).show()
        }

        // History Activity transition
        binding.btnViewHistory.setOnClickListener {
            val intent = Intent(this, HistoryActivity::class.java)
            startActivity(intent)
        }
    }

    private fun verifyPermissions() {
        // RECEIVE_SMS Check
        val hasSms = ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        binding.checkPermissionSms.isChecked = hasSms
        if (!hasSms) {
            requestSmsLauncher.launch(Manifest.permission.RECEIVE_SMS)
        }

        // Do Not Disturb/Ringer Bypass Access Policy Check
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val hasDndAccess = notificationManager.isNotificationPolicyAccessGranted
        binding.checkPermissionDnd.isChecked = hasDndAccess
        if (!hasDndAccess) {
            Toast.makeText(this, "جهت تغییر حالت زنگ از سکوت، فعال بودن مجوز دسترسی به قوانین مزاحم نشوید ضروری است.", Toast.LENGTH_LONG).show()
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            startActivity(intent)
        }

        // POST_NOTIFICATIONS (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotification = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            binding.checkPermissionNotifications.isChecked = hasNotification
            if (!hasNotification) {
                requestNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            binding.checkPermissionNotifications.isChecked = true
        }

        // Guide to Battery Optimization Exclusion
        requestBatteryOptimizationBypass()
    }

    private fun requestBatteryOptimizationBypass() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        val packageName = packageName
        if (!powerManager.isIgnoringBatteryOptimizations(packageName)) {
            Toast.makeText(this, "برای اطمینان از خاموش نشدن برنامه در پس‌زمینه، بهینه‌سازی باتری را برای این برنامه غیرفعال کنید.", Toast.LENGTH_LONG).show()
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } catch (e: Exception) {
                // Handle fallback settings navigation
                val intent = Intent(Settings.ACTION_SETTINGS)
                startActivity(intent)
            }
        }
    }

    private fun startActiveBackgroundService() {
        if (prefs.isServiceActive) {
            val serviceIntent = Intent(this, UnlockForegroundService::class.java).apply {
                action = UnlockForegroundService.ACTION_START_MONITORING
            }
            startForegroundService(serviceIntent)
        }
    }

    override fun onStart() {
        super.onStart()
        // Register local broadcasts
        ContextCompat.registerReceiver(
            this,
            timerReceiver,
            IntentFilter(UnlockForegroundService.ACTION_TIMER_TICK),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(timerReceiver)
    }

    // Number Adapter list views
    private class NumbersAdapter(
        private var items: List<String>,
        private val onDelete: (String) -> Unit
    ) : RecyclerView.Adapter<NumbersAdapter.ViewHolder>() {

        class ViewHolder(val binding: ItemPhoneNumberBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemPhoneNumberBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val number = items[position]
            holder.binding.textPhoneNumber.text = number
            holder.binding.btnDelete.setOnClickListener { onDelete(number) }
        }

        override fun getItemCount(): Int = items.size

        fun updateNumbers(newNumbers: List<String>) {
            items = newNumbers
            notifyDataSetChanged()
        }
    }
}
