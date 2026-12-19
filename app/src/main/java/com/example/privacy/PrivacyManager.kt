package com.example.privacy

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Curated local tracker/analytics domain blocker applied inside WebViewClient.shouldInterceptRequest.
 * Skips video/streaming/player endpoints so HTML5 video playback never stalls on a poster image.
 */
object TrackingBlocker {
    private val blockedHosts = setOf(
        "scorecardresearch.com",
        "quantserve.com",
        "taboola.com",
        "outbrain.com",
        "criteo.com",
        "adnxs.com",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "hotjar.com",
        "mixpanel.com",
        "segment.io",
        "amplitude.com",
        "ads-twitter.com",
        "analytics.tiktok.com",
        "chartbeat.com",
        "zedo.com",
        "facebook.net",
        "connect.facebook.net"
    )

    fun isVideoCriticalUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains(".m3u8") ||
            lower.contains(".mpd") ||
            lower.contains(".mp4") ||
            lower.contains(".webm") ||
            lower.contains("googlevideo.com") ||
            lower.contains("ytimg.com") ||
            lower.contains("vimeocdn.com") ||
            lower.contains("player.")
    }

    fun isTrackerUrl(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val lower = host.lowercase()
        return blockedHosts.any { tracker -> lower == tracker || lower.endsWith(".$tracker") }
    }
}

object PrivacyManager {
    suspend fun clearCookies() = withContext(Dispatchers.Main) {
        val cm = CookieManager.getInstance()
        cm.removeAllCookies(null)
        cm.flush()
    }

    suspend fun clearWebStorage() = withContext(Dispatchers.Main) {
        WebStorage.getInstance().deleteAllData()
    }

    suspend fun clearCache(context: Context, webViews: Collection<WebView>) = withContext(Dispatchers.Main) {
        webViews.forEach { it.clearCache(true) }
        try {
            WebView(context).apply {
                clearCache(true)
                clearFormData()
                clearHistory()
                destroy()
            }
        } catch (_: Exception) {
        }
    }
}
