package com.mylifeos.app.security

import android.content.Context

/**
 * Phase 8 — Native Android Security & Backup Safeguards
 *
 * Integration notes:
 * - Add `androidx.biometric:biometric` when enabling native biometric unlock in Android Studio.
 * - Use `BiometricManager.Authenticators.BIOMETRIC_STRONG or DEVICE_CREDENTIAL`
 *   so users with PIN/pattern/fingerprint/face unlock can all protect MyLife OS.
 * - Use Android Storage Access Framework (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`)
 *   for user-selected local JSON backup archives without requesting broad storage permissions.
 */

enum class LockAvailability {
    READY,
    NO_DEVICE_SECURITY,
    HARDWARE_UNAVAILABLE
}

interface AppLockController {
    fun checkAvailability(context: Context): LockAvailability
    fun isLockEnabled(): Boolean
    fun setLockEnabled(enabled: Boolean)
    fun requestUnlock(
        title: String,
        subtitle: String,
        onAuthenticated: () -> Unit,
        onError: (String) -> Unit
    )
}

object BackupArchiveContract {
    const val APP_IDENTIFIER = "MyLife OS"
    const val SCHEMA_VERSION = 5
    const val MAX_BACKUP_BYTES = 5_000_000

    val ALLOWED_GROUPS = setOf(
        "preferences",
        "sections",
        "quick_captures",
        "ai_action_log",
        "planner_tasks",
        "routines",
        "milestones",
        "meals",
        "water_logs",
        "exercises",
        "physical_health",
        "wellbeing_checkins",
        "sleep_records",
        "study_courses",
        "study_sessions",
        "study_notes",
        "academic_items",
        "flashcards",
        "reading_items",
        "research_stages",
        "tutoring_students",
        "tutoring_lessons",
        "finance_transactions",
        "savings_goals",
        "shopping_items",
        "life_goals",
        "habits",
        "prayer_logs",
        "prayer_settings",
        "journal_entries"
    )
}
