package com.example.privacy

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Curated local tracker/analytics domain blocker applied inside WebViewClient.shouldInterceptRequest.
 */
object TrackingBlocker {
    private val blockedHosts = setOf(
        "doubleclick.net",
        "googleadservices.com",
        "googlesyndication.com",
        "googletagmanager.com",
        "google-analytics.com",
        "analytics.google.com",
        "facebook.net",
        "connect.facebook.net",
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
        "zedo.com"
    )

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
