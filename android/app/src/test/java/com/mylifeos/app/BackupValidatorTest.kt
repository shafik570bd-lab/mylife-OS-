package com.mylifeos.app

import com.mylifeos.app.data.backup.BackupValidationResult
import com.mylifeos.app.data.backup.BackupValidator
import com.mylifeos.app.security.BackupArchiveContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupValidatorTest {

    @Test
    fun validArchive_returnsCountsAndMetadata() {
        val json = """
            {
              "app": "${BackupArchiveContract.APP_IDENTIFIER}",
              "schemaVersion": ${BackupArchiveContract.SCHEMA_VERSION},
              "exportedAt": "2026-12-31T10:00:00Z",
              "data": {
                "preferences": { "themeMode": "LIGHT", "language": "EN" },
                "planner_tasks": [
                  { "id": "t1", "title": "Read paper", "dateIso": "2026-12-31" }
                ],
                "study_notes": [
                  { "id": "n1", "title": "Notes", "content": "Summary", "updatedAtIso": "2026-12-31" },
                  { "id": "n2", "title": "Notes 2", "content": "Outline", "updatedAtIso": "2026-12-31" }
                ]
              }
            }
        """.trimIndent()

        val result = BackupValidator.validateJson(json)
        assertTrue(result is BackupValidationResult.Valid)
        val archive = (result as BackupValidationResult.Valid).archive
        assertEquals(3, archive.totalRecords)
        assertEquals(1, archive.groupCounts["planner_tasks"])
        assertEquals(2, archive.groupCounts["study_notes"])
    }

    @Test
    fun wrongAppIdentifier_isRejected() {
        val json = """
            {
              "app": "OtherApp",
              "schemaVersion": ${BackupArchiveContract.SCHEMA_VERSION},
              "data": {}
            }
        """.trimIndent()

        assertTrue(BackupValidator.validateJson(json) is BackupValidationResult.Invalid)
    }

    @Test
    fun wrongSchemaVersion_isRejected() {
        val json = """
            {
              "app": "${BackupArchiveContract.APP_IDENTIFIER}",
              "schemaVersion": 99,
              "data": {}
            }
        """.trimIndent()

        assertTrue(BackupValidator.validateJson(json) is BackupValidationResult.Invalid)
    }

    @Test
    fun unknownGroup_isRejected() {
        val json = """
            {
              "app": "${BackupArchiveContract.APP_IDENTIFIER}",
              "schemaVersion": ${BackupArchiveContract.SCHEMA_VERSION},
              "data": {
                "unexpected_table": []
              }
            }
        """.trimIndent()

        assertTrue(BackupValidator.validateJson(json) is BackupValidationResult.Invalid)
    }

    @Test
    fun malformedJson_isRejected() {
        assertTrue(BackupValidator.validateJson("{not-valid-json") is BackupValidationResult.Invalid)
    }

    @Test
    fun oversizedBackup_isRejected() {
        val padding = "a".repeat(BackupArchiveContract.MAX_BACKUP_BYTES + 1)
        assertTrue(BackupValidator.validateJson(padding) is BackupValidationResult.Invalid)
    }

    @Test
    fun nonObjectArrayElement_isRejected() {
        val json = """
            {
              "app": "${BackupArchiveContract.APP_IDENTIFIER}",
              "schemaVersion": ${BackupArchiveContract.SCHEMA_VERSION},
              "data": {
                "planner_tasks": ["not-an-object"]
              }
            }
        """.trimIndent()

        assertTrue(BackupValidator.validateJson(json) is BackupValidationResult.Invalid)
    }

    @Test
    fun plaintextClaimingEncrypted_isRejected() {
        val json = """
            {
              "app": "${BackupArchiveContract.APP_IDENTIFIER}",
              "schemaVersion": ${BackupArchiveContract.SCHEMA_VERSION},
              "encrypted": true,
              "data": { "planner_tasks": [] }
            }
        """.trimIndent()

        val result = BackupValidator.validateJson(json, isEncryptedSource = false)
        assertTrue(result is BackupValidationResult.Invalid)
    }

    @Test
    fun decryptedEncryptedArchive_preservesEncryptionMetadata() {
        val json = """
            {
              "app": "${BackupArchiveContract.APP_IDENTIFIER}",
              "schemaVersion": ${BackupArchiveContract.SCHEMA_VERSION},
              "encrypted": true,
              "data": { "planner_tasks": [] }
            }
        """.trimIndent()

        val result = BackupValidator.validateJson(
            rawJson = json,
            isEncryptedSource = true,
            encryptionFormat = "mylife-os-encrypted-v2"
        )
        assertTrue(result is BackupValidationResult.Valid)
        val archive = (result as BackupValidationResult.Valid).archive
        assertTrue(archive.isEncrypted)
        assertEquals("mylife-os-encrypted-v2", archive.encryptionFormat)
    }

    @Test
    fun emptyArchive_isRejected() {
        assertTrue(BackupValidator.validateJson("") is BackupValidationResult.Invalid)
    }
}
