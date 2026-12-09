package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class AccusedPerson(
    val name: String = "",
    val address: String = "",
    val role: String = "Accused",
    val arrestDate: String = "",
    val status: String = "Jail",
    val jail: String = "Central Jail Ferozepur"
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name.take(160),
        "address" to address.take(200),
        "role" to role.take(120),
        "arrestDate" to arrestDate.take(40),
        "status" to status.take(40),
        "jail" to jail.take(120)
    )
}

@Keep
@IgnoreExtraProperties
data class FirCase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val firNo: String = "",
    val year: Long = 2026L,
    val date: String = "",
    val ps: String = "PS ANTF SAS Nagar",
    val localPs: String = "",
    val sections: String = "21, 29 NDPS Act",
    val qtyType: String = "Commercial",
    val stage: String = "UI",
    val io: String = "",
    val go: String = "Sh. Bhupinder Singh PPS",
    val fslDate: String = "N.R.",
    val ddcStatus: String = "FSL Pending",
    val drugType: String = "Heroin",
    val grossGms: Long = 0L,
    val sampleGms: Long = 0L,
    val netPendingGms: Long = 0L,
    val vehicle: String = "Nil",
    val vehicleStatus: String = "N/A",
    val accused: List<AccusedPerson> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HcPetition(
    @DocumentId val id: String = "",
    val userId: String = "",
    val crmNo: String = "",
    val petitioner: String = "",
    val fir: String = "",
    val sections: String = "21, 29 NDPS Act",
    val category: String = "Regular Bail",
    val nextDate: String = "Pending",
    val court: String = "High Court Chandigarh",
    val diary: String = "",
    val advocate: String = "",
    val status: String = "Pending",
    val replyStatus: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkspaceMeta(
    @DocumentId val id: String = "",
    val userId: String = "",
    val seededVersion: Long = 0L,
    val ediaryUrl: String = "https://prod.phhc.gov.in/?csrt=16591813867386531560",
    val bridgeUrl: String = "http://127.0.0.1:8765/antf-ediary-sync",
    val pollIntervalMinutes: Long = 30L,
    val driveAutoSyncEnabled: Boolean = false,
    val driveSyncIntervalHours: Long = 6L,
    val lastDriveSyncSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class HistoricalDdcDrive(
    val sr: Int,
    val date: String,
    val level: String,
    val cases: Int,
    val heroinKg: Double,
    val opiumKg: Double,
    val pills: Int,
    val poppyKg: Double,
    val iceKg: Double
)

data class ChallanDeadlineInfo(
    val daysPassed: Long,
    val daysLeft: Long,
    val dueDate: String
)

data class AccusedWithCase(
    val firCase: FirCase,
    val accused: AccusedPerson,
    val accusedIndex: Int
)

fun sanitizeFirestoreId(raw: String): String {
    val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    return cleaned.ifEmpty { "doc_${System.currentTimeMillis()}" }.take(120)
}
