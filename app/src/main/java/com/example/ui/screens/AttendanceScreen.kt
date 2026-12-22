package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.model.AppLanguage
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.CollegeConfig
import com.example.data.model.safeEnum
import com.example.domain.AttendanceInsights
import com.example.service.CollegeLocationManager
import com.example.ui.components.EmeraldSecondaryButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusUnavailable
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceScreen(
    language: AppLanguage,
    collegeConfig: CollegeConfig?,
    attendanceRecords: List<AttendanceRecord>,
    attendanceInsights: AttendanceInsights,
    onSaveConfig: (CollegeConfig) -> Unit,
    onCaptureCurrentGps: ((Double, Double) -> Unit) -> Unit,
    onManualCheck: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var hasFgLocation by remember { mutableStateOf(CollegeLocationManager.hasForegroundLocationPermission(context)) }
    var hasBgLocation by remember { mutableStateOf(CollegeLocationManager.hasBackgroundLocationPermission(context)) }
    var locationServicesOn by remember { mutableStateOf(CollegeLocationManager.isLocationEnabled(context)) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasFgLocation = CollegeLocationManager.hasForegroundLocationPermission(context)
        hasBgLocation = CollegeLocationManager.hasBackgroundLocationPermission(context)
        locationServicesOn = CollegeLocationManager.isLocationEnabled(context)
    }

    val fgPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasFgLocation = CollegeLocationManager.hasForegroundLocationPermission(context)
        hasBgLocation = CollegeLocationManager.hasBackgroundLocationPermission(context)
    }

    val bgPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        hasBgLocation = CollegeLocationManager.hasBackgroundLocationPermission(context)
    }

    var collegeName by remember(collegeConfig) { mutableStateOf(collegeConfig?.collegeName.orEmpty()) }
    var latText by remember(collegeConfig) { mutableStateOf((collegeConfig?.latitude ?: 17.4933).toString()) }
    var lngText by remember(collegeConfig) { mutableStateOf((collegeConfig?.longitude ?: 78.3914).toString()) }
    var radiusText by remember(collegeConfig) { mutableStateOf((collegeConfig?.radiusMeters?.toInt() ?: 250).toString()) }
    var startTime by remember(collegeConfig) { mutableStateOf(collegeConfig?.startTime ?: "09:00") }
    var endTime by remember(collegeConfig) { mutableStateOf(collegeConfig?.endTime ?: "16:00") }
    var intervalText by remember(collegeConfig) { mutableStateOf((collegeConfig?.checkIntervalMinutes ?: 60).toString()) }
    var monitoringEnabled by remember(collegeConfig) { mutableStateOf(collegeConfig?.monitoringEnabled ?: false) }

    val selectedDays = remember(collegeConfig) {
        mutableStateListOf<String>().apply {
            addAll(collegeConfig?.workingDays ?: listOf("MON", "TUE", "WED", "THU", "FRI", "SAT"))
        }
    }

    val statusColor = when (attendanceInsights.latestStatus) {
        AttendanceStatus.PRESENT -> StatusPresent
        AttendanceStatus.NOT_DETECTED -> StatusAlert
        AttendanceStatus.LOCATION_UNAVAILABLE -> StatusUnavailable
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("attendance_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = if (language == AppLanguage.TE) "కళాశాల GPS హాజరు" else "College GPS Attendance",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Permission & Disclosure Banner
            if (!hasFgLocation || !hasBgLocation || !locationServicesOn) {
                item {
                    GlassCard(highlightGold = true) {
                        Text(
                            text = "Location & Background Geofence Permission",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Mother AI uses device GPS and Geofencing solely to check college presence during your configured college hours and alert your linked Mother account if not detected. No continuous location history is stored or shared.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        if (!hasFgLocation) {
                            GoldPrimaryButton(
                                text = "Grant Location Permission",
                                icon = Icons.Default.LocationOn,
                                onClick = {
                                    fgPermLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("grant_fg_location_button")
                            )
                        } else if (!hasBgLocation && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            EmeraldSecondaryButton(
                                text = "Allow Background Geofence Checks",
                                icon = Icons.Default.Radar,
                                onClick = { bgPermLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION) },
                                modifier = Modifier.fillMaxWidth().testTag("grant_bg_location_button")
                            )
                        }
                        if (!locationServicesOn) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Device GPS / Location Services is currently OFF.",
                                style = MaterialTheme.typography.labelLarge,
                                color = StatusAlert
                            )
                        }
                    }
                }
            }

            // Live 3-State Attendance Status + Campus Radar
            item {
                GlassCard(highlightGold = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Current Presence Status", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            StatusPill(
                                label = when (attendanceInsights.latestStatus) {
                                    AttendanceStatus.PRESENT -> "PRESENT AT COLLEGE"
                                    AttendanceStatus.NOT_DETECTED -> "NOT DETECTED"
                                    AttendanceStatus.LOCATION_UNAVAILABLE -> "LOCATION UNAVAILABLE"
                                },
                                color = statusColor
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "${attendanceInsights.presentDaysCount} verified days • ${attendanceInsights.attendanceRatePercent.roundToInt()}% rate",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        GeofenceRadarBadge(statusColor = statusColor)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        GoldPrimaryButton(
                            text = "Check Now",
                            icon = Icons.Default.MyLocation,
                            onClick = {
                                if (!hasFgLocation) {
                                    fgPermLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                } else {
                                    onManualCheck()
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("manual_attendance_check_button")
                        )
                        EmeraldSecondaryButton(
                            text = "Map",
                            icon = Icons.Default.Map,
                            onClick = {
                                val lat = latText.toDoubleOrNull() ?: 17.4933
                                val lng = lngText.toDoubleOrNull() ?: 78.3914
                                val label = Uri.encode(collegeName.ifBlank { "College Campus" })
                                val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($label)")
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                }
                            },
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                }
            }

            // College Geofence Configuration
            item {
                GlassCard {
                    Text("College Location & Schedule Setup", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = collegeName,
                        onValueChange = { collegeName = it },
                        label = { Text("College / Campus Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("college_name_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = latText,
                            onValueChange = { latText = it },
                            label = { Text("Latitude") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lngText,
                            onValueChange = { lngText = it },
                            label = { Text("Longitude") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    EmeraldSecondaryButton(
                        text = "Use Current GPS as College Campus",
                        icon = Icons.Default.MyLocation,
                        onClick = {
                            if (!hasFgLocation) {
                                fgPermLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            } else {
                                onCaptureCurrentGps { lat, lng ->
                                    latText = "%.6f".format(lat)
                                    lngText = "%.6f".format(lng)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = radiusText,
                            onValueChange = { radiusText = it },
                            label = { Text("Radius (m)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = intervalText,
                            onValueChange = { intervalText = it },
                            label = { Text("Interval (min)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { startTime = it },
                            label = { Text("Start (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endTime,
                            onValueChange = { endTime = it },
                            label = { Text("End (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Working Days", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach { day ->
                            val active = selectedDays.contains(day)
                            Surface(
                                onClick = {
                                    if (active) selectedDays.remove(day) else selectedDays.add(day)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = day,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Geofence Monitoring", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            Text("Scheduled checks & Mother alerts", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = monitoringEnabled, onCheckedChange = { monitoringEnabled = it })
                    }

                    Spacer(Modifier.height(14.dp))
                    GoldPrimaryButton(
                        text = "Save College Geofence",
                        icon = Icons.Default.Save,
                        onClick = {
                            onSaveConfig(
                                CollegeConfig(
                                    collegeName = collegeName.trim(),
                                    latitude = latText.toDoubleOrNull() ?: 17.4933,
                                    longitude = lngText.toDoubleOrNull() ?: 78.3914,
                                    radiusMeters = (radiusText.toDoubleOrNull() ?: 250.0).coerceIn(50.0, 5000.0),
                                    startTime = startTime.ifBlank { "09:00" },
                                    endTime = endTime.ifBlank { "16:00" },
                                    workingDays = selectedDays.toList(),
                                    checkIntervalMinutes = (intervalText.toIntOrNull() ?: 60).coerceAtLeast(15),
                                    monitoringEnabled = monitoringEnabled
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_college_config_button")
                    )
                }
            }

            // Verification Log History
            item {
                SectionHeader(
                    title = "Attendance Check History",
                    subtitle = "${attendanceRecords.size} recorded events"
                )
            }

            if (attendanceRecords.isEmpty()) {
                item {
                    GlassCard {
                        Text(
                            text = "No attendance checks logged yet. Tap 'Check Now' or enable geofence monitoring.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(attendanceRecords.take(25), key = { it.id }) { rec ->
                    val st = safeEnum(rec.status, AttendanceStatus.LOCATION_UNAVAILABLE)
                    val col = when (st) {
                        AttendanceStatus.PRESENT -> StatusPresent
                        AttendanceStatus.NOT_DETECTED -> StatusAlert
                        AttendanceStatus.LOCATION_UNAVAILABLE -> StatusUnavailable
                    }
                    GlassCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${rec.dateKey} • ${rec.eventType}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            StatusPill(st.name.replace('_', ' '), col)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(rec.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun GeofenceRadarBadge(statusColor: Color) {
    Canvas(modifier = Modifier.size(72.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f
        drawCircle(
            brush = Brush.radialGradient(listOf(statusColor.copy(alpha = 0.35f), Color.Transparent)),
            radius = r,
            center = center
        )
        drawCircle(
            color = statusColor.copy(alpha = 0.45f),
            radius = r * 0.85f,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = statusColor.copy(alpha = 0.65f),
            radius = r * 0.52f,
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawCircle(color = statusColor, radius = 6.dp.toPx(), center = center)
    }
}
