package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class AntfRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUid != null) {
            check(uid == expectedUid) { "Signed-in user changed; refusing cross-user write." }
        }
        return uid
    }

    private fun firCasesCol(uid: String) =
        db.collection("users").document(uid).collection("firCases")

    private fun hcPetitionsCol(uid: String) =
        db.collection("users").document(uid).collection("hcPetitions")

    private fun metadataDoc(uid: String) =
        db.collection("users").document(uid).collection("metadata").document("workspace")

    fun observeFirCases(userId: String): Flow<List<FirCase>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/firCases"
        emitAll(
            firCasesCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirCase::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareByDescending<FirCase> { it.date }.thenByDescending { it.firNo.toIntOrNull() ?: 0 })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeHcPetitions(userId: String): Flow<List<HcPetition>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/hcPetitions"
        emitAll(
            hcPetitionsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HcPetition::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<HcPetition> {
                            when {
                                it.status == "Listed" -> 0
                                !it.status.startsWith("Disposed") -> 1
                                else -> 2
                            }
                        }.thenBy { it.nextDate }.thenBy { it.crmNo }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWorkspaceMeta(userId: String): Flow<WorkspaceMeta> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/metadata/workspace"
        emitAll(
            metadataDoc(uid)
                .snapshots()
                .map { snap ->
                    snap.toObject(
                        WorkspaceMeta::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: WorkspaceMeta(id = "workspace", userId = uid)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureSeeded(userId: String): Result<Boolean> {
        val metaPath = "users/$userId/metadata/workspace"
        return try {
            val uid = requireUserId(userId)
            val snap = metadataDoc(uid).get().await()
            val seededVersion = (snap.getLong("seededVersion") ?: 0L)
            if (snap.exists() && seededVersion >= 1L) {
                return Result.success(false)
            }

            val seedCases = AntfSeedCases.initialCases(uid)
            val seedPetitions = AntfSeedHighCourt.initialPetitions(uid)

            val batch = db.batch()
            seedCases.forEach { firCase ->
                val docId = sanitizeFirestoreId(firCase.id)
                batch.set(firCasesCol(uid).document(docId), firCaseToCreateMap(uid, firCase))
            }
            seedPetitions.forEach { petition ->
                val docId = sanitizeFirestoreId(petition.id)
                batch.set(hcPetitionsCol(uid).document(docId), hcPetitionToCreateMap(uid, petition))
            }
            val metaPayload = mapOf(
                "userId" to uid,
                "seededVersion" to 1L,
                "ediaryUrl" to "https://prod.phhc.gov.in/?csrt=16591813867386531560",
                "bridgeUrl" to "http://127.0.0.1:8765/antf-ediary-sync",
                "pollIntervalMinutes" to 30L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(metadataDoc(uid), metaPayload)
            batch.commit().await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, metaPath)
            Result.failure(e)
        }
    }

    suspend fun saveFirCase(userId: String, firCase: FirCase, isEdit: Boolean): Result<Unit> {
        val docId = if (isEdit && firCase.id.isNotBlank()) {
            sanitizeFirestoreId(firCase.id)
        } else {
            sanitizeFirestoreId("${firCase.year}-${firCase.firNo}-${System.currentTimeMillis() % 10000}")
        }
        val docPath = "users/$userId/firCases/$docId"
        return try {
            val uid = requireUserId(userId)
            val validated = sanitizeFirCase(uid, firCase)
            val ref = firCasesCol(uid).document(docId)
            if (isEdit && firCase.id.isNotBlank()) {
                ref.update(firCaseToUpdateMap(validated)).await()
            } else {
                ref.set(firCaseToCreateMap(uid, validated)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFirCase(userId: String, caseId: String): Result<Unit> {
        val safeId = sanitizeFirestoreId(caseId)
        val docPath = "users/$userId/firCases/$safeId"
        return try {
            val uid = requireUserId(userId)
            firCasesCol(uid).document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAccusedStatus(
        userId: String,
        firCase: FirCase,
        accusedIndex: Int,
        newStatus: String
    ): Result<Unit> {
        val safeId = sanitizeFirestoreId(firCase.id)
        val docPath = "users/$userId/firCases/$safeId"
        return try {
            val uid = requireUserId(userId)
            val updatedList = firCase.accused.toMutableList()
            if (accusedIndex !in updatedList.indices) {
                return Result.failure(IllegalArgumentException("Invalid accused index"))
            }
            val current = updatedList[accusedIndex]
            val updatedJail = when (newStatus) {
                "Bail" -> "Released on Bail (Updated)"
                "Jail" -> "Central Jail Ferozepur"
                "PO" -> "Proclaimed Offender"
                else -> "-"
            }
            updatedList[accusedIndex] = current.copy(status = newStatus, jail = updatedJail)
            firCasesCol(uid).document(safeId).update(
                mapOf(
                    "accused" to updatedList.take(25).map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markCaseDisposed(userId: String, caseId: String): Result<Unit> {
        val safeId = sanitizeFirestoreId(caseId)
        val docPath = "users/$userId/firCases/$safeId"
        return try {
            val uid = requireUserId(userId)
            firCasesCol(uid).document(safeId).update(
                mapOf(
                    "ddcStatus" to "Disposed (DDC)",
                    "netPendingGms" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveHcPetition(
        userId: String,
        petition: HcPetition,
        isEdit: Boolean,
        existingCases: List<FirCase>
    ): Result<Unit> {
        val docId = if (isEdit && petition.id.isNotBlank()) {
            sanitizeFirestoreId(petition.id)
        } else {
            sanitizeFirestoreId(petition.crmNo)
        }
        val docPath = "users/$userId/hcPetitions/$docId"
        return try {
            val uid = requireUserId(userId)
            val validated = sanitizeHcPetition(uid, petition)
            val ref = hcPetitionsCol(uid).document(docId)
            if (isEdit && petition.id.isNotBlank()) {
                ref.update(hcPetitionToUpdateMap(validated)).await()
            } else {
                ref.set(hcPetitionToCreateMap(uid, validated)).await()
            }

            if (validated.status == "Disposed - Bail Allowed") {
                val firNum = Regex("FIR\\s*(\\d+)", RegexOption.IGNORE_CASE)
                    .find(validated.fir)?.groupValues?.getOrNull(1)
                if (firNum != null) {
                    val linked = existingCases.firstOrNull { it.firNo == firNum }
                    if (linked != null) {
                        val firstWord = validated.petitioner.substringBefore(" ").lowercase()
                        val idx = linked.accused.indexOfFirst { it.name.lowercase().contains(firstWord) }
                        if (idx >= 0) {
                            val updatedAccused = linked.accused.toMutableList()
                            updatedAccused[idx] = updatedAccused[idx].copy(
                                status = "Bail",
                                jail = "High Court Bail (${validated.crmNo})"
                            )
                            firCasesCol(uid).document(sanitizeFirestoreId(linked.id)).update(
                                mapOf(
                                    "accused" to updatedAccused.take(25).map { it.toMap() },
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun mergeParsedEDiary(
        userId: String,
        entries: List<LegalDocumentGenerator.ParsedEDiaryEntry>,
        existingPetitions: List<HcPetition>
    ): Result<Pair<Int, Int>> {
        val path = "users/$userId/hcPetitions"
        return try {
            val uid = requireUserId(userId)
            var added = 0
            var updated = 0
            val existingByCrm = existingPetitions.associateBy { it.crmNo.uppercase() }
            val batch = db.batch()
            entries.take(150).forEach { entry ->
                val existing = existingByCrm[entry.crmNo.uppercase()]
                if (existing != null) {
                    val ref = hcPetitionsCol(uid).document(sanitizeFirestoreId(existing.id))
                    batch.update(
                        ref,
                        mapOf(
                            "nextDate" to entry.nextDate.take(60),
                            "court" to entry.court.take(120),
                            "status" to entry.status.take(60),
                            "replyStatus" to existing.replyStatus.take(240),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    updated++
                } else {
                    val docId = sanitizeFirestoreId(entry.crmNo)
                    val newPetition = HcPetition(
                        id = docId,
                        userId = uid,
                        crmNo = entry.crmNo,
                        petitioner = entry.petitioner,
                        fir = entry.fir,
                        sections = "21, 29 NDPS Act",
                        category = entry.category,
                        nextDate = entry.nextDate,
                        court = entry.court,
                        diary = "",
                        advocate = "",
                        status = entry.status,
                        replyStatus = "Synced from PHHC eDiary / Court Assistant"
                    )
                    batch.set(hcPetitionsCol(uid).document(docId), hcPetitionToCreateMap(uid, sanitizeHcPetition(uid, newPetition)))
                    added++
                }
            }
            if (added > 0 || updated > 0) {
                batch.commit().await()
            }
            Result.success(added to updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBridgeConfig(
        userId: String,
        ediaryUrl: String,
        bridgeUrl: String,
        pollMinutes: Long
    ): Result<Unit> {
        val path = "users/$userId/metadata/workspace"
        return try {
            val uid = requireUserId(userId)
            val safePoll = pollMinutes.coerceIn(0L, 1440L)
            val snap = metadataDoc(uid).get().await()
            if (snap.exists()) {
                metadataDoc(uid).update(
                    mapOf(
                        "ediaryUrl" to ediaryUrl.trim().take(300),
                        "bridgeUrl" to bridgeUrl.trim().take(300),
                        "pollIntervalMinutes" to safePoll,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                metadataDoc(uid).set(
                    mapOf(
                        "userId" to uid,
                        "seededVersion" to 1L,
                        "ediaryUrl" to ediaryUrl.trim().take(300),
                        "bridgeUrl" to bridgeUrl.trim().take(300),
                        "pollIntervalMinutes" to safePoll,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDriveSyncSettings(
        userId: String,
        autoSyncEnabled: Boolean,
        intervalHours: Long
    ): Result<Unit> {
        val path = "users/$userId/metadata/workspace"
        return try {
            val uid = requireUserId(userId)
            val safeHours = intervalHours.coerceIn(1L, 24L)
            val snap = metadataDoc(uid).get().await()
            if (snap.exists()) {
                metadataDoc(uid).update(
                    mapOf(
                        "driveAutoSyncEnabled" to autoSyncEnabled,
                        "driveSyncIntervalHours" to safeHours,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                metadataDoc(uid).set(
                    mapOf(
                        "userId" to uid,
                        "seededVersion" to 1L,
                        "ediaryUrl" to "https://prod.phhc.gov.in/?csrt=16591813867386531560",
                        "bridgeUrl" to "http://127.0.0.1:8765/antf-ediary-sync",
                        "pollIntervalMinutes" to 30L,
                        "driveAutoSyncEnabled" to autoSyncEnabled,
                        "driveSyncIntervalHours" to safeHours,
                        "lastDriveSyncSummary" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDriveSyncStatus(userId: String, summary: String): Result<Unit> {
        val path = "users/$userId/metadata/workspace"
        return try {
            val uid = requireUserId(userId)
            val snap = metadataDoc(uid).get().await()
            if (snap.exists()) {
                metadataDoc(uid).update(
                    mapOf(
                        "lastDriveSyncSummary" to summary.take(380),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun importMasterCsv(
        userId: String,
        csvText: String,
        existingCases: List<FirCase>
    ): Result<Int> {
        val path = "users/$userId/firCases"
        return try {
            val uid = requireUserId(userId)
            val lines = csvText.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.size < 2) return Result.success(0)

            val headers = lines.first().split(",").map { it.trim().lowercase() }
            val firIdx = headers.indexOfFirst { it.contains("fir") }.takeIf { it >= 0 } ?: 0
            val yearIdx = headers.indexOfFirst { it.contains("year") }
            val dateIdx = headers.indexOfFirst { it.contains("date") && !it.contains("fsl") && !it.contains("disp") }
            val psIdx = headers.indexOfFirst { it.contains("local") || it == "ps" }
            val ioIdx = headers.indexOfFirst { it.contains("io") }
            val grossIdx = headers.indexOfFirst { it.contains("heroin") || it.contains("herion") || it.contains("gross") }
            val fslIdx = headers.indexOfFirst { it.contains("fsl") }
            val dispIdx = headers.indexOfFirst { it.contains("dispose") }

            val existingMap = existingCases.associateBy { "${it.year}-${it.firNo}" }
            val batch = db.batch()
            var count = 0

            lines.drop(1).take(120).forEach { row ->
                val cols = row.split(",").map { it.trim().removeSurrounding("\"") }
                val firNo = cols.getOrNull(firIdx)?.takeIf { it.isNotBlank() } ?: return@forEach
                val year = cols.getOrNull(yearIdx)?.toLongOrNull() ?: 2026L
                val fsl = cols.getOrNull(fslIdx).orEmpty().ifBlank { "N.R." }
                val disp = cols.getOrNull(dispIdx).orEmpty()
                val gross = cols.getOrNull(grossIdx)?.toDoubleOrNull()?.toLong()?.coerceAtLeast(0L) ?: 0L
                val isDisposed = disp.isNotBlank() && !disp.startsWith("N.D", ignoreCase = true)

                val existing = existingMap["$year-$firNo"]
                if (existing != null) {
                    val updates = mutableMapOf<String, Any>(
                        "fslDate" to fsl.take(60),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (isDisposed) {
                        updates["ddcStatus"] = "Disposed ($disp)".take(80)
                        updates["netPendingGms"] = 0L
                    } else if (fsl != "N.R." && existing.ddcStatus == "FSL Pending") {
                        updates["ddcStatus"] = "DDC Ready"
                    }
                    batch.update(firCasesCol(uid).document(sanitizeFirestoreId(existing.id)), updates)
                    count++
                } else {
                    val docId = sanitizeFirestoreId("$year-$firNo")
                    val ddcStatus = when {
                        isDisposed -> "Disposed ($disp)".take(80)
                        fsl != "N.R." -> "DDC Ready"
                        else -> "FSL Pending"
                    }
                    val newCase = sanitizeFirCase(
                        uid,
                        FirCase(
                            id = docId,
                            userId = uid,
                            firNo = firNo,
                            year = year,
                            date = cols.getOrNull(dateIdx).orEmpty().ifBlank { "$year-01-01" },
                            ps = "PS ANTF SAS Nagar",
                            localPs = cols.getOrNull(psIdx).orEmpty(),
                            sections = "21 NDPS Act",
                            qtyType = if (gross >= 2000L) "Heavy" else "Commercial",
                            stage = "UT",
                            io = cols.getOrNull(ioIdx).orEmpty().ifBlank { "ANTF IO" },
                            go = "DSP ANTF FZR",
                            fslDate = fsl,
                            ddcStatus = ddcStatus,
                            drugType = "Heroin",
                            grossGms = gross,
                            sampleGms = if (gross > 20L) 10L else 0L,
                            netPendingGms = if (isDisposed) 0L else (gross - if (gross > 20L) 10L else 0L).coerceAtLeast(0L),
                            vehicle = "Nil",
                            vehicleStatus = "N/A",
                            accused = emptyList()
                        )
                    )
                    batch.set(firCasesCol(uid).document(docId), firCaseToCreateMap(uid, newCase))
                    count++
                }
            }
            if (count > 0) batch.commit().await()
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    data class AiImportApplyResult(
        val firsAdded: Int,
        val firsUpdated: Int,
        val hcAdded: Int,
        val hcUpdated: Int
    )

    suspend fun applyAiDocumentImport(
        userId: String,
        firUpdates: List<AiExtractedFirUpdate>,
        hcUpdates: List<AiExtractedHcUpdate>,
        existingCases: List<FirCase>,
        existingPetitions: List<HcPetition>
    ): Result<AiImportApplyResult> {
        val path = "users/$userId/firCases"
        return try {
            val uid = requireUserId(userId)
            val existingFirByKey = existingCases.associateBy { "${it.year}-${normalizeFirNo(it.firNo)}" }
            val existingHcByCrm = existingPetitions.associateBy { it.crmNo.uppercase() }

            val operations = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
            var firsAdded = 0
            var firsUpdated = 0
            var hcAdded = 0
            var hcUpdated = 0

            firUpdates.forEach { upd ->
                val normFir = normalizeFirNo(upd.firNo)
                val existing = existingFirByKey["${upd.year}-$normFir"]
                if (existing != null) {
                    val mergedAccused = mergeAccusedLists(existing.accused, upd.accused)
                    val newGross = upd.grossGms ?: existing.grossGms
                    val newSample = upd.sampleGms ?: existing.sampleGms
                    val newDdc = upd.ddcStatus.ifBlank { existing.ddcStatus }
                    val newNetPending = when {
                        newDdc.startsWith("Disposed", ignoreCase = true) -> 0L
                        upd.netPendingGms != null -> upd.netPendingGms
                        upd.grossGms != null || upd.sampleGms != null -> (newGross - newSample).coerceAtLeast(0L)
                        else -> existing.netPendingGms
                    }
                    val merged = sanitizeFirCase(
                        uid,
                        existing.copy(
                            date = upd.date.ifBlank { existing.date },
                            ps = upd.ps.ifBlank { existing.ps },
                            localPs = upd.localPs.ifBlank { existing.localPs },
                            sections = upd.sections.ifBlank { existing.sections },
                            qtyType = upd.qtyType.ifBlank { existing.qtyType },
                            stage = upd.stage.ifBlank { existing.stage },
                            io = upd.io.ifBlank { existing.io },
                            go = upd.go.ifBlank { existing.go },
                            fslDate = upd.fslDate.ifBlank { existing.fslDate },
                            ddcStatus = newDdc,
                            drugType = upd.drugType.ifBlank { existing.drugType },
                            grossGms = newGross,
                            sampleGms = newSample,
                            netPendingGms = newNetPending,
                            vehicle = upd.vehicle.ifBlank { existing.vehicle },
                            vehicleStatus = upd.vehicleStatus.ifBlank { existing.vehicleStatus },
                            accused = mergedAccused
                        )
                    )
                    val docRef = firCasesCol(uid).document(sanitizeFirestoreId(existing.id))
                    operations.add { batch -> batch.update(docRef, firCaseToUpdateMap(merged)) }
                    firsUpdated++
                } else {
                    val docId = sanitizeFirestoreId("${upd.year}-${upd.firNo}")
                    val gross = upd.grossGms ?: 0L
                    val sample = upd.sampleGms ?: if (gross > 20L) 10L else 0L
                    val ddc = upd.ddcStatus.ifBlank {
                        when {
                            upd.fslDate.isNotBlank() && !upd.fslDate.equals("N.R.", true) && !upd.fslDate.equals("N/A", true) -> "DDC Ready"
                            else -> "FSL Pending"
                        }
                    }
                    val netPending = when {
                        ddc.startsWith("Disposed", ignoreCase = true) -> 0L
                        upd.netPendingGms != null -> upd.netPendingGms
                        else -> (gross - sample).coerceAtLeast(0L)
                    }
                    val qty = upd.qtyType.ifBlank {
                        when {
                            gross >= 2000L -> "Heavy"
                            gross >= 250L -> "Commercial"
                            gross > 0L -> "Intermediate"
                            else -> "Without Recovery"
                        }
                    }
                    val accusedList = upd.accused.map { a ->
                        AccusedPerson(
                            name = a.name,
                            address = a.address,
                            role = a.role.ifBlank { "Accused" },
                            arrestDate = a.arrestDate.ifBlank { upd.date.ifBlank { "Pending" } },
                            status = a.status.ifBlank { "Jail" },
                            jail = a.jail.ifBlank {
                                when (a.status) {
                                    "Bail" -> "Released on Bail"
                                    "Not Arrested" -> "-"
                                    "PO" -> "Proclaimed Offender"
                                    else -> "Central Jail Ferozepur"
                                }
                            }
                        )
                    }
                    val newCase = sanitizeFirCase(
                        uid,
                        FirCase(
                            id = docId,
                            userId = uid,
                            firNo = upd.firNo,
                            year = upd.year,
                            date = upd.date.ifBlank { "${upd.year}-01-01" },
                            ps = upd.ps.ifBlank { "PS ANTF SAS Nagar" },
                            localPs = upd.localPs.ifBlank { "Ferozepur Range" },
                            sections = upd.sections.ifBlank { "21, 29 NDPS Act" },
                            qtyType = qty,
                            stage = upd.stage.ifBlank { "UI" },
                            io = upd.io.ifBlank { "ANTF IO" },
                            go = upd.go.ifBlank { "DSP ANTF FZR" },
                            fslDate = upd.fslDate.ifBlank { "N.R." },
                            ddcStatus = ddc,
                            drugType = upd.drugType.ifBlank { "Heroin" },
                            grossGms = gross,
                            sampleGms = sample,
                            netPendingGms = netPending,
                            vehicle = upd.vehicle.ifBlank { "Nil" },
                            vehicleStatus = upd.vehicleStatus.ifBlank {
                                if (upd.vehicle.isNotBlank() && !upd.vehicle.equals("Nil", true)) "In PS Malkhana" else "N/A"
                            },
                            accused = accusedList
                        )
                    )
                    val docRef = firCasesCol(uid).document(docId)
                    operations.add { batch -> batch.set(docRef, firCaseToCreateMap(uid, newCase)) }
                    firsAdded++
                }
            }

            hcUpdates.forEach { upd ->
                val existing = existingHcByCrm[upd.crmNo.uppercase()]
                if (existing != null) {
                    val merged = sanitizeHcPetition(
                        uid,
                        existing.copy(
                            petitioner = upd.petitioner.ifBlank { existing.petitioner },
                            fir = upd.fir.ifBlank { existing.fir },
                            sections = upd.sections.ifBlank { existing.sections },
                            category = upd.category.ifBlank { existing.category },
                            nextDate = upd.nextDate.ifBlank { existing.nextDate },
                            court = upd.court.ifBlank { existing.court },
                            diary = upd.diary.ifBlank { existing.diary },
                            advocate = upd.advocate.ifBlank { existing.advocate },
                            status = upd.status.ifBlank { existing.status },
                            replyStatus = upd.replyStatus.ifBlank { existing.replyStatus }
                        )
                    )
                    val docRef = hcPetitionsCol(uid).document(sanitizeFirestoreId(existing.id))
                    operations.add { batch -> batch.update(docRef, hcPetitionToUpdateMap(merged)) }
                    hcUpdated++
                } else {
                    val docId = sanitizeFirestoreId(upd.crmNo)
                    val created = sanitizeHcPetition(
                        uid,
                        HcPetition(
                            id = docId,
                            userId = uid,
                            crmNo = upd.crmNo,
                            petitioner = upd.petitioner,
                            fir = upd.fir.ifBlank { "Linked FIR" },
                            sections = upd.sections.ifBlank { "21, 29 NDPS Act" },
                            category = upd.category.ifBlank { "Regular Bail" },
                            nextDate = upd.nextDate.ifBlank { "Pending" },
                            court = upd.court.ifBlank { "High Court Chandigarh" },
                            diary = upd.diary,
                            advocate = upd.advocate,
                            status = upd.status.ifBlank { "Listed" },
                            replyStatus = upd.replyStatus.ifBlank { "Imported via AI Document Scanner" }
                        )
                    )
                    val docRef = hcPetitionsCol(uid).document(docId)
                    operations.add { batch -> batch.set(docRef, hcPetitionToCreateMap(uid, created)) }
                    hcAdded++
                }
            }

            operations.chunked(380).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { op -> op(batch) }
                batch.commit().await()
            }

            Result.success(AiImportApplyResult(firsAdded, firsUpdated, hcAdded, hcUpdated))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun normalizeFirNo(raw: String): String =
        raw.trim()
            .replace(Regex("^FIR\\s*(?:No\\.?)?\\s*", RegexOption.IGNORE_CASE), "")
            .substringBefore("/")
            .trim()
            .removePrefix("0")
            .ifBlank { raw.trim() }
            .lowercase()

    private fun mergeAccusedLists(
        existing: List<AccusedPerson>,
        incoming: List<AiExtractedAccused>
    ): List<AccusedPerson> {
        if (incoming.isEmpty()) return existing
        val result = existing.toMutableList()
        incoming.forEach { inc ->
            val incFirst = inc.name.trim().lowercase().substringBefore(" ")
            val matchIdx = result.indexOfFirst { ex ->
                ex.name.equals(inc.name, ignoreCase = true) ||
                    (incFirst.length >= 3 && ex.name.lowercase().startsWith(incFirst))
            }
            if (matchIdx >= 0) {
                val cur = result[matchIdx]
                result[matchIdx] = cur.copy(
                    address = inc.address.ifBlank { cur.address },
                    role = inc.role.ifBlank { cur.role },
                    arrestDate = inc.arrestDate.ifBlank { cur.arrestDate },
                    status = inc.status.ifBlank { cur.status },
                    jail = inc.jail.ifBlank { cur.jail }
                )
            } else {
                result.add(
                    AccusedPerson(
                        name = inc.name,
                        address = inc.address,
                        role = inc.role.ifBlank { "Accused" },
                        arrestDate = inc.arrestDate.ifBlank { "Pending" },
                        status = inc.status.ifBlank { "Jail" },
                        jail = inc.jail.ifBlank { "Central Jail Ferozepur" }
                    )
                )
            }
        }
        return result.take(25)
    }

    fun buildBackupJson(cases: List<FirCase>, petitions: List<HcPetition>): String {
        val root = JSONObject()
        val casesArr = JSONArray()
        cases.forEach { c ->
            casesArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("firNo", c.firNo)
                    put("year", c.year)
                    put("date", c.date)
                    put("ps", c.ps)
                    put("localPs", c.localPs)
                    put("sections", c.sections)
                    put("qtyType", c.qtyType)
                    put("stage", c.stage)
                    put("io", c.io)
                    put("go", c.go)
                    put("fslDate", c.fslDate)
                    put("ddcStatus", c.ddcStatus)
                    put("drugType", c.drugType)
                    put("grossGms", c.grossGms)
                    put("sampleGms", c.sampleGms)
                    put("netPendingGms", c.netPendingGms)
                    put("vehicle", c.vehicle)
                    put("vehicleStatus", c.vehicleStatus)
                }
            )
        }
        val hcArr = JSONArray()
        petitions.forEach { h ->
            hcArr.put(
                JSONObject().apply {
                    put("crmNo", h.crmNo)
                    put("petitioner", h.petitioner)
                    put("fir", h.fir)
                    put("category", h.category)
                    put("nextDate", h.nextDate)
                    put("court", h.court)
                    put("status", h.status)
                    put("replyStatus", h.replyStatus)
                }
            )
        }
        root.put("exportedAt", System.currentTimeMillis())
        root.put("range", "ANTF Ferozepur Range")
        root.put("cases", casesArr)
        root.put("hcPetitions", hcArr)
        return root.toString(2)
    }

    private fun sanitizeFirCase(uid: String, raw: FirCase): FirCase {
        val validQty = if (raw.qtyType in listOf("Commercial", "Heavy", "Intermediate", "Without Recovery")) {
            raw.qtyType
        } else "Commercial"
        val validStage = if (raw.stage in listOf("UI", "UT", "Convicted", "Acquittal", "Cancellation")) {
            raw.stage
        } else "UI"
        return raw.copy(
            userId = uid,
            firNo = raw.firNo.trim().ifBlank { "0" }.take(40),
            year = raw.year.coerceIn(2000L, 2100L),
            date = raw.date.trim().take(32),
            ps = raw.ps.trim().take(120),
            localPs = raw.localPs.trim().take(120),
            sections = raw.sections.trim().take(160),
            qtyType = validQty,
            stage = validStage,
            io = raw.io.trim().take(120),
            go = raw.go.trim().take(120),
            fslDate = raw.fslDate.trim().ifBlank { "N.R." }.take(60),
            ddcStatus = raw.ddcStatus.trim().ifBlank { "FSL Pending" }.take(80),
            drugType = raw.drugType.trim().ifBlank { "Heroin" }.take(80),
            grossGms = raw.grossGms.coerceIn(0L, 100_000_000L),
            sampleGms = raw.sampleGms.coerceIn(0L, 100_000_000L),
            netPendingGms = raw.netPendingGms.coerceIn(0L, 100_000_000L),
            vehicle = raw.vehicle.trim().take(240),
            vehicleStatus = raw.vehicleStatus.trim().take(100),
            accused = raw.accused.take(25)
        )
    }

    private fun firCaseToCreateMap(uid: String, c: FirCase): Map<String, Any> = mapOf(
        "userId" to uid,
        "firNo" to c.firNo,
        "year" to c.year,
        "date" to c.date,
        "ps" to c.ps,
        "localPs" to c.localPs,
        "sections" to c.sections,
        "qtyType" to c.qtyType,
        "stage" to c.stage,
        "io" to c.io,
        "go" to c.go,
        "fslDate" to c.fslDate,
        "ddcStatus" to c.ddcStatus,
        "drugType" to c.drugType,
        "grossGms" to c.grossGms,
        "sampleGms" to c.sampleGms,
        "netPendingGms" to c.netPendingGms,
        "vehicle" to c.vehicle,
        "vehicleStatus" to c.vehicleStatus,
        "accused" to c.accused.take(25).map { it.toMap() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun firCaseToUpdateMap(c: FirCase): Map<String, Any> = mapOf(
        "firNo" to c.firNo,
        "year" to c.year,
        "date" to c.date,
        "ps" to c.ps,
        "localPs" to c.localPs,
        "sections" to c.sections,
        "qtyType" to c.qtyType,
        "stage" to c.stage,
        "io" to c.io,
        "go" to c.go,
        "fslDate" to c.fslDate,
        "ddcStatus" to c.ddcStatus,
        "drugType" to c.drugType,
        "grossGms" to c.grossGms,
        "sampleGms" to c.sampleGms,
        "netPendingGms" to c.netPendingGms,
        "vehicle" to c.vehicle,
        "vehicleStatus" to c.vehicleStatus,
        "accused" to c.accused.take(25).map { it.toMap() },
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun sanitizeHcPetition(uid: String, raw: HcPetition): HcPetition = raw.copy(
        userId = uid,
        crmNo = raw.crmNo.trim().uppercase().ifBlank { "CRM-M-0-2026" }.take(64),
        petitioner = raw.petitioner.trim().ifBlank { "Petitioner" }.take(160),
        fir = raw.fir.trim().take(120),
        sections = raw.sections.trim().take(160),
        category = raw.category.trim().ifBlank { "Regular Bail" }.take(80),
        nextDate = raw.nextDate.trim().ifBlank { "Pending" }.take(60),
        court = raw.court.trim().ifBlank { "High Court Chandigarh" }.take(120),
        diary = raw.diary.trim().take(80),
        advocate = raw.advocate.trim().take(120),
        status = raw.status.trim().ifBlank { "Pending" }.take(60),
        replyStatus = raw.replyStatus.trim().take(240)
    )

    private fun hcPetitionToCreateMap(uid: String, h: HcPetition): Map<String, Any> = mapOf(
        "userId" to uid,
        "crmNo" to h.crmNo,
        "petitioner" to h.petitioner,
        "fir" to h.fir,
        "sections" to h.sections,
        "category" to h.category,
        "nextDate" to h.nextDate,
        "court" to h.court,
        "diary" to h.diary,
        "advocate" to h.advocate,
        "status" to h.status,
        "replyStatus" to h.replyStatus,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun hcPetitionToUpdateMap(h: HcPetition): Map<String, Any> = mapOf(
        "crmNo" to h.crmNo,
        "petitioner" to h.petitioner,
        "fir" to h.fir,
        "sections" to h.sections,
        "category" to h.category,
        "nextDate" to h.nextDate,
        "court" to h.court,
        "diary" to h.diary,
        "advocate" to h.advocate,
        "status" to h.status,
        "replyStatus" to h.replyStatus,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
