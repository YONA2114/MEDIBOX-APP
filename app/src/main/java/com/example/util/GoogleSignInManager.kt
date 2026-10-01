package com.example.util

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class GoogleUserData(
    val id: String,
    val displayName: String,
    val email: String,
    val photoUrl: String? = null,
    val idToken: String? = null,
    val firebaseUid: String? = null,
    val isFirebaseAuthSuccess: Boolean = false
)

sealed class GoogleAuthFlowResult {
    data class Success(val userData: GoogleUserData) : GoogleAuthFlowResult()
    data class FallbackToChooser(val reason: String) : GoogleAuthFlowResult()
    data class Error(val message: String) : GoogleAuthFlowResult()
}

class GoogleSignInManager(private val context: Context) {

    private val credentialManager = CredentialManager.create(context)

    /**
     * Executes real Google Sign-In via Android Credential Manager and links with Firebase Auth.
     * If device lacks Play Services or configured credentials in emulator, falls back smoothly
     * to the interactive Google Account Chooser.
     */
    suspend fun signInWithCredentialManager(
        activityContext: Context,
        serverClientId: String = "311049747178-medibox.apps.googleusercontent.com"
    ): GoogleAuthFlowResult {
        try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(serverClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(
                request = request,
                context = activityContext
            )

            val credential = result.credential
            if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken
                var firebaseUid: String? = null
                var firebaseSuccess = false

                if (!idToken.isNullOrBlank()) {
                    try {
                        if (FirebaseApp.getApps(activityContext).isNotEmpty()) {
                            val firebaseAuth = FirebaseAuth.getInstance()
                            val authCredential = GoogleAuthProvider.getCredential(idToken, null)
                            val authResult = firebaseAuth.signInWithCredential(authCredential).awaitTask()
                            firebaseUid = authResult.user?.uid
                            firebaseSuccess = true
                            Log.i("GoogleSignInManager", "Firebase Auth signed in UID: $firebaseUid")
                        }
                    } catch (fbErr: Exception) {
                        Log.w("GoogleSignInManager", "Firebase Auth exchange notice: ${fbErr.message}")
                    }
                }

                val userData = GoogleUserData(
                    id = firebaseUid ?: googleIdTokenCredential.id,
                    displayName = googleIdTokenCredential.displayName ?: "Google User",
                    email = googleIdTokenCredential.id,
                    photoUrl = googleIdTokenCredential.profilePictureUri?.toString(),
                    idToken = idToken,
                    firebaseUid = firebaseUid,
                    isFirebaseAuthSuccess = firebaseSuccess
                )
                return GoogleAuthFlowResult.Success(userData)
            } else {
                return GoogleAuthFlowResult.FallbackToChooser("Non-Google credential returned")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.d("GoogleSignInManager", "User dismissed Credential Manager dialog")
            return GoogleAuthFlowResult.FallbackToChooser("User cancelled")
        } catch (e: Exception) {
            Log.w("GoogleSignInManager", "CredentialManager / Play Services notice: ${e.message}")
            return GoogleAuthFlowResult.FallbackToChooser(e.message ?: "Fallback required")
        }
    }

    /**
     * Authenticate directly with Firebase Auth using Google OAuth ID Token
     */
    suspend fun authenticateWithFirebase(idToken: String): Result<String> {
        return try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                Result.failure(Exception("Firebase not initialized"))
            } else {
                val firebaseAuth = FirebaseAuth.getInstance()
                val authCredential = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = firebaseAuth.signInWithCredential(authCredential).awaitTask()
                val uid = authResult.user?.uid ?: "user_google"
                Result.success(uid)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result ->
            continuation.resume(result)
        }
        addOnFailureListener { exception ->
            continuation.resumeWithException(exception)
        }
    }
}
