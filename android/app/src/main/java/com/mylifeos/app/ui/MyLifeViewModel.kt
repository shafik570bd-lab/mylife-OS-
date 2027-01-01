package com.mylifeos.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mylifeos.app.MyLifeApplication
import com.mylifeos.app.ai.AiConversationMessage
import com.mylifeos.app.ai.AiMode
import com.mylifeos.app.ai.CompactLifeContext
import com.mylifeos.app.ai.HybridAiCoordinator
import com.mylifeos.app.ai.LocalDataSnapshot
import com.mylifeos.app.ai.NetworkAvailabilityMonitor
import com.mylifeos.app.ai.OnlineGeminiClient
import com.mylifeos.app.data.backup.BackupInspectionResult
import com.mylifeos.app.data.backup.BackupManager
import com.mylifeos.app.data.backup.ValidatedBackupArchive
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
import com.mylifeos.app.data.preferences.UserPreferences
import com.mylifeos.app.data.preferences.UserPreferencesRepository
import com.mylifeos.app.data.repository.HealthRepository
import com.mylifeos.app.data.repository.LifeModulesRepository
import com.mylifeos.app.data.repository.PlannerRepository
import com.mylifeos.app.data.repository.StudyRepository
import com.mylifeos.app.planner.AlarmScheduleResult
import com.mylifeos.app.planner.PlannerAlarmScheduler
import com.mylifeos.app.study.Sm2Scheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

sealed class BackupUiState {
    data object Idle : BackupUiState()
    data class Message(val text: String, val isError: Boolean = false) : BackupUiState()
    data class NeedsPassphrase(
        val envelopeJson: String,
        val format: String,
        val errorMessage: String? = null
    ) : BackupUiState()
    data class PendingRestore(
        val archive: ValidatedBackupArchive,
        val isLegacyPlaintext: Boolean = false
    ) : BackupUiState()
}

class MyLifeViewModel(
    private val database: MyLifeDatabase,
    private val preferencesRepository: UserPreferencesRepository,
    private val plannerRepository: PlannerRepository,
    private val healthRepository: HealthRepository,
    private val studyRepository: StudyRepository,
    private val lifeModulesRepository: LifeModulesRepository,
    private val backupManager: BackupManager,
    private val alarmScheduler: PlannerAlarmScheduler,
    private val networkMonitor: NetworkAvailabilityMonitor,
    private val onlineGeminiClient: OnlineGeminiClient,
    private val hybridAiCoordinator: HybridAiCoordinator
) : ViewModel() {

    val todayIso: String = LocalDate.now().toString()

    private fun currentTimeString(): String =
        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

    private fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID()}"

    // Preferences
    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    // Dashboard & AI logs
    val dashboardSections: StateFlow<List<DashboardSectionEntity>> =
        database.dashboardSectionDao().observeSections()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val quickCaptures: StateFlow<List<QuickCaptureEntity>> = database.quickCaptureDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val aiActionLogs: StateFlow<List<AiActionLogEntity>> = database.aiActionLogDao().observeLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Planner
    val allTasks: StateFlow<List<PlannerTaskEntity>> = plannerRepository.observeAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val routines: StateFlow<List<RoutineEntity>> = plannerRepository.observeRoutines()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val goalMilestones: StateFlow<List<GoalMilestoneEntity>> = plannerRepository.observeMilestones()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val carryForwardCandidates: StateFlow<List<PlannerTaskEntity>> =
        plannerRepository.observeCarryForwardCandidates(todayIso)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun observeRoutineSteps(routineId: String): Flow<List<RoutineStepEntity>> =
        plannerRepository.observeRoutineSteps(routineId)

    // Health
    val meals: StateFlow<List<MealEntryEntity>> = healthRepository.observeMeals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val waterToday: StateFlow<List<WaterLogEntity>> = healthRepository.observeWaterForDate(todayIso)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allWaterLogs: StateFlow<List<WaterLogEntity>> = healthRepository.observeAllWater()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val exercises: StateFlow<List<ExerciseEntryEntity>> = healthRepository.observeExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val physicalHealth: StateFlow<List<PhysicalHealthRecordEntity>> = healthRepository.observePhysicalHealth()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val wellbeingCheckIns: StateFlow<List<WellbeingCheckInEntity>> = healthRepository.observeWellbeing()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val sleepRecords: StateFlow<List<SleepRecordEntity>> = healthRepository.observeSleep()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Study
    val courses: StateFlow<List<StudyCourseEntity>> = studyRepository.observeCourses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val studySessions: StateFlow<List<StudySessionEntity>> = studyRepository.observeSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val studyNotes: StateFlow<List<StudyNoteEntity>> = studyRepository.observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val academicItems: StateFlow<List<AcademicItemEntity>> = studyRepository.observeAcademicItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val flashcards: StateFlow<List<FlashcardEntity>> = studyRepository.observeAllFlashcards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val readingItems: StateFlow<List<ReadingItemEntity>> = studyRepository.observeReadingItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val researchStages: StateFlow<List<ResearchStageEntity>> = studyRepository.observeResearchStages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Life Modules
    val students: StateFlow<List<TutoringStudentEntity>> = lifeModulesRepository.observeStudents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val lessons: StateFlow<List<TutoringLessonEntity>> = lifeModulesRepository.observeLessons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val transactions: StateFlow<List<FinanceTransactionEntity>> = lifeModulesRepository.observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savingsGoals: StateFlow<List<SavingsGoalEntity>> = lifeModulesRepository.observeSavingsGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val shoppingItems: StateFlow<List<ShoppingItemEntity>> = lifeModulesRepository.observeShoppingItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val lifeGoals: StateFlow<List<LifeGoalEntity>> = lifeModulesRepository.observeLifeGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val habits: StateFlow<List<HabitEntity>> = lifeModulesRepository.observeHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val prayerLogsToday: StateFlow<List<PrayerLogEntity>> =
        lifeModulesRepository.observePrayerLogsForDate(todayIso)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allPrayerLogs: StateFlow<List<PrayerLogEntity>> =
        lifeModulesRepository.observeAllPrayerLogs()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val journalEntries: StateFlow<List<JournalEntryEntity>> = lifeModulesRepository.observeJournalEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Hybrid AI state
    val aiMessages: StateFlow<List<AiConversationMessage>> = hybridAiCoordinator.messages
    val aiMode: StateFlow<AiMode> = hybridAiCoordinator.mode
    val aiStatusDetail: StateFlow<String> = hybridAiCoordinator.statusDetail
    val aiLoading: StateFlow<Boolean> = hybridAiCoordinator.isLoading
    val aiLastError: StateFlow<String?> = hybridAiCoordinator.lastError
    val isNetworkConnected: StateFlow<Boolean> = networkMonitor.isConnected

    private val _pendingAiNavigateRoute = MutableStateFlow<String?>(null)
    val pendingAiNavigateRoute: StateFlow<String?> = _pendingAiNavigateRoute.asStateFlow()

    // Reminder delivery statuses (keyed by task ID)
    private val _reminderStatuses = MutableStateFlow<Map<String, AlarmScheduleResult>>(emptyMap())
    val reminderStatuses: StateFlow<Map<String, AlarmScheduleResult>> = _reminderStatuses.asStateFlow()

    init {
        ensureDefaultDashboardSections()
        refreshReminderStatuses()
        viewModelScope.launch {
            networkMonitor.isConnected.collect { connected ->
                hybridAiCoordinator.updateConnectivitySnapshot(connected)
                if (connected && preferences.value.aiBackendBaseUrl.isNotBlank()) {
                    checkAiBackendHealth()
                }
            }
        }
    }

    // Backup UI state
    private val _backupState = MutableStateFlow<BackupUiState>(BackupUiState.Idle)
    val backupState: StateFlow<BackupUiState> = _backupState.asStateFlow()

    // Global error & busy state for honest feedback on DB/IO failures
    private val _uiError = MutableStateFlow<String?>(null)
    val uiError: StateFlow<String?> = _uiError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun clearUiError() {
        _uiError.value = null
    }

    private fun runDbAction(errorPrefix: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (err: Exception) {
                _uiError.value = "$errorPrefix: ${err.message ?: "unexpected error"}"
            }
        }
    }

    // Dashboard configuration actions (persisted in Room dashboard_sections)
    fun ensureDefaultDashboardSections() {
        runDbAction("Could not initialize dashboard widgets") {
            val existing = database.dashboardSectionDao().getAll()
            val existingKeys = existing.map { it.sectionKey }.toSet()
            var nextOrder = (existing.maxOfOrNull { it.displayOrder } ?: -1) + 1
            val missing = DEFAULT_DASHBOARD_SECTION_KEYS.filterNot { it in existingKeys }
                .map { key ->
                    DashboardSectionEntity(
                        sectionKey = key,
                        displayOrder = nextOrder++,
                        isVisible = true
                    )
                }
            if (missing.isNotEmpty()) {
                database.dashboardSectionDao().upsertAll(missing)
            }
        }
    }

    fun toggleDashboardSection(sectionKey: String, visible: Boolean) {
        runDbAction("Could not update dashboard widget visibility") {
            database.dashboardSectionDao().setVisibility(sectionKey, visible)
        }
    }

    fun moveDashboardSection(sectionKey: String, delta: Int) {
        if (delta == 0) return
        runDbAction("Could not reorder dashboard widgets") {
            val current = database.dashboardSectionDao().getAll().sortedBy { it.displayOrder }.toMutableList()
            val index = current.indexOfFirst { it.sectionKey == sectionKey }
            if (index == -1) return@runDbAction
            val targetIndex = (index + delta).coerceIn(0, current.lastIndex)
            if (targetIndex == index) return@runDbAction
            val item = current.removeAt(index)
            current.add(targetIndex, item)
            val reindexed = current.mapIndexed { idx, section ->
                section.copy(displayOrder = idx, updatedAtEpochMs = System.currentTimeMillis())
            }
            database.dashboardSectionDao().upsertAll(reindexed)
        }
    }

    // Quick Capture actions
    fun addQuickCapture(content: String, category: String = "note") {
        val clean = content.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            database.quickCaptureDao().insert(
                QuickCaptureEntity(content = clean, category = category)
            )
        }
    }

    fun deleteQuickCapture(id: Long) {
        viewModelScope.launch { database.quickCaptureDao().deleteById(id) }
    }

    // Hybrid AI actions
    fun clearAiActionLogs() {
        viewModelScope.launch { database.aiActionLogDao().clearAll() }
    }

    fun clearAiConversation() {
        hybridAiCoordinator.clearConversation()
    }

    fun clearAiError() {
        hybridAiCoordinator.clearError()
    }

    fun clearPendingAiNavigateRoute() {
        _pendingAiNavigateRoute.value = null
    }

    fun checkAiBackendHealth() {
        viewModelScope.launch {
            val connected = networkMonitor.checkCurrentlyConnected()
            if (!connected || preferences.value.aiBackendBaseUrl.isBlank()) {
                hybridAiCoordinator.updateConnectivitySnapshot(connected, backendHealthy = false)
                return@launch
            }
            val health = onlineGeminiClient.checkHealth()
            hybridAiCoordinator.updateConnectivitySnapshot(
                connected = connected,
                backendHealthy = health.reachable && health.aiConfigured
            )
        }
    }

    fun sendAiPrompt(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val prefs = preferences.value
            val currentTasks = allTasks.value
            val currentSessions = studySessions.value
            val currentTx = transactions.value
            val monthPrefix = todayIso.take(7)

            val compactContext = if (prefs.aiShareContextSummary) {
                CompactLifeContext(
                    todayIso = todayIso,
                    currency = prefs.currency,
                    openTasksCount = currentTasks.count { !it.done },
                    completedTasksToday = currentTasks.count { it.done && it.dateIso == todayIso },
                    studyMinutesToday = currentSessions.filter { it.dateIso == todayIso }.sumOf { it.durationMinutes },
                    mealsToday = meals.value.count { it.dateIso == todayIso },
                    waterMlToday = waterToday.value.sumOf { it.amountMl },
                    prayersCheckedToday = prayerLogsToday.value.count { it.checked },
                    monthIncome = currentTx.filter { it.dateIso.startsWith(monthPrefix) && it.kind == "income" }.sumOf { it.amount },
                    monthExpense = currentTx.filter { it.dateIso.startsWith(monthPrefix) && it.kind == "expense" }.sumOf { it.amount },
                    recentSleepMinutes = sleepRecords.value.firstOrNull()?.durationMinutes,
                    upcomingTaskTitles = if (prefs.aiIncludeTaskTitles) {
                        currentTasks.filter { !it.done && it.dateIso >= todayIso }
                            .sortedBy { it.dateIso }
                            .take(6)
                            .map { it.title }
                    } else {
                        emptyList()
                    }
                )
            } else {
                null
            }

            val snapshot = LocalDataSnapshot(
                todayIso = todayIso,
                currency = prefs.currency,
                tasks = currentTasks,
                academicItems = academicItems.value,
                studyNotes = studyNotes.value,
                studySessions = currentSessions,
                readingItems = readingItems.value,
                waterLogs = allWaterLogs.value,
                transactions = currentTx,
                habits = habits.value,
                goals = lifeGoals.value,
                prayerLogs = allPrayerLogs.value
            )

            val result = hybridAiCoordinator.submitPrompt(
                prompt = clean,
                languageCode = prefs.language.tag,
                shareContextSummary = prefs.aiShareContextSummary,
                compactContext = compactContext,
                localSnapshot = snapshot,
                globalRequireApproval = prefs.aiRequireApproval
            )
            result?.navigateRoute?.let { _pendingAiNavigateRoute.value = it }
        }
    }

    fun confirmAiProposal(messageId: String, typedDeleteConfirmation: String = "") {
        viewModelScope.launch {
            val result = hybridAiCoordinator.confirmProposal(
                messageId = messageId,
                todayIso = todayIso,
                typedDeleteConfirmation = typedDeleteConfirmation
            )
            result?.navigateRoute?.let { _pendingAiNavigateRoute.value = it }
        }
    }

    fun cancelAiProposal(messageId: String) {
        viewModelScope.launch {
            hybridAiCoordinator.cancelProposal(messageId)
        }
    }

    fun canPostNotifications(): Boolean = alarmScheduler.canPostNotifications()

    fun canScheduleExactAlarms(): Boolean = alarmScheduler.canScheduleExactAlarms()

    fun exactAlarmSettingsIntent(): Intent? = alarmScheduler.buildExactAlarmSettingsIntent()

    fun appNotificationSettingsIntent(): Intent = alarmScheduler.buildAppNotificationSettingsIntent()

    fun refreshReminderStatuses() {
        viewModelScope.launch {
            runCatching {
                val active = plannerRepository.getActiveReminders()
                _reminderStatuses.value = alarmScheduler.rescheduleAll(active)
            }
        }
    }

    private fun isReminderEligible(task: PlannerTaskEntity): Boolean =
        !task.done && (task.kind == "reminder" || task.exactAlarmRequested) && !task.dueTime.isNullOrBlank()

    // Planner actions
    fun addTask(
        title: String,
        category: String = "Personal",
        priority: String = "medium",
        dueTime: String? = null,
        isReminder: Boolean = false,
        dateIso: String = todayIso,
        kind: String? = null,
        recurrence: String = "none",
        durationMinutes: Int? = null,
        notes: String? = null
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val resolvedKind = kind ?: if (isReminder) "reminder" else "task"
        val resolvedDate = dateIso.trim().takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) } ?: todayIso
        val task = PlannerTaskEntity(
            id = newId("task"),
            title = clean,
            dateIso = resolvedDate,
            dueTime = dueTime?.trim()?.takeIf { it.isNotEmpty() },
            durationMinutes = durationMinutes?.takeIf { it > 0 },
            category = category,
            priority = priority,
            kind = resolvedKind,
            recurrence = recurrence,
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
            exactAlarmRequested = isReminder || resolvedKind == "reminder"
        )
        runDbAction("Could not save task") {
            plannerRepository.upsertTask(task)
            if (isReminderEligible(task)) {
                val result = alarmScheduler.scheduleReminder(task)
                _reminderStatuses.value = _reminderStatuses.value + (task.id to result)
            }
        }
    }

    fun updateTask(task: PlannerTaskEntity) {
        if (task.title.isBlank()) return
        val cleaned = task.copy(
            title = task.title.trim(),
            dueTime = task.dueTime?.trim()?.takeIf { it.isNotEmpty() },
            notes = task.notes?.trim()?.takeIf { it.isNotEmpty() },
            updatedAtEpochMs = System.currentTimeMillis()
        )
        runDbAction("Could not update task") {
            plannerRepository.upsertTask(cleaned)
            if (isReminderEligible(cleaned)) {
                val result = alarmScheduler.scheduleReminder(cleaned)
                _reminderStatuses.value = _reminderStatuses.value + (cleaned.id to result)
            } else {
                alarmScheduler.cancelReminder(cleaned.id)
                _reminderStatuses.value = _reminderStatuses.value - cleaned.id
            }
        }
    }

    fun toggleTaskDone(id: String, done: Boolean) {
        runDbAction("Could not update task status") {
            plannerRepository.setTaskDone(id, done)
            if (done) {
                alarmScheduler.cancelReminder(id)
                _reminderStatuses.value = _reminderStatuses.value - id
            } else {
                val task = plannerRepository.getTaskById(id)
                if (task != null && isReminderEligible(task)) {
                    val result = alarmScheduler.scheduleReminder(task)
                    _reminderStatuses.value = _reminderStatuses.value + (task.id to result)
                }
            }
        }
    }

    fun deleteTask(id: String) {
        runDbAction("Could not delete task") {
            alarmScheduler.cancelReminder(id)
            _reminderStatuses.value = _reminderStatuses.value - id
            plannerRepository.deleteTaskById(id)
        }
    }

    fun carryForwardAllOverdue() {
        val ids = carryForwardCandidates.value.map { it.id }
        if (ids.isEmpty()) return
        runDbAction("Could not carry forward tasks") {
            plannerRepository.carryForward(ids, todayIso)
            refreshReminderStatuses()
        }
    }

    fun addRoutine(
        name: String,
        recurrence: String,
        firstStepTitle: String,
        startTime: String,
        durationMinutes: Int,
        category: String = "Personal"
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val routineId = newId("rtn")
        val steps = if (firstStepTitle.isNotBlank()) {
            listOf(
                RoutineStepEntity(
                    id = newId("rst"),
                    routineId = routineId,
                    title = firstStepTitle.trim(),
                    startTime = startTime.trim().ifBlank { "07:00" },
                    durationMinutes = durationMinutes.coerceAtLeast(1),
                    category = category.ifBlank { "Personal" }
                )
            )
        } else {
            emptyList()
        }
        runDbAction("Could not save routine") {
            plannerRepository.upsertRoutine(
                RoutineEntity(
                    id = routineId,
                    name = cleanName,
                    recurrence = recurrence.ifBlank { "daily" },
                    active = true
                ),
                steps
            )
        }
    }

    fun deleteRoutine(id: String) {
        runDbAction("Could not delete routine") { plannerRepository.deleteRoutineById(id) }
    }

    fun addGoalMilestone(
        level: String,
        title: String,
        periodLabel: String,
        category: String = "Personal"
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        runDbAction("Could not save milestone") {
            plannerRepository.upsertMilestone(
                GoalMilestoneEntity(
                    id = newId("ms"),
                    level = level.ifBlank { "monthly" },
                    title = cleanTitle,
                    periodLabel = periodLabel.trim().ifBlank { todayIso.take(7) },
                    category = category.ifBlank { "Personal" },
                    status = "planned"
                )
            )
        }
    }

    fun cycleMilestoneStatus(node: GoalMilestoneEntity) {
        val next = when (node.status) {
            "planned" -> "active"
            "active" -> "completed"
            else -> "planned"
        }
        runDbAction("Could not update milestone status") {
            plannerRepository.updateMilestoneStatus(node.id, next)
        }
    }

    fun deleteMilestone(id: String) {
        runDbAction("Could not delete milestone") { plannerRepository.deleteMilestoneById(id) }
    }

    // Health actions
    fun addMeal(
        slot: String,
        description: String,
        optionalCalories: Int? = null,
        portion: String? = null,
        optionalProteinG: Int? = null,
        notes: String? = null
    ) {
        val clean = description.trim()
        if (clean.isEmpty()) return
        runDbAction("Could not log meal") {
            healthRepository.upsertMeal(
                MealEntryEntity(
                    id = newId("meal"),
                    dateIso = todayIso,
                    time = currentTimeString(),
                    slot = slot.ifBlank { "meal" },
                    description = clean,
                    portion = portion?.trim()?.takeIf { it.isNotEmpty() },
                    optionalCalories = optionalCalories?.takeIf { it >= 0 },
                    optionalProteinG = optionalProteinG?.takeIf { it >= 0 },
                    nutritionIsEstimate = optionalCalories != null || optionalProteinG != null,
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
    }

    fun deleteMeal(id: String) {
        runDbAction("Could not delete meal") { healthRepository.deleteMealById(id) }
    }

    fun addWater(amountMl: Int = 250) {
        if (amountMl <= 0) return
        runDbAction("Could not log water") {
            healthRepository.upsertWater(
                WaterLogEntity(
                    id = newId("water"),
                    dateIso = todayIso,
                    time = currentTimeString(),
                    amountMl = amountMl
                )
            )
        }
    }

    fun deleteWater(id: String) {
        runDbAction("Could not delete water log") { healthRepository.deleteWaterById(id) }
    }

    fun addExercise(
        type: String,
        durationMinutes: Int,
        intensity: String = "moderate",
        notes: String? = null
    ) {
        val cleanType = type.trim()
        if (cleanType.isEmpty() || durationMinutes <= 0) return
        runDbAction("Could not log exercise") {
            healthRepository.upsertExercise(
                ExerciseEntryEntity(
                    id = newId("ex"),
                    dateIso = todayIso,
                    type = cleanType,
                    durationMinutes = durationMinutes,
                    intensity = intensity.ifBlank { "moderate" },
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
    }

    fun deleteExercise(id: String) {
        runDbAction("Could not delete exercise") { healthRepository.deleteExerciseById(id) }
    }

    fun addSleep(
        bedtime: String,
        wakeTime: String,
        durationMinutes: Int,
        quality: Int,
        tiredness: Int = 2,
        isRestDay: Boolean = false,
        notes: String? = null
    ) {
        if (durationMinutes <= 0) return
        runDbAction("Could not log sleep") {
            healthRepository.upsertSleep(
                SleepRecordEntity(
                    id = newId("sleep"),
                    dateIso = todayIso,
                    bedtime = bedtime.ifBlank { "23:00" },
                    wakeTime = wakeTime.ifBlank { "07:00" },
                    durationMinutes = durationMinutes,
                    quality = quality.coerceIn(1, 5),
                    daytimeTiredness = tiredness.coerceIn(1, 5),
                    isRestDay = isRestDay,
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
    }

    fun deleteSleep(id: String) {
        runDbAction("Could not delete sleep record") { healthRepository.deleteSleepById(id) }
    }

    fun addPhysicalHealthRecord(
        kind: String,
        title: String,
        weightKg: Double? = null,
        selfReportedSeverity: Int? = null,
        observations: String? = null,
        recoveryNotes: String? = null
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        runDbAction("Could not save health journal record") {
            healthRepository.upsertPhysicalHealth(
                PhysicalHealthRecordEntity(
                    id = newId("ph"),
                    kind = kind.ifBlank { "symptom" },
                    title = cleanTitle,
                    startDateIso = todayIso,
                    selfReportedSeverity = selfReportedSeverity?.coerceIn(1, 5),
                    weightKg = weightKg?.takeIf { it > 0.0 },
                    observations = observations?.trim()?.takeIf { it.isNotEmpty() },
                    recoveryNotes = recoveryNotes?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
    }

    fun deletePhysicalHealth(id: String) {
        runDbAction("Could not delete health journal record") {
            healthRepository.deletePhysicalHealthById(id)
        }
    }

    fun addWellbeing(mood: Int, stress: Int, energy: Int, stateLabel: String, reflection: String) {
        runDbAction("Could not save wellbeing check-in") {
            healthRepository.upsertWellbeing(
                WellbeingCheckInEntity(
                    id = newId("wb"),
                    dateIso = todayIso,
                    mood = mood.coerceIn(1, 5),
                    stress = stress.coerceIn(1, 5),
                    motivation = mood.coerceIn(1, 5),
                    energy = energy.coerceIn(1, 5),
                    emotionalState = stateLabel.ifBlank { "steady" },
                    reflection = reflection.trim().takeIf { it.isNotEmpty() }
                )
            )
        }
    }

    fun deleteWellbeing(id: String) {
        runDbAction("Could not delete wellbeing check-in") { healthRepository.deleteWellbeingById(id) }
    }

    // Study actions
    fun addCourse(code: String, title: String, semester: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            studyRepository.upsertCourse(
                StudyCourseEntity(
                    id = newId("course"),
                    code = code.trim().ifBlank { "GEN" },
                    title = title.trim(),
                    semester = semester.trim().ifBlank { "Current" }
                )
            )
        }
    }

    fun updateCourse(course: StudyCourseEntity) {
        if (course.title.isBlank()) return
        runDbAction("Could not update course") {
            studyRepository.upsertCourse(
                course.copy(
                    code = course.code.trim().ifBlank { "GEN" },
                    title = course.title.trim(),
                    semester = course.semester.trim().ifBlank { "Current" }
                )
            )
        }
    }

    fun deleteCourse(id: String) {
        runDbAction("Could not delete course") { studyRepository.deleteCourseById(id) }
    }

    fun addStudySession(topic: String, durationMinutes: Int, mode: String = "focus", courseId: String? = null) {
        if (topic.isBlank() || durationMinutes <= 0) return
        runDbAction("Could not log study session") {
            studyRepository.upsertSession(
                StudySessionEntity(
                    id = newId("ss"),
                    dateIso = todayIso,
                    courseId = courseId,
                    topic = topic.trim(),
                    durationMinutes = durationMinutes,
                    mode = mode
                )
            )
        }
    }

    fun deleteStudySession(id: String) {
        runDbAction("Could not delete study session") { studyRepository.deleteSessionById(id) }
    }

    fun addStudyNote(title: String, content: String, courseId: String? = null) {
        if (title.isBlank() && content.isBlank()) return
        runDbAction("Could not save study note") {
            studyRepository.upsertNote(
                StudyNoteEntity(
                    id = newId("note"),
                    courseId = courseId,
                    title = title.trim().ifBlank { "Untitled Note" },
                    content = content.trim(),
                    updatedAtIso = todayIso
                )
            )
        }
    }

    fun updateStudyNote(note: StudyNoteEntity) {
        if (note.title.isBlank() && note.content.isBlank()) return
        runDbAction("Could not update study note") {
            studyRepository.upsertNote(
                note.copy(
                    title = note.title.trim().ifBlank { "Untitled Note" },
                    content = note.content.trim(),
                    updatedAtIso = todayIso
                )
            )
        }
    }

    fun addIslamicNote(title: String, content: String) {
        addStudyNote(title = title, content = content, courseId = ISLAMIC_STUDIES_COURSE_ID)
    }

    fun deleteStudyNote(id: String) {
        runDbAction("Could not delete study note") { studyRepository.deleteNoteById(id) }
    }

    fun addAcademicItem(title: String, kind: String, dueDateIso: String) {
        if (title.isBlank()) return
        runDbAction("Could not add academic item") {
            studyRepository.upsertAcademicItem(
                AcademicItemEntity(
                    id = newId("acad"),
                    kind = kind,
                    title = title.trim(),
                    dueDateIso = dueDateIso.trim().ifBlank { todayIso }
                )
            )
        }
    }

    fun toggleAcademicItem(id: String, completed: Boolean) {
        runDbAction("Could not update academic item") { studyRepository.setAcademicItemCompleted(id, completed) }
    }

    fun deleteAcademicItem(id: String) {
        runDbAction("Could not delete academic item") { studyRepository.deleteAcademicItemById(id) }
    }

    fun addFlashcard(front: String, back: String) {
        if (front.isBlank() || back.isBlank()) return
        runDbAction("Could not save flashcard") {
            studyRepository.upsertFlashcard(
                FlashcardEntity(
                    id = newId("fc"),
                    front = front.trim(),
                    back = back.trim(),
                    nextReviewDateIso = todayIso
                )
            )
        }
    }

    fun reviewFlashcard(card: FlashcardEntity, quality: Int) {
        val updated = Sm2Scheduler.schedule(card = card, quality = quality, todayIso = todayIso)
        runDbAction("Could not schedule flashcard review") {
            studyRepository.upsertFlashcard(updated)
        }
    }

    fun deleteFlashcard(id: String) {
        runDbAction("Could not delete flashcard") { studyRepository.deleteFlashcardById(id) }
    }

    fun addReadingItem(
        title: String,
        author: String,
        totalPages: Int,
        kind: String = "book",
        notes: String? = null
    ) {
        if (title.isBlank()) return
        runDbAction("Could not save reading item") {
            studyRepository.upsertReadingItem(
                ReadingItemEntity(
                    id = newId("read"),
                    title = title.trim(),
                    author = author.trim().takeIf { it.isNotEmpty() },
                    kind = kind,
                    status = "to_read",
                    currentPage = 0,
                    totalPages = totalPages.coerceAtLeast(1),
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
    }

    fun addIslamicReading(title: String, author: String, totalPages: Int) {
        addReadingItem(
            title = title,
            author = author,
            totalPages = totalPages,
            kind = "book",
            notes = ISLAMIC_STUDIES_TAG
        )
    }

    fun updateReadingProgress(item: ReadingItemEntity, newPage: Int) {
        val bounded = newPage.coerceIn(0, item.totalPages)
        val status = when {
            bounded >= item.totalPages -> "finished"
            bounded > 0 -> "reading"
            else -> "to_read"
        }
        viewModelScope.launch { studyRepository.updateReadingProgress(item.id, bounded, status) }
    }

    fun deleteReadingItem(id: String) {
        viewModelScope.launch { studyRepository.deleteReadingItemById(id) }
    }

    fun addResearchStage(level: String, title: String, targetPeriod: String, summary: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            studyRepository.upsertResearchStage(
                ResearchStageEntity(
                    id = newId("res"),
                    level = level,
                    title = title.trim(),
                    targetPeriod = targetPeriod.trim().ifBlank { "TBD" },
                    milestoneSummary = summary.trim(),
                    status = "planned"
                )
            )
        }
    }

    fun cycleResearchStageStatus(stage: ResearchStageEntity) {
        val next = when (stage.status) {
            "planned" -> "active"
            "active" -> "completed"
            else -> "planned"
        }
        viewModelScope.launch { studyRepository.updateResearchStageStatus(stage.id, next) }
    }

    fun deleteResearchStage(id: String) {
        viewModelScope.launch { studyRepository.deleteResearchStageById(id) }
    }

    // Tutoring actions
    fun addStudent(label: String, subject: String, rate: Double) {
        if (label.isBlank() || subject.isBlank()) return
        runDbAction("Could not add student") {
            lifeModulesRepository.upsertStudent(
                TutoringStudentEntity(
                    id = newId("stu"),
                    label = label.trim(),
                    subject = subject.trim(),
                    scheduleNote = "Manual schedule",
                    ratePerLesson = rate.coerceAtLeast(0.0)
                )
            )
        }
    }

    fun deleteStudentAndLessons(id: String) {
        runDbAction("Could not delete student") {
            lifeModulesRepository.deleteStudentAndLessons(id)
        }
    }

    fun addLessonForStudent(student: TutoringStudentEntity) {
        runDbAction("Could not log tutoring lesson") {
            lifeModulesRepository.upsertLesson(
                TutoringLessonEntity(
                    id = newId("les"),
                    studentId = student.id,
                    dateIso = todayIso,
                    attended = true,
                    paid = false,
                    amount = student.ratePerLesson
                )
            )
        }
    }

    fun toggleLessonAttended(id: String, attended: Boolean) {
        runDbAction("Could not update lesson attendance") {
            lifeModulesRepository.setLessonAttended(id, attended)
        }
    }

    fun deleteLesson(id: String) {
        runDbAction("Could not delete tutoring lesson") {
            lifeModulesRepository.deleteLessonById(id)
        }
    }

    fun markLessonPaidWithIncome(lesson: TutoringLessonEntity, studentLabel: String) {
        if (lesson.paid) return
        runDbAction("Could not record tutoring payment") {
            lifeModulesRepository.recordTutoringPaymentAndIncome(
                lessonId = lesson.id,
                incomeEntry = FinanceTransactionEntity(
                    id = newId("tx"),
                    dateIso = todayIso,
                    kind = "income",
                    category = "Tutoring",
                    description = "Lesson payment ($studentLabel)",
                    amount = lesson.amount,
                    source = "tutoring:${lesson.id}"
                )
            )
        }
    }

    // Finance actions
    fun addTransaction(kind: String, category: String, description: String, amount: Double) {
        if (description.isBlank() || amount <= 0.0) return
        runDbAction("Could not record transaction") {
            lifeModulesRepository.upsertTransaction(
                FinanceTransactionEntity(
                    id = newId("tx"),
                    dateIso = todayIso,
                    kind = if (kind == "income") "income" else "expense",
                    category = category.trim().ifBlank { "General" },
                    description = description.trim(),
                    amount = amount
                )
            )
        }
    }

    fun deleteTransaction(id: String) {
        runDbAction("Could not delete transaction") { lifeModulesRepository.deleteTransaction(id) }
    }

    fun addSavingsGoal(title: String, target: Double, saved: Double = 0.0) {
        if (title.isBlank() || target <= 0.0) return
        runDbAction("Could not save savings goal") {
            lifeModulesRepository.upsertSavingsGoal(
                SavingsGoalEntity(
                    id = newId("sav"),
                    title = title.trim(),
                    targetAmount = target,
                    savedAmount = saved.coerceAtLeast(0.0)
                )
            )
        }
    }

    fun updateSavingsGoalSaved(goal: SavingsGoalEntity, newSaved: Double) {
        runDbAction("Could not update savings goal") {
            lifeModulesRepository.upsertSavingsGoal(
                goal.copy(savedAmount = newSaved.coerceAtLeast(0.0))
            )
        }
    }

    fun deleteSavingsGoal(id: String) {
        runDbAction("Could not delete savings goal") {
            lifeModulesRepository.deleteSavingsGoalById(id)
        }
    }

    fun addShoppingItem(label: String, estimatedCost: Double? = null) {
        if (label.isBlank()) return
        runDbAction("Could not add shopping item") {
            lifeModulesRepository.upsertShoppingItem(
                ShoppingItemEntity(
                    id = newId("shop"),
                    label = label.trim(),
                    estimatedCost = estimatedCost?.takeIf { it >= 0.0 }
                )
            )
        }
    }

    fun toggleShoppingItem(item: ShoppingItemEntity) {
        runDbAction("Could not update shopping item") {
            lifeModulesRepository.upsertShoppingItem(item.copy(checked = !item.checked))
        }
    }

    fun deleteShoppingItem(id: String) {
        runDbAction("Could not delete shopping item") {
            lifeModulesRepository.deleteShoppingItem(id)
        }
    }

    // Goals & Habits
    fun addLifeGoal(title: String, horizon: String, category: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            lifeModulesRepository.upsertLifeGoal(
                LifeGoalEntity(
                    id = newId("goal"),
                    horizon = horizon,
                    category = category.ifBlank { "Personal" },
                    title = title.trim(),
                    progressPct = 0
                )
            )
        }
    }

    fun bumpLifeGoalProgress(goal: LifeGoalEntity, delta: Int) {
        viewModelScope.launch {
            lifeModulesRepository.updateLifeGoalProgress(goal.id, (goal.progressPct + delta).coerceIn(0, 100))
        }
    }

    fun deleteLifeGoal(id: String) {
        viewModelScope.launch { lifeModulesRepository.deleteLifeGoal(id) }
    }

    fun addHabit(name: String, schedule: String = "daily") {
        if (name.isBlank()) return
        viewModelScope.launch {
            lifeModulesRepository.upsertHabit(
                HabitEntity(
                    id = newId("hab"),
                    name = name.trim(),
                    schedule = schedule,
                    completedDatesCsv = ""
                )
            )
        }
    }

    fun toggleHabitToday(habit: HabitEntity) {
        val dates = habit.completedDatesCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        if (!dates.add(todayIso)) {
            dates.remove(todayIso)
        }
        viewModelScope.launch {
            lifeModulesRepository.upsertHabit(
                habit.copy(completedDatesCsv = dates.sorted().joinToString(","))
            )
        }
    }

    fun deleteHabit(id: String) {
        viewModelScope.launch { lifeModulesRepository.deleteHabit(id) }
    }

    // Prayer & Journal
    fun togglePrayerToday(prayerKey: String, scheduledTime: String) {
        val existing = prayerLogsToday.value.firstOrNull { it.prayerKey == prayerKey }
        val updated = PrayerLogEntity(
            id = "${todayIso}_$prayerKey",
            dateIso = todayIso,
            prayerKey = prayerKey,
            scheduledTime = existing?.scheduledTime?.ifBlank { scheduledTime } ?: scheduledTime,
            checked = !(existing?.checked ?: false)
        )
        viewModelScope.launch { lifeModulesRepository.upsertPrayerLog(updated) }
    }

    fun addJournalEntry(title: String, body: String, kind: String = "daily") {
        if (title.isBlank() && body.isBlank()) return
        runDbAction("Could not save journal entry") {
            lifeModulesRepository.upsertJournalEntry(
                JournalEntryEntity(
                    id = newId("jrn"),
                    dateIso = todayIso,
                    kind = kind.ifBlank { "daily" },
                    title = title.trim().ifBlank { "Reflection" },
                    body = body.trim()
                )
            )
        }
    }

    fun updateJournalEntry(entry: JournalEntryEntity) {
        if (entry.title.isBlank() && entry.body.isBlank()) return
        runDbAction("Could not update journal entry") {
            lifeModulesRepository.upsertJournalEntry(
                entry.copy(
                    title = entry.title.trim().ifBlank { "Reflection" },
                    body = entry.body.trim()
                )
            )
        }
    }

    fun deleteJournalEntry(id: String) {
        runDbAction("Could not delete journal entry") { lifeModulesRepository.deleteJournalEntry(id) }
    }

    // Preferences setters
    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { preferencesRepository.setLanguage(language) }
    }

    fun setCurrency(currency: String) {
        viewModelScope.launch { preferencesRepository.setCurrency(currency) }
    }

    fun setWeekStart(weekStart: String) {
        viewModelScope.launch { preferencesRepository.setWeekStart(weekStart) }
    }

    fun setTimeFormat(timeFormat: String) {
        viewModelScope.launch { preferencesRepository.setTimeFormat(timeFormat) }
    }

    fun setAiRequireApproval(required: Boolean) {
        runDbAction("Could not update AI preference") {
            preferencesRepository.setAiRequireApproval(required)
        }
    }

    fun setDashboardShowPrayerCard(show: Boolean) {
        runDbAction("Could not update dashboard preference") {
            preferencesRepository.setDashboardShowPrayerCard(show)
        }
    }

    fun setDashboardShowQuickCapture(show: Boolean) {
        runDbAction("Could not update dashboard preference") {
            preferencesRepository.setDashboardShowQuickCapture(show)
        }
    }

    fun setDashboardCompactMode(compact: Boolean) {
        runDbAction("Could not update dashboard preference") {
            preferencesRepository.setDashboardCompactMode(compact)
        }
    }

    fun setAiBackendBaseUrl(rawUrl: String) {
        viewModelScope.launch {
            val saved = preferencesRepository.setAiBackendBaseUrl(rawUrl)
            if (!saved) {
                _uiError.value = "Backend URL must start with https:// (or leave empty for offline-only mode)."
            } else {
                checkAiBackendHealth()
            }
        }
    }

    fun setAiShareContextSummary(enabled: Boolean) {
        runDbAction("Could not update AI privacy preference") {
            preferencesRepository.setAiShareContextSummary(enabled)
        }
    }

    fun setAiIncludeTaskTitles(enabled: Boolean) {
        runDbAction("Could not update AI privacy preference") {
            preferencesRepository.setAiIncludeTaskTitles(enabled)
        }
    }

    // App Lock preferences
    fun setAppLockEnabled(enabled: Boolean) {
        runDbAction("Could not update App Lock preference") {
            preferencesRepository.setAppLockEnabled(enabled)
        }
    }

    fun setAppLockOnBackground(enabled: Boolean) {
        runDbAction("Could not update background lock preference") {
            preferencesRepository.setAppLockOnBackground(enabled)
        }
    }

    fun setAppLockTimeoutSeconds(seconds: Int) {
        runDbAction("Could not update lock timeout") {
            preferencesRepository.setAppLockTimeoutSeconds(seconds)
        }
    }

    // Backup & Restore (SAF AES-256-GCM encrypted export; encrypted + labeled legacy import)
    fun exportEncryptedBackup(context: Context, uri: Uri, passphrase: CharArray) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = backupManager.writeEncryptedExportToUri(context, uri, passphrase)
                _backupState.value = result.fold(
                    onSuccess = { bytes ->
                        BackupUiState.Message("Encrypted AES-256-GCM backup exported ($bytes bytes).")
                    },
                    onFailure = { err ->
                        BackupUiState.Message(
                            "Encrypted export failed: ${err.message ?: "unexpected error"}",
                            isError = true
                        )
                    }
                )
            } finally {
                passphrase.fill('\u0000')
                _isBusy.value = false
            }
        }
    }

    fun inspectImportBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                when (val result = backupManager.inspectImportUri(context, uri)) {
                    is BackupInspectionResult.NeedsPassphrase -> {
                        _backupState.value = BackupUiState.NeedsPassphrase(
                            envelopeJson = result.envelopeJson,
                            format = result.format
                        )
                    }
                    is BackupInspectionResult.ReadyForRestore -> {
                        _backupState.value = BackupUiState.PendingRestore(
                            archive = result.archive,
                            isLegacyPlaintext = result.isLegacyPlaintext
                        )
                    }
                    is BackupInspectionResult.Invalid -> {
                        _backupState.value = BackupUiState.Message(result.reason, isError = true)
                    }
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun decryptPendingBackup(passphrase: CharArray) {
        val pending = _backupState.value as? BackupUiState.NeedsPassphrase ?: run {
            passphrase.fill('\u0000')
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                when (val result = backupManager.decryptAndValidateEnvelope(pending.envelopeJson, passphrase)) {
                    is BackupInspectionResult.ReadyForRestore -> {
                        _backupState.value = BackupUiState.PendingRestore(
                            archive = result.archive,
                            isLegacyPlaintext = result.isLegacyPlaintext
                        )
                    }
                    is BackupInspectionResult.Invalid -> {
                        _backupState.value = pending.copy(errorMessage = result.reason)
                    }
                    is BackupInspectionResult.NeedsPassphrase -> {
                        _backupState.value = pending
                    }
                }
            } finally {
                passphrase.fill('\u0000')
                _isBusy.value = false
            }
        }
    }

    fun confirmPendingRestore() {
        val pending = _backupState.value as? BackupUiState.PendingRestore ?: return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = backupManager.restoreValidatedArchive(pending.archive)
                _backupState.value = result.fold(
                    onSuccess = { count ->
                        BackupUiState.Message("Restore complete ($count records imported).")
                    },
                    onFailure = { err ->
                        BackupUiState.Message("Restore failed: ${err.message}", isError = true)
                    }
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun dismissBackupDialog() {
        _backupState.value = BackupUiState.Idle
    }

    fun resetAllLocalData() {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                backupManager.clearAllLocalData()
                _backupState.value = BackupUiState.Message("All local records have been cleared.")
            } catch (err: Exception) {
                _backupState.value = BackupUiState.Message("Reset failed: ${err.message}", isError = true)
            } finally {
                _isBusy.value = false
            }
        }
    }

    companion object {
        const val ISLAMIC_STUDIES_COURSE_ID = "islamic_studies"
        const val ISLAMIC_STUDIES_TAG = "islamic_studies"

        val DEFAULT_DASHBOARD_SECTION_KEYS = listOf(
            "overview",
            "priority_tasks",
            "upcoming_events",
            "study",
            "habits_goals",
            "health",
            "prayer",
            "quick_capture"
        )
    }
}

class MyLifeViewModelFactory(private val app: MyLifeApplication) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MyLifeViewModel::class.java)) {
            return MyLifeViewModel(
                database = app.database,
                preferencesRepository = app.preferencesRepository,
                plannerRepository = app.plannerRepository,
                healthRepository = app.healthRepository,
                studyRepository = app.studyRepository,
                lifeModulesRepository = app.lifeModulesRepository,
                backupManager = app.backupManager,
                alarmScheduler = app.alarmScheduler,
                networkMonitor = app.networkMonitor,
                onlineGeminiClient = app.onlineGeminiClient,
                hybridAiCoordinator = app.hybridAiCoordinator
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
