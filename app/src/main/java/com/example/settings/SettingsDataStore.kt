package com.example.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "shubham_browser_prefs")

enum class SearchEngine(val id: String, val displayName: String, val searchTemplate: String, val shortCode: String) {
    GOOGLE("google", "Google", "https://www.google.com/search?q=%s", "G"),
    DUCKDUCKGO("ddg", "DuckDuckGo", "https://duckduckgo.com/?q=%s", "D"),
    BRAVE("brave", "Brave Search", "https://search.brave.com/search?q=%s", "B"),
    BING("bing", "Bing", "https://www.bing.com/search?q=%s", "M"),
    WIKIPEDIA("wiki", "Wikipedia", "https://en.wikipedia.org/w/index.php?search=%s", "W");

    companion object {
        fun fromId(id: String): SearchEngine = entries.firstOrNull { it.id == id } ?: GOOGLE
    }
}

data class BrowserPreferences(
    // General
    val searchEngineId: String = SearchEngine.GOOGLE.id,
    val homepageUrl: String = "",
    val startupBehavior: String = "HOME", // HOME, RESTORE_TABS, BLANK
    val downloadLabel: String = "Device Downloads/ShubhamBrowser",
    // Appearance
    val themeMode: String = "SYSTEM", // SYSTEM, LIGHT, DARK
    val accentId: String = "cyan",
    val glassIntensity: Float = 0.65f,
    val fontScale: Float = 1.0f,
    val toolbarPosition: String = "TOP", // TOP, BOTTOM
    val wallpaperMode: String = "AUTO", // AUTO, AURORA, FROST, OCEAN, MINIMAL, CUSTOM
    val customWallpaperUri: String? = null,
    // Homepage cards
    val showGreeting: Boolean = true,
    val showShortcuts: Boolean = true,
    val showRecentSites: Boolean = true,
    val showBookmarksCard: Boolean = true,
    val showDownloadsCard: Boolean = true,
    val showWeatherCard: Boolean = false,
    val weatherCity: String = "",
    // Privacy & Security
    val trackingProtection: Boolean = true,
    val blockPopups: Boolean = true,
    val thirdPartyCookies: Boolean = false,
    val safeBrowsing: Boolean = true,
    val clearHistoryOnExit: Boolean = false,
    val allowCameraGlobal: Boolean = true,
    val allowMicGlobal: Boolean = true,
    val allowLocationGlobal: Boolean = false,
    val allowNotificationsGlobal: Boolean = true,
    // Advanced WebView
    val javaScriptEnabled: Boolean = true,
    val desktopModeDefault: Boolean = false,
    val textZoomPercent: Int = 100,
    // Translation & Dubbing
    val sourceLanguageCode: String = "en",
    val targetLanguageCode: String = "hi",
    val subtitleFontSizeSp: Float = 16f,
    val subtitlePosition: String = "BOTTOM", // TOP, CENTER, BOTTOM
    val subtitleBgOpacity: Float = 0.72f,
    val subtitleColorHex: String = "#FFFFFF",
    val voiceSpeed: Float = 1.0f,
    val preferredTtsVoiceName: String = "",
    val muteOriginalInDubbing: Boolean = true
) {
    val searchEngine: SearchEngine get() = SearchEngine.fromId(searchEngineId)
}

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val HOMEPAGE_URL = stringPreferencesKey("homepage_url")
        val STARTUP_BEHAVIOR = stringPreferencesKey("startup_behavior")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_ID = stringPreferencesKey("accent_id")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val TOOLBAR_POS = stringPreferencesKey("toolbar_pos")
        val WALLPAPER_MODE = stringPreferencesKey("wallpaper_mode")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val SHOW_GREETING = booleanPreferencesKey("show_greeting")
        val SHOW_SHORTCUTS = booleanPreferencesKey("show_shortcuts")
        val SHOW_RECENT = booleanPreferencesKey("show_recent")
        val SHOW_BOOKMARKS_CARD = booleanPreferencesKey("show_bookmarks_card")
        val SHOW_DOWNLOADS_CARD = booleanPreferencesKey("show_downloads_card")
        val SHOW_WEATHER_CARD = booleanPreferencesKey("show_weather_card")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val TRACKING_PROTECTION = booleanPreferencesKey("tracking_protection")
        val BLOCK_POPUPS = booleanPreferencesKey("block_popups")
        val THIRD_PARTY_COOKIES = booleanPreferencesKey("third_party_cookies")
        val SAFE_BROWSING = booleanPreferencesKey("safe_browsing")
        val CLEAR_ON_EXIT = booleanPreferencesKey("clear_on_exit")
        val ALLOW_CAMERA = booleanPreferencesKey("allow_camera")
        val ALLOW_MIC = booleanPreferencesKey("allow_mic")
        val ALLOW_LOCATION = booleanPreferencesKey("allow_location")
        val ALLOW_NOTIF = booleanPreferencesKey("allow_notif")
        val JS_ENABLED = booleanPreferencesKey("js_enabled")
        val DESKTOP_DEFAULT = booleanPreferencesKey("desktop_default")
        val TEXT_ZOOM = intPreferencesKey("text_zoom")
        val SOURCE_LANG = stringPreferencesKey("source_lang")
        val TARGET_LANG = stringPreferencesKey("target_lang")
        val SUB_FONT_SIZE = floatPreferencesKey("sub_font_size")
        val SUB_POSITION = stringPreferencesKey("sub_position")
        val SUB_BG_OPACITY = floatPreferencesKey("sub_bg_opacity")
        val SUB_COLOR_HEX = stringPreferencesKey("sub_color_hex")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val TTS_VOICE_NAME = stringPreferencesKey("tts_voice_name")
        val MUTE_ORIGINAL = booleanPreferencesKey("mute_original")
    }

    val preferences: Flow<BrowserPreferences> = context.settingsDataStore.data.map { p ->
        BrowserPreferences(
            searchEngineId = p[Keys.SEARCH_ENGINE] ?: SearchEngine.GOOGLE.id,
            homepageUrl = p[Keys.HOMEPAGE_URL] ?: "",
            startupBehavior = p[Keys.STARTUP_BEHAVIOR] ?: "HOME",
            themeMode = p[Keys.THEME_MODE] ?: "SYSTEM",
            accentId = p[Keys.ACCENT_ID] ?: "cyan",
            glassIntensity = p[Keys.GLASS_INTENSITY] ?: 0.65f,
            fontScale = p[Keys.FONT_SCALE] ?: 1.0f,
            toolbarPosition = p[Keys.TOOLBAR_POS] ?: "TOP",
            wallpaperMode = p[Keys.WALLPAPER_MODE] ?: "AUTO",
            customWallpaperUri = p[Keys.CUSTOM_WALLPAPER_URI],
            showGreeting = p[Keys.SHOW_GREETING] ?: true,
            showShortcuts = p[Keys.SHOW_SHORTCUTS] ?: true,
            showRecentSites = p[Keys.SHOW_RECENT] ?: true,
            showBookmarksCard = p[Keys.SHOW_BOOKMARKS_CARD] ?: true,
            showDownloadsCard = p[Keys.SHOW_DOWNLOADS_CARD] ?: true,
            showWeatherCard = p[Keys.SHOW_WEATHER_CARD] ?: false,
            weatherCity = p[Keys.WEATHER_CITY] ?: "",
            trackingProtection = p[Keys.TRACKING_PROTECTION] ?: true,
            blockPopups = p[Keys.BLOCK_POPUPS] ?: true,
            thirdPartyCookies = p[Keys.THIRD_PARTY_COOKIES] ?: false,
            safeBrowsing = p[Keys.SAFE_BROWSING] ?: true,
            clearHistoryOnExit = p[Keys.CLEAR_ON_EXIT] ?: false,
            allowCameraGlobal = p[Keys.ALLOW_CAMERA] ?: true,
            allowMicGlobal = p[Keys.ALLOW_MIC] ?: true,
            allowLocationGlobal = p[Keys.ALLOW_LOCATION] ?: false,
            allowNotificationsGlobal = p[Keys.ALLOW_NOTIF] ?: true,
            javaScriptEnabled = p[Keys.JS_ENABLED] ?: true,
            desktopModeDefault = p[Keys.DESKTOP_DEFAULT] ?: false,
            textZoomPercent = p[Keys.TEXT_ZOOM] ?: 100,
            sourceLanguageCode = p[Keys.SOURCE_LANG] ?: "en",
            targetLanguageCode = p[Keys.TARGET_LANG] ?: "hi",
            subtitleFontSizeSp = p[Keys.SUB_FONT_SIZE] ?: 16f,
            subtitlePosition = p[Keys.SUB_POSITION] ?: "BOTTOM",
            subtitleBgOpacity = p[Keys.SUB_BG_OPACITY] ?: 0.72f,
            subtitleColorHex = p[Keys.SUB_COLOR_HEX] ?: "#FFFFFF",
            voiceSpeed = p[Keys.VOICE_SPEED] ?: 1.0f,
            preferredTtsVoiceName = p[Keys.TTS_VOICE_NAME] ?: "",
            muteOriginalInDubbing = p[Keys.MUTE_ORIGINAL] ?: true
        )
    }

    suspend fun updateString(keyName: String, value: String) {
        context.settingsDataStore.edit { p ->
            when (keyName) {
                "search_engine" -> p[Keys.SEARCH_ENGINE] = value
                "homepage_url" -> p[Keys.HOMEPAGE_URL] = value
                "startup_behavior" -> p[Keys.STARTUP_BEHAVIOR] = value
                "theme_mode" -> p[Keys.THEME_MODE] = value
                "accent_id" -> p[Keys.ACCENT_ID] = value
                "toolbar_pos" -> p[Keys.TOOLBAR_POS] = value
                "wallpaper_mode" -> p[Keys.WALLPAPER_MODE] = value
                "custom_wallpaper_uri" -> p[Keys.CUSTOM_WALLPAPER_URI] = value
                "weather_city" -> p[Keys.WEATHER_CITY] = value
                "source_lang" -> p[Keys.SOURCE_LANG] = value
                "target_lang" -> p[Keys.TARGET_LANG] = value
                "sub_position" -> p[Keys.SUB_POSITION] = value
                "sub_color_hex" -> p[Keys.SUB_COLOR_HEX] = value
                "tts_voice_name" -> p[Keys.TTS_VOICE_NAME] = value
            }
        }
    }

    suspend fun updateBoolean(keyName: String, value: Boolean) {
        context.settingsDataStore.edit { p ->
            when (keyName) {
                "show_greeting" -> p[Keys.SHOW_GREETING] = value
                "show_shortcuts" -> p[Keys.SHOW_SHORTCUTS] = value
                "show_recent" -> p[Keys.SHOW_RECENT] = value
                "show_bookmarks_card" -> p[Keys.SHOW_BOOKMARKS_CARD] = value
                "show_downloads_card" -> p[Keys.SHOW_DOWNLOADS_CARD] = value
                "show_weather_card" -> p[Keys.SHOW_WEATHER_CARD] = value
                "tracking_protection" -> p[Keys.TRACKING_PROTECTION] = value
                "block_popups" -> p[Keys.BLOCK_POPUPS] = value
                "third_party_cookies" -> p[Keys.THIRD_PARTY_COOKIES] = value
                "safe_browsing" -> p[Keys.SAFE_BROWSING] = value
                "clear_on_exit" -> p[Keys.CLEAR_ON_EXIT] = value
                "allow_camera" -> p[Keys.ALLOW_CAMERA] = value
                "allow_mic" -> p[Keys.ALLOW_MIC] = value
                "allow_location" -> p[Keys.ALLOW_LOCATION] = value
                "allow_notif" -> p[Keys.ALLOW_NOTIF] = value
                "js_enabled" -> p[Keys.JS_ENABLED] = value
                "desktop_default" -> p[Keys.DESKTOP_DEFAULT] = value
                "mute_original" -> p[Keys.MUTE_ORIGINAL] = value
            }
        }
    }

    suspend fun updateFloat(keyName: String, value: Float) {
        context.settingsDataStore.edit { p ->
            when (keyName) {
                "glass_intensity" -> p[Keys.GLASS_INTENSITY] = value
                "font_scale" -> p[Keys.FONT_SCALE] = value
                "sub_font_size" -> p[Keys.SUB_FONT_SIZE] = value
                "sub_bg_opacity" -> p[Keys.SUB_BG_OPACITY] = value
                "voice_speed" -> p[Keys.VOICE_SPEED] = value
            }
        }
    }

    suspend fun updateInt(keyName: String, value: Int) {
        context.settingsDataStore.edit { p ->
            when (keyName) {
                "text_zoom" -> p[Keys.TEXT_ZOOM] = value
            }
        }
    }
}
