package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GlassButtonSurface
import com.example.ui.theme.GlassCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BrowserMenuSheet(
    isDesktopMode: Boolean,
    onHistory: () -> Unit,
    onNewIncognito: () -> Unit,
    onTranslation: () -> Unit,
    onQrScanner: () -> Unit,
    onQrGenerate: () -> Unit,
    onReaderMode: () -> Unit,
    onSelectionAssistant: () -> Unit,
    onFindInPage: () -> Unit,
    onDesktopToggle: () -> Unit,
    onFullScreen: () -> Unit,
    onPip: () -> Unit,
    onScreenshot: () -> Unit,
    onSaveOffline: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Quick Menu & Tools", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 4
            ) {
                MenuTile(Icons.Rounded.History, "History", onHistory)
                MenuTile(Icons.Rounded.VisibilityOff, "Incognito", onNewIncognito)
                MenuTile(Icons.Rounded.Translate, "Translator", onTranslation)
                MenuTile(Icons.Rounded.QrCodeScanner, "Scan QR", onQrScanner)
                MenuTile(Icons.Rounded.AutoStories, "Reader", onReaderMode)
                MenuTile(Icons.Rounded.TextFields, "Selection", onSelectionAssistant)
                MenuTile(Icons.Rounded.FindInPage, "Find", onFindInPage)
                MenuTile(Icons.Rounded.DesktopWindows, if (isDesktopMode) "Mobile" else "Desktop", onDesktopToggle)
                MenuTile(Icons.Rounded.Fullscreen, "Full Screen", onFullScreen)
                MenuTile(Icons.Rounded.PictureInPictureAlt, "PiP", onPip)
                MenuTile(Icons.Rounded.CameraAlt, "Screenshot", onScreenshot)
                MenuTile(Icons.Rounded.Save, "Save Offline", onSaveOffline)
                MenuTile(Icons.Rounded.QrCode2, "Page QR", onQrGenerate)
                MenuTile(Icons.Rounded.Settings, "Settings", onSettings)
                MenuTile(Icons.Rounded.Info, "About", onAbout)
            }
        }
    }
}

@Composable
private fun MenuTile(icon: ImageVector, label: String, onClick: () -> Unit) {
    GlassButtonSurface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.width(80.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("About", style = MaterialTheme.typography.headlineMedium)
        }
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_shubham_logo),
                    contentDescription = "Shubham Browser logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(84.dp).clip(RoundedCornerShape(22.dp))
                )
                Text("SHUBHAM BROWSER", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Browse Smarter. Understand Everything.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Text("Version 1.0 • Liquid Glass Edition", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Core On-Device Stack", style = MaterialTheme.typography.titleMedium)
                Text("• Android WebView + Safe Browsing + Tracker Blocker", style = MaterialTheme.typography.bodySmall)
                Text("• Google ML Kit On-Device Translation & Language ID", style = MaterialTheme.typography.bodySmall)
                Text("• Android SpeechRecognizer & TextToSpeech (Hindi hi-IN)", style = MaterialTheme.typography.bodySmall)
                Text("• Room Database & DataStore Preferences (local-only)", style = MaterialTheme.typography.bodySmall)
                Text("• CameraX + ML Kit Barcode Scanning & ZXing QR", style = MaterialTheme.typography.bodySmall)
                Text("• Android DownloadManager with live progress sync", style = MaterialTheme.typography.bodySmall)
            }
        }
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Privacy First", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Browsing history, bookmarks, downloads, and subtitle logs stay strictly on your device. No paid API keys are required for core browsing, summarization, or on-device translation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
