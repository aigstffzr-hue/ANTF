package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiDocumentExtractionEngine
import com.example.data.AiExtractedFirUpdate
import com.example.data.AiExtractedHcUpdate
import com.example.data.AiImportPreview
import com.example.data.AntfRepository
import com.example.data.ExtractedDocumentPayload
import com.example.data.FirCase
import com.example.data.HcPetition
import com.example.data.LegalDocumentGenerator
import com.example.data.WorkspaceMeta
import com.example.drive.DriveFileItem
import com.example.drive.DriveSyncConfig
import com.example.drive.DriveSyncPrefs
import com.example.drive.DriveSyncScheduler
import com.example.drive.DriveSyncedSource
import com.example.drive.GoogleDriveService
import com.example.drive.GoogleDriveSyncWorker
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

sealed interface UiDataState<out T> {
    data object Loading : UiDataState<Nothing>
    data class Success<T>(val data: T) : UiDataState<T>
    data class Error(val message: String) : UiDataState<Nothing>
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String, val modelLabel: String) : AiUiState
    data class Success(val text: String, val modelLabel: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

sealed interface AiImportUiState {
    data object Idle : AiImportUiState
    data class Analyzing(
        val fileName: String,
        val fileTypeLabel: String,
        val detail: String = "Extracting FIRs, contraband weights, FSL/DDC status, vehicles, accused & High Court entries."
    ) : AiImportUiState
    data class Ready(val preview: AiImportPreview) : AiImportUiState
    data object Applying : AiImportUiState
    data class Error(val message: String) : AiImportUiState
}

data class DriveSyncUiState(
    val accessToken: String? = null,
    val isLoadingFiles: Boolean = false,
    val isSyncingNow: Boolean = false,
    val syncProgress: String = "",
    val folderStack: List<Pair<String?, String>> = listOf(null to "My Drive"),
    val files: List<DriveFileItem> = emptyList(),
    val config: DriveSyncConfig = DriveSyncConfig(),
    val errorMessage: String? = null
) {
    val isConnected: Boolean get() = !accessToken.isNullOrBlank()
    val currentFolderId: String? get() = folderStack.lastOrNull()?.first
}

enum class AntfTab(val label: String) {
    DASHBOARD("Dashboard"),
    CASES("UI / UT Cases"),
    ACCUSED("Accused & PO"),
    DRUGS_DDC("DDC & Vehicles"),
    HIGH_COURT("High Court"),
    AI_BRIEFING("AI Briefing")
}

class AntfViewModel(
    private val repository: AntfRepository,
    val currentUserId: String
) : ViewModel() {

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _seedError = MutableStateFlow<String?>(null)
    val seedError: StateFlow<String?> = _seedError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val firCasesState: StateFlow<UiDataState<List<FirCase>>> = repository
        .observeFirCases(currentUserId)
        .map<List<FirCase>, UiDataState<List<FirCase>>> { UiDataState.Success(it) }
        .catch { e ->
            val firestoreError = generateSequence(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && e is CancellationException) throw e
            emit(UiDataState.Error(firestoreError?.localizedMessage ?: e.localizedMessage ?: "Failed to load FIR cases"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiDataState.Loading)

    val hcPetitionsState: StateFlow<UiDataState<List<HcPetition>>> = repository
        .observeHcPetitions(currentUserId)
        .map<List<HcPetition>, UiDataState<List<HcPetition>>> { UiDataState.Success(it) }
        .catch { e ->
            val firestoreError = generateSequence(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && e is CancellationException) throw e
            emit(UiDataState.Error(firestoreError?.localizedMessage ?: e.localizedMessage ?: "Failed to load High Court petitions"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiDataState.Loading)

    val workspaceMeta: StateFlow<WorkspaceMeta> = repository
        .observeWorkspaceMeta(currentUserId)
        .catch { e ->
            val firestoreError = generateSequence(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && e is CancellationException) throw e
            emit(WorkspaceMeta(id = "workspace", userId = currentUserId))
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            WorkspaceMeta(id = "workspace", userId = currentUserId)
        )

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _aiImportState = MutableStateFlow<AiImportUiState>(AiImportUiState.Idle)
    val aiImportState: StateFlow<AiImportUiState> = _aiImportState.asStateFlow()

    private val _driveUiState = MutableStateFlow(DriveSyncUiState(config = DriveSyncConfig(userId = currentUserId)))
    val driveUiState: StateFlow<DriveSyncUiState> = _driveUiState.asStateFlow()

    private var aiJob: Job? = null
    private var aiImportJob: Job? = null
    private var driveSyncJob: Job? = null

    private val systemPrompt: Content = content {
        text(
            "You are the official Staff Officer & Legal Intelligence Assistant for the Superintendent of Police, " +
                "Anti-Narcotics Task Force (ANTF), Ferozepur Range, Punjab Police. " +
                "Produce formal, authoritative, well-structured police command briefings, NDPS Act compliance analyses " +
                "(Sections 36A(4), 37, 42, 50, 52-A, 57, NDPS Disposal Rules 2022), DDC action memos, and High Court " +
                "litigation briefs based strictly on the provided live range database metrics. " +
                "Use crisp numbered sections, exact FIR numbers, IO names, quantities, and actionable directives. " +
                "Do not invent FIRs or accused names outside the supplied dataset."
        )
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = systemPrompt
        )
    }

    init {
        viewModelScope.launch {
            val result = repository.ensureSeeded(currentUserId)
            result.onSuccess { seeded ->
                if (seeded) {
                    _snackbarEvents.tryEmit("ANTF Ferozepur Range master dataset synced to cloud workspace.")
                }
            }.onFailure { err ->
                _seedError.value = err.localizedMessage ?: "Unable to initialize cloud workspace."
            }
        }
    }

    fun retrySeed() {
        _seedError.value = null
        viewModelScope.launch {
            repository.ensureSeeded(currentUserId)
                .onSuccess { _snackbarEvents.tryEmit("Cloud workspace synchronized.") }
                .onFailure { _seedError.value = it.localizedMessage ?: "Retry failed." }
        }
    }

    fun saveFirCase(firCase: FirCase, isEdit: Boolean, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveFirCase(currentUserId, firCase, isEdit)
            _isBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(
                    if (isEdit) "FIR No. ${firCase.firNo}/${firCase.year} updated."
                    else "New FIR No. ${firCase.firNo}/${firCase.year} registered."
                )
                onSuccess()
            }.onFailure {
                _snackbarEvents.tryEmit("Failed to save FIR: ${it.localizedMessage ?: "Error"}")
            }
        }
    }

    fun deleteFirCase(firCase: FirCase) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteFirCase(currentUserId, firCase.id)
            _isBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("FIR No. ${firCase.firNo}/${firCase.year} removed.")
            }.onFailure {
                _snackbarEvents.tryEmit("Delete failed: ${it.localizedMessage ?: "Error"}")
            }
        }
    }

    fun updateAccusedStatus(firCase: FirCase, accusedIndex: Int, newStatus: String) {
        viewModelScope.launch {
            val result = repository.updateAccusedStatus(currentUserId, firCase, accusedIndex, newStatus)
            result.onSuccess {
                val name = firCase.accused.getOrNull(accusedIndex)?.name ?: "Accused"
                _snackbarEvents.tryEmit("$name marked as $newStatus.")
            }.onFailure {
                _snackbarEvents.tryEmit("Status update failed: ${it.localizedMessage ?: "Error"}")
            }
        }
    }

    fun markCaseDisposed(firCase: FirCase) {
        viewModelScope.launch {
            val result = repository.markCaseDisposed(currentUserId, firCase.id)
            result.onSuccess {
                _snackbarEvents.tryEmit("FIR ${firCase.firNo}/${firCase.year} marked Disposed (DDC).")
            }.onFailure {
                _snackbarEvents.tryEmit("Update failed: ${it.localizedMessage ?: "Error"}")
            }
        }
    }

    fun saveHcPetition(petition: HcPetition, isEdit: Boolean, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val cases = (firCasesState.value as? UiDataState.Success)?.data.orEmpty()
            val result = repository.saveHcPetition(currentUserId, petition, isEdit, cases)
            _isBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(
                    if (isEdit) "${petition.crmNo} updated."
                    else "${petition.crmNo} added to High Court Cell."
                )
                onSuccess()
            }.onFailure {
                _snackbarEvents.tryEmit("Save failed: ${it.localizedMessage ?: "Error"}")
            }
        }
    }

    fun syncPastedEDiary(rawText: String, onSuccess: () -> Unit = {}) {
        if (rawText.isBlank()) {
            _snackbarEvents.tryEmit("Please paste High Court eDiary rows or load a file first.")
            return
        }
        viewModelScope.launch {
            val parsed = LegalDocumentGenerator.parseEDiaryRawText(rawText)
            if (parsed.isEmpty()) {
                _snackbarEvents.tryEmit("No High Court case numbers (CRM-M, CRWP, CRA-S, etc.) detected.")
                return@launch
            }
            _isBusy.value = true
            val existing = (hcPetitionsState.value as? UiDataState.Success)?.data.orEmpty()
            val result = repository.mergeParsedEDiary(currentUserId, parsed, existing)
            _isBusy.value = false
            result.onSuccess { (added, updated) ->
                _snackbarEvents.tryEmit("eDiary Sync complete: $added new added, $updated updated.")
                onSuccess()
            }.onFailure {
                _snackbarEvents.tryEmit("eDiary sync failed: ${it.localizedMessage ?: "Error"}")
            }
        }
    }

    fun importMasterCsv(csvText: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val existing = (firCasesState.value as? UiDataState.Success)?.data.orEmpty()
            val result = repository.importMasterCsv(currentUserId, csvText, existing)
            _isBusy.value = false
            result.onSuccess { count ->
                _snackbarEvents.tryEmit("Master CSV imported: $count FIR records merged.")
            }.onFailure {
                _snackbarEvents.tryEmit("CSV import failed: ${it.localizedMessage ?: "Error"}")
            }
        }
    }

    fun saveBridgeConfig(ediaryUrl: String, bridgeUrl: String, pollMinutes: Long, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveBridgeConfig(currentUserId, ediaryUrl, bridgeUrl, pollMinutes)
            _isBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("PHHC eDiary bridge configuration saved.")
                onSuccess()
            }.onFailure {
                _snackbarEvents.tryEmit("Failed to save bridge settings: ${it.localizedMessage ?: "Error"}")
            }
        }
    }

    fun testAndSyncBridgeNow(bridgeUrl: String, onSuccess: () -> Unit = {}) {
        val trimmed = bridgeUrl.trim()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            _snackbarEvents.tryEmit("Enter a valid http:// or https:// Bridge Endpoint URL.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val fetchResult = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(trimmed).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 8_000
                        readTimeout = 10_000
                        setRequestProperty("Accept", "application/json, text/plain")
                    }
                    try {
                        val code = conn.responseCode
                        if (code !in 200..299) {
                            throw IllegalStateException("Bridge returned HTTP $code")
                        }
                        BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                    } finally {
                        conn.disconnect()
                    }
                }
            }
            fetchResult.onSuccess { body ->
                val entries = parseBridgePayload(body)
                if (entries.isEmpty()) {
                    _isBusy.value = false
                    _snackbarEvents.tryEmit("Bridge reached, but no High Court petitions found in payload.")
                } else {
                    val existing = (hcPetitionsState.value as? UiDataState.Success)?.data.orEmpty()
                    val mergeResult = repository.mergeParsedEDiary(currentUserId, entries, existing)
                    _isBusy.value = false
                    mergeResult.onSuccess { (added, updated) ->
                        _snackbarEvents.tryEmit("Direct Bridge Sync complete: $added new, $updated updated.")
                        onSuccess()
                    }.onFailure {
                        _snackbarEvents.tryEmit("Bridge merge failed: ${it.localizedMessage ?: "Error"}")
                    }
                }
            }.onFailure { err ->
                _isBusy.value = false
                _snackbarEvents.tryEmit("Bridge unreachable: ${err.localizedMessage ?: "Check connector server"}")
            }
        }
    }

    private fun parseBridgePayload(body: String): List<LegalDocumentGenerator.ParsedEDiaryEntry> {
        val trimmed = body.trim()
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            return runCatching {
                val arr: JSONArray? = if (trimmed.startsWith("[")) {
                    JSONArray(trimmed)
                } else {
                    val obj = JSONObject(trimmed)
                    if (obj.has("rawText")) {
                        return@runCatching LegalDocumentGenerator.parseEDiaryRawText(obj.optString("rawText"))
                    }
                    obj.optJSONArray("cases") ?: obj.optJSONArray("petitions")
                }
                if (arr != null) {
                    buildList {
                        for (i in 0 until arr.length()) {
                            val item = arr.optJSONObject(i) ?: continue
                            val crm = item.optString("crmNo").ifBlank { item.optString("caseNo") }.trim()
                            if (crm.isNotBlank()) {
                                add(
                                    LegalDocumentGenerator.ParsedEDiaryEntry(
                                        crmNo = crm.uppercase(),
                                        petitioner = item.optString("petitioner").ifBlank { "Petitioner (Bridge)" },
                                        fir = item.optString("fir").ifBlank { "Linked FIR" },
                                        nextDate = item.optString("nextDate").ifBlank { "Pending" },
                                        court = item.optString("court").ifBlank { "High Court Chandigarh" },
                                        status = item.optString("status").ifBlank { "Listed" },
                                        category = item.optString("category").ifBlank { "Regular Bail" }
                                    )
                                )
                            }
                        }
                    }
                } else {
                    LegalDocumentGenerator.parseEDiaryRawText(trimmed)
                }
            }.getOrElse { LegalDocumentGenerator.parseEDiaryRawText(trimmed) }
        }
        return LegalDocumentGenerator.parseEDiaryRawText(trimmed)
    }

    fun buildBackupJson(): String {
        val cases = (firCasesState.value as? UiDataState.Success)?.data.orEmpty()
        val petitions = (hcPetitionsState.value as? UiDataState.Success)?.data.orEmpty()
        return repository.buildBackupJson(cases, petitions)
    }

    fun generateAiBriefing(userQuery: String) {
        val trimmed = userQuery.trim()
        if (trimmed.isBlank()) {
            _snackbarEvents.tryEmit("Enter a briefing query or choose a preset.")
            return
        }
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            val groundedPrompt = buildGroundedBriefingPrompt(trimmed)
            try {
                streamWithModel(
                    model = primaryModel,
                    modelLabel = "Gemini Intelligence (Primary)",
                    timeoutMs = 25_000L,
                    prompt = groundedPrompt
                )
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    Log.w("AntfAI", "Primary model timed out; falling back", e)
                    runFallback(groundedPrompt)
                } else {
                    throw e
                }
            } catch (e: Exception) {
                if (shouldFallback(e)) {
                    Log.w("AntfAI", "Primary model transient failure; falling back", e)
                    runFallback(groundedPrompt)
                } else {
                    Log.e("AntfAI", "Primary model non-fallback error", e)
                    _aiState.value = AiUiState.Error(
                        e.localizedMessage ?: "AI briefing failed. Check connectivity and try again."
                    )
                }
            }
        }
    }

    private suspend fun runFallback(groundedPrompt: String) {
        try {
            streamWithModel(
                model = fallbackModel,
                modelLabel = "Gemini Intelligence (Fast)",
                timeoutMs = 35_000L,
                prompt = groundedPrompt
            )
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                _aiState.value = AiUiState.Error("AI briefing timed out. Please try again.")
            } else {
                throw e
            }
        } catch (e: Exception) {
            Log.e("AntfAI", "Fallback model failed", e)
            _aiState.value = AiUiState.Error(
                e.localizedMessage ?: "AI briefing temporarily unavailable. Please retry."
            )
        }
    }

    private suspend fun streamWithModel(
        model: com.google.firebase.ai.GenerativeModel,
        modelLabel: String,
        timeoutMs: Long,
        prompt: String
    ) {
        val builder = StringBuilder()
        withTimeout(timeoutMs) {
            model.generateContentStream(prompt).collect { chunk ->
                val text = chunk.text
                if (!text.isNullOrEmpty()) {
                    builder.append(text)
                    _aiState.value = AiUiState.Streaming(builder.toString(), modelLabel)
                }
            }
        }
        val finalText = builder.toString().trim()
        if (finalText.isEmpty()) {
            _aiState.value = AiUiState.Error("Empty response received. Please retry.")
        } else {
            _aiState.value = AiUiState.Success(finalText, modelLabel)
        }
    }

    private fun shouldFallback(e: Throwable): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) {
                return false
            }
            return msg.contains("429") || msg.contains("503") || msg.contains("504") ||
                msg.contains("unavailable") || msg.contains("resource_exhausted") ||
                msg.contains("overloaded") || msg.contains("high demand") || msg.contains("quota")
        }
        return false
    }

    fun resetAiImportState() {
        aiImportJob?.cancel()
        _aiImportState.value = AiImportUiState.Idle
    }

    fun analyzeDocumentWithAi(
        payload: ExtractedDocumentPayload,
        userInstruction: String = ""
    ) {
        aiImportJob?.cancel()
        aiImportJob = viewModelScope.launch {
            _aiImportState.value = AiImportUiState.Analyzing(payload.fileName, payload.fileTypeLabel)
            val existingCases = (firCasesState.value as? UiDataState.Success)?.data.orEmpty()
            try {
                val preview = AiDocumentExtractionEngine.extractAll(
                    payload = payload,
                    existingCases = existingCases,
                    userInstruction = userInstruction,
                    onProgress = { detail ->
                        _aiImportState.value = AiImportUiState.Analyzing(
                            fileName = payload.fileName,
                            fileTypeLabel = payload.fileTypeLabel,
                            detail = detail
                        )
                    }
                )
                if (preview.firUpdates.isEmpty() && preview.hcUpdates.isEmpty()) {
                    _aiImportState.value = AiImportUiState.Error(
                        "No FIR cases, recoveries, or High Court petitions were detected in ${payload.fileName}. ${preview.summary}"
                    )
                } else {
                    _aiImportState.value = AiImportUiState.Ready(preview)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("AntfAI", "AI document import timed out", e)
                _aiImportState.value = AiImportUiState.Error("Document analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: ResponseStoppedException) {
                Log.e("AntfAI", "AI document import stopped (${e.message})", e)
                _aiImportState.value = AiImportUiState.Error(
                    "Document exceeded single-pass output limits. Try exporting as XLSX/CSV or fewer pages."
                )
            } catch (e: Exception) {
                Log.e("AntfAI", "AI document import failed", e)
                _aiImportState.value = AiImportUiState.Error(
                    e.localizedMessage ?: "Failed to analyze document. Please verify the file and try again."
                )
            }
        }
    }

    fun loadDriveConfig(context: Context) {
        val loaded = DriveSyncPrefs.load(context.applicationContext, currentUserId)
        _driveUiState.value = _driveUiState.value.copy(config = loaded)
        if (loaded.autoSyncEnabled && loaded.sources.isNotEmpty()) {
            DriveSyncScheduler.scheduleEveryHours(context.applicationContext, loaded.intervalHours)
        }
    }

    fun onDriveAuthorized(context: Context, accessToken: String) {
        val loaded = DriveSyncPrefs.load(context.applicationContext, currentUserId)
        _driveUiState.value = _driveUiState.value.copy(
            accessToken = accessToken,
            config = loaded,
            errorMessage = null
        )
        browseDriveFolder(folderId = null, folderName = "My Drive", resetStack = true)
    }

    fun setDriveError(message: String) {
        _driveUiState.value = _driveUiState.value.copy(errorMessage = message, isLoadingFiles = false)
    }

    fun browseDriveFolder(folderId: String?, folderName: String, resetStack: Boolean = false) {
        val token = _driveUiState.value.accessToken ?: return
        val newStack = if (resetStack) {
            listOf(null to "My Drive")
        } else {
            _driveUiState.value.folderStack + (folderId to folderName)
        }
        viewModelScope.launch {
            _driveUiState.value = _driveUiState.value.copy(
                isLoadingFiles = true,
                folderStack = newStack,
                errorMessage = null
            )
            GoogleDriveService.listFiles(accessToken = token, folderId = folderId)
                .onSuccess { list ->
                    _driveUiState.value = _driveUiState.value.copy(
                        isLoadingFiles = false,
                        files = list,
                        errorMessage = null
                    )
                }
                .onFailure { err ->
                    _driveUiState.value = _driveUiState.value.copy(
                        isLoadingFiles = false,
                        errorMessage = err.localizedMessage ?: "Failed to list Google Drive files."
                    )
                }
        }
    }

    fun navigateDriveUp() {
        val currentStack = _driveUiState.value.folderStack
        if (currentStack.size <= 1) return
        val parentStack = currentStack.dropLast(1)
        val parentFolderId = parentStack.lastOrNull()?.first
        val token = _driveUiState.value.accessToken ?: return
        viewModelScope.launch {
            _driveUiState.value = _driveUiState.value.copy(
                isLoadingFiles = true,
                folderStack = parentStack,
                errorMessage = null
            )
            GoogleDriveService.listFiles(accessToken = token, folderId = parentFolderId)
                .onSuccess { list ->
                    _driveUiState.value = _driveUiState.value.copy(isLoadingFiles = false, files = list)
                }
                .onFailure { err ->
                    _driveUiState.value = _driveUiState.value.copy(
                        isLoadingFiles = false,
                        errorMessage = err.localizedMessage ?: "Failed to open parent folder."
                    )
                }
        }
    }

    fun searchDriveFiles(query: String) {
        val token = _driveUiState.value.accessToken ?: return
        val folderId = if (query.isBlank()) _driveUiState.value.currentFolderId else null
        viewModelScope.launch {
            _driveUiState.value = _driveUiState.value.copy(isLoadingFiles = true, errorMessage = null)
            GoogleDriveService.listFiles(accessToken = token, folderId = folderId, searchQuery = query)
                .onSuccess { list ->
                    _driveUiState.value = _driveUiState.value.copy(isLoadingFiles = false, files = list)
                }
                .onFailure { err ->
                    _driveUiState.value = _driveUiState.value.copy(
                        isLoadingFiles = false,
                        errorMessage = err.localizedMessage ?: "Search failed."
                    )
                }
        }
    }

    fun toggleLinkedDriveSource(context: Context, item: DriveFileItem) {
        val appCtx = context.applicationContext
        val currentCfg = DriveSyncPrefs.load(appCtx, currentUserId)
        val exists = currentCfg.sources.any { it.id == item.id }
        val updatedSources = if (exists) {
            currentCfg.sources.filterNot { it.id == item.id }
        } else {
            currentCfg.sources + DriveSyncedSource(
                id = item.id,
                name = item.name,
                mimeType = item.mimeType,
                isFolder = item.isFolder
            )
        }
        val shouldAutoEnable = !exists && currentCfg.sources.isEmpty()
        val updatedCfg = currentCfg.copy(
            sources = updatedSources,
            autoSyncEnabled = if (shouldAutoEnable) true else currentCfg.autoSyncEnabled
        )
        DriveSyncPrefs.save(appCtx, updatedCfg)
        _driveUiState.value = _driveUiState.value.copy(config = updatedCfg)
        if (updatedCfg.autoSyncEnabled && updatedCfg.sources.isNotEmpty()) {
            DriveSyncScheduler.scheduleEveryHours(appCtx, updatedCfg.intervalHours)
        } else if (updatedCfg.sources.isEmpty()) {
            DriveSyncScheduler.cancelPeriodicSync(appCtx)
        }
        viewModelScope.launch {
            repository.saveDriveSyncSettings(currentUserId, updatedCfg.autoSyncEnabled, updatedCfg.intervalHours)
        }
        _snackbarEvents.tryEmit(
            if (exists) "Removed ${item.name} from Google Drive sync."
            else "Linked ${item.name} for automatic ${updatedCfg.intervalHours}h Google Drive sync."
        )
    }

    fun removeLinkedDriveSource(context: Context, sourceId: String) {
        val appCtx = context.applicationContext
        val currentCfg = DriveSyncPrefs.load(appCtx, currentUserId)
        val updatedSources = currentCfg.sources.filterNot { it.id == sourceId }
        val updatedCfg = currentCfg.copy(sources = updatedSources)
        DriveSyncPrefs.save(appCtx, updatedCfg)
        _driveUiState.value = _driveUiState.value.copy(config = updatedCfg)
        if (updatedSources.isEmpty()) {
            DriveSyncScheduler.cancelPeriodicSync(appCtx)
        }
    }

    fun addDriveSourceByUrl(context: Context, rawUrlOrId: String) {
        val token = _driveUiState.value.accessToken
        if (token.isNullOrBlank()) {
            setDriveError("Connect Google Drive first before adding a file/folder link.")
            return
        }
        viewModelScope.launch {
            _driveUiState.value = _driveUiState.value.copy(isLoadingFiles = true, errorMessage = null)
            GoogleDriveService.getFileMetadata(token, rawUrlOrId)
                .onSuccess { item ->
                    _driveUiState.value = _driveUiState.value.copy(isLoadingFiles = false)
                    val alreadyLinked = _driveUiState.value.config.sources.any { it.id == item.id }
                    if (!alreadyLinked) {
                        toggleLinkedDriveSource(context, item)
                    } else {
                        _snackbarEvents.tryEmit("${item.name} is already linked.")
                    }
                }
                .onFailure { err ->
                    _driveUiState.value = _driveUiState.value.copy(
                        isLoadingFiles = false,
                        errorMessage = err.localizedMessage ?: "Could not access that Google Drive link."
                    )
                }
        }
    }

    fun setDriveAutoSync(context: Context, enabled: Boolean, intervalHours: Long = 6L) {
        val appCtx = context.applicationContext
        val safeHours = intervalHours.coerceIn(1L, 24L)
        val currentCfg = DriveSyncPrefs.load(appCtx, currentUserId)
        val updated = currentCfg.copy(autoSyncEnabled = enabled, intervalHours = safeHours)
        DriveSyncPrefs.save(appCtx, updated)
        _driveUiState.value = _driveUiState.value.copy(config = updated)

        if (enabled && updated.sources.isNotEmpty()) {
            DriveSyncScheduler.scheduleEveryHours(appCtx, safeHours)
        } else if (!enabled) {
            DriveSyncScheduler.cancelPeriodicSync(appCtx)
        }
        viewModelScope.launch {
            repository.saveDriveSyncSettings(currentUserId, enabled, safeHours)
        }
        _snackbarEvents.tryEmit(
            if (enabled) "Google Drive Auto-Sync enabled (every ${safeHours}h)."
            else "Google Drive Auto-Sync paused."
        )
    }

    fun syncLinkedDriveSourcesNow(context: Context, forceAll: Boolean = true) {
        val appCtx = context.applicationContext
        val state = _driveUiState.value
        val token = state.accessToken
        if (token.isNullOrBlank()) {
            setDriveError("Please connect Google Drive first.")
            return
        }
        if (state.config.sources.isEmpty()) {
            setDriveError("Link at least one Google Drive file or folder to sync.")
            return
        }
        driveSyncJob?.cancel()
        driveSyncJob = viewModelScope.launch {
            _driveUiState.value = _driveUiState.value.copy(
                isSyncingNow = true,
                syncProgress = "Connecting to Google Drive...",
                errorMessage = null
            )
            _isBusy.value = true
            try {
                val summary = GoogleDriveSyncWorker.executeDriveSyncBatch(
                    context = appCtx,
                    userId = currentUserId,
                    accessToken = token,
                    sources = state.config.sources,
                    forceAll = forceAll,
                    onProgress = { msg ->
                        _driveUiState.value = _driveUiState.value.copy(syncProgress = msg)
                    }
                )
                val updatedCfg = DriveSyncPrefs.load(appCtx, currentUserId).copy(
                    lastSyncMillis = System.currentTimeMillis(),
                    lastSyncStatus = summary
                )
                DriveSyncPrefs.save(appCtx, updatedCfg)
                _driveUiState.value = _driveUiState.value.copy(
                    isSyncingNow = false,
                    syncProgress = "",
                    config = updatedCfg
                )
                _snackbarEvents.tryEmit(summary)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AntfAI", "Google Drive manual sync failed", e)
                _driveUiState.value = _driveUiState.value.copy(
                    isSyncingNow = false,
                    syncProgress = "",
                    errorMessage = e.localizedMessage ?: "Google Drive sync failed."
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun importDriveFileForReview(
        context: Context,
        item: DriveFileItem,
        onPayloadReady: (ExtractedDocumentPayload) -> Unit
    ) {
        val token = _driveUiState.value.accessToken
        if (token.isNullOrBlank()) {
            setDriveError("Please connect Google Drive first.")
            return
        }
        viewModelScope.launch {
            _driveUiState.value = _driveUiState.value.copy(
                isSyncingNow = true,
                syncProgress = "Downloading ${item.name} from Google Drive...",
                errorMessage = null
            )
            val result = GoogleDriveService.downloadAsPayload(context.applicationContext, token, item)
            _driveUiState.value = _driveUiState.value.copy(isSyncingNow = false, syncProgress = "")
            result.onSuccess { payload ->
                onPayloadReady(payload)
                analyzeDocumentWithAi(payload)
            }.onFailure { err ->
                _driveUiState.value = _driveUiState.value.copy(
                    errorMessage = err.localizedMessage ?: "Failed to download ${item.name} from Drive."
                )
            }
        }
    }

    fun applyAiImportUpdates(
        selectedFirs: List<AiExtractedFirUpdate>,
        selectedHcs: List<AiExtractedHcUpdate>,
        onSuccess: () -> Unit = {}
    ) {
        if (selectedFirs.isEmpty() && selectedHcs.isEmpty()) {
            _snackbarEvents.tryEmit("Select at least one record to import.")
            return
        }
        viewModelScope.launch {
            _aiImportState.value = AiImportUiState.Applying
            _isBusy.value = true
            val existingCases = (firCasesState.value as? UiDataState.Success)?.data.orEmpty()
            val existingPetitions = (hcPetitionsState.value as? UiDataState.Success)?.data.orEmpty()
            val result = repository.applyAiDocumentImport(
                userId = currentUserId,
                firUpdates = selectedFirs,
                hcUpdates = selectedHcs,
                existingCases = existingCases,
                existingPetitions = existingPetitions
            )
            _isBusy.value = false
            result.onSuccess { summary ->
                val msg = buildString {
                    append("AI Import applied: ")
                    val parts = buildList {
                        if (summary.firsAdded > 0) add("${summary.firsAdded} FIRs added")
                        if (summary.firsUpdated > 0) add("${summary.firsUpdated} FIRs updated")
                        if (summary.hcAdded > 0) add("${summary.hcAdded} HC added")
                        if (summary.hcUpdated > 0) add("${summary.hcUpdated} HC updated")
                    }
                    append(parts.joinToString(", ").ifBlank { "no changes" })
                }
                _aiImportState.value = AiImportUiState.Idle
                _snackbarEvents.tryEmit(msg)
                onSuccess()
            }.onFailure { err ->
                _aiImportState.value = AiImportUiState.Error(
                    err.localizedMessage ?: "Failed to save imported updates to Firestore."
                )
            }
        }
    }

    private fun buildGroundedBriefingPrompt(userQuery: String): String {
        val cases = (firCasesState.value as? UiDataState.Success)?.data.orEmpty()
        val petitions = (hcPetitionsState.value as? UiDataState.Success)?.data.orEmpty()

        val uiCases = cases.filter { it.stage == "UI" }
        val utCases = cases.filter { it.stage == "UT" }
        val ddcReady = cases.filter { it.ddcStatus == "DDC Ready" }
        val fslPending = cases.filter { it.ddcStatus == "FSL Pending" }
        val vehiclesInPs = cases.filter { it.vehicleStatus.contains("In PS", ignoreCase = true) }

        val uiUrgentSummary = uiCases.map { c ->
            val info = LegalDocumentGenerator.calculate180DayChallan(c.date)
            "FIR ${c.firNo}/${c.year} (${c.localPs}, IO: ${c.io}, Drug: ${c.grossGms}g ${c.drugType}, FSL: ${c.fslDate}, DaysLeft: ${info.daysLeft}, Due: ${info.dueDate})"
        }.joinToString("\n- ")

        val ddcReadySummary = ddcReady.joinToString("\n- ") { c ->
            "FIR ${c.firNo}/${c.year} (${c.localPs}, IO: ${c.io}, ${c.netPendingGms}g ${c.drugType}, FSL: ${c.fslDate})"
        }

        val hcListedSummary = petitions.filter { !it.status.startsWith("Disposed") }.take(12).joinToString("\n- ") { h ->
            "${h.crmNo} | ${h.petitioner} | ${h.fir} | ${h.category} | Next: ${h.nextDate} | ${h.court} | Status: ${h.status} | Reply: ${h.replyStatus}"
        }

        val absconders = cases.flatMap { c ->
            c.accused.filter { it.status == "Not Arrested" || it.status == "PO" }
                .map { a -> "${a.name} (${a.status}) in FIR ${c.firNo}/${c.year} (${c.localPs}, IO: ${c.io})" }
        }.take(18).joinToString("\n- ")

        val ddcReadyHeroinKg = ddcReady.filter { it.drugType.contains("Heroin", true) }.sumOf { it.netPendingGms } / 1000.0
        val fslPendingHeroinKg = fslPending.filter { it.drugType.contains("Heroin", true) }.sumOf { it.netPendingGms } / 1000.0

        return buildString {
            appendLine("USER REQUEST: $userQuery")
            appendLine()
            appendLine("=== LIVE ANTF FEROZEPUR RANGE COMMAND DATABASE ===")
            appendLine("Total FIRs: ${cases.size} | UI: ${uiCases.size} | UT: ${utCases.size}")
            appendLine("DDC Ready Cases: ${ddcReady.size} (Heroin: ${"%.3f".format(ddcReadyHeroinKg)} kg)")
            appendLine("FSL Pending Cases: ${fslPending.size} (Heroin: ${"%.3f".format(fslPendingHeroinKg)} kg)")
            appendLine("Seized Vehicles in PS Malkhana: ${vehiclesInPs.size}")
            appendLine("High Court Petitions: ${petitions.size} (Active/Listed: ${petitions.count { !it.status.startsWith("Disposed") }})")
            appendLine()
            appendLine("UNDER INVESTIGATION (UI) & 180-DAY CHALLAN TRACKER:")
            appendLine("- ${uiUrgentSummary.ifBlank { "None" }}")
            appendLine()
            appendLine("DDC READY FOR DISPOSAL:")
            appendLine("- ${ddcReadySummary.ifBlank { "None" }}")
            appendLine()
            appendLine("ACTIVE HIGH COURT / SUPREME COURT PETITIONS:")
            appendLine("- ${hcListedSummary.ifBlank { "None" }}")
            appendLine()
            appendLine("UNARRESTED / PROCLAIMED OFFENDERS:")
            appendLine("- ${absconders.ifBlank { "None" }}")
        }
    }
}
