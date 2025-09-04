package com.example.bluetoothcarcontroller.fragments

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.bluetoothcarcontroller.MainActivity
import com.example.bluetoothcarcontroller.databinding.FragmentGyroscopeBinding
import com.example.bluetoothcarcontroller.models.ControlCommand
import com.example.bluetoothcarcontroller.utils.PreferencesManager
import kotlin.math.abs

class GyroscopeFragment : Fragment(), SensorEventListener {

    private var _binding: FragmentGyroscopeBinding? = null
    private val binding get() = _binding!!

    private lateinit var preferencesManager: PreferencesManager
    private var vibrator: Vibrator? = null

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var gyroscope: Sensor? = null

    private var currentLeftRightCommand: ControlCommand? = null
    private var currentForwardBackwardCommand: ControlCommand? = null

    private var isActive = false
    private val deadZone = 2.0f // Degrees
    private var calibrationX = 0f
    private var calibrationY = 0f

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGyroscopeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        preferencesManager = PreferencesManager(requireContext())
        vibrator = ContextCompat.getSystemService(requireContext(), Vibrator::class.java)

        setupSensors()
        setupControls()
        updateSensitivity()
        checkSensorAvailability()
    }

    private fun setupSensors() {
        sensorManager = requireContext().getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        gyroscope = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    }

    private fun setupControls() {
        // Forward and Backward buttons for hybrid control
        binding.btnForward.setOnClickListener {
            sendForwardBackwardCommand(ControlCommand.FORWARD)
            provideFeedback()
        }

        binding.btnBackward.setOnClickListener {
            sendForwardBackwardCommand(ControlCommand.BACKWARD)
            provideFeedback()
        }

        // Stop button
        binding.btnStop.setOnClickListener {
            sendForwardBackwardCommand(ControlCommand.STOP)
            sendLeftRightCommand(ControlCommand.STOP)
            provideFeedback()
        }

        // Horn and Light buttons
        binding.btnHorn.setOnClickListener {
            (activity as? MainActivity)?.sendCommand(ControlCommand.HORN)
            provideFeedback()
        }

        binding.btnLight.setOnClickListener {
            (activity as? MainActivity)?.sendCommand(ControlCommand.LIGHT)
            provideFeedback()
        }

        // Calibrate button
        binding.btnCalibrate.setOnClickListener {
            calibrateSensors()
            provideFeedback()
        }

        // Toggle gyroscope active state
        binding.btnToggleGyro.setOnClickListener {
            toggleGyroscope()
        }

        // Update button visibility
        updateButtonVisibility()
    }

    private fun updateButtonVisibility() {
        val visibleButtons = preferencesManager.getVisibleButtons()
        binding.btnHorn.visibility = if (visibleButtons.contains("horn")) View.VISIBLE else View.GONE
        binding.btnLight.visibility = if (visibleButtons.contains("light")) View.VISIBLE else View.GONE
        binding.btnStop.visibility = if (visibleButtons.contains("stop")) View.VISIBLE else View.GONE
    }

    private fun updateSensitivity() {
        val sensitivity = preferencesManager.getGyroscopeSensitivity()
        binding.sensitivityLabel.text = "Tilt Sensitivity: $sensitivity%"

        binding.sensitivitySeekBar.progress = sensitivity
        binding.sensitivitySeekBar.setOnSeekBarChangeListener(
            object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        preferencesManager.setGyroscopeSensitivity(progress)
                        binding.sensitivityLabel.text = "Tilt Sensitivity: $progress%"
                    }
                }

                override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {}
            }
        )
    }

    private fun checkSensorAvailability() {
        val hasAccelerometer = accelerometer != null
        val hasGyroscope = gyroscope != null

        if (!hasAccelerometer && !hasGyroscope) {
            binding.sensorStatus.text = "⚠️ No motion sensors available"
            binding.sensorStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark))
        } else if (hasAccelerometer) {
            binding.sensorStatus.text = "✅ Accelerometer available"
            binding.sensorStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_green_dark))
        }
    }

    private fun toggleGyroscope() {
        isActive = !isActive

        if (isActive) {
            startSensorListening()
            binding.btnToggleGyro.text = "🛑 Stop Tilt Control"
            binding.statusIndicator.text = "🟢 Tilt Control Active"
            binding.statusIndicator.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_green_dark))
        } else {
            stopSensorListening()
            binding.btnToggleGyro.text = "▶️ Start Tilt Control"
            binding.statusIndicator.text = "🔴 Tilt Control Inactive"
            binding.statusIndicator.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark))

            // Send stop commands
            sendLeftRightCommand(ControlCommand.STOP)
        }
    }

    private fun startSensorListening() {
        accelerometer?.let { sensor ->
            sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    private fun stopSensorListening() {
        sensorManager?.unregisterListener(this)
    }

    private fun calibrateSensors() {
        calibrationX = 0f
        calibrationY = 0f
        binding.calibrationStatus.text = "📍 Calibrated"
        binding.calibrationStatus.visibility = View.VISIBLE

        // Hide calibration status after 2 seconds
        binding.calibrationStatus.postDelayed({
            binding.calibrationStatus.visibility = View.GONE
        }, 2000)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!isActive || event == null) return

        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                handleAccelerometerData(event.values)
            }
        }
    }

    private fun handleAccelerometerData(values: FloatArray) {
        // Get roll (left/right tilt)
        val roll = Math.toDegrees(kotlin.math.atan2(values[0].toDouble(), values[1].toDouble())).toFloat()

        // Apply calibration and sensitivity
        val adjustedRoll = (roll - calibrationX) * (preferencesManager.getGyroscopeSensitivity() / 50f)

        // Update tilt indicator
        binding.tiltIndicator.text = "Tilt: ${String.format("%.1f", adjustedRoll)}°"

        // Determine left/right command based on tilt
        val leftRightCommand = when {
            adjustedRoll < -deadZone -> ControlCommand.LEFT
            adjustedRoll > deadZone -> ControlCommand.RIGHT
            else -> ControlCommand.STOP
        }

        sendLeftRightCommand(leftRightCommand)
    }

    private fun sendLeftRightCommand(command: ControlCommand) {
        if (currentLeftRightCommand != command) {
            currentLeftRightCommand = command

            when (command) {
                ControlCommand.LEFT, ControlCommand.RIGHT -> {
                    (activity as? MainActivity)?.startContinuousSending(command)
                }
                ControlCommand.STOP -> {
                    (activity as? MainActivity)?.sendCommand(ControlCommand.STOP)
                }
                else -> {}
            }

            if (command != ControlCommand.STOP) {
                provideFeedback()
            }
        }
    }

    private fun sendForwardBackwardCommand(command: ControlCommand) {
        if (currentForwardBackwardCommand != command) {
            currentForwardBackwardCommand = command

            when (command) {
                ControlCommand.FORWARD, ControlCommand.BACKWARD -> {
                    (activity as? MainActivity)?.startContinuousSending(command)
                }
                ControlCommand.STOP -> {
                    (activity as? MainActivity)?.sendCommand(ControlCommand.STOP)
                }
                else -> {}
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Handle sensor accuracy changes if needed
    }

    private fun provideFeedback() {
        if (preferencesManager.isVibrationEnabled()) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(25)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (isActive) {
            startSensorListening()
        }
    }

    override fun onPause() {
        super.onPause()
        stopSensorListening()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopSensorListening()
        _binding = null
    }
}