package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.database.SitePermissionEntity
import com.example.settings.BrowserPreferences
import com.example.settings.SearchEngine
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.GlassCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: BrowserPreferences,
    sitePermissions: List<SitePermissionEntity>,
    onStringPref: (String, String) -> Unit,
    onBoolPref: (String, Boolean) -> Unit,
    onFloatPref: (String, Float) -> Unit,
    onIntPref: (String, Int) -> Unit,
    onClearData: (history: Boolean, cookies: Boolean, cache: Boolean, storage: Boolean) -> Unit,
    onDeleteSitePerm: (String) -> Unit,
    onOpenTranslationCenter: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var weatherCityInput by remember(prefs.weatherCity) { mutableStateOf(prefs.weatherCity) }
    var homepageInput by remember(prefs.homepageUrl) { mutableStateOf(prefs.homepageUrl) }

    // Zero-permission Android Photo Picker for custom wallpaper
    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onStringPref("custom_wallpaper_uri", uri.toString())
            onStringPref("wallpaper_mode", "CUSTOM")
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Settings", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            }
        }

        // GENERAL
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("General", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Default Search Engine", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SearchEngine.entries.forEach { e ->
                            FilterChip(
                                selected = prefs.searchEngineId == e.id,
                                onClick = { onStringPref("search_engine", e.id) },
                                label = { Text(e.displayName) }
                            )
                        }
                    }
                    Text("Startup Behavior", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("HOME" to "New Tab", "RESTORE_TABS" to "Restore Tabs", "HOMEPAGE_URL" to "Custom URL").forEach { (id, label) ->
                            FilterChip(
                                selected = prefs.startupBehavior == id,
                                onClick = { onStringPref("startup_behavior", id) },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = homepageInput,
                        onValueChange = { homepageInput = it },
                        label = { Text("Custom Homepage URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            OutlinedButton(onClick = { onStringPref("homepage_url", homepageInput.trim()) }) {
                                Text("Save")
                            }
                        }
                    )
                    Text("Download folder: ${prefs.downloadLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // APPEARANCE & LIQUID GLASS
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Appearance & Liquid Glass", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Theme", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark").forEach { (id, label) ->
                            FilterChip(
                                selected = prefs.themeMode == id,
                                onClick = { onStringPref("theme_mode", id) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text("Accent Color", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AccentPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = prefs.accentId == preset.id,
                                onClick = { onStringPref("accent_id", preset.id) },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                    Text("Wallpaper", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("AUTO" to "Auto", "AURORA" to "Aurora", "FROST" to "Frost", "OCEAN" to "Ocean", "MINIMAL" to "Minimal").forEach { (id, label) ->
                            FilterChip(
                                selected = prefs.wallpaperMode == id,
                                onClick = { onStringPref("wallpaper_mode", id) },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    ) {
                        Icon(Icons.Rounded.Wallpaper, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Custom Wallpaper")
                    }
                    Text("Liquid Glass intensity: ${(prefs.glassIntensity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                    Slider(value = prefs.glassIntensity, onValueChange = { onFloatPref("glass_intensity", it) }, valueRange = 0.15f..1.0f)
                    Text("UI font scale: ${(prefs.fontScale * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                    Slider(value = prefs.fontScale, onValueChange = { onFloatPref("font_scale", it) }, valueRange = 0.85f..1.25f)
                    Text("Address Bar Position", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("TOP" to "Top", "BOTTOM" to "Bottom").forEach { (id, label) ->
                            FilterChip(
                                selected = prefs.toolbarPosition == id,
                                onClick = { onStringPref("toolbar_pos", id) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // HOMEPAGE CARDS
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Homepage Cards", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    PrefSwitchRow("Show Greeting", prefs.showGreeting) { onBoolPref("show_greeting", it) }
                    PrefSwitchRow("Show Quick Shortcuts", prefs.showShortcuts) { onBoolPref("show_shortcuts", it) }
                    PrefSwitchRow("Show Recently Visited", prefs.showRecentSites) { onBoolPref("show_recent", it) }
                    PrefSwitchRow("Show Bookmarks Card", prefs.showBookmarksCard) { onBoolPref("show_bookmarks_card", it) }
                    PrefSwitchRow("Show Downloads Card", prefs.showDownloadsCard) { onBoolPref("show_downloads_card", it) }
                    PrefSwitchRow("Show Weather Shortcut", prefs.showWeatherCard) { onBoolPref("show_weather_card", it) }
                    if (prefs.showWeatherCard) {
                        OutlinedTextField(
                            value = weatherCityInput,
                            onValueChange = { weatherCityInput = it },
                            label = { Text("City for Weather Shortcut") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                OutlinedButton(onClick = { onStringPref("weather_city", weatherCityInput.trim()) }) {
                                    Text("Set")
                                }
                            }
                        )
                    }
                }
            }
        }

        // PRIVACY & PERMISSIONS
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Privacy & Security", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    PrefSwitchRow("Tracking Protection", prefs.trackingProtection) { onBoolPref("tracking_protection", it) }
                    PrefSwitchRow("Block Pop-ups", prefs.blockPopups) { onBoolPref("block_popups", it) }
                    PrefSwitchRow("Allow Third-Party Cookies", prefs.thirdPartyCookies) { onBoolPref("third_party_cookies", it) }
                    PrefSwitchRow("Safe Browsing", prefs.safeBrowsing) { onBoolPref("safe_browsing", it) }
                    PrefSwitchRow("Allow Camera for Sites", prefs.allowCameraGlobal) { onBoolPref("allow_camera", it) }
                    PrefSwitchRow("Allow Microphone for Sites", prefs.allowMicGlobal) { onBoolPref("allow_mic", it) }
                    PrefSwitchRow("Allow Location for Sites", prefs.allowLocationGlobal) { onBoolPref("allow_location", it) }
                    PrefSwitchRow("Allow Notifications", prefs.allowNotificationsGlobal) { onBoolPref("allow_notif", it) }
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { onClearData(true, true, true, true) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Clear History, Cache, Cookies & Storage")
                    }
                }
            }
        }

        // Site permissions list if any
        if (sitePermissions.isNotEmpty()) {
            items(sitePermissions, key = { it.origin }) { perm ->
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(perm.origin, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Cam: ${perm.allowCamera} • Mic: ${perm.allowMicrophone} • Loc: ${perm.allowLocation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteSitePerm(perm.origin) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Reset site permissions")
                        }
                    }
                }
            }
        }

        // TRANSLATION & ADVANCED
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Translation & Advanced", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    OutlinedButton(onClick = onOpenTranslationCenter, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Video Translator & Offline Models")
                    }
                    PrefSwitchRow("Enable JavaScript", prefs.javaScriptEnabled) { onBoolPref("js_enabled", it) }
                    PrefSwitchRow("Desktop Mode by Default", prefs.desktopModeDefault) { onBoolPref("desktop_default", it) }
                    Text("Webpage text zoom: ${prefs.textZoomPercent}%", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = prefs.textZoomPercent.toFloat(),
                        onValueChange = { onIntPref("text_zoom", it.toInt()) },
                        valueRange = 75f..150f
                    )
                }
            }
        }
    }
}

@Composable
private fun PrefSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
