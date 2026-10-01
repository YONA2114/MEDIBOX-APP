package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.DoctorEntity
import com.example.data.local.UserEntity
import com.example.ui.components.GoogleBrandLogo
import com.example.ui.components.GoogleSignInButton
import com.example.ui.components.MedicalSafetyBanner
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.MediBoxViewModel

@Composable
fun ProfileScreen(
    viewModel: MediBoxViewModel,
    modifier: Modifier = Modifier
) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val doctor by viewModel.doctor.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val currentUser = user ?: UserEntity()
    val currentDoctor = doctor ?: DoctorEntity()

    var isEditingProfile by remember { mutableStateOf(false) }
    var isEditingDoctor by remember { mutableStateOf(false) }

    // User Profile Edit States
    var name by remember(currentUser) { mutableStateOf(currentUser.name) }
    var email by remember(currentUser) { mutableStateOf(currentUser.email) }
    var phone by remember(currentUser) { mutableStateOf(currentUser.phone) }
    var dob by remember(currentUser) { mutableStateOf(currentUser.dob) }
    var address by remember(currentUser) { mutableStateOf(currentUser.address) }
    var emergencyContact by remember(currentUser) { mutableStateOf(currentUser.emergencyContactName) }
    var emergencyPhone by remember(currentUser) { mutableStateOf(currentUser.emergencyContactPhone) }

    // Doctor Edit States
    var docName by remember(currentDoctor) { mutableStateOf(currentDoctor.doctorName) }
    var docSpecialty by remember(currentDoctor) { mutableStateOf(currentDoctor.specialty) }
    var docPhone by remember(currentDoctor) { mutableStateOf(currentDoctor.phone) }
    var docEmail by remember(currentDoctor) { mutableStateOf(currentDoctor.email) }
    var docHospital by remember(currentDoctor) { mutableStateOf(currentDoctor.hospitalClinic) }
    var docClinicPhone by remember(currentDoctor) { mutableStateOf(currentDoctor.clinicPhone) }
    var docAddress by remember(currentDoctor) { mutableStateOf(currentDoctor.address) }
    var docNotes by remember(currentDoctor) { mutableStateOf(currentDoctor.notes) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Page Title
        item {
            Column {
                Text(
                    text = "Profile & Healthcare Team",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Manage your personal health record and primary medical contacts",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Google Identity & Account Integration Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("google_auth_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (currentUser.authProvider == "google") Color(0xFFF8FAFC)
                    else MaterialTheme.colorScheme.surface
                ),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GoogleBrandLogo(modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (currentUser.authProvider == "google") "Google Account Connected" else "Google Sign-In & Sync",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = if (currentUser.authProvider == "google") "OAuth 2.0 Health Profile Linked" else "One-tap secure access",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (currentUser.authProvider == "google") {
                            Surface(
                                color = Color(0xFF34A853).copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "VERIFIED",
                                    color = Color(0xFF1E7E34),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (currentUser.authProvider == "google") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF4285F4)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = currentUser.name.firstOrNull()?.uppercase() ?: "G",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentUser.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = currentUser.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val context = LocalContext.current
                            Button(
                                onClick = { viewModel.launchGoogleSignIn(context) },
                                modifier = Modifier.weight(1f).testTag("btn_switch_google_account"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4))
                            ) {
                                Text("Switch Account", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { viewModel.disconnectGoogleAccount() },
                                modifier = Modifier.weight(1f).testTag("btn_unlink_google"),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Unlink Google", fontSize = 12.sp)
                            }
                        }
                    } else {
                        Text(
                            text = "Link your Google account to automatically sync your medication schedules, caregiver alerts, and emergency contact details across devices.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        val context = LocalContext.current
                        GoogleSignInButton(
                            onClick = { viewModel.launchGoogleSignIn(context) },
                            text = "Sign in with Google",
                            modifier = Modifier.testTag("btn_profile_google_signin")
                        )
                    }
                }
            }
        }

        // Section 2: Personal Information Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("personal_info_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(TealPrimary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = TealPrimary)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Personal Information",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (isEditingProfile) {
                        // Editable Form Fields
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Full Name") },
                            modifier = Modifier.fillMaxWidth().testTag("input_profile_name")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email Address") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Phone Number") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = dob,
                                onValueChange = { dob = it },
                                label = { Text("Date of Birth") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Home Address") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = emergencyContact,
                                onValueChange = { emergencyContact = it },
                                label = { Text("Emergency Contact") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = emergencyPhone,
                                onValueChange = { emergencyPhone = it },
                                label = { Text("Emergency Phone") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    // Reset to current DB values
                                    name = currentUser.name
                                    email = currentUser.email
                                    phone = currentUser.phone
                                    dob = currentUser.dob
                                    address = currentUser.address
                                    emergencyContact = currentUser.emergencyContactName
                                    emergencyPhone = currentUser.emergencyContactPhone
                                    isEditingProfile = false
                                }
                            ) {
                                Text("Cancel")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val updated = currentUser.copy(
                                        name = name,
                                        email = email,
                                        phone = phone,
                                        dob = dob,
                                        address = address,
                                        emergencyContactName = emergencyContact,
                                        emergencyContactPhone = emergencyPhone
                                    )
                                    viewModel.updateUserProfile(updated)
                                    isEditingProfile = false
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                modifier = Modifier.testTag("btn_save_profile")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save Changes")
                            }
                        }
                    } else {
                        // Display Mode
                        ProfileField("Full Name", currentUser.name)
                        ProfileField("Date of Birth", currentUser.dob)
                        ProfileField("Phone Number", currentUser.phone)
                        ProfileField("Email Address", currentUser.email)
                        ProfileField("Address", currentUser.address)
                        ProfileField("Emergency Contact", "${currentUser.emergencyContactName} • ${currentUser.emergencyContactPhone}")

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = { isEditingProfile = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .testTag("btn_edit_profile")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "✏️ Edit Profile",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Section 3: Dedicated Doctor / Healthcare Provider
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("doctor_info_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2563EB).copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.LocalHospital, contentDescription = null, tint = Color(0xFF2563EB))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Primary Healthcare Provider",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Assigned supervising physician",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (isEditingDoctor) {
                        // Editable Doctor Form Fields
                        OutlinedTextField(
                            value = docName,
                            onValueChange = { docName = it },
                            label = { Text("Doctor's Full Name *") },
                            modifier = Modifier.fillMaxWidth().testTag("input_doc_name")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = docSpecialty,
                                onValueChange = { docSpecialty = it },
                                label = { Text("Specialty (e.g. Cardiologist)") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = docPhone,
                                onValueChange = { docPhone = it },
                                label = { Text("Doctor's Phone") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = docEmail,
                            onValueChange = { docEmail = it },
                            label = { Text("Doctor's Email") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = docHospital,
                            onValueChange = { docHospital = it },
                            label = { Text("Hospital / Clinic Name") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = docClinicPhone,
                                onValueChange = { docClinicPhone = it },
                                label = { Text("Clinic Phone") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = docAddress,
                                onValueChange = { docAddress = it },
                                label = { Text("Clinic Address") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = docNotes,
                            onValueChange = { docNotes = it },
                            label = { Text("Consultation Notes / Instructions") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { isEditingDoctor = false }) {
                                Text("Cancel")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val updated = currentDoctor.copy(
                                        doctorName = docName,
                                        specialty = docSpecialty,
                                        phone = docPhone,
                                        email = docEmail,
                                        hospitalClinic = docHospital,
                                        clinicPhone = docClinicPhone,
                                        address = docAddress,
                                        notes = docNotes
                                    )
                                    viewModel.updateDoctor(updated)
                                    isEditingDoctor = false
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                modifier = Modifier.testTag("btn_save_doctor")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save Doctor")
                            }
                        }
                    } else {
                        // Display Doctor Details
                        Text(
                            text = currentDoctor.doctorName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = currentDoctor.specialty,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF2563EB)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        ProfileField("📞 Direct Contact", currentDoctor.phone)
                        ProfileField("✉ Doctor Email", currentDoctor.email)
                        ProfileField("🏥 Hospital / Clinic", "${currentDoctor.hospitalClinic} • ${currentDoctor.clinicPhone}")
                        ProfileField("📍 Clinic Address", currentDoctor.address)
                        ProfileField("📝 Clinical Notes", currentDoctor.notes)

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = { isEditingDoctor = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .testTag("btn_edit_doctor"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "✏️ Edit Doctor",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_DIAL).apply {
                                        data = Uri.parse("tel:${currentDoctor.phone}")
                                    }
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Call Doctor", maxLines = 1, softWrap = false)
                            }

                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:${currentDoctor.email}")
                                    }
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Email Clinic", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        item {
            MedicalSafetyBanner()
        }
    }
}

@Composable
private fun ProfileField(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = if (value.isNotBlank()) value else "Not specified",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
