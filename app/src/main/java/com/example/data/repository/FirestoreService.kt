package com.example.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.example.data.local.MedicineEntity
import com.example.data.local.MedicationLogEntity

/**
 * Enterprise Firestore initialization helper and database CRUD gateway service.
 * Connects directly to backend collection endpoints while ensuring local offline caching.
 */
object FirestoreService {

    private val db: FirebaseFirestore by lazy {
        val firestore = FirebaseFirestore.getInstance()
        val settings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true) // offline cache enabled
            .build()
        firestore.firestoreSettings = settings
        firestore
    }

    // Core Firebase Collection reference gateways
    fun getUsersCollection() = db.collection("users")
    fun getMedicinesCollection() = db.collection("medicines")
    fun getLogsCollection() = db.collection("medication_logs")
    fun getCaregiversCollection() = db.collection("caregiver_permissions")
    fun getDevicesCollection() = db.collection("devices")

    /**
     * Saves user details up to Firestore cloud database.
     */
    fun saveUserProfile(user: com.example.data.local.UserEntity, onComplete: (Boolean, String) -> Unit = { _, _ -> }) {
        val docData = hashMapOf(
            "id" to user.id,
            "name" to user.name,
            "email" to user.email,
            "phone" to user.phone,
            "dob" to user.dob,
            "address" to user.address,
            "timezone" to user.timezone,
            "authProvider" to user.authProvider,
            "photoUrl" to user.photoUrl,
            "isCaregiverMode" to user.isCaregiverMode,
            "caregiverName" to user.caregiverName,
            "caregiverContact" to user.caregiverContact,
            "updatedAt" to System.currentTimeMillis()
        )
        getUsersCollection().document(user.id)
            .set(docData)
            .addOnSuccessListener { onComplete(true, "User profile synced to Firestore.") }
            .addOnFailureListener { err -> onComplete(false, err.message ?: "Failed profile sync.") }
    }

    /**
     * Creates or updates a prescription medicine on the Firestore cloud backend.
     */
    fun saveMedicine(userId: String, medicine: MedicineEntity, onComplete: (Boolean, String) -> Unit) {
        val docData = hashMapOf(
            "id" to medicine.id,
            "userId" to userId,
            "name" to medicine.name,
            "type" to medicine.type,
            "strength" to medicine.strength,
            "doseQuantity" to medicine.doseQuantity,
            "unit" to medicine.unit,
            "frequency" to medicine.frequency,
            "scheduledTime" to medicine.scheduledTime,
            "startDate" to medicine.startDate,
            "endDate" to medicine.endDate,
            "totalQuantity" to medicine.totalQuantity,
            "currentQuantity" to medicine.currentQuantity,
            "compartment" to medicine.compartment,
            "updatedAt" to System.currentTimeMillis()
        )

        getMedicinesCollection().document(medicine.id)
            .set(docData)
            .addOnSuccessListener {
                onComplete(true, "Medicine synced to Firestore.")
            }
            .addOnFailureListener { err ->
                onComplete(false, err.message ?: "Failed syncing to Firestore.")
            }
    }

    /**
     * Deletes a prescription medicine from the Firestore cloud backend.
     */
    fun deleteMedicine(medicineId: String, onComplete: (Boolean, String) -> Unit) {
        getMedicinesCollection().document(medicineId)
            .delete()
            .addOnSuccessListener {
                onComplete(true, "Medicine deleted from Firestore.")
            }
            .addOnFailureListener { err ->
                onComplete(false, err.message ?: "Failed deletion.")
            }
    }

    /**
     * Logs a medication dispense event to the immutable Firestore log database.
     */
    fun logDispenseEvent(userId: String, log: MedicationLogEntity, onComplete: (Boolean, String) -> Unit) {
        val docData = hashMapOf(
            "id" to log.id,
            "userId" to userId,
            "medicineId" to log.medicineId,
            "medicineName" to log.medicineName,
            "scheduledTime" to log.scheduledTime,
            "actualTime" to log.actualTime,
            "status" to log.status,
            "compartment" to log.compartment,
            "connectionType" to log.connectionType,
            "deviceId" to log.deviceId,
            "dateString" to log.dateString,
            "timestamp" to log.timestamp
        )

        getLogsCollection().document(log.id.toString())
            .set(docData)
            .addOnSuccessListener {
                onComplete(true, "Dispense event uploaded to Firestore logs.")
            }
            .addOnFailureListener { err ->
                onComplete(false, err.message ?: "Failed upload.")
            }
    }
}
