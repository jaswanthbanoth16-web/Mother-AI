package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferencesRepository
import com.example.data.local.DailyScreenTotal
import com.example.data.local.MotherLocalDatabase
import com.example.data.local.ScreenTimeAppEntity
import com.example.data.local.UserAppPreferences
import com.example.data.model.AcademicRecord
import com.example.data.model.AccountRole
import com.example.data.model.AiConversationMessage
import com.example.data.model.AppLanguage
import com.example.data.model.AppNotification
import com.example.data.model.AttendanceEventType
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.BudgetAdjustmentSuggestion
import com.example.data.model.CollegeConfig
import com.example.data.model.ConnectionStatus
import com.example.data.model.DailyTask
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseEntry
import com.example.data.model.FamilyAlert
import com.example.data.model.FamilyConnection
import com.example.data.model.NotificationCategory
import com.example.data.model.PocketMoneyPlan
import com.example.data.model.ScreenTimeSummary
import com.example.data.model.UserProfile
import com.example.data.remote.MotherFirestoreRepository
import com.example.domain.AcademicAnalysisService
import com.example.domain.AcademicInsights
import com.example.domain.AttendanceAnalysisService
import com.example.domain.AttendanceInsights
import com.example.domain.DailyPlanningInsights
import com.example.domain.DailyPlanningService
import com.example.domain.FinancialAnalysisService
import com.example.domain.FinancialInsights
import com.example.domain.MotherAiAgent
import com.example.domain.MotherUserContext
import com.example.domain.ScreenTimeAnalysisService
import com.example.service.CollegeLocationManager
import com.example.service.NotificationHelper
import com.example.service.ScreenTimeMonitor
import com.example.util.MotherStrings
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MotherViewModel"

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AiChatUiState {
    data object Idle : AiChatUiState
    data object Loading : AiChatUiState
    data class Streaming(val text: String) : AiChatUiState
    data class Error(val message: String) : AiChatUiState
}

class MotherViewModel(
    private val repo: MotherFirestoreRepository,
    private val prefsRepo: AppPreferencesRepository,
    private val localDb: MotherLocalDatabase,
    private val aiAgent: MotherAiAgent,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String
) : ViewModel() {

    val todayKey: String = MotherFirestoreRepository.todayDateKey()
    val monthKey: String = MotherFirestoreRepository.currentMonthKey()

    private fun <T> Flow<T>.toSafeUiState(label: String, initial: DataUiState<T> = DataUiState.Loading): StateFlow<DataUiState<T>> =
        this.map<T, DataUiState<T>> { DataUiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(DataUiState.Error(root.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val preferences: StateFlow<UserAppPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserAppPreferences())

    val profileState: StateFlow<DataUiState<UserProfile?>> =
        repo.observeUserProfile(currentUserId).toSafeUiState("profile")

    val academicRecordsState: StateFlow<DataUiState<List<AcademicRecord>>> =
        repo.observeAcademicRecords(currentUserId).toSafeUiState("academic_records")

    val collegeConfigState: StateFlow<DataUiState<CollegeConfig?>> =
        repo.observeCollegeConfig(currentUserId).toSafeUiState("college_config")

    val attendanceState: StateFlow<DataUiState<List<AttendanceRecord>>> =
        repo.observeAttendanceRecords(currentUserId).toSafeUiState("attendance")

    val pocketMoneyPlanState: StateFlow<DataUiState<PocketMoneyPlan?>> =
        repo.observePocketMoneyPlan(currentUserId, monthKey).toSafeUiState("pocket_money")

    val expensesState: StateFlow<DataUiState<List<ExpenseEntry>>> =
        repo.observeExpenses(currentUserId, monthKey).toSafeUiState("expenses")

    val screenTimeHistoryState: StateFlow<DataUiState<List<ScreenTimeSummary>>> =
        repo.observeScreenTimeHistory(currentUserId).toSafeUiState("screen_time")

    val todayAppUsage: StateFlow<List<ScreenTimeAppEntity>> =
        localDb.screenTimeDao().observeDayUsage(todayKey)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val weeklyScreenTimeTotals: StateFlow<List<DailyScreenTotal>> =
        localDb.screenTimeDao().observeWeeklyTotals()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tasksState: StateFlow<DataUiState<List<DailyTask>>> =
        repo.observeDailyTasks(currentUserId).toSafeUiState("daily_tasks")

    val conversationState: StateFlow<DataUiState<List<AiConversationMessage>>> =
        repo.observeConversation(currentUserId).toSafeUiState("ai_conversations")

    val notificationsState: StateFlow<DataUiState<List<AppNotification>>> =
        repo.observeNotifications(currentUserId).toSafeUiState("notifications")

    val studentConnectionsState: StateFlow<DataUiState<List<FamilyConnection>>> =
        repo.observeStudentConnections(currentUserId).toSafeUiState("student_connections")

    val motherConnectionsState: StateFlow<DataUiState<List<FamilyConnection>>> =
        repo.observeMotherConnections(currentUserId, userEmail).toSafeUiState("mother_connections")

    val pendingInvitesForEmailState: StateFlow<DataUiState<List<FamilyConnection>>> =
        (if (userEmail.isNotBlank()) repo.observePendingInvitesForEmail(userEmail)
        else kotlinx.coroutines.flow.flowOf(emptyList())).toSafeUiState("pending_invites")

    val studentFamilyAlertsState: StateFlow<DataUiState<List<FamilyAlert>>> =
        repo.observeFamilyAlertsForStudent(currentUserId).toSafeUiState("student_family_alerts")

    val motherFamilyAlertsState: StateFlow<DataUiState<List<FamilyAlert>>> =
        repo.observeFamilyAlertsForMother(currentUserId).toSafeUiState("mother_family_alerts")

    // Derived deterministic analytics
    val academicInsights: StateFlow<AcademicInsights> = academicRecordsState
        .map { state ->
            val list = (state as? DataUiState.Success)?.data ?: emptyList()
            AcademicAnalysisService.analyze(list)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AcademicAnalysisService.analyze(emptyList()))

    val attendanceInsights: StateFlow<AttendanceInsights> = attendanceState
        .map { state ->
            val list = (state as? DataUiState.Success)?.data ?: emptyList()
            AttendanceAnalysisService.analyze(list)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AttendanceAnalysisService.analyze(emptyList()))

    val financialInsights: StateFlow<FinancialInsights> = combine(
        pocketMoneyPlanState,
        expensesState,
        preferences
    ) { planState, expState, prefs ->
        val plan = (planState as? DataUiState.Success)?.data
        val exps = (expState as? DataUiState.Success)?.data ?: emptyList()
        FinancialAnalysisService.analyze(plan, exps, prefs.language)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        FinancialAnalysisService.analyze(null, emptyList(), AppLanguage.EN)
    )

    val dailyPlanningInsights: StateFlow<DailyPlanningInsights> = tasksState
        .map { state ->
            val tasks = (state as? DataUiState.Success)?.data ?: emptyList()
            DailyPlanningService.analyze(tasks, todayKey)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DailyPlanningService.analyze(emptyList(), todayKey))

    // Ephemeral UI status, AI streaming, drafts, and feedback
    private val _aiChatState = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
    val aiChatState: StateFlow<AiChatUiState> = _aiChatState.asStateFlow()

    private val _liveModeReply = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
    val liveModeReply: StateFlow<AiChatUiState> = _liveModeReply.asStateFlow()

    private val _crossModuleSuggestions = MutableStateFlow<List<String>>(emptyList())
    val crossModuleSuggestions: StateFlow<List<String>> = _crossModuleSuggestions.asStateFlow()

    private val _isGeneratingSuggestions = MutableStateFlow(false)
    val isGeneratingSuggestions: StateFlow<Boolean> = _isGeneratingSuggestions.asStateFlow()

    private val _draftAiSchedule = MutableStateFlow<List<DailyTask>>(emptyList())
    val draftAiSchedule: StateFlow<List<DailyTask>> = _draftAiSchedule.asStateFlow()

    private val _isGeneratingSchedule = MutableStateFlow(false)
    val isGeneratingSchedule: StateFlow<Boolean> = _isGeneratingSchedule.asStateFlow()

    private val _dismissedBudgetAdjustment = MutableStateFlow(false)
    val dismissedBudgetAdjustment: StateFlow<Boolean> = _dismissedBudgetAdjustment.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _activeLiveSessionId = MutableStateFlow<String?>(null)
    val activeLiveSessionId: StateFlow<String?> = _activeLiveSessionId.asStateFlow()

    private val _hasUsageAccess = MutableStateFlow(false)
    val hasUsageAccess: StateFlow<Boolean> = _hasUsageAccess.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val current = preferences.value.language
            val next = if (current == AppLanguage.EN) AppLanguage.TE else AppLanguage.EN
            prefsRepo.setLanguage(next)
            repo.updateLanguage(currentUserId, next)
        }
    }

    fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch { prefsRepo.setDarkTheme(dark) }
    }

    fun setOnboardingCompleted() {
        viewModelScope.launch { prefsRepo.setOnboardingCompleted(true) }
    }

    fun setNotificationPreference(attendance: Boolean? = null, screenTime: Boolean? = null, expense: Boolean? = null, tasks: Boolean? = null) {
        viewModelScope.launch { prefsRepo.setNotificationToggle(attendance, screenTime, expense, tasks) }
    }

    // --- PROFILE & FAMILY ---
    fun saveProfile(
        name: String,
        role: AccountRole,
        collegeName: String,
        courseBranch: String,
        semester: String,
        wakeTime: String,
        sleepTime: String,
        goals: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val profile = UserProfile(
                userId = currentUserId,
                name = name.trim().ifBlank { userDisplayName.ifBlank { "Student" } },
                email = userEmail.ifBlank { "user@motherai.app" },
                role = role.name,
                language = preferences.value.language.name,
                collegeName = collegeName,
                courseBranch = courseBranch,
                semester = semester,
                wakeTime = wakeTime,
                sleepTime = sleepTime,
                goals = goals
            )
            repo.upsertUserProfile(profile).onSuccess {
                _feedbackMessage.value = "Profile saved securely."
                onComplete()
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to save profile"
            }
        }
    }

    fun saveMotherConnection(
        motherName: String,
        motherEmail: String,
        motherPhone: String,
        attendanceAlerts: Boolean,
        screenTimeAlerts: Boolean,
        expenseAlerts: Boolean,
        smsEnabled: Boolean
    ) {
        if (motherName.isBlank() || !motherEmail.contains("@")) {
            _feedbackMessage.value = "Enter valid mother name and Gmail/email address."
            return
        }
        viewModelScope.launch {
            val studentName = (profileState.value as? DataUiState.Success)?.data?.name
                ?: userDisplayName.ifBlank { "Student" }
            val existing = (studentConnectionsState.value as? DataUiState.Success)?.data?.firstOrNull()
            val conn = FamilyConnection(
                id = existing?.id.orEmpty(),
                studentId = currentUserId,
                studentName = studentName,
                motherAccountId = existing?.motherAccountId.orEmpty(),
                motherEmail = motherEmail.trim().lowercase(),
                motherName = motherName.trim(),
                motherPhone = motherPhone.trim(),
                verificationStatus = existing?.verificationStatus ?: ConnectionStatus.PENDING.name,
                inviteCode = existing?.inviteCode.orEmpty(),
                attendanceAlertsEnabled = attendanceAlerts,
                screenTimeAlertsEnabled = screenTimeAlerts,
                expenseAlertsEnabled = expenseAlerts,
                smsGatewayEnabled = smsEnabled
            )
            repo.saveFamilyConnection(conn).onSuccess {
                _feedbackMessage.value = "Mother alert contact saved. Mother can sign in with ${motherEmail.trim()} to link."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Could not save family connection"
            }
        }
    }

    fun acceptInviteAsMother(connectionId: String) {
        viewModelScope.launch {
            repo.acceptMotherInvite(connectionId).onSuccess {
                _feedbackMessage.value = "Student account verified and linked!"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Could not accept invite"
            }
        }
    }

    // --- ACADEMICS ---
    fun saveAcademicRecord(
        id: String = "",
        collegeName: String,
        courseBranch: String,
        semester: String,
        subject: String,
        examType: String,
        marks: Double,
        maximumMarks: Double,
        examDate: String,
        notes: String,
        onSaved: () -> Unit = {}
    ) {
        if (subject.isBlank() || semester.isBlank() || maximumMarks <= 0.0 || marks < 0.0 || marks > maximumMarks) {
            _feedbackMessage.value = "Please enter valid subject, semester, and marks (0..$maximumMarks)."
            return
        }
        viewModelScope.launch {
            val record = AcademicRecord(
                id = id,
                userId = currentUserId,
                collegeName = collegeName,
                courseBranch = courseBranch,
                semester = semester,
                subject = subject,
                examType = examType,
                marks = marks,
                maximumMarks = maximumMarks,
                examDate = examDate.ifBlank { todayKey },
                notes = notes
            )
            repo.saveAcademicRecord(record).onSuccess {
                _feedbackMessage.value = "Marks saved for $subject."
                if ((marks / maximumMarks) * 100.0 < 60.0) {
                    repo.createNotification(
                        AppNotification(
                            userId = currentUserId,
                            category = NotificationCategory.EXAM.name,
                            title = "Mother AI Study Focus: $subject",
                            message = "Your $subject score (${marks.toInt()}/${maximumMarks.toInt()}) needs extra daily practice. Let's schedule 30-60 mins daily."
                        )
                    )
                }
                onSaved()
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to save marks"
            }
        }
    }

    fun deleteAcademicRecord(recordId: String) {
        viewModelScope.launch {
            repo.deleteAcademicRecord(currentUserId, recordId).onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Delete failed"
            }
        }
    }

    // --- POCKET MONEY & EXPENSES ---
    fun setupMonthlyBudget(allowance: Double, startingBalance: Double, goals: String) {
        if (allowance <= 0.0) {
            _feedbackMessage.value = "Monthly pocket money must be greater than zero."
            return
        }
        viewModelScope.launch {
            val plan = FinancialAnalysisService.defaultPlan(currentUserId, monthKey, allowance, startingBalance, goals)
            repo.savePocketMoneyPlan(plan).onSuccess {
                _dismissedBudgetAdjustment.value = false
                _feedbackMessage.value = "Monthly Mother AI budget plan created."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to save budget plan"
            }
        }
    }

    fun saveCustomBudgetPlan(plan: PocketMoneyPlan) {
        viewModelScope.launch {
            repo.savePocketMoneyPlan(plan.copy(userId = currentUserId, monthKey = monthKey)).onSuccess {
                _feedbackMessage.value = "Budget allocations updated."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Update failed"
            }
        }
    }

    fun addOrUpdateExpense(
        id: String = "",
        category: ExpenseCategory,
        title: String,
        amount: Double,
        unnecessary: Boolean,
        onSaved: () -> Unit = {}
    ) {
        if (title.isBlank() || amount <= 0.0) {
            _feedbackMessage.value = "Enter a valid expense title and positive amount."
            return
        }
        viewModelScope.launch {
            val entry = ExpenseEntry(
                id = id,
                userId = currentUserId,
                monthKey = monthKey,
                category = category.name,
                title = title,
                amount = amount,
                dateKey = todayKey,
                unnecessaryFlag = unnecessary
            )
            repo.saveExpense(entry).onSuccess {
                _dismissedBudgetAdjustment.value = false
                _feedbackMessage.value = "Expense recorded."
                // Check if category budget exceeded and notify
                val plan = (pocketMoneyPlanState.value as? DataUiState.Success)?.data
                if (plan != null) {
                    val catTotal = ((expensesState.value as? DataUiState.Success)?.data ?: emptyList())
                        .filter { it.category == category.name }
                        .sumOf { it.amount }
                    val limit = plan.budgetFor(category)
                    if (limit > 0.0 && catTotal > limit && preferences.value.expenseAlertsEnabled) {
                        repo.createNotification(
                            AppNotification(
                                userId = currentUserId,
                                category = NotificationCategory.EXPENSE.name,
                                title = "Budget Exceeded: ${category.label}",
                                message = "You exceeded ${category.label} by ₹${(catTotal - limit).toInt()}. Review Mother AI's adjustment suggestion."
                            )
                        )
                    }
                }
                onSaved()
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to save expense"
            }
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            repo.deleteExpense(currentUserId, expenseId).onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Delete failed"
            }
        }
    }

    fun acceptBudgetAdjustment(suggestion: BudgetAdjustmentSuggestion) {
        val currentPlan = (pocketMoneyPlanState.value as? DataUiState.Success)?.data ?: return
        viewModelScope.launch {
            var updated = currentPlan
            // Increase exceeded category by recovered amount and reduce optional categories as approved by user
            val totalRecovered = suggestion.reductions.values.sum()
            updated = when (suggestion.exceededCategory) {
                ExpenseCategory.FOOD -> updated.copy(foodBudget = updated.foodBudget + totalRecovered)
                ExpenseCategory.TRANSPORT -> updated.copy(transportBudget = updated.transportBudget + totalRecovered)
                ExpenseCategory.COLLEGE -> updated.copy(collegeBudget = updated.collegeBudget + totalRecovered)
                ExpenseCategory.SHOPPING -> updated.copy(shoppingBudget = updated.shoppingBudget + totalRecovered)
                ExpenseCategory.ENTERTAINMENT -> updated.copy(entertainmentBudget = updated.entertainmentBudget + totalRecovered)
                ExpenseCategory.OTHER -> updated.copy(otherBudget = updated.otherBudget + totalRecovered)
                else -> updated
            }
            suggestion.reductions.forEach { (cat, cut) ->
                updated = when (cat) {
                    ExpenseCategory.ENTERTAINMENT -> updated.copy(entertainmentBudget = (updated.entertainmentBudget - cut).coerceAtLeast(0.0))
                    ExpenseCategory.SHOPPING -> updated.copy(shoppingBudget = (updated.shoppingBudget - cut).coerceAtLeast(0.0))
                    ExpenseCategory.OTHER -> updated.copy(otherBudget = (updated.otherBudget - cut).coerceAtLeast(0.0))
                    else -> updated
                }
            }
            repo.savePocketMoneyPlan(updated).onSuccess {
                _dismissedBudgetAdjustment.value = true
                _feedbackMessage.value = "Budget rebalanced with your approval!"
            }
        }
    }

    fun rejectBudgetAdjustment() {
        _dismissedBudgetAdjustment.value = true
    }

    // --- DAILY TASKS & AI PLANNER ---
    fun saveDailyTask(
        id: String = "",
        title: String,
        category: String,
        priority: String,
        dateKey: String,
        startTime: String,
        endTime: String,
        reminderEnabled: Boolean,
        onSaved: () -> Unit = {}
    ) {
        if (title.isBlank()) {
            _feedbackMessage.value = "Task title cannot be empty."
            return
        }
        viewModelScope.launch {
            repo.saveDailyTask(
                DailyTask(
                    id = id,
                    userId = currentUserId,
                    title = title,
                    category = category,
                    priority = priority,
                    dateKey = dateKey.ifBlank { todayKey },
                    startTime = startTime.ifBlank { "17:00" },
                    endTime = endTime.ifBlank { "18:00" },
                    completed = false,
                    aiSuggested = false,
                    reminderEnabled = reminderEnabled
                )
            ).onSuccess {
                _feedbackMessage.value = "Task saved to planner."
                onSaved()
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to save task"
            }
        }
    }

    fun toggleTaskCompleted(task: DailyTask) {
        viewModelScope.launch {
            repo.toggleTaskCompleted(currentUserId, task.id, !task.completed)
        }
    }

    fun deleteDailyTask(taskId: String) {
        viewModelScope.launch {
            repo.deleteDailyTask(currentUserId, taskId)
        }
    }

    fun generateAiRoutine(promptInput: String) {
        if (promptInput.isBlank()) {
            _feedbackMessage.value = "Describe your college timings and goals first."
            return
        }
        viewModelScope.launch {
            _isGeneratingSchedule.value = true
            try {
                val generated = aiAgent.generateDailySchedule(promptInput, buildUserContext(), todayKey)
                _draftAiSchedule.value = generated
            } catch (e: TimeoutCancellationException) {
                _feedbackMessage.value = "Schedule generation timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI schedule error", e)
                _feedbackMessage.value = e.localizedMessage ?: "Failed to generate schedule"
            } finally {
                _isGeneratingSchedule.value = false
            }
        }
    }

    fun approveDraftSchedule() {
        val drafts = _draftAiSchedule.value
        if (drafts.isEmpty()) return
        viewModelScope.launch {
            drafts.forEach { task -> repo.saveDailyTask(task) }
            _draftAiSchedule.value = emptyList()
            _feedbackMessage.value = "${drafts.size} scheduled activities added to today's plan!"
        }
    }

    fun discardDraftSchedule() {
        _draftAiSchedule.value = emptyList()
    }

    // --- SCREEN TIME (REAL UsageStatsManager) ---
    fun refreshRealScreenTime(context: Context) {
        val granted = ScreenTimeMonitor.hasUsageAccessPermission(context)
        _hasUsageAccess.value = granted
        viewModelScope.launch {
            if (!granted) {
                repo.upsertScreenTimeSummary(
                    ScreenTimeSummary(
                        userId = currentUserId,
                        dateKey = todayKey,
                        totalMinutes = 0,
                        targetMinutes = ScreenTimeAnalysisService.DAILY_TARGET_MINUTES,
                        topAppsSummary = "",
                        permissionGranted = false,
                        alertLevelReached = 0
                    )
                )
                return@launch
            }
            val entries = ScreenTimeMonitor.readTodayAppUsage(context)
            val totalMins = entries.sumOf { it.minutesToday }
            val level = ScreenTimeAnalysisService.evaluateAlertLevel(totalMins)
            val topSummary = entries.take(5).joinToString(", ") { "${it.appName}: ${it.minutesToday}m" }

            localDb.screenTimeDao().clearDay(todayKey)
            localDb.screenTimeDao().upsertAll(ScreenTimeMonitor.toRoomEntities(todayKey, entries))

            repo.upsertScreenTimeSummary(
                ScreenTimeSummary(
                    userId = currentUserId,
                    dateKey = todayKey,
                    totalMinutes = totalMins,
                    targetMinutes = ScreenTimeAnalysisService.DAILY_TARGET_MINUTES,
                    topAppsSummary = topSummary,
                    permissionGranted = true,
                    alertLevelReached = level
                )
            )

            val prefs = prefsRepo.preferencesFlow.first()
            val prevLevel = if (prefs.lastScreenAlertDate == todayKey) prefs.lastScreenAlertLevel else 0
            if (prefs.screenTimeAlertsEnabled && level > prevLevel) {
                val msg = when (level) {
                    1 -> MotherStrings.screenTimeWarning4h(prefs.language)
                    2 -> MotherStrings.screenTimeWarning4h30m(prefs.language)
                    else -> MotherStrings.screenTimeWarning5h(prefs.language)
                }
                NotificationHelper.showNotification(
                    context,
                    NotificationHelper.CHANNEL_SCREEN_TIME,
                    2000 + level,
                    "Mother AI Screen Time",
                    msg
                )
                repo.createNotification(
                    AppNotification(
                        userId = currentUserId,
                        category = NotificationCategory.SCREEN_TIME.name,
                        title = "Screen Time Warning",
                        message = msg
                    )
                )
                prefsRepo.recordScreenTimeAlert(todayKey, level)
            }
        }
    }

    // --- GPS ATTENDANCE & GEOFENCING ---
    fun saveCollegeConfigAndSyncGeofence(context: Context, config: CollegeConfig) {
        if (config.collegeName.isBlank()) {
            _feedbackMessage.value = "College name is required."
            return
        }
        viewModelScope.launch {
            val clean = config.copy(userId = currentUserId)
            repo.saveCollegeConfig(clean).onSuccess {
                if (clean.monitoringEnabled && CollegeLocationManager.hasForegroundLocationPermission(context)) {
                    CollegeLocationManager.registerCollegeGeofence(context, clean)
                    CollegeLocationManager.schedulePeriodicMonitoring(context)
                    _feedbackMessage.value = "College geofence saved and monitoring enabled."
                } else {
                    CollegeLocationManager.removeCollegeGeofence(context)
                    _feedbackMessage.value = "College settings saved."
                }
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to save college configuration"
            }
        }
    }

    fun setCurrentLocationAsCollege(context: Context, onCoordinates: (Double, Double) -> Unit) {
        viewModelScope.launch {
            val loc = CollegeLocationManager.fetchCurrentLocation(context)
            if (loc != null) {
                onCoordinates(loc.latitude, loc.longitude)
                _feedbackMessage.value = "Captured GPS coordinates (${"%.4f".format(loc.latitude)}, ${"%.4f".format(loc.longitude)})."
            } else {
                _feedbackMessage.value = "Location unavailable. Ensure GPS and location permission are enabled."
            }
        }
    }

    fun performManualAttendanceCheck(context: Context) {
        val config = (collegeConfigState.value as? DataUiState.Success)?.data
        if (config == null) {
            _feedbackMessage.value = "Configure your college location first."
            return
        }
        viewModelScope.launch {
            val loc = CollegeLocationManager.fetchCurrentLocation(context)
            val (status, note) = CollegeLocationManager.evaluatePresence(loc, config)
            repo.logAttendanceRecord(
                AttendanceRecord(
                    userId = currentUserId,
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
            if (status == AttendanceStatus.NOT_DETECTED) {
                val studentName = (profileState.value as? DataUiState.Success)?.data?.name ?: userDisplayName.ifBlank { "Student" }
                val msg = MotherStrings.attendanceAlertMissing(studentName, preferences.value.language)
                repo.createNotification(
                    AppNotification(
                        userId = currentUserId,
                        category = NotificationCategory.ATTENDANCE.name,
                        title = "Attendance Check: Not Detected",
                        message = msg
                    )
                )
                val conns = (studentConnectionsState.value as? DataUiState.Success)?.data ?: emptyList()
                conns.filter { it.attendanceAlertsEnabled }.forEach { conn ->
                    repo.sendFamilyAlert(
                        FamilyAlert(
                            studentId = currentUserId,
                            motherAccountId = conn.motherAccountId,
                            motherEmail = conn.motherEmail,
                            studentName = studentName,
                            category = "ATTENDANCE",
                            title = "College Attendance Alert",
                            message = msg,
                            smsRequested = conn.smsGatewayEnabled
                        )
                    )
                }
            }
            _feedbackMessage.value = note
        }
    }

    // --- CENTRAL AI MOTHER CHAT & CROSS-MODULE INTELLIGENCE ---
    fun sendChatMessage(messageText: String) {
        val trimmed = messageText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val lang = preferences.value.language
            repo.saveConversationMessage(
                AiConversationMessage(
                    userId = currentUserId,
                    sender = "USER",
                    text = trimmed,
                    language = lang.name
                )
            )
            _aiChatState.value = AiChatUiState.Loading
            try {
                val history = (conversationState.value as? DataUiState.Success)?.data ?: emptyList()
                val reply = aiAgent.streamMotherReply(
                    userMessage = trimmed,
                    context = buildUserContext(),
                    history = history,
                    todayKey = todayKey
                ) { partial ->
                    _aiChatState.value = AiChatUiState.Streaming(partial)
                }
                if (reply.isNotBlank()) {
                    repo.saveConversationMessage(
                        AiConversationMessage(
                            userId = currentUserId,
                            sender = "MOTHER_AI",
                            text = reply,
                            language = lang.name
                        )
                    )
                    _aiChatState.value = AiChatUiState.Idle
                } else {
                    _aiChatState.value = AiChatUiState.Error("Mother AI returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                _aiChatState.value = AiChatUiState.Error("Response timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat error", e)
                _aiChatState.value = AiChatUiState.Error(e.localizedMessage ?: "Mother AI connection error.")
            }
        }
    }

    fun refreshCrossModuleAiSuggestions() {
        viewModelScope.launch {
            _isGeneratingSuggestions.value = true
            try {
                val items = aiAgent.generateCrossModuleDigest(buildUserContext(), todayKey)
                _crossModuleSuggestions.value = items
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Cross-module AI digest failed: ${e.message}")
                _feedbackMessage.value = e.localizedMessage ?: "Could not refresh AI suggestions."
            } finally {
                _isGeneratingSuggestions.value = false
            }
        }
    }

    // --- LIVE MOTHER MODE ---
    fun startLiveSessionAudit(mode: String) {
        viewModelScope.launch {
            repo.startLiveSession(mode, preferences.value.language.name).onSuccess { id ->
                _activeLiveSessionId.value = id
            }
        }
    }

    fun endLiveSessionAudit(summary: String) {
        val sid = _activeLiveSessionId.value ?: return
        viewModelScope.launch {
            repo.endLiveSession(sid, summary)
            _activeLiveSessionId.value = null
            _liveModeReply.value = AiChatUiState.Idle
        }
    }

    fun askLiveMother(
        frameBitmap: Bitmap?,
        question: String,
        onComplete: (String) -> Unit
    ) {
        val cleanQ = question.trim().ifBlank { "What do you see here? Please guide me." }
        viewModelScope.launch {
            _liveModeReply.value = AiChatUiState.Loading
            try {
                val answer = aiAgent.analyzeLiveCameraAndQuestion(
                    frameBitmap = frameBitmap,
                    spokenOrTypedQuestion = cleanQ,
                    context = buildUserContext(),
                    todayKey = todayKey
                ) { partial ->
                    _liveModeReply.value = AiChatUiState.Streaming(partial)
                }
                if (answer.isNotBlank()) {
                    _liveModeReply.value = AiChatUiState.Idle
                    repo.saveConversationMessage(
                        AiConversationMessage(
                            userId = currentUserId,
                            sender = "USER",
                            text = "[Live Mother Mode] $cleanQ",
                            language = preferences.value.language.name
                        )
                    )
                    repo.saveConversationMessage(
                        AiConversationMessage(
                            userId = currentUserId,
                            sender = "MOTHER_AI",
                            text = answer,
                            language = preferences.value.language.name
                        )
                    )
                    onComplete(answer)
                } else {
                    _liveModeReply.value = AiChatUiState.Error("No response from Mother AI.")
                }
            } catch (e: TimeoutCancellationException) {
                _liveModeReply.value = AiChatUiState.Error("Live analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live Mother Mode error", e)
                _liveModeReply.value = AiChatUiState.Error(e.localizedMessage ?: "Live mode failed.")
            }
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch { repo.markNotificationRead(currentUserId, notifId) }
    }

    fun deleteAllDataAndSignOut(onDone: () -> Unit) {
        viewModelScope.launch {
            repo.deleteAllUserData(currentUserId).onSuccess {
                localDb.memoryDao().clearAll()
                onDone()
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to delete cloud data"
            }
        }
    }

    private fun buildUserContext(): MotherUserContext {
        val screenList = (screenTimeHistoryState.value as? DataUiState.Success)?.data ?: emptyList()
        return MotherUserContext(
            profile = (profileState.value as? DataUiState.Success)?.data,
            academicRecords = (academicRecordsState.value as? DataUiState.Success)?.data ?: emptyList(),
            attendanceRecords = (attendanceState.value as? DataUiState.Success)?.data ?: emptyList(),
            pocketMoneyPlan = (pocketMoneyPlanState.value as? DataUiState.Success)?.data,
            expenses = (expensesState.value as? DataUiState.Success)?.data ?: emptyList(),
            todayScreenTime = screenList.firstOrNull { it.dateKey == todayKey },
            tasks = (tasksState.value as? DataUiState.Success)?.data ?: emptyList(),
            language = preferences.value.language
        )
    }
}
