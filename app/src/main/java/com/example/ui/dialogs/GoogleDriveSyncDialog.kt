package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.drive.DriveFileItem
import com.example.ui.components.BadgeTone
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRose600
import com.example.ui.theme.ComplianceEmerald600
import com.example.ui.theme.LocalAntfColors
import com.example.viewmodel.DriveSyncUiState

@Composable
fun GoogleDriveSyncDialog(
    state: DriveSyncUiState,
    cloudLastSummary: String,
    onConnectDrive: () -> Unit,
    onOpenFolder: (String, String) -> Unit,
    onNavigateUp: () -> Unit,
    onSearch: (String) -> Unit,
    onAddByLink: (String) -> Unit,
    onToggleLinkSource: (DriveFileItem) -> Unit,
    onRemoveLinkedSource: (String) -> Unit,
    onImportFileForReview: (DriveFileItem) -> Unit,
    onToggleAutoSync: (Boolean, Long) -> Unit,
    onSyncAllNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val antfColors = LocalAntfColors.current
    var searchText by remember { mutableStateOf("") }
    var linkUrlText by remember { mutableStateOf("") }

    val linkedIds = remember(state.config.sources) {
        state.config.sources.map { it.id }.toSet()
    }

    AlertDialog(
        onDismissRequest = { if (!state.isSyncingNow) onDismiss() },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudSync,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Google Drive & 6-Hour Auto-Sync",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // 1. Automatic 6-hour sync schedule card
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                    border = BorderStroke(1.dp, antfColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-Sync Every ${state.config.intervalHours} Hours",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${state.config.sources.size} linked Drive file(s)/folder(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.config.autoSyncEnabled,
                                onCheckedChange = { enabled ->
                                    onToggleAutoSync(enabled, state.config.intervalHours)
                                },
                                modifier = Modifier.testTag("drive_autosync_switch")
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(6L, 12L, 24L).forEach { hrs ->
                                FilterChip(
                                    selected = state.config.intervalHours == hrs,
                                    onClick = { onToggleAutoSync(state.config.autoSyncEnabled, hrs) },
                                    label = { Text("Every ${hrs}h", style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("drive_interval_${hrs}h")
                                )
                            }
                        }

                        val statusDisplay = state.config.lastSyncStatus
                            .takeIf { it.isNotBlank() && it != "Not synced yet" }
                            ?: cloudLastSummary.ifBlank { "No Drive sync run yet." }
                        Text(
                            text = statusDisplay,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (state.isSyncingNow) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            if (state.syncProgress.isNotBlank()) {
                                Text(
                                    text = state.syncProgress,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Button(
                            onClick = onSyncAllNow,
                            enabled = state.isConnected && state.config.sources.isNotEmpty() && !state.isSyncingNow,
                            colors = ButtonDefaults.buttonColors(containerColor = ComplianceEmerald600),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drive_sync_all_now_button")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(if (state.isSyncingNow) "Syncing Drive Files..." else "Sync Linked Drive Files Now")
                        }
                    }
                }

                // 2. Linked Sources List
                if (state.config.sources.isNotEmpty()) {
                    Text(
                        text = "Linked for 6-Hour Auto-Sync",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.config.sources.forEach { src ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = antfColors.emeraldBadgeBg.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (src.isFolder) Icons.Filled.Folder else Icons.Filled.CloudDone,
                                            contentDescription = null,
                                            tint = ComplianceEmerald600,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = src.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveLinkedSource(src.id) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Remove ${src.name}",
                                            tint = AlertRose600,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = antfColors.cardBorder)

                // 3. Connect or Browse Google Drive
                if (!state.isConnected) {
                    Text(
                        text = "Authorize read-only access to browse your Google Drive folders, Google Sheets, Google Docs, PDFs, Excel, and Word registers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onConnectDrive,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = antfColors.amberAccent,
                            contentColor = antfColors.onAmberAccent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drive_connect_button")
                    ) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Connect Google Drive", fontWeight = FontWeight.Bold)
                    }
                } else {
                    // Paste direct Drive URL / File ID
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = linkUrlText,
                            onValueChange = { linkUrlText = it },
                            placeholder = { Text("Paste Drive File or Folder URL / ID", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("drive_paste_link_input")
                        )
                        FilledTonalButton(
                            onClick = {
                                if (linkUrlText.isNotBlank()) {
                                    onAddByLink(linkUrlText)
                                    linkUrlText = ""
                                }
                            },
                            enabled = linkUrlText.isNotBlank() && !state.isLoadingFiles,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("drive_add_link_button")
                        ) {
                            Icon(Icons.Filled.AddLink, contentDescription = "Link URL", modifier = Modifier.size(18.dp))
                        }
                    }

                    // Search Drive files
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = searchText,
                            onValueChange = { searchText = it },
                            placeholder = { Text("Search Google Drive files...", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("drive_search_input")
                        )
                        OutlinedButton(
                            onClick = { onSearch(searchText) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("drive_search_button")
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search Drive", modifier = Modifier.size(18.dp))
                        }
                    }

                    // Breadcrumb navigation
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.folderStack.size > 1) {
                            IconButton(onClick = onNavigateUp, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Up one folder")
                            }
                        }
                        Text(
                            text = state.folderStack.joinToString(" / ") { it.second },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (state.isLoadingFiles) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Loading Google Drive files...", style = MaterialTheme.typography.bodySmall)
                        }
                    } else if (state.files.isEmpty()) {
                        Text(
                            text = "No supported files or folders found here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.files.forEach { item ->
                                val isLinked = item.id in linkedIds
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, antfColors.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = if (item.isFolder) Icons.Filled.Folder else Icons.Filled.Description,
                                                contentDescription = null,
                                                tint = if (item.isFolder) antfColors.amberAccent else MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = item.friendlyType,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (isLinked) {
                                                StatusPill(text = "6h Sync", tone = BadgeTone.EMERALD)
                                            }
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (item.isFolder) {
                                                OutlinedButton(
                                                    onClick = { onOpenFolder(item.id, item.name) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text("Open Folder", style = MaterialTheme.typography.labelSmall)
                                                }
                                            } else {
                                                FilledTonalButton(
                                                    onClick = { onImportFileForReview(item) },
                                                    enabled = !state.isSyncingNow,
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.size(4.dp))
                                                    Text("AI Import", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { onToggleLinkSource(item) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = if (isLinked) "Unlink" else "+ Link 6h Sync",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = antfColors.roseBadgeBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = antfColors.roseBadgeText,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!state.isSyncingNow) {
                TextButton(onClick = onDismiss) { Text("Done") }
            }
        }
    )
}
