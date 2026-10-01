package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        DoctorEntity::class,
        AccessibilityPreferencesEntity::class,
        StockHistoryEntity::class,
        MedicineEntity::class,
        SupplementEntity::class,
        MedicationLogEntity::class,
        DeviceEventEntity::class,
        MediBoxDeviceEntity::class,
        AppNotificationEntity::class,
        MedicationEventEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class MediBoxDatabase : RoomDatabase() {
    abstract fun mediBoxDao(): MediBoxDao

    companion object {
        @Volatile
        private var INSTANCE: MediBoxDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): MediBoxDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MediBoxDatabase::class.java,
                    "medibox_database"
                )
                    .addCallback(MediBoxDatabaseCallback(scope))
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class MediBoxDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateInitialData(database.mediBoxDao())
                }
            }
        }

        override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
            super.onDestructiveMigration(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateInitialData(database.mediBoxDao())
                }
            }
        }

        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    try {
                        val existingUser = database.mediBoxDao().getUserById("user_001")
                        if (existingUser == null) {
                            populateInitialData(database.mediBoxDao())
                        }
                    } catch (ignored: Exception) {
                    }
                }
            }
        }

        suspend fun populateInitialData(dao: MediBoxDao) {
            // Seed Real User (Ansh M)
            val user = UserEntity(
                id = "user_001",
                name = "Ansh M",
                email = "anshm2222@gmail.com",
                passwordHash = "password123",
                phone = "+1 (555) 234-5678",
                dob = "1998-05-20",
                address = "742 Innovation Way, Tech Park, Springfield",
                emergencyContactName = "Dr. Robert Jenkins",
                emergencyContactPhone = "+1 (555) 234-5678",
                emergencyRelationship = "Physician / Caregiver",
                emergencySecondaryPhone = "+1 (555) 890-1234",
                emergencyNotes = "No known drug allergies. Blood type O+.",
                preferredLanguage = "English",
                timezone = "UTC-7",
                authProvider = "google",
                photoUrl = null,
                isLoggedIn = true,
                isCaregiverMode = false,
                caregiverName = "Dr. Robert Jenkins",
                caregiverContact = "+1 (555) 234-5678"
            )
            dao.insertUser(user)

            // Seed Doctor / Healthcare Provider
            val doctor = DoctorEntity(
                id = "doc_001",
                userId = "user_001",
                doctorName = "Dr. Rahul Sharma",
                specialty = "Cardiologist",
                phone = "+1 (555) 345-6789",
                email = "dr.sharma@cityhospital.org",
                hospitalClinic = "City General Hospital & Cardiology Center",
                clinicPhone = "+1 (555) 345-0000",
                address = "742 Medical Center Blvd, Suite 300, Springfield",
                notes = "Primary cardiology physician. Consult for blood pressure and cholesterol management."
            )
            dao.insertDoctor(doctor)

            // Seed Accessibility Preferences
            val accessibility = AccessibilityPreferencesEntity(
                userId = "user_001",
                accessibilityMode = "STANDARD",
                largeText = false,
                highContrast = false,
                readAloud = false,
                vibrationAlerts = true,
                reduceAnimations = false,
                keyboardNavigation = false
            )
            dao.insertAccessibilityPreferences(accessibility)

            // Seed Device
            val device = MediBoxDeviceEntity(
                deviceId = "MEDIBOX-001",
                deviceName = "Smart MediBox Pro (ESP32)",
                status = "CONNECTED",
                connectionType = "wifi",
                batteryLevel = 78,
                temperatureC = 23.8f,
                signalStrengthDbm = -58,
                lidClosed = true,
                servoStatus = "READY",
                firmwareVersion = "v2.4.1-esp32-idf",
                lastSyncTime = "2 minutes ago",
                lastSyncTimestamp = System.currentTimeMillis() - 120_000
            )
            dao.insertDevice(device)

            // Seed Medicines (Prescriptions)
            val medicines = listOf(
                MedicineEntity(
                    id = "MED001",
                    name = "Paracetamol",
                    type = "Tablet",
                    brandName = "Panadol / Tylenol",
                    genericName = "Acetaminophen",
                    strength = "500 mg",
                    doseQuantity = "1 tablet",
                    unit = "tablets",
                    frequency = "Twice daily",
                    scheduledTime = "08:00 PM",
                    scheduleTimes = "08:00 AM, 08:00 PM",
                    dailyUsage = 2,
                    startDate = "2026-09-01",
                    endDate = "2026-10-31",
                    totalQuantity = 30,
                    currentQuantity = 14,
                    lowStockThreshold = 5,
                    beforeAfterFood = "After food",
                    instructions = "Take with a full glass of water. Relieves fever & mild pain.",
                    compartment = 1
                ),
                MedicineEntity(
                    id = "MED002",
                    name = "Amoxicillin",
                    type = "Capsule",
                    brandName = "Amoxil",
                    genericName = "Amoxicillin Trihydrate",
                    strength = "250 mg",
                    doseQuantity = "1 capsule",
                    unit = "capsules",
                    frequency = "Every 8 hours",
                    scheduledTime = "01:00 PM",
                    scheduleTimes = "07:00 AM, 01:00 PM, 09:00 PM",
                    dailyUsage = 3,
                    startDate = "2026-09-25",
                    endDate = "2026-10-05",
                    totalQuantity = 21,
                    currentQuantity = 9,
                    lowStockThreshold = 6,
                    beforeAfterFood = "With food",
                    instructions = "Complete full antibiotic course even if feeling better.",
                    compartment = 2
                ),
                MedicineEntity(
                    id = "MED003",
                    name = "Atorvastatin",
                    type = "Tablet",
                    brandName = "Lipitor",
                    genericName = "Atorvastatin Calcium",
                    strength = "20 mg",
                    doseQuantity = "1 tablet",
                    unit = "tablets",
                    frequency = "Once daily at bedtime",
                    scheduledTime = "10:00 PM",
                    scheduleTimes = "10:00 PM",
                    dailyUsage = 1,
                    startDate = "2026-08-01",
                    endDate = "2026-12-31",
                    totalQuantity = 60,
                    currentQuantity = 4,
                    lowStockThreshold = 7,
                    beforeAfterFood = "Before sleep",
                    instructions = "Cholesterol management. Avoid grapefruit consumption.",
                    compartment = 3
                ),
                MedicineEntity(
                    id = "MED004",
                    name = "Metformin",
                    type = "Tablet",
                    brandName = "Glucophage",
                    genericName = "Metformin HCl",
                    strength = "850 mg",
                    doseQuantity = "1 tablet",
                    unit = "tablets",
                    frequency = "Once daily",
                    scheduledTime = "08:00 AM",
                    scheduleTimes = "08:00 AM",
                    dailyUsage = 1,
                    startDate = "2026-08-15",
                    endDate = "2026-11-15",
                    totalQuantity = 90,
                    currentQuantity = 28,
                    lowStockThreshold = 10,
                    beforeAfterFood = "With breakfast",
                    instructions = "Blood sugar support. Take during or immediately after meals.",
                    compartment = 4
                )
            )
            dao.insertMedicines(medicines)

            // Seed Stock History
            val stockHistory = listOf(
                StockHistoryEntity(
                    medicineId = "MED001",
                    medicineName = "Paracetamol",
                    changeAmount = 30,
                    reason = "Initial pharmacy dispensing",
                    previousStock = 0,
                    newStock = 30,
                    formattedDate = "01 Sep 2026"
                ),
                StockHistoryEntity(
                    medicineId = "MED001",
                    medicineName = "Paracetamol",
                    changeAmount = -1,
                    reason = "Dispensed from Compartment 1 (Wi-Fi)",
                    previousStock = 15,
                    newStock = 14,
                    formattedDate = "Today, 08:02 PM"
                )
            )
            for (sh in stockHistory) dao.insertStockHistory(sh)

            // Seed Supplements
            val supplements = listOf(
                SupplementEntity(
                    id = "SUP001",
                    name = "Vitamin D3",
                    dosage = "1000 IU",
                    frequency = "Once daily in the morning",
                    quantity = 3,
                    scheduledTime = "08:00 AM",
                    reminderEnabled = true,
                    category = "Vitamin",
                    assignedCompartment = 2
                ),
                SupplementEntity(
                    id = "SUP002",
                    name = "Calcium + Magnesium",
                    dosage = "500 mg",
                    frequency = "Once daily",
                    quantity = 45,
                    scheduledTime = "12:00 PM",
                    reminderEnabled = true,
                    category = "Mineral",
                    assignedCompartment = null
                ),
                SupplementEntity(
                    id = "SUP003",
                    name = "Omega-3 Fish Oil",
                    dosage = "1000 mg",
                    frequency = "Once daily",
                    quantity = 60,
                    scheduledTime = "07:30 PM",
                    reminderEnabled = true,
                    category = "Other",
                    assignedCompartment = null
                ),
                SupplementEntity(
                    id = "SUP004",
                    name = "Daily Multivitamin Active",
                    dosage = "1 tablet",
                    frequency = "Once daily",
                    quantity = 22,
                    scheduledTime = "09:00 AM",
                    reminderEnabled = true,
                    category = "Vitamin",
                    assignedCompartment = null
                )
            )
            dao.insertSupplements(supplements)

            // Seed Initial Medication Logs
            val logs = listOf(
                MedicationLogEntity(
                    medicineId = "MED004",
                    medicineName = "Metformin",
                    scheduledTime = "08:00 AM",
                    actualTime = "08:04 AM",
                    status = "TAKEN",
                    compartment = 4,
                    connectionType = "wifi",
                    deviceId = "MEDIBOX-001",
                    dateString = "Today"
                ),
                MedicationLogEntity(
                    medicineId = "SUP001",
                    medicineName = "Vitamin D3",
                    scheduledTime = "08:00 AM",
                    actualTime = "08:05 AM",
                    status = "TAKEN",
                    compartment = 2,
                    connectionType = "ble",
                    deviceId = "MEDIBOX-001",
                    dateString = "Today"
                ),
                MedicationLogEntity(
                    medicineId = "MED002",
                    medicineName = "Amoxicillin",
                    scheduledTime = "01:00 PM",
                    actualTime = "—",
                    status = "MISSED",
                    compartment = 2,
                    connectionType = "wifi",
                    deviceId = "MEDIBOX-001",
                    dateString = "Today"
                ),
                MedicationLogEntity(
                    medicineId = "MED001",
                    medicineName = "Paracetamol",
                    scheduledTime = "08:00 PM",
                    actualTime = "Pending",
                    status = "UPCOMING",
                    compartment = 1,
                    connectionType = "wifi",
                    deviceId = "MEDIBOX-001",
                    dateString = "Today"
                ),
                MedicationLogEntity(
                    medicineId = "MED003",
                    medicineName = "Atorvastatin",
                    scheduledTime = "10:00 PM",
                    actualTime = "Pending",
                    status = "UPCOMING",
                    compartment = 3,
                    connectionType = "wifi",
                    deviceId = "MEDIBOX-001",
                    dateString = "Today"
                )
            )
            dao.insertLogs(logs)

            // Seed Notifications
            val notifs = listOf(
                AppNotificationEntity(
                    title = "Medication Reminder",
                    message = "Paracetamol (500 mg) is due at 8:00 PM. MediBox Compartment 1 will unlock.",
                    type = "REMINDER",
                    connectionType = "wifi",
                    formattedTime = "15m ago"
                ),
                AppNotificationEntity(
                    title = "Low Stock Alert",
                    message = "Vitamin D3 has only 3 capsules remaining. Reorder suggested.",
                    type = "STOCK",
                    connectionType = null,
                    formattedTime = "1h ago"
                ),
                AppNotificationEntity(
                    title = "Missed Medication",
                    message = "You missed your 1:00 PM Amoxicillin dose. Please check with caregiver.",
                    type = "MISSED",
                    connectionType = "wifi",
                    formattedTime = "3h ago"
                ),
                AppNotificationEntity(
                    title = "Medication Taken (BLE)",
                    message = "Vitamin D3 recorded at 8:05 AM via Bluetooth Low Energy.",
                    type = "TAKEN",
                    connectionType = "ble",
                    formattedTime = "8:05 AM"
                )
            )
            for (n in notifs) dao.insertNotification(n)
        }
    }
}
