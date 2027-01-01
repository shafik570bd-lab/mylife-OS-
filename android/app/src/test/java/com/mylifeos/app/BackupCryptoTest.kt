package com.mylifeos.app

import com.mylifeos.app.data.backup.BackupCrypto
import com.mylifeos.app.data.backup.BackupCryptoError
import com.mylifeos.app.data.backup.BackupCryptoException
import com.mylifeos.app.security.BackupArchiveContract
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class BackupCryptoTest {

    @Test
    fun roundTripEncryptAndDecryptV2_succeedsAndZeroesPassphrase() {
        val payload = """{"app":"MyLife OS","schemaVersion":5,"encrypted":true,"data":{"planner_tasks":[]}}"""
        val encryptPass = "strong-test-passphrase".toCharArray()

        val encrypted = BackupCrypto.encryptJson(payload, encryptPass)
        assertTrue(encryptPass.all { it == '\u0000' })
        assertTrue(BackupCrypto.isEncryptedEnvelope(encrypted))
        assertEquals(BackupCrypto.ENVELOPE_FORMAT_V2, BackupCrypto.detectEnvelopeFormat(encrypted))

        val decryptPass = "strong-test-passphrase".toCharArray()
        val decrypted = BackupCrypto.decryptEnvelope(encrypted, decryptPass)
        assertTrue(decryptPass.all { it == '\u0000' })
        assertTrue(decrypted.isSuccess)
        assertEquals(payload, decrypted.getOrNull())
    }

    @Test
    fun decryptLegacyV1Envelope_remainsSupported() {
        val payload = """{"app":"MyLife OS","schemaVersion":5,"data":{}}"""
        val pass = "legacy-passphrase-123"
        val salt = ByteArray(16) { (it + 1).toByte() }
        val iv = ByteArray(12) { (it + 11).toByte() }
        val iterations = 120_000
        val keySpec = PBEKeySpec(pass.toCharArray(), salt, iterations, 256)
        val key = SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(keySpec).encoded, "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(payload.toByteArray(Charsets.UTF_8))

        val enc = Base64.getEncoder()
        val v1Envelope = JSONObject()
            .put("format", BackupCrypto.ENVELOPE_FORMAT_V1)
            .put("kdf", "PBKDF2WithHmacSHA256")
            .put("iterations", iterations)
            .put("salt", enc.encodeToString(salt))
            .put("iv", enc.encodeToString(iv))
            .put("ciphertext", enc.encodeToString(ciphertext))
            .toString()

        assertEquals(BackupCrypto.ENVELOPE_FORMAT_V1, BackupCrypto.detectEnvelopeFormat(v1Envelope))
        val decrypted = BackupCrypto.decryptEnvelope(v1Envelope, pass)
        assertTrue(decrypted.isSuccess)
        assertEquals(payload, decrypted.getOrNull())
    }

    @Test
    fun wrongPassphrase_failsWithTypedAuthError() {
        val encrypted = BackupCrypto.encryptJson("""{"secret":"data"}""", "correct-passphrase")
        val result = BackupCrypto.decryptEnvelope(encrypted, "wrong-passphrase")
        assertTrue(result.isFailure)
        val ex = result.exceptionOrNull() as? BackupCryptoException
        assertEquals(BackupCryptoError.WRONG_PASSPHRASE_OR_TAMPERED, ex?.error)
    }

    @Test
    fun tamperedCiphertext_failsAuthentication() {
        val encrypted = BackupCrypto.encryptJson("""{"secret":"data"}""", "correct-passphrase")
        val obj = JSONObject(encrypted)
        val raw = Base64.getDecoder().decode(obj.getString("ciphertext"))
        raw[0] = (raw[0].toInt() xor 0xFF).toByte()
        obj.put("ciphertext", Base64.getEncoder().encodeToString(raw))

        val result = BackupCrypto.decryptEnvelope(obj.toString(), "correct-passphrase")
        assertTrue(result.isFailure)
        val ex = result.exceptionOrNull() as? BackupCryptoException
        assertEquals(BackupCryptoError.WRONG_PASSPHRASE_OR_TAMPERED, ex?.error)
    }

    @Test
    fun tamperedHeaderMetadataInV2_failsAadAuthentication() {
        val encrypted = BackupCrypto.encryptJson("""{"secret":"data"}""", "correct-passphrase")
        val obj = JSONObject(encrypted)
        obj.put("iterations", obj.getInt("iterations") + 1)

        val result = BackupCrypto.decryptEnvelope(obj.toString(), "correct-passphrase")
        assertTrue(result.isFailure)
        val ex = result.exceptionOrNull() as? BackupCryptoException
        assertEquals(BackupCryptoError.WRONG_PASSPHRASE_OR_TAMPERED, ex?.error)
    }

    @Test
    fun invalidOrUnsupportedEnvelope_isRejected() {
        assertFalse(BackupCrypto.isEncryptedEnvelope("""{"app":"MyLife OS"}"""))
        val badFormat = """{"format":"unknown-v9","kdf":"PBKDF2WithHmacSHA256","iterations":210000,"salt":"AA==","iv":"AA==","ciphertext":"AA=="}"""
        val res = BackupCrypto.decryptEnvelope(badFormat, "correct-passphrase")
        assertTrue(res.isFailure)
        assertEquals(BackupCryptoError.UNSUPPORTED_FORMAT, (res.exceptionOrNull() as? BackupCryptoException)?.error)
    }

    @Test
    fun oversizedArchive_isRejectedOnEncryptAndDecrypt() {
        val huge = "x".repeat(BackupArchiveContract.MAX_BACKUP_BYTES + 10)
        val encError = runCatching { BackupCrypto.encryptJson(huge, "strong-passphrase") }.exceptionOrNull()
        assertEquals(BackupCryptoError.OVERSIZED_ARCHIVE, (encError as? BackupCryptoException)?.error)

        val decResult = BackupCrypto.decryptEnvelope(huge, "strong-passphrase")
        assertTrue(decResult.isFailure)
        assertEquals(BackupCryptoError.OVERSIZED_ARCHIVE, (decResult.exceptionOrNull() as? BackupCryptoException)?.error)
    }

    @Test(expected = BackupCryptoException::class)
    fun shortPassphrase_isRejected() {
        BackupCrypto.encryptJson("{}", "short")
    }
}
