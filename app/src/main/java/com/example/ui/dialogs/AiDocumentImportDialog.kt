package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AiExtractedFirUpdate
import com.example.data.AiExtractedHcUpdate
import com.example.data.ExtractedDocumentPayload
import com.example.data.FirCase
import com.example.data.HcPetition
import com.example.ui.components.BadgeTone
import com.example.ui.components.StatusPill
import com.example.ui.theme.ComplianceEmerald600
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAntfColors
import com.example.viewmodel.AiImportUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiDocumentImportDialog(
    importState: AiImportUiState,
    selectedPayload: ExtractedDocumentPayload?,
    fileReadError: String?,
    existingCases: List<FirCase>,
    existingPetitions: List<HcPetition>,
    onPickFile: () -> Unit,
    onOpenGoogleDrive: () -> Unit,
    onAnalyze: (ExtractedDocumentPayload, String) -> Unit,
    onApplyUpdates: (List<AiExtractedFirUpdate>, List<AiExtractedHcUpdate>) -> Unit,
    onDismiss: () -> Unit
) {
    val antfColors = LocalAntfColors.current
    var userInstruction by remember { mutableStateOf("") }

    val firSelection = remember { mutableStateMapOf<String, Boolean>() }
    val hcSelection = remember { mutableStateMapOf<String, Boolean>() }

    val existingFirKeys = remember(existingCases) {
        existingCases.map { "${it.year}-${it.firNo.trim().removePrefix("0").ifBlank { it.firNo.trim() }.lowercase()}" }.toSet()
    }
    val existingHcKeys = remember(existingPetitions) {
        existingPetitions.map { it.crmNo.uppercase() }.toSet()
    }

    LaunchedEffect(importState) {
        if (importState is AiImportUiState.Ready) {
            firSelection.clear()
            hcSelection.clear()
            importState.preview.firUpdates.forEach { firSelection[it.key] = true }
            importState.preview.hcUpdates.forEach { hcSelection[it.key] = true }
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (importState !is AiImportUiState.Applying) onDismiss()
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = antfColors.amberAccent
                )
                Text(
                    text = "AI Smart Document Import",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                when (importState) {
                    AiImportUiState.Idle, is AiImportUiState.Error -> {
                        Text(
                            text = "Upload any FIR register, recovery memo, FSL report, DDC list, or High Court cause list. AI will extract and merge case details, drug recoveries, accused, vehicles, and petitions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("PDF", "DOCX / DOC", "XLSX / XLS", "CSV / TXT", "Photo / Scan").forEach { fmt ->
                                StatusPill(text = fmt, tone = BadgeTone.INDIGO)
                            }
                        }

                        FilledTonalButton(
                            onClick = onPickFile,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_import_pick_file_button")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = if (selectedPayload == null) "Choose File (PDF, Word, Excel, Image...)" else "Change File",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenGoogleDrive,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_import_open_drive_button")
                        ) {
                            Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "Or Fetch from Google Drive (6h Auto-Sync)",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        if (selectedPayload != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, antfColors.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedPayload.fileName,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${selectedPayload.fileTypeLabel} • ${formatFileSize(selectedPayload.byteSize)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(text = "Ready", tone = BadgeTone.EMERALD)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = userInstruction,
                            onValueChange = { userInstruction = it },
                            label = { Text("Optional AI Directive") },
                            placeholder = { Text("e.g., Update recovery weights, FSL dates & accused bail status") },
                            minLines = 2,
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_import_directive_input")
                        )

                        val errText = fileReadError ?: (importState as? AiImportUiState.Error)?.message
                        if (!errText.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = antfColors.roseBadgeBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = antfColors.roseBadgeText,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    is AiImportUiState.Analyzing -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(36.dp), strokeWidth = 3.dp)
                            Text(
                                text = "Analyzing ${importState.fileTypeLabel}...",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = importState.fileName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = importState.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    AiImportUiState.Applying -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(36.dp), strokeWidth = 3.dp)
                            Text(
                                text = "Updating Cloud Workspace...",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    is AiImportUiState.Ready -> {
                        val preview = importState.preview
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = antfColors.emeraldBadgeBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${preview.fileName} (${preview.fileTypeLabel})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = antfColors.emeraldBadgeText
                                )
                                Text(
                                    text = preview.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = antfColors.emeraldBadgeText
                                )
                            }
                        }

                        if (preview.firUpdates.isNotEmpty()) {
                            Text(
                                text = "FIR & Recovery Updates (${preview.firUpdates.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            preview.firUpdates.forEach { upd ->
                                val normKey = "${upd.year}-${upd.firNo.trim().removePrefix("0").ifBlank { upd.firNo.trim() }.lowercase()}"
                                val isUpdate = normKey in existingFirKeys
                                val checked = firSelection[upd.key] ?: true
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, antfColors.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { firSelection[upd.key] = it }
                                        )
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "FIR ${upd.firNo}/${upd.year}",
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                                StatusPill(
                                                    text = if (isUpdate) "UPDATE" else "NEW",
                                                    tone = if (isUpdate) BadgeTone.AMBER else BadgeTone.EMERALD
                                                )
                                                if (upd.stage.isNotBlank()) {
                                                    StatusPill(text = upd.stage, tone = BadgeTone.INDIGO)
                                                }
                                            }
                                            val highlights = buildList {
                                                if (upd.localPs.isNotBlank()) add(upd.localPs)
                                                if (upd.grossGms != null) add("${upd.grossGms}g ${upd.drugType.ifBlank { "Contraband" }}")
                                                else if (upd.drugType.isNotBlank()) add(upd.drugType)
                                                if (upd.fslDate.isNotBlank()) add("FSL: ${upd.fslDate}")
                                                if (upd.ddcStatus.isNotBlank()) add(upd.ddcStatus)
                                                if (upd.io.isNotBlank()) add("IO: ${upd.io}")
                                                if (upd.vehicle.isNotBlank() && !upd.vehicle.equals("Nil", true)) add("Vehicle: ${upd.vehicle}")
                                                if (upd.accused.isNotEmpty()) add("${upd.accused.size} accused")
                                            }.joinToString(" • ")
                                            if (highlights.isNotBlank()) {
                                                Text(
                                                    text = highlights,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (upd.changeNotes.isNotBlank()) {
                                                Text(
                                                    text = upd.changeNotes,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (preview.hcUpdates.isNotEmpty()) {
                            HorizontalDivider(color = antfColors.cardBorder)
                            Text(
                                text = "High Court Petition Updates (${preview.hcUpdates.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            preview.hcUpdates.forEach { hc ->
                                val isUpdate = hc.crmNo.uppercase() in existingHcKeys
                                val checked = hcSelection[hc.key] ?: true
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, antfColors.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { hcSelection[hc.key] = it }
                                        )
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = hc.crmNo,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                                StatusPill(
                                                    text = if (isUpdate) "UPDATE" else "NEW",
                                                    tone = if (isUpdate) BadgeTone.AMBER else BadgeTone.EMERALD
                                                )
                                            }
                                            Text(
                                                text = "${hc.petitioner} • ${hc.fir.ifBlank { hc.category }} • Next: ${hc.nextDate.ifBlank { "Pending" }}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onPickFile,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Import Another File")
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (importState) {
                AiImportUiState.Idle, is AiImportUiState.Error -> {
                    Button(
                        onClick = {
                            if (selectedPayload != null) {
                                onAnalyze(selectedPayload, userInstruction)
                            }
                        },
                        enabled = selectedPayload != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = antfColors.amberAccent,
                            contentColor = antfColors.onAmberAccent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("ai_import_analyze_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Analyze with AI")
                    }
                }
                is AiImportUiState.Ready -> {
                    val selectedFirs = importState.preview.firUpdates.filter { firSelection[it.key] == true }
                    val selectedHcs = importState.preview.hcUpdates.filter { hcSelection[it.key] == true }
                    val totalSelected = selectedFirs.size + selectedHcs.size
                    Button(
                        onClick = { onApplyUpdates(selectedFirs, selectedHcs) },
                        enabled = totalSelected > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = ComplianceEmerald600),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("ai_import_apply_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Apply ($totalSelected)")
                    }
                }
                else -> {}
            }
        },
        dismissButton = {
            if (importState !is AiImportUiState.Applying) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

private fun formatFileSize(bytes: Int): String = when {
    bytes >= 1024 * 1024 -> "${"%.1f".format(bytes / (1024.0 * 1024.0))} MB"
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}
