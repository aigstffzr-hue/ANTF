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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import com.example.data.AccusedWithCase
import com.example.data.FirCase
import com.example.ui.components.BadgeTone
import com.example.ui.components.FilterChipRow
import com.example.ui.components.SearchInputField
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAntfColors

@Composable
fun AccusedScreen(
    cases: List<FirCase>,
    onUpdateStatus: (FirCase, Int, String) -> Unit
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }

    val flattened = remember(cases) {
        cases.flatMap { firCase ->
            firCase.accused.mapIndexed { idx, person ->
                AccusedWithCase(firCase = firCase, accused = person, accusedIndex = idx)
            }
        }
    }

    val filtered = remember(flattened, statusFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        flattened.filter { item ->
            val matchStatus = statusFilter == "ALL" || item.accused.status == statusFilter
            val matchQuery = q.isEmpty() ||
                item.accused.name.lowercase().contains(q) ||
                item.accused.address.lowercase().contains(q) ||
                item.firCase.firNo.lowercase().contains(q) ||
                item.firCase.localPs.lowercase().contains(q) ||
                item.accused.jail.lowercase().contains(q)
            matchStatus && matchQuery
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("accused_screen")
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Accused, Custody & Proclaimed Offenders",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Showing ${filtered.size} of ${flattened.size} accused profiles across Range FIRs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FilterChipRow(
                    options = listOf(
                        "ALL" to "All (${flattened.size})",
                        "Jail" to "In Jail (${flattened.count { it.accused.status == "Jail" }})",
                        "Bail" to "On Bail (${flattened.count { it.accused.status == "Bail" }})",
                        "Not Arrested" to "Not Arrested (${flattened.count { it.accused.status == "Not Arrested" }})",
                        "PO" to "PO (${flattened.count { it.accused.status == "PO" }})"
                    ),
                    selectedKey = statusFilter,
                    onSelect = { statusFilter = it },
                    testTagPrefix = "accused_filter"
                )

                SearchInputField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search accused name, village, jail, FIR...",
                    testTag = "accused_search_input"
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
                        text = "No accused records match the active filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            items(
                items = filtered,
                key = { "${it.firCase.id}_${it.accusedIndex}_${it.accused.name}" }
            ) { item ->
                AccusedCard(
                    item = item,
                    onUpdateStatus = { newStatus ->
                        onUpdateStatus(item.firCase, item.accusedIndex, newStatus)
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun AccusedCard(
    item: AccusedWithCase,
    onUpdateStatus: (String) -> Unit
) {
    val antfColors = LocalAntfColors.current
    val person = item.accused
    val fir = item.firCase

    val tone = when (person.status) {
        "Jail" -> BadgeTone.VIOLET
        "Bail" -> BadgeTone.EMERALD
        "Not Arrested", "PO" -> BadgeTone.ROSE
        else -> BadgeTone.NEUTRAL
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, antfColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("accused_card_${fir.id}_${item.accusedIndex}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = person.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = person.address.ifBlank { "Address not recorded" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(text = person.status, tone = tone)
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "FIR ${fir.firNo}/${fir.year} • ${fir.localPs}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = person.role,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Arrest: ${person.arrestDate.ifBlank { "Pending" }} • Custody/Bail: ${person.jail.ifBlank { "-" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = antfColors.cardBorder)

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val quickButtons = listOf("Jail", "Bail", "PO")
                quickButtons.forEach { targetStatus ->
                    val isCurrent = person.status == targetStatus
                    if (isCurrent) {
                        FilledTonalButton(
                            onClick = { onUpdateStatus(targetStatus) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("accused_set_${targetStatus.lowercase()}_${fir.id}_${item.accusedIndex}")
                        ) {
                            Text(targetStatus, style = MaterialTheme.typography.labelMedium)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onUpdateStatus(targetStatus) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("accused_set_${targetStatus.lowercase()}_${fir.id}_${item.accusedIndex}")
                        ) {
                            Text(targetStatus, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
