package com.example.bluetoothcarcontroller

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.bluetoothcarcontroller.databinding.ActivityMainBinding
import com.example.bluetoothcarcontroller.fragments.*
import com.example.bluetoothcarcontroller.models.ControlCommand
import com.example.bluetoothcarcontroller.utils.BluetoothManager
import com.example.bluetoothcarcontroller.utils.PreferencesManager
import java.util.*

class MainActivity : AppCompatActivity(), BluetoothManager.BluetoothListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var bluetoothManager: BluetoothManager
    private lateinit var preferencesManager: PreferencesManager
    private var currentControlMode = ControlMode.BUTTON_DPAD
    private var isConnected = false

    // Command sending handler
    private val commandHandler = Handler(Looper.getMainLooper())
    private var continuousSending = false
    private val sendStopRunnable = object : Runnable {
        override fun run() {
            if (!continuousSending && isConnected) {
                sendCommand(ControlCommand.STOP)
                commandHandler.postDelayed(this, 100) // Send every 100ms
            }
        }
    }

    enum class ControlMode {
        BUTTON_DPAD,
        JOYSTICK,
        GYROSCOPE,
        SWIPE_GESTURE,
        VOICE_CONTROL
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivityMainBinding.inflate(layoutInflater)
            setContentView(binding.root)

            initializeComponents()
            setupUI()
            checkBluetoothPermissions()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error initializing app: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun initializeComponents() {
        try {
            bluetoothManager = BluetoothManager(this)
            preferencesManager = PreferencesManager(this)
            bluetoothManager.setBluetoothListener(this)

            // Load saved preferences with safe fallback
            try {
                currentControlMode = ControlMode.valueOf(
                    preferencesManager.getDefaultControlMode()
                )
            } catch (e: IllegalArgumentException) {
                currentControlMode = ControlMode.BUTTON_DPAD
                preferencesManager.setDefaultControlMode("BUTTON_DPAD")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error initializing components: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupUI() {
        try {
            setupBottomNavigation()
            setupToolbar()

            // Show splash or connection screen based on connection status
            if (!bluetoothManager.isConnected()) {
                showConnectionFragment()
            } else {
                showControlFragment(currentControlMode)
            }

            // Start continuous stop sending if enabled
            if (preferencesManager.isContinuousStopEnabled()) {
                startContinuousStopSending()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error setting up UI: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_dpad -> {
                    currentControlMode = ControlMode.BUTTON_DPAD
                    showControlFragment(currentControlMode)
                    true
                }
                R.id.nav_joystick -> {
                    currentControlMode = ControlMode.JOYSTICK
                    showControlFragment(currentControlMode)
                    true
                }
                R.id.nav_gyroscope -> {
                    currentControlMode = ControlMode.GYROSCOPE
                    showControlFragment(currentControlMode)
                    true
                }
                R.id.nav_gesture -> {
                    currentControlMode = ControlMode.SWIPE_GESTURE
                    showControlFragment(currentControlMode)
                    true
                }
                R.id.nav_voice -> {
                    currentControlMode = ControlMode.VOICE_CONTROL
                    showControlFragment(currentControlMode)
                    true
                }
                else -> false
            }
        }
    }

    private fun setupToolbar() {
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_settings -> {
                    showSettingsFragment()
                    true
                }
                R.id.action_bluetooth -> {
                    showConnectionFragment()
                    true
                }
                else -> false
            }
        }

        // Update connection status indicator
        updateConnectionStatus()
    }

    private fun showControlFragment(mode: ControlMode) {
        val fragment = when (mode) {
            ControlMode.BUTTON_DPAD -> ButtonDPadFragment()
            ControlMode.JOYSTICK -> JoystickFragment()
            ControlMode.GYROSCOPE -> GyroscopeFragment()
            ControlMode.SWIPE_GESTURE -> SwipeGestureFragment()
            ControlMode.VOICE_CONTROL -> VoiceControlFragment()
        }

        replaceFragment(fragment)
        binding.bottomNavigation.visibility = android.view.View.VISIBLE
    }

    private fun showConnectionFragment() {
        replaceFragment(BluetoothConnectionFragment())
        binding.bottomNavigation.visibility = android.view.View.GONE
    }

    private fun showSettingsFragment() {
        replaceFragment(SettingsFragment())
        binding.bottomNavigation.visibility = android.view.View.GONE
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }

    // Bluetooth permission handling
    private fun checkBluetoothPermissions() {
        val permissions = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN)
            != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.BLUETOOTH_SCAN)
        }

        if (permissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, permissions.toTypedArray(), 1001)
        }
    }

    // Command sending methods
    fun sendCommand(command: ControlCommand) {
        if (isConnected) {
            val commandChar = preferencesManager.getCommandMapping(command)
            bluetoothManager.sendData(commandChar)
        }
    }

    fun startContinuousSending(command: ControlCommand) {
        continuousSending = true
        commandHandler.removeCallbacks(sendStopRunnable)

        val runnable = object : Runnable {
            override fun run() {
                if (continuousSending) {
                    sendCommand(command)
                    commandHandler.postDelayed(this, 50) // Send every 50ms for smooth control
                }
            }
        }
        commandHandler.post(runnable)
    }

    fun stopContinuousSending() {
        continuousSending = false
        sendCommand(ControlCommand.STOP)

        if (preferencesManager.isContinuousStopEnabled()) {
            commandHandler.postDelayed(sendStopRunnable, 100)
        }
    }

    private fun startContinuousStopSending() {
        commandHandler.post(sendStopRunnable)
    }

    // BluetoothManager.BluetoothListener implementation
    override fun onBluetoothConnected(device: BluetoothDevice) {
        isConnected = true
        updateConnectionStatus()
        runOnUiThread {
            Toast.makeText(this, "Connected to ${device.name}", Toast.LENGTH_SHORT).show()
            showControlFragment(currentControlMode)
        }
    }

    override fun onBluetoothDisconnected() {
        isConnected = false
        updateConnectionStatus()
        runOnUiThread {
            Toast.makeText(this, "Bluetooth disconnected", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onBluetoothError(error: String) {
        runOnUiThread {
            Toast.makeText(this, "Bluetooth error: $error", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateConnectionStatus() {
        runOnUiThread {
            val statusIcon = if (isConnected) {
                R.drawable.ic_bluetooth_connected
            } else {
                R.drawable.ic_bluetooth_disabled
            }
            binding.toolbar.menu.findItem(R.id.action_bluetooth)?.setIcon(statusIcon)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        bluetoothManager.disconnect()
        commandHandler.removeCallbacks(sendStopRunnable)
    }

    override fun onBackPressed() {
        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStack()
        } else {
            super.onBackPressed()
        }
    }
}