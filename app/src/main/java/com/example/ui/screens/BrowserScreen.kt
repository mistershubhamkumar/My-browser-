package com.example.ui.screens

import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.browser.BrowserCallbacks
import com.example.browser.WebViewPool
import com.example.settings.BrowserPreferences
import com.example.speech.TtsVoiceInfo
import com.example.tabs.BrowserTab
import com.example.translation.CaptureSource
import com.example.translation.TranslationMode
import com.example.translation.TranslationUiState
import com.example.translation.TranslatorStatus
import com.example.ui.components.FindInPageBar
import com.example.ui.components.FloatingTranslatorPanel
import com.example.ui.components.LiveSubtitleOverlay
import com.example.ui.theme.GlassCard
import com.example.ui.theme.IncognitoPurple
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.utils.UrlUtils

@Composable
fun BrowserScreen(
    tab: BrowserTab,
    isBookmarked: Boolean,
    prefs: BrowserPreferences,
    webViewPool: WebViewPool,
    callbacks: BrowserCallbacks,
    translationState: TranslationUiState,
    voices: List<TtsVoiceInfo>,
    selectedVoiceName: String,
    findInPageVisible: Boolean,
    findMatchInfo: String,
    isFullScreenUi: Boolean,
    isVoiceSearching: Boolean,
    onSubmitUrl: (String) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
    onGoHome: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onCopyUrl: () -> Unit,
    onShowQr: () -> Unit,
    onShowPageInfo: () -> Unit,
    onVoiceSearch: () -> Unit,
    onExitFullScreen: () -> Unit,
    onFindQuery: (String) -> Unit,
    onFindNext: (Boolean) -> Unit,
    onCloseFind: () -> Unit,
    onToggleTranslatorPanel: () -> Unit,
    onTranslationMode: (TranslationMode) -> Unit,
    onCaptureSource: (CaptureSource) -> Unit,
    onStartTranslation: () -> Unit,
    onPauseTranslation: () -> Unit,
    onResumeTranslation: () -> Unit,
    onStopTranslation: () -> Unit,
    onClearSubtitles: () -> Unit,
    onVoiceSpeed: (Float) -> Unit,
    onOpenTranslatorCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var editingAddress by remember(tab.id) { mutableStateOf(false) }
    var addressInput by remember(tab.id, tab.url) { mutableStateOf(tab.url) }
    var barMenuExpanded by remember { mutableStateOf(false) }

    val addressBarContent: @Composable () -> Unit = {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("browser_address_bar"),
            shape = RoundedCornerShape(24.dp),
            alphaBoost = 0.22f,
            elevation = 8.dp
        ) {
            Column {
                if (editingAddress) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = addressInput,
                            onValueChange = { addressInput = it },
                            placeholder = { Text("Search or enter URL") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    editingAddress = false
                                    onSubmitUrl(addressInput)
                                }
                            ),
                            modifier = Modifier.weight(1f).testTag("address_bar_input")
                        )
                        IconButton(onClick = onVoiceSearch) {
                            Icon(
                                Icons.Rounded.Mic,
                                contentDescription = "Voice search",
                                tint = if (isVoiceSearching) StatusError else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editingAddress = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel editing")
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onGoHome, modifier = Modifier.testTag("browser_home_btn")) {
                            Icon(Icons.Rounded.Home, contentDescription = "Home", modifier = Modifier.size(20.dp))
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    addressInput = tab.url
                                    editingAddress = true
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when {
                                    tab.isIncognito -> Icons.Rounded.VisibilityOff
                                    tab.isSecure -> Icons.Rounded.Lock
                                    else -> Icons.Rounded.Public
                                },
                                contentDescription = "Security info",
                                tint = when {
                                    tab.isIncognito -> IncognitoPurple
                                    tab.isSecure -> StatusSuccess
                                    else -> StatusError
                                },
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable(onClick = onShowPageInfo)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = UrlUtils.extractDomain(tab.url).ifBlank { tab.url },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        IconButton(onClick = onToggleBookmark, modifier = Modifier.testTag("browser_bookmark_btn")) {
                            Icon(
                                if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Bookmark",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (tab.isLoading) {
                            IconButton(onClick = onStop) {
                                Icon(Icons.Rounded.Close, contentDescription = "Stop loading", modifier = Modifier.size(20.dp))
                            }
                        } else {
                            IconButton(onClick = onReload, modifier = Modifier.testTag("browser_reload_btn")) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Reload", modifier = Modifier.size(20.dp))
                            }
                        }

                        Box {
                            IconButton(onClick = { barMenuExpanded = true }) {
                                Icon(Icons.Rounded.Share, contentDescription = "URL actions", modifier = Modifier.size(19.dp))
                            }
                            DropdownMenu(expanded = barMenuExpanded, onDismissRequest = { barMenuExpanded = false }) {
                                DropdownMenuItem(
                                    text = { Text("Share URL") },
                                    leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                    onClick = { barMenuExpanded = false; onShare() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Copy URL") },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                    onClick = { barMenuExpanded = false; onCopyUrl() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Generate QR Code") },
                                    leadingIcon = { Icon(Icons.Rounded.QrCode2, null) },
                                    onClick = { barMenuExpanded = false; onShowQr() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Back") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) },
                                    onClick = { barMenuExpanded = false; onBack() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Forward") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, null) },
                                    onClick = { barMenuExpanded = false; onForward() }
                                )
                            }
                        }
                    }
                }
                if (tab.isLoading) {
                    LinearProgressIndicator(
                        progress = { (tab.progress.coerceIn(5, 100)) / 100f },
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.Transparent
                    )
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!isFullScreenUi && prefs.toolbarPosition == "TOP") {
            addressBarContent()
        }

        if (findInPageVisible) {
            FindInPageBar(
                matchInfo = findMatchInfo,
                onQueryChange = onFindQuery,
                onPrev = { onFindNext(false) },
                onNext = { onFindNext(true) },
                onClose = onCloseFind
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Real WebView kept alive per tab ID
            key(tab.id) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = {
                        webViewPool.getOrCreate(
                            context = context,
                            tabId = tab.id,
                            isIncognito = tab.isIncognito,
                            isDesktopMode = tab.isDesktopMode,
                            initialUrl = tab.url,
                            prefsProvider = { prefs },
                            callbacks = callbacks
                        ).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { wv: WebView ->
                        if (tab.url.startsWith("http") && wv.url.isNullOrBlank()) {
                            wv.loadUrl(tab.url)
                        }
                    }
                )
            }

            // Friendly error overlay if main frame failed
            if (tab.errorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f)),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(modifier = Modifier.padding(24.dp)) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.WifiOff, contentDescription = null, modifier = Modifier.size(48.dp), tint = StatusError)
                            Text("Unable to load page", style = MaterialTheme.typography.titleLarge)
                            Text(tab.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(onClick = onReload) { Text("Retry") }
                        }
                    }
                }
            }

            // Live Hindi Subtitle Overlay (positioned by user preference)
            val subtitleAlignment = when (prefs.subtitlePosition) {
                "TOP" -> Alignment.TopCenter
                "CENTER" -> Alignment.Center
                else -> Alignment.BottomCenter
            }
            LiveSubtitleOverlay(
                state = translationState,
                prefs = prefs,
                modifier = Modifier
                    .align(subtitleAlignment)
                    .padding(
                        start = 10.dp,
                        end = if (translationState.isPanelVisible) 10.dp else 80.dp,
                        top = 12.dp,
                        bottom = 22.dp
                    )
            )

            // Floating AI Video Translator Panel
            FloatingTranslatorPanel(
                state = translationState,
                prefs = prefs,
                voices = voices,
                selectedVoiceName = selectedVoiceName,
                onModeSelected = onTranslationMode,
                onCaptureSourceSelected = onCaptureSource,
                onStart = onStartTranslation,
                onPause = onPauseTranslation,
                onResume = onResumeTranslation,
                onStop = onStopTranslation,
                onClearSubtitles = onClearSubtitles,
                onVoiceSpeedSelected = onVoiceSpeed,
                onOpenFullCenter = onOpenTranslatorCenter,
                onDismiss = onToggleTranslatorPanel,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
            )

            // Floating Translator Trigger Button (highlighted when video detected or active)
            androidx.compose.animation.AnimatedVisibility(
                visible = !translationState.isPanelVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
            ) {
                FloatingActionButton(
                    onClick = onToggleTranslatorPanel,
                    shape = CircleShape,
                    containerColor = if (translationState.status == TranslatorStatus.ACTIVE || tab.hasVideo) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    },
                    contentColor = if (translationState.status == TranslatorStatus.ACTIVE || tab.hasVideo) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.testTag("video_translator_fab")
                ) {
                    Icon(Icons.Rounded.Translate, contentDescription = "AI Video Translator")
                }
            }

            if (isFullScreenUi) {
                Surface(
                    onClick = onExitFullScreen,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit fullscreen", tint = Color.White)
                    }
                }
            }
        }

        if (!isFullScreenUi && prefs.toolbarPosition == "BOTTOM") {
            addressBarContent()
        }
    }
}
