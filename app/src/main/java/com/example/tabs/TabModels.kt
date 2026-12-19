package com.example.tabs

import android.graphics.Bitmap
import java.util.UUID

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val url: String = "",
    val title: String = "New Tab",
    val groupName: String = "Default",
    val isIncognito: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isSecure: Boolean = true,
    val hasVideo: Boolean = false,
    val detectedLanguage: String = "",
    val trackersBlocked: Int = 0,
    val errorMessage: String? = null,
    val thumbnail: Bitmap? = null,
    val lastAccessedAt: Long = System.currentTimeMillis()
) {
    val isHome: Boolean get() = url.isBlank() || url == "about:home"
}

data class ClosedTabRecord(
    val url: String,
    val title: String,
    val groupName: String,
    val isDesktopMode: Boolean
)
