package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String = "user_001",
    val name: String = "Sarah Jenkins",
    val email: String = "sarah.jenkins@medibox.health",
    val passwordHash: String = "password123", // Securely verified in Auth layer
    val phone: String = "+1 (555) 234-5678",
    val dob: String = "1988-06-15",
    val address: String = "452 Oakwood Crescent, Apt 4B, Springfield",
    val emergencyContactName: String = "Dr. Robert Jenkins",
    val emergencyContactPhone: String = "+1 (555) 234-5678",
    val emergencyRelationship: String = "Spouse / Physician",
    val emergencySecondaryPhone: String = "+1 (555) 890-1234",
    val emergencyNotes: String = "Penicillin allergy. Blood type A+.",
    val preferredLanguage: String = "English",
    val timezone: String = "UTC-7",
    val authProvider: String = "local", // "local" or "google"
    val photoUrl: String? = null,
    val isLoggedIn: Boolean = true,
    val isCaregiverMode: Boolean = false,
    val caregiverName: String = "Dr. Robert Jenkins",
    val caregiverContact: String = "+1 (555) 234-5678",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "doctors")
data class DoctorEntity(
    @PrimaryKey val id: String = "doc_001",
    val userId: String = "user_001",
    val doctorName: String = "Dr. Rahul Sharma",
    val specialty: String = "Cardiologist",
    val phone: String = "+1 (555) 345-6789",
    val email: String = "dr.sharma@cityhospital.org",
    val hospitalClinic: String = "City General Hospital & Cardiology Center",
    val clinicPhone: String = "+1 (555) 345-0000",
    val address: String = "742 Medical Center Blvd, Suite 300, Springfield",
    val notes: String = "Primary cardiology specialist. Consult for blood pressure and statin adjustments."
)

@Entity(tableName = "accessibility_preferences")
data class AccessibilityPreferencesEntity(
    @PrimaryKey val userId: String = "user_001",
    val accessibilityMode: String = "STANDARD", // "STANDARD", "VISION", "HEARING", "MOTOR", "CUSTOM"
    val largeText: Boolean = false,
    val highContrast: Boolean = false,
    val readAloud: Boolean = false,
    val vibrationAlerts: Boolean = true,
    val reduceAnimations: Boolean = false,
    val keyboardNavigation: Boolean = false
)

@Entity(tableName = "stock_history")
data class StockHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String = "user_001",
    val medicineId: String,
    val medicineName: String,
    val changeAmount: Int, // e.g. +10, -1
    val reason: String, // "Restocked", "Dispensed from Compartment", "Manual correction"
    val previousStock: Int,
    val newStock: Int,
    val formattedDate: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "medicines")
data class MedicineEntity(
    @PrimaryKey val id: String,
    val userId: String = "user_001",
    val name: String,
    val type: String, // Tablet, Capsule, Syrup, Drops, Other
    val brandName: String = "",
    val genericName: String = "",
    val strength: String, // e.g. "500 mg"
    val doseQuantity: String, // e.g. "1 tablet"
    val unit: String = "tablets",
    val frequency: String, // "Once daily", "Twice daily", "Three times daily", "Custom"
    val scheduledTime: String, // Primary time e.g. "08:00 PM"
    val scheduleTimes: String = "08:00 PM", // Can hold comma-separated times e.g. "08:00 AM, 02:00 PM, 08:00 PM"
    val dailyUsage: Int = 1,
    val startDate: String,
    val endDate: String,
    val totalQuantity: Int,
    val currentQuantity: Int,
    val lowStockThreshold: Int = 5,
    val beforeAfterFood: String, // "Before food", "After food", "With food"
    val instructions: String,
    val compartment: Int // 1, 2, 3, 4
)

@Entity(tableName = "supplements")
data class SupplementEntity(
    @PrimaryKey val id: String,
    val userId: String = "user_001",
    val name: String,
    val dosage: String,
    val frequency: String,
    val quantity: Int,
    val scheduledTime: String,
    val reminderEnabled: Boolean = true,
    val category: String = "Vitamin", // Vitamin, Mineral, Herbal, Other
    val assignedCompartment: Int? = null
)

@Entity(tableName = "medication_logs")
data class MedicationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val medicineId: String,
    val medicineName: String,
    val scheduledTime: String,
    val actualTime: String,
    val status: String, // "TAKEN", "MISSED", "SKIPPED", "UPCOMING"
    val compartment: Int,
    val connectionType: String, // "wifi", "ble", "manual"
    val deviceId: String = "MEDIBOX-001",
    val dateString: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "device_events")
data class DeviceEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: String = "MEDIBOX-001",
    val eventType: String, // "MEDICINE_TAKEN", "COMPARTMENT_OPENED", "COMPARTMENT_CLOSED", "BATTERY_UPDATE", "DOSE_MISSED", "HEARTBEAT"
    val compartment: Int,
    val medicineName: String = "",
    val dose: String = "",
    val connectionType: String, // "wifi", "ble"
    val payload: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val formattedTime: String
)

@Entity(tableName = "devices")
data class MediBoxDeviceEntity(
    @PrimaryKey val deviceId: String = "MEDIBOX-001",
    val deviceName: String = "Smart MediBox Pro (ESP32)",
    val status: String = "CONNECTED", // "CONNECTED", "STANDBY", "OFFLINE"
    val connectionType: String = "wifi", // "wifi", "ble"
    val batteryLevel: Int = 78,
    val temperatureC: Float = 23.8f,
    val signalStrengthDbm: Int = -58,
    val lidClosed: Boolean = true,
    val servoStatus: String = "READY",
    val firmwareVersion: String = "v2.4.1-esp32-idf",
    val lastSyncTime: String = "Just now",
    val lastSyncTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class AppNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String,
    val type: String, // "REMINDER", "STOCK", "MISSED", "TAKEN", "DEVICE", "INFO"
    val connectionType: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val formattedTime: String,
    val isRead: Boolean = false
)

@Entity(tableName = "medication_events")
data class MedicationEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val medicineId: String,
    val medicineName: String,
    val status: String, // "TAKEN", "MISSED", "SKIPPED"
    val compartment: Int,
    val actualTime: String,
    val connectionType: String, // "wifi", "ble", "manual"
    val timestamp: Long = System.currentTimeMillis()
)
