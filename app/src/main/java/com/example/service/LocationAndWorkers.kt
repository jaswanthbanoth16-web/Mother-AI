package com.example.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.local.AppPreferencesRepository
import com.example.data.local.GeofenceTelemetryEntity
import com.example.data.local.MotherLocalDatabase
import com.example.data.model.AppLanguage
import com.example.data.model.AppNotification
import com.example.data.model.AttendanceEventType
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.CollegeConfig
import com.example.data.model.FamilyAlert
import com.example.data.model.NotificationCategory
import com.example.data.model.ScreenTimeSummary
import com.example.data.remote.MotherFirestoreRepository
import com.example.domain.ScreenTimeAnalysisService
import com.example.util.MotherStrings
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import java.util.concurrent.TimeUnit

private const val TAG = "CollegeLocation"
private const val COLLEGE_GEOFENCE_ID = "MOTHER_AI_COLLEGE_GEOFENCE"
private const val PERIODIC_WORK_NAME = "MotherAiPeriodicMonitor"

object CollegeLocationManager {

    fun hasForegroundLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun hasBackgroundLocationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun isLocationEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lm.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    private fun geofencePendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getBroadcast(context, 4041, intent, flags)
    }

    @SuppressLint("MissingPermission")
    suspend fun registerCollegeGeofence(context: Context, config: CollegeConfig): Result<Unit> {
        if (!hasForegroundLocationPermission(context)) {
            return Result.failure(SecurityException("Location permission not granted"))
        }
        return try {
            val client = LocationServices.getGeofencingClient(context)
            val geofence = Geofence.Builder()
                .setRequestId(COLLEGE_GEOFENCE_ID)
                .setCircularRegion(
                    config.latitude,
                    config.longitude,
                    config.radiusMeters.toFloat().coerceIn(50f, 5000f)
                )
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
                .build()

            val request = GeofencingRequest.Builder()
                .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
                .addGeofence(geofence)
                .build()

            client.addGeofences(request, geofencePendingIntent(context)).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register geofence", e)
            Result.failure(e)
        }
    }

    suspend fun removeCollegeGeofence(context: Context) {
        try {
            LocationServices.getGeofencingClient(context)
                .removeGeofences(geofencePendingIntent(context))
                .await()
        } catch (e: Exception) {
            Log.w(TAG, "Error removing geofence: ${e.message}")
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): Location? {
        if (!hasForegroundLocationPermission(context) || !isLocationEnabled(context)) return null
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val tokenSource = CancellationTokenSource()
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token).await()
                ?: client.lastLocation.await()
        } catch (e: Exception) {
            Log.e(TAG, "FusedLocationProvider fetch error", e)
            null
        }
    }

    fun evaluatePresence(
        location: Location?,
        config: CollegeConfig
    ): Pair<AttendanceStatus, String> {
        if (location == null) {
            return AttendanceStatus.LOCATION_UNAVAILABLE to "Location unavailable (GPS off, permission missing, or weak signal)."
        }
        val results = FloatArray(1)
        Location.distanceBetween(
            location.latitude,
            location.longitude,
            config.latitude,
            config.longitude,
            results
        )
        return evaluateDistance(results[0].toDouble(), location.accuracy, config)
    }

    fun evaluatePresenceCoords(
        latitude: Double?,
        longitude: Double?,
        accuracyMeters: Float,
        config: CollegeConfig
    ): Pair<AttendanceStatus, String> {
        if (latitude == null || longitude == null) {
            return AttendanceStatus.LOCATION_UNAVAILABLE to "Location unavailable (GPS off, permission missing, or weak signal)."
        }
        val earthRadiusMeters = 6_371_000.0
        val dLat = Math.toRadians(config.latitude - latitude)
        val dLon = Math.toRadians(config.longitude - longitude)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(Math.toRadians(latitude)) * Math.cos(Math.toRadians(config.latitude)) *
            Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        val distanceMeters = earthRadiusMeters * c
        return evaluateDistance(distanceMeters, accuracyMeters, config)
    }

    private fun evaluateDistance(
        distanceMeters: Double,
        accuracyMeters: Float,
        config: CollegeConfig
    ): Pair<AttendanceStatus, String> {
        val effectiveRadius = config.radiusMeters + accuracyMeters.coerceAtMost(75f)
        return if (distanceMeters <= effectiveRadius) {
            AttendanceStatus.PRESENT to "Verified inside ${config.collegeName} (${distanceMeters.toInt()}m from center)."
        } else {
            AttendanceStatus.NOT_DETECTED to "Outside ${config.collegeName} geofence (${distanceMeters.toInt()}m away, radius ${config.radiusMeters.toInt()}m)."
        }
    }

    fun schedulePeriodicMonitoring(context: Context) {
        val workRequest = PeriodicWorkRequestBuilder<MotherMonitoringWorker>(30, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }

    fun runImmediateCheck(context: Context) {
        val oneTime = OneTimeWorkRequestBuilder<MotherMonitoringWorker>().build()
        WorkManager.getInstance(context).enqueue(oneTime)
    }
}

class GeofenceBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val geofencingEvent = GeofencingEvent.fromIntent(intent) ?: return
        if (geofencingEvent.hasError()) {
            Log.e(TAG, "Geofencing error code: ${geofencingEvent.errorCode}")
            return
        }
        val transition = geofencingEvent.geofenceTransition
        val loc = geofencingEvent.triggeringLocation
        val eventType = when (transition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> AttendanceEventType.ENTRY
            Geofence.GEOFENCE_TRANSITION_EXIT -> AttendanceEventType.EXIT
            else -> return
        }
        val status = if (transition == Geofence.GEOFENCE_TRANSITION_ENTER) {
            AttendanceStatus.PRESENT
        } else {
            AttendanceStatus.NOT_DETECTED
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dateKey = MotherFirestoreRepository.todayDateKey()
                val note = if (eventType == AttendanceEventType.ENTRY) {
                    "Entered college campus geofence"
                } else {
                    "Exited college campus geofence"
                }
                MotherLocalDatabase.getInstance(context).geofenceDao().insertEvent(
                    GeofenceTelemetryEntity(
                        dateKey = dateKey,
                        status = status.name,
                        eventType = eventType.name,
                        latitude = loc?.latitude,
                        longitude = loc?.longitude,
                        accuracyMeters = loc?.accuracy,
                        note = note,
                        recordedAtMillis = System.currentTimeMillis()
                    )
                )

                val uid = Firebase.auth.currentUser?.uid
                if (uid != null) {
                    val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
                    val repo = MotherFirestoreRepository(db)
                    val config = repo.observeCollegeConfig(uid).first()
                    val collegeName = config?.collegeName ?: "College Campus"
                    repo.logAttendanceRecord(
                        AttendanceRecord(
                            userId = uid,
                            collegeName = collegeName,
                            status = status.name,
                            eventType = eventType.name,
                            dateKey = dateKey,
                            latitude = loc?.latitude,
                            longitude = loc?.longitude,
                            accuracyMeters = loc?.accuracy?.toDouble(),
                            note = note
                        )
                    )
                    if (eventType == AttendanceEventType.ENTRY) {
                        NotificationHelper.showNotification(
                            context,
                            NotificationHelper.CHANNEL_ATTENDANCE,
                            1001,
                            "Mother AI Attendance",
                            MotherStrings.attendanceVerified(AppLanguage.EN)
                        )
                    } else if (config?.monitoringEnabled == true) {
                        val connections = repo.observeStudentConnections(uid).first()
                        val msg = MotherStrings.attendanceAlertMissing("Your child", AppLanguage.EN)
                        NotificationHelper.showNotification(
                            context,
                            NotificationHelper.CHANNEL_ATTENDANCE,
                            1002,
                            "Mother AI Attendance Alert",
                            msg
                        )
                        connections.filter { it.attendanceAlertsEnabled }.forEach { conn ->
                            repo.sendFamilyAlert(
                                FamilyAlert(
                                    studentId = uid,
                                    motherAccountId = conn.motherAccountId,
                                    motherEmail = conn.motherEmail,
                                    studentName = conn.studentName,
                                    category = "ATTENDANCE",
                                    title = "Geofence Exit Detected",
                                    message = msg,
                                    smsRequested = conn.smsGatewayEnabled
                                )
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Geofence receiver error", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            CollegeLocationManager.schedulePeriodicMonitoring(context)
        }
    }
}

class MotherMonitoringWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uid = Firebase.auth.currentUser?.uid ?: return Result.success()
        val db = FirebaseFirestore.getInstance(applicationContext.getString(R.string.firestore_database_id))
        val repo = MotherFirestoreRepository(db)
        val prefsRepo = AppPreferencesRepository(applicationContext)
        val prefs = prefsRepo.preferencesFlow.first()
        val todayKey = MotherFirestoreRepository.todayDateKey()

        // 1. Screen-Time Monitoring Check
        val hasUsage = ScreenTimeMonitor.hasUsageAccessPermission(applicationContext)
        if (hasUsage) {
            val entries = ScreenTimeMonitor.readTodayAppUsage(applicationContext)
            val totalMinutes = entries.sumOf { it.minutesToday }
            val level = ScreenTimeAnalysisService.evaluateAlertLevel(totalMinutes)
            val topSummary = entries.take(5).joinToString(", ") { "${it.appName}: ${it.minutesToday}m" }

            MotherLocalDatabase.getInstance(applicationContext).screenTimeDao()
                .upsertAll(ScreenTimeMonitor.toRoomEntities(todayKey, entries))

            repo.upsertScreenTimeSummary(
                ScreenTimeSummary(
                    userId = uid,
                    dateKey = todayKey,
                    totalMinutes = totalMinutes,
                    targetMinutes = ScreenTimeAnalysisService.DAILY_TARGET_MINUTES,
                    topAppsSummary = topSummary,
                    permissionGranted = true,
                    alertLevelReached = level
                )
            )

            val prevLevel = if (prefs.lastScreenAlertDate == todayKey) prefs.lastScreenAlertLevel else 0
            if (prefs.screenTimeAlertsEnabled && level > prevLevel) {
                val msg = when (level) {
                    1 -> MotherStrings.screenTimeWarning4h(prefs.language)
                    2 -> MotherStrings.screenTimeWarning4h30m(prefs.language)
                    else -> MotherStrings.screenTimeWarning5h(prefs.language)
                }
                NotificationHelper.showNotification(
                    applicationContext,
                    NotificationHelper.CHANNEL_SCREEN_TIME,
                    2000 + level,
                    "Mother AI Screen Time",
                    msg
                )
                repo.createNotification(
                    AppNotification(
                        userId = uid,
                        category = NotificationCategory.SCREEN_TIME.name,
                        title = "Screen Time Alert",
                        message = msg
                    )
                )
                prefsRepo.recordScreenTimeAlert(todayKey, level)
            }
        }

        // 2. Scheduled College Attendance Check (only if monitoringEnabled & within configured college hours)
        val config = repo.observeCollegeConfig(uid).first()
        if (config != null && config.monitoringEnabled && isWithinCollegeSchedule(config)) {
            val loc = CollegeLocationManager.fetchCurrentLocation(applicationContext)
            val (status, note) = CollegeLocationManager.evaluatePresence(loc, config)
            repo.logAttendanceRecord(
                AttendanceRecord(
                    userId = uid,
                    collegeName = config.collegeName,
                    status = status.name,
                    eventType = AttendanceEventType.CHECK.name,
                    dateKey = todayKey,
                    latitude = loc?.latitude,
                    longitude = loc?.longitude,
                    accuracyMeters = loc?.accuracy?.toDouble(),
                    note = note
                )
            )

            if (status == AttendanceStatus.NOT_DETECTED && prefs.attendanceAlertsEnabled) {
                val profile = repo.observeUserProfile(uid).first()
                val msg = MotherStrings.attendanceAlertMissing(profile?.name ?: "Student", prefs.language)
                NotificationHelper.showNotification(
                    applicationContext,
                    NotificationHelper.CHANNEL_ATTENDANCE,
                    3001,
                    "Mother AI Attendance Alert",
                    msg
                )
                repo.createNotification(
                    AppNotification(
                        userId = uid,
                        category = NotificationCategory.ATTENDANCE.name,
                        title = "College Attendance Check",
                        message = msg
                    )
                )
                val connections = repo.observeStudentConnections(uid).first()
                connections.filter { it.attendanceAlertsEnabled }.forEach { conn ->
                    repo.sendFamilyAlert(
                        FamilyAlert(
                            studentId = uid,
                            motherAccountId = conn.motherAccountId,
                            motherEmail = conn.motherEmail,
                            studentName = conn.studentName,
                            category = "ATTENDANCE",
                            title = "Scheduled Check: Not Detected",
                            message = msg,
                            smsRequested = conn.smsGatewayEnabled
                        )
                    )
                }
            }
        }

        return Result.success()
    }

    private fun isWithinCollegeSchedule(config: CollegeConfig): Boolean {
        val cal = Calendar.getInstance()
        val dayCode = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "MON"
            Calendar.TUESDAY -> "TUE"
            Calendar.WEDNESDAY -> "WED"
            Calendar.THURSDAY -> "THU"
            Calendar.FRIDAY -> "FRI"
            Calendar.SATURDAY -> "SAT"
            else -> "SUN"
        }
        if (!config.workingDays.contains(dayCode)) return false
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val startMins = parseTimeMinutes(config.startTime, 9 * 60)
        val endMins = parseTimeMinutes(config.endTime, 16 * 60)
        return nowMinutes in startMins..endMins
    }

    private fun parseTimeMinutes(hhMm: String, fallback: Int): Int {
        val parts = hhMm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return fallback
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }
}
