package com.example.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity

class MedicationReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val medName = intent.getStringExtra(EXTRA_MED_NAME) ?: "Medication"
        val dose = intent.getStringExtra(EXTRA_DOSE) ?: "1 dose"
        val compartment = intent.getIntExtra(EXTRA_COMPARTMENT, 1)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create channel for Android Oreo+ (API 26+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Medication Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminds patients to take scheduled medication from MediBox"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Tap action to launch main activity
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            compartment,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Build high-visibility notification with custom vibration
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Pill Reminder: $medName")
            .setContentText("Your dose of $dose is ready in MediBox compartment $compartment.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVibrate(longArrayOf(0, 500, 250, 500))
            .build()

        notificationManager.notify(compartment, notification)
    }

    companion object {
        const val CHANNEL_ID = "medication_reminders"
        const val EXTRA_MED_NAME = "medicine_name"
        const val EXTRA_DOSE = "dose_quantity"
        const val EXTRA_COMPARTMENT = "compartment"

        fun scheduleAlarm(context: Context, medName: String, dose: String, compartment: Int, scheduledTimeStr: String) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
            val intent = Intent(context, MedicationReminderReceiver::class.java).apply {
                putExtra(EXTRA_MED_NAME, medName)
                putExtra(EXTRA_DOSE, dose)
                putExtra(EXTRA_COMPARTMENT, compartment)
            }
            
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                compartment,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                val parser = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
                val parsedTime = parser.parse(scheduledTimeStr) ?: return
                
                val calendar = java.util.Calendar.getInstance()
                val parsedCal = java.util.Calendar.getInstance().apply {
                    time = parsedTime
                }
                
                calendar.set(java.util.Calendar.HOUR_OF_DAY, parsedCal.get(java.util.Calendar.HOUR_OF_DAY))
                calendar.set(java.util.Calendar.MINUTE, parsedCal.get(java.util.Calendar.MINUTE))
                calendar.set(java.util.Calendar.SECOND, 0)
                calendar.set(java.util.Calendar.MILLISECOND, 0)
                
                // If the scheduled time has already passed today, schedule it for tomorrow!
                if (calendar.timeInMillis < System.currentTimeMillis()) {
                    calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
                }

                // Set exact alarm
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        android.app.AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setExact(
                        android.app.AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent
                    )
                }
            } catch (e: Exception) {
                // Safe catch
            }
        }
    }
}
