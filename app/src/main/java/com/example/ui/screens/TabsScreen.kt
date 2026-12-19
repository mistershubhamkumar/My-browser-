package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.tabs.BrowserTab
import com.example.tabs.ClosedTabRecord
import com.example.ui.theme.GlassCard
import com.example.ui.theme.IncognitoPurple
import com.example.utils.UrlUtils

@Composable
fun TabsScreen(
    tabs: List<BrowserTab>,
    activeTabId: String,
    recentlyClosed: List<ClosedTabRecord>,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onDuplicateTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onRestoreClosed: () -> Unit,
    onCloseAll: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showIncognito by remember { mutableStateOf(false) }
    val filtered = remember(tabs, showIncognito) {
        tabs.filter { it.isIncognito == showIncognito }
    }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tabs (${tabs.size})",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
            if (recentlyClosed.isNotEmpty() && !showIncognito) {
                IconButton(onClick = onRestoreClosed, modifier = Modifier.testTag("restore_tab_btn")) {
                    Icon(Icons.Rounded.Restore, contentDescription = "Restore closed tab")
                }
            }
            IconButton(onClick = { onCloseAll(showIncognito) }, modifier = Modifier.testTag("close_all_tabs_btn")) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Close all tabs")
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !showIncognito,
                onClick = { showIncognito = false },
                label = { Text("Normal (${tabs.count { !it.isIncognito }})") },
                leadingIcon = { Icon(Icons.Rounded.Public, null, Modifier.size(16.dp)) }
            )
            FilterChip(
                selected = showIncognito,
                onClick = { showIncognito = true },
                label = { Text("Private (${tabs.count { it.isIncognito }})") },
                leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null, Modifier.size(16.dp)) }
            )
        }

        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 152.dp),
            contentPadding = PaddingValues(bottom = 110.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered, key = { it.id }) { tab ->
                val isSelected = tab.id == activeTabId
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.84f)
                        .clip(RoundedCornerShape(20.dp))
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    2.dp,
                                    if (tab.isIncognito) IncognitoPurple else MaterialTheme.colorScheme.primary,
                                    RoundedCornerShape(20.dp)
                                )
                            } else Modifier
                        )
                        .clickable { onSelectTab(tab.id) }
                        .testTag("tab_card_${tab.id}")
                ) {
                    Column(Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 2.dp, top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (tab.isIncognito) Icons.Rounded.VisibilityOff else Icons.Rounded.Public,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (tab.isIncognito) IncognitoPurple else MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = tab.title.ifBlank { "New Tab" },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDuplicateTab(tab.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate tab", modifier = Modifier.size(15.dp))
                            }
                            IconButton(
                                onClick = { onCloseTab(tab.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close tab", modifier = Modifier.size(17.dp))
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (tab.thumbnail != null) {
                                Image(
                                    bitmap = tab.thumbnail.asImageBitmap(),
                                    contentDescription = "Preview of ${tab.title}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Text(
                                        text = if (tab.isHome) "Homepage" else UrlUtils.extractDomain(tab.url),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                    if (tab.groupName != "Default") {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = tab.groupName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 86.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onNewTab(showIncognito) },
                modifier = Modifier.weight(1f).testTag("new_tab_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (showIncognito) "New Private Tab" else "New Tab")
            }
            OutlinedButton(onClick = { onNewTab(!showIncognito) }) {
                Text(if (showIncognito) "Normal" else "Private")
            }
        }
    }
}
