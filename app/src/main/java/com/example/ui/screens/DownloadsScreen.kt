package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.database.DownloadEntity
import com.example.ui.theme.GlassCard
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.utils.UrlUtils

@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    onStartManualDownload: (String) -> Unit,
    onOpen: (DownloadEntity) -> Unit,
    onShare: (DownloadEntity) -> Unit,
    onCancel: (DownloadEntity) -> Unit,
    onDelete: (DownloadEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(downloads, filter) {
        when (filter) {
            "ACTIVE" -> downloads.filter { it.status in setOf("PENDING", "RUNNING", "PAUSED") }
            "DONE" -> downloads.filter { it.status == "SUCCESS" }
            else -> downloads
        }
    }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Downloads", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("add_download_btn")) {
                Icon(Icons.Rounded.Add, contentDescription = "Download URL")
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ALL" to "All", "ACTIVE" to "Active", "DONE" to "Completed").forEach { (id, label) ->
                FilterChip(selected = filter == id, onClick = { filter = id }, label = { Text(label) })
            }
        }
        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                Text("No downloads yet", style = MaterialTheme.typography.titleMedium)
                Text("Files downloaded from websites appear here using Android DownloadManager.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { item ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.filename, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val sizeLabel = if (item.totalBytes > 0) {
                                        "${UrlUtils.formatBytes(item.downloadedBytes)} / ${UrlUtils.formatBytes(item.totalBytes)}"
                                    } else {
                                        UrlUtils.formatBytes(item.downloadedBytes)
                                    }
                                    Text(
                                        "${item.status} • $sizeLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = when (item.status) {
                                            "SUCCESS" -> StatusSuccess
                                            "FAILED", "CANCELLED" -> StatusError
                                            else -> MaterialTheme.colorScheme.primary
                                        }
                                    )
                                }
                                if (item.status == "SUCCESS") {
                                    IconButton(onClick = { onOpen(item) }) {
                                        Icon(Icons.Rounded.FolderOpen, contentDescription = "Open file")
                                    }
                                    IconButton(onClick = { onShare(item) }) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share file")
                                    }
                                } else if (item.status in setOf("PENDING", "RUNNING", "PAUSED")) {
                                    IconButton(onClick = { onCancel(item) }) {
                                        Icon(Icons.Rounded.Cancel, contentDescription = "Cancel download")
                                    }
                                }
                                IconButton(onClick = { onDelete(item) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete download")
                                }
                            }
                            if (item.status in setOf("PENDING", "RUNNING")) {
                                if (item.totalBytes > 0) {
                                    LinearProgressIndicator(
                                        progress = { (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var urlInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Download") },
            text = {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Direct file URL (https://...)") },
                    singleLine = true
                )
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } },
            confirmButton = {
                Button(onClick = {
                    if (urlInput.startsWith("http")) {
                        onStartManualDownload(urlInput.trim())
                        showAddDialog = false
                    }
                }) { Text("Download") }
            }
        )
    }
}
