package com.mylifeos.app.ai

import com.mylifeos.app.data.local.ExerciseEntryEntity
import com.mylifeos.app.data.local.FinanceTransactionEntity
import com.mylifeos.app.data.local.JournalEntryEntity
import com.mylifeos.app.data.local.LifeGoalEntity
import com.mylifeos.app.data.local.MealEntryEntity
import com.mylifeos.app.data.local.PlannerTaskEntity
import com.mylifeos.app.data.local.PrayerLogEntity
import com.mylifeos.app.data.local.StudyNoteEntity
import com.mylifeos.app.data.local.StudySessionEntity
import com.mylifeos.app.data.local.WaterLogEntity
import com.mylifeos.app.data.repository.HealthRepository
import com.mylifeos.app.data.repository.LifeModulesRepository
import com.mylifeos.app.data.repository.PlannerRepository
import com.mylifeos.app.data.repository.StudyRepository
import com.mylifeos.app.planner.PlannerAlarmScheduler
import kotlinx.coroutines.flow.first
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Abstract target for executing validated AI actions so business logic and policy checks
 * can be unit-tested cleanly on the JVM without requiring Android Context or Room.
 */
interface AiActionTarget {
    suspend fun createTask(task: PlannerTaskEntity): String?
    suspend fun scheduleReminderIfNeeded(task: PlannerTaskEntity) {}
    suspend fun saveStudyNote(note: StudyNoteEntity): String?
    suspend fun logStudySession(session: StudySessionEntity): String?
    suspend fun logMeal(meal: MealEntryEntity): String?
    suspend fun logWater(water: WaterLogEntity): String?
    suspend fun logExercise(exercise: ExerciseEntryEntity): String?
    suspend fun addFinanceTransaction(tx: FinanceTransactionEntity): String?
    suspend fun updateGoalProgressByTitle(title: String, progressPct: Int): String?
    suspend fun markPrayerCheckIn(dateIso: String, prayerKey: String): String?
    suspend fun saveJournalEntry(entry: JournalEntryEntity): String?
}

class RepositoryAiActionTarget(
    private val plannerRepository: PlannerRepository,
    private val studyRepository: StudyRepository,
    private val healthRepository: HealthRepository,
    private val lifeModulesRepository: LifeModulesRepository,
    private val alarmScheduler: PlannerAlarmScheduler
) : AiActionTarget {

    override suspend fun createTask(task: PlannerTaskEntity): String? {
        plannerRepository.upsertTask(task)
        return plannerRepository.getTaskById(task.id)?.id
    }

    override suspend fun scheduleReminderIfNeeded(task: PlannerTaskEntity) {
        if (!task.done && (task.kind == "reminder" || task.exactAlarmRequested) && !task.dueTime.isNullOrBlank()) {
            alarmScheduler.scheduleReminder(task)
        }
    }

    override suspend fun saveStudyNote(note: StudyNoteEntity): String? {
        studyRepository.upsertNote(note)
        return studyRepository.observeNotes().first().firstOrNull { it.id == note.id }?.id
    }

    override suspend fun logStudySession(session: StudySessionEntity): String? {
        studyRepository.upsertSession(session)
        return studyRepository.observeSessions().first().firstOrNull { it.id == session.id }?.id
    }

    override suspend fun logMeal(meal: MealEntryEntity): String? {
        healthRepository.upsertMeal(meal)
        return healthRepository.observeMeals().first().firstOrNull { it.id == meal.id }?.id
    }

    override suspend fun logWater(water: WaterLogEntity): String? {
        healthRepository.upsertWater(water)
        return healthRepository.observeWaterForDate(water.dateIso).first().firstOrNull { it.id == water.id }?.id
    }

    override suspend fun logExercise(exercise: ExerciseEntryEntity): String? {
        healthRepository.upsertExercise(exercise)
        return healthRepository.observeExercises().first().firstOrNull { it.id == exercise.id }?.id
    }

    override suspend fun addFinanceTransaction(tx: FinanceTransactionEntity): String? {
        lifeModulesRepository.upsertTransaction(tx)
        return lifeModulesRepository.observeTransactions().first().firstOrNull { it.id == tx.id }?.id
    }

    override suspend fun updateGoalProgressByTitle(title: String, progressPct: Int): String? {
        val existing = lifeModulesRepository.observeLifeGoals().first()
            .firstOrNull { it.title.equals(title, ignoreCase = true) || it.title.lowercase().contains(title.lowercase()) }
        return if (existing != null) {
            lifeModulesRepository.updateLifeGoalProgress(existing.id, progressPct.coerceIn(0, 100))
            existing.id
        } else {
            val newGoal = LifeGoalEntity(
                id = "goal_${UUID.randomUUID()}",
                horizon = "medium",
                category = "Personal",
                title = title.trim(),
                progressPct = progressPct.coerceIn(0, 100)
            )
            lifeModulesRepository.upsertLifeGoal(newGoal)
            newGoal.id
        }
    }

    override suspend fun markPrayerCheckIn(dateIso: String, prayerKey: String): String? {
        val defaultTime = when (prayerKey) {
            "fajr" -> "05:00"
            "dhuhr" -> "12:15"
            "asr" -> "15:45"
            "maghrib" -> "18:05"
            else -> "19:30"
        }
        val id = "${dateIso}_$prayerKey"
        lifeModulesRepository.upsertPrayerLog(
            PrayerLogEntity(
                id = id,
                dateIso = dateIso,
                prayerKey = prayerKey,
                scheduledTime = defaultTime,
                checked = true
            )
        )
        return lifeModulesRepository.observePrayerLogsForDate(dateIso).first().firstOrNull { it.id == id }?.id
    }

    override suspend fun saveJournalEntry(entry: JournalEntryEntity): String? {
        lifeModulesRepository.upsertJournalEntry(entry)
        return lifeModulesRepository.observeJournalEntries().first().firstOrNull { it.id == entry.id }?.id
    }
}

/**
 * Validates and executes approved AI proposals against the real application repositories.
 * Verifies persistence after writing and never executes deletions silently.
 */
class AiActionExecutor(private val target: AiActionTarget) {

    private fun nowTime(): String = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
    private fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID()}"

    suspend fun execute(
        proposal: AiActionProposal,
        todayIso: String,
        confirmedByUser: Boolean,
        typedDeleteConfirmation: String = ""
    ): AiExecutionResult {
        val validation = AiActionValidator.validate(proposal)
        val valid = when (validation) {
            is ProposalValidationResult.Invalid -> return AiExecutionResult(
                success = false,
                message = "Action rejected: ${validation.reason}"
            )
            is ProposalValidationResult.Valid -> validation.proposal
        }

        val p = valid.payload

        // Hard application-side policy gate
        if (valid.intent == AiIntent.DATA_DELETE_RECORDS) {
            if (typedDeleteConfirmation.trim() != "DELETE") {
                return AiExecutionResult(
                    success = false,
                    message = "Strong confirmation required. Type DELETE to acknowledge, and perform record deletion manually inside the relevant module."
                )
            }
            return AiExecutionResult(
                success = false,
                message = "For safety, bulk record deletion via AI is disabled. Please remove specific records directly inside the module (or use Settings → Danger Zone for full reset)."
            )
        }

        if (valid.intent.isMutating && valid.approvalPolicy != AiApprovalPolicy.LOW_RISK && !confirmedByUser) {
            return AiExecutionResult(
                success = false,
                message = "Explicit user confirmation is required before executing this action."
            )
        }

        return try {
            when (valid.intent) {
                AiIntent.UNKNOWN -> AiExecutionResult(false, "Unsupported intent.")
                AiIntent.ASSISTANT_ANSWER -> AiExecutionResult(true, valid.reply)
                AiIntent.APP_NAVIGATE -> {
                    val route = p["route"] ?: return AiExecutionResult(false, "Missing navigation route.")
                    AiExecutionResult(true, "Opening ${route.replaceFirstChar { it.uppercase() }}.", navigateRoute = route)
                }

                AiIntent.PLANNER_ADD_TASK -> {
                    val task = PlannerTaskEntity(
                        id = newId("task"),
                        title = p["title"].orEmpty(),
                        dateIso = p["date"].orEmpty().ifBlank { todayIso },
                        dueTime = p["dueTime"]?.takeIf { it.isNotBlank() },
                        category = p["category"].orEmpty().ifBlank { "Personal" },
                        priority = p["priority"].orEmpty().ifBlank { "medium" },
                        kind = p["kind"].orEmpty().ifBlank { "task" },
                        exactAlarmRequested = false
                    )
                    val verified = target.createTask(task)
                        ?: return AiExecutionResult(false, "Task could not be verified in the database.")
                    AiExecutionResult(true, "Saved task \"${task.title}\" (${task.dateIso}).", verifiedRecordId = verified)
                }

                AiIntent.PLANNER_ADD_REMINDER -> {
                    val task = PlannerTaskEntity(
                        id = newId("task"),
                        title = p["title"].orEmpty(),
                        dateIso = p["date"].orEmpty().ifBlank { todayIso },
                        dueTime = p["dueTime"],
                        category = p["category"].orEmpty().ifBlank { "Personal" },
                        priority = p["priority"].orEmpty().ifBlank { "medium" },
                        kind = "reminder",
                        exactAlarmRequested = true
                    )
                    val verified = target.createTask(task)
                        ?: return AiExecutionResult(false, "Reminder could not be verified in the database.")
                    target.scheduleReminderIfNeeded(task)
                    AiExecutionResult(
                        true,
                        "Saved reminder \"${task.title}\" for ${task.dateIso} at ${task.dueTime}.",
                        verifiedRecordId = verified
                    )
                }

                AiIntent.STUDY_SAVE_NOTE -> {
                    val note = StudyNoteEntity(
                        id = newId("note"),
                        title = p["title"].orEmpty().ifBlank { "Study Note" },
                        content = p["content"].orEmpty(),
                        updatedAtIso = todayIso
                    )
                    val verified = target.saveStudyNote(note)
                        ?: return AiExecutionResult(false, "Study note could not be verified in the database.")
                    AiExecutionResult(true, "Saved study note \"${note.title}\".", verifiedRecordId = verified)
                }

                AiIntent.STUDY_LOG_SESSION -> {
                    val mins = p["durationMinutes"]?.toIntOrNull()
                        ?: return AiExecutionResult(false, "Invalid study duration.")
                    val session = StudySessionEntity(
                        id = newId("ss"),
                        dateIso = todayIso,
                        topic = p["topic"].orEmpty(),
                        durationMinutes = mins,
                        mode = p["mode"].orEmpty().ifBlank { "focus" }
                    )
                    val verified = target.logStudySession(session)
                        ?: return AiExecutionResult(false, "Study session could not be verified in the database.")
                    AiExecutionResult(true, "Logged study session: ${session.topic} (${session.durationMinutes} min).", verifiedRecordId = verified)
                }

                AiIntent.NUTRITION_LOG_MEAL -> {
                    val meal = MealEntryEntity(
                        id = newId("meal"),
                        dateIso = todayIso,
                        time = nowTime(),
                        slot = p["slot"].orEmpty().ifBlank { "snack" },
                        description = p["description"].orEmpty()
                    )
                    val verified = target.logMeal(meal)
                        ?: return AiExecutionResult(false, "Meal could not be verified in the database.")
                    AiExecutionResult(true, "Logged ${meal.slot}: ${meal.description}.", verifiedRecordId = verified)
                }

                AiIntent.NUTRITION_LOG_WATER -> {
                    val ml = p["amountMl"]?.toIntOrNull()
                        ?: return AiExecutionResult(false, "Invalid water amount.")
                    val water = WaterLogEntity(
                        id = newId("water"),
                        dateIso = todayIso,
                        time = nowTime(),
                        amountMl = ml
                    )
                    val verified = target.logWater(water)
                        ?: return AiExecutionResult(false, "Water entry could not be verified in the database.")
                    AiExecutionResult(true, "Logged $ml ml of water.", verifiedRecordId = verified)
                }

                AiIntent.EXERCISE_LOG_SESSION -> {
                    val mins = p["durationMinutes"]?.toIntOrNull()
                        ?: return AiExecutionResult(false, "Invalid exercise duration.")
                    val ex = ExerciseEntryEntity(
                        id = newId("ex"),
                        dateIso = todayIso,
                        type = p["type"].orEmpty().ifBlank { "custom" },
                        durationMinutes = mins,
                        intensity = p["intensity"].orEmpty().ifBlank { "moderate" }
                    )
                    val verified = target.logExercise(ex)
                        ?: return AiExecutionResult(false, "Exercise entry could not be verified in the database.")
                    AiExecutionResult(true, "Logged exercise: ${ex.type} (${ex.durationMinutes} min).", verifiedRecordId = verified)
                }

                AiIntent.FINANCE_ADD_TRANSACTION -> {
                    val amount = p["amount"]?.toDoubleOrNull()
                        ?: return AiExecutionResult(false, "Invalid transaction amount.")
                    val tx = FinanceTransactionEntity(
                        id = newId("tx"),
                        dateIso = todayIso,
                        kind = p["kind"].orEmpty(),
                        category = p["category"].orEmpty().ifBlank { "General" },
                        description = p["description"].orEmpty(),
                        amount = amount,
                        source = "ai_approved"
                    )
                    val verified = target.addFinanceTransaction(tx)
                        ?: return AiExecutionResult(false, "Transaction could not be verified in the database.")
                    AiExecutionResult(true, "Recorded ${tx.kind}: ${tx.amount} (${tx.description}).", verifiedRecordId = verified)
                }

                AiIntent.GOAL_UPDATE_PROGRESS -> {
                    val title = p["title"].orEmpty()
                    val pct = p["progressPct"]?.toIntOrNull()
                        ?: return AiExecutionResult(false, "Invalid goal progress.")
                    val verified = target.updateGoalProgressByTitle(title, pct)
                        ?: return AiExecutionResult(false, "Goal update could not be verified.")
                    AiExecutionResult(true, "Updated goal \"$title\" to $pct%.", verifiedRecordId = verified)
                }

                AiIntent.PRAYER_MARK_CHECK_IN -> {
                    val prayerKey = p["prayerKey"].orEmpty()
                    val verified = target.markPrayerCheckIn(todayIso, prayerKey)
                        ?: return AiExecutionResult(false, "Prayer check-in could not be verified.")
                    AiExecutionResult(true, "Recorded private check-in for ${prayerKey.replaceFirstChar { it.uppercase() }}.", verifiedRecordId = verified)
                }

                AiIntent.JOURNAL_ADD_ENTRY -> {
                    val entry = JournalEntryEntity(
                        id = newId("jrn"),
                        dateIso = todayIso,
                        kind = p["kind"].orEmpty().ifBlank { "daily" },
                        title = p["title"].orEmpty().ifBlank { "Reflection" },
                        body = p["body"].orEmpty()
                    )
                    val verified = target.saveJournalEntry(entry)
                        ?: return AiExecutionResult(false, "Journal entry could not be verified in the database.")
                    AiExecutionResult(true, "Saved private journal entry \"${entry.title}\".", verifiedRecordId = verified)
                }

                AiIntent.DATA_DELETE_RECORDS -> AiExecutionResult(false, "Deletion blocked for safety.")
            }
        } catch (err: Exception) {
            AiExecutionResult(
                success = false,
                message = "Database operation failed: ${err.message ?: "unexpected error"}"
            )
        }
    }
}
