package com.mylifeos.app.ai

import com.mylifeos.app.data.local.AcademicItemEntity
import com.mylifeos.app.data.local.FinanceTransactionEntity
import com.mylifeos.app.data.local.HabitEntity
import com.mylifeos.app.data.local.LifeGoalEntity
import com.mylifeos.app.data.local.PlannerTaskEntity
import com.mylifeos.app.data.local.PrayerLogEntity
import com.mylifeos.app.data.local.ReadingItemEntity
import com.mylifeos.app.data.local.StudyNoteEntity
import com.mylifeos.app.data.local.StudySessionEntity
import com.mylifeos.app.data.local.WaterLogEntity

/**
 * Provider-independent contracts for MyLife OS Hybrid Online/Offline AI.
 *
 * Security & privacy design:
 * - Zero API keys exist in the Android client; Online AI calls the configured HTTPS Express proxy.
 * - Only privacy-minimized context counts (and optionally upcoming task titles if the user opts in)
 *   are sent remotely — never full journal bodies, private student notes, or health details.
 * - Every mutating proposal passes through AiPolicyEngine & AiActionValidator before touching Room.
 */

enum class AiApprovalPolicy(val wireName: String) {
    LOW_RISK("low_risk"),
    CONFIRM("confirm"),
    STRONG_CONFIRM("strong_confirm");

    companion object {
        fun fromWireName(raw: String?): AiApprovalPolicy =
            entries.firstOrNull { it.wireName == raw?.trim()?.lowercase() } ?: CONFIRM
    }
}

enum class AiMode {
    ONLINE,
    OFFLINE,
    CHECKING
}

enum class AiSource(val label: String) {
    ONLINE_GEMINI("Online Gemini"),
    OFFLINE_LOCAL("Offline Local"),
    SYSTEM("System")
}

enum class AiIntent(val wireName: String, val defaultPolicy: AiApprovalPolicy) {
    PLANNER_ADD_TASK("planner.addTask", AiApprovalPolicy.LOW_RISK),
    PLANNER_ADD_REMINDER("planner.addReminder", AiApprovalPolicy.LOW_RISK),
    STUDY_LOG_SESSION("study.logSession", AiApprovalPolicy.LOW_RISK),
    STUDY_SAVE_NOTE("study.saveNote", AiApprovalPolicy.LOW_RISK),
    NUTRITION_LOG_MEAL("nutrition.logMeal", AiApprovalPolicy.LOW_RISK),
    NUTRITION_LOG_WATER("nutrition.logWater", AiApprovalPolicy.LOW_RISK),
    EXERCISE_LOG_SESSION("exercise.logSession", AiApprovalPolicy.LOW_RISK),
    FINANCE_ADD_TRANSACTION("finance.addTransaction", AiApprovalPolicy.CONFIRM),
    GOAL_UPDATE_PROGRESS("goal.updateProgress", AiApprovalPolicy.CONFIRM),
    PRAYER_MARK_CHECK_IN("prayer.markCheckIn", AiApprovalPolicy.CONFIRM),
    JOURNAL_ADD_ENTRY("journal.addEntry", AiApprovalPolicy.CONFIRM),
    APP_NAVIGATE("app.navigate", AiApprovalPolicy.LOW_RISK),
    DATA_DELETE_RECORDS("data.deleteRecords", AiApprovalPolicy.STRONG_CONFIRM),
    ASSISTANT_ANSWER("assistant.answer", AiApprovalPolicy.LOW_RISK),
    UNKNOWN("unknown", AiApprovalPolicy.STRONG_CONFIRM);

    val isMutating: Boolean
        get() = this != ASSISTANT_ANSWER && this != APP_NAVIGATE && this != UNKNOWN

    companion object {
        fun fromWireName(raw: String?): AiIntent {
            val clean = raw?.trim() ?: return UNKNOWN
            return entries.firstOrNull { it.wireName == clean } ?: UNKNOWN
        }
    }
}

data class CompactLifeContext(
    val todayIso: String,
    val currency: String,
    val openTasksCount: Int,
    val completedTasksToday: Int,
    val studyMinutesToday: Int,
    val mealsToday: Int,
    val waterMlToday: Int,
    val prayersCheckedToday: Int,
    val monthIncome: Double,
    val monthExpense: Double,
    val recentSleepMinutes: Int?,
    val upcomingTaskTitles: List<String> = emptyList()
)

data class AiHistoryTurn(
    val role: String,
    val text: String
)

data class AiActionProposal(
    val intent: AiIntent,
    val reply: String,
    val proposedAction: String,
    val approvalPolicy: AiApprovalPolicy,
    val payload: Map<String, String>,
    val source: AiSource = AiSource.ONLINE_GEMINI
) {
    fun enforced(): AiActionProposal = AiPolicyEngine.enforce(this)
}

data class AiConversationMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val source: AiSource,
    val timestampEpochMs: Long = System.currentTimeMillis(),
    val proposal: AiActionProposal? = null,
    val proposalState: ProposalState = ProposalState.NONE,
    val executionMessage: String? = null,
    val fallbackNote: String? = null
)

enum class ProposalState {
    NONE,
    PENDING_APPROVAL,
    EXECUTED,
    CANCELLED,
    REJECTED,
    FAILED
}

data class AiExecutionResult(
    val success: Boolean,
    val message: String,
    val navigateRoute: String? = null,
    val verifiedRecordId: String? = null
)

data class BackendHealthStatus(
    val reachable: Boolean,
    val aiConfigured: Boolean,
    val authRequired: Boolean = false,
    val model: String? = null,
    val detail: String = ""
)

data class LocalDataSnapshot(
    val todayIso: String,
    val currency: String,
    val tasks: List<PlannerTaskEntity> = emptyList(),
    val academicItems: List<AcademicItemEntity> = emptyList(),
    val studyNotes: List<StudyNoteEntity> = emptyList(),
    val studySessions: List<StudySessionEntity> = emptyList(),
    val readingItems: List<ReadingItemEntity> = emptyList(),
    val waterLogs: List<WaterLogEntity> = emptyList(),
    val transactions: List<FinanceTransactionEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val goals: List<LifeGoalEntity> = emptyList(),
    val prayerLogs: List<PrayerLogEntity> = emptyList()
)

interface AiAssistantProvider {
    suspend fun proposeAction(
        prompt: String,
        languageCode: String,
        context: CompactLifeContext?,
        history: List<AiHistoryTurn> = emptyList()
    ): Result<AiActionProposal>
}
