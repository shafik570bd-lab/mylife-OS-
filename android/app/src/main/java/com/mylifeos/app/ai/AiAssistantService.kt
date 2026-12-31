package com.mylifeos.app.ai

/**
 * Phase 7 — Provider-Independent AI Service Contract
 *
 * Security & privacy design:
 * - No API keys are hardcoded in the Android client; configure a backend proxy endpoint
 *   or inject a provider implementation at runtime via BuildConfig / encrypted storage.
 * - Only compact daily summaries (never full journal bodies or student notes) are sent.
 * - Every mutating action passes through ApprovalPolicy before touching Room DAOs.
 */

enum class AiApprovalPolicy {
    LOW_RISK,
    CONFIRM,
    STRONG_CONFIRM
}

enum class AiIntent(val wireName: String, val defaultPolicy: AiApprovalPolicy) {
    PLANNER_ADD_TASK("planner.addTask", AiApprovalPolicy.CONFIRM),
    STUDY_LOG_SESSION("study.logSession", AiApprovalPolicy.LOW_RISK),
    NUTRITION_LOG_MEAL("nutrition.logMeal", AiApprovalPolicy.LOW_RISK),
    NUTRITION_LOG_WATER("nutrition.logWater", AiApprovalPolicy.LOW_RISK),
    EXERCISE_LOG_SESSION("exercise.logSession", AiApprovalPolicy.LOW_RISK),
    FINANCE_ADD_TRANSACTION("finance.addTransaction", AiApprovalPolicy.CONFIRM),
    PRAYER_MARK_CHECK_IN("prayer.markCheckIn", AiApprovalPolicy.LOW_RISK),
    JOURNAL_ADD_ENTRY("journal.addEntry", AiApprovalPolicy.CONFIRM),
    DATA_DELETE_RECORDS("data.deleteRecords", AiApprovalPolicy.STRONG_CONFIRM),
    ASSISTANT_ANSWER("assistant.answer", AiApprovalPolicy.LOW_RISK);

    companion object {
        fun fromWireName(raw: String): AiIntent =
            entries.firstOrNull { it.wireName == raw } ?: ASSISTANT_ANSWER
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
    val recentSleepMinutes: Int?
)

data class AiActionProposal(
    val intent: AiIntent,
    val reply: String,
    val proposedAction: String,
    val approvalPolicy: AiApprovalPolicy,
    val payload: Map<String, String>
) {
    /**
     * Enforces server/client policy invariants regardless of what a model returned.
     */
    fun enforced(): AiActionProposal = when (intent) {
        AiIntent.DATA_DELETE_RECORDS -> copy(approvalPolicy = AiApprovalPolicy.STRONG_CONFIRM)
        AiIntent.FINANCE_ADD_TRANSACTION -> if (approvalPolicy == AiApprovalPolicy.LOW_RISK) {
            copy(approvalPolicy = AiApprovalPolicy.CONFIRM)
        } else this
        else -> this
    }
}

interface AiAssistantProvider {
    suspend fun proposeAction(
        prompt: String,
        languageCode: String,
        context: CompactLifeContext
    ): Result<AiActionProposal>
}
