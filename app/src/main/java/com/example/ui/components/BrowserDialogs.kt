package com.example.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ReaderContent
import com.example.SelectionToolState
import com.example.browser.SslWarningState
import com.example.database.BookmarkEntity
import com.example.tabs.BrowserTab
import com.example.ui.theme.GlassCard
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.utils.QrUtils
import com.example.utils.UrlUtils

@Composable
fun QrGeneratorDialog(
    url: String,
    onDismiss: () -> Unit,
    onShare: () -> Unit
) {
    val qrBitmap = remember(url) { QrUtils.generateQrBitmap(url, 512) }
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            shape = RoundedCornerShape(26.dp),
            alphaBoost = 0.3f,
            elevation = 12.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Page QR Code", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    UrlUtils.extractDomain(url),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(16.dp))
                if (qrBitmap != null) {
                    Box(
                        modifier = Modifier
                            .size(210.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR code for $url",
                            modifier = Modifier.size(190.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Close")
                    }
                    Button(onClick = onShare, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            }
        }
    }
}

@Composable
fun SslErrorDialog(
    warning: SslWarningState,
    onGoBack: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onGoBack,
        icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = StatusError) },
        title = { Text("Connection is not secure") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Shubham Browser blocked ${UrlUtils.extractDomain(warning.url)} because its SSL certificate is invalid or untrusted.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "For your safety, invalid SSL certificates are never bypassed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onGoBack) {
                Text("Back to Safety")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderModeDialog(
    content: ReaderContent,
    onReadAloud: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            alphaBoost = 0.35f
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Reader Mode & Summary",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onReadAloud(content.summary.headlineSentences.joinToString(" ").ifBlank { content.body.take(700) }) }) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = "Read aloud")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                Text(
                    text = "${content.summary.wordCount} words • ~${content.summary.estimatedReadMinutes} min read (On-device)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("Smart Offline Summary", style = MaterialTheme.typography.labelLarge)
                        }
                        content.summary.headlineSentences.forEach { s ->
                            Text("• $s", style = MaterialTheme.typography.bodySmall)
                        }
                        if (content.summary.keyTerms.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                content.summary.keyTerms.forEach { term ->
                                    AssistChip(onClick = {}, label = { Text(term) })
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(content.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    content.body,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}

@Composable
fun SelectionToolDialog(
    state: SelectionToolState,
    onSpeak: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Selected Text Assistant") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = state.originalText,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                HorizontalDivider()
                Text("Hindi Translation (ML Kit On-Device)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                if (state.isTranslating) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(state.translatedText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
                HorizontalDivider()
                Text("Offline Explanation", style = MaterialTheme.typography.labelLarge)
                Text(state.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        dismissButton = {
            TextButton(onClick = { onSpeak(state.translatedText.ifBlank { state.originalText }, "hi") }) {
                Text("Read Hindi")
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun PageInfoDialog(
    tab: BrowserTab,
    onClearCookies: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                if (tab.isSecure) Icons.Rounded.Lock else Icons.Rounded.Security,
                contentDescription = null,
                tint = if (tab.isSecure) StatusSuccess else StatusError
            )
        },
        title = { Text(UrlUtils.extractDomain(tab.url).ifBlank { "Homepage" }) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Connection: ${if (tab.isSecure) "Encrypted HTTPS" else "Unencrypted HTTP"}", style = MaterialTheme.typography.bodyMedium)
                Text("Trackers blocked: ${tab.trackersBlocked}", style = MaterialTheme.typography.bodyMedium)
                Text("Mode: ${if (tab.isIncognito) "Incognito (No history/cookies saved)" else if (tab.isDesktopMode) "Desktop View" else "Mobile View"}", style = MaterialTheme.typography.bodyMedium)
                if (tab.detectedLanguage.isNotBlank()) {
                    Text("Detected language: ${tab.detectedLanguage.uppercase()}", style = MaterialTheme.typography.bodyMedium)
                }
                if (tab.url.isNotBlank()) {
                    Text(tab.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onClearCookies()
                onDismiss()
            }) { Text("Clear Cookies") }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("OK") } }
    )
}

@Composable
fun FindInPageBar(
    matchInfo: String,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        alphaBoost = 0.25f
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    onQueryChange(it)
                },
                placeholder = { Text("Find in page") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("find_in_page_input")
            )
            if (matchInfo.isNotBlank()) {
                Text(
                    matchInfo,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
            IconButton(onClick = onPrev) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous match") }
            IconButton(onClick = onNext) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next match") }
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Close find") }
        }
    }
}

@Composable
fun BookmarkEditDialog(
    initial: BookmarkEntity?,
    onSave: (title: String, url: String, folder: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var url by remember { mutableStateOf(initial?.url.orEmpty()) }
    var folder by remember { mutableStateOf(initial?.folder ?: "General") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Bookmark" else "Edit Bookmark") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL") }, singleLine = true)
                OutlinedTextField(value = folder, onValueChange = { folder = it }, label = { Text("Folder") }, singleLine = true)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = { if (url.isNotBlank()) { onSave(title.ifBlank { url }, url.trim(), folder.trim()); onDismiss() } }
            ) { Text("Save") }
        }
    )
}
