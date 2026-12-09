package com.example.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import com.example.data.AccusedPerson
import com.example.data.FirCase
import com.example.data.HcPetition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FirFormDialog(
    initialCase: FirCase?,
    currentUserId: String,
    onDismiss: () -> Unit,
    onSave: (FirCase, Boolean) -> Unit
) {
    val isEdit = initialCase != null
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    var firNo by remember { mutableStateOf(initialCase?.firNo ?: "") }
    var yearStr by remember { mutableStateOf((initialCase?.year ?: 2026L).toString()) }
    var date by remember { mutableStateOf(initialCase?.date ?: today) }
    var localPs by remember { mutableStateOf(initialCase?.localPs ?: "") }
    var sections by remember { mutableStateOf(initialCase?.sections ?: "21, 29 NDPS Act") }
    var qtyType by remember { mutableStateOf(initialCase?.qtyType ?: "Commercial") }
    var stage by remember { mutableStateOf(initialCase?.stage ?: "UI") }
    var io by remember { mutableStateOf(initialCase?.io ?: "") }
    var go by remember { mutableStateOf(initialCase?.go ?: "Sh. Bhupinder Singh PPS") }
    var drugType by remember { mutableStateOf(initialCase?.drugType ?: "Heroin") }
    var grossStr by remember { mutableStateOf((initialCase?.grossGms ?: 0L).toString()) }
    var sampleStr by remember { mutableStateOf((initialCase?.sampleGms ?: 10L).toString()) }
    var fslDate by remember { mutableStateOf(initialCase?.fslDate ?: "N.R.") }
    var ddcStatus by remember { mutableStateOf(initialCase?.ddcStatus ?: "FSL Pending") }
    var vehicle by remember { mutableStateOf(initialCase?.vehicle ?: "Nil") }
    var vehicleStatus by remember { mutableStateOf(initialCase?.vehicleStatus ?: "In PS Malkhana") }
    var primaryAccusedName by remember {
        mutableStateOf(initialCase?.accused?.firstOrNull()?.name ?: "")
    }
    var primaryAccusedAddr by remember {
        mutableStateOf(initialCase?.accused?.firstOrNull()?.address ?: "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEdit) "Edit FIR ${initialCase?.firNo}/${initialCase?.year}" else "Register New ANTF FIR",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = firNo,
                        onValueChange = { firNo = it },
                        label = { Text("FIR No *") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fir_dialog_number_input")
                    )
                    OutlinedTextField(
                        value = yearStr,
                        onValueChange = { yearStr = it.filter(Char::isDigit).take(4) },
                        label = { Text("Year") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = localPs,
                        onValueChange = { localPs = it },
                        label = { Text("Local PS / Area *") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fir_dialog_local_ps_input")
                    )
                }

                OutlinedTextField(
                    value = sections,
                    onValueChange = { sections = it },
                    label = { Text("Sections") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Stage", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("UI", "UT", "Convicted", "Acquittal").forEach { st ->
                        FilterChip(
                            selected = stage == st,
                            onClick = { stage = st },
                            label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text("Quantity Type", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Commercial", "Heavy", "Intermediate").forEach { qt ->
                        FilterChip(
                            selected = qtyType == qt,
                            onClick = { qtyType = qt },
                            label = { Text(qt, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = io,
                    onValueChange = { io = it },
                    label = { Text("Investigating Officer (IO) *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fir_dialog_io_input")
                )

                OutlinedTextField(
                    value = go,
                    onValueChange = { go = it },
                    label = { Text("Gazetted Officer (GO)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = drugType,
                        onValueChange = { drugType = it },
                        label = { Text("Drug Type") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = grossStr,
                        onValueChange = { grossStr = it.filter(Char::isDigit) },
                        label = { Text("Gross (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sampleStr,
                        onValueChange = { sampleStr = it.filter(Char::isDigit) },
                        label = { Text("Sample (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fslDate,
                        onValueChange = { fslDate = it },
                        label = { Text("FSL Date / N.R.") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("DDC Status", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("FSL Pending", "DDC Ready", "Disposed (DDC)").forEach { ds ->
                        FilterChip(
                            selected = ddcStatus == ds,
                            onClick = { ddcStatus = ds },
                            label = { Text(ds, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = vehicle,
                    onValueChange = { vehicle = it },
                    label = { Text("Seized Vehicle / Property") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = vehicleStatus,
                    onValueChange = { vehicleStatus = it },
                    label = { Text("Vehicle Custody Status") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isEdit) {
                    OutlinedTextField(
                        value = primaryAccusedName,
                        onValueChange = { primaryAccusedName = it },
                        label = { Text("Main Accused Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = primaryAccusedAddr,
                        onValueChange = { primaryAccusedAddr = it },
                        label = { Text("Accused Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val gross = grossStr.toLongOrNull() ?: 0L
                    val sample = sampleStr.toLongOrNull() ?: 0L
                    val netPending = if (ddcStatus.startsWith("Disposed")) 0L else (gross - sample).coerceAtLeast(0L)
                    val accusedList = if (isEdit) {
                        initialCase?.accused.orEmpty()
                    } else if (primaryAccusedName.isNotBlank()) {
                        listOf(
                            AccusedPerson(
                                name = primaryAccusedName.trim(),
                                address = primaryAccusedAddr.trim().ifBlank { localPs.trim() },
                                role = "Main Accused",
                                arrestDate = date.trim(),
                                status = "Jail",
                                jail = "Central Jail Ferozepur"
                            )
                        )
                    } else {
                        emptyList()
                    }
                    val built = FirCase(
                        id = initialCase?.id ?: "",
                        userId = currentUserId,
                        firNo = firNo.trim(),
                        year = yearStr.toLongOrNull() ?: 2026L,
                        date = date.trim().ifBlank { today },
                        ps = initialCase?.ps ?: "PS ANTF SAS Nagar",
                        localPs = localPs.trim(),
                        sections = sections.trim(),
                        qtyType = qtyType,
                        stage = stage,
                        io = io.trim().ifBlank { "ANTF IO" },
                        go = go.trim().ifBlank { "DSP ANTF FZR" },
                        fslDate = fslDate.trim().ifBlank { "N.R." },
                        ddcStatus = ddcStatus,
                        drugType = drugType.trim().ifBlank { "Heroin" },
                        grossGms = gross,
                        sampleGms = sample,
                        netPendingGms = netPending,
                        vehicle = vehicle.trim().ifBlank { "Nil" },
                        vehicleStatus = vehicleStatus.trim().ifBlank { "N/A" },
                        accused = accusedList
                    )
                    onSave(built, isEdit)
                },
                enabled = firNo.isNotBlank() && localPs.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("fir_dialog_save_button")
            ) {
                Text(if (isEdit) "Save Changes" else "Register FIR")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun HcPetitionFormDialog(
    initialPetition: HcPetition?,
    currentUserId: String,
    onDismiss: () -> Unit,
    onSave: (HcPetition, Boolean) -> Unit
) {
    val isEdit = initialPetition != null

    var crmNo by remember { mutableStateOf(initialPetition?.crmNo ?: "") }
    var petitioner by remember { mutableStateOf(initialPetition?.petitioner ?: "") }
    var fir by remember { mutableStateOf(initialPetition?.fir ?: "") }
    var sections by remember { mutableStateOf(initialPetition?.sections ?: "21, 29 NDPS Act") }
    var category by remember { mutableStateOf(initialPetition?.category ?: "Regular Bail") }
    var nextDate by remember { mutableStateOf(initialPetition?.nextDate ?: "Pending") }
    var court by remember { mutableStateOf(initialPetition?.court ?: "High Court Chandigarh") }
    var diary by remember { mutableStateOf(initialPetition?.diary ?: "") }
    var advocate by remember { mutableStateOf(initialPetition?.advocate ?: "") }
    var status by remember { mutableStateOf(initialPetition?.status ?: "Listed") }
    var replyStatus by remember { mutableStateOf(initialPetition?.replyStatus ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEdit) "Edit ${initialPetition?.crmNo}" else "Add High Court Petition",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = crmNo,
                    onValueChange = { crmNo = it },
                    label = { Text("Case No (e.g., CRM-M-12345-2026) *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hc_dialog_crm_input")
                )
                OutlinedTextField(
                    value = petitioner,
                    onValueChange = { petitioner = it },
                    label = { Text("Petitioner Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hc_dialog_petitioner_input")
                )
                OutlinedTextField(
                    value = fir,
                    onValueChange = { fir = it },
                    label = { Text("Linked FIR (e.g., FIR 115/2025)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sections,
                    onValueChange = { sections = it },
                    label = { Text("Sections") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = nextDate,
                        onValueChange = { nextDate = it },
                        label = { Text("Next Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = court,
                    onValueChange = { court = it },
                    label = { Text("Court / Bench") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = diary,
                        onValueChange = { diary = it },
                        label = { Text("Diary No") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = advocate,
                        onValueChange = { advocate = it },
                        label = { Text("Advocate") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Status", style = MaterialTheme.typography.labelMedium)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Listed", "Pending").forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Disposed - Bail Allowed", "Disposed - Dismissed").forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = replyStatus,
                    onValueChange = { replyStatus = it },
                    label = { Text("Reply / Affidavit Status") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val built = HcPetition(
                        id = initialPetition?.id ?: "",
                        userId = currentUserId,
                        crmNo = crmNo.trim().uppercase(),
                        petitioner = petitioner.trim(),
                        fir = fir.trim().ifBlank { "Linked FIR" },
                        sections = sections.trim().ifBlank { "21, 29 NDPS Act" },
                        category = category.trim().ifBlank { "Regular Bail" },
                        nextDate = nextDate.trim().ifBlank { "Pending" },
                        court = court.trim().ifBlank { "High Court Chandigarh" },
                        diary = diary.trim(),
                        advocate = advocate.trim(),
                        status = status,
                        replyStatus = replyStatus.trim()
                    )
                    onSave(built, isEdit)
                },
                enabled = crmNo.isNotBlank() && petitioner.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("hc_dialog_save_button")
            ) {
                Text(if (isEdit) "Save Changes" else "Add Petition")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
