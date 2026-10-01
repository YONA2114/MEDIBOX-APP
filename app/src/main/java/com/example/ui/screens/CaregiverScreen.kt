package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ConnectionBadge
import com.example.ui.components.MedicalSafetyBanner
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.AlertCoralContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MintSuccessContainer
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.MediBoxViewModel
import com.example.viewmodel.UserRole
import com.example.viewmodel.CaregiverInvite
import com.example.viewmodel.AuditLog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaregiverScreen(
    viewModel: MediBoxViewModel,
    modifier: Modifier = Modifier
) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val device by viewModel.device.collectAsStateWithLifecycle()
    val medicines by viewModel.medicines.collectAsStateWithLifecycle()
    val logs by viewModel.medicationLogs.collectAsStateWithLifecycle()
    val activeRole by viewModel.activeRole.collectAsStateWithLifecycle()
    val invites by viewModel.caregiverInvites.collectAsStateWithLifecycle()
    val auditTrail by viewModel.auditLogs.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val isCaregiverMode = user?.isCaregiverMode ?: false
    val lowStockMeds = medicines.filter { it.currentQuantity <= it.lowStockThreshold }
    val missedLogs = logs.filter { it.status == "MISSED" }.take(3)

    // Secure Invite Form States
    var inviteEmail by remember { mutableStateOf("") }
    var inviteRelation by remember { mutableStateOf("") }
    var viewMed by remember { mutableStateOf(true) }
    var viewAdh by remember { mutableStateOf(true) }
    var viewInv by remember { mutableStateOf(true) }
    var viewDev by remember { mutableStateOf(true) }
    var editMed by remember { mutableStateOf(false) }
    var editInv by remember { mutableStateOf(false) }

    // RLS Policy display tab selection
    var rlsTableSelected by remember { mutableStateOf("medicines") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("caregiver_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Mode Header & Switcher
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(TealPrimary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.HealthAndSafety,
                                contentDescription = null,
                                tint = TealPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Caregiver Oversight Portal",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                              )
                            Text(
                                text = if (isCaregiverMode) "Active Remote Oversight" else "Oversight Standby",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCaregiverMode) MintSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Switch(
                        checked = isCaregiverMode,
                        onCheckedChange = { viewModel.toggleCaregiverMode() },
                        modifier = Modifier.testTag("switch_caregiver_mode")
                    )
                }
            }
        }

        // 1. Role Authorization Simulator (Crucial for Demo/Testing Security Boundaries)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "RBAC Sandbox (Role-Based Access Control)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Switch active role to evaluate authorization checks and UI masking across the MediBox app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(UserRole.values()) { role ->
                            val isSelected = activeRole == role
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.switchActiveRole(role) },
                                label = { Text(role.name, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TealPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        // 2. Patient Snapshot Card (Filtered by Active Role Permissions)
        item {
            val showMedicalDetails = when (activeRole) {
                UserRole.PATIENT -> true
                UserRole.CAREGIVER -> invites.find { it.email == "robert.jenkins@care.health" }?.viewMedication ?: true
                UserRole.ADMIN -> false // Administrators must NOT automatically see private medication schedules
                UserRole.DEVICE -> false
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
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
                        Text(
                            text = "Monitored Patient Profile",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!showMedicalDetails) {
                            Surface(
                                color = AlertCoral.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = AlertCoral, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Masked", fontSize = 10.sp, color = AlertCoral, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (showMedicalDetails) (user?.name ?: "Sarah Jenkins") else "Patient Identity Protected",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Timezone: ${user?.timezone ?: "UTC-7"} • MediBox ID: ${device?.deviceId ?: "MEDIBOX-001"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Compliance Score", style = MaterialTheme.typography.labelSmall)
                            Text(
                                if (showMedicalDetails) "${metrics.adherencePercent}%" else "🔒 Masked",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (metrics.adherencePercent >= 80) MintSuccess else AlertCoral
                                )
                            )
                        }
                        Column {
                            Text("Device Battery", style = MaterialTheme.typography.labelSmall)
                            Text(
                                "${device?.batteryLevel ?: 78}%",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Column {
                            Text("Active Connection", style = MaterialTheme.typography.labelSmall)
                            Spacer(modifier = Modifier.height(2.dp))
                            ConnectionBadge(connectionType = device?.connectionType ?: "wifi")
                        }
                    }
                }
            }
        }

        // Missed Doses Alert Section (Authorized for Patient/Caregiver with View Adherence)
        if (missedLogs.isNotEmpty()) {
            val showAdherence = when (activeRole) {
                UserRole.PATIENT -> true
                UserRole.CAREGIVER -> invites.find { it.email == "robert.jenkins@care.health" }?.viewAdherence ?: true
                UserRole.ADMIN -> false
                UserRole.DEVICE -> false
            }

            if (showAdherence) {
                item {
                    Text(
                        text = "⚠️ Missed Doses Requiring Follow-Up",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AlertCoral
                    )
                }

                items(missedLogs) { log ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = AlertCoralContainer)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = log.medicineName,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                    color = AlertCoral
                                )
                                Text(
                                    text = "Scheduled for ${log.scheduledTime} (Compartment ${log.compartment})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF7F1D1D)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.testBuzzer()
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Chime Box", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // 3. Caregiver Grant Form & Authorization Management (Patient Exclusive Settings)
        item {
            Text(
                text = "Secure Caregiver Authorization",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Invite New Caregiver",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TealPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Patient must explicitly enter their caregiver's email and select granular permissions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = inviteEmail,
                        onValueChange = { inviteEmail = it },
                        label = { Text("Caregiver Email") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TealPrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = inviteRelation,
                        onValueChange = { inviteRelation = it },
                        label = { Text("Relationship (e.g. Spouse, Physician, Nurse)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TealPrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Granular Access Permissions",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Permission Switch grid
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(checked = viewMed, onCheckedChange = { viewMed = it })
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text("View Medication", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                Text("See medication schedules, compartments, and dosage.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(checked = viewAdh, onCheckedChange = { viewAdh = it })
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text("View Adherence", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                Text("See taken logs, missed warnings, and compliance scores.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(checked = viewInv, onCheckedChange = { viewInv = it })
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text("View Inventory", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                Text("See remaining tablets, stock levels, and threshold warnings.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(checked = viewDev, onCheckedChange = { viewDev = it })
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text("View Device Status", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                Text("See hardware heartbeat, ESP32 status, and battery.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(checked = editMed, onCheckedChange = { editMed = it })
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text("Edit Medication (Optional Write Access)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                Text("Permit caregiver to alter prescription schedules remotely.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(checked = editInv, onCheckedChange = { editInv = it })
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text("Edit Inventory (Optional Write Access)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                Text("Permit caregiver to refill or correct stock counts.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            viewModel.inviteCaregiver(inviteEmail, inviteRelation)
                            inviteEmail = ""
                            inviteRelation = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send Secure Invitation")
                    }
                }
            }
        }

        // Directory of Invited/Active Caregivers
        if (invites.isNotEmpty()) {
            item {
                Text(
                    text = "Active Authorized Caregivers",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            items(invites) { invite ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = invite.email,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = invite.relation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Surface(
                                color = if (invite.status == "AUTHORIZED") MintSuccessContainer else Color(0xFFFEF3C7),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = invite.status,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (invite.status == "AUTHORIZED") MintSuccess else AmberWarning
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Permissions chips
                        Text(text = "Granted Access Permissions:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (invite.viewMedication) SuggestionChip(onClick = {}, label = { Text("Meds", fontSize = 10.sp) })
                            if (invite.viewAdherence) SuggestionChip(onClick = {}, label = { Text("Adherence", fontSize = 10.sp) })
                            if (invite.viewInventory) SuggestionChip(onClick = {}, label = { Text("Stock", fontSize = 10.sp) })
                            if (invite.viewDevice) SuggestionChip(onClick = {}, label = { Text("IoT Device", fontSize = 10.sp) })
                            if (invite.editMedication) SuggestionChip(onClick = {}, label = { Text("Write Meds", fontSize = 10.sp) })
                            if (invite.editInventory) SuggestionChip(onClick = {}, label = { Text("Write Stock", fontSize = 10.sp) })
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = { viewModel.revokeCaregiver(invite.email) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = AlertCoral.copy(alpha = 0.12f), contentColor = AlertCoral),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Revoke Access Immediately", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 4. Immutable Security Audit Trail Logs (Section 18)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🔒 Security & Audit Log (Immutable)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }

        items(auditTrail) { audit ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = audit.action,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = TealPrimary
                        )
                        Text(
                            text = audit.timestamp,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Target: ${audit.target}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Actor: ${audit.actor}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Source: ${audit.source}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TealPrimary
                        )
                    }
                }
            }
        }

        // 5. Supabase Postgres RLS (Row Level Security) Code Viewers (Section 14)
        item {
            Text(
                text = "⚡ Backend Database RLS Policy (Supabase)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Supabase PostgreSQL RLS Rules",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TealPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Row-level security policies enforce authorization on the database-level, verifying session-token uid against record columns.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Tab selector
                    ScrollableTabRow(
                        selectedTabIndex = when (rlsTableSelected) {
                            "medicines" -> 0
                            "logs" -> 1
                            "caregiver" -> 2
                            "firestore" -> 3
                            else -> 0
                        },
                        edgePadding = 0.dp,
                        containerColor = Color.Transparent
                    ) {
                        Tab(selected = rlsTableSelected == "medicines", onClick = { rlsTableSelected = "medicines" }) {
                            Text("medicines", modifier = Modifier.padding(vertical = 8.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Tab(selected = rlsTableSelected == "logs", onClick = { rlsTableSelected = "logs" }) {
                            Text("medication_logs", modifier = Modifier.padding(vertical = 8.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Tab(selected = rlsTableSelected == "caregiver", onClick = { rlsTableSelected = "caregiver" }) {
                            Text("caregivers", modifier = Modifier.padding(vertical = 8.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Tab(selected = rlsTableSelected == "firestore", onClick = { rlsTableSelected = "firestore" }) {
                            Text("firestore.rules", modifier = Modifier.padding(vertical = 8.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val rlsSql = when (rlsTableSelected) {
                        "medicines" -> """
-- Enable Row Level Security (RLS)
ALTER TABLE medicines ENABLE ROW LEVEL SECURITY;

-- Policy 1: Patient owns full CRUD
CREATE POLICY patient_all_crud ON medicines
    FOR ALL
    USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

-- Policy 2: Caregiver View/Edit check
CREATE POLICY caregiver_view_meds ON medicines
    FOR SELECT
    USING (
        EXISTS (
            SELECT 1 FROM caregiver_permissions
            WHERE caregiver_email = auth.email()
              AND patient_id = medicines.user_id
              AND view_medication = true
        )
    );
                        """.trimIndent()

                        "logs" -> """
-- Enable Row Level Security (RLS)
ALTER TABLE medication_logs ENABLE ROW LEVEL SECURITY;

-- Policy 1: Patients read their logs
CREATE POLICY patient_select_logs ON medication_logs
    FOR SELECT
    USING (auth.uid() = user_id);

-- Policy 2: Caregiver View Adherence
CREATE POLICY caregiver_select_logs ON medication_logs
    FOR SELECT
    USING (
        EXISTS (
            SELECT 1 FROM caregiver_permissions
            WHERE caregiver_email = auth.email()
              AND patient_id = medication_logs.user_id
              AND view_adherence = true
        )
    );

-- Policy 3: ESP32 device post events
CREATE POLICY device_insert_logs ON medication_logs
    FOR INSERT
    WITH CHECK (
        EXISTS (
            SELECT 1 FROM devices
            WHERE device_id = medication_logs.device_id
              AND auth_token = current_setting('request.headers')::json->>'device-token'
        )
    );
                        """.trimIndent()

                        "caregiver" -> """
-- Enable Row Level Security (RLS)
ALTER TABLE caregiver_permissions ENABLE ROW LEVEL SECURITY;

-- Policy: Patients manage caregiver entries
CREATE POLICY patient_manage_permissions ON caregiver_permissions
    FOR ALL
    USING (auth.uid() = patient_id)
    WITH CHECK (auth.uid() = patient_id);

-- Policy: Caregivers read their permissions
CREATE POLICY caregiver_select_permissions ON caregiver_permissions
    FOR SELECT
    USING (caregiver_email = auth.email());
                        """.trimIndent()

                        "firestore" -> """
// Firebase Security Rules (RLS Equivalent for Cloud Firestore)
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    function isAuthenticated() { return request.auth != null; }
    function isOwner(userId) { return isAuthenticated() && request.auth.uid == userId; }
    function isCaregiver(patId, perm) {
      return isAuthenticated() && 
        exists(/databases/$(database)/documents/caregiver_access/$(patId + "_" + request.auth.token.email)) &&
        get(/databases/$(database)/documents/caregiver_access/$(patId + "_" + request.auth.token.email)).data[perm] == true;
    }

    match /medicines/{medicineId} {
      allow read: if isOwner(resource.data.userId) || isCaregiver(resource.data.userId, "viewMedication");
      allow create: if isOwner(request.resource.data.userId);
      allow update, delete: if isOwner(resource.data.userId) || isCaregiver(resource.data.userId, "editMedication");
    }

    match /medication_events/{eventId} {
      allow read: if isOwner(resource.data.userId) || isCaregiver(resource.data.userId, "viewAdherence");
      allow create: if isOwner(request.resource.data.userId);
      allow update, delete: if false; // Immutable medication logs
    }

    match /caregiver_access/{accessId} {
      allow read: if isAuthenticated() && (request.auth.uid == resource.data.patientId || request.auth.token.email == resource.data.caregiverEmail);
      allow create, update, delete: if isAuthenticated() && request.auth.uid == request.resource.data.patientId;
    }
  }
}
                        """.trimIndent()

                        else -> ""
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0F172A))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = rlsSql,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color(0xFF38BDF8)
                        )
                    }
                }
            }
        }

        item {
            MedicalSafetyBanner()
        }

        item {
            Spacer(modifier = Modifier.height(70.dp))
        }
    }
}
