package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountRole
import com.example.data.model.AppLanguage
import com.example.data.model.AppNotification
import com.example.data.model.AttendanceStatus
import com.example.data.model.ConnectionStatus
import com.example.data.model.FamilyAlert
import com.example.data.model.FamilyConnection
import com.example.data.model.ScreenTimeSummary
import com.example.data.model.UserProfile
import com.example.domain.AcademicInsights
import com.example.domain.AttendanceInsights
import com.example.domain.DailyPlanningInsights
import com.example.domain.FinancialInsights
import com.example.domain.ScreenTimeAnalysisService
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.MotherEmblemAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusUnavailable
import com.example.ui.theme.StatusWarning
import com.example.util.MotherStrings
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    language: AppLanguage,
    academicInsights: AcademicInsights,
    attendanceInsights: AttendanceInsights,
    financialInsights: FinancialInsights,
    dailyPlanningInsights: DailyPlanningInsights,
    todayScreenTime: ScreenTimeSummary?,
    hasUsageAccess: Boolean,
    notifications: List<AppNotification>,
    aiSuggestions: List<String>,
    isGeneratingSuggestions: Boolean,
    pendingMotherInvites: List<FamilyConnection>,
    motherConnections: List<FamilyConnection>,
    motherAlerts: List<FamilyAlert>,
    onToggleLanguage: () -> Unit,
    onRefreshSuggestions: () -> Unit,
    onAcceptMotherInvite: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenLiveMother: () -> Unit,
    onOpenAcademics: () -> Unit,
    onOpenAttendance: () -> Unit,
    onOpenPocketMoney: () -> Unit,
    onOpenScreenTime: () -> Unit,
    onOpenPlanner: () -> Unit
) {
    val unreadCount = notifications.count { !it.read }
    val isMotherAccount = profile?.role == AccountRole.MOTHER.name

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    MotherEmblemAvatar(size = 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "MOTHER AI",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = if (isMotherAccount) "Mother Companion Portal" else MotherStrings.tagline(language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LanguageToggleChip(isTelugu = language == AppLanguage.TE, onToggle = onToggleLanguage)
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("notifications_bell_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                                        Text("$unreadCount", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }

        // Personalized Mother Greeting Hero
        item {
            GlassCard(highlightGold = true) {
                Text(
                    text = MotherStrings.greeting(profile?.name.orEmpty(), language),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isMotherAccount) {
                        "Stay connected with your child's college attendance alerts and care updates."
                    } else {
                        "Your academics, attendance, budget, screen time & routine are connected in one place."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    GoldPrimaryButton(
                        text = if (language == AppLanguage.TE) "అమ్మతో మాట్లాడు" else "Talk to Mother AI",
                        icon = Icons.AutoMirrored.Filled.Chat,
                        onClick = onOpenChat,
                        modifier = Modifier.weight(1f).testTag("hero_chat_button")
                    )
                    Surface(
                        onClick = onOpenLiveMother,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        modifier = Modifier.height(52.dp).testTag("hero_live_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Videocam, contentDescription = "Live Mother Mode", tint = MaterialTheme.colorScheme.primary)
                            Text("LIVE", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // If Mother Account: Show Student Pairing & Mother Alerts Inbox prominently
        if (isMotherAccount) {
            val unverified = pendingMotherInvites.filter { it.verificationStatus == ConnectionStatus.PENDING.name }
            if (unverified.isNotEmpty()) {
                item {
                    SectionHeader(title = "Student Link Requests")
                }
                items(unverified) { invite ->
                    GlassCard(highlightGold = true) {
                        Text(
                            text = "${invite.studentName} invited you to receive college attendance & wellness alerts.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(10.dp))
                        GoldPrimaryButton(
                            text = "Verify & Link Student Account",
                            onClick = { onAcceptMotherInvite(invite.id) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Mother Alert Feed",
                    subtitle = "${motherConnections.size} linked student account(s)"
                )
            }
            if (motherAlerts.isEmpty()) {
                item {
                    GlassCard {
                        Text(
                            text = "No alerts yet. When your student runs attendance checks or triggers care alerts, they will appear here in real time.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(motherAlerts.take(10)) { alert ->
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(alert.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                            StatusPill(alert.category, StatusWarning)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(alert.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                    }
                }
            }
        } else {
            // STUDENT DASHBOARD METRIC GRID (2x2 Cards)
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    val attColor = when (attendanceInsights.latestStatus) {
                        AttendanceStatus.PRESENT -> StatusPresent
                        AttendanceStatus.NOT_DETECTED -> StatusAlert
                        AttendanceStatus.LOCATION_UNAVAILABLE -> StatusUnavailable
                    }
                    DashboardMetricCard(
                        title = if (language == AppLanguage.TE) "హాజరు" else "Attendance",
                        value = when (attendanceInsights.latestStatus) {
                            AttendanceStatus.PRESENT -> "PRESENT"
                            AttendanceStatus.NOT_DETECTED -> "NOT DETECTED"
                            AttendanceStatus.LOCATION_UNAVAILABLE -> "UNAVAILABLE"
                        },
                        subtitle = "${attendanceInsights.presentDaysCount} verified days",
                        icon = Icons.Default.LocationOn,
                        accent = attColor,
                        onClick = onOpenAttendance,
                        modifier = Modifier.weight(1f).testTag("card_attendance")
                    )

                    val usedMins = todayScreenTime?.totalMinutes ?: 0
                    val remMins = ScreenTimeAnalysisService.remainingMinutes(usedMins)
                    val screenColor = when {
                        usedMins >= 300 -> StatusAlert
                        usedMins >= 240 -> StatusWarning
                        else -> MaterialTheme.colorScheme.primary
                    }
                    DashboardMetricCard(
                        title = if (language == AppLanguage.TE) "స్క్రీన్ టైమ్" else "Screen Time",
                        value = if (hasUsageAccess) ScreenTimeAnalysisService.formatMinutes(usedMins) else "Grant Access",
                        subtitle = if (hasUsageAccess) "${ScreenTimeAnalysisService.formatMinutes(remMins)} left of 5h" else "Tap to enable Usage Access",
                        icon = Icons.Default.Timer,
                        accent = screenColor,
                        onClick = onOpenScreenTime,
                        modifier = Modifier.weight(1f).testTag("card_screen_time")
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardMetricCard(
                        title = if (language == AppLanguage.TE) "విద్యా ప్రగతి" else "Academics",
                        value = if (academicInsights.totalMaxMarks > 0) "${academicInsights.overallPercentage.roundToInt()}%" else "Add Marks",
                        subtitle = if (academicInsights.weakSubjects.isNotEmpty())
                            "Focus: ${academicInsights.weakSubjects.first()}"
                        else "Track exam scores",
                        icon = Icons.Default.School,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenAcademics,
                        modifier = Modifier.weight(1f).testTag("card_academics")
                    )

                    DashboardMetricCard(
                        title = if (language == AppLanguage.TE) "పాకెట్ మనీ" else "Pocket Money",
                        value = "₹${financialInsights.remainingBalance.roundToInt()}",
                        subtitle = "Spent ₹${financialInsights.totalSpent.roundToInt()}",
                        icon = Icons.Default.AccountBalanceWallet,
                        accent = if (financialInsights.remainingBalance < 0) StatusAlert else StatusPresent,
                        onClick = onOpenPocketMoney,
                        modifier = Modifier.weight(1f).testTag("card_pocket_money")
                    )
                }
            }

            // Today's Tasks Progress Card
            item {
                GlassCard(onClick = onOpenPlanner, modifier = Modifier.testTag("card_tasks")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (language == AppLanguage.TE) "ఈరోజు పనులు" else "Today's Routine & Tasks",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = "${dailyPlanningInsights.todayCompleted}/${dailyPlanningInsights.todayTotal}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { dailyPlanningInsights.completionRate },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (dailyPlanningInsights.todayTotal == 0)
                            "Tap to create your schedule or ask Mother AI to build a routine."
                        else "${dailyPlanningInsights.incompleteHighPriority.size} high-priority tasks remaining today.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Cross-Module Mother AI Suggestions
            item {
                GlassCard(highlightGold = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (language == AppLanguage.TE) "అమ్మ AI సూచనలు" else "Mother AI Cross-Module Guidance",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(onClick = onRefreshSuggestions, enabled = !isGeneratingSuggestions) {
                            if (isGeneratingSuggestions) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh AI Guidance", tint = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    if (aiSuggestions.isEmpty()) {
                        Text(
                            text = "Tap refresh to let Mother AI analyze your latest marks, attendance, budget, 5h screen-time, and tasks together.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        aiSuggestions.forEach { tip ->
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "• $tip",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Quick Module Strip (All 7 Modules)
            item {
                SectionHeader(title = if (language == AppLanguage.TE) "అన్ని మాడ్యూల్స్" else "All 7 Modules")
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val modules = listOf(
                        Triple("AI Chat", Icons.AutoMirrored.Filled.Chat, onOpenChat),
                        Triple("Live Mode", Icons.Default.Videocam, onOpenLiveMother),
                        Triple("Academics", Icons.Default.School, onOpenAcademics),
                        Triple("GPS College", Icons.Default.LocationOn, onOpenAttendance),
                        Triple("Pocket Money", Icons.Default.AccountBalanceWallet, onOpenPocketMoney),
                        Triple("Screen Time", Icons.Default.Timer, onOpenScreenTime),
                        Triple("Planner", Icons.Default.CalendarMonth, onOpenPlanner)
                    )
                    items(modules) { (name, icon, action) ->
                        GlassCard(
                            onClick = action,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(icon, contentDescription = name, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(6.dp))
                                Text(name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
                            }
                        }
                    }
                }
            }

            // Recent Important Notifications
            if (notifications.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Recent Alerts",
                        actionText = "View All",
                        onAction = onOpenNotifications
                    )
                    Spacer(Modifier.height(6.dp))
                    notifications.take(2).forEach { notif ->
                        GlassCard(
                            onClick = onOpenNotifications,
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Text(notif.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.height(4.dp))
                            Text(notif.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = accent,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
