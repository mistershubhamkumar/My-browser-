package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.settings.BrowserPreferences
import com.example.speech.TtsVoiceInfo
import com.example.translation.CaptureSource
import com.example.translation.SupportedLanguages
import com.example.translation.TranslationMode
import com.example.translation.TranslationUiState
import com.example.translation.TranslatorStatus
import com.example.ui.theme.GlassCard
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@Composable
fun LiveSubtitleOverlay(
    state: TranslationUiState,
    prefs: BrowserPreferences,
    modifier: Modifier = Modifier
) {
    val show = state.mode != TranslationMode.ORIGINAL &&
        (state.currentTranslatedText.isNotBlank() || state.currentSourceText.isNotBlank() || state.status == TranslatorStatus.ACTIVE)
    AnimatedVisibility(
        visible = show,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        val textColor = try {
            Color(AndroidColor.parseColor(prefs.subtitleColorHex))
        } catch (_: Exception) {
            Color.White
        }
        val bgColor = Color.Black.copy(alpha = prefs.subtitleBgOpacity.coerceIn(0.2f, 0.95f))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgColor)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val dotColor = when (state.status) {
                        TranslatorStatus.ACTIVE -> StatusSuccess
                        TranslatorStatus.PREPARING_MODEL -> StatusWarning
                        TranslatorStatus.ERROR -> StatusError
                        else -> MaterialTheme.colorScheme.outline
                    }
                    Box(Modifier.size(7.dp).clip(CircleShape).background(dotColor))
                    Text(
                        text = if (state.lastLatencyMs > 0) {
                            "${state.mode.label} • ${SupportedLanguages.labelForCode(state.targetLangCode)} • ${state.lastLatencyMs} ms"
                        } else {
                            "${state.mode.label} • ${SupportedLanguages.labelForCode(state.targetLangCode)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
                Spacer(Modifier.height(4.dp))
                val mainLine = state.currentTranslatedText.ifBlank {
                    state.currentSourceText.ifBlank { state.statusMessage }
                }
                Text(
                    text = mainLine,
                    color = textColor,
                    fontSize = prefs.subtitleFontSizeSp.coerceIn(12f, 28f).sp,
                    lineHeight = (prefs.subtitleFontSizeSp * 1.32f).sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                if (state.currentTranslatedText.isNotBlank() && state.currentSourceText.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = state.currentSourceText,
                        color = Color.White.copy(alpha = 0.68f),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FloatingTranslatorPanel(
    state: TranslationUiState,
    prefs: BrowserPreferences,
    voices: List<TtsVoiceInfo>,
    selectedVoiceName: String,
    onModeSelected: (TranslationMode) -> Unit,
    onCaptureSourceSelected: (CaptureSource) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onClearSubtitles: () -> Unit,
    onVoiceSpeedSelected: (Float) -> Unit,
    onOpenFullCenter: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = state.isPanelVisible,
        enter = fadeIn() + scaleIn(initialScale = 0.92f),
        exit = fadeOut() + scaleOut(targetScale = 0.92f),
        modifier = modifier
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 14.dp)
                .testTag("floating_translator_panel"),
            shape = RoundedCornerShape(26.dp),
            alphaBoost = 0.25f,
            elevation = 16.dp,
            borderHighlight = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "AI VIDEO TRANSLATOR",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${SupportedLanguages.labelForCode(state.sourceLangCode)} → ${SupportedLanguages.labelForCode(state.targetLangCode)} (On-Device)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onOpenFullCenter, modifier = Modifier.testTag("open_translator_center_btn")) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Translator settings", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_translator_panel_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close panel", modifier = Modifier.size(20.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TranslationMode.entries.forEach { mode ->
                        val selected = state.mode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onModeSelected(mode) },
                            label = { Text(mode.label, maxLines = 1) },
                            leadingIcon = {
                                val icon = when (mode) {
                                    TranslationMode.ORIGINAL -> Icons.Rounded.AutoAwesome
                                    TranslationMode.SUBTITLES -> Icons.Rounded.Subtitles
                                    TranslationMode.DUBBING -> Icons.Rounded.RecordVoiceOver
                                }
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.weight(1f).testTag("translator_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("Input Source", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.captureSource == CaptureSource.AUTO_CAPTIONS,
                        onClick = { onCaptureSourceSelected(CaptureSource.AUTO_CAPTIONS) },
                        label = { Text("Captions") },
                        leadingIcon = { Icon(Icons.Rounded.ClosedCaption, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = state.captureSource == CaptureSource.MICROPHONE,
                        onClick = { onCaptureSourceSelected(CaptureSource.MICROPHONE) },
                        label = { Text("Microphone") },
                        leadingIcon = { Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }

                if (state.mode == TranslationMode.DUBBING) {
                    Spacer(Modifier.height(8.dp))
                    val activeVoice = voices.firstOrNull { it.name == selectedVoiceName }?.displayLabel
                        ?: "Default Hindi female voice (when installed)"
                    Text(
                        text = "Voice: $activeVoice",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { speed ->
                            FilterChip(
                                selected = prefs.voiceSpeed == speed,
                                onClick = { onVoiceSpeedSelected(speed) },
                                label = { Text("${speed}x") }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.status == TranslatorStatus.PREPARING_MODEL) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = state.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (state.status) {
                        TranslatorStatus.ACTIVE -> {
                            OutlinedButton(
                                onClick = onPause,
                                modifier = Modifier.weight(1f).testTag("translator_pause_btn")
                            ) {
                                Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PAUSE")
                            }
                            Button(
                                onClick = onStop,
                                colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                                modifier = Modifier.weight(1f).testTag("translator_stop_btn")
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("STOP")
                            }
                        }
                        TranslatorStatus.PAUSED -> {
                            Button(
                                onClick = onResume,
                                modifier = Modifier.weight(1f).testTag("translator_resume_btn")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("RESUME")
                            }
                            OutlinedButton(
                                onClick = onStop,
                                modifier = Modifier.weight(1f).testTag("translator_stop_btn")
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("STOP")
                            }
                        }
                        else -> {
                            Button(
                                onClick = onStart,
                                modifier = Modifier.weight(1f).testTag("translator_start_btn")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("START")
                            }
                            TextButton(onClick = onClearSubtitles) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }
        }
    }
}
