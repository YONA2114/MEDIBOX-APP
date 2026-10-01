package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MediBoxDao {
    // User Authentication & Profile
    @Query("SELECT * FROM users WHERE isLoggedIn = 1 LIMIT 1")
    fun getActiveUser(): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE isLoggedIn = 1 LIMIT 1")
    suspend fun getActiveUserNow(): UserEntity?

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET isLoggedIn = 0")
    suspend fun logoutAllUsers()

    @Query("UPDATE users SET isLoggedIn = 1 WHERE id = :userId")
    suspend fun setLoggedInUser(userId: String)

    // Doctor / Healthcare Provider
    @Query("SELECT * FROM doctors WHERE userId = :userId LIMIT 1")
    fun getDoctor(userId: String = "user_001"): Flow<DoctorEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoctor(doctor: DoctorEntity)

    @Update
    suspend fun updateDoctor(doctor: DoctorEntity)

    // Accessibility Preferences
    @Query("SELECT * FROM accessibility_preferences WHERE userId = :userId LIMIT 1")
    fun getAccessibilityPreferences(userId: String = "user_001"): Flow<AccessibilityPreferencesEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccessibilityPreferences(prefs: AccessibilityPreferencesEntity)

    @Update
    suspend fun updateAccessibilityPreferences(prefs: AccessibilityPreferencesEntity)

    // Stock History Tracking
    @Query("SELECT * FROM stock_history ORDER BY timestamp DESC")
    fun getAllStockHistory(): Flow<List<StockHistoryEntity>>

    @Query("SELECT * FROM stock_history WHERE medicineId = :medicineId ORDER BY timestamp DESC")
    fun getStockHistoryForMedicine(medicineId: String): Flow<List<StockHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockHistory(record: StockHistoryEntity)

    // Medicines
    @Query("SELECT * FROM medicines ORDER BY compartment ASC")
    fun getAllMedicines(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines WHERE id = :id LIMIT 1")
    suspend fun getMedicineById(id: String): MedicineEntity?

    @Query("SELECT * FROM medicines WHERE compartment = :compartment LIMIT 1")
    suspend fun getMedicineByCompartment(compartment: Int): MedicineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicine(medicine: MedicineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicines(medicines: List<MedicineEntity>)

    @Update
    suspend fun updateMedicine(medicine: MedicineEntity)

    @Delete
    suspend fun deleteMedicine(medicine: MedicineEntity)

    @Query("UPDATE medicines SET currentQuantity = :newQuantity WHERE id = :id")
    suspend fun updateStock(id: String, newQuantity: Int)

    // Supplements
    @Query("SELECT * FROM supplements ORDER BY name ASC")
    fun getAllSupplements(): Flow<List<SupplementEntity>>

    @Query("SELECT * FROM supplements WHERE id = :id LIMIT 1")
    suspend fun getSupplementById(id: String): SupplementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplement(supplement: SupplementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplements(supplements: List<SupplementEntity>)

    @Update
    suspend fun updateSupplement(supplement: SupplementEntity)

    @Delete
    suspend fun deleteSupplement(supplement: SupplementEntity)

    // Medication Logs
    @Query("SELECT * FROM medication_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<MedicationLogEntity>>

    @Query("SELECT * FROM medication_logs WHERE dateString = :date ORDER BY timestamp DESC")
    fun getLogsByDate(date: String): Flow<List<MedicationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: MedicationLogEntity): Long

    @Query("SELECT * FROM medication_logs WHERE id = :id LIMIT 1")
    suspend fun getLogById(id: Long): MedicationLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<MedicationLogEntity>)

    @Query("UPDATE medication_logs SET status = :status, actualTime = :actualTime, connectionType = :connectionType WHERE id = :id")
    suspend fun updateLogStatus(id: Long, status: String, actualTime: String, connectionType: String)

    // Device Events
    @Query("SELECT * FROM device_events ORDER BY timestamp DESC LIMIT 100")
    fun getDeviceEvents(): Flow<List<DeviceEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeviceEvent(event: DeviceEventEntity)

    // Device Status
    @Query("SELECT * FROM devices WHERE deviceId = :deviceId LIMIT 1")
    fun getDevice(deviceId: String = "MEDIBOX-001"): Flow<MediBoxDeviceEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevice(device: MediBoxDeviceEntity)

    @Update
    suspend fun updateDevice(device: MediBoxDeviceEntity)

    // Notifications
    @Query("SELECT * FROM notifications ORDER BY timestamp DESC")
    fun getNotifications(): Flow<List<AppNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: AppNotificationEntity)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllNotificationsAsRead()

    @Query("DELETE FROM notifications")
    suspend fun clearAllNotifications()

    @Query("DELETE FROM medicines")
    suspend fun clearAllMedicines()

    @Query("DELETE FROM supplements")
    suspend fun clearAllSupplements()

    @Query("DELETE FROM medication_logs")
    suspend fun clearAllLogs()

    @Query("DELETE FROM device_events")
    suspend fun clearAllEvents()

    @Query("DELETE FROM stock_history")
    suspend fun clearAllStockHistory()

    // Immutable Medication History Events (Audit Trails)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicationEvent(event: MedicationEventEntity)

    @Query("SELECT * FROM medication_events ORDER BY timestamp DESC")
    fun getAllMedicationEvents(): Flow<List<MedicationEventEntity>>

    @Query("DELETE FROM medication_events")
    suspend fun clearAllMedicationEvents()
}
