package com.example.service

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.example.data.local.ScreenTimeAppEntity
import com.example.data.model.AppUsageEntry
import java.util.Calendar

object ScreenTimeMonitor {

    fun hasUsageAccessPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun readTodayAppUsage(context: Context): List<AppUsageEntry> {
        if (!hasUsageAccessPermission(context)) return emptyList()

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyList()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = cal.timeInMillis
        val now = System.currentTimeMillis()

        // Use UsageEvents for accurate foreground session calculation since midnight
        val usageEvents = usm.queryEvents(startOfDay, now)
        val foregroundStartMap = mutableMapOf<String, Long>()
        val totalForegroundMs = mutableMapOf<String, Long>()
        val event = UsageEvents.Event()

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            val pkg = event.packageName ?: continue
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED,
                @Suppress("DEPRECATION")
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    foregroundStartMap[pkg] = event.timeStamp
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                @Suppress("DEPRECATION")
                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    val start = foregroundStartMap.remove(pkg)
                    if (start != null && event.timeStamp >= start) {
                        totalForegroundMs[pkg] = (totalForegroundMs[pkg] ?: 0L) + (event.timeStamp - start)
                    }
                }
            }
        }
        // Account for any app still in foreground right now
        foregroundStartMap.forEach { (pkg, start) ->
            if (now > start) {
                totalForegroundMs[pkg] = (totalForegroundMs[pkg] ?: 0L) + (now - start)
            }
        }

        // Fallback to queryUsageStats if events are sparse on some OEMs
        if (totalForegroundMs.isEmpty()) {
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now)
            stats?.forEach { stat ->
                if (stat.totalTimeInForeground > 0L) {
                    totalForegroundMs[stat.packageName] = maxOf(
                        totalForegroundMs[stat.packageName] ?: 0L,
                        stat.totalTimeInForeground
                    )
                }
            }
        }

        val pm = context.packageManager
        return totalForegroundMs.entries
            .mapNotNull { (pkg, ms) ->
                val minutes = (ms / 60_000L).toInt()
                if (minutes <= 0) return@mapNotNull null
                val label = resolveAppName(pm, pkg)
                AppUsageEntry(pkg, label, minutes)
            }
            .sortedByDescending { it.minutesToday }
    }

    private fun resolveAppName(pm: PackageManager, packageName: String): String {
        return try {
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast('.')
        }
    }

    fun toRoomEntities(dateKey: String, entries: List<AppUsageEntry>): List<ScreenTimeAppEntity> {
        val now = System.currentTimeMillis()
        return entries.map { entry ->
            ScreenTimeAppEntity(
                id = "${dateKey}_${entry.packageName}",
                dateKey = dateKey,
                packageName = entry.packageName,
                appName = entry.appName,
                minutesUsed = entry.minutesToday,
                updatedAtMillis = now
            )
        }
    }
}
