package com.example

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.ValueCallback
import android.widget.FrameLayout
import android.widget.Toast
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.PageInfoDialog
import com.example.ui.components.QrGeneratorDialog
import com.example.ui.components.QrScannerScreen
import com.example.ui.components.ReaderModeDialog
import com.example.ui.components.SelectionToolDialog
import com.example.ui.components.SslErrorDialog
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.BrowserMenuSheet
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TabsScreen
import com.example.ui.screens.TranslationCenterScreen
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.ShubhamBrowserTheme

class MainActivity : ComponentActivity() {
    private val viewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            ShubhamBrowserApp(
                viewModel = viewModel,
                onRequestPip = { enterBrowserPip() }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val data = intent.dataString
            if (!data.isNullOrBlank() && (data.startsWith("http://") || data.startsWith("https://"))) {
                viewModel.openNewTab(url = data, isIncognito = false, switchToIt = true)
            }
        }
    }

    private fun enterBrowserPip() {
        try {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        } catch (_: Exception) {
            viewModel.emitToast("Picture-in-Picture is unavailable on this screen")
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPause()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResume()
    }
}

@Composable
fun ShubhamBrowserApp(
    viewModel: BrowserViewModel,
    onRequestPip: () -> Unit
) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val activeTab = remember(tabs, activeTabId) {
        tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    }
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val menuVisible by viewModel.menuSheetVisible.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val recentDownloads by viewModel.recentDownloads.collectAsStateWithLifecycle()
    val closedTabs by viewModel.recentlyClosedTabs.collectAsStateWithLifecycle()
    val subtitleLogs by viewModel.subtitleLogs.collectAsStateWithLifecycle()
    val sitePermissions by viewModel.sitePermissions.collectAsStateWithLifecycle()
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()
    val ttsVoices by viewModel.ttsVoices.collectAsStateWithLifecycle()
    val selectedVoice by viewModel.selectedTtsVoice.collectAsStateWithLifecycle()
    val isVoiceSearching by viewModel.isVoiceSearching.collectAsStateWithLifecycle()
    val findVisible by viewModel.findInPageVisible.collectAsStateWithLifecycle()
    val findInfo by viewModel.findMatchInfo.collectAsStateWithLifecycle()
    val isFullScreenUi by viewModel.isFullScreenUi.collectAsStateWithLifecycle()
    val customVideoView by viewModel.customVideoView.collectAsStateWithLifecycle()
    val sslWarning by viewModel.sslWarning.collectAsStateWithLifecycle()
    val qrDialogUrl by viewModel.qrDialogUrl.collectAsStateWithLifecycle()
    val readerContent by viewModel.readerContent.collectAsStateWithLifecycle()
    val pageInfoVisible by viewModel.pageInfoVisible.collectAsStateWithLifecycle()
    val selectionTool by viewModel.selectionTool.collectAsStateWithLifecycle()
    val geoPromptOrigin by viewModel.geoPromptOrigin.collectAsStateWithLifecycle()

    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var audioRequestForTranslator by remember { mutableStateOf(false) }

    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (audioRequestForTranslator) {
                viewModel.startContinuousSpeechLoopAfterPermission()
            } else {
                viewModel.startVoiceSearch()
            }
        } else {
            viewModel.emitToast("Microphone permission denied. Captions mode still works without mic.")
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        pendingFileCallback?.onReceiveValue(if (uris.isNotEmpty()) uris.toTypedArray() else null)
        pendingFileCallback = null
    }

    val requestMic: (Boolean) -> Unit = { forTranslator ->
        audioRequestForTranslator = forTranslator
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (forTranslator) viewModel.startContinuousSpeechLoopAfterPermission()
            else viewModel.startVoiceSearch()
        } else {
            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // One-shot events listener
    LaunchedEffect(Unit) {
        viewModel.events.collect { evt ->
            when (evt) {
                is BrowserEvent.ToastMsg -> Toast.makeText(context, evt.message, Toast.LENGTH_SHORT).show()
                is BrowserEvent.RequestAudioPermission -> requestMic(evt.forVideoTranslator)
                is BrowserEvent.LaunchExternal -> {
                    try {
                        context.startActivity(evt.intent)
                    } catch (_: Exception) {
                        Toast.makeText(context, "No app available to handle this link", Toast.LENGTH_SHORT).show()
                    }
                }
                is BrowserEvent.OpenFileChooser -> {
                    pendingFileCallback?.onReceiveValue(null)
                    pendingFileCallback = evt.callback
                    filePickerLauncher.launch(arrayOf("*/*"))
                }
            }
        }
    }

    // System back button hierarchy
    BackHandler(
        enabled = customVideoView != null || menuVisible || currentScreen != AppScreen.BROWSER || !activeTab.isHome || findVisible
    ) {
        when {
            customVideoView != null -> viewModel.exitCustomVideoView()
            menuVisible -> viewModel.setMenuVisible(false)
            findVisible -> viewModel.setFindInPageVisible(false)
            currentScreen != AppScreen.BROWSER -> viewModel.navigateTo(AppScreen.BROWSER)
            !activeTab.isHome -> viewModel.goBack()
        }
    }

    val isBookmarked = remember(bookmarks, activeTab.url) {
        !activeTab.isHome && bookmarks.any { it.url == activeTab.url }
    }

    ShubhamBrowserTheme(
        themeMode = prefs.themeMode,
        accentId = prefs.accentId,
        glassIntensity = prefs.glassIntensity,
        fontScale = prefs.fontScale,
        isIncognito = activeTab.isIncognito
    ) {
        LiquidGlassBackdrop(
            wallpaperMode = prefs.wallpaperMode,
            customWallpaperUri = prefs.customWallpaperUri,
            isIncognito = activeTab.isIncognito
        ) {
            // Toggle immersive system bars during HTML5 fullscreen video
            LaunchedEffect(customVideoView != null) {
                val activity = context as? ComponentActivity ?: return@LaunchedEffect
                val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (customVideoView != null) {
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                // Direct switch avoids Crossfade graphicsLayer alpha wrapper over WebView hardware video surface
                when (currentScreen) {
                        AppScreen.BROWSER -> {
                            if (activeTab.isHome) {
                                HomeScreen(
                                    prefs = prefs,
                                    isIncognito = activeTab.isIncognito,
                                    recentHistory = recentHistory,
                                    bookmarks = bookmarks,
                                    recentDownloads = recentDownloads,
                                    isVoiceSearching = isVoiceSearching,
                                    onSearchSubmit = { viewModel.submitOmnibox(it) },
                                    onEngineSelected = { viewModel.updateStringPref("search_engine", it.id) },
                                    onVoiceSearch = { requestMic(false) },
                                    onOpenQrScanner = { viewModel.navigateTo(AppScreen.QR_SCANNER) },
                                    onOpenUrl = { viewModel.loadUrlInActiveTab(it) },
                                    onOpenTranslator = { viewModel.navigateTo(AppScreen.TRANSLATION_CENTER) },
                                    onOpenDownloads = { viewModel.navigateTo(AppScreen.DOWNLOADS) },
                                    onOpenBookmarks = { viewModel.navigateTo(AppScreen.BOOKMARKS) },
                                    onOpenHistory = { viewModel.navigateTo(AppScreen.HISTORY) },
                                    onOpenIncognito = { viewModel.openNewTab(isIncognito = true) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                BrowserScreen(
                                    tab = activeTab,
                                    isBookmarked = isBookmarked,
                                    prefs = prefs,
                                    webViewPool = viewModel.webViewPool,
                                    callbacks = viewModel.browserCallbacks,
                                    translationState = translationState,
                                    voices = ttsVoices,
                                    selectedVoiceName = selectedVoice,
                                    findInPageVisible = findVisible,
                                    findMatchInfo = findInfo,
                                    isFullScreenUi = isFullScreenUi,
                                    isVoiceSearching = isVoiceSearching,
                                    onSubmitUrl = { viewModel.submitOmnibox(it) },
                                    onBack = { viewModel.goBack() },
                                    onForward = { viewModel.goForward() },
                                    onReload = { viewModel.reload() },
                                    onStop = { viewModel.stopLoading() },
                                    onGoHome = { viewModel.goHome() },
                                    onToggleBookmark = { viewModel.toggleBookmarkActive() },
                                    onShare = { viewModel.shareUrl(activeTab.url, activeTab.title) },
                                    onCopyUrl = { viewModel.copyUrl(activeTab.url) },
                                    onShowQr = { viewModel.setQrDialogUrl(activeTab.url) },
                                    onShowPageInfo = { viewModel.setPageInfoVisible(true) },
                                    onVoiceSearch = { requestMic(false) },
                                    onExitFullScreen = { viewModel.toggleFullScreenUi() },
                                    onFindQuery = { viewModel.findInPage(it) },
                                    onFindNext = { viewModel.findNext(it) },
                                    onCloseFind = { viewModel.setFindInPageVisible(false) },
                                    onToggleTranslatorPanel = {
                                        viewModel.setTranslatorPanelVisible(!translationState.isPanelVisible)
                                    },
                                    onTranslationMode = { viewModel.setTranslationMode(it) },
                                    onCaptureSource = { viewModel.setCaptureSource(it) },
                                    onStartTranslation = { viewModel.startVideoTranslation() },
                                    onPauseTranslation = { viewModel.pauseVideoTranslation() },
                                    onResumeTranslation = { viewModel.resumeVideoTranslation() },
                                    onStopTranslation = { viewModel.stopVideoTranslation() },
                                    onClearSubtitles = { viewModel.clearLiveSubtitles() },
                                    onVoiceSpeed = { viewModel.setVoiceSpeed(it) },
                                    onOpenTranslatorCenter = {
                                        viewModel.setTranslatorPanelVisible(false)
                                        viewModel.navigateTo(AppScreen.TRANSLATION_CENTER)
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(bottom = if (isFullScreenUi) 0.dp else 74.dp)
                                )
                            }
                        }

                        AppScreen.BOOKMARKS -> BookmarksScreen(
                            bookmarks = bookmarks,
                            onOpenUrl = { viewModel.loadUrlInActiveTab(it) },
                            onSaveBookmark = { ex, t, u, f -> viewModel.addOrUpdateBookmark(ex, t, u, f) },
                            onDeleteBookmark = { viewModel.deleteBookmark(it) },
                            onExportJson = { viewModel.exportBookmarksJson() },
                            onImportJson = { viewModel.importBookmarksJson(it) },
                            onNotify = { viewModel.emitToast(it) }
                        )

                        AppScreen.DOWNLOADS -> DownloadsScreen(
                            downloads = downloads,
                            onStartManualDownload = { viewModel.startManualDownload(it) },
                            onOpen = { viewModel.downloadManager.openDownload(it) },
                            onShare = { viewModel.downloadManager.shareDownload(it) },
                            onCancel = { viewModel.cancelDownload(it) },
                            onDelete = { viewModel.deleteDownload(it) }
                        )

                        AppScreen.TABS -> TabsScreen(
                            tabs = tabs,
                            activeTabId = activeTabId,
                            recentlyClosed = closedTabs,
                            onSelectTab = { viewModel.switchTab(it) },
                            onCloseTab = { viewModel.closeTab(it) },
                            onDuplicateTab = { viewModel.duplicateTab(it) },
                            onNewTab = { viewModel.openNewTab(isIncognito = it) },
                            onRestoreClosed = { viewModel.restoreLastClosedTab() },
                            onCloseAll = { viewModel.closeAllTabs(it) }
                        )

                        AppScreen.HISTORY -> HistoryScreen(
                            history = history,
                            onOpenUrl = { viewModel.loadUrlInActiveTab(it) },
                            onDeleteItem = { viewModel.deleteHistoryEntry(it) },
                            onClearAll = { viewModel.clearAllHistory() },
                            onBack = { viewModel.navigateTo(AppScreen.BROWSER) }
                        )

                        AppScreen.TRANSLATION_CENTER -> TranslationCenterScreen(
                            state = translationState,
                            prefs = prefs,
                            voices = ttsVoices,
                            selectedVoiceName = selectedVoice,
                            subtitleLogs = subtitleLogs,
                            isOnDeviceSpeechAvailable = viewModel.speechManager.isOnDeviceAvailable,
                            onModeChanged = { viewModel.setTranslationMode(it) },
                            onSourceChanged = { viewModel.setCaptureSource(it) },
                            onLanguagesChanged = { s, t -> viewModel.setTranslationLanguages(s, t) },
                            onStart = { viewModel.startVideoTranslation() },
                            onStop = { viewModel.stopVideoTranslation() },
                            onDownloadModel = { viewModel.downloadOfflineModel(it) },
                            onDeleteModel = { viewModel.deleteOfflineModel(it) },
                            onSelectVoice = { viewModel.selectTtsVoice(it) },
                            onTestVoice = { viewModel.testHindiVoice() },
                            onVoiceSpeedChanged = { viewModel.setVoiceSpeed(it) },
                            onPrefFloat = { k, v -> viewModel.updateFloatPref(k, v) },
                            onPrefString = { k, v -> viewModel.updateStringPref(k, v) },
                            onPrefBool = { k, v -> viewModel.updateBoolPref(k, v) },
                            onClearLogs = { viewModel.clearSubtitleHistory() },
                            onBack = { viewModel.navigateTo(AppScreen.BROWSER) }
                        )

                        AppScreen.SETTINGS -> SettingsScreen(
                            prefs = prefs,
                            sitePermissions = sitePermissions,
                            onStringPref = { k, v -> viewModel.updateStringPref(k, v) },
                            onBoolPref = { k, v -> viewModel.updateBoolPref(k, v) },
                            onFloatPref = { k, v -> viewModel.updateFloatPref(k, v) },
                            onIntPref = { k, v -> viewModel.updateIntPref(k, v) },
                            onClearData = { h, c, ca, s -> viewModel.clearBrowsingData(h, c, ca, s) },
                            onDeleteSitePerm = { viewModel.deleteSitePermission(it) },
                            onOpenTranslationCenter = { viewModel.navigateTo(AppScreen.TRANSLATION_CENTER) },
                            onBack = { viewModel.navigateTo(AppScreen.BROWSER) }
                        )

                        AppScreen.QR_SCANNER -> QrScannerScreen(
                            onResult = { scanned ->
                                viewModel.submitOmnibox(scanned)
                            },
                            onBack = { viewModel.navigateTo(AppScreen.BROWSER) }
                        )

                        AppScreen.ABOUT -> AboutScreen(
                            onBack = { viewModel.navigateTo(AppScreen.BROWSER) }
                        )
                    }

                // Liquid Glass Bottom Navigation Bar (hidden during QR scan & fullscreen)
                val showBottomBar = !isFullScreenUi && currentScreen != AppScreen.QR_SCANNER && customVideoView == null
                AnimatedVisibility(
                    visible = showBottomBar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    LiquidBottomNavBar(
                        currentScreen = currentScreen,
                        tabCount = tabs.size,
                        onHome = {
                            if (currentScreen == AppScreen.BROWSER) viewModel.goHome()
                            else viewModel.navigateTo(AppScreen.BROWSER)
                        },
                        onBookmarks = { viewModel.navigateTo(AppScreen.BOOKMARKS) },
                        onDownloads = { viewModel.navigateTo(AppScreen.DOWNLOADS) },
                        onTabs = { viewModel.navigateTo(AppScreen.TABS) },
                        onMenu = { viewModel.setMenuVisible(true) }
                    )
                }

                // Fullscreen HTML5 Video CustomView container
                customVideoView?.let { (videoView, _) ->
                    Box(Modifier.fillMaxSize().background(Color.Black)) {
                        AndroidView(
                            factory = { ctx ->
                                FrameLayout(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    (videoView.parent as? ViewGroup)?.removeView(videoView)
                                    addView(videoView)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // Modals & Overlays
            if (menuVisible) {
                BrowserMenuSheet(
                    isDesktopMode = activeTab.isDesktopMode,
                    onHistory = { viewModel.navigateTo(AppScreen.HISTORY) },
                    onNewIncognito = { viewModel.setMenuVisible(false); viewModel.openNewTab(isIncognito = true) },
                    onTranslation = { viewModel.navigateTo(AppScreen.TRANSLATION_CENTER) },
                    onQrScanner = { viewModel.navigateTo(AppScreen.QR_SCANNER) },
                    onQrGenerate = {
                        viewModel.setMenuVisible(false)
                        if (!activeTab.isHome) viewModel.setQrDialogUrl(activeTab.url)
                        else viewModel.emitToast("Open a webpage first")
                    },
                    onReaderMode = { viewModel.setMenuVisible(false); viewModel.openReaderMode() },
                    onSelectionAssistant = { viewModel.setMenuVisible(false); viewModel.inspectSelectedText() },
                    onFindInPage = { viewModel.setMenuVisible(false); viewModel.setFindInPageVisible(true) },
                    onDesktopToggle = { viewModel.setMenuVisible(false); viewModel.toggleDesktopMode() },
                    onFullScreen = { viewModel.setMenuVisible(false); viewModel.toggleFullScreenUi() },
                    onPip = { viewModel.setMenuVisible(false); onRequestPip() },
                    onScreenshot = { viewModel.setMenuVisible(false); viewModel.captureAndSaveScreenshot() },
                    onSaveOffline = { viewModel.setMenuVisible(false); viewModel.savePageOffline() },
                    onSettings = { viewModel.navigateTo(AppScreen.SETTINGS) },
                    onAbout = { viewModel.navigateTo(AppScreen.ABOUT) },
                    onDismiss = { viewModel.setMenuVisible(false) }
                )
            }

            sslWarning?.let { warning ->
                SslErrorDialog(
                    warning = warning,
                    onGoBack = {
                        viewModel.dismissSslWarning()
                        viewModel.goBack()
                    }
                )
            }

            qrDialogUrl?.let { url ->
                QrGeneratorDialog(
                    url = url,
                    onDismiss = { viewModel.setQrDialogUrl(null) },
                    onShare = { viewModel.shareUrl(url, activeTab.title) }
                )
            }

            readerContent?.let { content ->
                ReaderModeDialog(
                    content = content,
                    onReadAloud = { viewModel.readTextAloud(it, activeTab.detectedLanguage.ifBlank { "en" }) },
                    onDismiss = { viewModel.stopSpeaking(); viewModel.dismissReaderMode() }
                )
            }

            selectionTool?.let { st ->
                SelectionToolDialog(
                    state = st,
                    onSpeak = { text, lang -> viewModel.readTextAloud(text, lang) },
                    onDismiss = { viewModel.stopSpeaking(); viewModel.dismissSelectionTool() }
                )
            }

            if (pageInfoVisible) {
                PageInfoDialog(
                    tab = activeTab,
                    onClearCookies = { viewModel.clearBrowsingData(history = false, cookies = true, cache = false, storage = false) },
                    onDismiss = { viewModel.setPageInfoVisible(false) }
                )
            }

            if (translationState.audioCaptureNoteVisible) {
                AlertDialog(
                    onDismissRequest = { viewModel.dismissAudioCaptureNote() },
                    title = { Text("Audio Capture & Dubbing Notice") },
                    text = {
                        Text(
                            "Android limits universal playback audio capture (MediaProjection policies), and DRM-protected videos cannot be captured. For reliable Hindi dubbing, Shubham Browser uses accessible HTML5 captions/text tracks first, or SpeechRecognizer microphone listening as a fallback.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    confirmButton = {
                        Button(onClick = { viewModel.dismissAudioCaptureNote() }) {
                            Text("Understood")
                        }
                    }
                )
            }

            geoPromptOrigin?.let { origin ->
                AlertDialog(
                    onDismissRequest = { viewModel.respondGeoPrompt(false, false) },
                    title = { Text("Location Permission") },
                    text = { Text("$origin wants to access your device location.") },
                    dismissButton = {
                        TextButton(onClick = { viewModel.respondGeoPrompt(false, true) }) { Text("Block") }
                    },
                    confirmButton = {
                        Button(onClick = { viewModel.respondGeoPrompt(true, true) }) { Text("Allow") }
                    }
                )
            }
        }
    }
}

@Composable
private fun LiquidBottomNavBar(
    currentScreen: AppScreen,
    tabCount: Int,
    onHome: () -> Unit,
    onBookmarks: () -> Unit,
    onDownloads: () -> Unit,
    onTabs: () -> Unit,
    onMenu: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(26.dp),
        alphaBoost = 0.28f,
        elevation = 14.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavBarItem(
                label = "Home",
                selected = currentScreen == AppScreen.BROWSER,
                selectedIcon = { Icon(Icons.Rounded.Home, "Home", tint = MaterialTheme.colorScheme.primary) },
                unselectedIcon = { Icon(Icons.Outlined.Home, "Home", tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                onClick = onHome,
                testTag = "nav_home"
            )
            NavBarItem(
                label = "Bookmarks",
                selected = currentScreen == AppScreen.BOOKMARKS,
                selectedIcon = { Icon(Icons.Rounded.Bookmark, "Bookmarks", tint = MaterialTheme.colorScheme.primary) },
                unselectedIcon = { Icon(Icons.Outlined.BookmarkBorder, "Bookmarks", tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                onClick = onBookmarks,
                testTag = "nav_bookmarks"
            )
            NavBarItem(
                label = "Downloads",
                selected = currentScreen == AppScreen.DOWNLOADS,
                selectedIcon = { Icon(Icons.Rounded.Download, "Downloads", tint = MaterialTheme.colorScheme.primary) },
                unselectedIcon = { Icon(Icons.Outlined.Download, "Downloads", tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                onClick = onDownloads,
                testTag = "nav_downloads"
            )
            val tabsSelected = currentScreen == AppScreen.TABS
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onTabs)
                    .testTag("nav_tabs"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .border(
                            width = 2.dp,
                            color = if (tabsSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            shape = RoundedCornerShape(6.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tabCount.coerceAtMost(99).toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (tabsSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Tabs",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (tabsSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            NavBarItem(
                label = "Menu",
                selected = false,
                selectedIcon = { Icon(Icons.Rounded.Menu, "Menu", tint = MaterialTheme.colorScheme.primary) },
                unselectedIcon = { Icon(Icons.Outlined.Menu, "Menu", tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                onClick = onMenu,
                testTag = "nav_menu"
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.NavBarItem(
    label: String,
    selected: Boolean,
    selectedIcon: @Composable () -> Unit,
    unselectedIcon: @Composable () -> Unit,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (selected) selectedIcon() else unselectedIcon()
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
