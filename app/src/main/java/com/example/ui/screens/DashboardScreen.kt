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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FirCase
import com.example.data.HcPetition
import com.example.data.LegalDocumentGenerator
import com.example.ui.components.BadgeTone
import com.example.ui.components.ChartSlice
import com.example.ui.components.IoWorkloadBarChart
import com.example.ui.components.KpiCard
import com.example.ui.components.StageDonutChart
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRose600
import com.example.ui.theme.AuthorityAmber600
import com.example.ui.theme.ComplianceEmerald600
import com.example.ui.theme.CustodyViolet600
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LitigationIndigo600
import com.example.ui.theme.LocalAntfColors
import com.example.viewmodel.AntfTab

@Composable
fun DashboardScreen(
    cases: List<FirCase>,
    petitions: List<HcPetition>,
    onNavigateTab: (AntfTab) -> Unit,
    onDraftHcStatusReport: (HcPetition) -> Unit
) {
    val antfColors = LocalAntfColors.current

    val metrics = remember(cases, petitions) {
        val uiCases = cases.filter { it.stage == "UI" }
        val utCases = cases.filter { it.stage == "UT" }
        val convictedCount = cases.count { it.stage == "Convicted" }
        val otherDecided = cases.count { it.stage == "Acquittal" || it.stage == "Cancellation" }

        val uiWithDeadlines = uiCases.map { it to LegalDocumentGenerator.calculate180DayChallan(it.date) }
            .sortedBy { it.second.daysLeft }
        val challanAlerts = uiWithDeadlines.count { it.second.daysLeft <= 45L }

        val allAccused = cases.flatMap { it.accused }
        val inJail = allAccused.count { it.status == "Jail" }
        val unarrestedOrPo = allAccused.count { it.status == "Not Arrested" || it.status == "PO" }

        val ddcReadyCases = cases.filter { it.ddcStatus == "DDC Ready" }
        val ddcPendingKg = ddcReadyCases
            .filter { it.drugType.contains("Heroin", ignoreCase = true) }
            .sumOf { it.netPendingGms } / 1000.0

        val activeHc = petitions.filter { !it.status.startsWith("Disposed") }
        val listedHc = petitions.filter { it.status == "Listed" }
        val vehiclesInPs = cases.count { it.vehicleStatus.contains("In PS", ignoreCase = true) }

        val ioTop = cases
            .groupBy { it.io.split(" ").take(2).joinToString(" ").ifBlank { "ANTF IO" } }
            .mapValues { it.value.size }
            .entries
            .sortedByDescending { it.value }
            .take(6)
            .map { it.key to it.value }

        DashboardMetrics(
            totalFirs = cases.size,
            uiCount = uiCases.size,
            utCount = utCases.size,
            convictedCount = convictedCount,
            otherDecidedCount = otherDecided,
            challanAlertCount = challanAlerts,
            inJailCount = inJail,
            unarrestedOrPoCount = unarrestedOrPo,
            ddcReadyCount = ddcReadyCases.size,
            ddcPendingHeroinKg = ddcPendingKg,
            activeHcCount = activeHc.size,
            listedHcCount = listedHc.size,
            vehiclesInPsCount = vehiclesInPs,
            uiWithDeadlines = uiWithDeadlines,
            ddcReadyCases = ddcReadyCases,
            activeHcPetitions = activeHc,
            ioTop = ioTop
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen")
    ) {
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 720.dp) 3 else 2
                val cards = listOf(
                    KpiSpec(
                        title = "Total Range FIRs",
                        value = metrics.totalFirs.toString(),
                        subtitle = "${metrics.uiCount} UI • ${metrics.utCount} UT",
                        accent = MaterialTheme.colorScheme.primary,
                        icon = Icons.Filled.FolderOpen,
                        tab = AntfTab.CASES
                    ),
                    KpiSpec(
                        title = "180-Day Alerts",
                        value = metrics.challanAlertCount.toString(),
                        subtitle = "Statutory Sec 36A(4)",
                        accent = AlertRose600,
                        icon = Icons.Filled.Warning,
                        tab = AntfTab.CASES
                    ),
                    KpiSpec(
                        title = "Accused Custody",
                        value = metrics.inJailCount.toString(),
                        subtitle = "${metrics.unarrestedOrPoCount} Unarrested / PO",
                        accent = CustodyViolet600,
                        icon = Icons.Filled.People,
                        tab = AntfTab.ACCUSED
                    ),
                    KpiSpec(
                        title = "DDC Ready Stock",
                        value = "${"%.2f".format(metrics.ddcPendingHeroinKg)} kg",
                        subtitle = "${metrics.ddcReadyCount} cases FSL received",
                        accent = ComplianceEmerald600,
                        icon = Icons.Filled.Inventory2,
                        tab = AntfTab.DRUGS_DDC
                    ),
                    KpiSpec(
                        title = "High Court Cell",
                        value = metrics.activeHcCount.toString(),
                        subtitle = "${metrics.listedHcCount} listed for hearing",
                        accent = LitigationIndigo600,
                        icon = Icons.Filled.AccountBalance,
                        tab = AntfTab.HIGH_COURT
                    ),
                    KpiSpec(
                        title = "Vehicles in PS",
                        value = metrics.vehiclesInPsCount.toString(),
                        subtitle = "Malkhana custody",
                        accent = AuthorityAmber600,
                        icon = Icons.Filled.DirectionsCar,
                        tab = AntfTab.DRUGS_DDC
                    )
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    cards.chunked(columns).forEach { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowItems.forEach { spec ->
                                KpiCard(
                                    title = spec.title,
                                    value = spec.value,
                                    subtitle = spec.subtitle,
                                    accentColor = spec.accent,
                                    icon = spec.icon,
                                    onClick = { onNavigateTab(spec.tab) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionCard(
                title = "Statutory 180-Day Challan Monitor (UI)",
                badgeText = "Sec 36A(4) NDPS",
                badgeTone = BadgeTone.ROSE,
                actionLabel = "All Cases",
                onAction = { onNavigateTab(AntfTab.CASES) }
            ) {
                if (metrics.uiWithDeadlines.isEmpty()) {
                    Text(
                        text = "No cases currently Under Investigation (UI).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    metrics.uiWithDeadlines.take(8).forEachIndexed { idx, (firCase, info) ->
                        if (idx > 0) HorizontalDivider(color = antfColors.cardBorder, modifier = Modifier.padding(vertical = 8.dp))
                        val tone = when {
                            info.daysLeft < 0L -> BadgeTone.ROSE
                            info.daysLeft <= 45L -> BadgeTone.AMBER
                            else -> BadgeTone.EMERALD
                        }
                        val statusText = when {
                            info.daysLeft < 0L -> "OVERDUE (${-info.daysLeft}d)"
                            else -> "${info.daysLeft}d left • ${info.dueDate}"
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "FIR ${firCase.firNo}/${firCase.year} • ${firCase.localPs}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "IO: ${firCase.io} | ${if (firCase.grossGms > 0) "${firCase.grossGms}g ${firCase.drugType}" else firCase.drugType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(text = statusText, tone = tone)
                        }
                    }
                }
            }
        }

        item {
            SectionCard(
                title = "High Court Cause List & Status Reports",
                badgeText = "${metrics.listedHcCount} Listed",
                badgeTone = BadgeTone.INDIGO,
                actionLabel = "Open HC Cell",
                onAction = { onNavigateTab(AntfTab.HIGH_COURT) }
            ) {
                if (metrics.activeHcPetitions.isEmpty()) {
                    Text(
                        text = "No pending High Court petitions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    metrics.activeHcPetitions.take(6).forEachIndexed { idx, petition ->
                        if (idx > 0) HorizontalDivider(color = antfColors.cardBorder, modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = petition.crmNo,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = LitigationIndigo600
                                    )
                                    StatusPill(
                                        text = petition.nextDate,
                                        tone = if (petition.status == "Listed") BadgeTone.ROSE else BadgeTone.NEUTRAL
                                    )
                                }
                                Text(
                                    text = "${petition.petitioner} (${petition.fir})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${petition.court} • ${petition.replyStatus.ifBlank { petition.category }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                onClick = { onDraftHcStatusReport(petition) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("dashboard_draft_report_${petition.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Report", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionCard(
                title = "DDC Ready Case Property (FSL Received)",
                badgeText = "${metrics.ddcReadyCount} Ready",
                badgeTone = BadgeTone.EMERALD,
                actionLabel = "DDC Register",
                onAction = { onNavigateTab(AntfTab.DRUGS_DDC) }
            ) {
                if (metrics.ddcReadyCases.isEmpty()) {
                    Text(
                        text = "All FSL-verified contraband has been disposed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    metrics.ddcReadyCases.take(6).forEachIndexed { idx, firCase ->
                        if (idx > 0) HorizontalDivider(color = antfColors.cardBorder, modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "FIR ${firCase.firNo}/${firCase.year} • ${firCase.localPs}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "IO: ${firCase.io} • FSL: ${firCase.fslDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = "${firCase.netPendingGms}g ${firCase.drugType}",
                                tone = BadgeTone.EMERALD
                            )
                        }
                    }
                }
            }
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 700.dp
                val slices = listOf(
                    ChartSlice("Under Investigation (UI)", metrics.uiCount, AuthorityAmber600),
                    ChartSlice("Under Trial (UT)", metrics.utCount, LitigationIndigo600),
                    ChartSlice("Convicted", metrics.convictedCount, ComplianceEmerald600),
                    ChartSlice("Acquittal / Cancelled", metrics.otherDecidedCount, Color(0xFF64748B))
                )
                if (wide) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SectionCard(
                            title = "Case Disposal & Stage Split",
                            badgeText = "Analytics",
                            badgeTone = BadgeTone.NEUTRAL,
                            modifier = Modifier.weight(1f)
                        ) {
                            StageDonutChart(slices = slices)
                        }
                        SectionCard(
                            title = "Investigating Officer Workload",
                            badgeText = "Top IOs",
                            badgeTone = BadgeTone.INDIGO,
                            modifier = Modifier.weight(1f)
                        ) {
                            IoWorkloadBarChart(items = metrics.ioTop, barColor = LitigationIndigo600)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SectionCard(
                            title = "Case Disposal & Stage Split",
                            badgeText = "Analytics",
                            badgeTone = BadgeTone.NEUTRAL
                        ) {
                            StageDonutChart(slices = slices)
                        }
                        SectionCard(
                            title = "Investigating Officer Workload",
                            badgeText = "Top IOs",
                            badgeTone = BadgeTone.INDIGO
                        ) {
                            IoWorkloadBarChart(items = metrics.ioTop, barColor = LitigationIndigo600)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

private data class KpiSpec(
    val title: String,
    val value: String,
    val subtitle: String,
    val accent: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tab: AntfTab
)

private data class DashboardMetrics(
    val totalFirs: Int,
    val uiCount: Int,
    val utCount: Int,
    val convictedCount: Int,
    val otherDecidedCount: Int,
    val challanAlertCount: Int,
    val inJailCount: Int,
    val unarrestedOrPoCount: Int,
    val ddcReadyCount: Int,
    val ddcPendingHeroinKg: Double,
    val activeHcCount: Int,
    val listedHcCount: Int,
    val vehiclesInPsCount: Int,
    val uiWithDeadlines: List<Pair<FirCase, com.example.data.ChallanDeadlineInfo>>,
    val ddcReadyCases: List<FirCase>,
    val activeHcPetitions: List<HcPetition>,
    val ioTop: List<Pair<String, Int>>
)

@Composable
fun SectionCard(
    title: String,
    badgeText: String,
    badgeTone: BadgeTone,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val antfColors = LocalAntfColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, antfColors.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StatusPill(text = badgeText, tone = badgeTone)
                }
                if (actionLabel != null && onAction != null) {
                    TextButton(onClick = onAction) {
                        Text(text = actionLabel, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}
