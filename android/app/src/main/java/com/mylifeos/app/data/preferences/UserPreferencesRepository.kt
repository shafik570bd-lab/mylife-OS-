package com.mylifeos.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "mylife_preferences")

enum class AppThemeMode { SYSTEM, LIGHT, DARK }
enum class AppLanguage(val tag: String) { EN("en"), BN("bn"), AR("ar") }

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.EN,
    val currency: String = "BDT",
    val weekStart: String = "Saturday",
    val timeFormat: String = "12h",
    val aiRequireApproval: Boolean = true,
    val appLockEnabled: Boolean = false,
    val appLockOnBackground: Boolean = true,
    val appLockTimeoutSeconds: Int = 0,
    val dashboardShowPrayerCard: Boolean = true,
    val dashboardShowQuickCapture: Boolean = true,
    val dashboardCompactMode: Boolean = false,
    val aiBackendBaseUrl: String = "",
    val aiShareContextSummary: Boolean = true,
    val aiIncludeTaskTitles: Boolean = false
)

object PreferencesValidation {
    val ALLOWED_CURRENCIES = setOf("BDT", "USD", "EUR", "GBP", "SAR", "AED", "INR")
    val ALLOWED_WEEK_STARTS = setOf("Saturday", "Sunday", "Monday")
    val ALLOWED_TIME_FORMATS = setOf("12h", "24h")
    val ALLOWED_LOCK_TIMEOUTS_SECONDS = setOf(0, 30, 300)

    fun normalizeHttpsBackendUrl(raw: String): String? {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("https://") && !trimmed.contains(" ")) {
            trimmed.take(256)
        } else {
            null
        }
    }
}

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val CURRENCY = stringPreferencesKey("currency")
        val WEEK_START = stringPreferencesKey("week_start")
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val AI_REQUIRE_APPROVAL = booleanPreferencesKey("ai_require_approval")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_ON_BACKGROUND = booleanPreferencesKey("app_lock_on_background")
        val APP_LOCK_TIMEOUT_SECONDS = intPreferencesKey("app_lock_timeout_seconds")
        val DASHBOARD_SHOW_PRAYER = booleanPreferencesKey("dashboard_show_prayer")
        val DASHBOARD_SHOW_CAPTURE = booleanPreferencesKey("dashboard_show_capture")
        val DASHBOARD_COMPACT = booleanPreferencesKey("dashboard_compact")
        val AI_BACKEND_URL = stringPreferencesKey("ai_backend_base_url")
        val AI_SHARE_CONTEXT = booleanPreferencesKey("ai_share_context_summary")
        val AI_INCLUDE_TASK_TITLES = booleanPreferencesKey("ai_include_task_titles")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.SYSTEM,
            language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                ?: AppLanguage.EN,
            currency = prefs[Keys.CURRENCY] ?: "BDT",
            weekStart = prefs[Keys.WEEK_START] ?: "Saturday",
            timeFormat = prefs[Keys.TIME_FORMAT] ?: "12h",
            aiRequireApproval = prefs[Keys.AI_REQUIRE_APPROVAL] ?: true,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            appLockOnBackground = prefs[Keys.APP_LOCK_ON_BACKGROUND] ?: true,
            appLockTimeoutSeconds = (prefs[Keys.APP_LOCK_TIMEOUT_SECONDS] ?: 0)
                .takeIf { it in PreferencesValidation.ALLOWED_LOCK_TIMEOUTS_SECONDS } ?: 0,
            dashboardShowPrayerCard = prefs[Keys.DASHBOARD_SHOW_PRAYER] ?: true,
            dashboardShowQuickCapture = prefs[Keys.DASHBOARD_SHOW_CAPTURE] ?: true,
            dashboardCompactMode = prefs[Keys.DASHBOARD_COMPACT] ?: false,
            aiBackendBaseUrl = prefs[Keys.AI_BACKEND_URL] ?: "",
            aiShareContextSummary = prefs[Keys.AI_SHARE_CONTEXT] ?: true,
            aiIncludeTaskTitles = prefs[Keys.AI_INCLUDE_TASK_TITLES] ?: false
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setCurrency(currency: String) {
        val normalized = currency.trim().uppercase()
        if (normalized in PreferencesValidation.ALLOWED_CURRENCIES) {
            context.dataStore.edit { it[Keys.CURRENCY] = normalized }
        }
    }

    suspend fun setWeekStart(weekStart: String) {
        if (weekStart in PreferencesValidation.ALLOWED_WEEK_STARTS) {
            context.dataStore.edit { it[Keys.WEEK_START] = weekStart }
        }
    }

    suspend fun setTimeFormat(timeFormat: String) {
        if (timeFormat in PreferencesValidation.ALLOWED_TIME_FORMATS) {
            context.dataStore.edit { it[Keys.TIME_FORMAT] = timeFormat }
        }
    }

    suspend fun setAiRequireApproval(required: Boolean) {
        context.dataStore.edit { it[Keys.AI_REQUIRE_APPROVAL] = required }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setAppLockOnBackground(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_LOCK_ON_BACKGROUND] = enabled }
    }

    suspend fun setAppLockTimeoutSeconds(seconds: Int) {
        if (seconds in PreferencesValidation.ALLOWED_LOCK_TIMEOUTS_SECONDS) {
            context.dataStore.edit { it[Keys.APP_LOCK_TIMEOUT_SECONDS] = seconds }
        }
    }

    suspend fun setDashboardShowPrayerCard(show: Boolean) {
        context.dataStore.edit { it[Keys.DASHBOARD_SHOW_PRAYER] = show }
    }

    suspend fun setDashboardShowQuickCapture(show: Boolean) {
        context.dataStore.edit { it[Keys.DASHBOARD_SHOW_CAPTURE] = show }
    }

    suspend fun setDashboardCompactMode(compact: Boolean) {
        context.dataStore.edit { it[Keys.DASHBOARD_COMPACT] = compact }
    }

    suspend fun setAiBackendBaseUrl(rawUrl: String): Boolean {
        val normalized = PreferencesValidation.normalizeHttpsBackendUrl(rawUrl) ?: return false
        context.dataStore.edit { it[Keys.AI_BACKEND_URL] = normalized }
        return true
    }

    suspend fun setAiShareContextSummary(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AI_SHARE_CONTEXT] = enabled }
    }

    suspend fun setAiIncludeTaskTitles(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AI_INCLUDE_TASK_TITLES] = enabled }
    }
}
