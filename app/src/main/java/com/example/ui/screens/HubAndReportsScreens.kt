package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.AppNotification
import com.example.data.model.ExpenseCategory
import com.example.domain.AcademicInsights
import com.example.domain.AttendanceInsights
import com.example.domain.DailyPlanningInsights
import com.example.domain.FinancialInsights
import com.example.domain.ScreenTimeAnalysisService
import com.example.ui.components.ChartBarItem
import com.example.ui.components.GlassBarChart
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusWarning
import kotlin.math.roundToInt

@Composable
fun ActivitiesHubScreen(
    language: AppLanguage,
    onOpenAcademics: () -> Unit,
    onOpenAttendance: () -> Unit,
    onOpenPocketMoney: () -> Unit,
    onOpenScreenTime: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenLiveMother: () -> Unit
) {
    val modules = listOf(
        Triple("Exam Marks & Academics", "Track internal, mid, practical & semester performance", Icons.Default.School) to onOpenAcademics,
        Triple("College GPS Attendance", "Configure campus geofence & Mother arrival alerts", Icons.Default.LocationOn) to onOpenAttendance,
        Triple("Pocket Money & Expenses", "Monthly budget, AI rebalancing & savings tracker", Icons.Default.AccountBalanceWallet) to onOpenPocketMoney,
        Triple("5-Hour Screen Time Guard", "Real Android UsageStatsManager & app usage alerts", Icons.Default.Timer) to onOpenScreenTime,
        Triple("Daily To-Do & AI Routine", "Smart schedules built around college & exams", Icons.Default.CheckCircle) to onOpenPlanner,
        Triple("Calendar & Monthly View", "View tasks, exams & attendance on your calendar", Icons.Default.CalendarMonth) to onOpenCalendar,
        Triple("Live Mother Mode", "Explicitly consented camera & Telugu/English voice guide", Icons.Default.Videocam) to onOpenLiveMother
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = if (language == AppLanguage.TE) "కార్యక్రమాలు & మాడ్యూల్స్" else "Activities & Modules",
                subtitle = "Manage your academics, attendance, finances, screen habits & routine"
            )
        }
        items(modules) { (info, action) ->
            val (title, desc, icon) = info
            GlassCard(onClick = action) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(Modifier.height(2.dp))
                        Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun ReportsScreen(
    academicInsights: AcademicInsights,
    attendanceInsights: AttendanceInsights,
    financialInsights: FinancialInsights,
    planningInsights: DailyPlanningInsights,
    todayScreenMinutes: Int
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Reports & Analytics",
                subtitle = "Real-time insights from your saved Mother AI records"
            )
        }

        // Academic Subject Performance Chart
        item {
            GlassCard {
                Text("Academic Performance by Subject", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(10.dp))
                if (academicInsights.subjectAverages.isEmpty()) {
                    Text("No exam marks recorded yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val bars = academicInsights.subjectAverages.entries.take(6).map { (sub, pct) ->
                        ChartBarItem(
                            label = sub.take(6),
                            value = pct.toFloat(),
                            maxValue = 100f,
                            color = if (pct < 60.0) StatusAlert else if (pct >= 75.0) StatusPresent else StatusWarning
                        )
                    }
                    GlassBarChart(items = bars)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Overall Average: ${"%.1f".format(academicInsights.overallPercentage)}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Financial Spending Breakdown Chart
        item {
            GlassCard {
                Text("Monthly Spending Breakdown", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(10.dp))
                val activeCats = financialInsights.spendingByCategory.filterValues { it > 0.0 }
                if (activeCats.isEmpty()) {
                    Text("No expenses recorded this month.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val maxCat = (activeCats.values.maxOrNull() ?: 1.0).toFloat()
                    val bars = activeCats.entries.take(6).map { (cat, amt) ->
                        ChartBarItem(
                            label = cat.label.take(6),
                            value = amt.toFloat(),
                            maxValue = maxCat,
                            color = if (cat == ExpenseCategory.ENTERTAINMENT || cat == ExpenseCategory.SHOPPING) StatusWarning else MaterialTheme.colorScheme.primary
                        )
                    }
                    GlassBarChart(items = bars)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Predicted Month-End Balance: ₹${financialInsights.predictedMonthEndBalance.roundToInt()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (financialInsights.predictedMonthEndBalance < 0) StatusAlert else StatusPresent
                    )
                }
            }
        }

        // Attendance, Screen Time & Tasks Summary
        item {
            GlassCard {
                Text("Attendance, Screen Time & Routine", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(8.dp))
                ReportStatRow("College Attendance Rate", "${attendanceInsights.attendanceRatePercent.roundToInt()}% (${attendanceInsights.presentDaysCount} days)")
                ReportStatRow("Today's Screen Time", "${ScreenTimeAnalysisService.formatMinutes(todayScreenMinutes)} / 5h 00m")
                ReportStatRow("Daily Task Completion", "${planningInsights.todayCompleted}/${planningInsights.todayTotal} (${(planningInsights.completionRate * 100).roundToInt()}%)")
            }
        }
    }
}

@Composable
private fun ReportStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
fun NotificationCentreScreen(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("notif_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Notification Centre", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.secondary)
        }

        if (notifications.isEmpty()) {
            BoxEmptyState(
                icon = Icons.Default.Notifications,
                title = "All Caught Up",
                subtitle = "Attendance alerts, 5h screen-time warnings, budget reminders & Mother AI messages appear here."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notifications, key = { it.id }) { notif ->
                    GlassCard(
                        highlightGold = !notif.read,
                        onClick = { if (!notif.read) onMarkRead(notif.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(notif.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
                            StatusPill(
                                label = if (notif.read) "READ" else notif.category,
                                color = if (notif.read) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(notif.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!notif.read) {
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.DoneAll, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Tap to mark read", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BoxEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
