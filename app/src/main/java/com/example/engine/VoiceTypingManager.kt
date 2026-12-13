package com.example.engine

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.model.VoiceMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VoiceTypingState(
    val isListening: Boolean = false,
    val partialText: String = "",
    val errorText: String? = null,
    val hostVoiceSupported: Boolean = false,
    val hostVoiceStatusLabel: String = "Not Supported"
)

class VoiceTypingManager(
    private val context: Context,
    private val onFinalText: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null

    private val hostSupported: Boolean = checkHostVoiceCompatibility()

    private val _state = MutableStateFlow(
        VoiceTypingState(
            hostVoiceSupported = hostSupported,
            hostVoiceStatusLabel = if (hostSupported) {
                "Supported (Android 10+ Audio)"
            } else {
                "Not Supported"
            }
        )
    )
    val state: StateFlow<VoiceTypingState> = _state.asStateFlow()

    private fun checkHostVoiceCompatibility(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val hasMic = appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
        val hasSpeech = SpeechRecognizer.isRecognitionAvailable(appContext)
        // Host room internal audio capture is restricted by many OEMs and Android 10+ game apps
        // unless AudioPlaybackCapture + MediaProjection are supported and permitted by the target app.
        return hasMic && hasSpeech && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    }

    fun startListening(mode: VoiceMode) {
        if (mode == VoiceMode.HOST_VOICE && !hostSupported) {
            _state.value = _state.value.copy(
                isListening = false,
                errorText = "Host Voice Mode: Not Supported on this device"
            )
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.value = _state.value.copy(
                isListening = false,
                errorText = "Speech recognition service not available on this device"
            )
            return
        }

        stopListening()
        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = _state.value.copy(isListening = true, errorText = null, partialText = "")
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                _state.value = _state.value.copy(isListening = false)
            }

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                    SpeechRecognizer.ERROR_NETWORK -> "Network required for voice recognition"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized, try again"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out"
                    else -> "Voice recognition unavailable ($error)"
                }
                _state.value = _state.value.copy(isListening = false, errorText = msg)
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val top = matches?.firstOrNull()?.trim().orEmpty()
                _state.value = _state.value.copy(isListening = false, partialText = top)
                if (top.isNotEmpty()) {
                    onFinalText(top)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                if (partial.isNotEmpty()) {
                    _state.value = _state.value.copy(partialText = partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        recognizer.startListening(intent)
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
            _state.value = _state.value.copy(isListening = false)
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorText = null)
    }
}
