package com.mylifeos.app

import com.mylifeos.app.data.backup.BackupCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCryptoTest {

    @Test
    fun roundTripEncryptAndDecrypt_succeeds() {
        val payload = """{"app":"MyLife OS","schemaVersion":5,"data":{"planner_tasks":[]}}"""
        val passphrase = "strong-test-passphrase"

        val encrypted = BackupCrypto.encryptJson(payload, passphrase)
        assertTrue(BackupCrypto.isEncryptedEnvelope(encrypted))

        val decrypted = BackupCrypto.decryptEnvelope(encrypted, passphrase)
        assertTrue(decrypted.isSuccess)
        assertEquals(payload, decrypted.getOrNull())
    }

    @Test
    fun wrongPassphrase_failsAuthentication() {
        val encrypted = BackupCrypto.encryptJson("""{"secret":"data"}""", "correct-passphrase")
        val result = BackupCrypto.decryptEnvelope(encrypted, "wrong-passphrase")
        assertTrue(result.isFailure)
    }

    @Test
    fun tamperedCiphertext_failsAuthentication() {
        val encrypted = BackupCrypto.encryptJson("""{"secret":"data"}""", "correct-passphrase")
        val tampered = encrypted.replaceFirst("A", "B").let {
            if (it == encrypted) encrypted.replaceFirst("a", "b") else it
        }
        val result = BackupCrypto.decryptEnvelope(tampered, "correct-passphrase")
        assertTrue(result.isFailure)
    }

    @Test(expected = IllegalArgumentException::class)
    fun shortPassphrase_isRejected() {
        BackupCrypto.encryptJson("{}", "short")
    }
}
