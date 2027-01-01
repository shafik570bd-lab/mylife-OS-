package com.mylifeos.app.security

import android.content.Context
import android.os.Build
import android.os.SystemClock
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Native Android Security & Backup Contracts.
 *
 * Uses Android's OS-managed biometric/device-credential authentication via AndroidX BiometricPrompt:
 * - Zero biometric credentials or PINs are stored by MyLife OS.
 * - API 30+: BIOMETRIC_STRONG or DEVICE_CREDENTIAL.
 * - API 26-29: BIOMETRIC_WEAK or DEVICE_CREDENTIAL (required for AndroidX 1.1.0 compatibility).
 * - Storage Access Framework (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`) is used for
 *   encrypted backup files without broad storage permissions.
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

/**
 * Pure JVM-testable policy rules for AndroidX BiometricPrompt compatibility and lock timing.
 */
object BiometricLockPolicy {
    // Mirror AndroidX BiometricManager.Authenticators constants so policy is testable on JVM.
    const val AUTH_BIOMETRIC_STRONG = 0x0000000F
    const val AUTH_BIOMETRIC_WEAK = 0x000000FF
    const val AUTH_DEVICE_CREDENTIAL = 0x00008000

    const val RESULT_SUCCESS = 0
    const val RESULT_ERROR_HW_UNAVAILABLE = 1
    const val RESULT_ERROR_NONE_ENROLLED = 11
    const val RESULT_ERROR_NO_HARDWARE = 12
    const val RESULT_ERROR_SECURITY_UPDATE_REQUIRED = 15
    const val RESULT_ERROR_UNSUPPORTED = -2

    const val PROMPT_ERROR_LOCKOUT = 7
    const val PROMPT_ERROR_LOCKOUT_PERMANENT = 9
    const val PROMPT_ERROR_USER_CANCELED = 10
    const val PROMPT_ERROR_NO_DEVICE_CREDENTIAL = 14
    const val PROMPT_ERROR_NEGATIVE_BUTTON = 13

    fun selectAuthenticators(sdkInt: Int): Int {
        return if (sdkInt >= 30) {
            AUTH_BIOMETRIC_STRONG or AUTH_DEVICE_CREDENTIAL
        } else {
            // AndroidX Biometric 1.1.0 forbids BIOMETRIC_STRONG | DEVICE_CREDENTIAL on API < 30.
            AUTH_BIOMETRIC_WEAK or AUTH_DEVICE_CREDENTIAL
        }
    }

    fun mapCanAuthenticateResult(resultCode: Int): LockAvailability {
        return when (resultCode) {
            RESULT_SUCCESS -> LockAvailability.READY
            RESULT_ERROR_NONE_ENROLLED,
            RESULT_ERROR_SECURITY_UPDATE_REQUIRED -> LockAvailability.NO_DEVICE_SECURITY
            RESULT_ERROR_HW_UNAVAILABLE,
            RESULT_ERROR_NO_HARDWARE,
            RESULT_ERROR_UNSUPPORTED -> LockAvailability.HARDWARE_UNAVAILABLE
            else -> LockAvailability.HARDWARE_UNAVAILABLE
        }
    }

    fun availabilityMessage(availability: LockAvailability): String {
        return when (availability) {
            LockAvailability.READY -> "Biometric or device credential unlock is available."
            LockAvailability.NO_DEVICE_SECURITY ->
                "Set up fingerprint, face unlock, or a screen lock PIN/pattern in Android Settings first."
            LockAvailability.HARDWARE_UNAVAILABLE ->
                "Biometric hardware is currently unavailable on this device."
        }
    }

    fun shouldRelockOnResume(
        lockEnabled: Boolean,
        lockOnBackground: Boolean,
        hasUnlockedThisSession: Boolean,
        backgroundedAtElapsedMs: Long?,
        nowElapsedMs: Long,
        timeoutSeconds: Int
    ): Boolean {
        if (!lockEnabled) return false
        if (!hasUnlockedThisSession) return true
        if (!lockOnBackground || backgroundedAtElapsedMs == null) return false
        val elapsedMs = (nowElapsedMs - backgroundedAtElapsedMs).coerceAtLeast(0L)
        return elapsedMs >= (timeoutSeconds.coerceAtLeast(0) * 1000L)
    }

    fun sanitizeAuthError(errorCode: Int, rawMessage: CharSequence?): String {
        return when (errorCode) {
            PROMPT_ERROR_USER_CANCELED,
            PROMPT_ERROR_NEGATIVE_BUTTON -> "Authentication canceled."
            PROMPT_ERROR_LOCKOUT -> "Too many attempts. Try again in a moment."
            PROMPT_ERROR_LOCKOUT_PERMANENT ->
                "Biometric unlock is temporarily disabled. Use your device PIN, pattern, or password."
            PROMPT_ERROR_NO_DEVICE_CREDENTIAL ->
                "No screen lock is configured on this device. Enable one in Android Settings."
            else -> rawMessage?.toString()?.take(160)?.takeIf { it.isNotBlank() }
                ?: "Authentication failed. Please try again."
        }
    }
}

/**
 * In-memory session guard preserving unlock state across configuration changes (rotation),
 * while enforcing background re-lock according to user preference.
 */
class AppLockSessionGuard(
    private val clockElapsedMs: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private var backgroundedAtMs: Long? = null
    private var suppressNextStopUntilMs: Long = 0L

    /**
     * Prevents transient system pickers (like SAF backup import/export) from immediately
     * re-locking the app during a short user-initiated file selection.
     */
    fun allowTransientSystemUi(maxWindowMs: Long = 120_000L) {
        suppressNextStopUntilMs = clockElapsedMs() + maxWindowMs.coerceIn(5_000L, 120_000L)
    }

    fun onAppStopped(lockEnabled: Boolean, lockOnBackground: Boolean, isChangingConfigurations: Boolean) {
        if (isChangingConfigurations || !lockEnabled || !lockOnBackground) return
        val now = clockElapsedMs()
        if (now <= suppressNextStopUntilMs) {
            return
        }
        backgroundedAtMs = now
    }

    fun onAppStarted(lockEnabled: Boolean, lockOnBackground: Boolean, timeoutSeconds: Int): Boolean {
        val now = clockElapsedMs()
        if (now > suppressNextStopUntilMs) {
            suppressNextStopUntilMs = 0L
        }
        val wasSuppressed = now <= suppressNextStopUntilMs && backgroundedAtMs == null
        if (!lockEnabled) {
            backgroundedAtMs = null
            _isUnlocked.value = true
            return false
        }
        if (wasSuppressed && _isUnlocked.value) {
            suppressNextStopUntilMs = 0L
            return false
        }
        suppressNextStopUntilMs = 0L
        val shouldLock = BiometricLockPolicy.shouldRelockOnResume(
            lockEnabled = true,
            lockOnBackground = lockOnBackground,
            hasUnlockedThisSession = _isUnlocked.value,
            backgroundedAtElapsedMs = backgroundedAtMs,
            nowElapsedMs = now,
            timeoutSeconds = timeoutSeconds
        )
        backgroundedAtMs = null
        if (shouldLock) {
            _isUnlocked.value = false
        }
        return shouldLock
    }

    fun markUnlocked() {
        backgroundedAtMs = null
        _isUnlocked.value = true
    }

    fun lockNow() {
        backgroundedAtMs = null
        _isUnlocked.value = false
    }
}

/**
 * Real AndroidX BiometricPrompt controller backed strictly by Android OS authentication.
 */
class AndroidBiometricAppLockController(
    private val activity: FragmentActivity,
    private val lockEnabledProvider: () -> Boolean = { false },
    private val lockEnabledSetter: (Boolean) -> Unit = {}
) : AppLockController {

    private val authenticators: Int
        get() = BiometricLockPolicy.selectAuthenticators(Build.VERSION.SDK_INT)

    override fun checkAvailability(context: Context): LockAvailability {
        val manager = BiometricManager.from(context)
        val result = manager.canAuthenticate(authenticators)
        return BiometricLockPolicy.mapCanAuthenticateResult(result)
    }

    override fun isLockEnabled(): Boolean = lockEnabledProvider()

    override fun setLockEnabled(enabled: Boolean) {
        lockEnabledSetter(enabled)
    }

    override fun requestUnlock(
        title: String,
        subtitle: String,
        onAuthenticated: () -> Unit,
        onError: (String) -> Unit
    ) {
        val availability = checkAvailability(activity)
        if (availability != LockAvailability.READY) {
            onError(BiometricLockPolicy.availabilityMessage(availability))
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onAuthenticated()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                onError(BiometricLockPolicy.sanitizeAuthError(errorCode, errString))
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                // BiometricPrompt stays open for retry; do not treat a single mismatch as fatal.
            }
        }

        val prompt = BiometricPrompt(activity, executor, callback)
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            // Do NOT setNegativeButtonText when DEVICE_CREDENTIAL is included.
            .setAllowedAuthenticators(authenticators)
            .build()

        prompt.authenticate(promptInfo)
    }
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
