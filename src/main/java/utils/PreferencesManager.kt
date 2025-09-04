package com.example.bluetoothcarcontroller.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.bluetoothcarcontroller.models.ControlCommand

class PreferencesManager(context: Context) {

    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences("car_controller_prefs", Context.MODE_PRIVATE)

    companion object {
        // Preference keys
        private const val KEY_DEFAULT_CONTROL_MODE = "default_control_mode"
        private const val KEY_CONTINUOUS_STOP_ENABLED = "continuous_stop_enabled"
        private const val KEY_JOYSTICK_SENSITIVITY = "joystick_sensitivity"
        private const val KEY_GYROSCOPE_SENSITIVITY = "gyroscope_sensitivity"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_BUTTON_SIZE = "button_size"
        private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
        private const val KEY_SOUND_ENABLED = "sound_enabled"

        // Command mapping keys
        private const val KEY_CMD_FORWARD = "cmd_forward"
        private const val KEY_CMD_BACKWARD = "cmd_backward"
        private const val KEY_CMD_LEFT = "cmd_left"
        private const val KEY_CMD_RIGHT = "cmd_right"
        private const val KEY_CMD_STOP = "cmd_stop"
        private const val KEY_CMD_HORN = "cmd_horn"
        private const val KEY_CMD_LIGHT = "cmd_light"

        // Custom button keys
        private const val KEY_CUSTOM_BUTTONS = "custom_buttons"

        // Default values
        private const val DEFAULT_JOYSTICK_SENSITIVITY = 50
        private const val DEFAULT_GYROSCOPE_SENSITIVITY = 50
        private const val DEFAULT_BUTTON_SIZE = 50
    }

    // Control mode preferences
    fun getDefaultControlMode(): String =
        sharedPreferences.getString(KEY_DEFAULT_CONTROL_MODE, "BUTTON_DPAD") ?: "BUTTON_DPAD"

    fun setDefaultControlMode(mode: String) {
        sharedPreferences.edit()
            .putString(KEY_DEFAULT_CONTROL_MODE, mode)
            .apply()
    }

    // Communication preferences
    fun isContinuousStopEnabled(): Boolean =
        sharedPreferences.getBoolean(KEY_CONTINUOUS_STOP_ENABLED, true)

    fun setContinuousStopEnabled(enabled: Boolean) {
        sharedPreferences.edit()
            .putBoolean(KEY_CONTINUOUS_STOP_ENABLED, enabled)
            .apply()
    }

    // Sensitivity settings
    fun getJoystickSensitivity(): Int =
        sharedPreferences.getInt(KEY_JOYSTICK_SENSITIVITY, DEFAULT_JOYSTICK_SENSITIVITY)

    fun setJoystickSensitivity(sensitivity: Int) {
        sharedPreferences.edit()
            .putInt(KEY_JOYSTICK_SENSITIVITY, sensitivity)
            .apply()
    }

    fun getGyroscopeSensitivity(): Int =
        sharedPreferences.getInt(KEY_GYROSCOPE_SENSITIVITY, DEFAULT_GYROSCOPE_SENSITIVITY)

    fun setGyroscopeSensitivity(sensitivity: Int) {
        sharedPreferences.edit()
            .putInt(KEY_GYROSCOPE_SENSITIVITY, sensitivity)
            .apply()
    }

    // Appearance preferences
    fun getThemeMode(): String =
        sharedPreferences.getString(KEY_THEME_MODE, "AUTO") ?: "AUTO"

    fun setThemeMode(mode: String) {
        sharedPreferences.edit()
            .putString(KEY_THEME_MODE, mode)
            .apply()
    }

    fun getButtonSize(): Int =
        sharedPreferences.getInt(KEY_BUTTON_SIZE, DEFAULT_BUTTON_SIZE)

    fun setButtonSize(size: Int) {
        sharedPreferences.edit()
            .putInt(KEY_BUTTON_SIZE, size)
            .apply()
    }

    // Feedback preferences
    fun isVibrationEnabled(): Boolean =
        sharedPreferences.getBoolean(KEY_VIBRATION_ENABLED, true)

    fun setVibrationEnabled(enabled: Boolean) {
        sharedPreferences.edit()
            .putBoolean(KEY_VIBRATION_ENABLED, enabled)
            .apply()
    }

    fun isSoundEnabled(): Boolean =
        sharedPreferences.getBoolean(KEY_SOUND_ENABLED, true)

    fun setSoundEnabled(enabled: Boolean) {
        sharedPreferences.edit()
            .putBoolean(KEY_SOUND_ENABLED, enabled)
            .apply()
    }

    // Command mapping
    fun getCommandMapping(command: ControlCommand): String {
        return when (command) {
            ControlCommand.FORWARD -> sharedPreferences.getString(KEY_CMD_FORWARD, "F") ?: "F"
            ControlCommand.BACKWARD -> sharedPreferences.getString(KEY_CMD_BACKWARD, "B") ?: "B"
            ControlCommand.LEFT -> sharedPreferences.getString(KEY_CMD_LEFT, "L") ?: "L"
            ControlCommand.RIGHT -> sharedPreferences.getString(KEY_CMD_RIGHT, "R") ?: "R"
            ControlCommand.STOP -> sharedPreferences.getString(KEY_CMD_STOP, "S") ?: "S"
            ControlCommand.HORN -> sharedPreferences.getString(KEY_CMD_HORN, "H") ?: "H"
            ControlCommand.LIGHT -> sharedPreferences.getString(KEY_CMD_LIGHT, "G") ?: "G"
        }
    }

    fun setCommandMapping(command: ControlCommand, value: String) {
        val key = when (command) {
            ControlCommand.FORWARD -> KEY_CMD_FORWARD
            ControlCommand.BACKWARD -> KEY_CMD_BACKWARD
            ControlCommand.LEFT -> KEY_CMD_LEFT
            ControlCommand.RIGHT -> KEY_CMD_RIGHT
            ControlCommand.STOP -> KEY_CMD_STOP
            ControlCommand.HORN -> KEY_CMD_HORN
            ControlCommand.LIGHT -> KEY_CMD_LIGHT
        }

        sharedPreferences.edit()
            .putString(key, value)
            .apply()
    }

    fun getAllCommandMappings(): Map<ControlCommand, String> {
        return ControlCommand.values().associateWith { getCommandMapping(it) }
    }

    // Custom buttons
    data class CustomButton(
        val id: String,
        val name: String,
        val command: String,
        val icon: String,
        val color: String
    )

    fun getCustomButtons(): List<CustomButton> {
        val customButtonsJson = sharedPreferences.getString(KEY_CUSTOM_BUTTONS, "[]")
        // In a real implementation, you'd use Gson or similar to parse JSON
        // For now, returning empty list
        return emptyList()
    }

    fun addCustomButton(button: CustomButton) {
        val currentButtons = getCustomButtons().toMutableList()
        currentButtons.add(button)
        saveCustomButtons(currentButtons)
    }

    fun removeCustomButton(buttonId: String) {
        val currentButtons = getCustomButtons().toMutableList()
        currentButtons.removeAll { it.id == buttonId }
        saveCustomButtons(currentButtons)
    }

    private fun saveCustomButtons(buttons: List<CustomButton>) {
        // In a real implementation, you'd serialize to JSON
        // For now, just saving empty string
        sharedPreferences.edit()
            .putString(KEY_CUSTOM_BUTTONS, "[]")
            .apply()
    }

    // Reset to defaults
    fun resetToDefaults() {
        sharedPreferences.edit().clear().apply()
    }

    // Button visibility preferences
    fun isButtonVisible(buttonName: String): Boolean {
        return sharedPreferences.getBoolean("visible_$buttonName", true)
    }

    fun setButtonVisible(buttonName: String, visible: Boolean) {
        sharedPreferences.edit()
            .putBoolean("visible_$buttonName", visible)
            .apply()
    }

    // Get all visible buttons
    fun getVisibleButtons(): Set<String> {
        val allButtons = setOf("forward", "backward", "left", "right", "stop", "horn", "light")
        return allButtons.filter { isButtonVisible(it) }.toSet()
    }
}