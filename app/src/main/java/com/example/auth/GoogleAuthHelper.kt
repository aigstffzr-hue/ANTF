package com.example.auth

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object GoogleAuthHelper {
    private const val TAG = "Auth"

    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val auth = Firebase.auth
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun attemptAutoSignIn(activityContext: Context) {
        val webClientId = activityContext.getString(R.string.default_web_client_id)
        if (webClientId.isBlank()) return
        val credentialManager = CredentialManager.create(activityContext)
        try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(activityContext, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleToken = GoogleIdTokenCredential.createFrom(credential.data)
                Firebase.auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(googleToken.idToken, null)
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            // Normal for first launch or after sign-out; interactive button remains visible.
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Silent sign-in cancelled by user", e)
        } catch (e: Exception) {
            Log.w(TAG, "Silent auto sign-in skipped", e)
        }
    }

    suspend fun onGoogleSignInClicked(
        activityContext: Context,
        onLoading: (Boolean) -> Unit,
        onError: (String) -> Unit
    ) {
        onLoading(true)
        try {
            val webClientId = activityContext.getString(R.string.default_web_client_id)
            val credentialManager = CredentialManager.create(activityContext)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()
            val result = credentialManager.getCredential(activityContext, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleToken = GoogleIdTokenCredential.createFrom(credential.data)
                Firebase.auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(googleToken.idToken, null)
                ).await()
                onLoading(false)
            } else {
                onLoading(false)
                onError("Unexpected credential type returned by Google Sign-In.")
            }
        } catch (e: CancellationException) {
            onLoading(false)
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Sign-in cancelled by user", e)
            onLoading(false)
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google account available on device", e)
            onLoading(false)
            onError("No Google account found on this device. Please add a Google account in device Settings and try again.")
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Google Credential Manager error", e)
            onLoading(false)
            onError(e.localizedMessage ?: "Google Sign-In failed. Please check your network and try again.")
        } catch (e: Exception) {
            Log.e(TAG, "Firebase sign-in failed", e)
            onLoading(false)
            onError(e.localizedMessage ?: "Authentication failed. Please try again.")
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "clearCredentialState skipped", e)
            }
            Firebase.auth.signOut()
        }
    }
}
