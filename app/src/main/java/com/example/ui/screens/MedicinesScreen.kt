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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.MedicineEntity
import com.example.data.local.SupplementEntity
import com.example.ui.components.StockBadge
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.MediBoxViewModel
import com.example.viewmodel.UserRole

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicinesScreen(
    viewModel: MediBoxViewModel,
    modifier: Modifier = Modifier
) {
    val medicines by viewModel.medicines.collectAsStateWithLifecycle()
    val supplements by viewModel.supplements.collectAsStateWithLifecycle()
    val activeRole by viewModel.activeRole.collectAsStateWithLifecycle()
    val invites by viewModel.caregiverInvites.collectAsStateWithLifecycle()

    var selectedTabIndex by remember { mutableIntStateOf(0) }

    val isEditingPermitted = when (activeRole) {
        UserRole.PATIENT -> true
        UserRole.CAREGIVER -> invites.find { it.email == "robert.jenkins@care.health" }?.editMedication ?: false
        UserRole.ADMIN -> false
        UserRole.DEVICE -> false
    }

    val isInventoryEditingPermitted = when (activeRole) {
        UserRole.PATIENT -> true
        UserRole.CAREGIVER -> invites.find { it.email == "robert.jenkins@care.health" }?.editInventory ?: false
        UserRole.ADMIN -> false
        UserRole.DEVICE -> false
    }

    val isViewingPermitted = when (activeRole) {
        UserRole.PATIENT -> true
        UserRole.CAREGIVER -> invites.find { it.email == "robert.jenkins@care.health" }?.viewMedication ?: true
        UserRole.ADMIN -> false
        UserRole.DEVICE -> false
    }

    if (!isViewingPermitted) {
        Box(
            modifier = modifier.fillMaxSize().padding(24.dp).testTag("medicines_locked_screen"),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Access Restricted",
                        tint = AlertCoral,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Access Restricted",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Your current simulated role (${activeRole.label}) is not authorized to view this patient's private prescription and supplement details.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
        return
    }

    // Dialog states
    var showAddMedicineDialog by remember { mutableStateOf(false) }
    var showAddSupplementDialog by remember { mutableStateOf(false) }
    var selectedMedicineDetail by remember { mutableStateOf<MedicineEntity?>(null) }
    var editingMedicine by remember { mutableStateOf<MedicineEntity?>(null) }
    var editingSupplement by remember { mutableStateOf<SupplementEntity?>(null) }
    var medicineToDelete by remember { mutableStateOf<MedicineEntity?>(null) }
    var supplementToDelete by remember { mutableStateOf<SupplementEntity?>(null) }
    var addStockMedicine by remember { mutableStateOf<MedicineEntity?>(null) }

    Box(modifier = modifier.fillMaxSize().testTag("medicines_screen")) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Tabs: Prescriptions vs Supplements
            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Medication, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Medicines (${medicines.size})")
                        }
                    }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Spa, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Supplements (${supplements.size})")
                        }
                    }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (selectedTabIndex == 0) {
                    // Medicines List Header with prominent + Add Medicine button
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Prescription Medications",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Full user control: Add, edit, manage dosage & compartment slots",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (isEditingPermitted) {
                                Button(
                                    onClick = { showAddMedicineDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                    modifier = Modifier.testTag("btn_top_add_medicine")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("+ Add Medicine", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    if (medicines.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp)
                                    .testTag("empty_medicines_card"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(TealPrimary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Medication,
                                            contentDescription = null,
                                            tint = TealPrimary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "No Medications Added Yet",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Add your personal medications, dosage instructions, and assign them to MediBox physical compartments.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(
                                        onClick = { showAddMedicineDialog = true },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Add First Medicine")
                                    }
                                }
                            }
                        }
                    } else {
                        items(medicines) { med ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("med_card_${med.id}"),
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(TealPrimary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "C${med.compartment}",
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = med.name,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "${med.type} • ${med.strength} • Generic: ${if (med.genericName.isNotBlank()) med.genericName else med.name}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    StockBadge(quantity = med.currentQuantity, threshold = med.lowStockThreshold)
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Schedule: ${med.scheduledTime} (${med.frequency})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = med.beforeAfterFood,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = TealPrimary
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = med.instructions,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            viewModel.speakAloud("${med.name}, ${med.strength}, ${med.doseQuantity}. Schedule: ${med.scheduledTime}, ${med.beforeAfterFood}. Assigned to compartment ${med.compartment}. Current stock is ${med.currentQuantity} ${med.unit}.")
                                        }
                                    ) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = "Read Aloud", tint = TealPrimary)
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { selectedMedicineDetail = med },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("View Details", fontSize = 12.sp)
                                        }

                                        if (isInventoryEditingPermitted) {
                                            OutlinedButton(
                                                onClick = { addStockMedicine = med },
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text("+ Stock", fontSize = 12.sp)
                                            }
                                        }

                                        if (isEditingPermitted) {
                                            IconButton(
                                                onClick = { editingMedicine = med }
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit Medicine", tint = TealPrimary)
                                            }

                                            IconButton(
                                                onClick = { medicineToDelete = med }
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete Medicine", tint = AlertCoral)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                } else {
                    // Supplements List (Section 8: Editable supplements)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Daily Supplements & Vitamins",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Nutritional supplements with dedicated reminders and stock controls",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (isEditingPermitted) {
                                Button(
                                    onClick = { showAddSupplementDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberWarning),
                                    modifier = Modifier.testTag("btn_top_add_supplement")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("+ Add Supplement", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    if (supplements.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp)
                                    .testTag("empty_supplements_card"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(AmberWarning.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Spa,
                                            contentDescription = null,
                                            tint = AmberWarning,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "No Supplements Added",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Track your daily vitamins, minerals, and dietary supplements with custom timings.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(
                                        onClick = { showAddSupplementDialog = true },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AmberWarning)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Add First Supplement")
                                    }
                                }
                            }
                        }
                    } else {
                        items(supplements) { sup ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("supp_card_${sup.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Surface(
                                        color = AmberWarningContainer,
                                        shape = CircleShape,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Spa,
                                                contentDescription = null,
                                                tint = AmberWarning,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column {
                                        Text(
                                            text = sup.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "${sup.dosage} • ${sup.frequency}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Schedule: ${sup.scheduledTime} • ${sup.quantity} remaining",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberWarning
                                        )
                                    }
                                }

                                if (isEditingPermitted) {
                                    Row {
                                        IconButton(onClick = { editingSupplement = sup }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Supplement", tint = AmberWarning)
                                        }
                                        IconButton(onClick = { supplementToDelete = sup }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Supplement", tint = AlertCoral)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(70.dp))
                }
            }
        }

        // Floating Action Button
        if (isEditingPermitted) {
            FloatingActionButton(
                onClick = {
                    if (selectedTabIndex == 0) showAddMedicineDialog = true
                    else showAddSupplementDialog = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("fab_add_item"),
                containerColor = if (selectedTabIndex == 0) TealPrimary else AmberWarning,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Item")
            }
        }
    }

    // Section 7: MEDICINE DETAILS PAGE
    selectedMedicineDetail?.let { med ->
        AlertDialog(
            onDismissRequest = { selectedMedicineDetail = null },
            modifier = Modifier.testTag("dialog_medicine_details"),
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "MEDICINE DETAILS", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    IconButton(
                        onClick = {
                            viewModel.speakAloud("Medicine details for ${med.name}. Strength: ${med.strength}. Dose: ${med.doseQuantity}. Next dose at ${med.scheduledTime}. Current stock is ${med.currentQuantity} ${med.unit}.")
                        }
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = "Read Aloud", tint = TealPrimary)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Name: ${med.name}", fontWeight = FontWeight.Bold)
                    if (med.brandName.isNotBlank()) Text("Brand: ${med.brandName}")
                    if (med.genericName.isNotBlank()) Text("Generic: ${med.genericName}")
                    Text("Strength: ${med.strength}")
                    Text("Dose: ${med.doseQuantity}")
                    Text("Frequency: ${med.frequency}")
                    Text("Schedule: ${med.scheduleTimes}")
                    Text("Next dose: ${med.scheduledTime}")
                    Text("Current stock: ${med.currentQuantity} ${med.unit}")
                    Text("Low-stock threshold: ${med.lowStockThreshold} ${med.unit}")
                    Text("Compartment: ${med.compartment}")
                    Text("Instructions: ${med.instructions} (${med.beforeAfterFood})")
                    Text("Start date: ${med.startDate}")
                    Text("End date: ${med.endDate}")
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val target = med
                            selectedMedicineDetail = null
                            editingMedicine = target
                        }
                    ) {
                        Text("Edit")
                    }
                    Button(
                        onClick = {
                            val target = med
                            selectedMedicineDetail = null
                            addStockMedicine = target
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Text("Add Stock")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedMedicineDetail = null }) {
                    Text("Close")
                }
            }
        )
    }

    // Section 6: DELETE CONFIRMATION DIALOG ("Are you sure you want to delete this medicine?")
    medicineToDelete?.let { med ->
        AlertDialog(
            onDismissRequest = { medicineToDelete = null },
            title = { Text("Delete Medicine") },
            text = { Text("Are you sure you want to delete ${med.name}? This will remove it from the MediBox dispenser slot and reminder schedules.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMedicine(med)
                        medicineToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCoral)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { medicineToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Supplement Delete Confirmation
    supplementToDelete?.let { sup ->
        AlertDialog(
            onDismissRequest = { supplementToDelete = null },
            title = { Text("Delete Supplement") },
            text = { Text("Are you sure you want to delete ${sup.name}?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSupplement(sup)
                        supplementToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCoral)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { supplementToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Section 5: MEDICINE STOCK ENTRY (+ Add Stock Dialog)
    addStockMedicine?.let { med ->
        var addedQtyText by remember { mutableStateOf("10") }
        var reasonText by remember { mutableStateOf("Pharmacy prescription refill") }

        AlertDialog(
            onDismissRequest = { addStockMedicine = null },
            title = { Text("Add Stock • ${med.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Current stock: ${med.currentQuantity} ${med.unit}", fontWeight = FontWeight.Bold)
                    Text("Low-stock threshold: ${med.lowStockThreshold} ${med.unit}")
                    OutlinedTextField(
                        value = addedQtyText,
                        onValueChange = { addedQtyText = it },
                        label = { Text("Quantity to Add (e.g. 10 tablets)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { reasonText = it },
                        label = { Text("Stock Note / Pharmacy") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val added = addedQtyText.toIntOrNull() ?: 10
                        viewModel.refillStock(med.id, added, reasonText)
                        addStockMedicine = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Text("Save Stock")
                }
            },
            dismissButton = {
                TextButton(onClick = { addStockMedicine = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Section 4: ADD MEDICINE WORKING FORM
    if (showAddMedicineDialog) {
        MedicineFormDialog(
            title = "+ Add Medicine",
            initialMedicine = null,
            onDismiss = { showAddMedicineDialog = false },
            onSave = { newMed ->
                viewModel.addMedicine(newMed)
                showAddMedicineDialog = false
            }
        )
    }

    // Section 6: EDIT MEDICINE WORKING FORM
    editingMedicine?.let { med ->
        MedicineFormDialog(
            title = "Edit ${med.name}",
            initialMedicine = med,
            onDismiss = { editingMedicine = null },
            onSave = { updatedMed ->
                viewModel.updateMedicine(updatedMed)
                editingMedicine = null
            }
        )
    }

    // Section 8: ADD SUPPLEMENT FORM
    if (showAddSupplementDialog) {
        SupplementFormDialog(
            title = "+ Add Supplement",
            initialSupplement = null,
            onDismiss = { showAddSupplementDialog = false },
            onSave = { newSup ->
                viewModel.addSupplement(newSup)
                showAddSupplementDialog = false
            }
        )
    }

    // Section 8: EDIT SUPPLEMENT FORM
    editingSupplement?.let { sup ->
        SupplementFormDialog(
            title = "Edit ${sup.name}",
            initialSupplement = sup,
            onDismiss = { editingSupplement = null },
            onSave = { updatedSup ->
                viewModel.updateSupplement(updatedSup)
                editingSupplement = null
            }
        )
    }
}

@Composable
private fun MedicineFormDialog(
    title: String,
    initialMedicine: MedicineEntity?,
    onDismiss: () -> Unit,
    onSave: (MedicineEntity) -> Unit
) {
    var name by remember { mutableStateOf(initialMedicine?.name ?: "") }
    var brandName by remember { mutableStateOf(initialMedicine?.brandName ?: "") }
    var genericName by remember { mutableStateOf(initialMedicine?.genericName ?: "") }
    var type by remember { mutableStateOf(initialMedicine?.type ?: "Tablet") }
    var strength by remember { mutableStateOf(initialMedicine?.strength ?: "500 mg") }
    var doseQuantity by remember { mutableStateOf(initialMedicine?.doseQuantity ?: "1 tablet") }
    var unit by remember { mutableStateOf(initialMedicine?.unit ?: "tablets") }
    var frequency by remember { mutableStateOf(initialMedicine?.frequency ?: "Twice daily") }
    var scheduleTimes by remember { mutableStateOf(initialMedicine?.scheduleTimes ?: "08:00 AM, 08:00 PM") }
    var primaryTime by remember { mutableStateOf(initialMedicine?.scheduledTime ?: "08:00 PM") }
    var currentQuantity by remember { mutableStateOf((initialMedicine?.currentQuantity ?: 30).toString()) }
    var lowStockThreshold by remember { mutableStateOf((initialMedicine?.lowStockThreshold ?: 5).toString()) }
    var beforeAfterFood by remember { mutableStateOf(initialMedicine?.beforeAfterFood ?: "After food") }
    var instructions by remember { mutableStateOf(initialMedicine?.instructions ?: "Take with full glass of water.") }
    var compartment by remember { mutableIntStateOf(initialMedicine?.compartment ?: 1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Medicine Name *") },
                        modifier = Modifier.fillMaxWidth().testTag("input_med_name")
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = brandName,
                            onValueChange = { brandName = it },
                            label = { Text("Brand Name") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = genericName,
                            onValueChange = { genericName = it },
                            label = { Text("Generic Name") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = strength,
                            onValueChange = { strength = it },
                            label = { Text("Strength (e.g. 500 mg)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = type,
                            onValueChange = { type = it },
                            label = { Text("Type (Tablet, Capsule)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = doseQuantity,
                            onValueChange = { doseQuantity = it },
                            label = { Text("Dose (e.g. 1 tablet)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("Unit (tablets, ml)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = frequency,
                        onValueChange = { frequency = it },
                        label = { Text("Frequency (Once daily, Twice daily)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = scheduleTimes,
                        onValueChange = {
                            scheduleTimes = it
                            primaryTime = it.split(",").firstOrNull()?.trim() ?: "08:00 PM"
                        },
                        label = { Text("Schedule Times (comma-separated, e.g. 08:00 AM, 08:00 PM)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = currentQuantity,
                            onValueChange = { currentQuantity = it },
                            label = { Text("Current Stock") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lowStockThreshold,
                            onValueChange = { lowStockThreshold = it },
                            label = { Text("Low-stock Warning") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = compartment.toString(),
                            onValueChange = { compartment = it.toIntOrNull()?.coerceIn(1, 4) ?: 1 },
                            label = { Text("Compartment Slot (1-4)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = beforeAfterFood,
                            onValueChange = { beforeAfterFood = it },
                            label = { Text("Food Timing") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it },
                        label = { Text("Doctor Instructions") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val med = MedicineEntity(
                            id = initialMedicine?.id ?: "MED_${System.currentTimeMillis() % 100000}",
                            name = name,
                            brandName = brandName,
                            genericName = genericName,
                            type = type,
                            strength = strength,
                            doseQuantity = doseQuantity,
                            unit = unit,
                            frequency = frequency,
                            scheduledTime = primaryTime,
                            scheduleTimes = scheduleTimes,
                            dailyUsage = if (frequency.contains("Twice", ignoreCase = true)) 2 else if (frequency.contains("8 hours", ignoreCase = true)) 3 else 1,
                            startDate = initialMedicine?.startDate ?: "2026-10-01",
                            endDate = initialMedicine?.endDate ?: "2026-12-31",
                            totalQuantity = currentQuantity.toIntOrNull() ?: 30,
                            currentQuantity = currentQuantity.toIntOrNull() ?: 30,
                            lowStockThreshold = lowStockThreshold.toIntOrNull() ?: 5,
                            beforeAfterFood = beforeAfterFood,
                            instructions = instructions,
                            compartment = compartment
                        )
                        onSave(med)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Text("Save Medicine")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun SupplementFormDialog(
    title: String,
    initialSupplement: SupplementEntity?,
    onDismiss: () -> Unit,
    onSave: (SupplementEntity) -> Unit
) {
    var name by remember { mutableStateOf(initialSupplement?.name ?: "") }
    var dosage by remember { mutableStateOf(initialSupplement?.dosage ?: "1000 IU") }
    var frequency by remember { mutableStateOf(initialSupplement?.frequency ?: "Once daily") }
    var scheduledTime by remember { mutableStateOf(initialSupplement?.scheduledTime ?: "08:00 AM") }
    var quantity by remember { mutableStateOf((initialSupplement?.quantity ?: 30).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Supplement Name *") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dosage,
                    onValueChange = { dosage = it },
                    label = { Text("Dosage (e.g. 1000 IU, 1 capsule)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = frequency,
                    onValueChange = { frequency = it },
                    label = { Text("Frequency") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = scheduledTime,
                    onValueChange = { scheduledTime = it },
                    label = { Text("Schedule Time (e.g. 08:00 AM)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Current Stock Quantity") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val sup = SupplementEntity(
                            id = initialSupplement?.id ?: "SUP_${System.currentTimeMillis() % 100000}",
                            name = name,
                            dosage = dosage,
                            frequency = frequency,
                            quantity = quantity.toIntOrNull() ?: 30,
                            scheduledTime = scheduledTime
                        )
                        onSave(sup)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AmberWarning)
            ) {
                Text("Save Supplement")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
