package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DocumentExtractor
import com.example.data.ExtractedDocumentPayload
import com.example.data.FirCase
import com.example.data.HcPetition
import com.example.data.LegalDocumentGenerator
import com.example.drive.DriveAuthOutcome
import com.example.drive.DriveSyncScheduler
import com.example.drive.GoogleDriveAuthHelper
import com.example.ui.components.CommandTopBar
import com.example.ui.dialogs.AiDocumentImportDialog
import com.example.ui.dialogs.BridgeConfigDialog
import com.example.ui.dialogs.EDiarySyncDialog
import com.example.ui.dialogs.FirFormDialog
import com.example.ui.dialogs.GoogleDriveSyncDialog
import com.example.ui.dialogs.HcPetitionFormDialog
import com.example.ui.dialogs.LegalDocumentPreviewDialog
import com.example.ui.screens.AccusedScreen
import com.example.ui.screens.AiBriefingScreen
import com.example.ui.screens.CasesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DrugsDdcScreen
import com.example.ui.screens.HighCourtScreen
import com.example.viewmodel.AntfTab
import com.example.viewmodel.AntfViewModel
import com.example.viewmodel.UiDataState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AntfCommandApp(
    viewModel: AntfViewModel,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val casesState by viewModel.firCasesState.collectAsStateWithLifecycle()
    val petitionsState by viewModel.hcPetitionsState.collectAsStateWithLifecycle()
    val workspaceMeta by viewModel.workspaceMeta.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val aiImportState by viewModel.aiImportState.collectAsStateWithLifecycle()
    val driveUiState by viewModel.driveUiState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val seedError by viewModel.seedError.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(AntfTab.DASHBOARD) }

    var showFirDialog by remember { mutableStateOf(false) }
    var editingFir by remember { mutableStateOf<FirCase?>(null) }

    var showHcDialog by remember { mutableStateOf(false) }
    var editingPetition by remember { mutableStateOf<HcPetition?>(null) }

    var showEDiaryDialog by remember { mutableStateOf(false) }
    var eDiaryInitialText by remember { mutableStateOf("") }

    var showBridgeDialog by remember { mutableStateOf(false) }
    var showDriveDialog by remember { mutableStateOf(false) }

    var showAiImportDialog by remember { mutableStateOf(false) }
    var selectedAiPayload by remember { mutableStateOf<ExtractedDocumentPayload?>(null) }
    var aiFileReadError by remember { mutableStateOf<String?>(null) }

    var legalPreviewTitle by remember { mutableStateOf<String?>(null) }
    var legalPreviewBody by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel.currentUserId) {
        viewModel.loadDriveConfig(context)
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = selectedTab != AntfTab.DASHBOARD) {
        selectedTab = AntfTab.DASHBOARD
    }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = readTextFromUri(context, uri)
            if (!text.isNullOrBlank()) {
                viewModel.importMasterCsv(text)
            }
        }
    }

    val eDiaryFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = readTextFromUri(context, uri)
            if (!text.isNullOrBlank()) {
                eDiaryInitialText = text
            }
        }
    }

    val aiDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            aiFileReadError = null
            viewModel.resetAiImportState()
            scope.launch {
                val extracted = withContext(Dispatchers.IO) {
                    DocumentExtractor.extract(context, uri)
                }
                extracted.onSuccess { payload ->
                    selectedAiPayload = payload
                    aiFileReadError = null
                }.onFailure { err ->
                    selectedAiPayload = null
                    aiFileReadError = err.localizedMessage ?: "Unable to read the selected file."
                }
            }
        }
    }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val tokenResult = GoogleDriveAuthHelper.extractTokenFromIntent(context, result.data)
        tokenResult.onSuccess { token ->
            viewModel.onDriveAuthorized(context, token)
        }.onFailure { err ->
            viewModel.setDriveError(err.localizedMessage ?: "Google Drive authorization was cancelled.")
        }
    }

    val connectGoogleDrive: () -> Unit = {
        scope.launch {
            when (val outcome = GoogleDriveAuthHelper.authorizeDrive(context)) {
                is DriveAuthOutcome.Authorized -> {
                    viewModel.onDriveAuthorized(context, outcome.accessToken)
                }
                is DriveAuthOutcome.NeedsUserConsent -> {
                    val req = IntentSenderRequest.Builder(outcome.pendingIntent.intentSender).build()
                    driveAuthLauncher.launch(req)
                }
                is DriveAuthOutcome.Error -> {
                    viewModel.setDriveError(outcome.message)
                }
            }
        }
    }

    val openDriveFlow: () -> Unit = {
        viewModel.loadDriveConfig(context)
        showDriveDialog = true
        if (!driveUiState.isConnected) {
            scope.launch {
                val silentToken = GoogleDriveAuthHelper.getSilentAccessToken(context)
                if (!silentToken.isNullOrBlank()) {
                    viewModel.onDriveAuthorized(context, silentToken)
                }
            }
        }
    }

    val openAiImportFlow: () -> Unit = {
        aiFileReadError = null
        showAiImportDialog = true
    }

    val cases = (casesState as? UiDataState.Success)?.data.orEmpty()
    val petitions = (petitionsState as? UiDataState.Success)?.data.orEmpty()

    val openHcReport: (HcPetition) -> Unit = { petition ->
        val firNum = Regex("FIR\\s*(\\d+)", RegexOption.IGNORE_CASE)
            .find(petition.fir)?.groupValues?.getOrNull(1)
        val linkedCase = if (firNum != null) cases.firstOrNull { it.firNo == firNum } else null
        legalPreviewTitle = "Status Report Affidavit • ${petition.crmNo}"
        legalPreviewBody = LegalDocumentGenerator.generateHcStatusReport(petition, linkedCase)
    }

    if (showFirDialog) {
        FirFormDialog(
            initialCase = editingFir,
            currentUserId = viewModel.currentUserId,
            onDismiss = {
                showFirDialog = false
                editingFir = null
            },
            onSave = { firCase, isEdit ->
                viewModel.saveFirCase(firCase, isEdit) {
                    showFirDialog = false
                    editingFir = null
                }
            }
        )
    }

    if (showHcDialog) {
        HcPetitionFormDialog(
            initialPetition = editingPetition,
            currentUserId = viewModel.currentUserId,
            onDismiss = {
                showHcDialog = false
                editingPetition = null
            },
            onSave = { petition, isEdit ->
                viewModel.saveHcPetition(petition, isEdit) {
                    showHcDialog = false
                    editingPetition = null
                }
            }
        )
    }

    if (showEDiaryDialog) {
        EDiarySyncDialog(
            ediaryUrl = workspaceMeta.ediaryUrl,
            initialText = eDiaryInitialText,
            onOpenPortal = { url -> openUrlInBrowser(context, url) },
            onPickFile = { eDiaryFileLauncher.launch(arrayOf("text/*", "application/json", "*/*")) },
            onDismiss = { showEDiaryDialog = false },
            onSyncText = { text ->
                viewModel.syncPastedEDiary(text) {
                    eDiaryInitialText = ""
                    showEDiaryDialog = false
                }
            }
        )
    }

    if (showBridgeDialog) {
        BridgeConfigDialog(
            workspaceMeta = workspaceMeta,
            onDismiss = { showBridgeDialog = false },
            onOpenPortal = { url -> openUrlInBrowser(context, url) },
            onSaveConfig = { ediaryUrl, bridgeUrl, poll ->
                viewModel.saveBridgeConfig(ediaryUrl, bridgeUrl, poll) {
                    showBridgeDialog = false
                }
            },
            onTestAndSyncNow = { bridgeUrl ->
                viewModel.testAndSyncBridgeNow(bridgeUrl) {
                    showBridgeDialog = false
                }
            }
        )
    }

    if (showDriveDialog) {
        GoogleDriveSyncDialog(
            state = driveUiState,
            cloudLastSummary = workspaceMeta.lastDriveSyncSummary,
            onConnectDrive = connectGoogleDrive,
            onOpenFolder = { id, name -> viewModel.browseDriveFolder(id, name) },
            onNavigateUp = { viewModel.navigateDriveUp() },
            onSearch = { q -> viewModel.searchDriveFiles(q) },
            onAddByLink = { link -> viewModel.addDriveSourceByUrl(context, link) },
            onToggleLinkSource = { item -> viewModel.toggleLinkedDriveSource(context, item) },
            onRemoveLinkedSource = { id -> viewModel.removeLinkedDriveSource(context, id) },
            onImportFileForReview = { item ->
                viewModel.importDriveFileForReview(context, item) { payload ->
                    showDriveDialog = false
                    selectedAiPayload = payload
                    aiFileReadError = null
                    showAiImportDialog = true
                }
            },
            onToggleAutoSync = { enabled, hours ->
                viewModel.setDriveAutoSync(context, enabled, hours)
            },
            onSyncAllNow = { viewModel.syncLinkedDriveSourcesNow(context, forceAll = true) },
            onDismiss = { showDriveDialog = false }
        )
    }

    if (showAiImportDialog) {
        AiDocumentImportDialog(
            importState = aiImportState,
            selectedPayload = selectedAiPayload,
            fileReadError = aiFileReadError,
            existingCases = cases,
            existingPetitions = petitions,
            onPickFile = {
                aiDocumentLauncher.launch(
                    arrayOf(
                        "application/pdf",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "application/msword",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "application/vnd.ms-excel",
                        "text/*",
                        "image/*",
                        "*/*"
                    )
                )
            },
            onOpenGoogleDrive = {
                showAiImportDialog = false
                openDriveFlow()
            },
            onAnalyze = { payload, directive ->
                viewModel.analyzeDocumentWithAi(payload, directive)
            },
            onApplyUpdates = { selectedFirs, selectedHcs ->
                viewModel.applyAiImportUpdates(selectedFirs, selectedHcs) {
                    selectedAiPayload = null
                    aiFileReadError = null
                    showAiImportDialog = false
                }
            },
            onDismiss = {
                viewModel.resetAiImportState()
                selectedAiPayload = null
                aiFileReadError = null
                showAiImportDialog = false
            }
        )
    }

    if (legalPreviewTitle != null && legalPreviewBody != null) {
        val docTitle = legalPreviewTitle!!
        val docBody = legalPreviewBody!!
        LegalDocumentPreviewDialog(
            title = docTitle,
            documentBody = docBody,
            onCopy = {
                copyToClipboard(context, docTitle, docBody)
                legalPreviewTitle = null
                legalPreviewBody = null
            },
            onShare = {
                sharePlainText(context, docTitle, docBody)
            },
            onDismiss = {
                legalPreviewTitle = null
                legalPreviewBody = null
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CommandTopBar(
                        userEmail = userEmail,
                        onRegisterFir = {
                            editingFir = null
                            showFirDialog = true
                        },
                        onAiImport = openAiImportFlow,
                        onGoogleDrive = openDriveFlow,
                        onSyncEDiary = { showEDiaryDialog = true },
                        onExportBackup = {
                            val json = viewModel.buildBackupJson()
                            sharePlainText(context, "ANTF Ferozepur Range Backup JSON", json)
                        },
                        onSignOut = {
                            DriveSyncScheduler.cancelPeriodicSync(context)
                            onSignOut()
                        }
                    )
                    if (isBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AntfTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab),
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = shortTabLabel(tab),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        AntfTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab),
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = shortTabLabel(tab),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when {
                        casesState is UiDataState.Loading && petitionsState is UiDataState.Loading -> {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "Loading ANTF Ferozepur Range Workspace...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        casesState is UiDataState.Error -> {
                            ErrorStatePane(
                                message = (casesState as UiDataState.Error).message,
                                onRetry = { viewModel.retrySeed() }
                            )
                        }

                        seedError != null && cases.isEmpty() -> {
                            ErrorStatePane(
                                message = seedError ?: "Unable to sync cloud workspace.",
                                onRetry = { viewModel.retrySeed() }
                            )
                        }

                        else -> {
                            when (selectedTab) {
                                AntfTab.DASHBOARD -> DashboardScreen(
                                    cases = cases,
                                    petitions = petitions,
                                    onNavigateTab = { selectedTab = it },
                                    onDraftHcStatusReport = openHcReport
                                )
                                AntfTab.CASES -> CasesScreen(
                                    cases = cases,
                                    onRegisterFir = {
                                        editingFir = null
                                        showFirDialog = true
                                    },
                                    onAiImport = openAiImportFlow,
                                    onEditFir = {
                                        editingFir = it
                                        showFirDialog = true
                                    },
                                    onDeleteFir = { viewModel.deleteFirCase(it) }
                                )
                                AntfTab.ACCUSED -> AccusedScreen(
                                    cases = cases,
                                    onUpdateStatus = { fir, idx, status ->
                                        viewModel.updateAccusedStatus(fir, idx, status)
                                    }
                                )
                                AntfTab.DRUGS_DDC -> DrugsDdcScreen(
                                    cases = cases,
                                    onImportCsvClick = {
                                        csvImportLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                                    },
                                    onAiImportClick = openAiImportFlow,
                                    onPrintDdcStatement = {
                                        legalPreviewTitle = "DDC Contraband Disposal Statement"
                                        legalPreviewBody = LegalDocumentGenerator.generateDdcStatement(cases)
                                    },
                                    onMarkDisposed = { viewModel.markCaseDisposed(it) }
                                )
                                AntfTab.HIGH_COURT -> HighCourtScreen(
                                    petitions = petitions,
                                    onAddPetition = {
                                        editingPetition = null
                                        showHcDialog = true
                                    },
                                    onEditPetition = {
                                        editingPetition = it
                                        showHcDialog = true
                                    },
                                    onOpenStatusReport = openHcReport,
                                    onOpenEDiarySync = { showEDiaryDialog = true },
                                    onOpenBridgeConfig = { showBridgeDialog = true }
                                )
                                AntfTab.AI_BRIEFING -> AiBriefingScreen(
                                    aiState = aiState,
                                    driveSyncSummary = driveUiState.config.lastSyncStatus
                                        .takeIf { it.isNotBlank() && it != "Not synced yet" }
                                        ?: workspaceMeta.lastDriveSyncSummary,
                                    onOpenAiImport = openAiImportFlow,
                                    onOpenGoogleDrive = openDriveFlow,
                                    onGenerateBriefing = { viewModel.generateAiBriefing(it) },
                                    onCopyReport = { report ->
                                        copyToClipboard(context, "ANTF Command AI Briefing", report)
                                    },
                                    onShareReport = { report ->
                                        sharePlainText(context, "ANTF Ferozepur Range AI Briefing", report)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorStatePane(
    message: String,
    onRetry: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = "Cloud Sync Issue",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onRetry, modifier = Modifier.testTag("retry_cloud_sync_button")) {
                Text("Retry")
            }
        }
    }
}

private fun tabIcon(tab: AntfTab): ImageVector = when (tab) {
    AntfTab.DASHBOARD -> Icons.Filled.Dashboard
    AntfTab.CASES -> Icons.Filled.FolderOpen
    AntfTab.ACCUSED -> Icons.Filled.People
    AntfTab.DRUGS_DDC -> Icons.Filled.Inventory2
    AntfTab.HIGH_COURT -> Icons.Filled.AccountBalance
    AntfTab.AI_BRIEFING -> Icons.Filled.AutoAwesome
}

private fun shortTabLabel(tab: AntfTab): String = when (tab) {
    AntfTab.DASHBOARD -> "Cmd"
    AntfTab.CASES -> "Cases"
    AntfTab.ACCUSED -> "Accused"
    AntfTab.DRUGS_DDC -> "DDC"
    AntfTab.HIGH_COURT -> "HC"
    AntfTab.AI_BRIEFING -> "AI"
}

private fun readTextFromUri(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
}.getOrNull()

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun sharePlainText(context: Context, subject: String, body: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, subject))
}

private fun openUrlInBrowser(context: Context, url: String) {
    runCatching {
        val safeUrl = url.trim().ifBlank { "https://prod.phhc.gov.in/?csrt=16591813867386531560" }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
        context.startActivity(intent)
    }
}
