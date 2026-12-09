package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.BadgeTone
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRose600
import com.example.ui.theme.AuthorityAmber600
import com.example.ui.theme.ComplianceEmerald600
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LitigationIndigo600
import com.example.ui.theme.LocalAntfColors
import com.example.viewmodel.AiUiState

@Composable
fun AiBriefingScreen(
    aiState: AiUiState,
    driveSyncSummary: String,
    onOpenAiImport: () -> Unit,
    onOpenGoogleDrive: () -> Unit,
    onGenerateBriefing: (String) -> Unit,
    onCopyReport: (String) -> Unit,
    onShareReport: (String) -> Unit
) {
    val antfColors = LocalAntfColors.current
    var customQuery by rememberSaveable { mutableStateOf("") }

    val presets = remember {
        listOf(
            BriefingPreset(
                key = "challan",
                title = "180-Day Statutory Challan Audit",
                subtitle = "Flag UI cases nearing Sec 36A(4) default bail deadline & pending FSL",
                icon = Icons.Filled.Warning,
                accent = AlertRose600,
                prompt = "Generate a formal DGP/SP-level 180-Day Statutory Challan Audit for all Under Investigation (UI) FIRs in ANTF Ferozepur Range. Highlight overdue or urgent cases under Section 36A(4) NDPS Act, pending RTFSL Bathinda reports, and assign clear IO-wise action directives."
            ),
            BriefingPreset(
                key = "ddc",
                title = "DDC Disposal Readiness Memo",
                subtitle = "Summarize FSL-verified heroin/contraband stock ready for Range/High-Level DDC",
                icon = Icons.Filled.Inventory2,
                accent = ComplianceEmerald600,
                prompt = "Prepare an official Drug Disposal Committee (DDC) Readiness Memorandum under NDPS Disposal Rules 2022 summarizing all DDC Ready FIRs, exact pending net weights, FSL Pending bottlenecks, and recommended disposal batch priorities for Ferozepur Range."
            ),
            BriefingPreset(
                key = "hc",
                title = "High Court Weekly Litigation Brief",
                subtitle = "Brief listed bail/writ petitions, Sec 37 NDPS opposition points & reply status",
                icon = Icons.Filled.AccountBalance,
                accent = LitigationIndigo600,
                prompt = "Draft a Weekly High Court & Supreme Court Litigation Briefing for SP ANTF Ferozepur Range covering all active/listed petitions, reply affidavit readiness, Section 37 NDPS commercial quantity bail opposition grounds, and immediate coordination tasks for AG Punjab Office."
            ),
            BriefingPreset(
                key = "po",
                title = "Absconders & PO Arrest Action Plan",
                subtitle = "List unarrested accused, nominated u/s 29 traffickers & PO raid priorities",
                icon = Icons.Filled.PersonSearch,
                accent = AuthorityAmber600,
                prompt = "Create an operational Arrest & Proclaimed Offender (PO) Action Plan listing all Not Arrested and PO accused across ANTF Ferozepur Range FIRs, grouped by IO and Police Station, with recommended Sec 82/83 CrPC / BNSS proclamation and financial tracing steps."
            )
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("ai_briefing_screen")
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = antfColors.headerContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = antfColors.amberAccent,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = antfColors.onAmberAccent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ANTF Command AI Briefing Cell",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = antfColors.onHeaderContainer
                        )
                        Text(
                            text = "Grounded in live Range FIRs, 180-day deadlines, DDC stock & High Court cause lists.",
                            style = MaterialTheme.typography.bodySmall,
                            color = antfColors.headerSubtext
                        )
                    }
                }
            }
        }

        item {
            Card(
                onClick = onOpenAiImport,
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = antfColors.emeraldBadgeBg),
                border = BorderStroke(1.dp, ComplianceEmerald600.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_screen_import_document_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ComplianceEmerald600,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.UploadFile,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI Smart File Import (PDF, DOCX, XLS, Photo)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = antfColors.emeraldBadgeText
                        )
                        Text(
                            text = "Upload registers, FIRs, FSL/DDC lists, or spreadsheets to automatically extract & update cases, recoveries, accused, vehicles, and High Court petitions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = antfColors.emeraldBadgeText.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        item {
            Card(
                onClick = onOpenGoogleDrive,
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = antfColors.indigoBadgeBg),
                border = BorderStroke(1.dp, LitigationIndigo600.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_screen_google_drive_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = LitigationIndigo600,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CloudSync,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Google Drive Auto-Sync (Every 6 Hours)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = antfColors.indigoBadgeText
                        )
                        Text(
                            text = driveSyncSummary.ifBlank {
                                "Browse Drive folders, Google Sheets, Docs, PDFs & Excel registers. Link files/folders to auto-fetch full case details every 6 hours."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = antfColors.indigoBadgeText.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "One-Click HQ & Court Briefings",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                presets.forEach { preset ->
                    Card(
                        onClick = {
                            customQuery = preset.prompt
                            onGenerateBriefing(preset.prompt)
                        },
                        enabled = aiState !is AiUiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, antfColors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_preset_${preset.key}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = preset.accent.copy(alpha = 0.14f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = preset.icon,
                                        contentDescription = null,
                                        tint = preset.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = preset.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, antfColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Custom Command Query",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    OutlinedTextField(
                        value = customQuery,
                        onValueChange = { customQuery = it },
                        placeholder = {
                            Text("e.g., Draft a review note for SI Satpal's pending commercial FIRs & bail oppositions...")
                        },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_custom_query_input")
                    )
                    Button(
                        onClick = { onGenerateBriefing(customQuery) },
                        enabled = aiState !is AiUiState.Loading && customQuery.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = antfColors.amberAccent,
                            contentColor = antfColors.onAmberAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_generate_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = if (aiState is AiUiState.Loading || aiState is AiUiState.Streaming) {
                                "Generating Command Briefing..."
                            } else {
                                "Generate AI Report"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        item {
            when (aiState) {
                AiUiState.Idle -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Select any one-click briefing above or type a custom command directive to generate a live intelligence report from your Firestore workspace.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                AiUiState.Loading -> {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, antfColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(20.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
                            Column {
                                Text(
                                    text = "Analyzing ANTF Ferozepur Range Records...",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Compiling statutory deadlines, DDC stock, and High Court petitions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                is AiUiState.Error -> {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = antfColors.roseBadgeBg),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Briefing Generation Error",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = antfColors.roseBadgeText
                            )
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = antfColors.roseBadgeText
                            )
                            FilledTonalButton(
                                onClick = {
                                    if (customQuery.isNotBlank()) onGenerateBriefing(customQuery)
                                    else onGenerateBriefing(presets.first().prompt)
                                },
                                modifier = Modifier.testTag("ai_retry_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Retry")
                            }
                        }
                    }
                }
                is AiUiState.Streaming, is AiUiState.Success -> {
                    val text = when (aiState) {
                        is AiUiState.Streaming -> aiState.text
                        is AiUiState.Success -> aiState.text
                        else -> ""
                    }
                    val label = when (aiState) {
                        is AiUiState.Streaming -> "${aiState.modelLabel} • Streaming"
                        is AiUiState.Success -> aiState.modelLabel
                        else -> ""
                    }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, antfColors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_report_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                StatusPill(
                                    text = label,
                                    tone = if (aiState is AiUiState.Streaming) BadgeTone.AMBER else BadgeTone.EMERALD
                                )
                                if (aiState is AiUiState.Streaming) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                }
                            }

                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (aiState is AiUiState.Success) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { onCopyReport(text) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("ai_copy_report_button")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Copy Report")
                                    }
                                    Button(
                                        onClick = { onShareReport(text) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("ai_share_report_button")
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Share Brief")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

private data class BriefingPreset(
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val prompt: String
)
