package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AdherenceBarChart
import com.example.ui.components.ConnectionBadge
import com.example.ui.components.MetricCard
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.BleBlue
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MintSuccessContainer
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.WifiPurple
import com.example.viewmodel.MediBoxViewModel

@Composable
fun HistoryAnalyticsScreen(
    viewModel: MediBoxViewModel,
    modifier: Modifier = Modifier
) {
    val logs by viewModel.medicationLogs.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var selectedStatusFilter by remember { mutableStateOf<String?>(null) }
    var selectedConnFilter by remember { mutableStateOf<String?>(null) }

    val filteredLogs = logs.filter { log ->
        val statusMatches = selectedStatusFilter == null || log.status.equals(selectedStatusFilter, ignoreCase = true)
        val connMatches = selectedConnFilter == null || log.connectionType.equals(selectedConnFilter, ignoreCase = true)
        statusMatches && connMatches
    }

    val weeklyData = listOf(
        Pair("Mon", 100),
        Pair("Tue", 85),
        Pair("Wed", 100),
        Pair("Thu", 75),
        Pair("Fri", 100),
        Pair("Sat", 100),
        Pair("Sun", metrics.adherencePercent)
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("history_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "History & Adherence Analytics",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Real-time compliance tracking from MediBox hardware",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Share / Export Report Button
                IconButtonWithLabel(
                    icon = Icons.Default.Share,
                    label = "Export",
                    onClick = {
                        val report = buildString {
                            appendLine("=== MediBox Medication History Report ===")
                            appendLine("Generated: Today")
                            appendLine("Overall Adherence: ${metrics.adherencePercent}%")
                            appendLine("-------------------------------------------")
                            logs.forEach { l ->
                                appendLine("${l.dateString} | ${l.medicineName} | C${l.compartment} | Scheduled: ${l.scheduledTime} | Actual: ${l.actualTime} | ${l.status} | ${l.connectionType.uppercase()}")
                            }
                        }
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, report)
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, "Export Medication Log")
                        context.startActivity(shareIntent)
                    }
                )
            }
        }

        // 2. 7-Day Adherence Bar Chart
        item {
            AdherenceBarChart(percentages = weeklyData)
        }

        // 3. Adherence Stats Breakdown
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${metrics.adherencePercent}%",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (metrics.adherencePercent >= 80) MintSuccess else AlertCoral
                        )
                        Text(
                            text = "Today's Score",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "93%",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = TealPrimary
                        )
                        Text(
                            text = "30-Day Score",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val totalRecorded = logs.size
                        Text(
                            text = "$totalRecorded",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Total Logged",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4. Filter Chips (Status & Connection Type)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Filter Audit Log",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedStatusFilter == null && selectedConnFilter == null,
                            onClick = {
                                selectedStatusFilter = null
                                selectedConnFilter = null
                            },
                            label = { Text("All") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedStatusFilter == "TAKEN",
                            onClick = {
                                selectedStatusFilter = if (selectedStatusFilter == "TAKEN") null else "TAKEN"
                            },
                            label = { Text("Taken") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedStatusFilter == "MISSED",
                            onClick = {
                                selectedStatusFilter = if (selectedStatusFilter == "MISSED") null else "MISSED"
                            },
                            label = { Text("Missed") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedConnFilter == "wifi",
                            onClick = {
                                selectedConnFilter = if (selectedConnFilter == "wifi") null else "wifi"
                            },
                            label = { Text("📶 Wi-Fi") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedConnFilter == "ble",
                            onClick = {
                                selectedConnFilter = if (selectedConnFilter == "ble") null else "ble"
                            },
                            label = { Text("🔵 BLE") }
                        )
                    }
                }
            }
        }

        // 5. Complete Log List
        if (filteredLogs.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No Medication Records Found",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "As you take your medications or trigger physical dispenser events, they will be logged here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(filteredLogs) { log ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_row_${log.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = log.medicineName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Slot C${log.compartment}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TealPrimary
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = "${log.dateString} • Sched: ${log.scheduledTime} • Actual: ${log.actualTime}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Surface(
                                color = if (log.status == "TAKEN") MintSuccessContainer else AlertCoral.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = log.status,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (log.status == "TAKEN") MintSuccess else AlertCoral
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            ConnectionBadge(connectionType = log.connectionType)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IconButtonWithLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, fontSize = 12.sp)
    }
}
