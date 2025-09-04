package com.example.bluetoothcarcontroller.fragments

import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.bluetoothcarcontroller.MainActivity
import com.example.bluetoothcarcontroller.databinding.FragmentJoystickBinding
import com.example.bluetoothcarcontroller.models.ControlCommand
import com.example.bluetoothcarcontroller.utils.PreferencesManager
import kotlin.math.*

class JoystickFragment : Fragment() {

    private var _binding: FragmentJoystickBinding? = null
    private val binding get() = _binding!!

    private lateinit var preferencesManager: PreferencesManager
    private var vibrator: Vibrator? = null

    private var joystickCenterX = 0f
    private var joystickCenterY = 0f
    private var joystickRadius = 0f
    private var knobRadius = 0f

    private var currentCommand: ControlCommand? = null
    private var isJoystickActive = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentJoystickBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        preferencesManager = PreferencesManager(requireContext())
        vibrator = ContextCompat.getSystemService(requireContext(), Vibrator::class.java)

        setupJoystick()
        setupActionButtons()
        updateSensitivity()
    }

    private fun setupJoystick() {
        binding.joystickContainer.post {
            joystickCenterX = binding.joystickContainer.width / 2f
            joystickCenterY = binding.joystickContainer.height / 2f
            joystickRadius = minOf(binding.joystickContainer.width, binding.joystickContainer.height) / 2f - 50
            knobRadius = 60f

            // Position knob at center initially
            updateKnobPosition(joystickCenterX, joystickCenterY)
        }

        binding.joystickContainer.setOnTouchListener { _, event ->
            handleJoystickTouch(event)
        }
    }

    private fun handleJoystickTouch(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                isJoystickActive = true
                handleJoystickMove(x, y)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (isJoystickActive) {
                    handleJoystickMove(x, y)
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isJoystickActive = false
                returnToCenter()
                stopCurrentCommand()
                return true
            }
        }
        return false
    }

    private fun handleJoystickMove(x: Float, y: Float) {
        val deltaX = x - joystickCenterX
        val deltaY = y - joystickCenterY
        val distance = sqrt(deltaX * deltaX + deltaY * deltaY)

        val constrainedX: Float
        val constrainedY: Float

        if (distance <= joystickRadius) {
            constrainedX = x
            constrainedY = y
        } else {
            val ratio = joystickRadius / distance
            constrainedX = joystickCenterX + deltaX * ratio
            constrainedY = joystickCenterY + deltaY * ratio
        }

        updateKnobPosition(constrainedX, constrainedY)

        // Calculate direction and send command
        val normalizedX = (constrainedX - joystickCenterX) / joystickRadius
        val normalizedY = (constrainedY - joystickCenterY) / joystickRadius

        val sensitivity = preferencesManager.getJoystickSensitivity() / 100f
        val deadZone = 0.2f // 20% dead zone

        if (abs(normalizedX) > deadZone || abs(normalizedY) > deadZone) {
            val command = determineCommand(normalizedX * sensitivity, normalizedY * sensitivity)
            sendCommand(command)
        } else {
            sendCommand(ControlCommand.STOP)
        }
    }

    private fun determineCommand(x: Float, y: Float): ControlCommand {
        return when {
            abs(y) > abs(x) -> {
                if (y < 0) ControlCommand.FORWARD else ControlCommand.BACKWARD
            }
            abs(x) > abs(y) -> {
                if (x < 0) ControlCommand.LEFT else ControlCommand.RIGHT
            }
            else -> ControlCommand.STOP
        }
    }

    private fun updateKnobPosition(x: Float, y: Float) {
        binding.joystickKnob.x = x - knobRadius
        binding.joystickKnob.y = y - knobRadius
    }

    private fun returnToCenter() {
        binding.joystickKnob.animate()
            .x(joystickCenterX - knobRadius)
            .y(joystickCenterY - knobRadius)
            .setDuration(200)
            .start()
    }

    private fun sendCommand(command: ControlCommand) {
        if (currentCommand != command) {
            currentCommand = command
            (activity as? MainActivity)?.startContinuousSending(command)
            if (command != ControlCommand.STOP) {
                provideFeedback()
            }
        }
    }

    private fun stopCurrentCommand() {
        currentCommand = null
        (activity as? MainActivity)?.stopContinuousSending()
    }

    private fun setupActionButtons() {
        // Horn button
        binding.btnHorn.setOnClickListener {
            (activity as? MainActivity)?.sendCommand(ControlCommand.HORN)
            provideFeedback()
        }

        // Light button
        binding.btnLight.setOnClickListener {
            (activity as? MainActivity)?.sendCommand(ControlCommand.LIGHT)
            provideFeedback()
        }

        // Stop button
        binding.btnStop.setOnClickListener {
            (activity as? MainActivity)?.sendCommand(ControlCommand.STOP)
            stopCurrentCommand()
            provideFeedback()
        }

        // Update button visibility
        val visibleButtons = preferencesManager.getVisibleButtons()
        binding.btnHorn.visibility = if (visibleButtons.contains("horn")) View.VISIBLE else View.GONE
        binding.btnLight.visibility = if (visibleButtons.contains("light")) View.VISIBLE else View.GONE
        binding.btnStop.visibility = if (visibleButtons.contains("stop")) View.VISIBLE else View.GONE
    }

    private fun updateSensitivity() {
        val sensitivity = preferencesManager.getJoystickSensitivity()
        binding.sensitivityLabel.text = "Sensitivity: $sensitivity%"

        binding.sensitivitySeekBar.progress = sensitivity
        binding.sensitivitySeekBar.setOnSeekBarChangeListener(
            object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        preferencesManager.setJoystickSensitivity(progress)
                        binding.sensitivityLabel.text = "Sensitivity: $progress%"
                    }
                }

                override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {}
            }
        )
    }

    private fun provideFeedback() {
        if (preferencesManager.isVibrationEnabled()) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(30)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopCurrentCommand()
        _binding = null
    }
}