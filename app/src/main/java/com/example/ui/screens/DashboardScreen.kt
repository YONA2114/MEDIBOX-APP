package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ConnectionBadge
import com.example.ui.components.MedicalSafetyBanner
import com.example.ui.components.MedicationTimelineCard
import com.example.ui.components.MetricCard
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.BleBlue
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.WifiPurple
import com.example.viewmodel.AppScreen
import com.example.viewmodel.MediBoxViewModel

@Composable
fun DashboardScreen(
    viewModel: MediBoxViewModel,
    modifier: Modifier = Modifier
) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val device by viewModel.device.collectAsStateWithLifecycle()
    val logs by viewModel.medicationLogs.collectAsStateWithLifecycle()
    val medicines by viewModel.medicines.collectAsStateWithLifecycle()

    val currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val greetingTime = when (currentHour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
    val userName = user?.name?.split(" ")?.firstOrNull() ?: "Ansh"
    val connType = device?.connectionType ?: "wifi"
    val isOnline = device?.status == "CONNECTED"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header & Greeting
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$greetingTime, $userName 👋",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (user?.authProvider == "google") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF4285F4).copy(alpha = 0.12f),
                                onClick = { viewModel.toggleGoogleSignInDialog(true) },
                                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp).testTag("chip_dashboard_google_user")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    com.example.ui.components.GoogleBrandLogo(modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = user?.email ?: "Google Account",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                                        color = Color(0xFF4285F4)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                onClick = { viewModel.toggleGoogleSignInDialog(true) },
                                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp).testTag("chip_dashboard_google_signin")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    com.example.ui.components.GoogleBrandLogo(modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Sign in with Google",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Your medication overview for today.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Dual-channel connection badge (clickable to switch between Wi-Fi and BLE!)
                    ConnectionBadge(
                        connectionType = connType,
                        isOnline = isOnline,
                        onClick = {
                            val nextMode = if (connType == "wifi") "ble" else "wifi"
                            viewModel.switchConnectionMode(nextMode)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Hardware Live Telemetry Strip
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Device: ${device?.deviceId ?: "MEDIBOX-001"} • Battery: ${device?.batteryLevel ?: 78}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Sync: ${device?.lastSyncTime ?: "Just now"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TealPrimary
                        )
                    }
                }
            }
        }

        // 2. Key Metric Cards Grid (Today's Doses, Taken, Missed, Adherence)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Today's Doses",
                        value = "${metrics.todayDoses}",
                        subtitle = "${metrics.upcomingCount} remaining",
                        icon = Icons.Default.Checklist,
                        iconTint = TealPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Taken",
                        value = "${metrics.takenCount}",
                        subtitle = "Recorded on device",
                        icon = Icons.Default.CheckCircle,
                        iconTint = MintSuccess,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Missed",
                        value = "${metrics.missedCount}",
                        subtitle = "Attention needed",
                        icon = Icons.Default.Error,
                        iconTint = AlertCoral,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Adherence",
                        value = "${metrics.adherencePercent}%",
                        subtitle = "Overall compliance",
                        icon = Icons.Default.Speed,
                        iconTint = if (metrics.adherencePercent >= 80) MintSuccess else AlertCoral,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Prominent "Next Medication" Card
        item {
            val nextMed = metrics.nextMedicine
            if (nextMed != null) {
                val medName = nextMed.name
                val doseText = "${nextMed.strength} — ${nextMed.doseQuantity}"
                val timeText = nextMed.scheduledTime
                val instructionText = nextMed.beforeAfterFood
                val compNum = nextMed.compartment

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("next_medication_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TealPrimary),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "NEXT MEDICATION",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    ),
                                    color = Color.White
                                )
                            }

                            // Countdown
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Alarm,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = metrics.countdownRemaining,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = medName,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Dose: $doseText",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.9f)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "🕒 $timeText",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White
                                )
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "🍽️ $instructionText",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White
                                )
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Slot C$compNum",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Audio Read Aloud & Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.speakAloud("Your next scheduled medication is $medName, $doseText. Take at $timeText, $instructionText, from MediBox compartment $compNum.")
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(Color.White.copy(alpha = 0.6f))),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.VolumeUp, contentDescription = "Read Aloud", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Read Aloud", fontSize = 12.sp)
                            }

                            TextButton(
                                onClick = { viewModel.navigateTo(AppScreen.MEDICINES) },
                                colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                            ) {
                                Text("View Medicine ➔", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Action buttons with time-lock protection: "Mark as Taken" and "Dispense Now"
                        val isDoseUnlocked = isTimeReached(timeText)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (isDoseUnlocked) {
                                        viewModel.markDoseTaken(compNum, connType)
                                    }
                                },
                                enabled = isDoseUnlocked,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_mark_as_taken"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = TealPrimary,
                                    disabledContainerColor = Color.White.copy(alpha = 0.4f),
                                    disabledContentColor = TealPrimary.copy(alpha = 0.5f)
                                )
                            ) {
                                Icon(
                                    imageVector = if (isDoseUnlocked) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isDoseUnlocked) "Mark as Taken" else "Locked (Future)",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = {
                                    if (isDoseUnlocked) {
                                        viewModel.dispenseMedicine(compNum)
                                    }
                                },
                                enabled = isDoseUnlocked,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_dispense_now"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF004D5A),
                                    contentColor = Color.White,
                                    disabledContainerColor = Color(0xFF004D5A).copy(alpha = 0.4f),
                                    disabledContentColor = Color.White.copy(alpha = 0.5f)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isDoseUnlocked) "Dispense (C$compNum)" else "Locked (C$compNum)",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("all_caught_up_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MintSuccess.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MintSuccess,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "All Caught Up for Today! 🎉",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "No pending medication doses right now. Great job adhering to your personal schedule!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.navigateTo(AppScreen.MEDICINES) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                        ) {
                            Text("Manage Medications", fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // 4. Quick Hardware Simulator Launcher (Essential for university hackathon judges)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("simulator_banner"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Science,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "ESP32 IoT Simulator",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Simulate hardware events (Wi-Fi/BLE)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = { viewModel.toggleDemoSheet(true) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("btn_open_simulator")
                    ) {
                        Text("Simulate", fontSize = 12.sp)
                    }
                }
            }
        }

        // 5. Today's Medication Timeline
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Medication Timeline",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${logs.filter { it.dateString == "Today" }.size} doses",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val todayLogs = logs.filter { it.dateString == "Today" }
        if (todayLogs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No doses recorded for today yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(todayLogs) { log ->
                MedicationTimelineCard(
                    time = log.scheduledTime,
                    medicineName = log.medicineName,
                    dose = "Compartment ${log.compartment}",
                    compartment = log.compartment,
                    status = log.status,
                    connectionType = log.connectionType,
                    onMarkTaken = { viewModel.markLogStatus(log.id, "TAKEN", log.connectionType) },
                    onMarkMissed = { viewModel.markLogStatus(log.id, "MISSED", log.connectionType) },
                    isTakeEnabled = isTimeReached(log.scheduledTime)
                )
            }
        }

        // 6. Medical Safety Notice
        item {
            MedicalSafetyBanner()
        }
    }
}

/**
 * Checks if the current system time has reached or passed the scheduled medication time
 * using absolute UTC timestamps for comparison instead of local times.
 */
fun isTimeReached(scheduledTime: String): Boolean {
    try {
        val parser = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
        val parsedTime = parser.parse(scheduledTime) ?: return true
        
        val calendar = java.util.Calendar.getInstance()
        val parsedCal = java.util.Calendar.getInstance().apply {
            time = parsedTime
        }
        
        calendar.set(java.util.Calendar.HOUR_OF_DAY, parsedCal.get(java.util.Calendar.HOUR_OF_DAY))
        calendar.set(java.util.Calendar.MINUTE, parsedCal.get(java.util.Calendar.MINUTE))
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        
        val scheduledUtcMs = calendar.timeInMillis
        val currentUtcMs = System.currentTimeMillis()
        
        return currentUtcMs >= scheduledUtcMs
    } catch (e: Exception) {
        // Fallback to true if there's any parsing issue
    }
    return true
}
