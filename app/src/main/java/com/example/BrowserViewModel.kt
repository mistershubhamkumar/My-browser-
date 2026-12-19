package com.example

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Environment
import android.view.View
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.browser.BrowserCallbacks
import com.example.browser.BrowserEngine
import com.example.browser.PageInspector
import com.example.browser.SslWarningState
import com.example.browser.WebViewPool
import com.example.database.BookmarkEntity
import com.example.database.BrowserRepository
import com.example.database.DownloadEntity
import com.example.database.HistoryEntity
import com.example.database.ShubhamBrowserDatabase
import com.example.database.SitePermissionEntity
import com.example.database.SubtitleLogEntity
import com.example.database.TabEntity
import com.example.downloads.DownloadServiceManager
import com.example.privacy.PrivacyManager
import com.example.settings.BrowserPreferences
import com.example.settings.SearchEngine
import com.example.settings.SettingsDataStore
import com.example.speech.SpeechRecognitionManager
import com.example.speech.TtsManager
import com.example.speech.TtsVoiceInfo
import com.example.tabs.BrowserTab
import com.example.tabs.ClosedTabRecord
import com.example.translation.CaptureSource
import com.example.translation.MlKitTranslatorManager
import com.example.translation.SupportedLanguages
import com.example.translation.TranslationMode
import com.example.translation.TranslationUiState
import com.example.translation.TranslatorStatus
import com.example.utils.BookmarkExporter
import com.example.utils.ExtractiveSummarizer
import com.example.utils.SummaryResult
import com.example.utils.UrlUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

enum class AppScreen {
    BROWSER,
    BOOKMARKS,
    DOWNLOADS,
    TABS,
    HISTORY,
    TRANSLATION_CENTER,
    SETTINGS,
    QR_SCANNER,
    ABOUT
}

data class ReaderContent(
    val title: String,
    val body: String,
    val summary: SummaryResult
)

data class SelectionToolState(
    val originalText: String,
    val translatedText: String = "",
    val explanation: String = "",
    val isTranslating: Boolean = false
)

sealed class BrowserEvent {
    data class ToastMsg(val message: String) : BrowserEvent()
    data class RequestAudioPermission(val forVideoTranslator: Boolean) : BrowserEvent()
    data class LaunchExternal(val intent: Intent) : BrowserEvent()
    data class OpenFileChooser(val callback: ValueCallback<Array<Uri>>, val params: WebChromeClient.FileChooserParams) : BrowserEvent()
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val db = ShubhamBrowserDatabase.getInstance(appContext)
    val repository = BrowserRepository(db)
    val settingsStore = SettingsDataStore(appContext)
    val downloadManager = DownloadServiceManager(appContext, repository)
    val webViewPool = WebViewPool(maxLiveWebViews = 6)
    val translatorManager = MlKitTranslatorManager()
    val speechManager = SpeechRecognitionManager(appContext)
    val ttsManager = TtsManager(appContext)

    // Observable preferences
    val preferences: StateFlow<BrowserPreferences> = settingsStore.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, BrowserPreferences())

    // Database flows
    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val history: StateFlow<List<HistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentHistory: StateFlow<List<HistoryEntity>> = repository.recentHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val downloads: StateFlow<List<DownloadEntity>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentDownloads: StateFlow<List<DownloadEntity>> = repository.recentDownloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val subtitleLogs: StateFlow<List<SubtitleLogEntity>> = repository.subtitleLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val sitePermissions: StateFlow<List<SitePermissionEntity>> = repository.sitePermissions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Navigation & overlays
    private val _currentScreen = MutableStateFlow(AppScreen.BROWSER)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _menuSheetVisible = MutableStateFlow(false)
    val menuSheetVisible: StateFlow<Boolean> = _menuSheetVisible.asStateFlow()

    private val _findInPageVisible = MutableStateFlow(false)
    val findInPageVisible: StateFlow<Boolean> = _findInPageVisible.asStateFlow()

    private val _findMatchInfo = MutableStateFlow("")
    val findMatchInfo: StateFlow<String> = _findMatchInfo.asStateFlow()

    private val _isFullScreenUi = MutableStateFlow(false)
    val isFullScreenUi: StateFlow<Boolean> = _isFullScreenUi.asStateFlow()

    private val _customVideoView = MutableStateFlow<Pair<View, WebChromeClient.CustomViewCallback>?>(null)
    val customVideoView: StateFlow<Pair<View, WebChromeClient.CustomViewCallback>?> = _customVideoView.asStateFlow()

    private val _sslWarning = MutableStateFlow<SslWarningState?>(null)
    val sslWarning: StateFlow<SslWarningState?> = _sslWarning.asStateFlow()

    private val _qrDialogUrl = MutableStateFlow<String?>(null)
    val qrDialogUrl: StateFlow<String?> = _qrDialogUrl.asStateFlow()

    private val _readerContent = MutableStateFlow<ReaderContent?>(null)
    val readerContent: StateFlow<ReaderContent?> = _readerContent.asStateFlow()

    private val _pageInfoVisible = MutableStateFlow(false)
    val pageInfoVisible: StateFlow<Boolean> = _pageInfoVisible.asStateFlow()

    private val _selectionTool = MutableStateFlow<SelectionToolState?>(null)
    val selectionTool: StateFlow<SelectionToolState?> = _selectionTool.asStateFlow()

    private val _isVoiceSearching = MutableStateFlow(false)
    val isVoiceSearching: StateFlow<Boolean> = _isVoiceSearching.asStateFlow()

    // Tabs state
    private val _tabs = MutableStateFlow<List<BrowserTab>>(listOf(BrowserTab()))
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(_tabs.value.first().id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _recentlyClosedTabs = MutableStateFlow<List<ClosedTabRecord>>(emptyList())
    val recentlyClosedTabs: StateFlow<List<ClosedTabRecord>> = _recentlyClosedTabs.asStateFlow()

    // Translation state
    private val _translationState = MutableStateFlow(TranslationUiState())
    val translationState: StateFlow<TranslationUiState> = _translationState.asStateFlow()

    val ttsVoices: StateFlow<List<TtsVoiceInfo>> = ttsManager.availableVoices
    val selectedTtsVoice: StateFlow<String> = ttsManager.selectedVoiceName
    val isTtsSpeaking: StateFlow<Boolean> = ttsManager.isSpeaking

    // Events
    private val _events = MutableSharedFlow<BrowserEvent>(extraBufferCapacity = 12)
    val events: SharedFlow<BrowserEvent> = _events.asSharedFlow()

    // Pending site permission prompt
    private var pendingGeoRequest: Pair<String, GeolocationPermissions.Callback>? = null
    private val _geoPromptOrigin = MutableStateFlow<String?>(null)
    val geoPromptOrigin: StateFlow<String?> = _geoPromptOrigin.asStateFlow()

    private var captionPollJob: Job? = null
    private var downloadPollJob: Job? = null
    private var lastCaptionText: String = ""
    private var lastSpokenText: String = ""

    val browserCallbacks = object : BrowserCallbacks {
        override fun onPageStarted(tabId: String, url: String) {
            updateTab(tabId) {
                it.copy(
                    url = url,
                    isLoading = true,
                    progress = 10,
                    isSecure = UrlUtils.isSecureUrl(url),
                    errorMessage = null,
                    hasVideo = false
                )
            }
        }

        override fun onPageFinished(tabId: String, url: String, title: String) {
            val wv = webViewPool.get(tabId)
            updateTab(tabId) {
                it.copy(
                    url = url,
                    title = title.ifBlank { UrlUtils.extractDomain(url) },
                    isLoading = false,
                    progress = 100,
                    canGoBack = wv?.canGoBack() ?: false,
                    canGoForward = wv?.canGoForward() ?: false,
                    isSecure = UrlUtils.isSecureUrl(url)
                )
            }
            inspectPageForVideoAndLanguage(tabId)
            persistNormalTabs()
        }

        override fun onProgressChanged(tabId: String, progress: Int) {
            val wv = webViewPool.get(tabId)
            updateTab(tabId) {
                it.copy(
                    progress = progress,
                    isLoading = progress < 100,
                    canGoBack = wv?.canGoBack() ?: it.canGoBack,
                    canGoForward = wv?.canGoForward() ?: it.canGoForward
                )
            }
        }

        override fun onReceivedTitle(tabId: String, title: String) {
            updateTab(tabId) { it.copy(title = title) }
        }

        override fun onHistoryRecord(title: String, url: String) {
            viewModelScope.launch {
                repository.recordHistory(title, url, UrlUtils.extractDomain(url))
            }
        }

        override fun onTrackerBlocked(tabId: String) {
            updateTab(tabId) { it.copy(trackersBlocked = it.trackersBlocked + 1) }
        }

        override fun onPageError(tabId: String, description: String) {
            updateTab(tabId) { it.copy(isLoading = false, errorMessage = description) }
        }

        override fun onSslError(tabId: String, warning: SslWarningState) {
            _sslWarning.value = warning
        }

        override fun onDownloadRequested(
            url: String,
            userAgent: String,
            contentDisposition: String,
            mimeType: String,
            contentLength: Long
        ) {
            viewModelScope.launch {
                val res = downloadManager.enqueueDownload(url, contentDisposition, mimeType, userAgent)
                if (res.isSuccess) {
                    emitToast("Download started")
                } else {
                    emitToast("Download failed: ${res.exceptionOrNull()?.localizedMessage ?: "Unsupported URL"}")
                }
            }
        }

        override fun onOpenNewTabRequested(url: String, isIncognito: Boolean) {
            openNewTab(url = url, isIncognito = isIncognito, switchToIt = true)
        }

        override fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
            _customVideoView.value = view to callback
        }

        override fun onHideCustomView() {
            _customVideoView.value = null
        }

        override fun onGeolocationRequest(origin: String, callback: GeolocationPermissions.Callback) {
            viewModelScope.launch {
                val prefs = preferences.value
                val site = repository.getSitePermission(origin)
                if (site?.allowLocation == true && prefs.allowLocationGlobal) {
                    callback.invoke(origin, true, false)
                } else if (!prefs.allowLocationGlobal) {
                    callback.invoke(origin, false, false)
                } else {
                    pendingGeoRequest = origin to callback
                    _geoPromptOrigin.value = origin
                }
            }
        }

        override fun onPermissionRequest(request: PermissionRequest) {
            viewModelScope.launch {
                val prefs = preferences.value
                val origin = request.origin?.toString().orEmpty()
                val site = repository.getSitePermission(origin)
                val granted = request.resources.filter { res ->
                    when (res) {
                        PermissionRequest.RESOURCE_VIDEO_CAPTURE -> prefs.allowCameraGlobal && (site?.allowCamera != false)
                        PermissionRequest.RESOURCE_AUDIO_CAPTURE -> prefs.allowMicGlobal && (site?.allowMicrophone != false)
                        PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID -> true
                        else -> false
                    }
                }.toTypedArray()
                withContext(Dispatchers.Main) {
                    if (granted.isNotEmpty()) request.grant(granted) else request.deny()
                }
            }
        }

        override fun onFileChooser(
            filePathCallback: ValueCallback<Array<Uri>>,
            params: WebChromeClient.FileChooserParams
        ): Boolean {
            _events.tryEmit(BrowserEvent.OpenFileChooser(filePathCallback, params))
            return true
        }

        override fun onExternalIntent(intent: Intent) {
            _events.tryEmit(BrowserEvent.LaunchExternal(intent))
        }
    }

    init {
        viewModelScope.launch {
            repository.seedDefaultBookmarksIfEmpty()
            val prefs = settingsStore.preferences.first()
            _translationState.update {
                it.copy(
                    sourceLangCode = prefs.sourceLanguageCode,
                    targetLangCode = prefs.targetLanguageCode
                )
            }
            if (prefs.startupBehavior == "RESTORE_TABS") {
                val saved = repository.loadSavedTabs()
                if (saved.isNotEmpty()) {
                    val restored = saved.map { s ->
                        BrowserTab(
                            id = s.id,
                            url = s.url,
                            title = s.title,
                            groupName = s.groupName,
                            isDesktopMode = s.isDesktopMode,
                            lastAccessedAt = s.lastAccessedAt
                        )
                    }
                    _tabs.value = restored
                    _activeTabId.value = saved.firstOrNull { it.isActive }?.id ?: restored.first().id
                }
            } else if (prefs.homepageUrl.isNotBlank() && prefs.startupBehavior == "HOMEPAGE_URL") {
                loadUrlInActiveTab(prefs.homepageUrl)
            }
            refreshDownloadedModels()
            ttsManager.refreshVoicesForLanguage(prefs.targetLanguageCode, prefs.preferredTtsVoiceName)
        }
        startDownloadSyncLoop()
    }

    fun activeTab(): BrowserTab =
        _tabs.value.firstOrNull { it.id == _activeTabId.value } ?: _tabs.value.first()

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _tabs.update { list -> list.map { if (it.id == tabId) transform(it) else it } }
    }

    // Navigation between app destinations
    fun navigateTo(screen: AppScreen) {
        if (_currentScreen.value == AppScreen.BROWSER && screen == AppScreen.TABS) {
            captureActiveTabThumbnail()
        }
        _menuSheetVisible.value = false
        _currentScreen.value = screen
    }

    fun setMenuVisible(visible: Boolean) {
        _menuSheetVisible.value = visible
    }

    fun toggleFullScreenUi() {
        _isFullScreenUi.value = !_isFullScreenUi.value
    }

    fun exitCustomVideoView() {
        _customVideoView.value?.second?.onCustomViewHidden()
        _customVideoView.value = null
    }

    fun dismissSslWarning() {
        _sslWarning.value = null
    }

    fun respondGeoPrompt(allow: Boolean, remember: Boolean = true) {
        val pending = pendingGeoRequest ?: return
        pending.second.invoke(pending.first, allow, remember)
        if (remember) {
            viewModelScope.launch {
                val existing = repository.getSitePermission(pending.first)
                repository.upsertSitePermission(
                    (existing ?: SitePermissionEntity(origin = pending.first))
                        .copy(allowLocation = allow, updatedAt = System.currentTimeMillis())
                )
            }
        }
        pendingGeoRequest = null
        _geoPromptOrigin.value = null
    }

    // Browser navigation actions
    fun submitOmnibox(input: String) {
        val resolved = UrlUtils.resolveInputToUrl(input, preferences.value.searchEngine)
        if (resolved.isBlank()) return
        loadUrlInActiveTab(resolved)
        _currentScreen.value = AppScreen.BROWSER
    }

    fun loadUrlInActiveTab(url: String) {
        val current = activeTab()
        updateTab(current.id) {
            it.copy(url = url, isLoading = true, errorMessage = null, trackersBlocked = 0)
        }
        webViewPool.get(current.id)?.loadUrl(url)
        _currentScreen.value = AppScreen.BROWSER
        persistNormalTabs()
    }

    fun goHome() {
        val current = activeTab()
        updateTab(current.id) {
            it.copy(url = "", title = "New Tab", isLoading = false, errorMessage = null, hasVideo = false)
        }
        _currentScreen.value = AppScreen.BROWSER
        persistNormalTabs()
    }

    fun goBack(): Boolean {
        val current = activeTab()
        if (current.isHome) return false
        val wv = webViewPool.get(current.id)
        return if (wv != null && wv.canGoBack()) {
            wv.goBack()
            true
        } else {
            goHome()
            true
        }
    }

    fun goForward() {
        webViewPool.get(activeTab().id)?.takeIf { it.canGoForward() }?.goForward()
    }

    fun reload() {
        val current = activeTab()
        if (!current.isHome) {
            webViewPool.get(current.id)?.reload() ?: loadUrlInActiveTab(current.url)
        }
    }

    fun stopLoading() {
        webViewPool.get(activeTab().id)?.stopLoading()
        updateTab(activeTab().id) { it.copy(isLoading = false) }
    }

    fun toggleDesktopMode() {
        val current = activeTab()
        val next = !current.isDesktopMode
        updateTab(current.id) { it.copy(isDesktopMode = next) }
        webViewPool.get(current.id)?.let { wv ->
            BrowserEngine.applySettings(wv, preferences.value, next, current.isIncognito)
            if (!current.isHome) wv.reload()
        }
        emitToast(if (next) "Desktop mode enabled" else "Mobile mode enabled")
    }

    fun applyLiveWebViewSettings(prefs: BrowserPreferences) {
        _tabs.value.forEach { tab ->
            webViewPool.get(tab.id)?.let { wv ->
                BrowserEngine.applySettings(wv, prefs, tab.isDesktopMode, tab.isIncognito)
            }
        }
    }

    // Tabs management
    fun openNewTab(
        url: String = "",
        isIncognito: Boolean = false,
        groupName: String = "Default",
        switchToIt: Boolean = true
    ) {
        val newTab = BrowserTab(
            url = url,
            title = if (url.isBlank()) (if (isIncognito) "Incognito Tab" else "New Tab") else UrlUtils.extractDomain(url),
            groupName = if (isIncognito) "Incognito" else groupName,
            isIncognito = isIncognito,
            isDesktopMode = preferences.value.desktopModeDefault
        )
        _tabs.update { it + newTab }
        if (switchToIt) {
            _activeTabId.value = newTab.id
            _currentScreen.value = AppScreen.BROWSER
        }
        persistNormalTabs()
    }

    fun switchTab(tabId: String) {
        captureActiveTabThumbnail()
        _activeTabId.value = tabId
        updateTab(tabId) { it.copy(lastAccessedAt = System.currentTimeMillis()) }
        _currentScreen.value = AppScreen.BROWSER
        persistNormalTabs()
    }

    fun duplicateTab(tabId: String) {
        val src = _tabs.value.firstOrNull { it.id == tabId } ?: return
        openNewTab(url = src.url, isIncognito = src.isIncognito, groupName = src.groupName, switchToIt = true)
    }

    fun assignTabGroup(tabId: String, groupName: String) {
        updateTab(tabId) { it.copy(groupName = groupName.ifBlank { "Default" }) }
        persistNormalTabs()
    }

    fun closeTab(tabId: String) {
        val target = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (!target.isIncognito && !target.isHome) {
            _recentlyClosedTabs.update {
                (listOf(ClosedTabRecord(target.url, target.title, target.groupName, target.isDesktopMode)) + it).take(10)
            }
        }
        webViewPool.destroyTab(tabId)
        val remaining = _tabs.value.filterNot { it.id == tabId }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab()
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
        } else {
            _tabs.value = remaining
            if (_activeTabId.value == tabId) {
                _activeTabId.value = remaining.last().id
            }
        }
        if (target.isIncognito && _tabs.value.none { it.isIncognito }) {
            viewModelScope.launch {
                PrivacyManager.clearCookies()
                PrivacyManager.clearWebStorage()
            }
        }
        persistNormalTabs()
    }

    fun restoreLastClosedTab() {
        val closed = _recentlyClosedTabs.value.firstOrNull() ?: return
        _recentlyClosedTabs.update { it.drop(1) }
        openNewTab(url = closed.url, isIncognito = false, groupName = closed.groupName, switchToIt = true)
        emitToast("Restored ${closed.title}")
    }

    fun closeAllTabs(incognitoOnly: Boolean = false) {
        val toClose = _tabs.value.filter { if (incognitoOnly) it.isIncognito else true }
        toClose.forEach { webViewPool.destroyTab(it.id) }
        val kept = _tabs.value.filterNot { if (incognitoOnly) it.isIncognito else true }
        if (kept.isEmpty()) {
            val fresh = BrowserTab()
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
        } else {
            _tabs.value = kept
            if (kept.none { it.id == _activeTabId.value }) {
                _activeTabId.value = kept.last().id
            }
        }
        persistNormalTabs()
    }

    private fun captureActiveTabThumbnail() {
        val current = activeTab()
        if (current.isHome) return
        val bmp = webViewPool.captureThumbnail(current.id) ?: return
        updateTab(current.id) { it.copy(thumbnail = bmp) }
    }

    private fun persistNormalTabs() {
        viewModelScope.launch(Dispatchers.IO) {
            val activeId = _activeTabId.value
            val entities = _tabs.value
                .filterNot { it.isIncognito }
                .map {
                    TabEntity(
                        id = it.id,
                        url = it.url,
                        title = it.title,
                        groupName = it.groupName,
                        isDesktopMode = it.isDesktopMode,
                        isActive = it.id == activeId,
                        lastAccessedAt = it.lastAccessedAt
                    )
                }
            repository.persistTabs(entities)
        }
    }

    // Bookmarks & History
    fun toggleBookmarkActive() {
        val tab = activeTab()
        if (tab.isHome) {
            emitToast("Open a webpage first to bookmark it")
            return
        }
        viewModelScope.launch {
            val added = repository.toggleBookmark(tab.title, tab.url)
            emitToast(if (added) "Saved to Bookmarks" else "Removed from Bookmarks")
        }
    }

    fun addOrUpdateBookmark(existing: BookmarkEntity?, title: String, url: String, folder: String) {
        viewModelScope.launch {
            if (existing == null) {
                repository.addBookmark(BookmarkEntity(title = title, url = url, folder = folder.ifBlank { "General" }))
                emitToast("Bookmark added")
            } else {
                repository.updateBookmark(existing.copy(title = title, url = url, folder = folder.ifBlank { "General" }))
                emitToast("Bookmark updated")
            }
        }
    }

    fun deleteBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            repository.deleteBookmark(bookmark)
            emitToast("Bookmark removed")
        }
    }

    suspend fun exportBookmarksJson(): String = BookmarkExporter.toJson(repository.getBookmarksOnce())

    fun importBookmarksJson(raw: String) {
        viewModelScope.launch {
            val parsed = BookmarkExporter.fromJson(raw)
            if (parsed.isNotEmpty()) {
                repository.addBookmarks(parsed)
                emitToast("Imported ${parsed.size} bookmarks")
            } else {
                emitToast("No valid bookmarks found in file")
            }
        }
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            emitToast("History cleared")
        }
    }

    fun clearBrowsingData(history: Boolean, cookies: Boolean, cache: Boolean, storage: Boolean) {
        viewModelScope.launch {
            if (history) repository.clearHistory()
            if (cookies) PrivacyManager.clearCookies()
            if (storage) PrivacyManager.clearWebStorage()
            if (cache) PrivacyManager.clearCache(appContext, webViewPool.allLive())
            emitToast("Selected browsing data cleared")
        }
    }

    // Downloads
    fun startManualDownload(url: String) {
        viewModelScope.launch {
            val res = downloadManager.enqueueDownload(url)
            if (res.isSuccess) emitToast("Download queued")
            else emitToast("Could not download URL")
        }
    }

    fun cancelDownload(item: DownloadEntity) {
        viewModelScope.launch { downloadManager.cancelDownload(item) }
    }

    fun deleteDownload(item: DownloadEntity) {
        viewModelScope.launch { downloadManager.deleteDownload(item) }
    }

    private fun startDownloadSyncLoop() {
        downloadPollJob?.cancel()
        downloadPollJob = viewModelScope.launch {
            while (isActive) {
                downloadManager.syncActiveDownloads()
                delay(1800)
            }
        }
    }

    // Page smart tools: Video check, Language detect, Reader Mode, Summarize, Selection, Find, Screenshot, Offline Save
    private fun inspectPageForVideoAndLanguage(tabId: String) {
        val wv = webViewPool.get(tabId) ?: return
        wv.evaluateJavascript(PageInspector.JS_DETECT_VIDEO) { raw ->
            val hasVideo = raw == "true"
            updateTab(tabId) { it.copy(hasVideo = hasVideo) }
        }
        wv.evaluateJavascript(PageInspector.JS_EXTRACT_PLAIN_TEXT) { raw ->
            val text = decodeJsString(raw)
            if (text.length > 40) {
                viewModelScope.launch {
                    val code = translatorManager.detectLanguage(text)
                    if (!code.isNullOrBlank()) {
                        updateTab(tabId) { it.copy(detectedLanguage = code) }
                    }
                }
            }
        }
    }

    fun openReaderMode() {
        val tab = activeTab()
        val wv = webViewPool.get(tab.id) ?: return
        wv.evaluateJavascript(PageInspector.JS_EXTRACT_READER) { raw ->
            val jsonText = decodeJsString(raw)
            try {
                val obj = JSONObject(jsonText)
                val title = obj.optString("title").ifBlank { tab.title }
                val body = obj.optString("text")
                if (body.isBlank()) {
                    emitToast("No readable article text found on this page")
                } else {
                    val summary = ExtractiveSummarizer.summarize(body, maxSentences = 4)
                    _readerContent.value = ReaderContent(title = title, body = body, summary = summary)
                }
            } catch (_: Exception) {
                emitToast("Could not extract reader view for this page")
            }
        }
    }

    fun dismissReaderMode() {
        _readerContent.value = null
    }

    fun readTextAloud(text: String, langCode: String = "en") {
        val speed = preferences.value.voiceSpeed
        ttsManager.speak(text, langCode = langCode, speechRate = speed, flush = true)
    }

    fun stopSpeaking() {
        ttsManager.stop()
    }

    fun inspectSelectedText() {
        val wv = webViewPool.get(activeTab().id) ?: return
        wv.evaluateJavascript(PageInspector.JS_GET_SELECTION) { raw ->
            val selected = decodeJsString(raw).trim()
            if (selected.isEmpty()) {
                emitToast("Select text on the webpage first")
            } else {
                val explanation = ExtractiveSummarizer.explainTextOffline(selected)
                _selectionTool.value = SelectionToolState(
                    originalText = selected,
                    explanation = explanation,
                    isTranslating = true
                )
                viewModelScope.launch {
                    val prefs = preferences.value
                    val src = activeTab().detectedLanguage.ifBlank { prefs.sourceLanguageCode }
                    val res = translatorManager.translateText(selected, src, prefs.targetLanguageCode)
                    _selectionTool.update { cur ->
                        cur?.copy(
                            translatedText = res.getOrNull()?.first
                                ?: "Translation unavailable (${res.exceptionOrNull()?.localizedMessage ?: "model needed"})",
                            isTranslating = false
                        )
                    }
                }
            }
        }
    }

    fun dismissSelectionTool() {
        _selectionTool.value = null
    }

    fun setFindInPageVisible(visible: Boolean) {
        _findInPageVisible.value = visible
        if (!visible) {
            webViewPool.get(activeTab().id)?.clearMatches()
            _findMatchInfo.value = ""
        }
    }

    fun findInPage(query: String) {
        val wv = webViewPool.get(activeTab().id) ?: return
        if (query.isBlank()) {
            wv.clearMatches()
            _findMatchInfo.value = ""
            return
        }
        wv.setFindListener { active, count, _ ->
            _findMatchInfo.value = if (count > 0) "${active + 1}/$count" else "0/0"
        }
        wv.findAllAsync(query)
    }

    fun findNext(forward: Boolean) {
        webViewPool.get(activeTab().id)?.findNext(forward)
    }

    fun setQrDialogUrl(url: String?) {
        _qrDialogUrl.value = url
    }

    fun setPageInfoVisible(visible: Boolean) {
        _pageInfoVisible.value = visible
    }

    fun copyUrl(url: String) {
        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("URL", url))
        emitToast("URL copied")
    }

    fun shareUrl(url: String, title: String) {
        if (url.isBlank()) return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, url)
        }
        _events.tryEmit(BrowserEvent.LaunchExternal(Intent.createChooser(intent, "Share link")))
    }

    fun captureAndSaveScreenshot() {
        val wv = webViewPool.get(activeTab().id) ?: run {
            emitToast("Open a webpage to capture a screenshot")
            return
        }
        if (wv.width <= 0 || wv.height <= 0) return
        viewModelScope.launch {
            try {
                val bmp = Bitmap.createBitmap(wv.width, wv.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                wv.draw(canvas)
                val dir = appContext.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: appContext.cacheDir
                dir.mkdirs()
                val file = File(dir, "Shubham_${System.currentTimeMillis()}.png")
                withContext(Dispatchers.IO) {
                    FileOutputStream(file).use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
                    }
                }
                emitToast("Screenshot saved: ${file.name}")
            } catch (_: Throwable) {
                emitToast("Could not capture screenshot")
            }
        }
    }

    fun savePageOffline() {
        val tab = activeTab()
        val wv = webViewPool.get(tab.id) ?: run {
            emitToast("Open a webpage first")
            return
        }
        val dir = File(appContext.filesDir, "offline_pages").apply { mkdirs() }
        val safeName = tab.title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(32).ifBlank { "page" }
        val path = File(dir, "${safeName}_${System.currentTimeMillis()}.mht").absolutePath
        wv.saveWebArchive(path, false) { saved ->
            if (!saved.isNullOrBlank()) emitToast("Saved offline archive")
            else emitToast("Offline archive failed on this page")
        }
    }

    // Voice search
    fun startVoiceSearch() {
        speechManager.startListening(
            localeTag = "en-US",
            continuous = false,
            onFinal = { text ->
                _isVoiceSearching.value = false
                submitOmnibox(text)
            },
            onError = { msg ->
                _isVoiceSearching.value = false
                emitToast(msg)
            },
            onListening = { active -> _isVoiceSearching.value = active }
        )
    }

    fun stopVoiceSearch() {
        speechManager.stop()
        _isVoiceSearching.value = false
    }

    // ================= VIDEO TRANSLATION ENGINE =================
    fun setTranslatorPanelVisible(visible: Boolean) {
        _translationState.update { it.copy(isPanelVisible = visible) }
    }

    fun setTranslationMode(mode: TranslationMode) {
        _translationState.update { it.copy(mode = mode) }
        if (mode == TranslationMode.ORIGINAL) {
            stopVideoTranslation()
        } else if (mode == TranslationMode.DUBBING) {
            _translationState.update { it.copy(audioCaptureNoteVisible = true) }
        }
    }

    fun setCaptureSource(source: CaptureSource) {
        _translationState.update { it.copy(captureSource = source) }
    }

    fun setTranslationLanguages(sourceCode: String, targetCode: String) {
        _translationState.update {
            it.copy(sourceLangCode = sourceCode, targetLangCode = targetCode)
        }
        viewModelScope.launch {
            settingsStore.updateString("source_lang", sourceCode)
            settingsStore.updateString("target_lang", targetCode)
        }
        ttsManager.refreshVoicesForLanguage(targetCode, preferences.value.preferredTtsVoiceName)
    }

    fun dismissAudioCaptureNote() {
        _translationState.update { it.copy(audioCaptureNoteVisible = false) }
    }

    fun startVideoTranslation() {
        val state = _translationState.value
        val activeMode = if (state.mode == TranslationMode.ORIGINAL) TranslationMode.SUBTITLES else state.mode

        if (state.captureSource == CaptureSource.MICROPHONE) {
            _events.tryEmit(BrowserEvent.RequestAudioPermission(forVideoTranslator = true))
        }

        _translationState.update {
            it.copy(
                mode = activeMode,
                status = TranslatorStatus.PREPARING_MODEL,
                statusMessage = "Checking offline ${SupportedLanguages.labelForCode(it.targetLangCode)} model..."
            )
        }

        viewModelScope.launch {
            val ready = translatorManager.ensureTranslatorReady(state.sourceLangCode, state.targetLangCode)
            refreshDownloadedModels()
            if (ready.isFailure) {
                _translationState.update {
                    it.copy(
                        status = TranslatorStatus.ERROR,
                        statusMessage = "Model download required: ${ready.exceptionOrNull()?.localizedMessage ?: "Check internet once to download offline model"}"
                    )
                }
                return@launch
            }

            _translationState.update {
                it.copy(
                    status = TranslatorStatus.ACTIVE,
                    statusMessage = when {
                        activeMode == TranslationMode.DUBBING && state.captureSource == CaptureSource.AUTO_CAPTIONS ->
                            "Reading video captions -> Hindi TTS dubbing active"
                        activeMode == TranslationMode.DUBBING ->
                            "Listening -> Translating -> Hindi TTS dubbing active"
                        state.captureSource == CaptureSource.AUTO_CAPTIONS ->
                            "Watching HTML5 captions / text tracks"
                        else -> "Listening via SpeechRecognizer (${if (speechManager.isOnDeviceAvailable) "on-device" else "system"})"
                    }
                )
            }

            if (activeMode == TranslationMode.DUBBING && preferences.value.muteOriginalInDubbing) {
                setVideoMuting(true)
            }

            if (state.captureSource == CaptureSource.AUTO_CAPTIONS) {
                startCaptionPollingLoop()
            } else {
                startContinuousSpeechLoop()
            }
        }
    }

    fun startContinuousSpeechLoopAfterPermission() {
        startContinuousSpeechLoop()
    }

    private fun startContinuousSpeechLoop() {
        captionPollJob?.cancel()
        val srcTag = speechManager.localeTagForCode(_translationState.value.sourceLangCode)
        speechManager.startListening(
            localeTag = srcTag,
            continuous = true,
            onPartial = { partial ->
                if (_translationState.value.status == TranslatorStatus.ACTIVE) {
                    _translationState.update { it.copy(currentSourceText = partial) }
                }
            },
            onFinal = { sentence ->
                if (_translationState.value.status == TranslatorStatus.ACTIVE) {
                    processIncomingSentence(sentence)
                }
            },
            onError = { err ->
                _translationState.update {
                    it.copy(statusMessage = err)
                }
            }
        )
    }

    private fun startCaptionPollingLoop() {
        speechManager.stop()
        captionPollJob?.cancel()
        lastCaptionText = ""
        captionPollJob = viewModelScope.launch {
            while (isActive && _translationState.value.status == TranslatorStatus.ACTIVE) {
                val wv = webViewPool.get(activeTab().id)
                if (wv != null) {
                    wv.evaluateJavascript(PageInspector.JS_POLL_CAPTIONS) { raw ->
                        val caption = decodeJsString(raw).trim()
                        if (caption.isNotEmpty() && caption != lastCaptionText) {
                            lastCaptionText = caption
                            processIncomingSentence(caption)
                        }
                    }
                }
                delay(1100)
            }
        }
    }

    private fun processIncomingSentence(sentence: String) {
        val state = _translationState.value
        _translationState.update { it.copy(currentSourceText = sentence) }
        viewModelScope.launch {
            val res = translatorManager.translateText(sentence, state.sourceLangCode, state.targetLangCode)
            res.onSuccess { (translated, latencyMs) ->
                if (translated.isNotBlank()) {
                    _translationState.update {
                        it.copy(
                            currentTranslatedText = translated,
                            lastLatencyMs = latencyMs
                        )
                    }
                    repository.addSubtitleLog(
                        SubtitleLogEntity(
                            videoUrl = activeTab().url,
                            sourceText = sentence,
                            translatedText = translated,
                            sourceLang = state.sourceLangCode,
                            targetLang = state.targetLangCode,
                            mode = state.mode.name,
                            latencyMs = latencyMs
                        )
                    )
                    if (state.mode == TranslationMode.DUBBING && translated != lastSpokenText) {
                        lastSpokenText = translated
                        ttsManager.speak(
                            text = translated,
                            langCode = state.targetLangCode,
                            speechRate = preferences.value.voiceSpeed,
                            flush = false
                        )
                    }
                }
            }.onFailure { err ->
                _translationState.update {
                    it.copy(statusMessage = err.localizedMessage ?: "Translation failed")
                }
            }
        }
    }

    fun pauseVideoTranslation() {
        captionPollJob?.cancel()
        speechManager.stop()
        ttsManager.stop()
        _translationState.update {
            it.copy(status = TranslatorStatus.PAUSED, statusMessage = "Paused")
        }
    }

    fun resumeVideoTranslation() {
        if (_translationState.value.status == TranslatorStatus.PAUSED) {
            startVideoTranslation()
        }
    }

    fun stopVideoTranslation() {
        captionPollJob?.cancel()
        speechManager.stop()
        ttsManager.stop()
        setVideoMuting(false)
        _translationState.update {
            it.copy(
                status = TranslatorStatus.IDLE,
                statusMessage = "Stopped",
                currentSourceText = "",
                currentTranslatedText = ""
            )
        }
    }

    fun clearLiveSubtitles() {
        lastCaptionText = ""
        lastSpokenText = ""
        _translationState.update {
            it.copy(currentSourceText = "", currentTranslatedText = "")
        }
    }

    fun clearSubtitleHistory() {
        viewModelScope.launch {
            repository.clearSubtitleLogs()
            emitToast("Subtitle history cleared")
        }
    }

    private fun setVideoMuting(mute: Boolean) {
        val wv = webViewPool.get(activeTab().id) ?: return
        wv.evaluateJavascript(String.format(PageInspector.JS_MUTE_VIDEOS_FMT, mute), null)
    }

    fun refreshDownloadedModels() {
        viewModelScope.launch {
            val codes = translatorManager.getDownloadedLanguageCodes()
            _translationState.update { it.copy(downloadedModelCodes = codes) }
        }
    }

    fun downloadOfflineModel(langCode: String) {
        _translationState.update { it.copy(downloadingModelCodes = it.downloadingModelCodes + langCode) }
        viewModelScope.launch {
            val res = translatorManager.downloadModel(langCode, requireWifi = false)
            _translationState.update { it.copy(downloadingModelCodes = it.downloadingModelCodes - langCode) }
            refreshDownloadedModels()
            if (res.isSuccess) {
                emitToast("${SupportedLanguages.labelForCode(langCode)} offline model ready")
            } else {
                emitToast("Download failed: ${res.exceptionOrNull()?.localizedMessage ?: "Check connection"}")
            }
        }
    }

    fun deleteOfflineModel(langCode: String) {
        viewModelScope.launch {
            translatorManager.deleteModel(langCode)
            refreshDownloadedModels()
            emitToast("Removed ${SupportedLanguages.labelForCode(langCode)} model")
        }
    }

    fun selectTtsVoice(voiceName: String) {
        ttsManager.selectVoice(voiceName)
        viewModelScope.launch {
            settingsStore.updateString("tts_voice_name", voiceName)
        }
    }

    fun testHindiVoice() {
        val lang = _translationState.value.targetLangCode
        val sample = if (lang == "hi") {
            "नमस्ते, शुभम ब्राउज़र में आपका स्वागत है। यह ऑन-डिवाइस हिंदी आवाज़ है।"
        } else {
            "Hello, welcome to Shubham Browser on-device voice playback."
        }
        ttsManager.speak(sample, langCode = lang, speechRate = preferences.value.voiceSpeed, flush = true)
    }

    fun setVoiceSpeed(speed: Float) {
        viewModelScope.launch {
            settingsStore.updateFloat("voice_speed", speed)
        }
    }

    fun emitToast(msg: String) {
        _events.tryEmit(BrowserEvent.ToastMsg(msg))
    }

    fun updateStringPref(key: String, value: String) {
        viewModelScope.launch {
            settingsStore.updateString(key, value)
        }
    }

    fun updateBoolPref(key: String, value: Boolean) {
        viewModelScope.launch {
            settingsStore.updateBoolean(key, value)
            applyLiveWebViewSettings(preferences.value)
        }
    }

    fun updateFloatPref(key: String, value: Float) {
        viewModelScope.launch { settingsStore.updateFloat(key, value) }
    }

    fun updateIntPref(key: String, value: Int) {
        viewModelScope.launch {
            settingsStore.updateInt(key, value)
            applyLiveWebViewSettings(preferences.value)
        }
    }

    fun deleteSitePermission(origin: String) {
        viewModelScope.launch { repository.deleteSitePermission(origin) }
    }

    fun toggleSitePermission(item: SitePermissionEntity, field: String, value: Boolean) {
        viewModelScope.launch {
            val updated = when (field) {
                "camera" -> item.copy(allowCamera = value)
                "mic" -> item.copy(allowMicrophone = value)
                "location" -> item.copy(allowLocation = value)
                "notif" -> item.copy(allowNotifications = value)
                else -> item
            }
            repository.upsertSitePermission(updated.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    private fun decodeJsString(raw: String?): String {
        if (raw.isNullOrBlank() || raw == "null") return ""
        return try {
            JSONObject("{\"v\":$raw}").getString("v")
        } catch (_: Exception) {
            raw.trim('"')
        }
    }

    fun onAppPause() {
        webViewPool.onPause()
        persistNormalTabs()
    }

    fun onAppResume() {
        webViewPool.onResume()
    }

    override fun onCleared() {
        super.onCleared()
        captionPollJob?.cancel()
        downloadPollJob?.cancel()
        speechManager.destroy()
        ttsManager.shutdown()
        translatorManager.close()
        webViewPool.destroyAll()
    }
}
