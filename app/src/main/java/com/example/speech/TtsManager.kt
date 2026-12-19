package com.example.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class TtsVoiceInfo(
    val name: String,
    val displayLabel: String,
    val localeTag: String,
    val isFemaleHint: Boolean,
    val isOffline: Boolean
)

/**
 * Real Android TextToSpeech wrapper supporting Hindi (hi-IN) female voice discovery,
 * speed presets (0.75x - 1.5x), queue flushing, and speaking status updates.
 */
class TtsManager(context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var allVoices: List<Voice> = emptyList()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<TtsVoiceInfo>>(emptyList())
    val availableVoices: StateFlow<List<TtsVoiceInfo>> = _availableVoices.asStateFlow()

    private val _selectedVoiceName = MutableStateFlow("")
    val selectedVoiceName: StateFlow<String> = _selectedVoiceName.asStateFlow()

    private val _ttsReadyState = MutableStateFlow(false)
    val ttsReadyState: StateFlow<Boolean> = _ttsReadyState.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = (status == TextToSpeech.SUCCESS)
            _ttsReadyState.value = isReady
            if (isReady) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }
                })
                refreshVoicesForLanguage("hi")
            }
        }
    }

    fun refreshVoicesForLanguage(langCode: String, preferredVoiceName: String = "") {
        if (!isReady) return
        val voices = try {
            tts?.voices?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        allVoices = voices

        val matching = voices.filter { v ->
            v.locale.language.equals(langCode, ignoreCase = true)
        }.sortedWith(
            compareByDescending<Voice> { looksFemale(it) }
                .thenBy { it.isNetworkConnectionRequired }
                .thenBy { it.name }
        )

        val mapped = matching.map { v ->
            val female = looksFemale(v)
            val gender = if (female) "Female" else "Voice"
            val offlineLabel = if (!v.isNetworkConnectionRequired) "Offline" else "Network"
            val niceName = v.name.substringAfterLast("-").uppercase(Locale.US)
            TtsVoiceInfo(
                name = v.name,
                displayLabel = "${v.locale.displayLanguage} $gender • $niceName ($offlineLabel)",
                localeTag = v.locale.toLanguageTag(),
                isFemaleHint = female,
                isOffline = !v.isNetworkConnectionRequired
            )
        }
        _availableVoices.value = mapped

        val targetVoice = when {
            preferredVoiceName.isNotBlank() -> matching.firstOrNull { it.name == preferredVoiceName }
            else -> matching.firstOrNull { looksFemale(it) && !it.isNetworkConnectionRequired }
                ?: matching.firstOrNull { looksFemale(it) }
                ?: matching.firstOrNull()
        }

        if (targetVoice != null) {
            try {
                tts?.voice = targetVoice
                _selectedVoiceName.value = targetVoice.name
            } catch (_: Exception) {
            }
        } else {
            try {
                val locale = if (langCode.equals("hi", true)) Locale("hi", "IN") else Locale.forLanguageTag(langCode)
                tts?.language = locale
            } catch (_: Exception) {
            }
        }
    }

    fun selectVoice(voiceName: String) {
        if (!isReady) return
        val match = allVoices.firstOrNull { it.name == voiceName } ?: return
        try {
            tts?.voice = match
            _selectedVoiceName.value = match.name
        } catch (_: Exception) {
        }
    }

    fun speak(
        text: String,
        langCode: String = "hi",
        speechRate: Float = 1.0f,
        flush: Boolean = false
    ) {
        if (!isReady || text.isBlank()) return
        try {
            val currentLang = tts?.voice?.locale?.language
            if (currentLang == null || !currentLang.equals(langCode, ignoreCase = true)) {
                refreshVoicesForLanguage(langCode, _selectedVoiceName.value)
            }
            tts?.setSpeechRate(speechRate.coerceIn(0.6f, 2.0f))
            val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(text.take(800), mode, null, UUID.randomUUID().toString())
        } catch (_: Exception) {
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }

    private fun looksFemale(voice: Voice): Boolean {
        val lower = voice.name.lowercase(Locale.US)
        val features = voice.features?.joinToString(",")?.lowercase(Locale.US).orEmpty()
        return lower.contains("female") ||
            lower.contains("hia") ||
            lower.contains("hie") ||
            lower.contains("swara") ||
            lower.contains("neerja") ||
            lower.contains("kalpana") ||
            lower.contains("wavenet-a") ||
            lower.contains("wavenet-d") ||
            features.contains("female")
    }
}
