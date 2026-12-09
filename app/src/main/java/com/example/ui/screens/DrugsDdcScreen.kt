package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AntfSeedCases
import com.example.data.FirCase
import com.example.ui.components.BadgeTone
import com.example.ui.components.FilterChipRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.ComplianceEmerald600
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAntfColors

@Composable
fun DrugsDdcScreen(
    cases: List<FirCase>,
    onImportCsvClick: () -> Unit,
    onAiImportClick: () -> Unit,
    onPrintDdcStatement: () -> Unit,
    onMarkDisposed: (FirCase) -> Unit
) {
    val antfColors = LocalAntfColors.current
    var ddcFilter by remember { mutableStateOf("ALL") }
    var showHistoricalDrives by remember { mutableStateOf(false) }

    val stats = remember(cases) {
        val ready = cases.filter { it.ddcStatus == "DDC Ready" }
        val fsl = cases.filter { it.ddcStatus == "FSL Pending" }
        val readyHeroinKg = ready.filter { it.drugType.contains("Heroin", true) }.sumOf { it.netPendingGms } / 1000.0
        val fslHeroinKg = fsl.filter { it.drugType.contains("Heroin", true) }.sumOf { it.netPendingGms } / 1000.0
        val totalPendingKg = readyHeroinKg + fslHeroinKg
        val historicalHeroinKg = AntfSeedCases.HISTORICAL_DDC_DRIVES.sumOf { it.heroinKg }
        val historicalCases = AntfSeedCases.HISTORICAL_DDC_DRIVES.sumOf { it.cases }
        DdcMasterStats(
            readyCount = ready.size,
            readyHeroinKg = readyHeroinKg,
            fslCount = fsl.size,
            fslHeroinKg = fslHeroinKg,
            totalPendingCases = ready.size + fsl.size,
            totalPendingHeroinKg = totalPendingKg,
            historicalHeroinKg = historicalHeroinKg,
            historicalCases = historicalCases
        )
    }

    val filtered = remember(cases, ddcFilter) {
        cases.filter { c ->
            when (ddcFilter) {
                "READY" -> c.ddcStatus == "DDC Ready"
                "FSL" -> c.ddcStatus == "FSL Pending"
                "DISPOSED" -> c.ddcStatus.startsWith("Disposed")
                "VEHICLES" -> c.vehicle.isNotBlank() && !c.vehicle.equals("Nil", true) && c.vehicleStatus.contains("In PS", true)
                else -> true
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("drugs_ddc_screen")
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Drug Disposal (DDC) & Malkhana Vehicles",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val cols = if (maxWidth >= 700.dp) 4 else 2
                    val masterCards = listOf(
                        MasterCardSpec(
                            title = "DDC Ready (FSL Recd.)",
                            value = "${"%.3f".format(stats.readyHeroinKg)} kg",
                            subtitle = "${stats.readyCount} cases ready",
                            bg = antfColors.ddcReadyCardBg
                        ),
                        MasterCardSpec(
                            title = "FSL Pending Stock",
                            value = "${"%.3f".format(stats.fslHeroinKg)} kg",
                            subtitle = "${stats.fslCount} cases awaiting FSL",
                            bg = antfColors.fslPendingCardBg
                        ),
                        MasterCardSpec(
                            title = "Total Pending Stock",
                            value = "${"%.3f".format(stats.totalPendingHeroinKg)} kg",
                            subtitle = "${stats.totalPendingCases} active Malkhana cases",
                            bg = antfColors.totalStockCardBg
                        ),
                        MasterCardSpec(
                            title = "Historical DDC Drives",
                            value = "${"%.1f".format(stats.historicalHeroinKg)} kg",
                            subtitle = "${AntfSeedCases.HISTORICAL_DDC_DRIVES.size} major drives (${stats.historicalCases} cases)",
                            bg = antfColors.historicalDdcCardBg
                        )
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        masterCards.chunked(cols).forEach { row ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                row.forEach { spec ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = spec.bg,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = spec.title.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.78f)
                                            )
                                            Text(
                                                text = spec.value,
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = Color.White
                                            )
                                            Text(
                                                text = spec.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                FilledTonalButton(
                    onClick = onAiImportClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ddc_ai_import_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("AI Import File (PDF, Word, Excel, Photo)", style = MaterialTheme.typography.labelLarge)
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onImportCsvClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ddc_import_csv_button")
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Import CSV", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onPrintDdcStatement,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ComplianceEmerald600),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ddc_print_statement_button")
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("DDC Statement", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, antfColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "Historical DDC Disposal Drives (2021–2026)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            FilledTonalButton(
                                onClick = { showHistoricalDrives = !showHistoricalDrives },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("ddc_toggle_history_button")
                            ) {
                                Text(if (showHistoricalDrives) "Hide" else "View")
                                Icon(
                                    imageVector = if (showHistoricalDrives) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (showHistoricalDrives) {
                            Spacer(modifier = Modifier.height(10.dp))
                            AntfSeedCases.HISTORICAL_DDC_DRIVES.forEachIndexed { idx, drive ->
                                if (idx > 0) HorizontalDivider(color = antfColors.cardBorder, modifier = Modifier.padding(vertical = 6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "#${drive.sr} • ${drive.date} (${drive.level})",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        val details = buildList {
                                            if (drive.heroinKg > 0) add("Heroin ${"%.3f".format(drive.heroinKg)} kg")
                                            if (drive.opiumKg > 0) add("Opium ${"%.3f".format(drive.opiumKg)} kg")
                                            if (drive.pills > 0) add("${drive.pills} pills")
                                            if (drive.poppyKg > 0) add("Poppy ${"%.1f".format(drive.poppyKg)} kg")
                                            if (drive.iceKg > 0) add("ICE ${"%.3f".format(drive.iceKg)} kg")
                                        }.joinToString(" • ")
                                        Text(
                                            text = details.ifBlank { "NDPS Contraband" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(text = "${drive.cases} cases", tone = BadgeTone.INDIGO)
                                }
                            }
                        }
                    }
                }

                FilterChipRow(
                    options = listOf(
                        "ALL" to "All Stock",
                        "READY" to "DDC Ready (${stats.readyCount})",
                        "FSL" to "FSL Pending (${stats.fslCount})",
                        "DISPOSED" to "Disposed",
                        "VEHICLES" to "Vehicles in PS"
                    ),
                    selectedKey = ddcFilter,
                    onSelect = { ddcFilter = it },
                    testTagPrefix = "ddc_filter"
                )
            }
        }

        items(filtered, key = { it.id }) { firCase ->
            val tone = when {
                firCase.ddcStatus == "DDC Ready" -> BadgeTone.EMERALD
                firCase.ddcStatus == "FSL Pending" -> BadgeTone.AMBER
                firCase.ddcStatus.startsWith("Disposed") -> BadgeTone.INDIGO
                else -> BadgeTone.NEUTRAL
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, antfColors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ddc_case_card_${firCase.id}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "FIR ${firCase.firNo}/${firCase.year} • ${firCase.localPs}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "IO: ${firCase.io} • FSL: ${firCase.fslDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(text = firCase.ddcStatus, tone = tone)
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${firCase.drugType}: Gross ${firCase.grossGms}g | Sample ${firCase.sampleGms}g",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Net: ${firCase.netPendingGms}g",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ComplianceEmerald600
                        )
                    }

                    if (firCase.vehicle.isNotBlank() && !firCase.vehicle.equals("Nil", true)) {
                        Text(
                            text = "Vehicle/Property: ${firCase.vehicle} (${firCase.vehicleStatus})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!firCase.ddcStatus.startsWith("Disposed")) {
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilledTonalButton(
                                onClick = { onMarkDisposed(firCase) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("ddc_mark_disposed_${firCase.id}")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Mark Disposed", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

private data class MasterCardSpec(
    val title: String,
    val value: String,
    val subtitle: String,
    val bg: Color
)

private data class DdcMasterStats(
    val readyCount: Int,
    val readyHeroinKg: Double,
    val fslCount: Int,
    val fslHeroinKg: Double,
    val totalPendingCases: Int,
    val totalPendingHeroinKg: Double,
    val historicalHeroinKg: Double,
    val historicalCases: Int
)
