package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.local.UserAppPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.ConnectionStatus
import com.example.data.model.FamilyConnection
import com.example.data.model.UserProfile
import com.example.service.CollegeLocationManager
import com.example.service.ScreenTimeMonitor
import com.example.ui.components.EmeraldSecondaryButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusWarning
import com.example.util.MotherStrings

@Composable
fun SettingsScreen(
    profile: UserProfile?,
    preferences: UserAppPreferences,
    studentConnections: List<FamilyConnection>,
    onToggleLanguage: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onUpdateNotifPref: (attendance: Boolean?, screenTime: Boolean?, expense: Boolean?, tasks: Boolean?) -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenMotherPairing: () -> Unit,
    onOpenPermissions: () -> Unit,
    onDeleteAllData: () -> Unit,
    onSignOut: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account Data?") },
            text = { Text("This permanently deletes your marks, attendance logs, pocket money plans, tasks, AI history, and local memory from Mother AI, then signs you out.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteAllData()
                }) {
                    Text("Delete Everything", color = StatusAlert)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = if (preferences.language == AppLanguage.TE) "సెట్టింగ్స్ & గోప్యత" else "Settings & Controls",
                subtitle = MotherStrings.finalTagline(preferences.language)
            )
        }

        // Profile Summary
        item {
            GlassCard(highlightGold = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(profile?.name ?: "Student", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            Text("${profile?.role ?: "STUDENT"} • ${profile?.email.orEmpty()}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    StatusPill(profile?.role ?: "STUDENT", MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(12.dp))
                EmeraldSecondaryButton(
                    text = "Edit Student / Mother Profile",
                    onClick = onOpenEditProfile,
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_button")
                )
            }
        }

        // Appearance & Language
        item {
            GlassCard {
                Text("Language & Appearance", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bilingual Language (EN / తెలుగు)", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                        Text("Applies across UI, AI Mother chat, voice & alerts", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LanguageToggleChip(isTelugu = preferences.language == AppLanguage.TE, onToggle = onToggleLanguage)
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Midnight Emerald Glass Theme", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
                        Text("Toggle dark emerald or soft light glass mode", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = preferences.darkTheme, onCheckedChange = onToggleDarkTheme)
                }
            }
        }

        // Family Pairing & Permissions
        item {
            GlassCard {
                Text("Family & Privacy Controls", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(10.dp))
                val conn = studentConnections.firstOrNull()
                EmeraldSecondaryButton(
                    text = if (conn == null) "Register Mother's Device" else "Mother Link: ${conn.motherName} (${conn.verificationStatus})",
                    icon = Icons.Default.FamilyRestroom,
                    onClick = onOpenMotherPairing,
                    modifier = Modifier.fillMaxWidth().testTag("open_mother_pairing_button")
                )
                Spacer(Modifier.height(10.dp))
                EmeraldSecondaryButton(
                    text = "Manage Permissions (Camera, Mic, GPS, Usage)",
                    icon = Icons.Default.Security,
                    onClick = onOpenPermissions,
                    modifier = Modifier.fillMaxWidth().testTag("open_permissions_button")
                )
            }
        }

        // Notification Toggles
        item {
            GlassCard {
                Text("Notification Categories", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(8.dp))
                PrefSwitchRow("College Attendance Alerts", preferences.attendanceAlertsEnabled) {
                    onUpdateNotifPref(it, null, null, null)
                }
                PrefSwitchRow("5-Hour Screen Time Warnings", preferences.screenTimeAlertsEnabled) {
                    onUpdateNotifPref(null, it, null, null)
                }
                PrefSwitchRow("Pocket Money Budget Alerts", preferences.expenseAlertsEnabled) {
                    onUpdateNotifPref(null, null, it, null)
                }
                PrefSwitchRow("Routine & Exam Reminders", preferences.taskRemindersEnabled) {
                    onUpdateNotifPref(null, null, null, it)
                }
            }
        }

        // Sign Out & Delete Data
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAlert),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("delete_data_button")
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Delete All My Cloud Data")
                }
            }
        }
    }
}

@Composable
private fun PrefSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun MotherRegistrationScreen(
    existingConnection: FamilyConnection?,
    onSaveConnection: (
        motherName: String,
        motherEmail: String,
        motherPhone: String,
        attAlerts: Boolean,
        screenAlerts: Boolean,
        expAlerts: Boolean,
        smsEnabled: Boolean
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var motherName by remember(existingConnection) { mutableStateOf(existingConnection?.motherName.orEmpty()) }
    var motherEmail by remember(existingConnection) { mutableStateOf(existingConnection?.motherEmail.orEmpty()) }
    var motherPhone by remember(existingConnection) { mutableStateOf(existingConnection?.motherPhone.orEmpty()) }
    var attAlerts by remember(existingConnection) { mutableStateOf(existingConnection?.attendanceAlertsEnabled ?: true) }
    var screenAlerts by remember(existingConnection) { mutableStateOf(existingConnection?.screenTimeAlertsEnabled ?: true) }
    var expAlerts by remember(existingConnection) { mutableStateOf(existingConnection?.expenseAlertsEnabled ?: true) }
    var smsGateway by remember(existingConnection) { mutableStateOf(existingConnection?.smsGatewayEnabled ?: false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("mother_reg_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Mother's Device Registration", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.secondary)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (existingConnection != null) {
                item {
                    val verified = existingConnection.verificationStatus == ConnectionStatus.VERIFIED.name
                    GlassCard(highlightGold = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Connection Status", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            StatusPill(
                                label = existingConnection.verificationStatus,
                                color = if (verified) StatusPresent else StatusWarning
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (verified)
                                "${existingConnection.motherName} is linked and receives real-time in-app alerts."
                            else
                                "Ask ${existingConnection.motherName} to sign into Mother AI with ${existingConnection.motherEmail} (Mother role) to accept invite code ${existingConnection.inviteCode}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                GlassCard {
                    OutlinedTextField(
                        value = motherName,
                        onValueChange = { motherName = it },
                        label = { Text("Mother's Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("mother_name_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = motherEmail,
                        onValueChange = { motherEmail = it },
                        label = { Text("Mother's Google Email (for linked Mother account)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("mother_email_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = motherPhone,
                        onValueChange = { motherPhone = it },
                        label = { Text("Mother's Phone Number (optional SMS gateway)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("mother_phone_input")
                    )

                    Spacer(Modifier.height(14.dp))
                    Text("Alert Permissions Shared With Mother", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(6.dp))
                    PrefSwitchRow("Attendance Not-Detected Alerts", attAlerts) { attAlerts = it }
                    PrefSwitchRow("5-Hour Screen Time Warnings", screenAlerts) { screenAlerts = it }
                    PrefSwitchRow("Budget Overspend Alerts", expAlerts) { expAlerts = it }
                    PrefSwitchRow("Flag Alerts for Cloud SMS Gateway", smsGateway) { smsGateway = it }

                    if (smsGateway) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Note: Mother AI respects Google Play privacy policy and never sends silent background SMS from your phone. Cloud SMS delivery requires a server SMS gateway; you can also compose a manual SMS below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (motherPhone.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            EmeraldSecondaryButton(
                                text = "Send Test Message via SMS App",
                                icon = Icons.Default.Sms,
                                onClick = {
                                    val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${motherPhone.trim()}")).apply {
                                        putExtra("sms_body", "Mother AI: Connected to receive college attendance & wellness updates.")
                                    }
                                    runCatching { context.startActivity(smsIntent) }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    GoldPrimaryButton(
                        text = "Save & Send Mother Invite",
                        onClick = { onSaveConnection(motherName, motherEmail, motherPhone, attAlerts, screenAlerts, expAlerts, smsGateway) },
                        modifier = Modifier.fillMaxWidth().testTag("save_mother_connection_button")
                    )
                }
            }
        }
    }
}

private data class PermissionItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val granted: Boolean,
    val actionLabel: String,
    val onAction: () -> Unit
)

@Composable
fun PermissionsManagerScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshTick++
    }

    val singlePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }

    val multiPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshTick++ }

    val openAppSettings = {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    // Recompute permission state whenever refreshTick increments
    val items = remember(refreshTick) {
        val hasCamera = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val hasFgLoc = CollegeLocationManager.hasForegroundLocationPermission(context)
        val hasBgLoc = CollegeLocationManager.hasBackgroundLocationPermission(context)
        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
        val hasUsage = ScreenTimeMonitor.hasUsageAccessPermission(context)

        listOf(
            PermissionItem(
                title = "Camera (Live Mother Mode)",
                description = "Activates ONLY when you explicitly tap Start Live Mother Session. Never captures silently.",
                icon = Icons.Default.CameraAlt,
                granted = hasCamera,
                actionLabel = if (hasCamera) "Manage in Settings" else "Allow Camera",
                onAction = { if (hasCamera) openAppSettings() else singlePermLauncher.launch(Manifest.permission.CAMERA) }
            ),
            PermissionItem(
                title = "Microphone (Voice & Live Mode)",
                description = "Used for Telugu & English speech recognition only while you actively hold or start voice input.",
                icon = Icons.Default.Mic,
                granted = hasMic,
                actionLabel = if (hasMic) "Manage in Settings" else "Allow Microphone",
                onAction = { if (hasMic) openAppSettings() else singlePermLauncher.launch(Manifest.permission.RECORD_AUDIO) }
            ),
            PermissionItem(
                title = "Precise Location (College GPS)",
                description = "Verifies college campus geofence presence during configured academic hours.",
                icon = Icons.Default.LocationOn,
                granted = hasFgLoc,
                actionLabel = if (hasFgLoc) "Manage in Settings" else "Allow Location",
                onAction = {
                    if (hasFgLoc) openAppSettings()
                    else multiPermLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }
            ),
            PermissionItem(
                title = "Background Location (Geofence)",
                description = "Allows scheduled attendance geofence entry/exit checks without keeping the app open.",
                icon = Icons.Default.LocationOn,
                granted = hasBgLoc,
                actionLabel = if (hasBgLoc) "Manage in Settings" else "Allow Background",
                onAction = {
                    if (!hasBgLoc && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && hasFgLoc) {
                        singlePermLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                    } else {
                        openAppSettings()
                    }
                }
            ),
            PermissionItem(
                title = "Usage Access (5h Screen Time)",
                description = "Reads aggregate Android UsageStatsManager app durations to alert at 4h, 4h30m, and 5h.",
                icon = Icons.Default.Timer,
                granted = hasUsage,
                actionLabel = if (hasUsage) "Open Usage Settings" else "Grant Usage Access",
                onAction = { ScreenTimeMonitor.openUsageAccessSettings(context) }
            ),
            PermissionItem(
                title = "Notifications",
                description = "Delivers caring attendance, screen-time, budget, and study reminders.",
                icon = Icons.Default.Notifications,
                granted = hasNotif,
                actionLabel = if (hasNotif) "Manage in Settings" else "Allow Notifications",
                onAction = {
                    if (!hasNotif && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        singlePermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        openAppSettings()
                    }
                }
            )
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("perms_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Permission Management", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.secondary)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items) { item ->
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(item.icon, contentDescription = item.title, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(10.dp))
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        }
                        StatusPill(
                            label = if (item.granted) "GRANTED" else "OFF",
                            color = if (item.granted) StatusPresent else StatusAlert
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(item.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    EmeraldSecondaryButton(
                        text = item.actionLabel,
                        onClick = item.onAction,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
