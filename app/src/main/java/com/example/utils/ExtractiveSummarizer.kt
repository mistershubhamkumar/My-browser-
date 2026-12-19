package com.example.utils

import java.util.Locale

data class SummaryResult(
    val headlineSentences: List<String>,
    val keyTerms: List<String>,
    val wordCount: Int,
    val estimatedReadMinutes: Int
)

/**
 * Pure on-device extractive summarizer using term-frequency sentence scoring.
 * Requires zero API keys or network calls.
 */
object ExtractiveSummarizer {
    private val stopWords = setOf(
        "the", "and", "for", "that", "this", "with", "are", "from", "was", "were", "have",
        "has", "had", "not", "but", "what", "all", "can", "when", "your", "more", "will",
        "about", "which", "their", "there", "been", "one", "would", "could", "should",
        "into", "than", "then", "also", "some", "other", "such", "only", "very", "just",
        "like", "over", "after", "most", "make", "made", "its", "they", "them", "you",
        "our", "who", "how", "where", "why", "while", "being", "through", "during", "each"
    )

    fun summarize(rawText: String, maxSentences: Int = 4): SummaryResult {
        val cleaned = rawText
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isEmpty()) {
            return SummaryResult(emptyList(), emptyList(), 0, 0)
        }
        val words = cleaned.split(" ").filter { it.isNotBlank() }
        val wordCount = words.size
        val readMinutes = (wordCount / 200).coerceAtLeast(1)

        val freq = mutableMapOf<String, Int>()
        for (word in words) {
            val norm = word.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
            if (norm.length >= 4 && norm !in stopWords) {
                freq[norm] = (freq[norm] ?: 0) + 1
            }
        }

        val keyTerms = freq.entries
            .sortedByDescending { it.value }
            .take(6)
            .map { it.key.replaceFirstChar { ch -> ch.uppercaseChar() } }

        val sentences = cleaned
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.length in 35..320 }

        if (sentences.isEmpty()) {
            return SummaryResult(
                headlineSentences = listOf(cleaned.take(260)),
                keyTerms = keyTerms,
                wordCount = wordCount,
                estimatedReadMinutes = readMinutes
            )
        }

        val scored = sentences.mapIndexed { idx, s ->
            val tokens = s.lowercase(Locale.US)
                .split(Regex("[^a-z0-9]+"))
                .filter { it.length >= 4 && it !in stopWords }
            val tfScore = tokens.sumOf { freq[it] ?: 0 }.toDouble() / (tokens.size.coerceAtLeast(4))
            val positionBoost = if (idx < 3) 1.25 else 1.0
            Triple(idx, s, tfScore * positionBoost)
        }

        val topSentences = scored
            .sortedByDescending { it.third }
            .take(maxSentences)
            .sortedBy { it.first }
            .map { it.second }

        return SummaryResult(
            headlineSentences = topSentences,
            keyTerms = keyTerms,
            wordCount = wordCount,
            estimatedReadMinutes = readMinutes
        )
    }

    fun explainTextOffline(selection: String): String {
        val trimmed = selection.trim()
        val summary = summarize(trimmed, maxSentences = 2)
        val typeHint = when {
            trimmed.startsWith("http", ignoreCase = true) -> "Web link / URL"
            trimmed.contains("@") && trimmed.contains(".") -> "Email address"
            trimmed.split(Regex("\\s+")).size <= 3 -> "Short phrase / keyword"
            else -> "Selected passage (${summary.wordCount} words)"
        }
        val keyPart = if (summary.keyTerms.isNotEmpty()) {
            "Key concepts: ${summary.keyTerms.joinToString(", ")}."
        } else ""
        val corePart = if (summary.headlineSentences.isNotEmpty()) {
            summary.headlineSentences.joinToString(" ")
        } else trimmed
        return "$typeHint. $corePart $keyPart".trim()
    }
}
