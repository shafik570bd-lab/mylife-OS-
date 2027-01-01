package com.mylifeos.app

import com.mylifeos.app.ai.AiActionExecutor
import com.mylifeos.app.ai.AiActionProposal
import com.mylifeos.app.ai.AiActionTarget
import com.mylifeos.app.ai.AiActionValidator
import com.mylifeos.app.ai.AiApprovalPolicy
import com.mylifeos.app.ai.AiAssistantProvider
import com.mylifeos.app.ai.AiHistoryTurn
import com.mylifeos.app.ai.AiIntent
import com.mylifeos.app.ai.AiMode
import com.mylifeos.app.ai.AiPolicyEngine
import com.mylifeos.app.ai.AiSource
import com.mylifeos.app.ai.CompactLifeContext
import com.mylifeos.app.ai.HybridAiCoordinator
import com.mylifeos.app.ai.LocalDataSnapshot
import com.mylifeos.app.ai.OfflineLocalAssistant
import com.mylifeos.app.ai.ProposalState
import com.mylifeos.app.ai.ProposalValidationResult
import com.mylifeos.app.data.local.AcademicItemEntity
import com.mylifeos.app.data.local.ExerciseEntryEntity
import com.mylifeos.app.data.local.FinanceTransactionEntity
import com.mylifeos.app.data.local.HabitEntity
import com.mylifeos.app.data.local.JournalEntryEntity
import com.mylifeos.app.data.local.LifeGoalEntity
import com.mylifeos.app.data.local.MealEntryEntity
import com.mylifeos.app.data.local.PlannerTaskEntity
import com.mylifeos.app.data.local.PrayerLogEntity
import com.mylifeos.app.data.local.StudyNoteEntity
import com.mylifeos.app.data.local.StudySessionEntity
import com.mylifeos.app.data.local.WaterLogEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class HybridAiTest {

    private val today = "2026-12-31"
    private val offline = OfflineLocalAssistant()

    private fun sampleSnapshot() = LocalDataSnapshot(
        todayIso = today,
        currency = "BDT",
        tasks = listOf(
            PlannerTaskEntity(id = "t1", title = "Submit Lab Report", dateIso = today, dueTime = "14:00", category = "Study", priority = "high"),
            PlannerTaskEntity(id = "t2", title = "Doctor Visit", dateIso = "2027-01-02", dueTime = "10:00", category = "Health", priority = "medium", kind = "appointment")
        ),
        academicItems = listOf(
            AcademicItemEntity(id = "a1", kind = "assignment", title = "Linear Algebra Problem Set", dueDateIso = "2027-01-03", completed = false)
        ),
        studyNotes = listOf(
            StudyNoteEntity(id = "n1", title = "Mathematics Matrices", content = "Eigenvalues and eigenvectors summary", updatedAtIso = today)
        ),
        studySessions = listOf(
            StudySessionEntity(id = "s1", dateIso = today, topic = "Calculus", durationMinutes = 50, mode = "focus")
        ),
        waterLogs = listOf(
            WaterLogEntity(id = "w1", dateIso = today, time = "09:00", amountMl = 250),
            WaterLogEntity(id = "w2", dateIso = today, time = "12:00", amountMl = 500)
        ),
        transactions = listOf(
            FinanceTransactionEntity(id = "tx1", dateIso = "2026-12-10", kind = "expense", category = "Food", description = "Lunch", amount = 300.0),
            FinanceTransactionEntity(id = "tx2", dateIso = "2026-12-01", kind = "income", category = "Tutoring", description = "Monthly fee", amount = 5000.0)
        ),
        habits = listOf(
            HabitEntity(id = "h1", name = "Read 20 pages", schedule = "daily", completedDatesCsv = today)
        ),
        goals = listOf(
            LifeGoalEntity(id = "g1", horizon = "medium", category = "Study", title = "Finish Calculus Course", progressPct = 40)
        ),
        prayerLogs = listOf(
            PrayerLogEntity(id = "${today}_fajr", dateIso = today, prayerKey = "fajr", scheduledTime = "05:00", checked = true)
        )
    )

    private class FakeActionTarget(private val failWrites: Boolean = false) : AiActionTarget {
        val savedTasks = mutableListOf<PlannerTaskEntity>()
        val savedWater = mutableListOf<WaterLogEntity>()
        val savedTx = mutableListOf<FinanceTransactionEntity>()
        val savedJournal = mutableListOf<JournalEntryEntity>()
        var updatedGoal: Pair<String, Int>? = null

        override suspend fun createTask(task: PlannerTaskEntity): String? {
            if (failWrites) throw IOException("Disk full")
            savedTasks.add(task)
            return task.id
        }

        override suspend fun saveStudyNote(note: StudyNoteEntity): String? = if (failWrites) null else note.id
        override suspend fun logStudySession(session: StudySessionEntity): String? = if (failWrites) null else session.id
        override suspend fun logMeal(meal: MealEntryEntity): String? = if (failWrites) null else meal.id

        override suspend fun logWater(water: WaterLogEntity): String? {
            if (failWrites) throw IOException("Write failed")
            savedWater.add(water)
            return water.id
        }

        override suspend fun logExercise(exercise: ExerciseEntryEntity): String? = if (failWrites) null else exercise.id

        override suspend fun addFinanceTransaction(tx: FinanceTransactionEntity): String? {
            if (failWrites) throw IOException("DB locked")
            savedTx.add(tx)
            return tx.id
        }

        override suspend fun updateGoalProgressByTitle(title: String, progressPct: Int): String? {
            if (failWrites) return null
            updatedGoal = title to progressPct
            return "g1"
        }

        override suspend fun markPrayerCheckIn(dateIso: String, prayerKey: String): String? =
            if (failWrites) null else "${dateIso}_$prayerKey"

        override suspend fun saveJournalEntry(entry: JournalEntryEntity): String? {
            if (failWrites) return null
            savedJournal.add(entry)
            return entry.id
        }
    }

    @Test
    fun offlineIntentClassification_andLocalSearchQueries() {
        val snap = sampleSnapshot()

        val tasksReply = offline.respond("Show my tasks for today.", "en", snap)
        assertEquals(AiIntent.ASSISTANT_ANSWER, tasksReply.intent)
        assertTrue(tasksReply.reply.contains("Submit Lab Report"))

        val assignReply = offline.respond("Find my unfinished assignments.", "en", snap)
        assertTrue(assignReply.reply.contains("Linear Algebra Problem Set"))

        val noteReply = offline.respond("Search my study notes about mathematics.", "en", snap)
        assertTrue(noteReply.reply.contains("Mathematics Matrices"))

        val eventReply = offline.respond("Show my upcoming events.", "en", snap)
        assertTrue(eventReply.reply.contains("Doctor Visit"))

        val studyReply = offline.respond("Summarize my study sessions this week.", "en", snap)
        assertTrue(studyReply.reply.contains("50 min"))

        val financeReply = offline.respond("Show my expenses this month.", "en", snap)
        assertTrue(financeReply.reply.contains("300"))
        assertTrue(financeReply.reply.contains("5000"))

        val waterReply = offline.respond("How much water did I record today?", "en", snap)
        assertTrue(waterReply.reply.contains("750 ml"))

        val goalReply = offline.respond("Show my active goals.", "en", snap)
        assertTrue(goalReply.reply.contains("Finish Calculus Course"))

        val navReply = offline.respond("Open the Planner.", "en", snap)
        assertEquals(AiIntent.APP_NAVIGATE, navReply.intent)
        assertEquals("planner", navReply.payload["route"])
    }

    @Test
    fun offlineAssistant_supportsBengaliAndArabic() {
        val snap = sampleSnapshot()
        val bnWater = offline.respond("২৫০ মিলি পানি লগ করো", "bn", snap)
        assertEquals(AiIntent.NUTRITION_LOG_WATER, bnWater.intent)
        assertEquals("250", bnWater.payload["amountMl"])

        val arNav = offline.respond("افتح المخطط", "ar", snap)
        assertEquals(AiIntent.APP_NAVIGATE, arNav.intent)
        assertEquals("planner", arNav.payload["route"])
    }

    @Test
    fun structuredResponseValidation_rejectsMalformedAndEnforcesPolicy() {
        val financeJson = """
            {
              "ok": true,
              "proposal": {
                "intent": "finance.addTransaction",
                "reply": "Ready",
                "proposedAction": "Record expense",
                "approvalPolicy": "low_risk",
                "payload": { "kind": "expense", "amount": 250, "description": "Groceries", "category": "Food" }
              }
            }
        """.trimIndent()
        val parsed = AiActionValidator.parseBackendResponseJson(financeJson).getOrThrow()
        assertEquals(AiIntent.FINANCE_ADD_TRANSACTION, parsed.intent)
        // Must override model's low_risk policy
        assertEquals(AiApprovalPolicy.CONFIRM, parsed.approvalPolicy)

        val badWater = AiActionProposal(
            intent = AiIntent.NUTRITION_LOG_WATER,
            reply = "Water",
            proposedAction = "Log",
            approvalPolicy = AiApprovalPolicy.LOW_RISK,
            payload = mapOf("amountMl" to "99999")
        )
        assertTrue(AiActionValidator.validate(badWater) is ProposalValidationResult.Invalid)

        val unknownIntent = AiActionProposal(
            intent = AiIntent.UNKNOWN,
            reply = "Unknown",
            proposedAction = "Unknown",
            approvalPolicy = AiApprovalPolicy.LOW_RISK,
            payload = emptyMap()
        )
        assertEquals(AiApprovalPolicy.STRONG_CONFIRM, AiPolicyEngine.enforce(unknownIntent).approvalPolicy)
        assertTrue(AiActionValidator.validate(unknownIntent) is ProposalValidationResult.Invalid)
    }

    @Test
    fun onlineFailure_fallsBackGracefullyToOfflineAndSwitchesOnRecovery() = runBlocking {
        var failRemote = true
        var networkOn = true
        val fakeTarget = FakeActionTarget()
        val fakeOnline = object : AiAssistantProvider {
            override suspend fun proposeAction(
                prompt: String,
                languageCode: String,
                context: CompactLifeContext?,
                history: List<AiHistoryTurn>
            ): Result<AiActionProposal> {
                return if (failRemote) {
                    Result.failure(IOException("Timeout"))
                } else {
                    Result.success(
                        AiActionProposal(
                            intent = AiIntent.ASSISTANT_ANSWER,
                            reply = "Remote Gemini response.",
                            proposedAction = "",
                            approvalPolicy = AiApprovalPolicy.LOW_RISK,
                            payload = emptyMap(),
                            source = AiSource.ONLINE_GEMINI
                        )
                    )
                }
            }
        }

        val coordinator = HybridAiCoordinator(
            onlineProvider = fakeOnline,
            offlineAssistant = offline,
            actionExecutor = AiActionExecutor(fakeTarget),
            isNetworkAvailable = { networkOn },
            isBackendConfigured = { true }
        )

        coordinator.submitPrompt("How much water did I record today?", "en", false, null, sampleSnapshot(), true)
        assertEquals(AiMode.OFFLINE, coordinator.mode.value)
        val fallbackMsg = coordinator.messages.value.last()
        assertEquals(AiSource.OFFLINE_LOCAL, fallbackMsg.source)
        assertNotNull(fallbackMsg.fallbackNote)
        assertTrue(fallbackMsg.text.contains("750 ml"))

        // Network returns and remote recovers
        failRemote = false
        networkOn = true
        coordinator.submitPrompt("Hello", "en", false, null, sampleSnapshot(), true)
        assertEquals(AiMode.ONLINE, coordinator.mode.value)
        assertEquals(AiSource.ONLINE_GEMINI, coordinator.messages.value.last().source)
    }

    @Test
    fun financeConfirmation_andStrongDeleteConfirmation_areEnforced() = runBlocking {
        val fakeTarget = FakeActionTarget()
        val executor = AiActionExecutor(fakeTarget)

        val finance = AiActionProposal(
            intent = AiIntent.FINANCE_ADD_TRANSACTION,
            reply = "Add expense",
            proposedAction = "Spend 120 BDT",
            approvalPolicy = AiApprovalPolicy.LOW_RISK,
            payload = mapOf("kind" to "expense", "amount" to "120", "description" to "Tea", "category" to "Food")
        )
        val blockedUnconfirmed = executor.execute(finance, today, confirmedByUser = false)
        assertFalse(blockedUnconfirmed.success)
        assertTrue(fakeTarget.savedTx.isEmpty())

        val allowedConfirmed = executor.execute(finance, today, confirmedByUser = true)
        assertTrue(allowedConfirmed.success)
        assertEquals(1, fakeTarget.savedTx.size)

        val deleteProp = AiActionProposal(
            intent = AiIntent.DATA_DELETE_RECORDS,
            reply = "Delete",
            proposedAction = "Delete all tasks",
            approvalPolicy = AiApprovalPolicy.LOW_RISK,
            payload = mapOf("target" to "tasks")
        )
        val delNoAck = executor.execute(deleteProp, today, confirmedByUser = true, typedDeleteConfirmation = "")
        assertFalse(delNoAck.success)
        val delWithAck = executor.execute(deleteProp, today, confirmedByUser = true, typedDeleteConfirmation = "DELETE")
        assertFalse(delWithAck.success)
    }

    @Test
    fun repositoryExecution_andFailedDatabaseOperationHandling() = runBlocking {
        val okTarget = FakeActionTarget(failWrites = false)
        val okExec = AiActionExecutor(okTarget)

        val waterProp = AiActionProposal(
            intent = AiIntent.NUTRITION_LOG_WATER,
            reply = "Log water",
            proposedAction = "Log 300 ml",
            approvalPolicy = AiApprovalPolicy.LOW_RISK,
            payload = mapOf("amountMl" to "300")
        )
        val waterRes = okExec.execute(waterProp, today, confirmedByUser = true)
        assertTrue(waterRes.success)
        assertNotNull(waterRes.verifiedRecordId)
        assertEquals(1, okTarget.savedWater.size)

        val failTarget = FakeActionTarget(failWrites = true)
        val failExec = AiActionExecutor(failTarget)
        val failRes = failExec.execute(waterProp, today, confirmedByUser = true)
        assertFalse(failRes.success)
        assertTrue(failRes.message.contains("Database operation failed"))

        val fakeCoordinator = HybridAiCoordinator(
            onlineProvider = object : AiAssistantProvider {
                override suspend fun proposeAction(p: String, l: String, c: CompactLifeContext?, h: List<AiHistoryTurn>) =
                    Result.failure<AiActionProposal>(IOException("offline"))
            },
            offlineAssistant = offline,
            actionExecutor = failExec,
            isNetworkAvailable = { false },
            isBackendConfigured = { false }
        )
        fakeCoordinator.submitPrompt("Log 250 ml water", "en", false, null, sampleSnapshot(), globalRequireApproval = false)
        assertEquals(ProposalState.FAILED, fakeCoordinator.messages.value.last().proposalState)
    }
}
