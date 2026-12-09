package com.example.drive

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome
    data class NeedsUserConsent(val pendingIntent: PendingIntent) : DriveAuthOutcome
    data class Error(val message: String) : DriveAuthOutcome
}

object GoogleDriveAuthHelper {
    private const val TAG = "DriveAuth"
    const val DRIVE_READONLY_SCOPE = "https://www.googleapis.com/auth/drive.readonly"

    private fun buildRequest(): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_READONLY_SCOPE)))
            .build()

    suspend fun authorizeDrive(context: Context): DriveAuthOutcome {
        return try {
            val result = Identity.getAuthorizationClient(context)
                .authorize(buildRequest())
                .await()
            if (result.hasResolution()) {
                val intent = result.pendingIntent
                if (intent != null) {
                    DriveAuthOutcome.NeedsUserConsent(intent)
                } else {
                    DriveAuthOutcome.Error("Google Drive permission dialog could not be opened.")
                }
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    DriveAuthOutcome.Authorized(token)
                } else {
                    DriveAuthOutcome.Error("Google Drive did not return an access token. Please sign in again.")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google Drive authorization failed", e)
            DriveAuthOutcome.Error(e.localizedMessage ?: "Google Drive authorization failed.")
        }
    }

    fun extractTokenFromIntent(context: Context, data: Intent?): Result<String> = runCatching {
        if (data == null) throw IllegalStateException("Google Drive authorization was cancelled.")
        val result = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
        val token = result.accessToken
        if (token.isNullOrBlank()) {
            throw IllegalStateException("Google Drive access was not granted.")
        }
        token
    }

    /**
     * Silently obtains a fresh Drive OAuth access token for background WorkManager runs.
     * Returns null if interactive user consent is still required.
     */
    suspend fun getSilentAccessToken(context: Context): String? {
        return try {
            val result = Identity.getAuthorizationClient(context)
                .authorize(buildRequest())
                .await()
            if (result.hasResolution()) null else result.accessToken?.takeIf { it.isNotBlank() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Silent Google Drive token unavailable: ${e.message}")
            null
        }
    }
}
