package com.example.utils

import android.net.Uri
import android.util.Patterns
import com.example.settings.SearchEngine
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object UrlUtils {
    fun resolveInputToUrl(rawInput: String, engine: SearchEngine): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("http://", true) ||
            trimmed.startsWith("https://", true) ||
            trimmed.startsWith("about:", true) ||
            trimmed.startsWith("file://", true)
        ) {
            return trimmed
        }
        val looksLikeDomain = !trimmed.contains(" ") && (
            trimmed.contains(".") ||
                trimmed.equals("localhost", true) ||
                trimmed.startsWith("localhost:", true) ||
                Patterns.WEB_URL.matcher(trimmed).matches()
            )
        return if (looksLikeDomain) {
            "https://$trimmed"
        } else {
            val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
            engine.searchTemplate.format(encoded)
        }
    }

    fun extractDomain(url: String): String {
        return try {
            val uri = Uri.parse(url)
            (uri.host ?: url).removePrefix("www.")
        } catch (_: Exception) {
            url
        }
    }

    fun extractOrigin(url: String): String {
        return try {
            val uri = Uri.parse(url)
            val scheme = uri.scheme ?: "https"
            val host = uri.host ?: return url
            "$scheme://$host"
        } catch (_: Exception) {
            url
        }
    }

    fun isSecureUrl(url: String): Boolean = url.startsWith("https://", ignoreCase = true)

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "Unknown size"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    fun dateBucket(timestamp: Long): String {
        val now = Calendar.getInstance()
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val sameYear = now.get(Calendar.YEAR) == cal.get(Calendar.YEAR)
        val dayDiff = now.get(Calendar.DAY_OF_YEAR) - cal.get(Calendar.DAY_OF_YEAR)
        return when {
            sameYear && dayDiff == 0 -> "Today"
            sameYear && dayDiff == 1 -> "Yesterday"
            else -> SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(timestamp))
        }
    }

    fun formatTime(timestamp: Long): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))

    fun greetingForCurrentTime(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..21 -> "Good Evening"
            else -> "Late Night Browsing"
        }
    }
}
