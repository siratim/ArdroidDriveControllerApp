package com.example.bluetoothcarcontroller.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import com.example.bluetoothcarcontroller.MainActivity
import com.example.bluetoothcarcontroller.databinding.FragmentSettingsBinding
import com.example.bluetoothcarcontroller.models.ControlCommand
import com.example.bluetoothcarcontroller.utils.PreferencesManager

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private lateinit var preferencesManager: PreferencesManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        preferencesManager = PreferencesManager(requireContext())

        setupGeneralSettings()
        setupControlSettings()
        setupCommandMappings()
        setupAppearanceSettings()
        setupButtonVisibility()
        setupActions()
    }

    private fun setupGeneralSettings() {
        // Default control mode
        val controlModes = arrayOf("BUTTON_DPAD", "JOYSTICK", "GYROSCOPE", "SWIPE_GESTURE", "VOICE_CONTROL")
        val modeAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, controlModes)
        modeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerDefaultMode.adapter = modeAdapter

        val currentMode = preferencesManager.getDefaultControlMode()
        val modeIndex = controlModes.indexOf(currentMode)
        if (modeIndex >= 0) {
            binding.spinnerDefaultMode.setSelection(modeIndex)
        }

        binding.spinnerDefaultMode.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                preferencesManager.setDefaultControlMode(controlModes[position])
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }

        // Continuous stop sending
        binding.switchContinuousStop.isChecked = preferencesManager.isContinuousStopEnabled()
        binding.switchContinuousStop.setOnCheckedChangeListener { _, isChecked ->
            preferencesManager.setContinuousStopEnabled(isChecked)
        }

        // Vibration feedback
        binding.switchVibration.isChecked = preferencesManager.isVibrationEnabled()
        binding.switchVibration.setOnCheckedChangeListener { _, isChecked ->
            preferencesManager.setVibrationEnabled(isChecked)
        }

        // Sound feedback
        binding.switchSound.isChecked = preferencesManager.isSoundEnabled()
        binding.switchSound.setOnCheckedChangeListener { _, isChecked ->
            preferencesManager.setSoundEnabled(isChecked)
        }
    }

    private fun setupControlSettings() {
        // Joystick sensitivity
        val joystickSensitivity = preferencesManager.getJoystickSensitivity()
        binding.seekBarJoystickSensitivity.progress = joystickSensitivity
        binding.labelJoystickSensitivity.text = "Joystick Sensitivity: $joystickSensitivity%"

        binding.seekBarJoystickSensitivity.setOnSeekBarChangeListener(
            object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        preferencesManager.setJoystickSensitivity(progress)
                        binding.labelJoystickSensitivity.text = "Joystick Sensitivity: $progress%"
                    }
                }

                override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {}
            }
        )

        // Gyroscope sensitivity
        val gyroSensitivity = preferencesManager.getGyroscopeSensitivity()
        binding.seekBarGyroSensitivity.progress = gyroSensitivity
        binding.labelGyroSensitivity.text = "Gyroscope Sensitivity: $gyroSensitivity%"

        binding.seekBarGyroSensitivity.setOnSeekBarChangeListener(
            object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        preferencesManager.setGyroscopeSensitivity(progress)
                        binding.labelGyroSensitivity.text = "Gyroscope Sensitivity: $progress%"
                    }
                }

                override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {}
            }
        )

        // Button size
        val buttonSize = preferencesManager.getButtonSize()
        binding.seekBarButtonSize.progress = buttonSize
        binding.labelButtonSize.text = "Button Size: $buttonSize%"

        binding.seekBarButtonSize.setOnSeekBarChangeListener(
            object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        preferencesManager.setButtonSize(progress)
                        binding.labelButtonSize.text = "Button Size: $progress%"
                    }
                }

                override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {}
            }
        )
    }

    private fun setupCommandMappings() {
        val currentMappings = preferencesManager.getAllCommandMappings()

        // Forward command
        binding.editForwardCmd.setText(currentMappings[ControlCommand.FORWARD] ?: "F")
        binding.editForwardCmd.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val newValue = binding.editForwardCmd.text.toString().take(1)
                if (newValue.isNotEmpty()) {
                    preferencesManager.setCommandMapping(ControlCommand.FORWARD, newValue)
                }
            }
        }

        // Backward command
        binding.editBackwardCmd.setText(currentMappings[ControlCommand.BACKWARD] ?: "B")
        binding.editBackwardCmd.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val newValue = binding.editBackwardCmd.text.toString().take(1)
                if (newValue.isNotEmpty()) {
                    preferencesManager.setCommandMapping(ControlCommand.BACKWARD, newValue)
                }
            }
        }

        // Left command
        binding.editLeftCmd.setText(currentMappings[ControlCommand.LEFT] ?: "L")
        binding.editLeftCmd.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val newValue = binding.editLeftCmd.text.toString().take(1)
                if (newValue.isNotEmpty()) {
                    preferencesManager.setCommandMapping(ControlCommand.LEFT, newValue)
                }
            }
        }

        // Right command
        binding.editRightCmd.setText(currentMappings[ControlCommand.RIGHT] ?: "R")
        binding.editRightCmd.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val newValue = binding.editRightCmd.text.toString().take(1)
                if (newValue.isNotEmpty()) {
                    preferencesManager.setCommandMapping(ControlCommand.RIGHT, newValue)
                }
            }
        }

        // Stop command
        binding.editStopCmd.setText(currentMappings[ControlCommand.STOP] ?: "S")
        binding.editStopCmd.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val newValue = binding.editStopCmd.text.toString().take(1)
                if (newValue.isNotEmpty()) {
                    preferencesManager.setCommandMapping(ControlCommand.STOP, newValue)
                }
            }
        }

        // Horn command
        binding.editHornCmd.setText(currentMappings[ControlCommand.HORN] ?: "H")
        binding.editHornCmd.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val newValue = binding.editHornCmd.text.toString().take(1)
                if (newValue.isNotEmpty()) {
                    preferencesManager.setCommandMapping(ControlCommand.HORN, newValue)
                }
            }
        }

        // Light command
        binding.editLightCmd.setText(currentMappings[ControlCommand.LIGHT] ?: "G")
        binding.editLightCmd.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val newValue = binding.editLightCmd.text.toString().take(1)
                if (newValue.isNotEmpty()) {
                    preferencesManager.setCommandMapping(ControlCommand.LIGHT, newValue)
                }
            }
        }
    }

    private fun setupAppearanceSettings() {
        // Theme selection
        val themes = arrayOf("AUTO", "LIGHT", "DARK")
        val themeAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, themes)
        themeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerTheme.adapter = themeAdapter

        val currentTheme = preferencesManager.getThemeMode()
        val themeIndex = themes.indexOf(currentTheme)
        if (themeIndex >= 0) {
            binding.spinnerTheme.setSelection(themeIndex)
        }

        binding.spinnerTheme.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedTheme = themes[position]
                preferencesManager.setThemeMode(selectedTheme)
                applyTheme(selectedTheme)
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
    }

    private fun setupButtonVisibility() {
        val visibleButtons = preferencesManager.getVisibleButtons()

        binding.checkboxForward.isChecked = visibleButtons.contains("forward")
        binding.checkboxBackward.isChecked = visibleButtons.contains("backward")
        binding.checkboxLeft.isChecked = visibleButtons.contains("left")
        binding.checkboxRight.isChecked = visibleButtons.contains("right")
        binding.checkboxStop.isChecked = visibleButtons.contains("stop")
        binding.checkboxHorn.isChecked = visibleButtons.contains("horn")
        binding.checkboxLight.isChecked = visibleButtons.contains("light")

        binding.checkboxForward.setOnCheckedChangeListener { _, isChecked ->
            preferencesManager.setButtonVisible("forward", isChecked)
        }

        binding.checkboxBackward.setOnCheckedChangeListener { _, isChecked ->
            preferencesManager.setButtonVisible("backward", isChecked)
        }

        binding.checkboxLeft.setOnCheckedChangeListener { _, isChecked ->
            preferencesManager.setButtonVisible("left", isChecked)
        }

        binding.checkboxRight.setOnCheckedChangeListener { _, isChecked ->
            preferencesManager.setButtonVisible("right", isChecked)
        }

        binding.checkboxStop.setOnCheckedChangeListener { _, isChecked ->
            preferencesManager.setButtonVisible("stop", isChecked)
        }

        binding.checkboxHorn.setOnCheckedChangeListener { _, isChecked ->
            preferencesManager.setButtonVisible("horn", isChecked)
        }

        binding.checkboxLight.setOnCheckedChangeListener { _, isChecked ->
            preferencesManager.setButtonVisible("light", isChecked)
        }
    }

    private fun setupActions() {
        // Reset to defaults
        binding.btnResetDefaults.setOnClickListener {
            resetToDefaults()
        }

        // Test connection
        binding.btnTestConnection.setOnClickListener {
            testConnection()
        }

        // Export settings (placeholder)
        binding.btnExportSettings.setOnClickListener {
            // TODO: Implement settings export
            android.widget.Toast.makeText(requireContext(), "Export feature coming soon!", android.widget.Toast.LENGTH_SHORT).show()
        }

        // Import settings (placeholder)
        binding.btnImportSettings.setOnClickListener {
            // TODO: Implement settings import
            android.widget.Toast.makeText(requireContext(), "Import feature coming soon!", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    private fun applyTheme(theme: String) {
        when (theme) {
            "LIGHT" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            "DARK" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            "AUTO" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }
    }

    private fun resetToDefaults() {
        val dialog = androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Reset Settings")
            .setMessage("Are you sure you want to reset all settings to default values? This cannot be undone.")
            .setPositiveButton("Reset") { _, _ ->
                preferencesManager.resetToDefaults()
                android.widget.Toast.makeText(requireContext(), "Settings reset to defaults", android.widget.Toast.LENGTH_SHORT).show()

                // Refresh the UI
                setupGeneralSettings()
                setupControlSettings()
                setupCommandMappings()
                setupAppearanceSettings()
                setupButtonVisibility()
            }
            .setNegativeButton("Cancel", null)
            .create()

        dialog.show()
    }

    private fun testConnection() {
        binding.btnTestConnection.text = "Testing..."
        binding.btnTestConnection.isEnabled = false

        // Send a test command
        (activity as? MainActivity)?.sendCommand(ControlCommand.HORN)

        // Reset button after 2 seconds
        binding.btnTestConnection.postDelayed({
            binding.btnTestConnection.text = "Test Connection"
            binding.btnTestConnection.isEnabled = true
            android.widget.Toast.makeText(requireContext(), "Test command sent (Horn)", android.widget.Toast.LENGTH_SHORT).show()
        }, 2000)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}