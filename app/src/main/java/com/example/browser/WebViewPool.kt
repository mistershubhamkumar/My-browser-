package com.example.browser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.util.LruCache
import android.view.ViewGroup
import android.webkit.WebView
import com.example.settings.BrowserPreferences

/**
 * Memory-aware WebView pool keeping active and recent tabs alive while saving/restoring
 * WebView state bundles for evicted background tabs.
 */
class WebViewPool(
    private val maxLiveWebViews: Int = 6
) {
    private val liveViews = LinkedHashMap<String, WebView>(maxLiveWebViews, 0.75f, true)
    private val savedBundles = LruCache<String, Bundle>(24)

    fun getOrCreate(
        context: Context,
        tabId: String,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        initialUrl: String?,
        prefsProvider: () -> BrowserPreferences,
        callbacks: BrowserCallbacks
    ): WebView {
        liveViews[tabId]?.let { existing ->
            (existing.parent as? ViewGroup)?.removeView(existing)
            return existing
        }

        // Evict oldest background tab if pool exceeds memory budget
        if (liveViews.size >= maxLiveWebViews) {
            val oldestEntry = liveViews.entries.firstOrNull { it.key != tabId }
            if (oldestEntry != null) {
                val bundle = Bundle()
                oldestEntry.value.saveState(bundle)
                savedBundles.put(oldestEntry.key, bundle)
                (oldestEntry.value.parent as? ViewGroup)?.removeView(oldestEntry.value)
                oldestEntry.value.destroy()
                liveViews.remove(oldestEntry.key)
            }
        }

        val webView = BrowserEngine.createWebView(
            context = context,
            tabId = tabId,
            isIncognito = isIncognito,
            isDesktopMode = isDesktopMode,
            prefsProvider = prefsProvider,
            callbacks = callbacks
        )

        val saved = savedBundles.remove(tabId)
        if (saved != null) {
            webView.restoreState(saved)
        } else if (!initialUrl.isNullOrBlank() && initialUrl != "about:home") {
            webView.loadUrl(initialUrl)
        }

        liveViews[tabId] = webView
        return webView
    }

    fun get(tabId: String): WebView? = liveViews[tabId]

    fun allLive(): Collection<WebView> = liveViews.values

    fun captureThumbnail(tabId: String, targetWidth: Int = 360, targetHeight: Int = 480): Bitmap? {
        val wv = liveViews[tabId] ?: return null
        if (wv.width <= 0 || wv.height <= 0) return null
        return try {
            val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.RGB_565)
            val canvas = Canvas(bmp)
            val scale = targetWidth.toFloat() / wv.width.toFloat()
            canvas.scale(scale, scale)
            wv.draw(canvas)
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    fun destroyTab(tabId: String) {
        savedBundles.remove(tabId)
        val wv = liveViews.remove(tabId) ?: return
        (wv.parent as? ViewGroup)?.removeView(wv)
        wv.stopLoading()
        wv.destroy()
    }

    fun destroyAll() {
        liveViews.values.forEach { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.destroy()
        }
        liveViews.clear()
        savedBundles.evictAll()
    }

    fun onPause() {
        liveViews.values.forEach { it.onPause() }
    }

    fun onResume() {
        liveViews.values.forEach { it.onResume() }
    }
}
