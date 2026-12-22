package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.local.DailyScreenTotal
import com.example.data.local.ScreenTimeAppEntity
import com.example.data.model.AppLanguage
import com.example.data.model.ScreenTimeSummary
import com.example.domain.ScreenTimeAnalysisService
import com.example.service.ScreenTimeMonitor
import com.example.ui.components.ChartBarItem
import com.example.ui.components.EmeraldSecondaryButton
import com.example.ui.components.GlassBarChart
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassRingProgress
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusWarning
import com.example.util.MotherStrings

@Composable
fun ScreenTimeScreen(
    language: AppLanguage,
    hasUsageAccess: Boolean,
    todaySummary: ScreenTimeSummary?,
    todayAppUsage: List<ScreenTimeAppEntity>,
    weeklyTotals: List<DailyScreenTotal>,
    onRefreshScreenTime: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onRefreshScreenTime()
    }

    val usedMinutes = todaySummary?.totalMinutes ?: todayAppUsage.sumOf { it.minutesUsed }
    val targetMinutes = ScreenTimeAnalysisService.DAILY_TARGET_MINUTES
    val remaining = ScreenTimeAnalysisService.remainingMinutes(usedMinutes)
    val progress = (usedMinutes.toFloat() / targetMinutes.toFloat()).coerceIn(0f, 1f)
    val alertLevel = ScreenTimeAnalysisService.evaluateAlertLevel(usedMinutes)

    val ringColor = when (alertLevel) {
        3 -> StatusAlert
        1, 2 -> StatusWarning
        else -> MaterialTheme.colorScheme.primary
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("screen_time_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = if (language == AppLanguage.TE) "స్క్రీన్ టైమ్ (5h పరిమితి)" else "5-Hour Screen Time",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            IconButton(onClick = onRefreshScreenTime, modifier = Modifier.testTag("refresh_screen_time_button")) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh Usage Stats", tint = MaterialTheme.colorScheme.primary)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!hasUsageAccess) {
                item {
                    GlassCard(highlightGold = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LockOpen, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Usage Access Permission Needed",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Mother AI reads genuine Android UsageStatsManager data to measure today's app usage against your 5-hour daily limit. No screen content, messages, or passwords are ever read.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        GoldPrimaryButton(
                            text = "Grant Usage Access in Settings",
                            icon = Icons.Default.Shield,
                            onClick = { ScreenTimeMonitor.openUsageAccessSettings(context) },
                            modifier = Modifier.fillMaxWidth().testTag("grant_usage_access_button")
                        )
                    }
                }
            }

            // Ring Progress Hero
            item {
                GlassCard(highlightGold = alertLevel >= 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        GlassRingProgress(
                            progress = progress,
                            centerTitle = if (hasUsageAccess) ScreenTimeAnalysisService.formatMinutes(usedMinutes) else "0h 0m",
                            centerSubtitle = "of 5h 00m",
                            ringColor = ringColor,
                            size = 128.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                label = when (alertLevel) {
                                    3 -> "5h LIMIT REACHED"
                                    2 -> "4h 30m WARNING"
                                    1 -> "4h CHECKPOINT"
                                    else -> "WITHIN HEALTHY LIMIT"
                                },
                                color = ringColor
                            )
                            Text(
                                text = "${ScreenTimeAnalysisService.formatMinutes(remaining)} remaining today",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = when (alertLevel) {
                                    1 -> MotherStrings.screenTimeWarning4h(language)
                                    2 -> MotherStrings.screenTimeWarning4h30m(language)
                                    3 -> MotherStrings.screenTimeWarning5h(language)
                                    else -> "Balanced daily phone usage keeps your study focus strong."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Threshold Milestones Card
            item {
                GlassCard {
                    Text(
                        text = "Mother AI Alert Milestones",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.height(10.dp))
                    MilestoneRow("4h 00m Gentle Reminder", usedMinutes >= 240, StatusWarning)
                    MilestoneRow("4h 30m Focus Check", usedMinutes >= 270, StatusWarning)
                    MilestoneRow("5h 00m Daily Target Limit", usedMinutes >= 300, StatusAlert)
                }
            }

            // Weekly Usage Bar Chart
            if (weeklyTotals.isNotEmpty()) {
                item {
                    GlassCard {
                        SectionHeader(title = "7-Day Screen Time Trend")
                        Spacer(Modifier.height(10.dp))
                        val ordered = weeklyTotals.reversed()
                        val maxVal = maxOf(300f, ordered.maxOf { it.totalMinutes }.toFloat())
                        GlassBarChart(
                            items = ordered.map { day ->
                                ChartBarItem(
                                    label = day.dateKey.takeLast(5),
                                    value = day.totalMinutes.toFloat(),
                                    maxValue = maxVal,
                                    color = if (day.totalMinutes >= 300) StatusAlert else if (day.totalMinutes >= 240) StatusWarning else StatusPresent
                                )
                            }
                        )
                    }
                }
            }

            // App-wise Breakdown
            item {
                SectionHeader(
                    title = "Today's App Breakdown",
                    subtitle = if (hasUsageAccess) "${todayAppUsage.size} active apps recorded" else "Enable Usage Access to view apps"
                )
            }

            if (todayAppUsage.isEmpty()) {
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (hasUsageAccess) "No foreground app usage over 1 minute recorded yet today." else "Usage breakdown appears automatically once Usage Access is enabled.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!hasUsageAccess) {
                            Spacer(Modifier.height(10.dp))
                            EmeraldSecondaryButton(
                                text = "Refresh After Granting",
                                icon = Icons.Default.Refresh,
                                onClick = onRefreshScreenTime,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                val maxAppMins = todayAppUsage.first().minutesUsed.coerceAtLeast(1)
                items(todayAppUsage, key = { it.id }) { app ->
                    GlassCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = ScreenTimeAnalysisService.formatMinutes(app.minutesUsed),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (app.minutesUsed.toFloat() / maxAppMins).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestoneRow(label: String, reached: Boolean, activeColor: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = if (reached) activeColor else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (reached) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        StatusPill(
            label = if (reached) "TRIGGERED" else "PENDING",
            color = if (reached) activeColor else MaterialTheme.colorScheme.tertiary
        )
    }
}
