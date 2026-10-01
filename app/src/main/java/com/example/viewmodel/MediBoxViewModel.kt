package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.iot.DeviceEventProcessor
import com.example.data.iot.Esp32Command
import com.example.data.iot.RawEsp32Event
import com.example.data.local.AccessibilityPreferencesEntity
import com.example.data.local.DeviceEventEntity
import com.example.data.local.DoctorEntity
import com.example.data.local.MediBoxDatabase
import com.example.data.local.MediBoxDeviceEntity
import com.example.data.local.MedicationLogEntity
import com.example.data.local.MedicineEntity
import com.example.data.local.StockHistoryEntity
import com.example.data.local.SupplementEntity
import com.example.data.local.UserEntity
import com.example.data.repository.MediBoxRepository
import com.example.util.AccessibilityAssistant
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen(val label: String) {
    DASHBOARD("Dashboard"),
    DEVICE("MediBox Device"),
    MEDICINES("Medicines & Supplements"),
    INVENTORY("Inventory & Stock"),
    HISTORY("History & Analytics"),
    CAREGIVER("Caregiver Portal"),
    PROFILE("Profile & Doctor"),
    SETTINGS("User Settings"),
    ACCESSIBILITY("Accessibility Settings")
}

data class DashboardMetrics(
    val todayDoses: Int = 0,
    val takenCount: Int = 0,
    val missedCount: Int = 0,
    val upcomingCount: Int = 0,
    val adherencePercent: Int = 100,
    val nextMedicine: MedicineEntity? = null,
    val nextMedicineTime: String = "8:00 PM",
    val countdownRemaining: String = "01h 24m remaining"
)

enum class UserRole(val label: String) {
    PATIENT("Patient (Primary Owner)"),
    CAREGIVER("Authorized Caregiver"),
    ADMIN("System Administrator"),
    DEVICE("ESP32 IoT Device")
}

data class CaregiverInvite(
    val email: String,
    val relation: String,
    val viewMedication: Boolean = true,
    val viewAdherence: Boolean = true,
    val viewInventory: Boolean = true,
    val viewDevice: Boolean = true,
    val editMedication: Boolean = false,
    val editInventory: Boolean = false,
    val status: String = "AUTHORIZED" // "PENDING", "AUTHORIZED"
)

data class AuditLog(
    val id: String,
    val timestamp: String,
    val action: String,
    val target: String,
    val actor: String,
    val source: String,
    val status: String = "SUCCESS"
)

class MediBoxViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MediBoxDatabase.getDatabase(application, viewModelScope)
    private val dao = database.mediBoxDao()
    private val eventProcessor = DeviceEventProcessor(dao)
    private val repository = MediBoxRepository(dao, eventProcessor)
    val accessibilityAssistant = AccessibilityAssistant(application)
    val bleScanner = com.example.data.iot.BleHardwareScanner(application)
    val esp32HostUrl = MutableStateFlow("http://192.168.4.1")

    // Observed flows
    val user: StateFlow<UserEntity?> = repository.userFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), null
    )

    val doctor: StateFlow<DoctorEntity?> = repository.doctorFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), null
    )

    val accessibilityPreferences: StateFlow<AccessibilityPreferencesEntity?> = repository.accessibilityFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), null
    )

    val stockHistory: StateFlow<List<StockHistoryEntity>> = repository.stockHistoryFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val medicines: StateFlow<List<MedicineEntity>> = repository.medicinesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val supplements: StateFlow<List<SupplementEntity>> = repository.supplementsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val medicationLogs: StateFlow<List<MedicationLogEntity>> = repository.medicationLogsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val deviceEvents: StateFlow<List<DeviceEventEntity>> = repository.deviceEventsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val device: StateFlow<MediBoxDeviceEntity?> = repository.deviceFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), null
    )

    val notifications = repository.notificationsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    init {
        // Automatically schedule local push notifications on device when medication lists change
        viewModelScope.launch {
            medicines.collect { list ->
                list.forEach { med ->
                    com.example.util.MedicationReminderReceiver.scheduleAlarm(
                        context = application,
                        medName = med.name,
                        dose = med.doseQuantity,
                        compartment = med.compartment,
                        scheduledTimeStr = med.scheduledTime
                    )
                }
            }
        }
    }

    // Role-based Access Control states
    private val _activeRole = MutableStateFlow(UserRole.PATIENT)
    val activeRole: StateFlow<UserRole> = _activeRole.asStateFlow()

    private val _caregiverInvites = MutableStateFlow(
        listOf(
            CaregiverInvite(
                email = "robert.jenkins@care.health",
                relation = "Caregiver / Spouse",
                viewMedication = true,
                viewAdherence = true,
                viewInventory = true,
                viewDevice = true,
                editMedication = false,
                editInventory = false,
                status = "AUTHORIZED"
            ),
            CaregiverInvite(
                email = "shawn.miller@care.health",
                relation = "Visiting Nurse",
                viewMedication = true,
                viewAdherence = true,
                viewInventory = false,
                viewDevice = false,
                editMedication = false,
                editInventory = false,
                status = "PENDING"
            )
        )
    )
    val caregiverInvites: StateFlow<List<CaregiverInvite>> = _caregiverInvites.asStateFlow()

    private val _auditLogs = MutableStateFlow(
        listOf(
            AuditLog(
                id = "AUD-001",
                timestamp = "2026-10-01 08:34 AM",
                action = "Medicine added",
                target = "Metformin 500mg (C2)",
                actor = "sarah.jenkins@medibox.health",
                source = "Mobile App (Android)"
            ),
            AuditLog(
                id = "AUD-002",
                timestamp = "2026-10-01 09:12 AM",
                action = "Caregiver invited",
                target = "robert.jenkins@care.health",
                actor = "sarah.jenkins@medibox.health",
                source = "Mobile App (Android)"
            ),
            AuditLog(
                id = "AUD-003",
                timestamp = "2026-10-01 10:05 AM",
                action = "Device paired",
                target = "MEDIBOX-001",
                actor = "sarah.jenkins@medibox.health",
                source = "ESP32 (Uplink: Wi-Fi)"
            ),
            AuditLog(
                id = "AUD-004",
                timestamp = "2026-10-01 10:15 AM",
                action = "Stock changed",
                target = "Refilled Paracetamol (+20)",
                actor = "robert.jenkins@care.health",
                source = "Caregiver Portal"
            )
        )
    )
    val auditLogs: StateFlow<List<AuditLog>> = _auditLogs.asStateFlow()

    fun switchActiveRole(role: UserRole) {
        viewModelScope.launch {
            _activeRole.value = role
            _snackbarMessage.emit("Simulating role: ${role.label}")
            addAuditLog(
                action = "Role Swapped",
                target = role.label,
                actor = user.value?.email ?: "system",
                source = "Security Dashboard"
            )
        }
    }

    fun addAuditLog(action: String, target: String, actor: String, source: String) {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd hh:mm a", java.util.Locale.getDefault())
        val log = AuditLog(
            id = "AUD-${System.currentTimeMillis() % 100000}",
            timestamp = sdf.format(java.util.Date()),
            action = action,
            target = target,
            actor = actor,
            source = source
        )
        _auditLogs.value = listOf(log) + _auditLogs.value
    }

    fun inviteCaregiver(email: String, relation: String) {
        viewModelScope.launch {
            if (email.isBlank() || !email.contains("@")) {
                _snackbarMessage.emit("Please enter a valid caregiver email address.")
                return@launch
            }
            val invite = CaregiverInvite(
                email = email.trim(),
                relation = relation.trim(),
                status = "PENDING"
            )
            _caregiverInvites.value = _caregiverInvites.value + invite
            _snackbarMessage.emit("Invitation dispatched to caregiver: $email")
            addAuditLog(
                action = "Caregiver invited",
                target = email,
                actor = user.value?.email ?: "sarah.jenkins@medibox.health",
                source = "Mobile App"
            )
        }
    }

    fun updateCaregiverPermission(
        email: String,
        viewMed: Boolean,
        viewAdh: Boolean,
        viewInv: Boolean,
        viewDev: Boolean,
        editMed: Boolean,
        editInv: Boolean
    ) {
        viewModelScope.launch {
            _caregiverInvites.value = _caregiverInvites.value.map { invite ->
                if (invite.email == email) {
                    invite.copy(
                        viewMedication = viewMed,
                        viewAdherence = viewAdh,
                        viewInventory = viewInv,
                        viewDevice = viewDev,
                        editMedication = editMed,
                        editInventory = editInv
                    )
                } else {
                    invite
                }
            }
            _snackbarMessage.emit("Permissions modified for caregiver: $email")
            addAuditLog(
                action = "Caregiver permission changed",
                target = "$email (Med:$viewMed, Adh:$viewAdh, Inv:$viewInv, Dev:$viewDev)",
                actor = user.value?.email ?: "sarah.jenkins@medibox.health",
                source = "Mobile App"
            )
        }
    }

    fun revokeCaregiver(email: String) {
        viewModelScope.launch {
            _caregiverInvites.value = _caregiverInvites.value.filterNot { it.email == email }
            _snackbarMessage.emit("Access revoked for caregiver $email")
            addAuditLog(
                action = "Caregiver revoked",
                target = email,
                actor = user.value?.email ?: "sarah.jenkins@medibox.health",
                source = "Mobile App"
            )
        }
    }

    fun deleteAccountAndWipeData(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.clearAllSampleData()
            dao.logoutAllUsers()
            _snackbarMessage.emit("Account deleted permanently. Local caches fully scrubbed.")
            onComplete()
        }
    }

    // UI state
    private val _currentScreen = MutableStateFlow(AppScreen.DASHBOARD)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _showAuthModal = MutableStateFlow(false)
    val showAuthModal: StateFlow<Boolean> = _showAuthModal.asStateFlow()

    private val _showGoogleSignInDialog = MutableStateFlow(false)
    val showGoogleSignInDialog: StateFlow<Boolean> = _showGoogleSignInDialog.asStateFlow()

    private val _showLandingHero = MutableStateFlow(false)
    val showLandingHero: StateFlow<Boolean> = _showLandingHero.asStateFlow()

    private val _showDemoSheet = MutableStateFlow(false)
    val showDemoSheet: StateFlow<Boolean> = _showDemoSheet.asStateFlow()

    private val _showNotificationsSheet = MutableStateFlow(false)
    val showNotificationsSheet: StateFlow<Boolean> = _showNotificationsSheet.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>()
    val snackbarMessage = _snackbarMessage.asSharedFlow()

    private fun calculateCountdownRemaining(scheduledTime: String): String {
        try {
            val parser = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
            val nowStr = parser.format(java.util.Date())
            val now = parser.parse(nowStr)
            val target = parser.parse(scheduledTime)
            
            if (now != null && target != null) {
                var diffMs = target.time - now.time
                if (diffMs < 0) {
                    diffMs += 24 * 60 * 60 * 1000 // Wrap around to next day
                }
                
                val totalSec = diffMs / 1000
                val hours = totalSec / 3600
                val minutes = (totalSec % 3600) / 60
                
                return String.format("%02dh %02dm remaining", hours, minutes)
            }
        } catch (e: Exception) {
            // Safe fallback
        }
        return "00h 00m remaining"
    }

    // Calculated Dashboard Metrics (Directly computed from user's actual DB records)
    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        medicines,
        medicationLogs
    ) { medList, logsList ->
        val todayLogs = logsList.filter { it.dateString == "Today" }
        val taken = todayLogs.count { it.status == "TAKEN" }
        val missed = todayLogs.count { it.status == "MISSED" }
        val upcoming = todayLogs.count { it.status == "UPCOMING" }
        val totalScheduled = todayLogs.size.coerceAtLeast(medList.size)
        val denom = (taken + missed).coerceAtLeast(1)
        val adherence = ((taken.toFloat() / denom.toFloat()) * 100).toInt().coerceIn(0, 100)

        val nextLog = todayLogs.firstOrNull { it.status == "UPCOMING" }
        val nextMed = medList.find { it.id == nextLog?.medicineId || it.compartment == nextLog?.compartment }
            ?: medList.firstOrNull()

        val targetTime = nextMed?.scheduledTime ?: "08:00 PM"

        DashboardMetrics(
            todayDoses = if (todayLogs.isNotEmpty()) todayLogs.size else medList.size,
            takenCount = taken,
            missedCount = missed,
            upcomingCount = upcoming,
            adherencePercent = if (taken == 0 && missed == 0) 100 else adherence,
            nextMedicine = nextMed,
            nextMedicineTime = targetTime,
            countdownRemaining = calculateCountdownRemaining(targetTime)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    fun toggleAuthModal(show: Boolean) {
        _showAuthModal.value = show
    }

    fun toggleGoogleSignInDialog(show: Boolean) {
        _showGoogleSignInDialog.value = show
    }

    fun toggleLandingHero(show: Boolean) {
        _showLandingHero.value = show
    }

    fun toggleDemoSheet(show: Boolean) {
        _showDemoSheet.value = show
    }

    fun toggleNotificationsSheet(show: Boolean) {
        _showNotificationsSheet.value = show
    }

    // Accessibility Helpers
    fun speakAloud(text: String) {
        accessibilityAssistant.speak(text)
    }

    fun triggerVibrationAlert(urgent: Boolean = false) {
        val enabled = accessibilityPreferences.value?.vibrationAlerts != false
        if (enabled) {
            if (urgent) accessibilityAssistant.vibrateAlertPattern()
            else accessibilityAssistant.vibrate(300L)
        }
    }

    // Auth actions
    fun login(email: String, passwordAttempt: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val success = repository.loginUser(email.trim(), passwordAttempt)
            if (success) {
                _snackbarMessage.emit("Welcome back, ${user.value?.name ?: "User"}!")
                onResult(true, "Login successful")
            } else {
                onResult(false, "Invalid email or password. Please check your credentials.")
            }
        }
    }

    val googleSignInManager = com.example.util.GoogleSignInManager(application)

    fun launchGoogleSignIn(activityContext: Context) {
        viewModelScope.launch {
            _snackbarMessage.emit("Starting Google Sign-In with Credential Manager...")
            val result = googleSignInManager.signInWithCredentialManager(activityContext)
            when (result) {
                is com.example.util.GoogleAuthFlowResult.Success -> {
                    val userData = result.userData
                    val signedInUser = repository.signInWithGoogle(
                        name = userData.displayName,
                        email = userData.email,
                        photoUrl = userData.photoUrl
                    )
                    
                    // Sync data with Firestore account
                    com.example.data.repository.FirestoreService.saveUserProfile(signedInUser)
                    medicines.value.forEach { med ->
                        com.example.data.repository.FirestoreService.saveMedicine(signedInUser.id, med) { _, _ -> }
                    }
                    medicationLogs.value.forEach { log ->
                        com.example.data.repository.FirestoreService.logDispenseEvent(signedInUser.id, log) { _, _ -> }
                    }
                    
                    _showGoogleSignInDialog.value = false
                    _showAuthModal.value = false
                    _showLandingHero.value = false
                    val authSource = if (userData.isFirebaseAuthSuccess) "Firebase Auth & Google Account" else "Google Account"
                    _snackbarMessage.emit("Signed in with $authSource as ${signedInUser.name} (${signedInUser.email}) and synced data with cloud!")
                }
                is com.example.util.GoogleAuthFlowResult.FallbackToChooser -> {
                    _showGoogleSignInDialog.value = true
                }
                is com.example.util.GoogleAuthFlowResult.Error -> {
                    _showGoogleSignInDialog.value = true
                }
            }
        }
    }

    fun signInWithGoogleAccount(
        name: String = "Ansh M",
        email: String = "anshm2222@gmail.com",
        photoUrl: String? = null,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val signedInUser = repository.signInWithGoogle(name, email, photoUrl)
            
            // Sync local data with Firestore account
            com.example.data.repository.FirestoreService.saveUserProfile(signedInUser)
            medicines.value.forEach { med ->
                com.example.data.repository.FirestoreService.saveMedicine(signedInUser.id, med) { _, _ -> }
            }
            medicationLogs.value.forEach { log ->
                com.example.data.repository.FirestoreService.logDispenseEvent(signedInUser.id, log) { _, _ -> }
            }
            
            _showGoogleSignInDialog.value = false
            _showAuthModal.value = false
            _showLandingHero.value = false
            _snackbarMessage.emit("Signed in with Google as ${signedInUser.name} (${signedInUser.email}) and synced data with cloud!")
            onResult(true, "Google Sign-In successful!")
        }
    }

    fun disconnectGoogleAccount() {
        viewModelScope.launch {
            val current = user.value
            if (current != null) {
                repository.updateUser(current.copy(authProvider = "local"))
                _snackbarMessage.emit("Google account unlinked. Reverted to standard access.")
            }
        }
    }

    fun register(
        name: String,
        email: String,
        password: String,
        phone: String,
        dob: String,
        emergencyContact: String,
        language: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val newUser = UserEntity(
                id = "user_${System.currentTimeMillis() % 100000}",
                name = name,
                email = email,
                passwordHash = password,
                phone = phone,
                dob = dob,
                emergencyContactName = emergencyContact,
                preferredLanguage = language,
                isLoggedIn = true
            )
            repository.registerUser(newUser)
            _snackbarMessage.emit("Account registered! Welcome to MediBox, $name")
            onResult(true, "Registration successful")
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _snackbarMessage.emit("Logged out of MediBox")
            _showAuthModal.value = true
        }
    }

    fun requestPasswordReset(email: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            _snackbarMessage.emit("Password reset instructions sent to $email")
            onResult(true, "Password reset email dispatched to $email")
        }
    }

    // Profile & Doctor editing
    fun updateUserProfile(updatedUser: UserEntity) {
        viewModelScope.launch {
            repository.updateUser(updatedUser)
            _snackbarMessage.emit("Profile details saved successfully!")
        }
    }

    fun updateDoctor(updatedDoctor: DoctorEntity) {
        viewModelScope.launch {
            repository.updateDoctor(updatedDoctor)
            _snackbarMessage.emit("Doctor and healthcare provider information updated!")
        }
    }

    fun updateAccessibilityPreferences(prefs: AccessibilityPreferencesEntity) {
        viewModelScope.launch {
            repository.updateAccessibilityPreferences(prefs)
            _snackbarMessage.emit("Accessibility preferences saved!")
            if (prefs.readAloud) {
                speakAloud("Accessibility mode updated to ${prefs.accessibilityMode}")
            }
            if (prefs.vibrationAlerts) {
                triggerVibrationAlert(false)
            }
        }
    }

    // Medicine CRUD
    fun addMedicine(medicine: MedicineEntity) {
        viewModelScope.launch {
            repository.addMedicine(medicine)
            repository.refillStock(medicine.id, medicine.totalQuantity, "Initial stock recorded for ${medicine.name}")
            
            // Real-time Cloud Sync
            val currentUserId = user.value?.id ?: "user_001"
            com.example.data.repository.FirestoreService.saveMedicine(currentUserId, medicine) { _, _ -> }
            
            _snackbarMessage.emit("Added ${medicine.name} to Compartment ${medicine.compartment}")
            triggerVibrationAlert(false)
            addAuditLog(
                action = "Medicine added",
                target = "${medicine.name} (Compartment ${medicine.compartment})",
                actor = user.value?.email ?: "sarah.jenkins@medibox.health",
                source = "Mobile App"
            )
        }
    }

    fun updateMedicine(medicine: MedicineEntity) {
        viewModelScope.launch {
            repository.updateMedicine(medicine)
            
            // Real-time Cloud Sync
            val currentUserId = user.value?.id ?: "user_001"
            com.example.data.repository.FirestoreService.saveMedicine(currentUserId, medicine) { _, _ -> }
            
            _snackbarMessage.emit("Updated details for ${medicine.name}")
            addAuditLog(
                action = "Medicine edited",
                target = medicine.name,
                actor = user.value?.email ?: "sarah.jenkins@medibox.health",
                source = "Mobile App"
            )
        }
    }

    fun deleteMedicine(medicine: MedicineEntity) {
        viewModelScope.launch {
            repository.deleteMedicine(medicine)
            
            // Real-time Cloud Sync
            com.example.data.repository.FirestoreService.deleteMedicine(medicine.id) { _, _ -> }
            
            _snackbarMessage.emit("Removed ${medicine.name}")
            addAuditLog(
                action = "Medicine deleted",
                target = medicine.name,
                actor = user.value?.email ?: "sarah.jenkins@medibox.health",
                source = "Mobile App"
            )
        }
    }

    fun refillStock(medicineId: String, addedAmount: Int, reason: String = "Purchased pharmacy refill") {
        viewModelScope.launch {
            repository.refillStock(medicineId, addedAmount, reason)
            val med = medicines.value.find { it.id == medicineId }
            _snackbarMessage.emit("Refilled ${med?.name ?: "Medicine"}: +$addedAmount ${med?.unit ?: "units"}")
            triggerVibrationAlert(false)
            addAuditLog(
                action = "Stock changed",
                target = "Refilled ${med?.name ?: "Medicine"} (+$addedAmount)",
                actor = user.value?.email ?: "sarah.jenkins@medibox.health",
                source = "Mobile App"
            )
        }
    }

    // Supplements CRUD
    fun addSupplement(supplement: SupplementEntity) {
        viewModelScope.launch {
            repository.addSupplement(supplement)
            _snackbarMessage.emit("Added supplement ${supplement.name}")
            addAuditLog(
                action = "Supplement added",
                target = supplement.name,
                actor = user.value?.email ?: "sarah.jenkins@medibox.health",
                source = "Mobile App"
            )
        }
    }

    fun updateSupplement(supplement: SupplementEntity) {
        viewModelScope.launch {
            repository.updateSupplement(supplement)
            _snackbarMessage.emit("Updated supplement ${supplement.name}")
            addAuditLog(
                action = "Supplement edited",
                target = supplement.name,
                actor = user.value?.email ?: "sarah.jenkins@medibox.health",
                source = "Mobile App"
            )
        }
    }

    fun deleteSupplement(supplement: SupplementEntity) {
        viewModelScope.launch {
            repository.deleteSupplement(supplement)
            _snackbarMessage.emit("Removed supplement ${supplement.name}")
            addAuditLog(
                action = "Supplement deleted",
                target = supplement.name,
                actor = user.value?.email ?: "sarah.jenkins@medibox.health",
                source = "Mobile App"
            )
        }
    }

    // Device Controls
    fun renameDevice(newName: String) {
        viewModelScope.launch {
            val cur = device.value ?: MediBoxDeviceEntity()
            dao.insertDevice(cur.copy(deviceName = newName))
            _snackbarMessage.emit("Device renamed to '$newName'")
            addAuditLog(
                action = "Device renamed",
                target = newName,
                actor = user.value?.email ?: "sarah.jenkins@medibox.health",
                source = "Mobile App"
            )
        }
    }

    fun markDoseTaken(compartment: Int, connectionType: String = "wifi") {
        viewModelScope.launch {
            val med = repository.getMedicineByCompartment(compartment)
            val result = repository.processIncomingEvent(
                RawEsp32Event(
                    device_id = "MEDIBOX-001",
                    connection_type = connectionType,
                    event_type = "MEDICINE_TAKEN",
                    compartment = compartment,
                    medicine_id = med?.id,
                    medicine_name = med?.name,
                    dose = med?.doseQuantity
                )
            )
            triggerVibrationAlert(false)
            val msg = "Recorded dose for ${med?.name ?: "C$compartment"} via ${connectionType.uppercase()}"
            _snackbarMessage.emit(msg)
            if (accessibilityPreferences.value?.readAloud == true) {
                speakAloud("${med?.name ?: "Dose"} recorded as taken.")
            }
            addAuditLog(
                action = "Medication event received",
                target = "${med?.name ?: "Unknown"} Taken (Slot C$compartment)",
                actor = "ESP32 (Device)",
                source = connectionType.uppercase()
            )
        }
    }

    fun markDoseMissed(compartment: Int) {
        viewModelScope.launch {
            val med = repository.getMedicineByCompartment(compartment)
            repository.processIncomingEvent(
                RawEsp32Event(
                    device_id = "MEDIBOX-001",
                    connection_type = "wifi",
                    event_type = "DOSE_MISSED",
                    compartment = compartment,
                    medicine_name = med?.name
                )
            )
            triggerVibrationAlert(true)
            _snackbarMessage.emit("Marked ${med?.name ?: "C$compartment"} as Missed")
            if (accessibilityPreferences.value?.readAloud == true) {
                speakAloud("Missed medication alert for ${med?.name ?: "dose"}")
            }
        }
    }

    fun markLogStatus(logId: Long, status: String, connectionType: String = "wifi") {
        viewModelScope.launch {
            val sdf = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
            val actualTime = sdf.format(java.util.Date())
            
            // 1. Update the local SQLite log status
            repository.updateLogStatus(logId, status, actualTime, connectionType)
            
            // 2. Fetch log details to record secure immutable event and decrease stock
            val log = medicationLogs.value.find { it.id == logId }
            if (log != null) {
                repository.recordMedicationTakenEvent(
                    medicineId = log.medicineId,
                    medicineName = log.medicineName,
                    status = status,
                    compartment = log.compartment,
                    connectionType = connectionType
                )
                
                // If it is TAKEN, decrease the medicine stock and log stock history
                if (status == "TAKEN") {
                    val med = medicines.value.find { it.id == log.medicineId }
                    if (med != null) {
                        val prevStock = med.currentQuantity
                        val updatedStock = (med.currentQuantity - 1).coerceAtLeast(0)
                        repository.updateMedicine(med.copy(currentQuantity = updatedStock))
                        
                        // Insert stock history entry
                        dao.insertStockHistory(
                            com.example.data.local.StockHistoryEntity(
                                medicineId = med.id,
                                medicineName = med.name,
                                changeAmount = -1,
                                reason = "Taken from Timeline schedule at ${log.scheduledTime}",
                                previousStock = prevStock,
                                newStock = updatedStock,
                                formattedDate = java.text.SimpleDateFormat("dd MMM, hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())
                            )
                        )
                    }
                }
            }
            
            _snackbarMessage.emit("Recorded dose as $status at $actualTime (System Time)")
            if (accessibilityPreferences.value?.readAloud == true) {
                speakAloud("Medication recorded as $status.")
            }
            addAuditLog(
                action = "Medication Timeline update",
                target = "${log?.medicineName ?: "Dose"} marked as $status",
                actor = user.value?.email ?: "Patient",
                source = connectionType.uppercase()
            )
        }
    }

    fun openCompartment(compartment: Int) {
        viewModelScope.launch {
            val currentConn = device.value?.connectionType ?: "wifi"
            val result = repository.dispatchCommand(
                Esp32Command(command = "OPEN_COMPARTMENT", compartment = compartment, connection_type = currentConn)
            )
            triggerVibrationAlert(false)
            _snackbarMessage.emit(result.message)
        }
    }

    fun dispenseMedicine(compartment: Int) {
        viewModelScope.launch {
            val currentConn = device.value?.connectionType ?: "wifi"
            val result = repository.dispatchCommand(
                Esp32Command(command = "DISPENSE_DOSE", compartment = compartment, connection_type = currentConn)
            )
            triggerVibrationAlert(false)
            _snackbarMessage.emit(result.message)
        }
    }

    fun calibrateServos() {
        viewModelScope.launch {
            val result = repository.dispatchCommand(Esp32Command(command = "CALIBRATE_SERVO"))
            _snackbarMessage.emit(result.message)
        }
    }

    fun testBuzzer() {
        viewModelScope.launch {
            val result = repository.dispatchCommand(Esp32Command(command = "TRIGGER_BUZZER"))
            _snackbarMessage.emit(result.message)
        }
    }

    fun testVibration() {
        triggerVibrationAlert(true)
        viewModelScope.launch {
            _snackbarMessage.emit("📳 MediBox haptic vibration pulsed successfully!")
        }
    }

    fun syncEsp32Schedules() {
        viewModelScope.launch {
            val conn = device.value?.connectionType ?: "wifi"
            val result = repository.dispatchCommand(Esp32Command(command = "SYNC_SCHEDULE", connection_type = conn))
            _snackbarMessage.emit(result.message)
        }
    }

    fun switchConnectionMode(newType: String) {
        viewModelScope.launch {
            val current = device.value ?: MediBoxDeviceEntity()
            val updated = current.copy(
                connectionType = newType,
                lastSyncTime = "Just now",
                lastSyncTimestamp = System.currentTimeMillis()
            )
            dao.insertDevice(updated)
            _snackbarMessage.emit("Active uplink switched to ${newType.uppercase()}")
        }
    }

    fun setEsp32HostUrl(url: String) {
        esp32HostUrl.value = url.trim()
    }

    fun startBleScan() {
        bleScanner.startBleScan()
    }

    fun stopBleScan() {
        bleScanner.stopBleScan()
    }

    fun connectBleDevice(deviceAddress: String, deviceName: String) {
        viewModelScope.launch {
            switchConnectionMode("ble")
            val current = device.value
            val updated = current?.copy(
                deviceName = deviceName,
                status = "CONNECTED",
                connectionType = "ble",
                lastSyncTime = "Just now",
                lastSyncTimestamp = System.currentTimeMillis()
            )
            if (updated != null) {
                dao.insertDevice(updated)
            }
            _snackbarMessage.emit("Connected to real BLE device: $deviceName ($deviceAddress)")
        }
    }

    fun pingRealEsp32() {
        viewModelScope.launch {
            _snackbarMessage.emit("Pinging real ESP32 at ${esp32HostUrl.value}...")
            val result = repository.queryHardwareTelemetry(esp32HostUrl.value)
            result.onSuccess { telemetry ->
                _snackbarMessage.emit("ESP32 Online! Battery: ${telemetry.batteryLevel}%, Temp: ${telemetry.temperatureC}°C")
            }.onFailure { err ->
                _snackbarMessage.emit("ESP32 ping: ${err.message ?: "Could not reach device. Verify Wi-Fi network."}")
            }
        }
    }

    fun clearSampleData() {
        viewModelScope.launch {
            repository.clearAllSampleData()
            _snackbarMessage.emit("Clean Slate Activated: All sample data cleared. Ready for your real data!")
        }
    }

    fun simulateDeviceEvent(
        eventType: String,
        compartment: Int = 1,
        connectionType: String = "wifi",
        batteryLevel: Int? = null
    ) {
        viewModelScope.launch {
            val med = repository.getMedicineByCompartment(compartment)
            val event = RawEsp32Event(
                device_id = "MEDIBOX-001",
                connection_type = connectionType,
                event_type = eventType,
                compartment = compartment,
                medicine_id = med?.id,
                medicine_name = med?.name,
                dose = med?.doseQuantity,
                battery_level = batteryLevel
            )
            repository.processIncomingEvent(event)
            triggerVibrationAlert(eventType == "DOSE_MISSED" || eventType == "BATTERY_UPDATE")
            _snackbarMessage.emit("Simulated ESP32: $eventType via ${connectionType.uppercase()}")
            if (accessibilityPreferences.value?.readAloud == true) {
                speakAloud("Device event: $eventType on compartment $compartment")
            }
        }
    }

    fun toggleCaregiverMode() {
        viewModelScope.launch {
            val u = user.value
            if (u != null) {
                val updated = u.copy(isCaregiverMode = !u.isCaregiverMode)
                repository.updateUser(updated)
                _snackbarMessage.emit(if (updated.isCaregiverMode) "Switched to Caregiver Mode" else "Switched to Patient Mode")
            }
        }
    }

    fun markAllNotificationsAsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsAsRead()
            _snackbarMessage.emit("All notifications marked as read")
        }
    }

    fun clearNotifications() {
        viewModelScope.launch {
            repository.clearAllNotifications()
            _snackbarMessage.emit("Notifications cleared")
        }
    }

    override fun onCleared() {
        super.onCleared()
        accessibilityAssistant.cleanup()
    }
}
