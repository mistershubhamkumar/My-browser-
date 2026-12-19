package com.example.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

/**
 * Real Android SpeechRecognizer wrapper preferring on-device recognition on Android 12+.
 * Used for both Voice Search and continuous live subtitle/dubbing listening.
 */
class SpeechRecognitionManager(private val context: Context) {
    private var recognizer: SpeechRecognizer? = null
    private var isContinuous = false
    private var currentLocaleTag = "en-US"
    private var onPartialCallback: ((String) -> Unit)? = null
    private var onFinalCallback: ((String) -> Unit)? = null
    private var onErrorCallback: ((String) -> Unit)? = null
    private var onListeningChanged: ((Boolean) -> Unit)? = null

    val isRecognitionAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(context)

    val isOnDeviceAvailable: Boolean
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        } else {
            false
        }

    fun startListening(
        localeTag: String = "en-US",
        continuous: Boolean = false,
        onPartial: (String) -> Unit = {},
        onFinal: (String) -> Unit,
        onError: (String) -> Unit = {},
        onListening: (Boolean) -> Unit = {}
    ) {
        if (!isRecognitionAvailable) {
            onError("Speech recognition service is unavailable on this device. Use Video Captions mode instead.")
            return
        }
        currentLocaleTag = localeTag
        isContinuous = continuous
        onPartialCallback = onPartial
        onFinalCallback = onFinal
        onErrorCallback = onError
        onListeningChanged = onListening

        ensureRecognizer()
        launchIntent()
    }

    private fun ensureRecognizer() {
        if (recognizer != null) return
        recognizer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isOnDeviceAvailable) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        } else {
            SpeechRecognizer.createSpeechRecognizer(context)
        }
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                onListeningChanged?.invoke(true)
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                if (!isContinuous) onListeningChanged?.invoke(false)
            }

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error"
                    SpeechRecognizer.ERROR_CLIENT -> "Speech recognizer stopped"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network needed for speech recognition"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer busy"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out"
                    else -> "Speech recognition error ($error)"
                }
                if (isContinuous && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                    launchIntent()
                } else {
                    onListeningChanged?.invoke(false)
                    onErrorCallback?.invoke(msg)
                }
            }

            override fun onResults(results: Bundle?) {
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (text.isNotEmpty()) {
                    onFinalCallback?.invoke(text)
                }
                if (isContinuous) {
                    launchIntent()
                } else {
                    onListeningChanged?.invoke(false)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (text.isNotEmpty()) {
                    onPartialCallback?.invoke(text)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun launchIntent() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLocaleTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            if (isOnDeviceAvailable) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
        try {
            recognizer?.startListening(intent)
        } catch (_: Exception) {
            onListeningChanged?.invoke(false)
            onErrorCallback?.invoke("Could not start speech recognizer")
        }
    }

    fun localeTagForCode(langCode: String): String {
        return when (langCode.lowercase(Locale.US)) {
            "hi" -> "hi-IN"
            "en" -> "en-US"
            "es" -> "es-ES"
            "fr" -> "fr-FR"
            "de" -> "de-DE"
            "ja" -> "ja-JP"
            "ko" -> "ko-KR"
            "ar" -> "ar-SA"
            "ru" -> "ru-RU"
            "pt" -> "pt-BR"
            "zh" -> "zh-CN"
            "bn" -> "bn-IN"
            "ta" -> "ta-IN"
            "te" -> "te-IN"
            "mr" -> "mr-IN"
            "gu" -> "gu-IN"
            "ur" -> "ur-IN"
            else -> langCode
        }
    }

    fun stop() {
        isContinuous = false
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
        onListeningChanged?.invoke(false)
    }

    fun destroy() {
        isContinuous = false
        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }
}
