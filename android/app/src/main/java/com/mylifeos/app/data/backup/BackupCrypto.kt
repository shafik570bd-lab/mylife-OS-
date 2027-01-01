package com.mylifeos.app.data.backup

import com.mylifeos.app.security.BackupArchiveContract
import org.json.JSONObject
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

enum class BackupCryptoError {
    WEAK_PASSPHRASE,
    INVALID_ENVELOPE,
    UNSUPPORTED_FORMAT,
    OVERSIZED_ARCHIVE,
    WRONG_PASSPHRASE_OR_TAMPERED
}

class BackupCryptoException(
    val error: BackupCryptoError,
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause)

/**
 * Authenticated encryption helper for passphrase-protected MyLife OS backups.
 *
 * Uses standard JDK / Android API 26+ primitives only:
 * - Key derivation: PBKDF2WithHmacSHA256 (210,000 iterations for new v2 archives,
 *   16-byte random salt, 256-bit key)
 * - Cipher: AES/GCM/NoPadding (12-byte random IV, 128-bit authentication tag)
 * - Envelope v2 binds header metadata (format, kdf, iterations, salt, iv) as GCM AAD
 *   so header tampering is detected immediately during authenticated decryption.
 * - Backward compatible with reading v1 encrypted envelopes (`mylife-os-encrypted-v1`).
 */
object BackupCrypto {
    const val ENVELOPE_FORMAT_V1 = "mylife-os-encrypted-v1"
    const val ENVELOPE_FORMAT_V2 = "mylife-os-encrypted-v2"
    const val ENVELOPE_FORMAT = ENVELOPE_FORMAT_V2

    private const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val CIPHER_ALGORITHM = "AES/GCM/NoPadding"
    private const val DEFAULT_ITERATIONS = 210_000
    private const val MIN_ITERATIONS = 50_000
    private const val MAX_ITERATIONS = 1_000_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    const val MIN_PASSPHRASE_LENGTH = 8
    const val MAX_PASSPHRASE_LENGTH = 256

    private val SUPPORTED_FORMATS = setOf(ENVELOPE_FORMAT_V1, ENVELOPE_FORMAT_V2)
    private val random = SecureRandom()

    fun encryptJson(plaintextJson: String, passphrase: String): String {
        val chars = passphrase.toCharArray()
        return encryptJson(plaintextJson, chars)
    }

    fun encryptJson(plaintextJson: String, passphrase: CharArray): String {
        try {
            if (passphrase.size < MIN_PASSPHRASE_LENGTH) {
                throw BackupCryptoException(
                    BackupCryptoError.WEAK_PASSPHRASE,
                    "Backup passphrase must be at least $MIN_PASSPHRASE_LENGTH characters."
                )
            }
            if (passphrase.size > MAX_PASSPHRASE_LENGTH) {
                throw BackupCryptoException(
                    BackupCryptoError.WEAK_PASSPHRASE,
                    "Backup passphrase exceeds maximum supported length."
                )
            }
            val plaintextBytes = plaintextJson.toByteArray(Charsets.UTF_8)
            if (plaintextBytes.size > BackupArchiveContract.MAX_BACKUP_BYTES) {
                throw BackupCryptoException(
                    BackupCryptoError.OVERSIZED_ARCHIVE,
                    "Backup data exceeds maximum supported size (${BackupArchiveContract.MAX_BACKUP_BYTES} bytes)."
                )
            }

            val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
            val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
            val enc = Base64.getEncoder()
            val saltB64 = enc.encodeToString(salt)
            val ivB64 = enc.encodeToString(iv)
            val aad = buildV2Aad(ENVELOPE_FORMAT_V2, KDF_ALGORITHM, DEFAULT_ITERATIONS, saltB64, ivB64)

            val key = deriveKey(passphrase, salt, DEFAULT_ITERATIONS)
            val ciphertext = try {
                val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
                cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                cipher.updateAAD(aad)
                cipher.doFinal(plaintextBytes)
            } finally {
                plaintextBytes.fill(0)
            }

            return JSONObject()
                .put("format", ENVELOPE_FORMAT_V2)
                .put("kdf", KDF_ALGORITHM)
                .put("iterations", DEFAULT_ITERATIONS)
                .put("salt", saltB64)
                .put("iv", ivB64)
                .put("ciphertext", enc.encodeToString(ciphertext))
                .toString(2)
        } finally {
            passphrase.fill('\u0000')
        }
    }

    fun decryptEnvelope(envelopeJson: String, passphrase: String): Result<String> {
        return decryptEnvelope(envelopeJson, passphrase.toCharArray())
    }

    fun decryptEnvelope(envelopeJson: String, passphrase: CharArray): Result<String> = runCatching {
        try {
            val envelopeBytes = envelopeJson.toByteArray(Charsets.UTF_8)
            if (envelopeBytes.isEmpty()) {
                throw BackupCryptoException(BackupCryptoError.INVALID_ENVELOPE, "Encrypted backup file is empty.")
            }
            if (envelopeBytes.size > BackupArchiveContract.MAX_BACKUP_BYTES) {
                throw BackupCryptoException(
                    BackupCryptoError.OVERSIZED_ARCHIVE,
                    "Backup file exceeds maximum supported size (${BackupArchiveContract.MAX_BACKUP_BYTES} bytes)."
                )
            }
            if (passphrase.isEmpty()) {
                throw BackupCryptoException(
                    BackupCryptoError.WRONG_PASSPHRASE_OR_TAMPERED,
                    "Enter the backup passphrase to decrypt this file."
                )
            }

            val obj = try {
                JSONObject(envelopeJson)
            } catch (e: Exception) {
                throw BackupCryptoException(
                    BackupCryptoError.INVALID_ENVELOPE,
                    "Invalid encrypted backup format.",
                    e
                )
            }

            val format = obj.optString("format", "")
            if (format !in SUPPORTED_FORMATS) {
                throw BackupCryptoException(
                    BackupCryptoError.UNSUPPORTED_FORMAT,
                    "Unsupported encrypted backup format."
                )
            }

            val kdf = obj.optString("kdf", "")
            if (kdf != KDF_ALGORITHM) {
                throw BackupCryptoException(
                    BackupCryptoError.UNSUPPORTED_FORMAT,
                    "Unsupported backup key derivation algorithm."
                )
            }

            val iterations = try {
                obj.getInt("iterations")
            } catch (e: Exception) {
                throw BackupCryptoException(
                    BackupCryptoError.INVALID_ENVELOPE,
                    "Invalid encrypted backup metadata.",
                    e
                )
            }
            if (iterations !in MIN_ITERATIONS..MAX_ITERATIONS) {
                throw BackupCryptoException(
                    BackupCryptoError.INVALID_ENVELOPE,
                    "Invalid key derivation iteration count."
                )
            }

            val saltB64 = obj.optString("salt", "")
            val ivB64 = obj.optString("iv", "")
            val ciphertextB64 = obj.optString("ciphertext", "")
            if (saltB64.isEmpty() || ivB64.isEmpty() || ciphertextB64.isEmpty()) {
                throw BackupCryptoException(
                    BackupCryptoError.INVALID_ENVELOPE,
                    "Encrypted backup envelope is incomplete or damaged."
                )
            }

            val dec = Base64.getDecoder()
            val salt: ByteArray
            val iv: ByteArray
            val ciphertext: ByteArray
            try {
                salt = dec.decode(saltB64)
                iv = dec.decode(ivB64)
                ciphertext = dec.decode(ciphertextB64)
            } catch (e: IllegalArgumentException) {
                throw BackupCryptoException(
                    BackupCryptoError.INVALID_ENVELOPE,
                    "Encrypted backup encoding is damaged.",
                    e
                )
            }

            if (salt.size != SALT_BYTES || iv.size != IV_BYTES || ciphertext.size < (GCM_TAG_BITS / 8)) {
                throw BackupCryptoException(
                    BackupCryptoError.INVALID_ENVELOPE,
                    "Encrypted backup header or payload length is invalid."
                )
            }

            val key = deriveKey(passphrase, salt, iterations)
            val plaintext = try {
                val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                if (format == ENVELOPE_FORMAT_V2) {
                    cipher.updateAAD(buildV2Aad(format, kdf, iterations, saltB64, ivB64))
                }
                cipher.doFinal(ciphertext)
            } catch (e: AEADBadTagException) {
                throw BackupCryptoException(
                    BackupCryptoError.WRONG_PASSPHRASE_OR_TAMPERED,
                    "Wrong passphrase or the encrypted backup file has been tampered with.",
                    e
                )
            }

            try {
                if (plaintext.size > BackupArchiveContract.MAX_BACKUP_BYTES) {
                    throw BackupCryptoException(
                        BackupCryptoError.OVERSIZED_ARCHIVE,
                        "Decrypted backup exceeds maximum supported size."
                    )
                }
                String(plaintext, Charsets.UTF_8)
            } finally {
                plaintext.fill(0)
            }
        } finally {
            passphrase.fill('\u0000')
        }
    }

    fun detectEnvelopeFormat(rawJson: String): String? = runCatching {
        val format = JSONObject(rawJson).optString("format", "")
        if (format in SUPPORTED_FORMATS) format else null
    }.getOrNull()

    fun isEncryptedEnvelope(rawJson: String): Boolean = detectEnvelopeFormat(rawJson) != null

    private fun buildV2Aad(
        format: String,
        kdf: String,
        iterations: Int,
        saltB64: String,
        ivB64: String
    ): ByteArray = "$format|$kdf|$iterations|$saltB64|$ivB64".toByteArray(Charsets.UTF_8)

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val copy = password.copyOf()
        val spec = PBEKeySpec(copy, salt, iterations, KEY_LENGTH_BITS)
        return try {
            val encoded = SecretKeyFactory.getInstance(KDF_ALGORITHM).generateSecret(spec).encoded
            try {
                SecretKeySpec(encoded, "AES")
            } finally {
                encoded.fill(0)
            }
        } finally {
            spec.clearPassword()
            copy.fill('\u0000')
        }
    }
}
