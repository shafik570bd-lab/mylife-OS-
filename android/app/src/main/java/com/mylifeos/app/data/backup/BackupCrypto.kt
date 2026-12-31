package com.mylifeos.app.data.backup

import org.json.JSONObject
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Authenticated encryption helper for optional passphrase-protected MyLife OS backups.
 *
 * Uses standard JDK / Android API 26+ primitives only:
 * - Key derivation: PBKDF2WithHmacSHA256 (120,000 iterations, 16-byte random salt, 256-bit key)
 * - Cipher: AES/GCM/NoPadding (12-byte random IV, 128-bit authentication tag)
 *
 * Note: This helper is ready for integration into SAF export/import UI in Android Studio.
 * Existing plaintext backups exported by BackupManager remain labeled as unencrypted.
 */
object BackupCrypto {
    const val ENVELOPE_FORMAT = "mylife-os-encrypted-v1"
    private const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val CIPHER_ALGORITHM = "AES/GCM/NoPadding"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val MIN_PASSPHRASE_LENGTH = 8

    private val random = SecureRandom()

    fun encryptJson(plaintextJson: String, passphrase: String): String {
        require(passphrase.length >= MIN_PASSPHRASE_LENGTH) {
            "Backup passphrase must be at least $MIN_PASSPHRASE_LENGTH characters."
        }
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val key = deriveKey(passphrase.toCharArray(), salt, ITERATIONS)

        val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintextJson.toByteArray(Charsets.UTF_8))

        val enc = Base64.getEncoder()
        return JSONObject()
            .put("format", ENVELOPE_FORMAT)
            .put("kdf", KDF_ALGORITHM)
            .put("iterations", ITERATIONS)
            .put("salt", enc.encodeToString(salt))
            .put("iv", enc.encodeToString(iv))
            .put("ciphertext", enc.encodeToString(ciphertext))
            .toString(2)
    }

    fun decryptEnvelope(envelopeJson: String, passphrase: String): Result<String> = runCatching {
        val obj = JSONObject(envelopeJson)
        require(obj.optString("format") == ENVELOPE_FORMAT) { "Unsupported encrypted backup format." }
        val iterations = obj.getInt("iterations")
        require(iterations in 50_000..1_000_000) { "Invalid key derivation iteration count." }

        val dec = Base64.getDecoder()
        val salt = dec.decode(obj.getString("salt"))
        val iv = dec.decode(obj.getString("iv"))
        val ciphertext = dec.decode(obj.getString("ciphertext"))
        require(salt.size == SALT_BYTES && iv.size == IV_BYTES) { "Invalid salt or IV length." }

        val key = deriveKey(passphrase.toCharArray(), salt, iterations)
        val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plaintext = cipher.doFinal(ciphertext)
        String(plaintext, Charsets.UTF_8)
    }

    fun isEncryptedEnvelope(rawJson: String): Boolean = runCatching {
        JSONObject(rawJson).optString("format") == ENVELOPE_FORMAT
    }.getOrDefault(false)

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS)
        return try {
            val encoded = SecretKeyFactory.getInstance(KDF_ALGORITHM).generateSecret(spec).encoded
            SecretKeySpec(encoded, "AES")
        } finally {
            spec.clearPassword()
            password.fill('\u0000')
        }
    }
}
