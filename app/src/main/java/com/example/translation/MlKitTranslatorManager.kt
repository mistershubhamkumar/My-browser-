package com.example.translation

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Real Google ML Kit On-Device Translation & Language Identification manager.
 * Zero paid API keys required — models download once and run fully offline thereafter.
 */
class MlKitTranslatorManager {
    private val modelManager = RemoteModelManager.getInstance()
    private val languageIdentifier = LanguageIdentification.getClient()
    private var activeTranslator: Translator? = null
    private var activePair: Pair<String, String>? = null

    suspend fun getDownloadedLanguageCodes(): Set<String> = suspendCancellableCoroutine { cont ->
        modelManager.getDownloadedModels(TranslateRemoteModel::class.java)
            .addOnSuccessListener { models ->
                val codes = models.map { it.language }.toSet()
                cont.resume(codes)
            }
            .addOnFailureListener {
                cont.resume(emptySet())
            }
    }

    suspend fun downloadModel(langCode: String, requireWifi: Boolean = false): Result<Unit> {
        return try {
            val mlCode = SupportedLanguages.fromCode(langCode).mlKitCode
            val model = TranslateRemoteModel.Builder(mlCode).build()
            val conditions = DownloadConditions.Builder().apply {
                if (requireWifi) requireWifi()
            }.build()
            suspendCancellableCoroutine<Unit> { cont ->
                modelManager.download(model, conditions)
                    .addOnSuccessListener { cont.resume(Unit) }
                    .addOnFailureListener { e -> cont.resumeWithException(e) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteModel(langCode: String): Result<Unit> {
        return try {
            val mlCode = SupportedLanguages.fromCode(langCode).mlKitCode
            val model = TranslateRemoteModel.Builder(mlCode).build()
            suspendCancellableCoroutine<Unit> { cont ->
                modelManager.deleteDownloadedModel(model)
                    .addOnSuccessListener { cont.resume(Unit) }
                    .addOnFailureListener { e -> cont.resumeWithException(e) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun ensureTranslatorReady(
        sourceCode: String,
        targetCode: String,
        requireWifiForDownload: Boolean = false
    ): Result<Unit> {
        return try {
            val src = SupportedLanguages.fromCode(sourceCode).mlKitCode
            val tgt = SupportedLanguages.fromCode(targetCode).mlKitCode
            if (activePair != Pair(src, tgt) || activeTranslator == null) {
                activeTranslator?.close()
                val options = TranslatorOptions.Builder()
                    .setSourceLanguage(src)
                    .setTargetLanguage(tgt)
                    .build()
                activeTranslator = Translation.getClient(options)
                activePair = Pair(src, tgt)
            }
            val translator = activeTranslator ?: return Result.failure(IllegalStateException("Translator unavailable"))
            val conditions = DownloadConditions.Builder().apply {
                if (requireWifiForDownload) requireWifi()
            }.build()
            suspendCancellableCoroutine<Unit> { cont ->
                translator.downloadModelIfNeeded(conditions)
                    .addOnSuccessListener { cont.resume(Unit) }
                    .addOnFailureListener { e -> cont.resumeWithException(e) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Translates text using ML Kit on-device translator and returns (translatedText, latencyMs).
     */
    suspend fun translateText(
        text: String,
        sourceCode: String,
        targetCode: String
    ): Result<Pair<String, Long>> {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return Result.success("" to 0L)
        if (sourceCode.equals(targetCode, ignoreCase = true)) {
            return Result.success(cleaned to 0L)
        }
        val ready = ensureTranslatorReady(sourceCode, targetCode)
        if (ready.isFailure) {
            return Result.failure(ready.exceptionOrNull() ?: IllegalStateException("Translation model download failed"))
        }
        val translator = activeTranslator ?: return Result.failure(IllegalStateException("Translator unavailable"))
        val start = System.currentTimeMillis()
        return try {
            val translated = suspendCancellableCoroutine<String> { cont ->
                translator.translate(cleaned)
                    .addOnSuccessListener { res -> cont.resume(res) }
                    .addOnFailureListener { e -> cont.resumeWithException(e) }
            }
            Result.success(translated to (System.currentTimeMillis() - start))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun detectLanguage(text: String): String? {
        val sample = text.trim().take(600)
        if (sample.length < 15) return null
        return suspendCancellableCoroutine { cont ->
            languageIdentifier.identifyLanguage(sample)
                .addOnSuccessListener { code ->
                    cont.resume(if (code == "und") null else code)
                }
                .addOnFailureListener {
                    cont.resume(null)
                }
        }
    }

    fun close() {
        activeTranslator?.close()
        activeTranslator = null
        activePair = null
        languageIdentifier.close()
    }
}
