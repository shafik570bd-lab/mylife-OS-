package com.mylifeos.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.mylifeos.app.data.local.AcademicItemEntity
import com.mylifeos.app.data.local.AiActionLogEntity
import com.mylifeos.app.data.local.DashboardSectionEntity
import com.mylifeos.app.data.local.ExerciseEntryEntity
import com.mylifeos.app.data.local.FinanceTransactionEntity
import com.mylifeos.app.data.local.FlashcardEntity
import com.mylifeos.app.data.local.GoalMilestoneEntity
import com.mylifeos.app.data.local.HabitEntity
import com.mylifeos.app.data.local.JournalEntryEntity
import com.mylifeos.app.data.local.LifeGoalEntity
import com.mylifeos.app.data.local.MealEntryEntity
import com.mylifeos.app.data.local.MyLifeDatabase
import com.mylifeos.app.data.local.PhysicalHealthRecordEntity
import com.mylifeos.app.data.local.PlannerTaskEntity
import com.mylifeos.app.data.local.PrayerLogEntity
import com.mylifeos.app.data.local.QuickCaptureEntity
import com.mylifeos.app.data.local.ReadingItemEntity
import com.mylifeos.app.data.local.ResearchStageEntity
import com.mylifeos.app.data.local.RoutineEntity
import com.mylifeos.app.data.local.RoutineStepEntity
import com.mylifeos.app.data.local.SavingsGoalEntity
import com.mylifeos.app.data.local.ShoppingItemEntity
import com.mylifeos.app.data.local.SleepRecordEntity
import com.mylifeos.app.data.local.StudyCourseEntity
import com.mylifeos.app.data.local.StudyNoteEntity
import com.mylifeos.app.data.local.StudySessionEntity
import com.mylifeos.app.data.local.TutoringLessonEntity
import com.mylifeos.app.data.local.TutoringStudentEntity
import com.mylifeos.app.data.local.WaterLogEntity
import com.mylifeos.app.data.local.WellbeingCheckInEntity
import com.mylifeos.app.data.preferences.AppLanguage
import com.mylifeos.app.data.preferences.AppThemeMode
import com.mylifeos.app.data.preferences.UserPreferencesRepository
import com.mylifeos.app.security.BackupArchiveContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.time.Instant

/**
 * Storage Access Framework (SAF) encrypted backup & restore manager.
 *
 * Security guarantees:
 * - Exports are encrypted via [BackupCrypto] (AES-256-GCM, PBKDF2-HMAC-SHA256 210k iterations,
 *   random 16-byte salt & 12-byte IV, header AAD binding). Never silently downgrades to plaintext.
 * - Imports strictly enforce size limits (5 MB), format/version checks, authenticated decryption,
 *   and schema validation BEFORE presenting restore summary & confirmation.
 * - Legacy plaintext JSON backups remain importable only with an explicit warning flag.
 * - Never writes outside user-selected SAF document URIs, and never logs backup contents or passphrases.
 * - Database restore runs atomically inside Room `withTransaction`; any failure rolls back safely.
 */
sealed class BackupInspectionResult {
    data class NeedsPassphrase(val envelopeJson: String, val format: String) : BackupInspectionResult()
    data class ReadyForRestore(
        val archive: ValidatedBackupArchive,
        val isLegacyPlaintext: Boolean
    ) : BackupInspectionResult()
    data class Invalid(val reason: String) : BackupInspectionResult()
}

class BackupManager(
    private val database: MyLifeDatabase,
    private val preferencesRepository: UserPreferencesRepository
) {
    suspend fun exportToJsonString(markEncryptedPayload: Boolean = true): String = withContext(Dispatchers.IO) {
        val prefs = preferencesRepository.preferences.first()
        val data = JSONObject()

        data.put(
            "preferences",
            JSONObject()
                .put("themeMode", prefs.themeMode.name)
                .put("language", prefs.language.name)
                .put("currency", prefs.currency)
                .put("weekStart", prefs.weekStart)
                .put("timeFormat", prefs.timeFormat)
                .put("aiRequireApproval", prefs.aiRequireApproval)
                .put("appLockEnabled", prefs.appLockEnabled)
                .put("appLockOnBackground", prefs.appLockOnBackground)
                .put("appLockTimeoutSeconds", prefs.appLockTimeoutSeconds)
                .put("dashboardShowPrayerCard", prefs.dashboardShowPrayerCard)
                .put("dashboardShowQuickCapture", prefs.dashboardShowQuickCapture)
                .put("dashboardCompactMode", prefs.dashboardCompactMode)
                .put("aiBackendBaseUrl", prefs.aiBackendBaseUrl)
                .put("aiShareContextSummary", prefs.aiShareContextSummary)
                .put("aiIncludeTaskTitles", prefs.aiIncludeTaskTitles)
        )

        data.put("sections", JSONArray().apply {
            database.dashboardSectionDao().getAll().forEach {
                put(
                    JSONObject()
                        .put("sectionKey", it.sectionKey)
                        .put("displayOrder", it.displayOrder)
                        .put("isVisible", it.isVisible)
                        .put("updatedAtEpochMs", it.updatedAtEpochMs)
                )
            }
        })

        data.put("quick_captures", JSONArray().apply {
            database.quickCaptureDao().getAll().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("content", it.content)
                        .put("category", it.category)
                        .put("createdAtEpochMs", it.createdAtEpochMs)
                )
            }
        })

        data.put("ai_action_log", JSONArray().apply {
            database.aiActionLogDao().getAll().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("userPrompt", it.userPrompt)
                        .put("proposedAction", it.proposedAction)
                        .put("approvalStatus", it.approvalStatus)
                        .put("timestampEpochMs", it.timestampEpochMs)
                )
            }
        })

        data.put("planner_tasks", JSONArray().apply {
            database.plannerTaskDao().getAll().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("title", it.title)
                        .put("dateIso", it.dateIso)
                        .putNullable("dueTime", it.dueTime)
                        .putNullable("durationMinutes", it.durationMinutes)
                        .put("category", it.category)
                        .put("priority", it.priority)
                        .put("done", it.done)
                        .put("kind", it.kind)
                        .put("recurrence", it.recurrence)
                        .putNullable("notes", it.notes)
                        .putNullable("routineId", it.routineId)
                        .putNullable("carriedFromDate", it.carriedFromDate)
                        .put("exactAlarmRequested", it.exactAlarmRequested)
                        .put("updatedAtEpochMs", it.updatedAtEpochMs)
                )
            }
        })

        data.put("routines", JSONArray().apply {
            val stepsByRoutine = database.routineDao().getAllSteps().groupBy { it.routineId }
            database.routineDao().getAllRoutines().forEach { r ->
                val stepsJson = JSONArray().apply {
                    stepsByRoutine[r.id].orEmpty().forEach { s ->
                        put(
                            JSONObject()
                                .put("id", s.id)
                                .put("routineId", s.routineId)
                                .put("title", s.title)
                                .put("startTime", s.startTime)
                                .put("durationMinutes", s.durationMinutes)
                                .put("category", s.category)
                        )
                    }
                }
                put(
                    JSONObject()
                        .put("id", r.id)
                        .put("name", r.name)
                        .put("recurrence", r.recurrence)
                        .put("active", r.active)
                        .put("steps", stepsJson)
                )
            }
        })

        data.put("milestones", JSONArray().apply {
            database.goalMilestoneDao().getAll().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("level", it.level)
                        .put("title", it.title)
                        .put("periodLabel", it.periodLabel)
                        .putNullable("parentId", it.parentId)
                        .put("category", it.category)
                        .put("status", it.status)
                )
            }
        })

        data.put("meals", JSONArray().apply {
            database.mealDao().getAll().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("dateIso", it.dateIso)
                        .put("time", it.time)
                        .put("slot", it.slot)
                        .put("description", it.description)
                        .putNullable("portion", it.portion)
                        .putNullable("optionalCalories", it.optionalCalories)
                        .putNullable("optionalProteinG", it.optionalProteinG)
                        .put("nutritionIsEstimate", it.nutritionIsEstimate)
                        .putNullable("photoUri", it.photoUri)
                        .putNullable("notes", it.notes)
                )
            }
        })

        data.put("water_logs", JSONArray().apply {
            database.waterLogDao().getAll().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("dateIso", it.dateIso)
                        .put("time", it.time)
                        .put("amountMl", it.amountMl)
                )
            }
        })

        data.put("exercises", JSONArray().apply {
            database.exerciseDao().getAll().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("dateIso", it.dateIso)
                        .put("type", it.type)
                        .putNullable("customName", it.customName)
                        .put("durationMinutes", it.durationMinutes)
                        .putNullable("distanceKm", it.distanceKm)
                        .put("intensity", it.intensity)
                        .putNullable("notes", it.notes)
                )
            }
        })

        data.put("physical_health", JSONArray().apply {
            database.physicalHealthDao().getAll().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("kind", it.kind)
                        .put("title", it.title)
                        .put("startDateIso", it.startDateIso)
                        .putNullable("endDateIso", it.endDateIso)
                        .putNullable("selfReportedSeverity", it.selfReportedSeverity)
                        .putNullable("weightKg", it.weightKg)
                        .putNullable("observations", it.observations)
                        .putNullable("recoveryNotes", it.recoveryNotes)
                )
            }
        })

        data.put("wellbeing_checkins", JSONArray().apply {
            database.wellbeingDao().getAll().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("dateIso", it.dateIso)
                        .put("mood", it.mood)
                        .put("stress", it.stress)
                        .put("motivation", it.motivation)
                        .put("energy", it.energy)
                        .put("emotionalState", it.emotionalState)
                        .putNullable("reflection", it.reflection)
                )
            }
        })

        data.put("sleep_records", JSONArray().apply {
            database.sleepDao().getAll().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("dateIso", it.dateIso)
                        .put("bedtime", it.bedtime)
                        .put("wakeTime", it.wakeTime)
                        .put("durationMinutes", it.durationMinutes)
                        .put("quality", it.quality)
                        .put("daytimeTiredness", it.daytimeTiredness)
                        .put("isRestDay", it.isRestDay)
                        .putNullable("notes", it.notes)
                )
            }
        })

        val studyDao = database.studyDao()
        data.put("study_courses", JSONArray().apply {
            studyDao.getAllCourses().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("code", it.code)
                        .put("title", it.title)
                        .put("semester", it.semester)
                        .putNullable("instructor", it.instructor)
                )
            }
        })
        data.put("study_sessions", JSONArray().apply {
            studyDao.getAllSessions().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("dateIso", it.dateIso)
                        .putNullable("courseId", it.courseId)
                        .put("topic", it.topic)
                        .put("durationMinutes", it.durationMinutes)
                        .put("mode", it.mode)
                )
            }
        })
        data.put("study_notes", JSONArray().apply {
            studyDao.getAllNotes().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .putNullable("courseId", it.courseId)
                        .put("title", it.title)
                        .put("content", it.content)
                        .put("updatedAtIso", it.updatedAtIso)
                )
            }
        })
        data.put("academic_items", JSONArray().apply {
            studyDao.getAllAcademicItems().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .putNullable("courseId", it.courseId)
                        .put("kind", it.kind)
                        .put("title", it.title)
                        .put("dueDateIso", it.dueDateIso)
                        .put("completed", it.completed)
                        .putNullable("notes", it.notes)
                )
            }
        })
        data.put("flashcards", JSONArray().apply {
            studyDao.getAllFlashcards().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .putNullable("courseId", it.courseId)
                        .put("front", it.front)
                        .put("back", it.back)
                        .put("intervalDays", it.intervalDays)
                        .put("easeFactor", it.easeFactor)
                        .put("nextReviewDateIso", it.nextReviewDateIso)
                        .put("reviewCount", it.reviewCount)
                )
            }
        })
        data.put("reading_items", JSONArray().apply {
            studyDao.getAllReadingItems().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("title", it.title)
                        .putNullable("author", it.author)
                        .put("kind", it.kind)
                        .put("status", it.status)
                        .put("currentPage", it.currentPage)
                        .put("totalPages", it.totalPages)
                        .putNullable("notes", it.notes)
                )
            }
        })
        data.put("research_stages", JSONArray().apply {
            studyDao.getAllResearchStages().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("level", it.level)
                        .put("title", it.title)
                        .put("targetPeriod", it.targetPeriod)
                        .put("milestoneSummary", it.milestoneSummary)
                        .put("status", it.status)
                )
            }
        })

        val lifeDao = database.lifeModulesDao()
        data.put("tutoring_students", JSONArray().apply {
            lifeDao.getAllStudents().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("label", it.label)
                        .put("subject", it.subject)
                        .put("scheduleNote", it.scheduleNote)
                        .put("ratePerLesson", it.ratePerLesson)
                        .putNullable("homeworkNote", it.homeworkNote)
                        .putNullable("progressNote", it.progressNote)
                )
            }
        })
        data.put("tutoring_lessons", JSONArray().apply {
            lifeDao.getAllLessons().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("studentId", it.studentId)
                        .put("dateIso", it.dateIso)
                        .put("attended", it.attended)
                        .put("paid", it.paid)
                        .put("amount", it.amount)
                        .putNullable("prepNote", it.prepNote)
                )
            }
        })
        data.put("finance_transactions", JSONArray().apply {
            lifeDao.getAllTransactions().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("dateIso", it.dateIso)
                        .put("kind", it.kind)
                        .put("category", it.category)
                        .put("description", it.description)
                        .put("amount", it.amount)
                        .putNullable("source", it.source)
                )
            }
        })
        data.put("savings_goals", JSONArray().apply {
            lifeDao.getAllSavingsGoals().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("title", it.title)
                        .put("targetAmount", it.targetAmount)
                        .put("savedAmount", it.savedAmount)
                )
            }
        })
        data.put("shopping_items", JSONArray().apply {
            lifeDao.getAllShoppingItems().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("label", it.label)
                        .putNullable("estimatedCost", it.estimatedCost)
                        .put("checked", it.checked)
                )
            }
        })
        data.put("life_goals", JSONArray().apply {
            lifeDao.getAllLifeGoals().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("horizon", it.horizon)
                        .put("category", it.category)
                        .put("title", it.title)
                        .put("progressPct", it.progressPct)
                )
            }
        })
        data.put("habits", JSONArray().apply {
            lifeDao.getAllHabits().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("name", it.name)
                        .put("schedule", it.schedule)
                        .put("completedDatesCsv", it.completedDatesCsv)
                )
            }
        })
        data.put("prayer_logs", JSONArray().apply {
            lifeDao.getAllPrayerLogs().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("dateIso", it.dateIso)
                        .put("prayerKey", it.prayerKey)
                        .put("scheduledTime", it.scheduledTime)
                        .put("checked", it.checked)
                )
            }
        })
        data.put("journal_entries", JSONArray().apply {
            lifeDao.getAllJournalEntries().forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("dateIso", it.dateIso)
                        .put("kind", it.kind)
                        .putNullable("moodTag", it.moodTag)
                        .put("title", it.title)
                        .put("body", it.body)
                )
            }
        })

        JSONObject()
            .put("app", BackupArchiveContract.APP_IDENTIFIER)
            .put("schemaVersion", BackupArchiveContract.SCHEMA_VERSION)
            .put("encrypted", markEncryptedPayload)
            .put("exportedAt", Instant.now().toString())
            .put("data", data)
            .toString(2)
    }

    /**
     * Encrypts and writes the complete local backup archive to a user-selected SAF destination.
     * Clears the caller's passphrase buffer in `finally`. Never falls back to plaintext.
     */
    suspend fun writeEncryptedExportToUri(
        context: Context,
        uri: Uri,
        passphrase: CharArray
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            runCatching {
                val payloadJson = exportToJsonString(markEncryptedPayload = true)
                val envelopeJson = BackupCrypto.encryptJson(payloadJson, passphrase)
                val bytes = envelopeJson.toByteArray(Charsets.UTF_8)
                context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                    out.write(bytes)
                    out.flush()
                } ?: error("Unable to open selected backup destination.")
                bytes.size
            }
        } finally {
            passphrase.fill('\u0000')
        }
    }

    suspend fun inspectImportUri(context: Context, uri: Uri): BackupInspectionResult =
        withContext(Dispatchers.IO) {
            val raw = try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(chunk)
                        if (read == -1) break
                        total += read
                        if (total > BackupArchiveContract.MAX_BACKUP_BYTES) {
                            return@withContext BackupInspectionResult.Invalid(
                                "Backup file exceeds maximum supported size (${BackupArchiveContract.MAX_BACKUP_BYTES} bytes)."
                            )
                        }
                        buffer.write(chunk, 0, read)
                    }
                    buffer.toString(Charsets.UTF_8.name())
                } ?: return@withContext BackupInspectionResult.Invalid("Unable to open selected file.")
            } catch (e: Exception) {
                return@withContext BackupInspectionResult.Invalid(
                    "Could not read selected file: ${e.message ?: "I/O error"}"
                )
            }

            if (raw.isBlank()) {
                return@withContext BackupInspectionResult.Invalid("Backup file is empty.")
            }

            val encryptedFormat = BackupCrypto.detectEnvelopeFormat(raw)
            if (encryptedFormat != null) {
                return@withContext BackupInspectionResult.NeedsPassphrase(
                    envelopeJson = raw,
                    format = encryptedFormat
                )
            }

            when (val result = BackupValidator.validateJson(raw, isEncryptedSource = false)) {
                is BackupValidationResult.Valid -> BackupInspectionResult.ReadyForRestore(
                    archive = result.archive,
                    isLegacyPlaintext = true
                )
                is BackupValidationResult.Invalid -> BackupInspectionResult.Invalid(result.reason)
            }
        }

    suspend fun decryptAndValidateEnvelope(
        envelopeJson: String,
        passphrase: CharArray
    ): BackupInspectionResult = withContext(Dispatchers.IO) {
        try {
            val format = BackupCrypto.detectEnvelopeFormat(envelopeJson)
                ?: return@withContext BackupInspectionResult.Invalid("Unsupported encrypted backup format.")

            val decrypted = BackupCrypto.decryptEnvelope(envelopeJson, passphrase)
            val plaintext = decrypted.getOrElse { err ->
                return@withContext BackupInspectionResult.Invalid(
                    err.message ?: "Wrong passphrase or tampered encrypted backup file."
                )
            }

            when (val validation = BackupValidator.validateJson(
                rawJson = plaintext,
                isEncryptedSource = true,
                encryptionFormat = format
            )) {
                is BackupValidationResult.Valid -> BackupInspectionResult.ReadyForRestore(
                    archive = validation.archive,
                    isLegacyPlaintext = false
                )
                is BackupValidationResult.Invalid -> BackupInspectionResult.Invalid(validation.reason)
            }
        } finally {
            passphrase.fill('\u0000')
        }
    }

    /**
     * Atomically replaces local Room tables with records from a validated archive.
     * Caller MUST obtain explicit user confirmation before invoking this method.
     */
    suspend fun restoreValidatedArchive(archive: ValidatedBackupArchive): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val data = archive.data

                database.withTransaction {
                    data.optJSONArray("sections")?.let { arr ->
                        database.dashboardSectionDao().clearAll()
                        val list = arr.mapObjects {
                            DashboardSectionEntity(
                                sectionKey = it.getString("sectionKey"),
                                displayOrder = it.getInt("displayOrder"),
                                isVisible = it.optBoolean("isVisible", true),
                                updatedAtEpochMs = it.optLong("updatedAtEpochMs", System.currentTimeMillis())
                            )
                        }
                        database.dashboardSectionDao().upsertAll(list)
                    }

                    data.optJSONArray("quick_captures")?.let { arr ->
                        database.quickCaptureDao().clearAll()
                        arr.forEachObject {
                            database.quickCaptureDao().insert(
                                QuickCaptureEntity(
                                    id = it.optLong("id", 0L),
                                    content = it.getString("content"),
                                    category = it.optString("category", "note"),
                                    createdAtEpochMs = it.optLong("createdAtEpochMs", System.currentTimeMillis())
                                )
                            )
                        }
                    }

                    data.optJSONArray("ai_action_log")?.let { arr ->
                        database.aiActionLogDao().clearAll()
                        arr.forEachObject {
                            database.aiActionLogDao().insert(
                                AiActionLogEntity(
                                    id = it.optLong("id", 0L),
                                    userPrompt = it.getString("userPrompt"),
                                    proposedAction = it.getString("proposedAction"),
                                    approvalStatus = it.optString("approvalStatus", "recorded"),
                                    timestampEpochMs = it.optLong("timestampEpochMs", System.currentTimeMillis())
                                )
                            )
                        }
                    }

                    data.optJSONArray("planner_tasks")?.let { arr ->
                        database.plannerTaskDao().clearAll()
                        val list = arr.mapObjects {
                            PlannerTaskEntity(
                                id = it.getString("id"),
                                title = it.getString("title"),
                                dateIso = it.getString("dateIso"),
                                dueTime = it.optStringOrNull("dueTime"),
                                durationMinutes = it.optIntOrNull("durationMinutes"),
                                category = it.optString("category", "Personal"),
                                priority = it.optString("priority", "medium"),
                                done = it.optBoolean("done", false),
                                kind = it.optString("kind", "task"),
                                recurrence = it.optString("recurrence", "none"),
                                notes = it.optStringOrNull("notes"),
                                routineId = it.optStringOrNull("routineId"),
                                carriedFromDate = it.optStringOrNull("carriedFromDate"),
                                exactAlarmRequested = it.optBoolean("exactAlarmRequested", false),
                                updatedAtEpochMs = it.optLong("updatedAtEpochMs", System.currentTimeMillis())
                            )
                        }
                        database.plannerTaskDao().upsertAll(list)
                    }

                    data.optJSONArray("routines")?.let { arr ->
                        database.routineDao().clearAllRoutines()
                        arr.forEachObject { r ->
                            val routineId = r.getString("id")
                            database.routineDao().upsertRoutine(
                                RoutineEntity(
                                    id = routineId,
                                    name = r.getString("name"),
                                    recurrence = r.optString("recurrence", "daily"),
                                    active = r.optBoolean("active", true)
                                )
                            )
                            val steps = r.optJSONArray("steps")?.mapObjects { s ->
                                RoutineStepEntity(
                                    id = s.getString("id"),
                                    routineId = routineId,
                                    title = s.getString("title"),
                                    startTime = s.getString("startTime"),
                                    durationMinutes = s.getInt("durationMinutes"),
                                    category = s.optString("category", "Personal")
                                )
                            }.orEmpty()
                            if (steps.isNotEmpty()) database.routineDao().upsertSteps(steps)
                        }
                    }

                    data.optJSONArray("milestones")?.let { arr ->
                        database.goalMilestoneDao().clearAll()
                        database.goalMilestoneDao().upsertAll(arr.mapObjects {
                            GoalMilestoneEntity(
                                id = it.getString("id"),
                                level = it.getString("level"),
                                title = it.getString("title"),
                                periodLabel = it.getString("periodLabel"),
                                parentId = it.optStringOrNull("parentId"),
                                category = it.optString("category", "Personal"),
                                status = it.optString("status", "planned")
                            )
                        })
                    }

                    data.optJSONArray("meals")?.let { arr ->
                        database.mealDao().clearAll()
                        database.mealDao().upsertAll(arr.mapObjects {
                            MealEntryEntity(
                                id = it.getString("id"),
                                dateIso = it.getString("dateIso"),
                                time = it.getString("time"),
                                slot = it.getString("slot"),
                                description = it.getString("description"),
                                portion = it.optStringOrNull("portion"),
                                optionalCalories = it.optIntOrNull("optionalCalories"),
                                optionalProteinG = it.optIntOrNull("optionalProteinG"),
                                nutritionIsEstimate = it.optBoolean("nutritionIsEstimate", false),
                                photoUri = it.optStringOrNull("photoUri"),
                                notes = it.optStringOrNull("notes")
                            )
                        })
                    }

                    data.optJSONArray("water_logs")?.let { arr ->
                        database.waterLogDao().clearAll()
                        database.waterLogDao().upsertAll(arr.mapObjects {
                            WaterLogEntity(
                                id = it.getString("id"),
                                dateIso = it.getString("dateIso"),
                                time = it.getString("time"),
                                amountMl = it.getInt("amountMl")
                            )
                        })
                    }

                    data.optJSONArray("exercises")?.let { arr ->
                        database.exerciseDao().clearAll()
                        database.exerciseDao().upsertAll(arr.mapObjects {
                            ExerciseEntryEntity(
                                id = it.getString("id"),
                                dateIso = it.getString("dateIso"),
                                type = it.getString("type"),
                                customName = it.optStringOrNull("customName"),
                                durationMinutes = it.getInt("durationMinutes"),
                                distanceKm = it.optDoubleOrNull("distanceKm"),
                                intensity = it.optString("intensity", "moderate"),
                                notes = it.optStringOrNull("notes")
                            )
                        })
                    }

                    data.optJSONArray("physical_health")?.let { arr ->
                        database.physicalHealthDao().clearAll()
                        database.physicalHealthDao().upsertAll(arr.mapObjects {
                            PhysicalHealthRecordEntity(
                                id = it.getString("id"),
                                kind = it.getString("kind"),
                                title = it.getString("title"),
                                startDateIso = it.getString("startDateIso"),
                                endDateIso = it.optStringOrNull("endDateIso"),
                                selfReportedSeverity = it.optIntOrNull("selfReportedSeverity"),
                                weightKg = it.optDoubleOrNull("weightKg"),
                                observations = it.optStringOrNull("observations"),
                                recoveryNotes = it.optStringOrNull("recoveryNotes")
                            )
                        })
                    }

                    data.optJSONArray("wellbeing_checkins")?.let { arr ->
                        database.wellbeingDao().clearAll()
                        database.wellbeingDao().upsertAll(arr.mapObjects {
                            WellbeingCheckInEntity(
                                id = it.getString("id"),
                                dateIso = it.getString("dateIso"),
                                mood = it.getInt("mood"),
                                stress = it.getInt("stress"),
                                motivation = it.getInt("motivation"),
                                energy = it.getInt("energy"),
                                emotionalState = it.optString("emotionalState", "neutral"),
                                reflection = it.optStringOrNull("reflection")
                            )
                        })
                    }

                    data.optJSONArray("sleep_records")?.let { arr ->
                        database.sleepDao().clearAll()
                        database.sleepDao().upsertAll(arr.mapObjects {
                            SleepRecordEntity(
                                id = it.getString("id"),
                                dateIso = it.getString("dateIso"),
                                bedtime = it.getString("bedtime"),
                                wakeTime = it.getString("wakeTime"),
                                durationMinutes = it.getInt("durationMinutes"),
                                quality = it.getInt("quality"),
                                daytimeTiredness = it.getInt("daytimeTiredness"),
                                isRestDay = it.optBoolean("isRestDay", false),
                                notes = it.optStringOrNull("notes")
                            )
                        })
                    }

                    val studyDao = database.studyDao()
                    data.optJSONArray("study_courses")?.let { arr ->
                        studyDao.clearCourses()
                        arr.forEachObject {
                            studyDao.upsertCourse(
                                StudyCourseEntity(
                                    id = it.getString("id"),
                                    code = it.getString("code"),
                                    title = it.getString("title"),
                                    semester = it.optString("semester", ""),
                                    instructor = it.optStringOrNull("instructor")
                                )
                            )
                        }
                    }
                    data.optJSONArray("study_sessions")?.let { arr ->
                        studyDao.clearSessions()
                        arr.forEachObject {
                            studyDao.upsertSession(
                                StudySessionEntity(
                                    id = it.getString("id"),
                                    dateIso = it.getString("dateIso"),
                                    courseId = it.optStringOrNull("courseId"),
                                    topic = it.getString("topic"),
                                    durationMinutes = it.getInt("durationMinutes"),
                                    mode = it.optString("mode", "focus")
                                )
                            )
                        }
                    }
                    data.optJSONArray("study_notes")?.let { arr ->
                        studyDao.clearNotes()
                        arr.forEachObject {
                            studyDao.upsertNote(
                                StudyNoteEntity(
                                    id = it.getString("id"),
                                    courseId = it.optStringOrNull("courseId"),
                                    title = it.getString("title"),
                                    content = it.getString("content"),
                                    updatedAtIso = it.getString("updatedAtIso")
                                )
                            )
                        }
                    }
                    data.optJSONArray("academic_items")?.let { arr ->
                        studyDao.clearAcademicItems()
                        arr.forEachObject {
                            studyDao.upsertAcademicItem(
                                AcademicItemEntity(
                                    id = it.getString("id"),
                                    courseId = it.optStringOrNull("courseId"),
                                    kind = it.getString("kind"),
                                    title = it.getString("title"),
                                    dueDateIso = it.getString("dueDateIso"),
                                    completed = it.optBoolean("completed", false),
                                    notes = it.optStringOrNull("notes")
                                )
                            )
                        }
                    }
                    data.optJSONArray("flashcards")?.let { arr ->
                        studyDao.clearFlashcards()
                        arr.forEachObject {
                            studyDao.upsertFlashcard(
                                FlashcardEntity(
                                    id = it.getString("id"),
                                    courseId = it.optStringOrNull("courseId"),
                                    front = it.getString("front"),
                                    back = it.getString("back"),
                                    intervalDays = it.optInt("intervalDays", 1),
                                    easeFactor = it.optDouble("easeFactor", 2.3),
                                    nextReviewDateIso = it.getString("nextReviewDateIso"),
                                    reviewCount = it.optInt("reviewCount", 0)
                                )
                            )
                        }
                    }
                    data.optJSONArray("reading_items")?.let { arr ->
                        studyDao.clearReadingItems()
                        arr.forEachObject {
                            studyDao.upsertReadingItem(
                                ReadingItemEntity(
                                    id = it.getString("id"),
                                    title = it.getString("title"),
                                    author = it.optStringOrNull("author"),
                                    kind = it.optString("kind", "book"),
                                    status = it.optString("status", "to_read"),
                                    currentPage = it.optInt("currentPage", 0),
                                    totalPages = it.optInt("totalPages", 1).coerceAtLeast(1),
                                    notes = it.optStringOrNull("notes")
                                )
                            )
                        }
                    }
                    data.optJSONArray("research_stages")?.let { arr ->
                        studyDao.clearResearchStages()
                        arr.forEachObject {
                            studyDao.upsertResearchStage(
                                ResearchStageEntity(
                                    id = it.getString("id"),
                                    level = it.getString("level"),
                                    title = it.getString("title"),
                                    targetPeriod = it.optString("targetPeriod", ""),
                                    milestoneSummary = it.optString("milestoneSummary", ""),
                                    status = it.optString("status", "planned")
                                )
                            )
                        }
                    }

                    val lifeDao = database.lifeModulesDao()
                    data.optJSONArray("tutoring_students")?.let { arr ->
                        lifeDao.clearStudents()
                        arr.forEachObject {
                            lifeDao.upsertStudent(
                                TutoringStudentEntity(
                                    id = it.getString("id"),
                                    label = it.getString("label"),
                                    subject = it.getString("subject"),
                                    scheduleNote = it.optString("scheduleNote", ""),
                                    ratePerLesson = it.optDouble("ratePerLesson", 0.0),
                                    homeworkNote = it.optStringOrNull("homeworkNote"),
                                    progressNote = it.optStringOrNull("progressNote")
                                )
                            )
                        }
                    }
                    data.optJSONArray("tutoring_lessons")?.let { arr ->
                        lifeDao.clearLessons()
                        arr.forEachObject {
                            lifeDao.upsertLesson(
                                TutoringLessonEntity(
                                    id = it.getString("id"),
                                    studentId = it.getString("studentId"),
                                    dateIso = it.getString("dateIso"),
                                    attended = it.optBoolean("attended", true),
                                    paid = it.optBoolean("paid", false),
                                    amount = it.optDouble("amount", 0.0),
                                    prepNote = it.optStringOrNull("prepNote")
                                )
                            )
                        }
                    }
                    data.optJSONArray("finance_transactions")?.let { arr ->
                        lifeDao.clearTransactions()
                        arr.forEachObject {
                            lifeDao.upsertTransaction(
                                FinanceTransactionEntity(
                                    id = it.getString("id"),
                                    dateIso = it.getString("dateIso"),
                                    kind = it.getString("kind"),
                                    category = it.optString("category", "General"),
                                    description = it.getString("description"),
                                    amount = it.optDouble("amount", 0.0),
                                    source = it.optStringOrNull("source")
                                )
                            )
                        }
                    }
                    data.optJSONArray("savings_goals")?.let { arr ->
                        lifeDao.clearSavingsGoals()
                        arr.forEachObject {
                            lifeDao.upsertSavingsGoal(
                                SavingsGoalEntity(
                                    id = it.getString("id"),
                                    title = it.getString("title"),
                                    targetAmount = it.optDouble("targetAmount", 0.0),
                                    savedAmount = it.optDouble("savedAmount", 0.0)
                                )
                            )
                        }
                    }
                    data.optJSONArray("shopping_items")?.let { arr ->
                        lifeDao.clearShoppingItems()
                        arr.forEachObject {
                            lifeDao.upsertShoppingItem(
                                ShoppingItemEntity(
                                    id = it.getString("id"),
                                    label = it.getString("label"),
                                    estimatedCost = it.optDoubleOrNull("estimatedCost"),
                                    checked = it.optBoolean("checked", false)
                                )
                            )
                        }
                    }
                    data.optJSONArray("life_goals")?.let { arr ->
                        lifeDao.clearLifeGoals()
                        arr.forEachObject {
                            lifeDao.upsertLifeGoal(
                                LifeGoalEntity(
                                    id = it.getString("id"),
                                    horizon = it.getString("horizon"),
                                    category = it.optString("category", "Personal"),
                                    title = it.getString("title"),
                                    progressPct = it.optInt("progressPct", 0).coerceIn(0, 100)
                                )
                            )
                        }
                    }
                    data.optJSONArray("habits")?.let { arr ->
                        lifeDao.clearHabits()
                        arr.forEachObject {
                            lifeDao.upsertHabit(
                                HabitEntity(
                                    id = it.getString("id"),
                                    name = it.getString("name"),
                                    schedule = it.optString("schedule", "daily"),
                                    completedDatesCsv = it.optString("completedDatesCsv", "")
                                )
                            )
                        }
                    }
                    data.optJSONArray("prayer_logs")?.let { arr ->
                        lifeDao.clearPrayerLogs()
                        arr.forEachObject {
                            lifeDao.upsertPrayerLog(
                                PrayerLogEntity(
                                    id = it.getString("id"),
                                    dateIso = it.getString("dateIso"),
                                    prayerKey = it.getString("prayerKey"),
                                    scheduledTime = it.optString("scheduledTime", ""),
                                    checked = it.optBoolean("checked", false)
                                )
                            )
                        }
                    }
                    data.optJSONArray("journal_entries")?.let { arr ->
                        lifeDao.clearJournalEntries()
                        arr.forEachObject {
                            lifeDao.upsertJournalEntry(
                                JournalEntryEntity(
                                    id = it.getString("id"),
                                    dateIso = it.getString("dateIso"),
                                    kind = it.optString("kind", "daily"),
                                    moodTag = it.optStringOrNull("moodTag"),
                                    title = it.getString("title"),
                                    body = it.getString("body")
                                )
                            )
                        }
                    }
                }

                // Apply preferences after Room transaction succeeds.
                data.optJSONObject("preferences")?.let { p ->
                    p.optStringOrNull("themeMode")
                        ?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                        ?.let { preferencesRepository.setThemeMode(it) }
                    p.optStringOrNull("language")
                        ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                        ?.let { preferencesRepository.setLanguage(it) }
                    p.optStringOrNull("currency")?.let { preferencesRepository.setCurrency(it) }
                    p.optStringOrNull("weekStart")?.let { preferencesRepository.setWeekStart(it) }
                    p.optStringOrNull("timeFormat")?.let { preferencesRepository.setTimeFormat(it) }
                    if (p.has("aiRequireApproval")) {
                        preferencesRepository.setAiRequireApproval(p.optBoolean("aiRequireApproval", true))
                    }
                    // Intentionally do NOT overwrite appLockEnabled during restore so devices
                    // without screen-lock security configured are never locked out.
                    if (p.has("appLockOnBackground")) {
                        preferencesRepository.setAppLockOnBackground(p.optBoolean("appLockOnBackground", true))
                    }
                    if (p.has("appLockTimeoutSeconds")) {
                        preferencesRepository.setAppLockTimeoutSeconds(p.optInt("appLockTimeoutSeconds", 0))
                    }
                    if (p.has("dashboardShowPrayerCard")) {
                        preferencesRepository.setDashboardShowPrayerCard(p.optBoolean("dashboardShowPrayerCard", true))
                    }
                    if (p.has("dashboardShowQuickCapture")) {
                        preferencesRepository.setDashboardShowQuickCapture(p.optBoolean("dashboardShowQuickCapture", true))
                    }
                    if (p.has("dashboardCompactMode")) {
                        preferencesRepository.setDashboardCompactMode(p.optBoolean("dashboardCompactMode", false))
                    }
                    p.optStringOrNull("aiBackendBaseUrl")?.let { url ->
                        preferencesRepository.setAiBackendBaseUrl(url)
                    }
                    if (p.has("aiShareContextSummary")) {
                        preferencesRepository.setAiShareContextSummary(p.optBoolean("aiShareContextSummary", true))
                    }
                    if (p.has("aiIncludeTaskTitles")) {
                        preferencesRepository.setAiIncludeTaskTitles(p.optBoolean("aiIncludeTaskTitles", false))
                    }
                }

                archive.totalRecords
            }
        }

    suspend fun clearAllLocalData() = withContext(Dispatchers.IO) {
        database.withTransaction {
            database.dashboardSectionDao().clearAll()
            database.quickCaptureDao().clearAll()
            database.aiActionLogDao().clearAll()
            database.plannerTaskDao().clearAll()
            database.routineDao().clearAllRoutines()
            database.goalMilestoneDao().clearAll()
            database.mealDao().clearAll()
            database.waterLogDao().clearAll()
            database.exerciseDao().clearAll()
            database.physicalHealthDao().clearAll()
            database.wellbeingDao().clearAll()
            database.sleepDao().clearAll()
            database.studyDao().apply {
                clearCourses()
                clearSessions()
                clearNotes()
                clearAcademicItems()
                clearFlashcards()
                clearReadingItems()
                clearResearchStages()
            }
            database.lifeModulesDao().apply {
                clearStudents()
                clearLessons()
                clearTransactions()
                clearSavingsGoals()
                clearShoppingItems()
                clearLifeGoals()
                clearHabits()
                clearPrayerLogs()
                clearJournalEntries()
            }
        }
    }

    private fun JSONObject.putNullable(key: String, value: Any?): JSONObject {
        if (value == null) put(key, JSONObject.NULL) else put(key, value)
        return this
    }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key)

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (!has(key) || isNull(key)) null else optInt(key)

    private fun JSONObject.optDoubleOrNull(key: String): Double? =
        if (!has(key) || isNull(key)) null else optDouble(key)

    private inline fun JSONArray.forEachObject(block: (JSONObject) -> Unit) {
        for (i in 0 until length()) {
            block(getJSONObject(i))
        }
    }

    private inline fun <T> JSONArray.mapObjects(block: (JSONObject) -> T): List<T> {
        val result = ArrayList<T>(length())
        for (i in 0 until length()) {
            result.add(block(getJSONObject(i)))
        }
        return result
    }
}
