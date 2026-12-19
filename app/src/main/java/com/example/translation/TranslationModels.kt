package com.example.translation

import com.google.mlkit.nl.translate.TranslateLanguage

enum class TranslationMode(val label: String, val description: String) {
    ORIGINAL("Original", "Original audio, no subtitles"),
    SUBTITLES("Subtitles", "Keep audio + live translated captions"),
    DUBBING("Dubbing", "Translated Hindi voice narration")
}

enum class CaptureSource(val label: String, val detail: String) {
    AUTO_CAPTIONS("Video Captions / TextTracks", "Reads HTML5 tracks & accessible subtitles directly from the page"),
    MICROPHONE("Speech Recognition (Mic)", "Listens via Android SpeechRecognizer (on-device when available)")
}

enum class TranslatorStatus {
    IDLE,
    PREPARING_MODEL,
    ACTIVE,
    PAUSED,
    ERROR
}

data class LanguageOption(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val mlKitCode: String
)

object SupportedLanguages {
    val all: List<LanguageOption> = listOf(
        LanguageOption("hi", "Hindi", "हिन्दी", TranslateLanguage.HINDI),
        LanguageOption("en", "English", "English", TranslateLanguage.ENGLISH),
        LanguageOption("es", "Spanish", "Español", TranslateLanguage.SPANISH),
        LanguageOption("fr", "French", "Français", TranslateLanguage.FRENCH),
        LanguageOption("de", "German", "Deutsch", TranslateLanguage.GERMAN),
        LanguageOption("ja", "Japanese", "日本語", TranslateLanguage.JAPANESE),
        LanguageOption("ko", "Korean", "한국어", TranslateLanguage.KOREAN),
        LanguageOption("ar", "Arabic", "العربية", TranslateLanguage.ARABIC),
        LanguageOption("ru", "Russian", "Русский", TranslateLanguage.RUSSIAN),
        LanguageOption("pt", "Portuguese", "Português", TranslateLanguage.PORTUGUESE),
        LanguageOption("zh", "Chinese", "中文", TranslateLanguage.CHINESE),
        LanguageOption("bn", "Bengali", "বাংলা", TranslateLanguage.BENGALI),
        LanguageOption("ta", "Tamil", "தமிழ்", TranslateLanguage.TAMIL),
        LanguageOption("te", "Telugu", "తెలుగు", TranslateLanguage.TELUGU),
        LanguageOption("mr", "Marathi", "मराठी", TranslateLanguage.MARATHI),
        LanguageOption("gu", "Gujarati", "ગુજરાતી", TranslateLanguage.GUJARATI),
        LanguageOption("ur", "Urdu", "اردو", TranslateLanguage.URDU)
    )

    fun fromCode(code: String): LanguageOption =
        all.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: all.first()

    fun labelForCode(code: String): String =
        all.firstOrNull { it.code.equals(code, ignoreCase = true) }?.displayName ?: code.uppercase()
}

data class TranslationUiState(
    val mode: TranslationMode = TranslationMode.ORIGINAL,
    val captureSource: CaptureSource = CaptureSource.AUTO_CAPTIONS,
    val status: TranslatorStatus = TranslatorStatus.IDLE,
    val sourceLangCode: String = "en",
    val targetLangCode: String = "hi",
    val currentSourceText: String = "",
    val currentTranslatedText: String = "",
    val lastLatencyMs: Long = 0L,
    val statusMessage: String = "Ready for on-device translation",
    val isPanelVisible: Boolean = false,
    val downloadedModelCodes: Set<String> = emptySet(),
    val downloadingModelCodes: Set<String> = emptySet(),
    val audioCaptureNoteVisible: Boolean = false
)
