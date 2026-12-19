package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.database.SubtitleLogEntity
import com.example.settings.BrowserPreferences
import com.example.speech.TtsVoiceInfo
import com.example.translation.CaptureSource
import com.example.translation.SupportedLanguages
import com.example.translation.TranslationMode
import com.example.translation.TranslationUiState
import com.example.translation.TranslatorStatus
import com.example.ui.theme.GlassCard
import com.example.ui.theme.StatusSuccess
import com.example.utils.UrlUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TranslationCenterScreen(
    state: TranslationUiState,
    prefs: BrowserPreferences,
    voices: List<TtsVoiceInfo>,
    selectedVoiceName: String,
    subtitleLogs: List<SubtitleLogEntity>,
    isOnDeviceSpeechAvailable: Boolean,
    onModeChanged: (TranslationMode) -> Unit,
    onSourceChanged: (CaptureSource) -> Unit,
    onLanguagesChanged: (String, String) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onDownloadModel: (String) -> Unit,
    onDeleteModel: (String) -> Unit,
    onSelectVoice: (String) -> Unit,
    onTestVoice: () -> Unit,
    onVoiceSpeedChanged: (Float) -> Unit,
    onPrefFloat: (String, Float) -> Unit,
    onPrefString: (String, String) -> Unit,
    onPrefBool: (String, Boolean) -> Unit,
    onClearLogs: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var showTargetPicker by remember { mutableStateOf(false) }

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
                Text("Video Translator Hub", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            }
        }

        // Mode & Engine control
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Translate, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("On-Device Translation Engine", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "${SupportedLanguages.labelForCode(state.sourceLangCode)} → ${SupportedLanguages.labelForCode(state.targetLangCode)} • Speech: ${if (isOnDeviceSpeechAvailable) "On-device ready" else "System recognizer"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TranslationMode.entries.forEach { m ->
                            FilterChip(
                                selected = state.mode == m,
                                onClick = { onModeChanged(m) },
                                label = { Text(m.label) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CaptureSource.entries.forEach { src ->
                            FilterChip(
                                selected = state.captureSource == src,
                                onClick = { onSourceChanged(src) },
                                label = { Text(src.label) }
                            )
                        }
                    }
                    Text(
                        "Target language:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("hi", "bn", "ta", "te", "mr", "gu", "ur", "en", "es").forEach { code ->
                            val lang = SupportedLanguages.fromCode(code)
                            FilterChip(
                                selected = state.targetLangCode == code,
                                onClick = { onLanguagesChanged(state.sourceLangCode, code) },
                                label = { Text("${lang.displayName} (${lang.nativeName})") }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (state.status == TranslatorStatus.ACTIVE) {
                            Button(onClick = onStop, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Stop, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Stop Translator")
                            }
                        } else {
                            Button(onClick = onStart, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Start Now")
                            }
                        }
                    }
                }
            }
        }

        // Honest Android / WebView audio capture disclosure
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        "Audio Capture Note: Android restricts universal internal audio capture through MediaProjection policies, and DRM-protected streams cannot be captured. Shubham Browser uses accessible HTML5 video captions/text tracks first, with SpeechRecognizer microphone mode as an alternative. No fake translations are ever shown.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // TTS Voice Picker & Speed (Female Hindi Voice)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.RecordVoiceOver, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Voice Dubbing (Android TTS)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = onTestVoice) { Text("Test") }
                    }
                    Text("Speed", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { speed ->
                            FilterChip(
                                selected = prefs.voiceSpeed == speed,
                                onClick = { onVoiceSpeedChanged(speed) },
                                label = { Text("${speed}x") }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Lower video audio while dubbing", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = prefs.muteOriginalInDubbing,
                            onCheckedChange = { onPrefBool("mute_original", it) }
                        )
                    }
                    if (voices.isEmpty()) {
                        Text(
                            "No installed TTS voices found for ${SupportedLanguages.labelForCode(state.targetLangCode)}. Install Hindi voice data in Android Text-to-Speech settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        voices.take(8).forEach { v ->
                            FilterChip(
                                selected = v.name == selectedVoiceName,
                                onClick = { onSelectVoice(v.name) },
                                label = { Text(v.displayLabel) }
                            )
                        }
                    }
                }
            }
        }

        // Subtitle Customization
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Subtitle Customization", style = MaterialTheme.typography.titleMedium)
                    Text("Font size: ${prefs.subtitleFontSizeSp.toInt()} sp", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = prefs.subtitleFontSizeSp,
                        onValueChange = { onPrefFloat("sub_font_size", it) },
                        valueRange = 12f..26f
                    )
                    Text("Background opacity: ${(prefs.subtitleBgOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = prefs.subtitleBgOpacity,
                        onValueChange = { onPrefFloat("sub_bg_opacity", it) },
                        valueRange = 0.25f..0.95f
                    )
                    Text("Position", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("TOP", "CENTER", "BOTTOM").forEach { pos ->
                            FilterChip(
                                selected = prefs.subtitlePosition == pos,
                                onClick = { onPrefString("sub_position", pos) },
                                label = { Text(pos) }
                            )
                        }
                    }
                    Text("Text Color", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("#FFFFFF" to "White", "#FDE047" to "Yellow", "#67E8F9" to "Cyan", "#86EFAC" to "Mint").forEach { (hex, label) ->
                            FilterChip(
                                selected = prefs.subtitleColorHex == hex,
                                onClick = { onPrefString("sub_color_hex", hex) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // Offline ML Kit Models Manager
        item {
            Text(
                "Offline ML Kit Translation Models",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                "Initial download needs internet (~30 MB/model). Translation works fully offline afterwards.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(SupportedLanguages.all.take(12), key = { it.code }) { lang ->
            val downloaded = state.downloadedModelCodes.contains(lang.mlKitCode)
            val downloading = state.downloadingModelCodes.contains(lang.code)
            GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${lang.displayName} (${lang.nativeName})", style = MaterialTheme.typography.titleSmall)
                        Text(
                            when {
                                downloading -> "Downloading offline model..."
                                downloaded -> "Installed • Offline ready"
                                else -> "Not downloaded"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (downloaded) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    when {
                        downloading -> CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        downloaded -> {
                            Icon(Icons.Rounded.CheckCircle, null, tint = StatusSuccess, modifier = Modifier.size(20.dp))
                            IconButton(onClick = { onDeleteModel(lang.code) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete ${lang.displayName} model")
                            }
                        }
                        else -> IconButton(onClick = { onDownloadModel(lang.code) }) {
                            Icon(Icons.Rounded.Download, contentDescription = "Download ${lang.displayName} model")
                        }
                    }
                }
            }
        }

        // Subtitle History
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Subtitle History (${subtitleLogs.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (subtitleLogs.isNotEmpty()) {
                    IconButton(onClick = onClearLogs) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear subtitle history")
                    }
                }
            }
        }
        items(subtitleLogs.take(25), key = { it.id }) { log ->
            GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(log.translatedText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(log.sourceText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${UrlUtils.extractDomain(log.videoUrl)} • ${log.mode} • ${log.latencyMs} ms • ${UrlUtils.formatTime(log.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
