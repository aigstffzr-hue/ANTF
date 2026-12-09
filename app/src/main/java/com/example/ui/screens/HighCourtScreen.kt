package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HcPetition
import com.example.ui.components.BadgeTone
import com.example.ui.components.FilterChipRow
import com.example.ui.components.SearchInputField
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LitigationIndigo600
import com.example.ui.theme.LocalAntfColors

@Composable
fun HighCourtScreen(
    petitions: List<HcPetition>,
    onAddPetition: () -> Unit,
    onEditPetition: (HcPetition) -> Unit,
    onOpenStatusReport: (HcPetition) -> Unit,
    onOpenEDiarySync: () -> Unit,
    onOpenBridgeConfig: () -> Unit
) {
    var filter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(petitions, filter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        petitions.filter { p ->
            val matchFilter = when (filter) {
                "LISTED" -> p.status == "Listed"
                "PENDING" -> !p.status.startsWith("Disposed")
                "DISPOSED" -> p.status.startsWith("Disposed")
                else -> true
            }
            val matchQuery = q.isEmpty() ||
                p.crmNo.lowercase().contains(q) ||
                p.petitioner.lowercase().contains(q) ||
                p.fir.lowercase().contains(q) ||
                p.court.lowercase().contains(q) ||
                p.advocate.lowercase().contains(q)
            matchFilter && matchQuery
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("high_court_screen")
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "High Court Bail & Writ Cell",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Punjab & Haryana High Court & Supreme Court litigation tracker (${filtered.size} of ${petitions.size})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onAddPetition,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hc_add_petition_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Add Petition", style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = onOpenEDiarySync,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hc_sync_ediary_button")
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Sync eDiary", style = MaterialTheme.typography.labelMedium)
                    }
                }

                OutlinedButton(
                    onClick = onOpenBridgeConfig,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hc_bridge_config_button")
                ) {
                    Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Configure Direct PHHC eDiary Bridge", style = MaterialTheme.typography.labelMedium)
                }

                FilterChipRow(
                    options = listOf(
                        "ALL" to "All (${petitions.size})",
                        "LISTED" to "Listed (${petitions.count { it.status == "Listed" }})",
                        "PENDING" to "Active (${petitions.count { !it.status.startsWith("Disposed") }})",
                        "DISPOSED" to "Disposed (${petitions.count { it.status.startsWith("Disposed") }})"
                    ),
                    selectedKey = filter,
                    onSelect = { filter = it },
                    testTagPrefix = "hc_filter"
                )

                SearchInputField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search CRM-M, Petitioner, FIR, Advocate...",
                    testTag = "hc_search_input"
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No High Court petitions match your filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { petition ->
                HcPetitionCard(
                    petition = petition,
                    onEdit = { onEditPetition(petition) },
                    onDraftStatusReport = { onOpenStatusReport(petition) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun HcPetitionCard(
    petition: HcPetition,
    onEdit: () -> Unit,
    onDraftStatusReport: () -> Unit
) {
    val antfColors = LocalAntfColors.current
    val statusTone = when {
        petition.status == "Listed" -> BadgeTone.ROSE
        petition.status == "Disposed - Bail Allowed" -> BadgeTone.EMERALD
        petition.status.startsWith("Disposed") -> BadgeTone.NEUTRAL
        else -> BadgeTone.AMBER
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, antfColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hc_card_${petition.id}")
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
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = petition.crmNo,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = LitigationIndigo600
                    )
                    Text(
                        text = "${petition.category} • Diary: ${petition.diary.ifBlank { "N/A" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = petition.status, tone = statusTone)
            }

            Text(
                text = petition.petitioner,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "${petition.fir} • ${petition.sections}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Next Date: ${petition.nextDate}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (petition.status == "Listed") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = petition.court,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (petition.advocate.isNotBlank() || petition.replyStatus.isNotBlank()) {
                Text(
                    text = buildString {
                        if (petition.advocate.isNotBlank()) append("Counsel: ${petition.advocate}")
                        if (petition.advocate.isNotBlank() && petition.replyStatus.isNotBlank()) append(" | ")
                        if (petition.replyStatus.isNotBlank()) append(petition.replyStatus)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = antfColors.cardBorder)

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hc_edit_${petition.id}")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Edit", style = MaterialTheme.typography.labelMedium)
                }
                FilledTonalButton(
                    onClick = onDraftStatusReport,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hc_report_${petition.id}")
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Status Report", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
