package com.example

import android.app.Application
import com.google.firebase.FirebaseApp
import com.example.util.FirebaseManager

class MediBoxApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        
        // Initialize Firebase if not already initialized by FirebaseInitProvider
        FirebaseApp.initializeApp(this)
        
        // Pre-warm thread-safe Firebase instances via singleton manager
        val authInstance = FirebaseManager.auth
        val firestoreInstance = FirebaseManager.firestore
    }
}
