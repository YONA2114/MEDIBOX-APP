package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.MedicineEntity
import com.example.ui.components.StockBadge
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.AlertCoralContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MintSuccessContainer
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.MediBoxViewModel

@Composable
fun InventoryScreen(
    viewModel: MediBoxViewModel,
    modifier: Modifier = Modifier
) {
    val medicines by viewModel.medicines.collectAsStateWithLifecycle()
    val historyList by viewModel.stockHistory.collectAsStateWithLifecycle()
    var refillTargetMedicine by remember { mutableStateOf<MedicineEntity?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("inventory_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Summary Header
        item {
            Column {
                Text(
                    text = "Inventory & Stock Tracking",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Auto-decremented whenever ESP32 detects dispensing",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Overview Summary Card
        item {
            val totalMeds = medicines.size
            val lowStockCount = medicines.count { it.currentQuantity <= it.lowStockThreshold }
            val inStockCount = totalMeds - lowStockCount

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$totalMeds",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Tracked Items",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$inStockCount",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MintSuccess
                        )
                        Text(
                            text = "Healthy Supply",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$lowStockCount",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (lowStockCount > 0) AmberWarning else MintSuccess
                        )
                        Text(
                            text = "Needs Refill",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Medicine Inventory List
        items(medicines) { med ->
            // Assume 1 to 2 doses per day based on frequency
            val dailyUsage = if (med.frequency.contains("Twice", ignoreCase = true)) 2
            else if (med.frequency.contains("8 hours", ignoreCase = true)) 3
            else 1

            val estimatedDaysRemaining = if (dailyUsage > 0) med.currentQuantity / dailyUsage else 30
            val isCritical = med.currentQuantity <= 2
            val isLow = med.currentQuantity <= med.lowStockThreshold

            val (statusText, statusBg, statusColor) = when {
                isCritical -> Triple("Critical", AlertCoralContainer, AlertCoral)
                isLow -> Triple("Running Low", AmberWarningContainer, AmberWarning)
                else -> Triple("In Stock", MintSuccessContainer, MintSuccess)
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inventory_item_${med.id}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = med.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "MediBox Slot: Compartment ${med.compartment}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TealPrimary
                            )
                        }

                        Surface(
                            color = statusBg,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = statusText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Calculations required by user prompt:
                    // Estimated remaining days = Current quantity / Average daily usage
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Remaining Stock",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${med.currentQuantity} ${med.unit}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Column {
                            Text(
                                text = "Daily Usage",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$dailyUsage ${med.unit}/day",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Column {
                            Text(
                                text = "Estimated Supply",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$estimatedDaysRemaining days",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (estimatedDaysRemaining <= 4) AlertCoral else TealPrimary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Refill action
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Low-stock threshold: ${med.lowStockThreshold} ${med.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.refillStock(med.id, 10) },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("+10", fontSize = 12.sp)
                            }
                            Button(
                                onClick = { refillTargetMedicine = med },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                            ) {
                                Text("Refill...", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Section 5: Stock History Audit Trail
        item {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Inventory Transaction History",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Audit trail of dispensing events, refills, and manual adjustments",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (historyList.isEmpty()) {
            item {
                Text(
                    text = "No stock transactions recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(historyList) { entry ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.medicineName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${entry.reason} • ${entry.formattedDate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Previous: ${entry.previousStock} ➔ New: ${entry.newStock}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TealPrimary
                            )
                        }

                        Surface(
                            color = if (entry.changeAmount > 0) MintSuccessContainer else AlertCoralContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (entry.changeAmount > 0) "+${entry.changeAmount}" else "${entry.changeAmount}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (entry.changeAmount > 0) MintSuccess else AlertCoral
                            )
                        }
                    }
                }
            }
        }
    }

    // Refill Custom Dialog
    refillTargetMedicine?.let { med ->
        var addedQtyText by remember { mutableStateOf("30") }

        AlertDialog(
            onDismissRequest = { refillTargetMedicine = null },
            title = { Text("Refill ${med.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Current stock: ${med.currentQuantity} ${med.unit}")
                    Text("Add pills to replenish physical compartment ${med.compartment}:")
                    OutlinedTextField(
                        value = addedQtyText,
                        onValueChange = { addedQtyText = it },
                        label = { Text("Quantity to Add") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val added = addedQtyText.toIntOrNull() ?: 30
                        viewModel.refillStock(med.id, added)
                        refillTargetMedicine = null
                    }
                ) {
                    Text("Confirm Refill")
                }
            },
            dismissButton = {
                TextButton(onClick = { refillTargetMedicine = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
