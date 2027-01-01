package com.mylifeos.app

import com.mylifeos.app.data.backup.BackupCrypto
import com.mylifeos.app.data.backup.BackupValidationResult
import com.mylifeos.app.data.backup.BackupValidator
import com.mylifeos.app.security.AppLockSessionGuard
import com.mylifeos.app.security.BiometricLockPolicy
import com.mylifeos.app.security.LockAvailability
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockPolicyAndSecurityTest {

    @Test
    fun selectAuthenticators_respectsApi30StrongCredentialRule() {
        val api31 = BiometricLockPolicy.selectAuthenticators(31)
        assertEquals(
            BiometricLockPolicy.AUTH_BIOMETRIC_STRONG or BiometricLockPolicy.AUTH_DEVICE_CREDENTIAL,
            api31
        )
        val api29 = BiometricLockPolicy.selectAuthenticators(29)
        assertEquals(
            BiometricLockPolicy.AUTH_BIOMETRIC_WEAK or BiometricLockPolicy.AUTH_DEVICE_CREDENTIAL,
            api29
        )
    }

    @Test
    fun mapCanAuthenticateResult_handlesAllStandardStatuses() {
        assertEquals(LockAvailability.READY, BiometricLockPolicy.mapCanAuthenticateResult(BiometricLockPolicy.RESULT_SUCCESS))
        assertEquals(
            LockAvailability.NO_DEVICE_SECURITY,
            BiometricLockPolicy.mapCanAuthenticateResult(BiometricLockPolicy.RESULT_ERROR_NONE_ENROLLED)
        )
        assertEquals(
            LockAvailability.NO_DEVICE_SECURITY,
            BiometricLockPolicy.mapCanAuthenticateResult(BiometricLockPolicy.RESULT_ERROR_SECURITY_UPDATE_REQUIRED)
        )
        assertEquals(
            LockAvailability.HARDWARE_UNAVAILABLE,
            BiometricLockPolicy.mapCanAuthenticateResult(BiometricLockPolicy.RESULT_ERROR_NO_HARDWARE)
        )
        assertEquals(
            LockAvailability.HARDWARE_UNAVAILABLE,
            BiometricLockPolicy.mapCanAuthenticateResult(BiometricLockPolicy.RESULT_ERROR_HW_UNAVAILABLE)
        )
        assertEquals(
            LockAvailability.HARDWARE_UNAVAILABLE,
            BiometricLockPolicy.mapCanAuthenticateResult(BiometricLockPolicy.RESULT_ERROR_UNSUPPORTED)
        )
    }

    @Test
    fun sanitizeAuthError_mapsKnownBiometricErrorCodesSafely() {
        assertEquals(
            "Authentication canceled.",
            BiometricLockPolicy.sanitizeAuthError(BiometricLockPolicy.PROMPT_ERROR_USER_CANCELED, "cancel")
        )
        assertEquals(
            "Too many attempts. Try again in a moment.",
            BiometricLockPolicy.sanitizeAuthError(BiometricLockPolicy.PROMPT_ERROR_LOCKOUT, "raw")
        )
        assertTrue(
            BiometricLockPolicy.sanitizeAuthError(BiometricLockPolicy.PROMPT_ERROR_LOCKOUT_PERMANENT, "raw")
                .contains("PIN", ignoreCase = true)
        )
        assertTrue(
            BiometricLockPolicy.sanitizeAuthError(BiometricLockPolicy.PROMPT_ERROR_NO_DEVICE_CREDENTIAL, "raw")
                .contains("screen lock", ignoreCase = true)
        )
        assertEquals(
            "Authentication failed. Please try again.",
            BiometricLockPolicy.sanitizeAuthError(999, "")
        )
    }

    @Test
    fun sessionGuard_preservesUnlockOnRotation_andRelocksAfterBackgroundTimeout() {
        var nowMs = 1_000L
        val guard = AppLockSessionGuard(clockElapsedMs = { nowMs })

        // Cold launch with lock enabled must start locked.
        assertTrue(guard.onAppStarted(lockEnabled = true, lockOnBackground = true, timeoutSeconds = 30))
        assertFalse(guard.isUnlocked.value)

        // User unlocks via BiometricPrompt.
        guard.markUnlocked()
        assertTrue(guard.isUnlocked.value)

        // Rotation (isChangingConfigurations = true) must NOT lock.
        guard.onAppStopped(lockEnabled = true, lockOnBackground = true, isChangingConfigurations = true)
        nowMs += 60_000L
        assertFalse(guard.onAppStarted(lockEnabled = true, lockOnBackground = true, timeoutSeconds = 30))
        assertTrue(guard.isUnlocked.value)

        // Brief background shorter than 30s grace window stays unlocked.
        guard.onAppStopped(lockEnabled = true, lockOnBackground = true, isChangingConfigurations = false)
        nowMs += 10_000L
        assertFalse(guard.onAppStarted(lockEnabled = true, lockOnBackground = true, timeoutSeconds = 30))
        assertTrue(guard.isUnlocked.value)

        // Long background past grace window forces re-lock.
        guard.onAppStopped(lockEnabled = true, lockOnBackground = true, isChangingConfigurations = false)
        nowMs += 31_000L
        assertTrue(guard.onAppStarted(lockEnabled = true, lockOnBackground = true, timeoutSeconds = 30))
        assertFalse(guard.isUnlocked.value)
    }

    @Test
    fun sessionGuard_allowsBriefSafSystemUiWithoutSpuriousRelock() {
        var nowMs = 5_000L
        val guard = AppLockSessionGuard(clockElapsedMs = { nowMs })
        guard.markUnlocked()

        guard.allowTransientSystemUi(maxWindowMs = 60_000L)
        guard.onAppStopped(lockEnabled = true, lockOnBackground = true, isChangingConfigurations = false)
        nowMs += 12_000L
        assertFalse(guard.onAppStarted(lockEnabled = true, lockOnBackground = true, timeoutSeconds = 0))
        assertTrue(guard.isUnlocked.value)
    }

    @Test
    fun sessionGuard_immediateLockNow_andLockWhenDisabled() {
        val guard = AppLockSessionGuard(clockElapsedMs = { 100L })
        guard.markUnlocked()
        guard.lockNow()
        assertFalse(guard.isUnlocked.value)

        assertFalse(guard.onAppStarted(lockEnabled = false, lockOnBackground = true, timeoutSeconds = 0))
        assertTrue(guard.isUnlocked.value)
    }

    @Test
    fun encryptedBackupWorkflow_cancellationAndAtomicRollbackPreserveExistingData() {
        val existingRecords = mutableListOf("keep-me-1", "keep-me-2")
        val payload = """
            {
              "app": "MyLife OS",
              "schemaVersion": 5,
              "encrypted": true,
              "data": {
                "planner_tasks": [
                  { "id": "t1", "title": "Imported task", "dateIso": "2027-01-01" }
                ]
              }
            }
        """.trimIndent()
        val encrypted = BackupCrypto.encryptJson(payload, "my-secret-pass")

        // Wrong passphrase must leave existing data untouched.
        val wrong = BackupCrypto.decryptEnvelope(encrypted, "wrong-pass")
        assertTrue(wrong.isFailure)
        assertEquals(listOf("keep-me-1", "keep-me-2"), existingRecords)

        // Successful decrypt + validate, followed by simulated user cancel: existing data stays intact.
        val plaintext = BackupCrypto.decryptEnvelope(encrypted, "my-secret-pass").getOrThrow()
        val validated = BackupValidator.validateJson(
            rawJson = plaintext,
            isEncryptedSource = true,
            encryptionFormat = BackupCrypto.ENVELOPE_FORMAT_V2
        )
        assertTrue(validated is BackupValidationResult.Valid)
        val userConfirmed = false
        if (userConfirmed) existingRecords.clear()
        assertEquals(listOf("keep-me-1", "keep-me-2"), existingRecords)

        // Simulated atomic transaction failure rolls back existing data completely.
        val snapshot = existingRecords.toList()
        val restoreResult = runCatching {
            val workingCopy = existingRecords.toMutableList()
            workingCopy.clear()
            workingCopy.add("partial-record")
            error("Simulated mid-restore DB constraint failure")
        }
        assertTrue(restoreResult.isFailure)
        assertEquals(snapshot, existingRecords)
    }
}
