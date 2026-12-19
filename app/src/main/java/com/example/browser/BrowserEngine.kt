package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Message
import android.view.View
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.privacy.TrackingBlocker
import com.example.settings.BrowserPreferences
import java.io.ByteArrayInputStream

data class SslWarningState(
    val url: String,
    val primaryError: Int,
    val handler: SslErrorHandler
)

interface BrowserCallbacks {
    fun onPageStarted(tabId: String, url: String)
    fun onPageFinished(tabId: String, url: String, title: String)
    fun onProgressChanged(tabId: String, progress: Int)
    fun onReceivedTitle(tabId: String, title: String)
    fun onHistoryRecord(title: String, url: String)
    fun onTrackerBlocked(tabId: String)
    fun onPageError(tabId: String, description: String)
    fun onSslError(tabId: String, warning: SslWarningState)
    fun onDownloadRequested(url: String, userAgent: String, contentDisposition: String, mimeType: String, contentLength: Long)
    fun onOpenNewTabRequested(url: String, isIncognito: Boolean)
    fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback)
    fun onHideCustomView()
    fun onGeolocationRequest(origin: String, callback: GeolocationPermissions.Callback)
    fun onPermissionRequest(request: PermissionRequest)
    fun onFileChooser(filePathCallback: ValueCallback<Array<Uri>>, params: WebChromeClient.FileChooserParams): Boolean
    fun onExternalIntent(intent: Intent)
}

object BrowserEngine {
    const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private fun buildMobileChromeUa(context: Context): String {
        val raw = WebSettings.getDefaultUserAgent(context)
        // Strip "; wv" and "Version/x.x " so HTML5 video platforms enable inline playback
        return raw
            .replace("; wv", "")
            .replace(Regex("Version/\\d+\\.\\d+\\s+"), "")
            .trim()
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun applySettings(
        webView: WebView,
        prefs: BrowserPreferences,
        isDesktopMode: Boolean,
        isIncognito: Boolean
    ) {
        val mobileUa = buildMobileChromeUa(webView.context)
        webView.settings.apply {
            javaScriptEnabled = prefs.javaScriptEnabled
            javaScriptCanOpenWindowsAutomatically = !prefs.blockPopups
            // Keep false so in-page video play clicks & player modals aren't swallowed
            setSupportMultipleWindows(false)
            // Keep DOM storage enabled so HTML5 video players (YouTube/Vimeo/HLS) can initialize properly
            domStorageEnabled = true
            databaseEnabled = !isIncognito
            loadsImagesAutomatically = true
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            textZoom = prefs.textZoomPercent.coerceIn(75, 160)
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            cacheMode = if (isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
            userAgentString = if (isDesktopMode) DESKTOP_USER_AGENT else mobileUa
            allowFileAccess = false
            allowContentAccess = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = prefs.safeBrowsing
            }
        }
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, !isIncognito && prefs.thirdPartyCookies)
    }

    fun createWebView(
        context: Context,
        tabId: String,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        prefsProvider: () -> BrowserPreferences,
        callbacks: BrowserCallbacks
    ): WebView {
        return WebView(context).apply {
            // Use an opaque background so Chromium's hardware video surface renders real moving frames
            setBackgroundColor(Color.parseColor("#0B0F1A"))
            isVerticalScrollBarEnabled = true
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            applySettings(this, prefsProvider(), isDesktopMode, isIncognito)

            setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
                callbacks.onDownloadRequested(url, userAgent, contentDisposition, mimeType, contentLength)
            }

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val prefs = prefsProvider()
                    if (prefs.trackingProtection && request != null && !request.isForMainFrame) {
                        val url = request.url?.toString().orEmpty()
                        val host = request.url?.host
                        if (!TrackingBlocker.isVideoCriticalUrl(url) && TrackingBlocker.isTrackerUrl(host)) {
                            callbacks.onTrackerBlocked(tabId)
                            return WebResourceResponse(
                                "text/plain",
                                "UTF-8",
                                204,
                                "No Content",
                                mapOf(
                                    "Access-Control-Allow-Origin" to "*",
                                    "Cache-Control" to "no-store"
                                ),
                                ByteArrayInputStream(ByteArray(0))
                            )
                        }
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme?.lowercase() ?: return false
                    if (scheme == "http" || scheme == "https" || scheme == "about" || scheme == "data" || scheme == "blob") {
                        return false
                    }
                    return try {
                        val intent = if (scheme == "intent") {
                            Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
                        } else {
                            Intent(Intent.ACTION_VIEW, uri)
                        }
                        intent.addCategory(Intent.CATEGORY_BROWSABLE)
                        intent.component = null
                        callbacks.onExternalIntent(intent)
                        true
                    } catch (_: Exception) {
                        true
                    }
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    callbacks.onPageStarted(tabId, url.orEmpty())
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    val safeUrl = url.orEmpty()
                    val safeTitle = view?.title.orEmpty()
                    callbacks.onPageFinished(tabId, safeUrl, safeTitle)
                    // Ensure HTML5 videos play inline properly without being forced to poster/fullscreen
                    view?.evaluateJavascript(
                        "(function(){document.querySelectorAll('video').forEach(function(v){v.setAttribute('playsinline','');v.setAttribute('webkit-playsinline','');});})();",
                        null
                    )
                    if (!isIncognito && safeUrl.startsWith("http")) {
                        callbacks.onHistoryRecord(safeTitle, safeUrl)
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                        val msg = error?.description?.toString() ?: "Unable to load webpage"
                        callbacks.onPageError(tabId, msg)
                    }
                }

                @SuppressLint("WebViewClientOnReceivedSslError")
                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?
                ) {
                    // NEVER silently bypass SSL errors. Cancel by default and warn the user.
                    if (handler != null) {
                        handler.cancel()
                        callbacks.onSslError(
                            tabId,
                            SslWarningState(
                                url = error?.url ?: view?.url.orEmpty(),
                                primaryError = error?.primaryError ?: SslError.SSL_INVALID,
                                handler = handler
                            )
                        )
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun getDefaultVideoPoster(): Bitmap {
                    // Return clean minimal bitmap so Android doesn't freeze a generic grey poster over video
                    return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
                }

                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    super.onProgressChanged(view, newProgress)
                    callbacks.onProgressChanged(tabId, newProgress)
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    super.onReceivedTitle(view, title)
                    if (!title.isNullOrBlank()) {
                        callbacks.onReceivedTitle(tabId, title)
                    }
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?
                ): Boolean {
                    val prefs = prefsProvider()
                    if (prefs.blockPopups && !isUserGesture) {
                        return false
                    }
                    val hitTest = view?.hitTestResult
                    val extra = hitTest?.extra
                    if (!extra.isNullOrBlank() && extra.startsWith("http")) {
                        callbacks.onOpenNewTabRequested(extra, isIncognito)
                        return true
                    }
                    return false
                }

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view != null && callback != null) {
                        callbacks.onShowCustomView(view, callback)
                    }
                }

                override fun onHideCustomView() {
                    callbacks.onHideCustomView()
                }

                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?
                ) {
                    if (origin != null && callback != null) {
                        callbacks.onGeolocationRequest(origin, callback)
                    }
                }

                override fun onPermissionRequest(request: PermissionRequest?) {
                    if (request != null) {
                        callbacks.onPermissionRequest(request)
                    }
                }

                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    return if (filePathCallback != null && fileChooserParams != null) {
                        callbacks.onFileChooser(filePathCallback, fileChooserParams)
                    } else {
                        false
                    }
                }
            }
        }
    }
}
