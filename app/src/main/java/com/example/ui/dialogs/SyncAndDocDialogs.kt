package com.example.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.WorkspaceMeta
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun EDiarySyncDialog(
    ediaryUrl: String,
    initialText: String,
    onOpenPortal: (String) -> Unit,
    onPickFile: () -> Unit,
    onDismiss: () -> Unit,
    onSyncText: (String) -> Unit
) {
    var rawText by remember(initialText) { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Sync High Court eDiary",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Open the PHHC eDiary portal, copy cause list rows (or load an exported .txt/.csv file), and merge directly into your High Court Cell.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { onOpenPortal(ediaryUrl) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ediary_open_portal_button")
                    ) {
                        Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Open PHHC", style = MaterialTheme.typography.labelSmall)
                    }
                    FilledTonalButton(
                        onClick = onPickFile,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ediary_load_file_button")
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Load File", style = MaterialTheme.typography.labelSmall)
                    }
                }

                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("Paste eDiary Cause List / Case Rows") },
                    placeholder = {
                        Text("CRM-M-59500-2026 | HARPREET SINGH | FIR 142/2025 | Next Date: 21-12-2026 | Court No 14")
                    },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ediary_paste_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSyncText(rawText) },
                enabled = rawText.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("ediary_parse_merge_button")
            ) {
                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("Parse & Merge")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun BridgeConfigDialog(
    workspaceMeta: WorkspaceMeta,
    onDismiss: () -> Unit,
    onOpenPortal: (String) -> Unit,
    onSaveConfig: (String, String, Long) -> Unit,
    onTestAndSyncNow: (String) -> Unit
) {
    var ediaryUrl by remember(workspaceMeta.ediaryUrl) { mutableStateOf(workspaceMeta.ediaryUrl) }
    var bridgeUrl by remember(workspaceMeta.bridgeUrl) { mutableStateOf(workspaceMeta.bridgeUrl) }
    var pollStr by remember(workspaceMeta.pollIntervalMinutes) {
        mutableStateOf(workspaceMeta.pollIntervalMinutes.toString())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Direct PHHC eDiary Bridge",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Configure your PHHC portal URL and local/LAN eDiary sync connector endpoint (JSON or plain-text cause list).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = ediaryUrl,
                    onValueChange = { ediaryUrl = it },
                    label = { Text("PHHC eDiary Portal URL") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bridge_ediary_url_input")
                )

                OutlinedTextField(
                    value = bridgeUrl,
                    onValueChange = { bridgeUrl = it },
                    label = { Text("Bridge Sync Endpoint URL") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bridge_endpoint_url_input")
                )

                OutlinedTextField(
                    value = pollStr,
                    onValueChange = { pollStr = it.filter(Char::isDigit).take(4) },
                    label = { Text("Poll Interval (minutes)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { onOpenPortal(ediaryUrl) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Open Portal", style = MaterialTheme.typography.labelSmall)
                    }
                    FilledTonalButton(
                        onClick = { onTestAndSyncNow(bridgeUrl) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bridge_test_sync_button")
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Test & Sync", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveConfig(ediaryUrl, bridgeUrl, pollStr.toLongOrNull() ?: 30L)
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("bridge_save_config_button")
            ) {
                Text("Save Config")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun LegalDocumentPreviewDialog(
    title: String,
    documentBody: String,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = documentBody,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier.testTag("legal_doc_copy_button")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Copy")
                }
                Button(
                    onClick = onShare,
                    modifier = Modifier.testTag("legal_doc_share_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Share")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
