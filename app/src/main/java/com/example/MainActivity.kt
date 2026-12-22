package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AppPreferencesRepository
import com.example.data.local.MotherLocalDatabase
import com.example.data.local.UserAppPreferences
import com.example.data.model.AcademicRecord
import com.example.data.model.AppLanguage
import com.example.data.model.ExpenseEntry
import com.example.data.remote.MotherFirestoreRepository
import com.example.domain.MotherAiAgent
import com.example.security.attemptAutoSignIn
import com.example.security.configureAppCheck
import com.example.security.signOutUser
import com.example.service.CollegeLocationManager
import com.example.service.NotificationHelper
import com.example.ui.DataUiState
import com.example.ui.MotherViewModel
import com.example.ui.components.MotherAmbientBackground
import com.example.ui.components.MotherEmblemAvatar
import com.example.ui.screens.AcademicDashboardScreen
import com.example.ui.screens.ActivitiesHubScreen
import com.example.ui.screens.AiMotherChatScreen
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DailyPlannerScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExamMarksEntryScreen
import com.example.ui.screens.ExpenseEntryScreen
import com.example.ui.screens.LiveMotherModeScreen
import com.example.ui.screens.MotherRegistrationScreen
import com.example.ui.screens.NotificationCentreScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PermissionsManagerScreen
import com.example.ui.screens.PocketMoneyDashboardScreen
import com.example.ui.screens.ProfileSetupScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.ScreenTimeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.MotherAITheme
import com.example.util.MotherStrings
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

object MotherRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_AI_MOTHER = "ai_mother"
    const val ROUTE_ACTIVITIES = "activities"
    const val ROUTE_REPORTS = "reports"
    const val ROUTE_SETTINGS = "settings"

    const val ROUTE_LIVE_MOTHER = "live_mother"
    const val ROUTE_ACADEMICS = "academics"
    const val ROUTE_ACADEMIC_ENTRY = "academic_entry"
    const val ROUTE_ATTENDANCE = "attendance"
    const val ROUTE_POCKET_MONEY = "pocket_money"
    const val ROUTE_EXPENSE_ENTRY = "expense_entry"
    const val ROUTE_SCREEN_TIME = "screen_time"
    const val ROUTE_PLANNER = "planner"
    const val ROUTE_CALENDAR = "calendar"
    const val ROUTE_NOTIFICATIONS = "notifications"
    const val ROUTE_PROFILE_EDIT = "profile_edit"
    const val ROUTE_MOTHER_PAIRING = "mother_pairing"
    const val ROUTE_PERMISSIONS = "permissions"
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // MUST be initialized before any Firebase AI Logic / Firestore calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        NotificationHelper.ensureChannels(this)

        val prefsRepo = AppPreferencesRepository(applicationContext)

        setContent {
            val prefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = UserAppPreferences())
            val currentUser by remember { Firebase.auth.authStateFlow() }.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
            var showSplash by remember { mutableStateOf(true) }

            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }

            // Attempt silent Google auto-sign-in if user completed onboarding
            LaunchedEffect(Unit) {
                if (currentUser == null) {
                    attemptAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {},
                        onUnauthenticated = {},
                        scope = scope
                    )
                }
            }

            MotherAITheme(darkTheme = prefs.darkTheme) {
                when {
                    showSplash -> {
                        SplashScreen(onFinished = { showSplash = false })
                    }
                    !prefs.onboardingCompleted && currentUser == null -> {
                        OnboardingScreen(
                            language = prefs.language,
                            onToggleLanguage = {
                                scope.launch {
                                    val next = if (prefs.language == AppLanguage.EN) AppLanguage.TE else AppLanguage.EN
                                    prefsRepo.setLanguage(next)
                                }
                            },
                            onComplete = {
                                scope.launch { prefsRepo.setOnboardingCompleted(true) }
                            }
                        )
                    }
                    currentUser == null -> {
                        AuthScreen(
                            language = prefs.language,
                            onToggleLanguage = {
                                scope.launch {
                                    val next = if (prefs.language == AppLanguage.EN) AppLanguage.TE else AppLanguage.EN
                                    prefsRepo.setLanguage(next)
                                }
                            },
                            onAuthSuccess = {
                                scope.launch { prefsRepo.setOnboardingCompleted(true) }
                            }
                        )
                    }
                    else -> {
                        val user = currentUser!!
                        // Root UID key guarantees complete ViewModel and UI isolation across account switches
                        androidx.compose.runtime.key(user.uid) {
                            MotherAuthenticatedShell(
                                user = user,
                                prefsRepo = prefsRepo
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
private fun MotherAuthenticatedShell(
    user: FirebaseUser,
    prefsRepo: AppPreferencesRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MotherViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
                val localDb = MotherLocalDatabase.getInstance(context.applicationContext)
                val repo = MotherFirestoreRepository(db)
                MotherViewModel(
                    repo = repo,
                    prefsRepo = prefsRepo,
                    localDb = localDb,
                    aiAgent = MotherAiAgent(),
                    currentUserId = user.uid,
                    userEmail = user.email.orEmpty(),
                    userDisplayName = user.displayName.orEmpty()
                )
            }
        }
    )

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val academicRecordsState by viewModel.academicRecordsState.collectAsStateWithLifecycle()
    val collegeConfigState by viewModel.collegeConfigState.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val pocketPlanState by viewModel.pocketMoneyPlanState.collectAsStateWithLifecycle()
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
    val screenHistoryState by viewModel.screenTimeHistoryState.collectAsStateWithLifecycle()
    val todayAppUsage by viewModel.todayAppUsage.collectAsStateWithLifecycle()
    val weeklyScreenTotals by viewModel.weeklyScreenTimeTotals.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val conversationState by viewModel.conversationState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val studentConnectionsState by viewModel.studentConnectionsState.collectAsStateWithLifecycle()
    val motherConnectionsState by viewModel.motherConnectionsState.collectAsStateWithLifecycle()
    val pendingInvitesState by viewModel.pendingInvitesForEmailState.collectAsStateWithLifecycle()
    val motherAlertsState by viewModel.motherFamilyAlertsState.collectAsStateWithLifecycle()

    val academicInsights by viewModel.academicInsights.collectAsStateWithLifecycle()
    val attendanceInsights by viewModel.attendanceInsights.collectAsStateWithLifecycle()
    val financialInsights by viewModel.financialInsights.collectAsStateWithLifecycle()
    val planningInsights by viewModel.dailyPlanningInsights.collectAsStateWithLifecycle()

    val aiChatState by viewModel.aiChatState.collectAsStateWithLifecycle()
    val liveReplyState by viewModel.liveModeReply.collectAsStateWithLifecycle()
    val aiSuggestions by viewModel.crossModuleSuggestions.collectAsStateWithLifecycle()
    val isGeneratingSuggestions by viewModel.isGeneratingSuggestions.collectAsStateWithLifecycle()
    val draftSchedule by viewModel.draftAiSchedule.collectAsStateWithLifecycle()
    val isGeneratingSchedule by viewModel.isGeneratingSchedule.collectAsStateWithLifecycle()
    val dismissedBudgetAdjustment by viewModel.dismissedBudgetAdjustment.collectAsStateWithLifecycle()
    val hasUsageAccess by viewModel.hasUsageAccess.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshRealScreenTime(context)
        CollegeLocationManager.schedulePeriodicMonitoring(context)
    }

    val profile = (profileState as? DataUiState.Success)?.data
    val academicRecords = (academicRecordsState as? DataUiState.Success)?.data ?: emptyList()
    val collegeConfig = (collegeConfigState as? DataUiState.Success)?.data
    val attendanceRecords = (attendanceState as? DataUiState.Success)?.data ?: emptyList()
    val pocketPlan = (pocketPlanState as? DataUiState.Success)?.data
    val expenses = (expensesState as? DataUiState.Success)?.data ?: emptyList()
    val screenHistory = (screenHistoryState as? DataUiState.Success)?.data ?: emptyList()
    val todayScreenSummary = screenHistory.firstOrNull { it.dateKey == viewModel.todayKey }
    val tasks = (tasksState as? DataUiState.Success)?.data ?: emptyList()
    val conversation = (conversationState as? DataUiState.Success)?.data ?: emptyList()
    val notifications = (notificationsState as? DataUiState.Success)?.data ?: emptyList()
    val studentConnections = (studentConnectionsState as? DataUiState.Success)?.data ?: emptyList()
    val motherConnections = (motherConnectionsState as? DataUiState.Success)?.data ?: emptyList()
    val pendingInvites = (pendingInvitesState as? DataUiState.Success)?.data ?: emptyList()
    val motherAlerts = (motherAlertsState as? DataUiState.Success)?.data ?: emptyList()

    if (profileState is DataUiState.Loading) {
        MotherAmbientBackground {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                MotherEmblemAvatar(size = 96.dp)
                Spacer(Modifier.height(18.dp))
                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(10.dp))
                Text("Connecting to Mother AI...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    if (profile == null) {
        ProfileSetupScreen(
            initialProfile = null,
            defaultName = user.displayName.orEmpty(),
            language = prefs.language,
            onSave = { name, role, college, branch, sem, wake, sleep, goals ->
                viewModel.saveProfile(name, role, college, branch, sem, wake, sleep, goals)
            }
        )
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: MotherRoutes.ROUTE_HOME

    var editingAcademicRecord by remember { mutableStateOf<AcademicRecord?>(null) }
    var editingExpenseEntry by remember { mutableStateOf<ExpenseEntry?>(null) }

    val topTabs = listOf(
        NavTabItem(MotherRoutes.ROUTE_HOME, MotherStrings.navHome(prefs.language), Icons.Default.Home, "nav_home"),
        NavTabItem(MotherRoutes.ROUTE_AI_MOTHER, MotherStrings.navAiMother(prefs.language), Icons.AutoMirrored.Filled.Chat, "nav_ai_mother"),
        NavTabItem(MotherRoutes.ROUTE_ACTIVITIES, MotherStrings.navActivities(prefs.language), Icons.Default.Apps, "nav_activities"),
        NavTabItem(MotherRoutes.ROUTE_REPORTS, MotherStrings.navReports(prefs.language), Icons.Default.Analytics, "nav_reports"),
        NavTabItem(MotherRoutes.ROUTE_SETTINGS, MotherStrings.navSettings(prefs.language), Icons.Default.Settings, "nav_settings")
    )
    val showPrimaryNav = currentRoute in topTabs.map { it.route }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    MotherAmbientBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (showPrimaryNav && !useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            topTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.secondary,
                                        selectedTextColor = MaterialTheme.colorScheme.secondary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showPrimaryNav && useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                            modifier = Modifier.fillMaxHeight().statusBarsPadding()
                        ) {
                            Spacer(Modifier.height(12.dp))
                            topTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag),
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.secondary,
                                        selectedTextColor = MaterialTheme.colorScheme.secondary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    )
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = MotherRoutes.ROUTE_HOME
                        ) {
                            composable(MotherRoutes.ROUTE_HOME) {
                                DashboardScreen(
                                    profile = profile,
                                    language = prefs.language,
                                    academicInsights = academicInsights,
                                    attendanceInsights = attendanceInsights,
                                    financialInsights = financialInsights,
                                    dailyPlanningInsights = planningInsights,
                                    todayScreenTime = todayScreenSummary,
                                    hasUsageAccess = hasUsageAccess,
                                    notifications = notifications,
                                    aiSuggestions = aiSuggestions,
                                    isGeneratingSuggestions = isGeneratingSuggestions,
                                    pendingMotherInvites = pendingInvites,
                                    motherConnections = motherConnections,
                                    motherAlerts = motherAlerts,
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onRefreshSuggestions = { viewModel.refreshCrossModuleAiSuggestions() },
                                    onAcceptMotherInvite = { viewModel.acceptInviteAsMother(it) },
                                    onOpenNotifications = { navController.navigate(MotherRoutes.ROUTE_NOTIFICATIONS) },
                                    onOpenChat = { navigateToTab(MotherRoutes.ROUTE_AI_MOTHER) },
                                    onOpenLiveMother = { navController.navigate(MotherRoutes.ROUTE_LIVE_MOTHER) },
                                    onOpenAcademics = { navController.navigate(MotherRoutes.ROUTE_ACADEMICS) },
                                    onOpenAttendance = { navController.navigate(MotherRoutes.ROUTE_ATTENDANCE) },
                                    onOpenPocketMoney = { navController.navigate(MotherRoutes.ROUTE_POCKET_MONEY) },
                                    onOpenScreenTime = { navController.navigate(MotherRoutes.ROUTE_SCREEN_TIME) },
                                    onOpenPlanner = { navController.navigate(MotherRoutes.ROUTE_PLANNER) }
                                )
                            }

                            composable(MotherRoutes.ROUTE_AI_MOTHER) {
                                AiMotherChatScreen(
                                    messages = conversation,
                                    chatState = aiChatState,
                                    language = prefs.language,
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onSendMessage = { viewModel.sendChatMessage(it) },
                                    onOpenLiveMother = { navController.navigate(MotherRoutes.ROUTE_LIVE_MOTHER) }
                                )
                            }

                            composable(MotherRoutes.ROUTE_ACTIVITIES) {
                                ActivitiesHubScreen(
                                    language = prefs.language,
                                    onOpenAcademics = { navController.navigate(MotherRoutes.ROUTE_ACADEMICS) },
                                    onOpenAttendance = { navController.navigate(MotherRoutes.ROUTE_ATTENDANCE) },
                                    onOpenPocketMoney = { navController.navigate(MotherRoutes.ROUTE_POCKET_MONEY) },
                                    onOpenScreenTime = { navController.navigate(MotherRoutes.ROUTE_SCREEN_TIME) },
                                    onOpenPlanner = { navController.navigate(MotherRoutes.ROUTE_PLANNER) },
                                    onOpenCalendar = { navController.navigate(MotherRoutes.ROUTE_CALENDAR) },
                                    onOpenLiveMother = { navController.navigate(MotherRoutes.ROUTE_LIVE_MOTHER) }
                                )
                            }

                            composable(MotherRoutes.ROUTE_REPORTS) {
                                ReportsScreen(
                                    academicInsights = academicInsights,
                                    attendanceInsights = attendanceInsights,
                                    financialInsights = financialInsights,
                                    planningInsights = planningInsights,
                                    todayScreenMinutes = todayScreenSummary?.totalMinutes ?: 0
                                )
                            }

                            composable(MotherRoutes.ROUTE_SETTINGS) {
                                SettingsScreen(
                                    profile = profile,
                                    preferences = prefs,
                                    studentConnections = studentConnections,
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onToggleDarkTheme = { viewModel.setDarkTheme(it) },
                                    onUpdateNotifPref = { att, scr, exp, tsk ->
                                        viewModel.setNotificationPreference(att, scr, exp, tsk)
                                    },
                                    onOpenEditProfile = { navController.navigate(MotherRoutes.ROUTE_PROFILE_EDIT) },
                                    onOpenMotherPairing = { navController.navigate(MotherRoutes.ROUTE_MOTHER_PAIRING) },
                                    onOpenPermissions = { navController.navigate(MotherRoutes.ROUTE_PERMISSIONS) },
                                    onDeleteAllData = {
                                        viewModel.deleteAllDataAndSignOut {
                                            signOutUser(credentialManager, scope)
                                        }
                                    },
                                    onSignOut = {
                                        signOutUser(credentialManager, scope)
                                    }
                                )
                            }

                            composable(MotherRoutes.ROUTE_LIVE_MOTHER) {
                                LiveMotherModeScreen(
                                    language = prefs.language,
                                    liveReplyState = liveReplyState,
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onStartSession = { mode -> viewModel.startLiveSessionAudit(mode) },
                                    onEndSession = { summary -> viewModel.endLiveSessionAudit(summary) },
                                    onAskLiveMother = { bmp, q, cb -> viewModel.askLiveMother(bmp, q, cb) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MotherRoutes.ROUTE_ACADEMICS) {
                                AcademicDashboardScreen(
                                    records = academicRecords,
                                    insights = academicInsights,
                                    onAddRecord = {
                                        editingAcademicRecord = null
                                        navController.navigate(MotherRoutes.ROUTE_ACADEMIC_ENTRY)
                                    },
                                    onEditRecord = { rec ->
                                        editingAcademicRecord = rec
                                        navController.navigate(MotherRoutes.ROUTE_ACADEMIC_ENTRY)
                                    },
                                    onDeleteRecord = { viewModel.deleteAcademicRecord(it) },
                                    onAskMotherForStudyPlan = { prompt ->
                                        viewModel.sendChatMessage(prompt)
                                        navigateToTab(MotherRoutes.ROUTE_AI_MOTHER)
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MotherRoutes.ROUTE_ACADEMIC_ENTRY) {
                                ExamMarksEntryScreen(
                                    existing = editingAcademicRecord,
                                    defaultCollege = profile.collegeName,
                                    defaultBranch = profile.courseBranch,
                                    defaultSemester = profile.semester,
                                    defaultDate = viewModel.todayKey,
                                    onSave = { id, college, branch, sem, sub, type, marks, max, date, notes ->
                                        viewModel.saveAcademicRecord(id, college, branch, sem, sub, type, marks, max, date, notes) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MotherRoutes.ROUTE_ATTENDANCE) {
                                AttendanceScreen(
                                    language = prefs.language,
                                    collegeConfig = collegeConfig,
                                    attendanceRecords = attendanceRecords,
                                    attendanceInsights = attendanceInsights,
                                    onSaveConfig = { viewModel.saveCollegeConfigAndSyncGeofence(context, it) },
                                    onCaptureCurrentGps = { cb -> viewModel.setCurrentLocationAsCollege(context, cb) },
                                    onManualCheck = { viewModel.performManualAttendanceCheck(context) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MotherRoutes.ROUTE_POCKET_MONEY) {
                                PocketMoneyDashboardScreen(
                                    plan = pocketPlan,
                                    expenses = expenses,
                                    insights = financialInsights,
                                    dismissedSuggestion = dismissedBudgetAdjustment,
                                    onSetupBudget = { allow, bal, goals -> viewModel.setupMonthlyBudget(allow, bal, goals) },
                                    onUpdatePlan = { viewModel.saveCustomBudgetPlan(it) },
                                    onAcceptAdjustment = { viewModel.acceptBudgetAdjustment(it) },
                                    onRejectAdjustment = { viewModel.rejectBudgetAdjustment() },
                                    onAddExpense = {
                                        editingExpenseEntry = null
                                        navController.navigate(MotherRoutes.ROUTE_EXPENSE_ENTRY)
                                    },
                                    onEditExpense = { entry ->
                                        editingExpenseEntry = entry
                                        navController.navigate(MotherRoutes.ROUTE_EXPENSE_ENTRY)
                                    },
                                    onDeleteExpense = { viewModel.deleteExpense(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MotherRoutes.ROUTE_EXPENSE_ENTRY) {
                                ExpenseEntryScreen(
                                    existing = editingExpenseEntry,
                                    onSave = { id, cat, title, amt, unnecessary ->
                                        viewModel.addOrUpdateExpense(id, cat, title, amt, unnecessary) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MotherRoutes.ROUTE_SCREEN_TIME) {
                                ScreenTimeScreen(
                                    language = prefs.language,
                                    hasUsageAccess = hasUsageAccess,
                                    todaySummary = todayScreenSummary,
                                    todayAppUsage = todayAppUsage,
                                    weeklyTotals = weeklyScreenTotals,
                                    onRefreshScreenTime = { viewModel.refreshRealScreenTime(context) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MotherRoutes.ROUTE_PLANNER) {
                                DailyPlannerScreen(
                                    tasks = tasks,
                                    todayKey = viewModel.todayKey,
                                    planningInsights = planningInsights,
                                    draftSchedule = draftSchedule,
                                    isGeneratingSchedule = isGeneratingSchedule,
                                    onGenerateAiRoutine = { viewModel.generateAiRoutine(it) },
                                    onApproveDraftSchedule = { viewModel.approveDraftSchedule() },
                                    onDiscardDraftSchedule = { viewModel.discardDraftSchedule() },
                                    onSaveTask = { id, title, cat, prio, dk, st, en, rem ->
                                        viewModel.saveDailyTask(id, title, cat, prio, dk, st, en, rem)
                                    },
                                    onToggleCompleted = { viewModel.toggleTaskCompleted(it) },
                                    onDeleteTask = { viewModel.deleteDailyTask(it) },
                                    onOpenCalendar = { navController.navigate(MotherRoutes.ROUTE_CALENDAR) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MotherRoutes.ROUTE_CALENDAR) {
                                CalendarScreen(
                                    tasks = tasks,
                                    academicRecords = academicRecords,
                                    attendanceRecords = attendanceRecords,
                                    todayKey = viewModel.todayKey,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MotherRoutes.ROUTE_NOTIFICATIONS) {
                                NotificationCentreScreen(
                                    notifications = notifications,
                                    onMarkRead = { viewModel.markNotificationRead(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MotherRoutes.ROUTE_PROFILE_EDIT) {
                                ProfileSetupScreen(
                                    initialProfile = profile,
                                    defaultName = user.displayName.orEmpty(),
                                    language = prefs.language,
                                    onSave = { name, role, college, branch, sem, wake, sleep, goals ->
                                        viewModel.saveProfile(name, role, college, branch, sem, wake, sleep, goals) {
                                            navController.popBackStack()
                                        }
                                    }
                                )
                            }

                            composable(MotherRoutes.ROUTE_MOTHER_PAIRING) {
                                MotherRegistrationScreen(
                                    existingConnection = studentConnections.firstOrNull(),
                                    onSaveConnection = { name, email, phone, att, scr, exp, sms ->
                                        viewModel.saveMotherConnection(name, email, phone, att, scr, exp, sms)
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(MotherRoutes.ROUTE_PERMISSIONS) {
                                PermissionsManagerScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
