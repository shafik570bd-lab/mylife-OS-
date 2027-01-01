package com.mylifeos.app.data.backup

import com.mylifeos.app.security.BackupArchiveContract
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure JVM-testable validator for MyLife OS JSON backup archives.
 *
 * Security notes:
 * - Encrypted exports use AES-256-GCM envelopes via [BackupCrypto] (v2 format with header AAD).
 * - Plaintext archives claiming `"encrypted": true` without a decrypted envelope source are rejected
 *   to prevent silent downgrade or stripped-envelope attacks.
 */
data class ValidatedBackupArchive(
    val app: String,
    val schemaVersion: Int,
    val exportedAt: String,
    val root: JSONObject,
    val data: JSONObject,
    val groupCounts: Map<String, Int>,
    val totalRecords: Int,
    val isEncrypted: Boolean = false,
    val encryptionFormat: String? = null
)

sealed class BackupValidationResult {
    data class Valid(val archive: ValidatedBackupArchive) : BackupValidationResult()
    data class Invalid(val reason: String) : BackupValidationResult()
}

object BackupValidator {
    fun validateJson(
        rawJson: String,
        isEncryptedSource: Boolean = false,
        encryptionFormat: String? = null
    ): BackupValidationResult {
        val bytes = rawJson.toByteArray(Charsets.UTF_8)
        if (bytes.isEmpty()) {
            return BackupValidationResult.Invalid("Backup file is empty.")
        }
        if (bytes.size > BackupArchiveContract.MAX_BACKUP_BYTES) {
            return BackupValidationResult.Invalid(
                "Backup file exceeds maximum supported size (${BackupArchiveContract.MAX_BACKUP_BYTES} bytes)."
            )
        }

        val root = try {
            JSONObject(rawJson)
        } catch (e: Exception) {
            return BackupValidationResult.Invalid("Malformed JSON archive: ${e.message ?: "parse error"}")
        }

        val app = root.optString("app", "")
        if (app != BackupArchiveContract.APP_IDENTIFIER) {
            return BackupValidationResult.Invalid(
                "Invalid archive identifier. Expected '${BackupArchiveContract.APP_IDENTIFIER}'."
            )
        }

        if (!root.has("schemaVersion") || root.isNull("schemaVersion")) {
            return BackupValidationResult.Invalid("Missing required schemaVersion field.")
        }
        val schemaVersion = root.optInt("schemaVersion", -1)
        if (schemaVersion != BackupArchiveContract.SCHEMA_VERSION) {
            return BackupValidationResult.Invalid(
                "Unsupported schema version $schemaVersion. Expected version ${BackupArchiveContract.SCHEMA_VERSION}."
            )
        }

        // Prevent accepting a stripped/downgraded plaintext archive that claims to be encrypted.
        if (root.optBoolean("encrypted", false) && !isEncryptedSource) {
            return BackupValidationResult.Invalid(
                "Archive is marked as encrypted but does not have a valid encrypted envelope."
            )
        }

        val data = root.optJSONObject("data")
            ?: return BackupValidationResult.Invalid("Missing required 'data' object in archive.")

        val counts = linkedMapOf<String, Int>()
        var totalRecords = 0

        val keys = data.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key !in BackupArchiveContract.ALLOWED_GROUPS) {
                return BackupValidationResult.Invalid("Unexpected data group '$key' in archive.")
            }
            val value = data.opt(key)
            when (key) {
                "preferences", "prayer_settings" -> {
                    if (value !is JSONObject) {
                        return BackupValidationResult.Invalid("Group '$key' must be a JSON object.")
                    }
                    counts[key] = 1
                }
                else -> {
                    if (value !is JSONArray) {
                        return BackupValidationResult.Invalid("Group '$key' must be a JSON array.")
                    }
                    for (i in 0 until value.length()) {
                        if (value.opt(i) !is JSONObject) {
                            return BackupValidationResult.Invalid(
                                "Group '$key' contains a non-object record at index $i."
                            )
                        }
                    }
                    counts[key] = value.length()
                    totalRecords += value.length()
                }
            }
        }

        val exportedAt = root.optString("exportedAt", "")
        return BackupValidationResult.Valid(
            ValidatedBackupArchive(
                app = app,
                schemaVersion = schemaVersion,
                exportedAt = exportedAt,
                root = root,
                data = data,
                groupCounts = counts,
                totalRecords = totalRecords,
                isEncrypted = isEncryptedSource,
                encryptionFormat = encryptionFormat
            )
        )
    }
}
