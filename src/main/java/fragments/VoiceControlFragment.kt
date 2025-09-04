package com.example.bluetoothcarcontroller.fragments

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.bluetoothcarcontroller.MainActivity
import com.example.bluetoothcarcontroller.databinding.FragmentVoiceControlBinding
import com.example.bluetoothcarcontroller.models.ControlCommand
import com.example.bluetoothcarcontroller.utils.PreferencesManager

class VoiceControlFragment : Fragment(), RecognitionListener {

    private var _binding: FragmentVoiceControlBinding? = null
    private val binding get() = _binding!!

    private lateinit var preferencesManager: PreferencesManager
    private var vibrator: Vibrator? = null

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var currentCommand: ControlCommand? = null

    private val voiceCommands = mapOf(
        // Forward commands
        "forward" to ControlCommand.FORWARD,
        "go forward" to ControlCommand.FORWARD,
        "move forward" to ControlCommand.FORWARD,
        "ahead" to ControlCommand.FORWARD,
        "up" to ControlCommand.FORWARD,

        // Backward commands
        "backward" to ControlCommand.BACKWARD,
        "back" to ControlCommand.BACKWARD,
        "reverse" to ControlCommand.BACKWARD,
        "go back" to ControlCommand.BACKWARD,
        "move back" to ControlCommand.BACKWARD,
        "down" to ControlCommand.BACKWARD,

        // Left commands
        "left" to ControlCommand.LEFT,
        "turn left" to ControlCommand.LEFT,
        "go left" to ControlCommand.LEFT,
        "circle left" to ControlCommand.LEFT,

        // Right commands
        "right" to ControlCommand.RIGHT,
        "turn right" to ControlCommand.RIGHT,
        "go right" to ControlCommand.RIGHT,
        "circle right" to ControlCommand.RIGHT,

        // Stop commands
        "stop" to ControlCommand.STOP,
        "halt" to ControlCommand.STOP,
        "brake" to ControlCommand.STOP,
        "pause" to ControlCommand.STOP,
        "wait" to ControlCommand.STOP,

        // Horn commands
        "horn" to ControlCommand.HORN,
        "honk" to ControlCommand.HORN,
        "beep" to ControlCommand.HORN,

        // Light commands
        "light" to ControlCommand.LIGHT,
        "lights" to ControlCommand.LIGHT,
        "headlight" to ControlCommand.LIGHT,
        "lamp" to ControlCommand.LIGHT
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVoiceControlBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        preferencesManager = PreferencesManager(requireContext())
        vibrator = ContextCompat.getSystemService(requireContext(), Vibrator::class.java)

        setupVoiceRecognition()
        setupControls()
        checkMicrophonePermission()
        showSupportedCommands()
    }

    private fun setupVoiceRecognition() {
        if (SpeechRecognizer.isRecognitionAvailable(requireContext())) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(requireContext())
            speechRecognizer?.setRecognitionListener(this)

            binding.voiceStatus.text = "🎤 Voice recognition available"
            binding.voiceStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_green_dark))
        } else {
            binding.voiceStatus.text = "❌ Voice recognition not available"
            binding.voiceStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark))
            binding.btnStartListening.isEnabled = false
        }
    }

    private fun setupControls() {
        // Voice control button
        binding.btnStartListening.setOnClickListener {
            if (isListening) {
                stopListening()
            } else {
                startListening()
            }
        }

        // Manual control buttons
        binding.btnLeft.setOnClickListener {
            sendCommand(ControlCommand.LEFT)
            showRecognizedCommand("LEFT")
            provideFeedback()
        }

        binding.btnRight.setOnClickListener {
            sendCommand(ControlCommand.RIGHT)
            showRecognizedCommand("RIGHT")
            provideFeedback()
        }

        binding.btnHorn.setOnClickListener {
            (activity as? MainActivity)?.sendCommand(ControlCommand.HORN)
            showRecognizedCommand("HORN")
            provideFeedback()
        }

        binding.btnLight.setOnClickListener {
            (activity as? MainActivity)?.sendCommand(ControlCommand.LIGHT)
            showRecognizedCommand("LIGHT")
            provideFeedback()
        }

        binding.btnStop.setOnClickListener {
            (activity as? MainActivity)?.sendCommand(ControlCommand.STOP)
            stopCurrentCommand()
            showRecognizedCommand("STOP")
            provideFeedback()
        }

        // Toggle commands list
        binding.btnToggleCommands.setOnClickListener {
            toggleCommandsList()
        }

        // Update button visibility
        updateButtonVisibility()
    }

    private fun updateButtonVisibility() {
        val visibleButtons = preferencesManager.getVisibleButtons()
        binding.btnLeft.visibility = if (visibleButtons.contains("left")) View.VISIBLE else View.GONE
        binding.btnRight.visibility = if (visibleButtons.contains("right")) View.VISIBLE else View.GONE
        binding.btnHorn.visibility = if (visibleButtons.contains("horn")) View.VISIBLE else View.GONE
        binding.btnLight.visibility = if (visibleButtons.contains("light")) View.VISIBLE else View.GONE
        binding.btnStop.visibility = if (visibleButtons.contains("stop")) View.VISIBLE else View.GONE
    }

    private fun checkMicrophonePermission() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(requireActivity(),
                arrayOf(Manifest.permission.RECORD_AUDIO), 1002)
        }
    }

    private fun startListening() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            binding.recognitionResult.text = "❌ Microphone permission required"
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        speechRecognizer?.startListening(intent)
        isListening = true

        binding.btnStartListening.text = "🛑 Stop Listening"
        binding.listeningIndicator.visibility = View.VISIBLE
        binding.recognitionResult.text = "🎤 Listening for commands..."
    }

    private fun stopListening() {
        speechRecognizer?.stopListening()
        isListening = false

        binding.btnStartListening.text = "🎤 Start Listening"
        binding.listeningIndicator.visibility = View.GONE
        binding.recognitionResult.text = "Ready to listen"
    }

    private fun processVoiceCommand(text: String) {
        val lowerText = text.lowercase().trim()

        // Find matching command
        val matchedCommand = voiceCommands.entries.find { (key, _) ->
            lowerText.contains(key)
        }

        if (matchedCommand != null) {
            val command = matchedCommand.value
            sendCommand(command)
            showRecognizedCommand("\"$text\" → ${command.name}")
            provideFeedback()
        } else {
            binding.recognitionResult.text = "❓ Unknown command: \"$text\""

            // Show suggestion
            val suggestion = findClosestCommand(lowerText)
            if (suggestion != null) {
                binding.recognitionResult.append("\n💡 Did you mean: \"$suggestion\"?")
            }
        }
    }

    private fun findClosestCommand(input: String): String? {
        // Simple fuzzy matching - find commands that share words
        val inputWords = input.split(" ")
        return voiceCommands.keys.find { command ->
            val commandWords = command.split(" ")
            inputWords.any { word -> commandWords.any { cmdWord ->
                cmdWord.contains(word) || word.contains(cmdWord)
            }}
        }
    }

    private fun sendCommand(command: ControlCommand) {
        when (command) {
            ControlCommand.FORWARD, ControlCommand.BACKWARD,
            ControlCommand.LEFT, ControlCommand.RIGHT -> {
                currentCommand = command
                (activity as? MainActivity)?.startContinuousSending(command)

                // Auto-stop after 2 seconds for voice commands
                binding.root.postDelayed({
                    if (currentCommand == command) {
                        stopCurrentCommand()
                    }
                }, 2000)
            }
            ControlCommand.STOP -> {
                (activity as? MainActivity)?.sendCommand(ControlCommand.STOP)
                stopCurrentCommand()
            }
            ControlCommand.HORN, ControlCommand.LIGHT -> {
                (activity as? MainActivity)?.sendCommand(command)
            }
        }
    }

    private fun stopCurrentCommand() {
        currentCommand = null
        (activity as? MainActivity)?.stopContinuousSending()
    }

    private fun showRecognizedCommand(text: String) {
        binding.recognitionResult.text = "✅ Recognized: $text"
    }

    private fun showSupportedCommands() {
        val commandText = StringBuilder("🎯 SUPPORTED VOICE COMMANDS:\n\n")

        commandText.append("🏃 MOVEMENT:\n")
        commandText.append("• \"forward\", \"go forward\", \"ahead\", \"up\"\n")
        commandText.append("• \"backward\", \"back\", \"reverse\", \"down\"\n")
        commandText.append("• \"left\", \"turn left\", \"circle left\"\n")
        commandText.append("• \"right\", \"turn right\", \"circle right\"\n\n")

        commandText.append("🛑 CONTROL:\n")
        commandText.append("• \"stop\", \"halt\", \"brake\", \"pause\"\n\n")

        commandText.append("🔧 FUNCTIONS:\n")
        commandText.append("• \"horn\", \"honk\", \"beep\"\n")
        commandText.append("• \"light\", \"lights\", \"headlight\"")

        binding.supportedCommands.text = commandText.toString()
    }

    private fun toggleCommandsList() {
        val isVisible = binding.supportedCommands.visibility == View.VISIBLE

        if (isVisible) {
            binding.supportedCommands.visibility = View.GONE
            binding.btnToggleCommands.text = "📋 Show Commands"
        } else {
            binding.supportedCommands.visibility = View.VISIBLE
            binding.btnToggleCommands.text = "❌ Hide Commands"
        }
    }

    // RecognitionListener implementation
    override fun onReadyForSpeech(params: Bundle?) {
        binding.recognitionResult.text = "🎤 Ready - speak now!"
    }

    override fun onBeginningOfSpeech() {
        binding.recognitionResult.text = "🗣️ Listening..."
    }

    override fun onRmsChanged(rmsdB: Float) {
        // Could be used to show volume levels
    }

    override fun onBufferReceived(buffer: ByteArray?) {}

    override fun onEndOfSpeech() {
        binding.recognitionResult.text = "🔄 Processing..."
    }

    override fun onError(error: Int) {
        val errorMessage = when (error) {
            SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timeout"
            SpeechRecognizer.ERROR_NETWORK -> "Network error"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Missing microphone permission"
            else -> "Recognition error: $error"
        }

        binding.recognitionResult.text = "❌ $errorMessage"
        stopListening()
    }

    override fun onResults(results: Bundle?) {
        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        if (!matches.isNullOrEmpty()) {
            val recognizedText = matches[0]
            processVoiceCommand(recognizedText)
        }
        stopListening()
    }

    override fun onPartialResults(partialResults: Bundle?) {
        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        if (!matches.isNullOrEmpty()) {
            binding.recognitionResult.text = "🎤 \"${matches[0]}...\""
        }
    }

    override fun onEvent(eventType: Int, params: Bundle?) {}

    private fun provideFeedback() {
        if (preferencesManager.isVibrationEnabled()) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(100)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        stopListening()
        stopCurrentCommand()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        speechRecognizer?.destroy()
        stopCurrentCommand()
        _binding = null
    }
}