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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.local.AccessibilityPreferencesEntity
import com.example.ui.components.MedicalSafetyBanner
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.MediBoxViewModel

@Composable
fun AccessibilityScreen(
    viewModel: MediBoxViewModel,
    modifier: Modifier = Modifier
) {
    val prefs by viewModel.accessibilityPreferences.collectAsStateWithLifecycle()
    val currentPrefs = prefs ?: AccessibilityPreferencesEntity()

    var selectedMode by remember(currentPrefs) { mutableStateOf(currentPrefs.accessibilityMode) }
    var largeText by remember(currentPrefs) { mutableStateOf(currentPrefs.largeText) }
    var highContrast by remember(currentPrefs) { mutableStateOf(currentPrefs.highContrast) }
    var readAloud by remember(currentPrefs) { mutableStateOf(currentPrefs.readAloud) }
    var vibrationAlerts by remember(currentPrefs) { mutableStateOf(currentPrefs.vibrationAlerts) }
    var reduceAnimations by remember(currentPrefs) { mutableStateOf(currentPrefs.reduceAnimations) }
    var keyboardNavigation by remember(currentPrefs) { mutableStateOf(currentPrefs.keyboardNavigation) }

    fun saveChanges(
        newMode: String = selectedMode,
        lt: Boolean = largeText,
        hc: Boolean = highContrast,
        ra: Boolean = readAloud,
        va: Boolean = vibrationAlerts,
        raAnim: Boolean = reduceAnimations,
        kb: Boolean = keyboardNavigation
    ) {
        val updated = currentPrefs.copy(
            accessibilityMode = newMode,
            largeText = lt,
            highContrast = hc,
            readAloud = ra,
            vibrationAlerts = va,
            reduceAnimations = raAnim,
            keyboardNavigation = kb
        )
        viewModel.updateAccessibilityPreferences(updated)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("accessibility_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Column {
                Text(
                    text = "Accessibility & Inclusive Controls",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tailored support for blind, visually impaired, deaf, hard-of-hearing, and motor accessibility",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Accessibility Presets Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("accessibility_presets_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Quick Accessibility Profiles",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Choose a preset or configure custom individual preferences",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedMode == "STANDARD",
                            onClick = {
                                selectedMode = "STANDARD"
                                largeText = false
                                highContrast = false
                                readAloud = false
                                vibrationAlerts = true
                                saveChanges("STANDARD", false, false, false, true, false, false)
                            },
                            label = { Text("Standard") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = selectedMode == "VISION",
                            onClick = {
                                selectedMode = "VISION"
                                largeText = true
                                highContrast = true
                                readAloud = true
                                saveChanges("VISION", true, true, true, vibrationAlerts, reduceAnimations, keyboardNavigation)
                            },
                            label = { Text("👁️ Vision") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = selectedMode == "HEARING",
                            onClick = {
                                selectedMode = "HEARING"
                                vibrationAlerts = true
                                saveChanges("HEARING", largeText, highContrast, readAloud, true, reduceAnimations, keyboardNavigation)
                            },
                            label = { Text("📳 Hearing") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Section 11: Text-To-Speech Read Aloud
        item {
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(TealPrimary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.VolumeUp, contentDescription = null, tint = TealPrimary)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "🔊 Read Aloud (Text-to-Speech)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Speaks medicine names, dosage, and alerts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = readAloud,
                            onCheckedChange = {
                                readAloud = it
                                saveChanges(ra = it)
                            },
                            modifier = Modifier.testTag("switch_read_aloud")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            viewModel.speakAloud("Your next scheduled medication is Paracetamol, 500 milligrams. Take one tablet from MediBox compartment one after food.")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test Speech: 'Next Medication Announcement'")
                    }
                }
            }
        }

        // Section 12: Vibration Alerts (Deaf / Hard-of-Hearing)
        item {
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF6366F1).copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Vibration, contentDescription = null, tint = Color(0xFF6366F1))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "📳 Vibration & Haptic Alerts",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Multi-pulse tactile feedback for dose reminders",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = vibrationAlerts,
                            onCheckedChange = {
                                vibrationAlerts = it
                                saveChanges(va = it)
                            },
                            modifier = Modifier.testTag("switch_vibration_alerts")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { viewModel.testVibration() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Vibration, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test Haptic Vibration Pulse")
                    }
                }
            }
        }

        // Visual & Motor Controls
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Visual & Motor Interface Adjustments",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    // Large Text
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Large Text Mode", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            Text("Scales typography for enhanced legibility", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Checkbox(
                            checked = largeText,
                            onCheckedChange = {
                                largeText = it
                                saveChanges(lt = it)
                            }
                        )
                    }

                    Divider()

                    // High Contrast
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("High Contrast Display", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            Text("Increases color contrast for WCAG AAA compliance", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Checkbox(
                            checked = highContrast,
                            onCheckedChange = {
                                highContrast = it
                                saveChanges(hc = it)
                            }
                        )
                    }

                    Divider()

                    // Reduce Animations
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Reduce Animations", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            Text("Minimizes motion transitions across screens", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Checkbox(
                            checked = reduceAnimations,
                            onCheckedChange = {
                                reduceAnimations = it
                                saveChanges(raAnim = it)
                            }
                        )
                    }

                    Divider()

                    // Touch / Text Guarantee (Non-speaking users)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.TouchApp, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "100% of MediBox actions are fully accessible via touch, text, and physical buttons without voice dependency.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            MedicalSafetyBanner()
        }
    }
}
