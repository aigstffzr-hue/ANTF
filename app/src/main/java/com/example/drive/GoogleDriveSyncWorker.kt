package com.example.drive

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.AiDocumentExtractionEngine
import com.example.data.AiExtractedFirUpdate
import com.example.data.AiExtractedHcUpdate
import com.example.data.AntfRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object DriveSyncScheduler {
    private const val UNIQUE_PERIODIC_SYNC = "antf_google_drive_periodic_sync"

    fun scheduleEveryHours(context: Context, intervalHours: Long = 6L) {
        val safeHours = intervalHours.coerceIn(1L, 24L)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<GoogleDriveSyncWorker>(safeHours, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_SYNC,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelPeriodicSync(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_PERIODIC_SYNC)
    }

    fun enqueueImmediateOneTimeSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<GoogleDriveSyncWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueue(request)
    }
}

class GoogleDriveSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uid = Firebase.auth.currentUser?.uid ?: DriveSyncPrefs.getActiveUserId(applicationContext)
        if (uid.isNullOrBlank() || Firebase.auth.currentUser?.uid != uid) {
            Log.w(TAG, "Skipping scheduled Drive sync: user not signed in.")
            return Result.success()
        }

        val config = DriveSyncPrefs.load(applicationContext, uid)
        if (config.sources.isEmpty()) {
            return Result.success()
        }

        val accessToken = GoogleDriveAuthHelper.getSilentAccessToken(applicationContext)
        if (accessToken.isNullOrBlank()) {
            val status = "Drive sync paused: reopen Google Drive Sync to authorize access."
            DriveSyncPrefs.save(
                applicationContext,
                config.copy(lastSyncMillis = System.currentTimeMillis(), lastSyncStatus = status)
            )
            return Result.success()
        }

        return try {
            val summary = executeDriveSyncBatch(
                context = applicationContext,
                userId = uid,
                accessToken = accessToken,
                sources = config.sources,
                forceAll = false
            )
            val now = System.currentTimeMillis()
            DriveSyncPrefs.save(
                applicationContext,
                config.copy(lastSyncMillis = now, lastSyncStatus = summary)
            )
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Scheduled Google Drive sync failed", e)
            DriveSyncPrefs.save(
                applicationContext,
                config.copy(
                    lastSyncMillis = System.currentTimeMillis(),
                    lastSyncStatus = "Sync error: ${e.localizedMessage ?: "Retry scheduled"}"
                )
            )
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "DriveSyncWorker"

        suspend fun executeDriveSyncBatch(
            context: Context,
            userId: String,
            accessToken: String,
            sources: List<DriveSyncedSource>,
            forceAll: Boolean,
            onProgress: (String) -> Unit = {}
        ): String {
            val repository = AntfRepository(context)
            val existingCases = runCatching { repository.observeFirCases(userId).first() }.getOrDefault(emptyList())
            val existingPetitions = runCatching { repository.observeHcPetitions(userId).first() }.getOrDefault(emptyList())

            onProgress("Checking ${sources.size} Google Drive source(s)...")
            val filesToCheck = mutableListOf<DriveFileItem>()
            for (src in sources) {
                if (src.isFolder) {
                    GoogleDriveService.listSupportedFilesInFolder(accessToken, src.id)
                        .onSuccess { filesToCheck.addAll(it) }
                } else {
                    GoogleDriveService.getFileMetadata(accessToken, src.id)
                        .onSuccess { filesToCheck.add(it) }
                }
            }

            if (filesToCheck.isEmpty()) {
                return "No supported files found in linked Google Drive sources."
            }

            val dedupedFiles = filesToCheck.distinctBy { it.id }
            val changedFiles = dedupedFiles.filter { file ->
                if (forceAll || file.modifiedTime.isBlank()) true
                else DriveSyncPrefs.getLastFileModifiedTime(context, userId, file.id) != file.modifiedTime
            }

            if (changedFiles.isEmpty()) {
                val timeStr = SimpleDateFormat("dd MMM HH:mm", Locale.US).format(Date())
                return "All ${dedupedFiles.size} Drive file(s) already up to date ($timeStr)."
            }

            val allFirs = linkedMapOf<String, AiExtractedFirUpdate>()
            val allHcs = linkedMapOf<String, AiExtractedHcUpdate>()
            var processedFiles = 0

            for ((idx, file) in changedFiles.withIndex()) {
                onProgress("Downloading (${idx + 1}/${changedFiles.size}): ${file.name}...")
                val payload = GoogleDriveService.downloadAsPayload(context, accessToken, file).getOrNull() ?: continue
                val extracted = runCatching {
                    AiDocumentExtractionEngine.extractAll(
                        payload = payload,
                        existingCases = existingCases,
                        userInstruction = "Extract every FIR case, recovery quantity, accused person, FSL/DDC status, vehicle, and High Court entry completely.",
                        onProgress = { step -> onProgress("[${idx + 1}/${changedFiles.size}] ${file.name}: $step") }
                    )
                }.getOrNull() ?: continue

                AiDocumentExtractionEngine.mergeExtractedFirsInto(allFirs, extracted.firUpdates)
                AiDocumentExtractionEngine.mergeExtractedHcsInto(allHcs, extracted.hcUpdates)
                if (file.modifiedTime.isNotBlank()) {
                    DriveSyncPrefs.setLastFileModifiedTime(context, userId, file.id, file.modifiedTime)
                }
                processedFiles++
            }

            if (allFirs.isEmpty() && allHcs.isEmpty()) {
                return "Checked $processedFiles Drive file(s); no FIR or High Court updates found."
            }

            onProgress("Saving ${allFirs.size} FIRs & ${allHcs.size} High Court updates to cloud...")
            val applyResult = repository.applyAiDocumentImport(
                userId = userId,
                firUpdates = allFirs.values.toList(),
                hcUpdates = allHcs.values.toList(),
                existingCases = existingCases,
                existingPetitions = existingPetitions
            ).getOrThrow()

            val timeStr = SimpleDateFormat("dd MMM HH:mm", Locale.US).format(Date())
            val summary = "Synced $processedFiles Drive file(s) at $timeStr: " +
                "${applyResult.firsAdded} new FIRs, ${applyResult.firsUpdated} updated FIRs, " +
                "${applyResult.hcAdded} new HC, ${applyResult.hcUpdated} updated HC."
            repository.saveDriveSyncStatus(userId, summary)
            return summary
        }
    }
}
