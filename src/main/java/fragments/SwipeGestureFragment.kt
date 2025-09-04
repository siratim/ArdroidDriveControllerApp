package com.example.bluetoothcarcontroller.fragments

import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.GestureDetector
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.bluetoothcarcontroller.MainActivity
import com.example.bluetoothcarcontroller.databinding.FragmentSwipeGestureBinding
import com.example.bluetoothcarcontroller.models.ControlCommand
import com.example.bluetoothcarcontroller.utils.PreferencesManager
import kotlin.math.abs

class SwipeGestureFragment : Fragment() {

    private var _binding: FragmentSwipeGestureBinding? = null
    private val binding get() = _binding!!

    private lateinit var preferencesManager: PreferencesManager
    private var vibrator: Vibrator? = null
    private lateinit var gestureDetector: GestureDetector

    private var currentCommand: ControlCommand? = null
    private var isGestureActive = true

    companion object {
        private const val SWIPE_THRESHOLD = 100
        private const val SWIPE_VELOCITY_THRESHOLD = 100
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSwipeGestureBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        preferencesManager = PreferencesManager(requireContext())
        vibrator = ContextCompat.getSystemService(requireContext(), Vibrator::class.java)

        setupGestureDetector()
        setupControls()
        setupGestureArea()
    }

    private fun setupGestureDetector() {
        gestureDetector = GestureDetector(requireContext(), object : GestureDetector.SimpleOnGestureListener() {

            override fun onSingleTapUp(e: MotionEvent): Boolean {
                if (isGestureActive) {
                    handleTap()
                    return true
                }
                return false
            }

            override fun onFling(
                e1: MotionEvent?,
                e2: MotionEvent,
                velocityX: Float,
                velocityY: Float
            ): Boolean {
                if (!isGestureActive || e1 == null) return false

                val diffX = e2.x - e1.x
                val diffY = e2.y - e1.y

                if (abs(diffX) > abs(diffY)) {
                    // Horizontal swipe
                    if (abs(diffX) > SWIPE_THRESHOLD && abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {
                        if (diffX > 0) {
                            handleSwipe(ControlCommand.RIGHT, "➡️")
                        } else {
                            handleSwipe(ControlCommand.LEFT, "⬅️")
                        }
                        return true
                    }
                } else {
                    // Vertical swipe
                    if (abs(diffY) > SWIPE_THRESHOLD && abs(velocityY) > SWIPE_VELOCITY_THRESHOLD) {
                        if (diffY < 0) {
                            handleSwipe(ControlCommand.FORWARD, "⬆️")
                        } else {
                            handleSwipe(ControlCommand.BACKWARD, "⬇️")
                        }
                        return true
                    }
                }

                return false
            }

            override fun onLongPress(e: MotionEvent) {
                if (isGestureActive) {
                    handleLongPress()
                }
            }
        })
    }

    private fun setupGestureArea() {
        binding.gestureArea.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
        }

        // Update gesture area status
        updateGestureAreaStatus()
    }

    private fun setupControls() {
        // Toggle gesture recognition
        binding.btnToggleGestures.setOnClickListener {
            toggleGestureRecognition()
        }

        // Direct control buttons
        binding.btnHorn.setOnClickListener {
            (activity as? MainActivity)?.sendCommand(ControlCommand.HORN)
            provideFeedback()
        }

        binding.btnLight.setOnClickListener {
            (activity as? MainActivity)?.sendCommand(ControlCommand.LIGHT)
            provideFeedback()
        }

        binding.btnEmergencyStop.setOnClickListener {
            (activity as? MainActivity)?.sendCommand(ControlCommand.STOP)
            stopCurrentCommand()
            showGestureIndicator("🛑", "EMERGENCY STOP")
            provideFeedback()
        }

        // Update button visibility
        updateButtonVisibility()

        // Setup gesture instruction toggle
        binding.btnInstructions.setOnClickListener {
            toggleInstructions()
        }
    }

    private fun updateButtonVisibility() {
        val visibleButtons = preferencesManager.getVisibleButtons()
        binding.btnHorn.visibility = if (visibleButtons.contains("horn")) View.VISIBLE else View.GONE
        binding.btnLight.visibility = if (visibleButtons.contains("light")) View.VISIBLE else View.GONE
    }

    private fun handleSwipe(command: ControlCommand, indicator: String) {
        sendCommand(command)
        showGestureIndicator(indicator, command.name)
        provideFeedback()

        // Auto-stop after a short duration for swipe gestures
        binding.gestureArea.postDelayed({
            if (currentCommand == command) {
                stopCurrentCommand()
            }
        }, 1000) // Continue command for 1 second
    }

    private fun handleTap() {
        (activity as? MainActivity)?.sendCommand(ControlCommand.STOP)
        stopCurrentCommand()
        showGestureIndicator("✋", "STOP")
        provideFeedback()
    }

    private fun handleLongPress() {
        (activity as? MainActivity)?.sendCommand(ControlCommand.HORN)
        showGestureIndicator("📯", "HORN")
        provideFeedback()
    }

    private fun sendCommand(command: ControlCommand) {
        currentCommand = command
        (activity as? MainActivity)?.startContinuousSending(command)
    }

    private fun stopCurrentCommand() {
        currentCommand = null
        (activity as? MainActivity)?.stopContinuousSending()
    }

    private fun showGestureIndicator(emoji: String, text: String) {
        binding.gestureIndicator.text = "$emoji $text"
        binding.gestureIndicator.visibility = View.VISIBLE

        // Animate the indicator
        binding.gestureIndicator.alpha = 0f
        binding.gestureIndicator.animate()
            .alpha(1f)
            .setDuration(200)
            .withEndAction {
                binding.gestureIndicator.postDelayed({
                    binding.gestureIndicator.animate()
                        .alpha(0f)
                        .setDuration(300)
                        .withEndAction {
                            binding.gestureIndicator.visibility = View.GONE
                        }
                        .start()
                }, 1500)
            }
            .start()
    }

    private fun toggleGestureRecognition() {
        isGestureActive = !isGestureActive

        if (isGestureActive) {
            binding.btnToggleGestures.text = "🛑 Disable Gestures"
            binding.gestureStatusIcon.text = "✅"
            binding.gestureStatus.text = "Gesture Recognition: ON"
            binding.gestureStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_green_dark))
        } else {
            binding.btnToggleGestures.text = "▶️ Enable Gestures"
            binding.gestureStatusIcon.text = "❌"
            binding.gestureStatus.text = "Gesture Recognition: OFF"
            binding.gestureStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark))
            stopCurrentCommand()
        }

        updateGestureAreaStatus()
    }

    private fun updateGestureAreaStatus() {
        if (isGestureActive) {
            binding.gestureArea.alpha = 1.0f
            binding.gestureAreaHint.text = "👆 Swipe or tap here to control"
        } else {
            binding.gestureArea.alpha = 0.5f
            binding.gestureAreaHint.text = "❌ Gesture recognition disabled"
        }
    }

    private fun toggleInstructions() {
        val instructionsVisible = binding.instructionsPanel.visibility == View.VISIBLE

        if (instructionsVisible) {
            binding.instructionsPanel.visibility = View.GONE
            binding.btnInstructions.text = "❓ Show Instructions"
        } else {
            binding.instructionsPanel.visibility = View.VISIBLE
            binding.btnInstructions.text = "❌ Hide Instructions"

            // Setup instruction text
            binding.instructionsText.text = """
                🎯 GESTURE CONTROLS:
                
                ⬆️ SWIPE UP: Move Forward
                ⬇️ SWIPE DOWN: Move Backward  
                ⬅️ SWIPE LEFT: Turn Left
                ➡️ SWIPE RIGHT: Turn Right
                
                ✋ TAP: Stop/Emergency Brake
                📯 LONG PRESS: Horn
                
                💡 TIPS:
                • Swipe fast for better recognition
                • Commands auto-stop after 1 second
                • Use emergency stop for instant halt
                • Disable gestures if needed
            """.trimIndent()
        }
    }

    private fun provideFeedback() {
        if (preferencesManager.isVibrationEnabled()) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(75, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(75)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        stopCurrentCommand()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopCurrentCommand()
        _binding = null
    }
}