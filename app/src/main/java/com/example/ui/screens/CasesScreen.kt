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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.FirCase
import com.example.data.LegalDocumentGenerator
import com.example.ui.components.BadgeTone
import com.example.ui.components.FilterChipRow
import com.example.ui.components.SearchInputField
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRose600
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAntfColors

@Composable
fun CasesScreen(
    cases: List<FirCase>,
    onRegisterFir: () -> Unit,
    onAiImport: () -> Unit,
    onEditFir: (FirCase) -> Unit,
    onDeleteFir: (FirCase) -> Unit
) {
    var stageFilter by remember { mutableStateOf("ALL") }
    var ioFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var ioMenuExpanded by remember { mutableStateOf(false) }
    var pendingDeleteCase by remember { mutableStateOf<FirCase?>(null) }

    val uniqueIos = remember(cases) {
        cases.map { it.io }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filteredCases = remember(cases, stageFilter, ioFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        cases.filter { c ->
            val matchStage = when (stageFilter) {
                "UI" -> c.stage == "UI"
                "UT" -> c.stage == "UT"
                "COMMERCIAL" -> c.qtyType == "Commercial" || c.qtyType == "Heavy"
                "DECIDED" -> c.stage == "Convicted" || c.stage == "Acquittal" || c.stage == "Cancellation"
                else -> true
            }
            val matchIo = ioFilter == "ALL" || c.io == ioFilter
            val matchQuery = q.isEmpty() ||
                c.firNo.lowercase().contains(q) ||
                c.localPs.lowercase().contains(q) ||
                c.io.lowercase().contains(q) ||
                c.drugType.lowercase().contains(q) ||
                c.vehicle.lowercase().contains(q) ||
                c.accused.any { it.name.lowercase().contains(q) }
            matchStage && matchIo && matchQuery
        }
    }

    if (pendingDeleteCase != null) {
        val target = pendingDeleteCase!!
        AlertDialog(
            onDismissRequest = { pendingDeleteCase = null },
            title = { Text("Delete FIR ${target.firNo}/${target.year}?") },
            text = {
                Text("This permanently deletes FIR ${target.firNo}/${target.year} (${target.localPs}) from the Range Register.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFir(target)
                        pendingDeleteCase = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRose600)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCase = null }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("cases_screen")
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "UI & UT Case Register",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Showing ${filteredCases.size} of ${cases.size} FIRs (2020–2026)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onAiImport,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("cases_ai_import_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("AI File", style = MaterialTheme.typography.labelMedium)
                        }
                        Button(
                            onClick = onRegisterFir,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("cases_new_fir_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("New FIR", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                FilterChipRow(
                    options = listOf(
                        "ALL" to "All FIRs",
                        "UI" to "UI (${cases.count { it.stage == "UI" }})",
                        "UT" to "UT (${cases.count { it.stage == "UT" }})",
                        "COMMERCIAL" to "Heavy / Comm.",
                        "DECIDED" to "Decided"
                    ),
                    selectedKey = stageFilter,
                    onSelect = { stageFilter = it },
                    testTagPrefix = "cases_filter"
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SearchInputField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Search FIR, Accused, IO, PS, Vehicle...",
                        testTag = "cases_search_input",
                        modifier = Modifier.weight(1f)
                    )

                    Box {
                        OutlinedButton(
                            onClick = { ioMenuExpanded = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("cases_io_filter_button")
                        ) {
                            Text(
                                text = if (ioFilter == "ALL") "All IOs" else ioFilter.split(" ").take(2).joinToString(" "),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Filter by IO")
                        }
                        DropdownMenu(
                            expanded = ioMenuExpanded,
                            onDismissRequest = { ioMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Investigating Officers") },
                                onClick = {
                                    ioFilter = "ALL"
                                    ioMenuExpanded = false
                                }
                            )
                            uniqueIos.forEach { ioName ->
                                DropdownMenuItem(
                                    text = { Text(ioName) },
                                    onClick = {
                                        ioFilter = ioName
                                        ioMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filteredCases.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No FIR records match the active filter and search criteria.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            items(filteredCases, key = { it.id }) { firCase ->
                FirCaseCard(
                    firCase = firCase,
                    onEdit = { onEditFir(firCase) },
                    onDelete = { pendingDeleteCase = firCase }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun FirCaseCard(
    firCase: FirCase,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val antfColors = LocalAntfColors.current
    val challan = remember(firCase.date, firCase.stage) {
        if (firCase.stage == "UI") LegalDocumentGenerator.calculate180DayChallan(firCase.date) else null
    }
    val stageTone = when (firCase.stage) {
        "UI" -> BadgeTone.AMBER
        "UT" -> BadgeTone.INDIGO
        "Convicted" -> BadgeTone.EMERALD
        else -> BadgeTone.NEUTRAL
    }
    val ddcTone = when {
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
            .testTag("fir_card_${firCase.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                        text = "FIR ${firCase.firNo}/${firCase.year}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusPill(text = firCase.stage, tone = stageTone)
                    StatusPill(text = firCase.qtyType, tone = if (firCase.qtyType == "Heavy") BadgeTone.ROSE else BadgeTone.NEUTRAL)
                }
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("edit_fir_${firCase.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit FIR ${firCase.firNo}",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("delete_fir_${firCase.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete FIR ${firCase.firNo}",
                            tint = AlertRose600
                        )
                    }
                }
            }

            Text(
                text = "Dt. ${firCase.date} • ${firCase.ps} (Local PS: ${firCase.localPs})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = firCase.sections,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.secondary
            )

            HorizontalDivider(color = antfColors.cardBorder)

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("IO: ${firCase.io}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    Text(
                        "GO: ${firCase.go}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (firCase.grossGms > 0) "${firCase.grossGms}g ${firCase.drugType}" else firCase.drugType,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "FSL: ${firCase.fslDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (firCase.vehicle.isNotBlank() && !firCase.vehicle.equals("Nil", ignoreCase = true)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DirectionsCar,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${firCase.vehicle} (${firCase.vehicleStatus})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (firCase.accused.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    firCase.accused.take(4).forEach { person ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = person.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(
                                text = person.status,
                                tone = when (person.status) {
                                    "Jail" -> BadgeTone.VIOLET
                                    "Bail" -> BadgeTone.EMERALD
                                    "Not Arrested", "PO" -> BadgeTone.ROSE
                                    else -> BadgeTone.NEUTRAL
                                }
                            )
                        }
                    }
                    if (firCase.accused.size > 4) {
                        Text(
                            text = "+${firCase.accused.size - 4} more accused",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(text = firCase.ddcStatus, tone = ddcTone)
                if (challan != null) {
                    StatusPill(
                        text = if (challan.daysLeft < 0) "180d Overdue" else "Challan Due: ${challan.dueDate} (${challan.daysLeft}d)",
                        tone = if (challan.daysLeft <= 45) BadgeTone.ROSE else BadgeTone.EMERALD
                    )
                }
            }
        }
    }
}
