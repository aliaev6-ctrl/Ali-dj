package com.example.core.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.core.localization.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SpeechRecognitionState(
    val isListening: Boolean = false,
    val isAvailable: Boolean = true,
    val partialText: String = "",
    val rmsNormalized: Float = 0f,
    val activeBcp47: String = "en-GB",
    val errorMessage: String? = null
)

class SpeechManager(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow(
        SpeechRecognitionState(isAvailable = SpeechRecognizer.isRecognitionAvailable(context))
    )
    val state: StateFlow<SpeechRecognitionState> = _state.asStateFlow()

    private var onFinalResultCallback: ((String) -> Unit)? = null
    private var onNoMatchCallback: (() -> Unit)? = null
    private var onErrorCallback: ((Int) -> Unit)? = null

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(
        language: AppLanguage,
        onFinalResult: (String) -> Unit,
        onNoMatch: () -> Unit,
        onError: (Int) -> Unit
    ) {
        val tag = if (language == AppLanguage.RUSSIAN) "ru-RU" else "en-GB"
        startListening(
            bcp47 = tag,
            onFinalResult = onFinalResult,
            onNoMatch = onNoMatch,
            onError = onError
        )
    }

    fun startListening(
        bcp47: String,
        onFinalResult: (String) -> Unit,
        onNoMatch: () -> Unit,
        onError: (Int) -> Unit
    ) {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _state.value = SpeechRecognitionState(isAvailable = false, activeBcp47 = bcp47)
                onError(SpeechRecognizer.ERROR_CLIENT)
                return@post
            }

            onFinalResultCallback = onFinalResult
            onNoMatchCallback = onNoMatch
            onErrorCallback = onError

            try {
                destroyInternal()
                val instance = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
                recognizer = instance
                instance.setRecognitionListener(createListener())

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, bcp47)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, bcp47)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    // Responsive natural conversation pause detection
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1100L)
                }

                _state.value = SpeechRecognitionState(
                    isListening = true,
                    isAvailable = true,
                    partialText = "",
                    rmsNormalized = 0.08f,
                    activeBcp47 = bcp47
                )
                instance.startListening(intent)
            } catch (_: Exception) {
                _state.value = SpeechRecognitionState(
                    isListening = false,
                    isAvailable = false,
                    activeBcp47 = bcp47
                )
                onError(SpeechRecognizer.ERROR_CLIENT)
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                recognizer?.stopListening()
            } catch (_: Exception) {
                // Safe ignore if recognizer already released
            }
            _state.value = _state.value.copy(isListening = false, rmsNormalized = 0f)
        }
    }

    fun cancel() {
        mainHandler.post {
            try {
                recognizer?.cancel()
            } catch (_: Exception) {
            }
            _state.value = _state.value.copy(
                isListening = false,
                partialText = "",
                rmsNormalized = 0f
            )
        }
    }

    fun destroy() {
        mainHandler.post { destroyInternal() }
    }

    private fun destroyInternal() {
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }

    private fun createListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = _state.value.copy(isListening = true, errorMessage = null)
        }

        override fun onBeginningOfSpeech() {
            _state.value = _state.value.copy(isListening = true, rmsNormalized = 0.25f)
        }

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
            _state.value = _state.value.copy(rmsNormalized = normalized)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _state.value = _state.value.copy(isListening = false, rmsNormalized = 0f)
        }

        override fun onError(error: Int) {
            _state.value = _state.value.copy(
                isListening = false,
                partialText = "",
                rmsNormalized = 0f
            )
            if (error == SpeechRecognizer.ERROR_NO_MATCH ||
                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
            ) {
                onNoMatchCallback?.invoke()
            } else {
                onErrorCallback?.invoke(error)
            }
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull()?.trim().orEmpty()
            _state.value = _state.value.copy(
                isListening = false,
                partialText = "",
                rmsNormalized = 0f
            )
            if (text.isNotBlank()) {
                onFinalResultCallback?.invoke(text)
            } else {
                onNoMatchCallback?.invoke()
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull()?.trim().orEmpty()
            if (text.isNotEmpty()) {
                _state.value = _state.value.copy(partialText = text)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
