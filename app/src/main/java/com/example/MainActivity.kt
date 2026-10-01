package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ConnectionBadge
import com.example.ui.components.GoogleBrandLogo
import com.example.ui.components.GoogleSignInDialog
import com.example.ui.screens.AccessibilityScreen
import com.example.ui.screens.AuthModal
import com.example.ui.screens.CaregiverScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DemoSimulatorSheet
import com.example.ui.screens.DeviceScreen
import com.example.ui.screens.HistoryAnalyticsScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LandingHeroModal
import com.example.ui.screens.MedicinesScreen
import com.example.ui.screens.NotificationsSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.AppScreen
import com.example.viewmodel.MediBoxViewModel
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {

    private val viewModel: MediBoxViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val accessibilityPrefs by viewModel.accessibilityPreferences.collectAsStateWithLifecycle()
            MyApplicationTheme(
                highContrast = accessibilityPrefs?.highContrast == true,
                largeText = accessibilityPrefs?.largeText == true
            ) {
                MediBoxApp(viewModel = viewModel)
            }
        }
    }
}

data class NavItem(
    val screen: AppScreen,
    val title: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediBoxApp(viewModel: MediBoxViewModel) {
    val context = LocalContext.current
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val user by viewModel.user.collectAsStateWithLifecycle()
    val showAuthModal by viewModel.showAuthModal.collectAsStateWithLifecycle()
    val showGoogleSignInDialog by viewModel.showGoogleSignInDialog.collectAsStateWithLifecycle()
    val showDemoSheet by viewModel.showDemoSheet.collectAsStateWithLifecycle()
    val showLandingHero by viewModel.showLandingHero.collectAsStateWithLifecycle()
    val showNotificationsSheet by viewModel.showNotificationsSheet.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val device by viewModel.device.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back handler: return to Dashboard if on sub-screen
    BackHandler(enabled = currentScreen != AppScreen.DASHBOARD) {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    val unreadCount = notifications.count { !it.isRead }

    val navItems = listOf(
        NavItem(AppScreen.DASHBOARD, "Dashboard", Icons.Default.Dashboard),
        NavItem(AppScreen.DEVICE, "MediBox", Icons.Default.Memory),
        NavItem(AppScreen.MEDICINES, "Meds", Icons.Default.Medication),
        NavItem(AppScreen.INVENTORY, "Inventory", Icons.Default.Inventory2),
        NavItem(AppScreen.HISTORY, "History", Icons.Default.Analytics),
        NavItem(AppScreen.CAREGIVER, "Caregiver", Icons.Default.HealthAndSafety)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth > 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Adaptive: NavigationRail on tablets/wide screens
            if (isWideScreen) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surface,
                    header = {
                        IconButton(onClick = { viewModel.toggleLandingHero(true) }) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(TealPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Medication,
                                    contentDescription = "MediBox",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                ) {
                    navItems.forEach { item ->
                        NavigationRailItem(
                            selected = currentScreen == item.screen,
                            onClick = { viewModel.navigateTo(item.screen) },
                            icon = { Icon(item.icon, contentDescription = item.title) },
                            label = { Text(item.title, fontSize = 10.sp) },
                            modifier = Modifier.testTag("nav_rail_${item.title.lowercase()}")
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    NavigationRailItem(
                        selected = currentScreen == AppScreen.PROFILE,
                        onClick = { viewModel.navigateTo(AppScreen.PROFILE) },
                        icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                        label = { Text("Profile", fontSize = 10.sp) }
                    )
                    NavigationRailItem(
                        selected = currentScreen == AppScreen.ACCESSIBILITY,
                        onClick = { viewModel.navigateTo(AppScreen.ACCESSIBILITY) },
                        icon = { Icon(Icons.Default.Accessibility, contentDescription = "Accessibility") },
                        label = { Text("Access", fontSize = 10.sp) }
                    )
                    NavigationRailItem(
                        selected = currentScreen == AppScreen.SETTINGS,
                        onClick = { viewModel.navigateTo(AppScreen.SETTINGS) },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                        label = { Text("Settings", fontSize = 10.sp) }
                    )
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(TealPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Medication,
                                        contentDescription = "MediBox Logo",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "MediBox",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = currentScreen.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        actions = {
                            // Active uplink indicator
                            ConnectionBadge(
                                connectionType = device?.connectionType ?: "wifi",
                                onClick = {
                                    val nextMode = if (device?.connectionType == "wifi") "ble" else "wifi"
                                    viewModel.switchConnectionMode(nextMode)
                                }
                            )

                            Spacer(modifier = Modifier.width(2.dp))

                            // Accessibility Settings Button
                            IconButton(
                                onClick = { viewModel.navigateTo(AppScreen.ACCESSIBILITY) },
                                modifier = Modifier.testTag("btn_top_accessibility")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Accessibility,
                                    contentDescription = "Accessibility Options",
                                    tint = if (currentScreen == AppScreen.ACCESSIBILITY) TealPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Profile & Doctor Button
                            IconButton(
                                onClick = { viewModel.navigateTo(AppScreen.PROFILE) },
                                modifier = Modifier.testTag("btn_top_profile")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "User Profile & Doctor",
                                    tint = if (currentScreen == AppScreen.PROFILE) TealPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Google Account Indicator / One-Click Sign-In
                            IconButton(
                                onClick = { viewModel.launchGoogleSignIn(context) },
                                modifier = Modifier.testTag("btn_top_google_account")
                            ) {
                                if (user?.authProvider == "google") {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF4285F4)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = user?.name?.firstOrNull()?.uppercase() ?: "G",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                } else {
                                    GoogleBrandLogo(modifier = Modifier.size(20.dp))
                                }
                            }

                            // Settings Button
                            IconButton(
                                onClick = { viewModel.navigateTo(AppScreen.SETTINGS) },
                                modifier = Modifier.testTag("btn_top_settings")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = if (currentScreen == AppScreen.SETTINGS) TealPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Simulator Quick Trigger
                            IconButton(
                                onClick = { viewModel.toggleDemoSheet(true) },
                                modifier = Modifier.testTag("btn_top_simulator")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Science,
                                    contentDescription = "Simulate Hardware",
                                    tint = TealPrimary
                                )
                            }

                            // Notification Center Bell with Badge
                            IconButton(
                                onClick = { viewModel.toggleNotificationsSheet(true) },
                                modifier = Modifier.testTag("btn_top_notifications")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadCount > 0) {
                                            Badge(
                                                containerColor = AlertCoral,
                                                contentColor = Color.White
                                            ) {
                                                Text("$unreadCount")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                                }
                            }

                            // Landing Hero Trigger
                            IconButton(
                                onClick = { viewModel.toggleLandingHero(true) },
                                modifier = Modifier.testTag("btn_top_info")
                            ) {
                                Icon(Icons.Default.Info, contentDescription = "App Info")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 6.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = currentScreen == item.screen
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(item.screen) },
                                    icon = { Icon(item.icon, contentDescription = item.title) },
                                    label = {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    modifier = Modifier.testTag("bottom_nav_${item.title.lowercase()}"),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = TealPrimary,
                                        selectedTextColor = TealPrimary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                AppNavigation(
                    currentScreen = currentScreen,
                    user = user,
                    viewModel = viewModel,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }

        // Demo Simulator Bottom Sheet
        if (showDemoSheet) {
            DemoSimulatorSheet(
                viewModel = viewModel,
                onDismiss = { viewModel.toggleDemoSheet(false) }
            )
        }

        // Notifications Bottom Sheet
        if (showNotificationsSheet) {
            NotificationsSheet(
                viewModel = viewModel,
                onDismiss = { viewModel.toggleNotificationsSheet(false) }
            )
        }

        // Landing Hero Modal
        if (showLandingHero) {
            LandingHeroModal(
                onDismiss = { viewModel.toggleLandingHero(false) },
                onSignIn = { viewModel.toggleAuthModal(true) },
                onSignUp = { viewModel.toggleAuthModal(true) },
                onGoogleSignIn = { viewModel.launchGoogleSignIn(context) }
            )
        }

        // Authentication Modal (Sign In / Sign Up / Forgot Password)
        if (showAuthModal) {
            AuthModal(
                viewModel = viewModel,
                onDismiss = { viewModel.toggleAuthModal(false) }
            )
        }

        // Global Google Account Chooser & OAuth Dialog
        if (showGoogleSignInDialog) {
            GoogleSignInDialog(
                onDismiss = { viewModel.toggleGoogleSignInDialog(false) },
                onAccountSelected = { name, email, photoUrl ->
                    viewModel.signInWithGoogleAccount(name, email, photoUrl) { _, _ -> }
                },
                currentAccountEmail = user?.email
            )
        }
    }
}

@Composable
fun AppNavigation(
    currentScreen: AppScreen,
    user: com.example.data.local.UserEntity?,
    viewModel: MediBoxViewModel,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = currentScreen,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        modifier = modifier.fillMaxSize(),
        label = "ScreenTransition"
    ) { screen ->
        // Protected Route Interceptor: Redirect to authentication screen if unauthenticated
        if (user == null || !user.isLoggedIn) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Access Protected",
                        modifier = Modifier.size(64.dp),
                        tint = TealPrimary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Access Protected",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "A secure authenticated session is required to access your IoT smart pill compartment and medication schedules.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { viewModel.toggleAuthModal(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Text("Sign In / Sign Up", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Render actual protected screens if user is authenticated
            when (screen) {
                AppScreen.DASHBOARD -> DashboardScreen(viewModel = viewModel)
                AppScreen.DEVICE -> DeviceScreen(viewModel = viewModel)
                AppScreen.MEDICINES -> MedicinesScreen(viewModel = viewModel)
                AppScreen.INVENTORY -> InventoryScreen(viewModel = viewModel)
                AppScreen.HISTORY -> HistoryAnalyticsScreen(viewModel = viewModel)
                AppScreen.CAREGIVER -> CaregiverScreen(viewModel = viewModel)
                AppScreen.PROFILE -> ProfileScreen(viewModel = viewModel)
                AppScreen.SETTINGS -> SettingsScreen(viewModel = viewModel)
                AppScreen.ACCESSIBILITY -> AccessibilityScreen(viewModel = viewModel)
            }
        }
    }
}
