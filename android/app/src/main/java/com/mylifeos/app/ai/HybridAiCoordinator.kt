package com.mylifeos.app.ai

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Pure-Kotlin Hybrid AI orchestrator kept independent of Compose UI.
 *
 * Manages:
 * - Conversation history & message states
 * - Automatic switching between Online Gemini and Offline Local mode
 * - Safe fallback preserving user drafts and history
 * - Policy-enforced approval & execution verification
 */
class HybridAiCoordinator(
    private val onlineProvider: AiAssistantProvider,
    private val offlineAssistant: OfflineLocalAssistant,
    private val actionExecutor: AiActionExecutor,
    private val isNetworkAvailable: () -> Boolean,
    private val isBackendConfigured: () -> Boolean,
    private val onAuditLog: suspend (prompt: String, actionSummary: String, status: String) -> Unit = { _, _, _ -> }
) {
    private val _messages = MutableStateFlow<List<AiConversationMessage>>(emptyList())
    val messages: StateFlow<List<AiConversationMessage>> = _messages.asStateFlow()

    private val _mode = MutableStateFlow(AiMode.OFFLINE)
    val mode: StateFlow<AiMode> = _mode.asStateFlow()

    private val _statusDetail = MutableStateFlow("Offline local mode active.")
    val statusDetail: StateFlow<String> = _statusDetail.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    fun clearError() {
        _lastError.value = null
    }

    fun clearConversation() {
        _messages.value = emptyList()
        _lastError.value = null
    }

    fun updateConnectivitySnapshot(connected: Boolean, backendHealthy: Boolean? = null) {
        val configured = isBackendConfigured()
        when {
            !configured -> {
                _mode.value = AiMode.OFFLINE
                _statusDetail.value = "Offline local mode (no HTTPS backend URL configured)."
            }
            !connected -> {
                _mode.value = AiMode.OFFLINE
                _statusDetail.value = "Offline local mode (no internet connection)."
            }
            backendHealthy == false -> {
                _mode.value = AiMode.OFFLINE
                _statusDetail.value = "Offline local mode (backend unreachable)."
            }
            else -> {
                _mode.value = AiMode.ONLINE
                _statusDetail.value = "Online Gemini ready (HTTPS backend)."
            }
        }
    }

    suspend fun submitPrompt(
        prompt: String,
        languageCode: String,
        shareContextSummary: Boolean,
        compactContext: CompactLifeContext?,
        localSnapshot: LocalDataSnapshot,
        globalRequireApproval: Boolean
    ): AiExecutionResult? {
        val clean = prompt.trim()
        if (clean.isEmpty()) return null

        _isLoading.value = true
        _lastError.value = null

        val historyTurns = _messages.value.takeLast(4).map {
            AiHistoryTurn(role = if (it.isUser) "user" else "assistant", text = it.text)
        }

        val userMsg = AiConversationMessage(
            id = "msg_${UUID.randomUUID()}",
            isUser = true,
            text = clean,
            source = AiSource.SYSTEM
        )
        _messages.value = _messages.value + userMsg

        var fallbackNote: String? = null
        val canTryOnline = isNetworkAvailable() && isBackendConfigured()
        val proposal: AiActionProposal = if (canTryOnline) {
            val contextToSend = if (shareContextSummary) compactContext else null
            val remoteResult = onlineProvider.proposeAction(
                prompt = clean,
                languageCode = languageCode,
                context = contextToSend,
                history = historyTurns
            )
            if (remoteResult.isSuccess) {
                _mode.value = AiMode.ONLINE
                _statusDetail.value = "Online Gemini active."
                remoteResult.getOrThrow().enforced()
            } else {
                val errMsg = remoteResult.exceptionOrNull()?.message ?: "Backend unreachable"
                _mode.value = AiMode.OFFLINE
                _statusDetail.value = "Offline fallback active ($errMsg)."
                fallbackNote = "Online Gemini unavailable ($errMsg). Answered using Offline Local assistant."
                offlineAssistant.respond(clean, languageCode, localSnapshot)
            }
        } else {
            updateConnectivitySnapshot(isNetworkAvailable())
            offlineAssistant.respond(clean, languageCode, localSnapshot)
        }

        // Validate proposal strictly before surfacing or auto-executing
        val validation = AiActionValidator.validate(proposal)
        val assistantMsgId = "msg_${UUID.randomUUID()}"

        var navResult: AiExecutionResult? = null
        val assistantMsg = when (validation) {
            is ProposalValidationResult.Invalid -> {
                _lastError.value = validation.reason
                onAuditLog(clean, proposal.intent.wireName, "rejected_invalid")
                AiConversationMessage(
                    id = assistantMsgId,
                    isUser = false,
                    text = "${proposal.reply}\n\nNote: Action could not be executed (${validation.reason}).",
                    source = proposal.source,
                    proposal = proposal,
                    proposalState = ProposalState.REJECTED,
                    fallbackNote = fallbackNote
                )
            }
            is ProposalValidationResult.Valid -> {
                val valid = validation.proposal
                when {
                    valid.intent == AiIntent.ASSISTANT_ANSWER -> {
                        onAuditLog(clean, "assistant.answer", "answered_${valid.source.name.lowercase()}")
                        AiConversationMessage(
                            id = assistantMsgId,
                            isUser = false,
                            text = valid.reply,
                            source = valid.source,
                            proposal = valid,
                            proposalState = ProposalState.NONE,
                            fallbackNote = fallbackNote
                        )
                    }
                    valid.intent == AiIntent.APP_NAVIGATE -> {
                        val res = actionExecutor.execute(valid, localSnapshot.todayIso, confirmedByUser = true)
                        navResult = res
                        onAuditLog(clean, valid.proposedAction, if (res.success) "navigated" else "failed")
                        AiConversationMessage(
                            id = assistantMsgId,
                            isUser = false,
                            text = valid.reply,
                            source = valid.source,
                            proposal = valid,
                            proposalState = if (res.success) ProposalState.EXECUTED else ProposalState.FAILED,
                            executionMessage = res.message,
                            fallbackNote = fallbackNote
                        )
                    }
                    AiPolicyEngine.requiresConfirmation(valid, globalRequireApproval) -> {
                        onAuditLog(clean, valid.proposedAction, "pending_approval")
                        AiConversationMessage(
                            id = assistantMsgId,
                            isUser = false,
                            text = valid.reply,
                            source = valid.source,
                            proposal = valid,
                            proposalState = ProposalState.PENDING_APPROVAL,
                            fallbackNote = fallbackNote
                        )
                    }
                    else -> {
                        val res = actionExecutor.execute(valid, localSnapshot.todayIso, confirmedByUser = false)
                        onAuditLog(clean, valid.proposedAction, if (res.success) "executed" else "failed")
                        AiConversationMessage(
                            id = assistantMsgId,
                            isUser = false,
                            text = valid.reply,
                            source = valid.source,
                            proposal = valid,
                            proposalState = if (res.success) ProposalState.EXECUTED else ProposalState.FAILED,
                            executionMessage = res.message,
                            fallbackNote = fallbackNote
                        )
                    }
                }
            }
        }

        _messages.value = _messages.value + assistantMsg
        _isLoading.value = false
        return navResult
    }

    suspend fun confirmProposal(
        messageId: String,
        todayIso: String,
        typedDeleteConfirmation: String = ""
    ): AiExecutionResult? {
        val msg = _messages.value.firstOrNull { it.id == messageId } ?: return null
        val proposal = msg.proposal ?: return null
        val result = actionExecutor.execute(
            proposal = proposal,
            todayIso = todayIso,
            confirmedByUser = true,
            typedDeleteConfirmation = typedDeleteConfirmation
        )
        onAuditLog(
            prompt = proposal.proposedAction,
            actionSummary = result.message,
            status = if (result.success) "executed_confirmed" else "failed_or_blocked"
        )
        _messages.value = _messages.value.map {
            if (it.id == messageId) {
                it.copy(
                    proposalState = if (result.success) ProposalState.EXECUTED else ProposalState.FAILED,
                    executionMessage = result.message
                )
            } else it
        }
        return result
    }

    suspend fun cancelProposal(messageId: String) {
        val msg = _messages.value.firstOrNull { it.id == messageId } ?: return
        onAuditLog(
            prompt = msg.proposal?.proposedAction ?: "proposal",
            actionSummary = "Cancelled by user.",
            status = "cancelled"
        )
        _messages.value = _messages.value.map {
            if (it.id == messageId) {
                it.copy(
                    proposalState = ProposalState.CANCELLED,
                    executionMessage = "Cancelled — no changes were made."
                )
            } else it
        }
    }
}
