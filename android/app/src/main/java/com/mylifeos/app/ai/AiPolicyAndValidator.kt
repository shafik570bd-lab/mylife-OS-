package com.mylifeos.app.ai

import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

sealed class ProposalValidationResult {
    data class Valid(val proposal: AiActionProposal) : ProposalValidationResult()
    data class Invalid(val reason: String) : ProposalValidationResult()
}

/**
 * Enforces mandatory application-side approval rules regardless of what a remote model
 * or local parser requests.
 */
object AiPolicyEngine {

    fun enforce(proposal: AiActionProposal): AiActionProposal {
        val enforcedPolicy = when (proposal.intent) {
            AiIntent.DATA_DELETE_RECORDS,
            AiIntent.UNKNOWN -> AiApprovalPolicy.STRONG_CONFIRM

            AiIntent.FINANCE_ADD_TRANSACTION,
            AiIntent.JOURNAL_ADD_ENTRY,
            AiIntent.PRAYER_MARK_CHECK_IN,
            AiIntent.GOAL_UPDATE_PROGRESS -> AiApprovalPolicy.CONFIRM

            else -> proposal.approvalPolicy
        }
        return proposal.copy(approvalPolicy = enforcedPolicy)
    }

    fun requiresConfirmation(proposal: AiActionProposal, globalRequireApproval: Boolean): Boolean {
        val enforced = enforce(proposal)
        if (!enforced.intent.isMutating) return false
        return if (enforced.approvalPolicy == AiApprovalPolicy.LOW_RISK) {
            globalRequireApproval
        } else {
            true
        }
    }

    fun requiresTypedDeleteConfirmation(proposal: AiActionProposal): Boolean =
        enforce(proposal).approvalPolicy == AiApprovalPolicy.STRONG_CONFIRM
}

/**
 * Validates structured AI proposals and parses untrusted JSON returned by the Express backend.
 */
object AiActionValidator {

    val ALLOWED_PRAYER_KEYS = setOf("fajr", "dhuhr", "asr", "maghrib", "isha")
    val ALLOWED_NAV_ROUTES = setOf("home", "planner", "study", "life", "analytics", "settings")
    val ALLOWED_MEAL_SLOTS = setOf("breakfast", "lunch", "dinner", "snack")
    val ALLOWED_STUDY_MODES = setOf("focus", "pomodoro", "revision")
    val ALLOWED_EXERCISE_TYPES = setOf(
        "walking", "running", "gym", "home_workout", "stretching", "cycling", "sports", "custom"
    )
    val ALLOWED_INTENSITIES = setOf("light", "moderate", "vigorous")
    val ALLOWED_FINANCE_KINDS = setOf("income", "expense")
    val ALLOWED_PRIORITIES = setOf("high", "medium", "low")
    val ALLOWED_JOURNAL_KINDS = setOf("daily", "gratitude", "weekly", "monthly", "note")

    fun parseBackendResponseJson(rawJson: String): Result<AiActionProposal> = runCatching {
        val root = JSONObject(rawJson)
        val ok = root.optBoolean("ok", true)
        if (!ok) {
            error(root.optString("error", "Backend returned an unsuccessful response."))
        }
        val proposalObj = root.optJSONObject("proposal")
            ?: error("Missing 'proposal' object in backend response.")

        val rawIntent = proposalObj.optString("intent", "")
        val intent = AiIntent.fromWireName(rawIntent)
        val policy = AiApprovalPolicy.fromWireName(proposalObj.optString("approvalPolicy", "confirm"))
        val reply = proposalObj.optString("reply", "").trim().take(1200)
        val proposedAction = proposalObj.optString("proposedAction", "").trim().take(400)

        val payloadMap = mutableMapOf<String, String>()
        val payloadObj = proposalObj.optJSONObject("payload")
        if (payloadObj != null) {
            val keys = payloadObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = payloadObj.opt(k)
                if (v != null && v != JSONObject.NULL) {
                    payloadMap[k] = v.toString().trim().take(500)
                }
            }
        }

        val enforced = AiPolicyEngine.enforce(
            AiActionProposal(
                intent = intent,
                reply = reply.ifBlank { "Response received." },
                proposedAction = proposedAction.ifBlank { "Review before applying." },
                approvalPolicy = policy,
                payload = payloadMap,
                source = AiSource.ONLINE_GEMINI
            )
        )
        enforced
    }

    fun validate(proposal: AiActionProposal): ProposalValidationResult {
        val enforced = AiPolicyEngine.enforce(proposal)
        val p = enforced.payload

        return when (enforced.intent) {
            AiIntent.UNKNOWN -> ProposalValidationResult.Invalid(
                "Unsupported or unrecognized action intent."
            )

            AiIntent.ASSISTANT_ANSWER -> ProposalValidationResult.Valid(enforced)

            AiIntent.DATA_DELETE_RECORDS -> {
                val target = p["target"].orEmpty().trim()
                if (target.isBlank()) {
                    ProposalValidationResult.Invalid("Deletion target is missing.")
                } else {
                    ProposalValidationResult.Valid(enforced)
                }
            }

            AiIntent.APP_NAVIGATE -> {
                val route = p["route"].orEmpty().trim().lowercase()
                if (route !in ALLOWED_NAV_ROUTES) {
                    ProposalValidationResult.Invalid("Unsupported destination route: '$route'.")
                } else {
                    ProposalValidationResult.Valid(enforced.copy(payload = p + ("route" to route)))
                }
            }

            AiIntent.PLANNER_ADD_TASK -> {
                val title = p["title"].orEmpty().trim()
                if (title.isBlank()) {
                    return ProposalValidationResult.Invalid("Task title is required.")
                }
                val date = p["date"].orEmpty().trim()
                if (date.isNotBlank() && runCatching { LocalDate.parse(date) }.isFailure) {
                    return ProposalValidationResult.Invalid("Task date must be YYYY-MM-DD.")
                }
                val dueTime = p["dueTime"].orEmpty().trim()
                if (dueTime.isNotBlank() && !isValidTime(dueTime)) {
                    return ProposalValidationResult.Invalid("Task time must be HH:mm.")
                }
                val rawPriority = p["priority"].orEmpty().trim().lowercase().let {
                    if (it == "calm") "low" else it
                }
                val safePriority = if (rawPriority in ALLOWED_PRIORITIES) rawPriority else "medium"
                ProposalValidationResult.Valid(
                    enforced.copy(payload = p + ("title" to title) + ("priority" to safePriority))
                )
            }

            AiIntent.PLANNER_ADD_REMINDER -> {
                val title = p["title"].orEmpty().trim()
                val dueTime = p["dueTime"].orEmpty().trim()
                if (title.isBlank()) {
                    return ProposalValidationResult.Invalid("Reminder title is required.")
                }
                if (dueTime.isBlank() || !isValidTime(dueTime)) {
                    return ProposalValidationResult.Invalid("Reminder time must be HH:mm.")
                }
                val date = p["date"].orEmpty().trim()
                if (date.isNotBlank() && runCatching { LocalDate.parse(date) }.isFailure) {
                    return ProposalValidationResult.Invalid("Reminder date must be YYYY-MM-DD.")
                }
                ProposalValidationResult.Valid(enforced.copy(payload = p + ("title" to title) + ("dueTime" to dueTime)))
            }

            AiIntent.STUDY_LOG_SESSION -> {
                val topic = p["topic"].orEmpty().trim()
                val mins = p["durationMinutes"]?.toIntOrNull()
                if (topic.isBlank()) {
                    return ProposalValidationResult.Invalid("Study topic is required.")
                }
                if (mins == null || mins !in 1..600) {
                    return ProposalValidationResult.Invalid("Study duration must be between 1 and 600 minutes.")
                }
                val mode = p["mode"].orEmpty().trim().lowercase().let {
                    if (it in ALLOWED_STUDY_MODES) it else "focus"
                }
                ProposalValidationResult.Valid(
                    enforced.copy(payload = p + ("topic" to topic) + ("durationMinutes" to mins.toString()) + ("mode" to mode))
                )
            }

            AiIntent.STUDY_SAVE_NOTE -> {
                val title = p["title"].orEmpty().trim()
                val content = p["content"].orEmpty().trim()
                if (title.isBlank() && content.isBlank()) {
                    ProposalValidationResult.Invalid("Study note title or content is required.")
                } else {
                    ProposalValidationResult.Valid(enforced)
                }
            }

            AiIntent.NUTRITION_LOG_MEAL -> {
                val desc = p["description"].orEmpty().trim()
                if (desc.isBlank()) {
                    return ProposalValidationResult.Invalid("Meal description is required.")
                }
                val slot = p["slot"].orEmpty().trim().lowercase().let {
                    if (it in ALLOWED_MEAL_SLOTS) it else "snack"
                }
                ProposalValidationResult.Valid(enforced.copy(payload = p + ("description" to desc) + ("slot" to slot)))
            }

            AiIntent.NUTRITION_LOG_WATER -> {
                val ml = p["amountMl"]?.toIntOrNull()
                if (ml == null || ml !in 1..5000) {
                    ProposalValidationResult.Invalid("Water amount must be between 1 and 5000 ml.")
                } else {
                    ProposalValidationResult.Valid(enforced.copy(payload = p + ("amountMl" to ml.toString())))
                }
            }

            AiIntent.EXERCISE_LOG_SESSION -> {
                val mins = p["durationMinutes"]?.toIntOrNull()
                if (mins == null || mins !in 1..600) {
                    return ProposalValidationResult.Invalid("Exercise duration must be between 1 and 600 minutes.")
                }
                val type = p["type"].orEmpty().trim().lowercase().let {
                    if (it in ALLOWED_EXERCISE_TYPES) it else "custom"
                }
                val intensity = p["intensity"].orEmpty().trim().lowercase().let {
                    if (it in ALLOWED_INTENSITIES) it else "moderate"
                }
                ProposalValidationResult.Valid(
                    enforced.copy(payload = p + ("type" to type) + ("intensity" to intensity) + ("durationMinutes" to mins.toString()))
                )
            }

            AiIntent.FINANCE_ADD_TRANSACTION -> {
                val kind = p["kind"].orEmpty().trim().lowercase()
                val amount = p["amount"]?.toDoubleOrNull()
                val description = p["description"].orEmpty().trim()
                if (kind !in ALLOWED_FINANCE_KINDS) {
                    return ProposalValidationResult.Invalid("Transaction kind must be 'income' or 'expense'.")
                }
                if (amount == null || !amount.isFinite() || amount <= 0.0 || amount > 10_000_000.0) {
                    return ProposalValidationResult.Invalid("Transaction amount must be a positive number up to 10,000,000.")
                }
                if (description.isBlank()) {
                    return ProposalValidationResult.Invalid("Transaction description is required.")
                }
                ProposalValidationResult.Valid(enforced.copy(payload = p + ("kind" to kind) + ("description" to description)))
            }

            AiIntent.GOAL_UPDATE_PROGRESS -> {
                val title = p["title"].orEmpty().trim()
                val pct = p["progressPct"]?.toIntOrNull()
                if (title.isBlank()) {
                    return ProposalValidationResult.Invalid("Goal title is required.")
                }
                if (pct == null || pct !in 0..100) {
                    return ProposalValidationResult.Invalid("Goal progress must be between 0 and 100%.")
                }
                ProposalValidationResult.Valid(enforced.copy(payload = p + ("title" to title) + ("progressPct" to pct.toString())))
            }

            AiIntent.PRAYER_MARK_CHECK_IN -> {
                val prayerKey = p["prayerKey"].orEmpty().trim().lowercase()
                if (prayerKey !in ALLOWED_PRAYER_KEYS) {
                    ProposalValidationResult.Invalid("Prayer key must be fajr, dhuhr, asr, maghrib, or isha.")
                } else {
                    ProposalValidationResult.Valid(enforced.copy(payload = p + ("prayerKey" to prayerKey)))
                }
            }

            AiIntent.JOURNAL_ADD_ENTRY -> {
                val title = p["title"].orEmpty().trim()
                val body = p["body"].orEmpty().trim()
                if (title.isBlank() && body.isBlank()) {
                    return ProposalValidationResult.Invalid("Journal title or body is required.")
                }
                val kind = p["kind"].orEmpty().trim().lowercase().let {
                    if (it in ALLOWED_JOURNAL_KINDS) it else "daily"
                }
                ProposalValidationResult.Valid(enforced.copy(payload = p + ("kind" to kind)))
            }
        }
    }

    private fun isValidTime(raw: String): Boolean {
        val parts = raw.split(":")
        if (parts.size != 2) return false
        val h = parts[0].toIntOrNull() ?: return false
        val m = parts[1].toIntOrNull() ?: return false
        return runCatching { LocalTime.of(h, m) }.isSuccess
    }
}
