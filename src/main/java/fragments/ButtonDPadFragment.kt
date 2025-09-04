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
import com.example.bluetoothcarcontroller.R
import com.example.bluetoothcarcontroller.databinding.FragmentButtonDpadBinding
import com.example.bluetoothcarcontroller.models.ControlCommand
import com.example.bluetoothcarcontroller.utils.PreferencesManager

class ButtonDPadFragment : Fragment() {

    private var _binding: FragmentButtonDpadBinding? = null
    private val binding get() = _binding!!

    private lateinit var preferencesManager: PreferencesManager
    private var vibrator: Vibrator? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentButtonDpadBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        preferencesManager = PreferencesManager(requireContext())
        vibrator = ContextCompat.getSystemService(requireContext(), Vibrator::class.java)

        setupControls()
        updateButtonSizes()
        updateButtonVisibility()
    }

    private fun setupControls() {
        // Forward and Backward buttons (right side)
        setupButton(binding.btnForward, ControlCommand.FORWARD)
        setupButton(binding.btnBackward, ControlCommand.BACKWARD)

        // Left and Right buttons (left side)
        setupButton(binding.btnLeft, ControlCommand.LEFT)
        setupButton(binding.btnRight, ControlCommand.RIGHT)

        // Center Stop button
        setupButton(binding.btnStop, ControlCommand.STOP)

        // Horn and Light buttons
        setupButton(binding.btnHorn, ControlCommand.HORN)
        setupButton(binding.btnLight, ControlCommand.LIGHT)

        // Set up touch listeners for continuous control
        setupContinuousButton(binding.btnForward, ControlCommand.FORWARD)
        setupContinuousButton(binding.btnBackward, ControlCommand.BACKWARD)
        setupContinuousButton(binding.btnLeft, ControlCommand.LEFT)
        setupContinuousButton(binding.btnRight, ControlCommand.RIGHT)
    }

    private fun setupButton(button: View, command: ControlCommand) {
        button.setOnClickListener {
            sendCommand(command)
            provideFeedback()
        }
    }

    private fun setupContinuousButton(button: View, command: ControlCommand) {
        button.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    (activity as? MainActivity)?.startContinuousSending(command)
                    button.isPressed = true
                    provideFeedback()
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    (activity as? MainActivity)?.stopContinuousSending()
                    button.isPressed = false
                    true
                }
                else -> false
            }
        }
    }

    private fun sendCommand(command: ControlCommand) {
        (activity as? MainActivity)?.sendCommand(command)
    }

    private fun provideFeedback() {
        // Vibration feedback
        if (preferencesManager.isVibrationEnabled()) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(50)
            }
        }
    }

    private fun updateButtonSizes() {
        val buttonSize = preferencesManager.getButtonSize()
        val scale = buttonSize / 100f
        
        // Apply scaling to all buttons
        binding.btnForward.scaleX = scale
        binding.btnForward.scaleY = scale
        binding.btnBackward.scaleX = scale
        binding.btnBackward.scaleY = scale
        binding.btnLeft.scaleX = scale
        binding.btnLeft.scaleY = scale
        binding.btnRight.scaleX = scale
        binding.btnRight.scaleY = scale
        binding.btnStop.scaleX = scale
        binding.btnStop.scaleY = scale
        binding.btnHorn.scaleX = scale
        binding.btnHorn.scaleY = scale
        binding.btnLight.scaleX = scale
        binding.btnLight.scaleY = scale
    }

    private fun updateButtonVisibility() {
        binding.btnForward.visibility = if (preferencesManager.isButtonVisible("forward")) View.VISIBLE else View.GONE
        binding.btnBackward.visibility = if (preferencesManager.isButtonVisible("backward")) View.VISIBLE else View.GONE
        binding.btnLeft.visibility = if (preferencesManager.isButtonVisible("left")) View.VISIBLE else View.GONE
        binding.btnRight.visibility = if (preferencesManager.isButtonVisible("right")) View.VISIBLE else View.GONE
        binding.btnStop.visibility = if (preferencesManager.isButtonVisible("stop")) View.VISIBLE else View.GONE
        binding.btnHorn.visibility = if (preferencesManager.isButtonVisible("horn")) View.VISIBLE else View.GONE
        binding.btnLight.visibility = if (preferencesManager.isButtonVisible("light")) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}