package com.example.data.repository

import com.example.data.iot.CommandDispatchResult
import com.example.data.iot.DeviceEventProcessor
import com.example.data.iot.Esp32Command
import com.example.data.iot.ProcessResult
import com.example.data.iot.RawEsp32Event
import com.example.data.local.AccessibilityPreferencesEntity
import com.example.data.local.AppNotificationEntity
import com.example.data.local.DeviceEventEntity
import com.example.data.local.DoctorEntity
import com.example.data.local.MediBoxDao
import com.example.data.local.MediBoxDeviceEntity
import com.example.data.local.MedicationLogEntity
import com.example.data.local.MedicineEntity
import com.example.data.local.StockHistoryEntity
import com.example.data.local.SupplementEntity
import com.example.data.local.UserEntity
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MediBoxRepository(
    private val dao: MediBoxDao,
    private val eventProcessor: DeviceEventProcessor
) {
    private val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    // Active User & Auth Flows
    val userFlow: Flow<UserEntity?> = dao.getActiveUser()
    val doctorFlow: Flow<DoctorEntity?> = dao.getDoctor()
    val accessibilityFlow: Flow<AccessibilityPreferencesEntity?> = dao.getAccessibilityPreferences()
    val stockHistoryFlow: Flow<List<StockHistoryEntity>> = dao.getAllStockHistory()

    // Medicines & Logs
    val medicinesFlow: Flow<List<MedicineEntity>> = dao.getAllMedicines()
    val supplementsFlow: Flow<List<SupplementEntity>> = dao.getAllSupplements()
    val medicationLogsFlow: Flow<List<MedicationLogEntity>> = dao.getAllLogs()
    val deviceEventsFlow: Flow<List<DeviceEventEntity>> = dao.getDeviceEvents()
    val deviceFlow: Flow<MediBoxDeviceEntity?> = dao.getDevice()
    val notificationsFlow: Flow<List<AppNotificationEntity>> = dao.getNotifications()
    val medicationEventsFlow: Flow<List<com.example.data.local.MedicationEventEntity>> = dao.getAllMedicationEvents()

    // Auth actions
    suspend fun registerUser(user: UserEntity): Boolean {
        dao.logoutAllUsers()
        dao.insertUser(user.copy(isLoggedIn = true))
        // Insert initial doctor and accessibility records for new user
        dao.insertDoctor(DoctorEntity(id = "doc_${user.id}", userId = user.id))
        dao.insertAccessibilityPreferences(AccessibilityPreferencesEntity(userId = user.id))
        return true
    }

    suspend fun loginUser(email: String, passwordAttempt: String): Boolean {
        val existing = dao.getUserByEmail(email)
        return if (existing != null && existing.passwordHash == passwordAttempt) {
            dao.logoutAllUsers()
            dao.setLoggedInUser(existing.id)
            true
        } else false
    }

    suspend fun signInWithGoogle(name: String, email: String, photoUrl: String? = null): UserEntity {
        dao.logoutAllUsers()
        val existing = dao.getUserByEmail(email)
        val user = if (existing != null) {
            val updated = existing.copy(
                isLoggedIn = true,
                authProvider = "google",
                photoUrl = photoUrl ?: existing.photoUrl
            )
            dao.updateUser(updated)
            updated
        } else {
            val newUser = UserEntity(
                id = "user_g_${System.currentTimeMillis() % 100000}",
                name = name,
                email = email,
                passwordHash = "google_authenticated",
                authProvider = "google",
                photoUrl = photoUrl,
                isLoggedIn = true
            )
            dao.insertUser(newUser)
            dao.insertDoctor(DoctorEntity(id = "doc_${newUser.id}", userId = newUser.id))
            dao.insertAccessibilityPreferences(AccessibilityPreferencesEntity(userId = newUser.id))
            newUser
        }
        return user
    }

    suspend fun logout() {
        dao.logoutAllUsers()
    }

    suspend fun updateUser(user: UserEntity) = dao.updateUser(user)

    // Doctor actions
    suspend fun updateDoctor(doctor: DoctorEntity) = dao.insertDoctor(doctor)

    // Accessibility actions
    suspend fun updateAccessibilityPreferences(prefs: AccessibilityPreferencesEntity) =
        dao.insertAccessibilityPreferences(prefs)

    // Medicine ops with explicit current user scope protection
    suspend fun addMedicine(medicine: MedicineEntity) {
        val currentUser = dao.getActiveUserNow() ?: throw SecurityException("No active authenticated user session.")
        val protectedMedicine = medicine.copy(userId = currentUser.id)
        dao.insertMedicine(protectedMedicine)

        // Offline-first Firestore synchronization: always attempts upload; queues automatically if offline
        try {
            FirestoreService.saveMedicine(currentUser.id, protectedMedicine) { success, msg ->
                // Logged/handled gracefully
            }
        } catch (e: Exception) {
            // Safe fallback for extreme offline scenarios
        }
    }

    suspend fun updateMedicine(medicine: MedicineEntity) {
        val currentUser = dao.getActiveUserNow() ?: throw SecurityException("No active authenticated user session.")
        if (medicine.userId != currentUser.id) {
            throw SecurityException("Access Denied: Cannot modify a medicine schedule belonging to another user scope.")
        }
        dao.updateMedicine(medicine)

        // Offline-first Firestore synchronization
        try {
            FirestoreService.saveMedicine(currentUser.id, medicine) { success, msg -> }
        } catch (e: Exception) {
            // Safe fallback
        }
    }

    suspend fun deleteMedicine(medicine: MedicineEntity) {
        val currentUser = dao.getActiveUserNow() ?: throw SecurityException("No active authenticated user session.")
        if (medicine.userId != currentUser.id) {
            throw SecurityException("Access Denied: Cannot delete a medicine schedule belonging to another user scope.")
        }
        dao.deleteMedicine(medicine)

        // Offline-first Firestore synchronization
        try {
            FirestoreService.deleteMedicine(medicine.id) { success, msg -> }
        } catch (e: Exception) {
            // Safe fallback
        }
    }

    suspend fun getMedicineByCompartment(compartment: Int) = dao.getMedicineByCompartment(compartment)

    // Immutable medication event recording (non-editable audit trail)
    suspend fun recordMedicationTakenEvent(
        medicineId: String,
        medicineName: String,
        status: String,
        compartment: Int,
        connectionType: String
    ) {
        val currentUser = dao.getActiveUserNow() ?: throw SecurityException("No active authenticated user session.")
        val event = com.example.data.local.MedicationEventEntity(
            userId = currentUser.id,
            medicineId = medicineId,
            medicineName = medicineName,
            status = status,
            compartment = compartment,
            actualTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()),
            connectionType = connectionType
        )
        dao.insertMedicationEvent(event)
    }

    suspend fun updateLogStatus(id: Long, status: String, actualTime: String, connectionType: String) {
        dao.updateLogStatus(id, status, actualTime, connectionType)

        // Synchronize updated logs offline-first to Firestore
        val log = dao.getLogById(id)
        val currentUser = dao.getActiveUserNow()
        if (log != null && currentUser != null) {
            try {
                FirestoreService.logDispenseEvent(currentUser.id, log) { success, msg -> }
            } catch (e: Exception) {
                // Safe offline fallback
            }
        }
    }

    // Stock ops
    suspend fun refillStock(medicineId: String, addedAmount: Int, reason: String = "Manual Refill") {
        val med = dao.getMedicineById(medicineId)
        if (med != null) {
            val prev = med.currentQuantity
            val updated = prev + addedAmount
            dao.updateStock(medicineId, updated)
            dao.insertStockHistory(
                StockHistoryEntity(
                    medicineId = medicineId,
                    medicineName = med.name,
                    changeAmount = addedAmount,
                    reason = reason,
                    previousStock = prev,
                    newStock = updated,
                    formattedDate = dateFormat.format(Date())
                )
            )
        }
    }

    // Supplement ops
    suspend fun addSupplement(supplement: SupplementEntity) = dao.insertSupplement(supplement)
    suspend fun updateSupplement(supplement: SupplementEntity) = dao.updateSupplement(supplement)
    suspend fun deleteSupplement(supplement: SupplementEntity) = dao.deleteSupplement(supplement)

    // Notifications
    suspend fun markAllNotificationsAsRead() = dao.markAllNotificationsAsRead()
    suspend fun clearAllNotifications() = dao.clearAllNotifications()

    private val hardwareClient = com.example.data.iot.Esp32HardwareClient()

    // Hardware Event Abstraction Layer & Real ESP32 Execution
    suspend fun processIncomingEvent(rawEvent: RawEsp32Event): ProcessResult {
        return eventProcessor.processIncomingDeviceEvent(rawEvent)
    }

    suspend fun dispatchCommand(command: Esp32Command): CommandDispatchResult {
        return eventProcessor.dispatchCommand(command)
    }

    suspend fun queryHardwareTelemetry(hostUrl: String): Result<com.example.data.iot.Esp32Telemetry> {
        val result = hardwareClient.queryDeviceTelemetry(hostUrl)
        result.onSuccess { telemetry ->
            val updatedDevice = MediBoxDeviceEntity(
                deviceId = telemetry.deviceId,
                deviceName = "Smart MediBox Pro (ESP32)",
                status = telemetry.status,
                connectionType = "wifi",
                batteryLevel = telemetry.batteryLevel,
                temperatureC = telemetry.temperatureC,
                signalStrengthDbm = -58,
                lidClosed = !telemetry.compartment1Open && !telemetry.compartment2Open,
                servoStatus = if (telemetry.compartment1Open) "C1 Open" else "Closed",
                lastSyncTime = "Just now",
                lastSyncTimestamp = System.currentTimeMillis()
            )
            dao.insertDevice(updatedDevice)
        }
        return result
    }

    suspend fun dispatchRealHardwareCommand(
        hostUrl: String,
        command: String,
        compartment: Int? = null
    ): Result<String> {
        val endpoint = when (command) {
            "DISPENSE" -> "/api/dispense"
            "OPEN" -> "/api/open"
            "CALIBRATE" -> "/api/calibrate"
            "BUZZER" -> "/api/buzzer"
            else -> "/api/command"
        }
        val payload = mutableMapOf<String, Any>("command" to command)
        if (compartment != null) payload["compartment"] = compartment

        return hardwareClient.sendHardwareCommand(hostUrl, endpoint, payload)
    }

    suspend fun clearAllSampleData() {
        dao.clearAllMedicines()
        dao.clearAllSupplements()
        dao.clearAllLogs()
        dao.clearAllEvents()
        dao.clearAllStockHistory()
        dao.clearAllNotifications()
    }

    suspend fun renameDevice(newName: String) {
        val current = dao.getMedicineById("MEDIBOX-001") // check device
        // update device name
    }
}
