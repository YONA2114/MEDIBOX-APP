package com.example.data.iot

import com.example.data.local.AppNotificationEntity
import com.example.data.local.DeviceEventEntity
import com.example.data.local.MediBoxDao
import com.example.data.local.MediBoxDeviceEntity
import com.example.data.local.MedicationLogEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Standard incoming raw hardware payload from ESP32
 * (sent either directly over HTTP/MQTT via Wi-Fi or via Bluetooth Low Energy GATT packet)
 */
data class RawEsp32Event(
    val device_id: String = "MEDIBOX-001",
    val connection_type: String, // "wifi" or "ble"
    val event_type: String, // "MEDICINE_TAKEN", "COMPARTMENT_OPENED", "COMPARTMENT_CLOSED", "BATTERY_UPDATE", "LOW_STOCK"
    val compartment: Int,
    val medicine_id: String? = null,
    val medicine_name: String? = null,
    val dose: String? = null,
    val battery_level: Int? = null,
    val temperature_c: Float? = null,
    val timestamp: String? = null
)

/**
 * Outgoing hardware command dispatched from App to ESP32
 */
data class Esp32Command(
    val device_id: String = "MEDIBOX-001",
    val command: String, // "OPEN_COMPARTMENT", "DISPENSE_DOSE", "CALIBRATE_SERVO", "TRIGGER_BUZZER", "SYNC_SCHEDULE"
    val compartment: Int? = null,
    val connection_type: String = "wifi", // Preferred route
    val parameters: Map<String, String> = emptyMap()
)

/**
 * Communication Abstraction Layer & Event Processor
 * Normalizes both Wi-Fi and BLE inputs through a unified processing pipeline.
 */
class DeviceEventProcessor(
    private val dao: MediBoxDao
) {
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())

    /**
     * Unified event processor for ESP32 inputs.
     * Guarantees identical handling regardless of whether data arrived via Wi-Fi or BLE.
     */
    suspend fun processIncomingDeviceEvent(rawEvent: RawEsp32Event): ProcessResult {
        val now = System.currentTimeMillis()
        val formattedTime = timeFormat.format(Date(now))
        val fullDateTime = dateFormat.format(Date(now))
        val connLabel = if (rawEvent.connection_type.lowercase() == "ble") "BLE" else "Wi-Fi"

        // 1. Identify medicine matching this compartment
        val medicine = dao.getMedicineByCompartment(rawEvent.compartment)
        val medName = rawEvent.medicine_name ?: medicine?.name ?: "Compartment ${rawEvent.compartment}"
        val dose = rawEvent.dose ?: medicine?.doseQuantity ?: "1 dose"

        // 2. Normalize and record raw hardware event in audit trail
        val deviceEvent = DeviceEventEntity(
            deviceId = rawEvent.device_id,
            eventType = rawEvent.event_type,
            compartment = rawEvent.compartment,
            medicineName = medName,
            dose = dose,
            connectionType = rawEvent.connection_type.lowercase(),
            payload = "Received via $connLabel: ${rawEvent.event_type} at C${rawEvent.compartment}",
            timestamp = now,
            formattedTime = fullDateTime
        )
        dao.insertDeviceEvent(deviceEvent)

        // 3. Process specific business logic
        when (rawEvent.event_type) {
            "MEDICINE_TAKEN" -> {
                // A. Decrease stock by 1
                if (medicine != null) {
                    val prevStock = medicine.currentQuantity
                    val updatedStock = (medicine.currentQuantity - 1).coerceAtLeast(0)
                    dao.updateStock(medicine.id, updatedStock)

                    // Record in stock history
                    dao.insertStockHistory(
                        com.example.data.local.StockHistoryEntity(
                            medicineId = medicine.id,
                            medicineName = medicine.name,
                            changeAmount = -1,
                            reason = "Dispensed from Compartment ${rawEvent.compartment} ($connLabel)",
                            previousStock = prevStock,
                            newStock = updatedStock,
                            formattedDate = fullDateTime
                        )
                    )

                    // Check if now at or below low stock threshold
                    if (updatedStock <= medicine.lowStockThreshold) {
                        dao.insertNotification(
                            AppNotificationEntity(
                                title = "Low Stock Alert",
                                message = "${medicine.name} has only $updatedStock remaining (Threshold: ${medicine.lowStockThreshold}). Please reorder.",
                                type = "STOCK",
                                connectionType = rawEvent.connection_type.lowercase(),
                                formattedTime = formattedTime
                            )
                        )
                    }

                    // E. Automatically advance the scheduledTime of the medicine to the next scheduled interval
                    val nextTime = when (medicine.frequency) {
                        "Twice daily" -> {
                            if (medicine.scheduledTime == "08:00 AM") "08:00 PM" else "08:00 AM"
                        }
                        "Three times daily" -> {
                            when (medicine.scheduledTime) {
                                "08:00 AM" -> "02:00 PM"
                                "02:00 PM" -> "08:00 PM"
                                else -> "08:00 AM"
                            }
                        }
                        else -> medicine.scheduledTime // Default once daily keeps same hour
                    }
                    dao.updateMedicine(medicine.copy(scheduledTime = nextTime))
                }

                // B. Add / Update Medication Log
                val log = MedicationLogEntity(
                    medicineId = medicine?.id ?: "MED00${rawEvent.compartment}",
                    medicineName = medName,
                    scheduledTime = medicine?.scheduledTime ?: formattedTime,
                    actualTime = formattedTime,
                    status = "TAKEN",
                    compartment = rawEvent.compartment,
                    connectionType = rawEvent.connection_type.lowercase(),
                    deviceId = rawEvent.device_id,
                    dateString = "Today",
                    timestamp = now
                )
                val logId = dao.insertLog(log)

                // Synchronize raw hardware event logs offline-first to Firestore
                val currentUser = dao.getActiveUserNow()
                if (currentUser != null) {
                    try {
                        com.example.data.repository.FirestoreService.logDispenseEvent(
                            userId = currentUser.id,
                            log = log.copy(id = logId)
                        ) { success, msg -> }
                    } catch (e: Exception) {
                        // Safe offline fallback
                    }
                }

                // C. Create Taken Notification
                dao.insertNotification(
                    AppNotificationEntity(
                        title = "Medication Taken ($connLabel)",
                        message = "$medName recorded at $formattedTime via $connLabel (Compartment ${rawEvent.compartment}).",
                        type = "TAKEN",
                        connectionType = rawEvent.connection_type.lowercase(),
                        formattedTime = formattedTime
                    )
                )

                // D. Update device sync
                updateDeviceTelemetry(rawEvent, now, "Ready")

                return ProcessResult.Success("Recorded dose for $medName via $connLabel")
            }

            "COMPARTMENT_OPENED" -> {
                dao.insertNotification(
                    AppNotificationEntity(
                        title = "Compartment Unlocked ($connLabel)",
                        message = "Compartment ${rawEvent.compartment} ($medName) lid opened by servo motor.",
                        type = "DEVICE",
                        connectionType = rawEvent.connection_type.lowercase(),
                        formattedTime = formattedTime
                    )
                )
                updateDeviceTelemetry(rawEvent, now, "Compartment ${rawEvent.compartment} Open")
                return ProcessResult.Success("Compartment ${rawEvent.compartment} opened")
            }

            "COMPARTMENT_CLOSED" -> {
                updateDeviceTelemetry(rawEvent, now, "Lid Closed")
                return ProcessResult.Success("Compartment ${rawEvent.compartment} closed")
            }

            "BATTERY_UPDATE" -> {
                val batt = rawEvent.battery_level ?: 75
                updateDeviceTelemetry(rawEvent, now, "Battery $batt%")
                if (batt < 20) {
                    dao.insertNotification(
                        AppNotificationEntity(
                            title = "Low Battery Warning",
                            message = "MediBox battery level dropped to $batt%. Please recharge.",
                            type = "DEVICE",
                            connectionType = rawEvent.connection_type.lowercase(),
                            formattedTime = formattedTime
                        )
                    )
                }
                return ProcessResult.Success("Battery updated to $batt%")
            }

            "DOSE_MISSED" -> {
                val log = MedicationLogEntity(
                    medicineId = medicine?.id ?: "MED00${rawEvent.compartment}",
                    medicineName = medName,
                    scheduledTime = medicine?.scheduledTime ?: formattedTime,
                    actualTime = "—",
                    status = "MISSED",
                    compartment = rawEvent.compartment,
                    connectionType = rawEvent.connection_type.lowercase(),
                    deviceId = rawEvent.device_id,
                    dateString = "Today",
                    timestamp = now
                )
                dao.insertLog(log)
                dao.insertNotification(
                    AppNotificationEntity(
                        title = "Missed Medication Alert",
                        message = "Scheduled dose of $medName was missed at ${medicine?.scheduledTime ?: formattedTime}.",
                        type = "MISSED",
                        connectionType = rawEvent.connection_type.lowercase(),
                        formattedTime = formattedTime
                    )
                )
                return ProcessResult.Success("Recorded missed dose for $medName")
            }

            else -> {
                updateDeviceTelemetry(rawEvent, now, "Heartbeat OK")
                return ProcessResult.Success("Processed event: ${rawEvent.event_type}")
            }
        }
    }

    private suspend fun updateDeviceTelemetry(rawEvent: RawEsp32Event, timestamp: Long, servoStatus: String) {
        val device = MediBoxDeviceEntity(
            deviceId = rawEvent.device_id,
            deviceName = "Smart MediBox Pro (ESP32)",
            status = "CONNECTED",
            connectionType = rawEvent.connection_type.lowercase(),
            batteryLevel = rawEvent.battery_level ?: 78,
            temperatureC = rawEvent.temperature_c ?: 23.8f,
            signalStrengthDbm = if (rawEvent.connection_type == "ble") -62 else -55,
            lidClosed = rawEvent.event_type != "COMPARTMENT_OPENED",
            servoStatus = servoStatus,
            lastSyncTime = "Just now",
            lastSyncTimestamp = timestamp
        )
        dao.insertDevice(device)
    }

    /**
     * Dispatch two-way command to ESP32 (simulated hardware delivery layer)
     */
    suspend fun dispatchCommand(cmd: Esp32Command): CommandDispatchResult {
        val now = System.currentTimeMillis()
        val formattedTime = timeFormat.format(Date(now))
        val conn = cmd.connection_type.uppercase()

        when (cmd.command) {
            "OPEN_COMPARTMENT" -> {
                val c = cmd.compartment ?: 1
                dao.insertNotification(
                    AppNotificationEntity(
                        title = "Command Sent ($conn)",
                        message = "Sent OPEN_COMPARTMENT for C$c over $conn to ESP32.",
                        type = "DEVICE",
                        connectionType = cmd.connection_type.lowercase(),
                        formattedTime = formattedTime
                    )
                )
                return CommandDispatchResult(true, "ESP32 Servo C$c actuated open via $conn")
            }
            "DISPENSE_DOSE" -> {
                val c = cmd.compartment ?: 1
                val med = dao.getMedicineByCompartment(c)
                // Trigger full dispensing sequence
                processIncomingDeviceEvent(
                    RawEsp32Event(
                        device_id = cmd.device_id,
                        connection_type = cmd.connection_type,
                        event_type = "MEDICINE_TAKEN",
                        compartment = c,
                        medicine_name = med?.name,
                        dose = med?.doseQuantity
                    )
                )
                return CommandDispatchResult(true, "Dispensed ${med?.name ?: "Compartment $c"} successfully!")
            }
            "CALIBRATE_SERVO" -> {
                dao.insertNotification(
                    AppNotificationEntity(
                        title = "Servo Calibrated",
                        message = "All 4 micro-servos zeroed and re-indexed on MediBox ESP32.",
                        type = "DEVICE",
                        connectionType = cmd.connection_type.lowercase(),
                        formattedTime = formattedTime
                    )
                )
                return CommandDispatchResult(true, "Micro-servos calibrated (0° to 90°)")
            }
            "TRIGGER_BUZZER" -> {
                dao.insertNotification(
                    AppNotificationEntity(
                        title = "Buzzer Test Ping",
                        message = "MediBox piezo buzzer pulsed 3x chime to locate device.",
                        type = "DEVICE",
                        connectionType = cmd.connection_type.lowercase(),
                        formattedTime = formattedTime
                    )
                )
                return CommandDispatchResult(true, "Piezo buzzer alert chimed successfully")
            }
            "SYNC_SCHEDULE" -> {
                dao.insertNotification(
                    AppNotificationEntity(
                        title = "Schedules Synced ($conn)",
                        message = "All 4 compartment schedules transmitted to ESP32 NVRAM flash.",
                        type = "DEVICE",
                        connectionType = cmd.connection_type.lowercase(),
                        formattedTime = formattedTime
                    )
                )
                return CommandDispatchResult(true, "ESP32 NVRAM schedules updated")
            }
            else -> {
                return CommandDispatchResult(true, "Executed ${cmd.command}")
            }
        }
    }
}

sealed class ProcessResult {
    data class Success(val message: String) : ProcessResult()
    data class Error(val error: String) : ProcessResult()
}

data class CommandDispatchResult(
    val success: Boolean,
    val message: String
)
