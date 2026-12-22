package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String, val displayName: String) {
    EN("EN", "English"),
    TE("TE", "తెలుగు")
}

enum class AccountRole { STUDENT, MOTHER }

enum class ExamType(val label: String) {
    INTERNAL("Internal"),
    MID("Mid Exam"),
    ASSIGNMENT("Assignment"),
    PRACTICAL("Practical"),
    SEMESTER("Semester")
}

enum class AttendanceStatus { PRESENT, NOT_DETECTED, LOCATION_UNAVAILABLE }

enum class AttendanceEventType { CHECK, ENTRY, EXIT, LATE, EARLY_EXIT }

enum class ExpenseCategory(val label: String, val teluguLabel: String) {
    FOOD("Food", "ఆహారం"),
    TRANSPORT("Transportation", "ప్రయాణం"),
    COLLEGE("College Expenses", "కళాశాల ఖర్చులు"),
    SHOPPING("Shopping", "షాపింగ్"),
    ENTERTAINMENT("Entertainment", "వినోదం"),
    EMERGENCY("Emergency", "అత్యవసర ఖర్చు"),
    SAVINGS("Savings", "పొదుపు"),
    OTHER("Other", "ఇతరాలు")
}

enum class TaskCategory(val label: String) {
    COLLEGE("College"),
    STUDY("Study"),
    ASSIGNMENT("Assignment"),
    EXAM("Exam Prep"),
    EXERCISE("Exercise"),
    REST("Rest & Meals"),
    PERSONAL("Personal")
}

enum class TaskPriority(val label: String) { HIGH("High"), MEDIUM("Medium"), LOW("Low") }

enum class NotificationCategory(val label: String) {
    ATTENDANCE("Attendance"),
    SCREEN_TIME("Screen Time"),
    EXPENSE("Pocket Money"),
    EXAM("Examinations"),
    ASSIGNMENT("Assignments"),
    TASK("Daily Tasks"),
    MOTIVATION("Mother's Care"),
    PERSONAL("Personal")
}

enum class ConnectionStatus { PENDING, VERIFIED, REVOKED }

enum class LiveSessionMode { CAMERA_MIC, CAMERA_ONLY, MIC_ONLY }

inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = AccountRole.STUDENT.name,
    val language: String = AppLanguage.EN.name,
    val collegeName: String = "",
    val courseBranch: String = "",
    val semester: String = "",
    val wakeTime: String = "06:30",
    val sleepTime: String = "22:30",
    val goals: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyConnection(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val motherAccountId: String = "",
    val motherEmail: String = "",
    val motherName: String = "",
    val motherPhone: String = "",
    val verificationStatus: String = ConnectionStatus.PENDING.name,
    val inviteCode: String = "",
    val attendanceAlertsEnabled: Boolean = true,
    val screenTimeAlertsEnabled: Boolean = true,
    val expenseAlertsEnabled: Boolean = true,
    val smsGatewayEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyAlert(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val motherAccountId: String = "",
    val motherEmail: String = "",
    val studentName: String = "",
    val category: String = "ATTENDANCE",
    val title: String = "",
    val message: String = "",
    val deliveryStatus: String = "SENT",
    val smsRequested: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AcademicRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val collegeName: String = "",
    val courseBranch: String = "",
    val semester: String = "",
    val subject: String = "",
    val examType: String = ExamType.MID.name,
    val marks: Double = 0.0,
    val maximumMarks: Double = 100.0,
    val examDate: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val percentage: Double
        get() = if (maximumMarks > 0.0) (marks / maximumMarks) * 100.0 else 0.0
}

@Keep
@IgnoreExtraProperties
data class CollegeConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val collegeName: String = "",
    val latitude: Double = 17.4933,
    val longitude: Double = 78.3914,
    val radiusMeters: Double = 250.0,
    val startTime: String = "09:00",
    val endTime: String = "16:00",
    val workingDays: List<String> = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT"),
    val checkIntervalMinutes: Int = 60,
    val monitoringEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val collegeName: String = "",
    val status: String = AttendanceStatus.LOCATION_UNAVAILABLE.name,
    val eventType: String = AttendanceEventType.CHECK.name,
    val dateKey: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Double? = null,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PocketMoneyPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthKey: String = "",
    val monthlyAllowance: Double = 0.0,
    val startingBalance: Double = 0.0,
    val financialGoals: String = "",
    val foodBudget: Double = 0.0,
    val transportBudget: Double = 0.0,
    val collegeBudget: Double = 0.0,
    val shoppingBudget: Double = 0.0,
    val entertainmentBudget: Double = 0.0,
    val emergencyBudget: Double = 0.0,
    val savingsTarget: Double = 0.0,
    val otherBudget: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun budgetFor(category: ExpenseCategory): Double = when (category) {
        ExpenseCategory.FOOD -> foodBudget
        ExpenseCategory.TRANSPORT -> transportBudget
        ExpenseCategory.COLLEGE -> collegeBudget
        ExpenseCategory.SHOPPING -> shoppingBudget
        ExpenseCategory.ENTERTAINMENT -> entertainmentBudget
        ExpenseCategory.EMERGENCY -> emergencyBudget
        ExpenseCategory.SAVINGS -> savingsTarget
        ExpenseCategory.OTHER -> otherBudget
    }
}

@Keep
@IgnoreExtraProperties
data class ExpenseEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthKey: String = "",
    val category: String = ExpenseCategory.FOOD.name,
    val title: String = "",
    val amount: Double = 0.0,
    val dateKey: String = "",
    val unnecessaryFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScreenTimeSummary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val totalMinutes: Int = 0,
    val targetMinutes: Int = 300,
    val topAppsSummary: String = "",
    val permissionGranted: Boolean = false,
    val alertLevelReached: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = TaskCategory.STUDY.name,
    val priority: String = TaskPriority.MEDIUM.name,
    val dateKey: String = "",
    val startTime: String = "17:00",
    val endTime: String = "18:00",
    val completed: Boolean = false,
    val aiSuggested: Boolean = false,
    val reminderEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiConversationMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "MOTHER_AI",
    val text: String = "",
    val language: String = AppLanguage.EN.name,
    val contextSummary: String = "",
    val memoryTag: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = NotificationCategory.MOTIVATION.name,
    val title: String = "",
    val message: String = "",
    val read: Boolean = false,
    val deliveryStatus: String = "DELIVERED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveSessionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val consentStatus: String = "GRANTED",
    val mode: String = LiveSessionMode.CAMERA_MIC.name,
    val language: String = AppLanguage.EN.name,
    val transcriptSummary: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AppUsageEntry(
    val packageName: String,
    val appName: String,
    val minutesToday: Int
)

data class BudgetAdjustmentSuggestion(
    val exceededCategory: ExpenseCategory,
    val exceededAmount: Double,
    val reductions: Map<ExpenseCategory, Double>,
    val motherMessage: String
)
