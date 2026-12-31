package com.mylifeos.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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
    val appLockEnabled: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val CURRENCY = stringPreferencesKey("currency")
        val WEEK_START = stringPreferencesKey("week_start")
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val AI_REQUIRE_APPROVAL = booleanPreferencesKey("ai_require_approval")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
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
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setCurrency(currency: String) {
        val trimmed = currency.trim().uppercase().take(6)
        if (trimmed.isNotEmpty()) {
            context.dataStore.edit { it[Keys.CURRENCY] = trimmed }
        }
    }

    suspend fun setWeekStart(weekStart: String) {
        val allowed = setOf("Saturday", "Sunday", "Monday")
        if (weekStart in allowed) {
            context.dataStore.edit { it[Keys.WEEK_START] = weekStart }
        }
    }

    suspend fun setTimeFormat(timeFormat: String) {
        val allowed = setOf("12h", "24h")
        if (timeFormat in allowed) {
            context.dataStore.edit { it[Keys.TIME_FORMAT] = timeFormat }
        }
    }

    suspend fun setAiRequireApproval(required: Boolean) {
        context.dataStore.edit { it[Keys.AI_REQUIRE_APPROVAL] = required }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }
}
