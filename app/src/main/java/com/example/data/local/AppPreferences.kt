package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.motherPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "mother_ai_prefs")

data class UserAppPreferences(
    val language: AppLanguage = AppLanguage.EN,
    val darkTheme: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val lastScreenAlertDate: String = "",
    val lastScreenAlertLevel: Int = 0,
    val attendanceAlertsEnabled: Boolean = true,
    val screenTimeAlertsEnabled: Boolean = true,
    val expenseAlertsEnabled: Boolean = true,
    val taskRemindersEnabled: Boolean = true
)

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LAST_SCREEN_ALERT_DATE = stringPreferencesKey("last_screen_alert_date")
        val LAST_SCREEN_ALERT_LEVEL = intPreferencesKey("last_screen_alert_level")
        val ATTENDANCE_ALERTS = booleanPreferencesKey("notif_attendance")
        val SCREEN_TIME_ALERTS = booleanPreferencesKey("notif_screen_time")
        val EXPENSE_ALERTS = booleanPreferencesKey("notif_expense")
        val TASK_REMINDERS = booleanPreferencesKey("notif_task")
    }

    val preferencesFlow: Flow<UserAppPreferences> = context.motherPrefsDataStore.data.map { prefs ->
        val lang = if (prefs[Keys.LANGUAGE] == AppLanguage.TE.name) AppLanguage.TE else AppLanguage.EN
        UserAppPreferences(
            language = lang,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            lastScreenAlertDate = prefs[Keys.LAST_SCREEN_ALERT_DATE] ?: "",
            lastScreenAlertLevel = prefs[Keys.LAST_SCREEN_ALERT_LEVEL] ?: 0,
            attendanceAlertsEnabled = prefs[Keys.ATTENDANCE_ALERTS] ?: true,
            screenTimeAlertsEnabled = prefs[Keys.SCREEN_TIME_ALERTS] ?: true,
            expenseAlertsEnabled = prefs[Keys.EXPENSE_ALERTS] ?: true,
            taskRemindersEnabled = prefs[Keys.TASK_REMINDERS] ?: true
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.motherPrefsDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.motherPrefsDataStore.edit { it[Keys.DARK_THEME] = dark }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.motherPrefsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun recordScreenTimeAlert(dateKey: String, level: Int) {
        context.motherPrefsDataStore.edit {
            it[Keys.LAST_SCREEN_ALERT_DATE] = dateKey
            it[Keys.LAST_SCREEN_ALERT_LEVEL] = level
        }
    }

    suspend fun setNotificationToggle(
        attendance: Boolean? = null,
        screenTime: Boolean? = null,
        expense: Boolean? = null,
        tasks: Boolean? = null
    ) {
        context.motherPrefsDataStore.edit { prefs ->
            attendance?.let { prefs[Keys.ATTENDANCE_ALERTS] = it }
            screenTime?.let { prefs[Keys.SCREEN_TIME_ALERTS] = it }
            expense?.let { prefs[Keys.EXPENSE_ALERTS] = it }
            tasks?.let { prefs[Keys.TASK_REMINDERS] = it }
        }
    }
}
