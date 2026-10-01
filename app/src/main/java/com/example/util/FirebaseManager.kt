package com.example.util

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Natively thread-safe Kotlin object singleton for managing Firebase services,
 * authentication states, and Firestore database operations.
 */
object FirebaseManager {

    // Thread-safe lazy initialization for Firebase Authentication
    val auth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance()
    }

    // Thread-safe lazy initialization for Cloud Firestore
    val firestore: FirebaseFirestore by lazy {
        val db = FirebaseFirestore.getInstance()
        val settings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true) // offline cache enabled
            .build()
        db.firestoreSettings = settings
        db
    }

    // Reactively exposes the active Firebase Authentication session status
    private val _authState = MutableStateFlow<FirebaseUserStatus>(FirebaseUserStatus.Unauthenticated)
    val authState: StateFlow<FirebaseUserStatus> = _authState.asStateFlow()

    init {
        // Hook into Firebase Auth Session listeners
        auth.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null) {
                _authState.value = FirebaseUserStatus.Authenticated(
                    uid = user.uid,
                    email = user.email ?: "",
                    displayName = user.displayName ?: ""
                )
            } else {
                _authState.value = FirebaseUserStatus.Unauthenticated
            }
        }
    }

    /**
     * Checks if a user is currently signed in.
     */
    fun isUserSignedIn(): Boolean {
        return auth.currentUser != null
    }

    /**
     * Returns the active Firebase User UID or null.
     */
    fun getCurrentUserUid(): String? {
        return auth.currentUser?.uid
    }
}

sealed class FirebaseUserStatus {
    object Unauthenticated : FirebaseUserStatus()
    data class Authenticated(val uid: String, val email: String, val displayName: String) : FirebaseUserStatus()
}
