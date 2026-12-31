package com.mylifeos.app.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mylifeos.app.MyLifeApplication
import com.mylifeos.app.data.backup.BackupManager
import com.mylifeos.app.data.backup.BackupValidationResult
import com.mylifeos.app.data.backup.ValidatedBackupArchive
import com.mylifeos.app.data.local.AcademicItemEntity
import com.mylifeos.app.data.local.AiActionLogEntity
import com.mylifeos.app.data.local.ExerciseEntryEntity
import com.mylifeos.app.data.local.FinanceTransactionEntity
import com.mylifeos.app.data.local.FlashcardEntity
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
    data class PendingRestore(val archive: ValidatedBackupArchive) : BackupUiState()
}

class MyLifeViewModel(
    private val database: MyLifeDatabase,
    private val preferencesRepository: UserPreferencesRepository,
    private val plannerRepository: PlannerRepository,
    private val healthRepository: HealthRepository,
    private val studyRepository: StudyRepository,
    private val lifeModulesRepository: LifeModulesRepository,
    private val backupManager: BackupManager
) : ViewModel() {

    val todayIso: String = LocalDate.now().toString()

    private fun currentTimeString(): String =
        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

    private fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID()}"

    // Preferences
    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    // Dashboard & AI logs
    val quickCaptures: StateFlow<List<QuickCaptureEntity>> = database.quickCaptureDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val aiActionLogs: StateFlow<List<AiActionLogEntity>> = database.aiActionLogDao().observeLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Planner
    val allTasks: StateFlow<List<PlannerTaskEntity>> = plannerRepository.observeAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val carryForwardCandidates: StateFlow<List<PlannerTaskEntity>> =
        plannerRepository.observeCarryForwardCandidates(todayIso)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Health
    val meals: StateFlow<List<MealEntryEntity>> = healthRepository.observeMeals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val waterToday: StateFlow<List<WaterLogEntity>> = healthRepository.observeWaterForDate(todayIso)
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

    val journalEntries: StateFlow<List<JournalEntryEntity>> = lifeModulesRepository.observeJournalEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Backup UI state
    private val _backupState = MutableStateFlow<BackupUiState>(BackupUiState.Idle)
    val backupState: StateFlow<BackupUiState> = _backupState.asStateFlow()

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

    // AI action audit log (offline-first, no embedded API key)
    fun logOfflineAiRequest(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            database.aiActionLogDao().insert(
                AiActionLogEntity(
                    userPrompt = clean,
                    proposedAction = "No AI backend configured on device. Request saved locally only.",
                    approvalStatus = "offline_pending"
                )
            )
        }
    }

    fun clearAiActionLogs() {
        viewModelScope.launch { database.aiActionLogDao().clearAll() }
    }

    // Planner actions
    fun addTask(
        title: String,
        category: String = "Personal",
        priority: String = "medium",
        dueTime: String? = null,
        isReminder: Boolean = false
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            plannerRepository.upsertTask(
                PlannerTaskEntity(
                    id = newId("task"),
                    title = clean,
                    dateIso = todayIso,
                    dueTime = dueTime?.trim()?.takeIf { it.isNotEmpty() },
                    category = category,
                    priority = priority,
                    kind = if (isReminder) "reminder" else "task",
                    exactAlarmRequested = isReminder
                )
            )
        }
    }

    fun toggleTaskDone(id: String, done: Boolean) {
        viewModelScope.launch { plannerRepository.setTaskDone(id, done) }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch { plannerRepository.deleteTaskById(id) }
    }

    fun carryForwardAllOverdue() {
        val ids = carryForwardCandidates.value.map { it.id }
        if (ids.isEmpty()) return
        viewModelScope.launch { plannerRepository.carryForward(ids, todayIso) }
    }

    // Health actions
    fun addMeal(slot: String, description: String, optionalCalories: Int? = null) {
        val clean = description.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            healthRepository.upsertMeal(
                MealEntryEntity(
                    id = newId("meal"),
                    dateIso = todayIso,
                    time = currentTimeString(),
                    slot = slot,
                    description = clean,
                    optionalCalories = optionalCalories,
                    nutritionIsEstimate = optionalCalories != null
                )
            )
        }
    }

    fun deleteMeal(id: String) {
        viewModelScope.launch { healthRepository.deleteMealById(id) }
    }

    fun addWater(amountMl: Int = 250) {
        if (amountMl <= 0) return
        viewModelScope.launch {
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

    fun addExercise(type: String, durationMinutes: Int, intensity: String = "moderate") {
        val cleanType = type.trim()
        if (cleanType.isEmpty() || durationMinutes <= 0) return
        viewModelScope.launch {
            healthRepository.upsertExercise(
                ExerciseEntryEntity(
                    id = newId("ex"),
                    dateIso = todayIso,
                    type = cleanType,
                    durationMinutes = durationMinutes,
                    intensity = intensity
                )
            )
        }
    }

    fun deleteExercise(id: String) {
        viewModelScope.launch { healthRepository.deleteExerciseById(id) }
    }

    fun addSleep(bedtime: String, wakeTime: String, durationMinutes: Int, quality: Int) {
        if (durationMinutes <= 0) return
        viewModelScope.launch {
            healthRepository.upsertSleep(
                SleepRecordEntity(
                    id = newId("sleep"),
                    dateIso = todayIso,
                    bedtime = bedtime.ifBlank { "23:00" },
                    wakeTime = wakeTime.ifBlank { "07:00" },
                    durationMinutes = durationMinutes,
                    quality = quality.coerceIn(1, 5),
                    daytimeTiredness = 2
                )
            )
        }
    }

    fun addWellbeing(mood: Int, stress: Int, energy: Int, stateLabel: String, reflection: String) {
        viewModelScope.launch {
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

    fun deleteCourse(id: String) {
        viewModelScope.launch { studyRepository.deleteCourseById(id) }
    }

    fun addStudySession(topic: String, durationMinutes: Int, mode: String = "focus") {
        if (topic.isBlank() || durationMinutes <= 0) return
        viewModelScope.launch {
            studyRepository.upsertSession(
                StudySessionEntity(
                    id = newId("ss"),
                    dateIso = todayIso,
                    topic = topic.trim(),
                    durationMinutes = durationMinutes,
                    mode = mode
                )
            )
        }
    }

    fun deleteStudySession(id: String) {
        viewModelScope.launch { studyRepository.deleteSessionById(id) }
    }

    fun addStudyNote(title: String, content: String) {
        if (title.isBlank() && content.isBlank()) return
        viewModelScope.launch {
            studyRepository.upsertNote(
                StudyNoteEntity(
                    id = newId("note"),
                    title = title.trim().ifBlank { "Untitled Note" },
                    content = content.trim(),
                    updatedAtIso = todayIso
                )
            )
        }
    }

    fun deleteStudyNote(id: String) {
        viewModelScope.launch { studyRepository.deleteNoteById(id) }
    }

    fun addAcademicItem(title: String, kind: String, dueDateIso: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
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
        viewModelScope.launch { studyRepository.setAcademicItemCompleted(id, completed) }
    }

    fun deleteAcademicItem(id: String) {
        viewModelScope.launch { studyRepository.deleteAcademicItemById(id) }
    }

    fun addFlashcard(front: String, back: String) {
        if (front.isBlank() || back.isBlank()) return
        viewModelScope.launch {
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

    fun deleteFlashcard(id: String) {
        viewModelScope.launch { studyRepository.deleteFlashcardById(id) }
    }

    fun addReadingItem(title: String, author: String, totalPages: Int, kind: String = "book") {
        if (title.isBlank()) return
        viewModelScope.launch {
            studyRepository.upsertReadingItem(
                ReadingItemEntity(
                    id = newId("read"),
                    title = title.trim(),
                    author = author.trim().takeIf { it.isNotEmpty() },
                    kind = kind,
                    status = "to_read",
                    currentPage = 0,
                    totalPages = totalPages.coerceAtLeast(1)
                )
            )
        }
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
        viewModelScope.launch {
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

    fun addLessonForStudent(student: TutoringStudentEntity) {
        viewModelScope.launch {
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

    fun markLessonPaidWithIncome(lesson: TutoringLessonEntity, studentLabel: String) {
        if (lesson.paid) return
        viewModelScope.launch {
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
        viewModelScope.launch {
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
        viewModelScope.launch { lifeModulesRepository.deleteTransaction(id) }
    }

    fun addSavingsGoal(title: String, target: Double, saved: Double = 0.0) {
        if (title.isBlank() || target <= 0.0) return
        viewModelScope.launch {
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

    fun addShoppingItem(label: String, estimatedCost: Double? = null) {
        if (label.isBlank()) return
        viewModelScope.launch {
            lifeModulesRepository.upsertShoppingItem(
                ShoppingItemEntity(
                    id = newId("shop"),
                    label = label.trim(),
                    estimatedCost = estimatedCost
                )
            )
        }
    }

    fun toggleShoppingItem(item: ShoppingItemEntity) {
        viewModelScope.launch {
            lifeModulesRepository.upsertShoppingItem(item.copy(checked = !item.checked))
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
        viewModelScope.launch {
            lifeModulesRepository.upsertJournalEntry(
                JournalEntryEntity(
                    id = newId("jrn"),
                    dateIso = todayIso,
                    kind = kind,
                    title = title.trim().ifBlank { "Reflection" },
                    body = body.trim()
                )
            )
        }
    }

    fun deleteJournalEntry(id: String) {
        viewModelScope.launch { lifeModulesRepository.deleteJournalEntry(id) }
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
        viewModelScope.launch { preferencesRepository.setAiRequireApproval(required) }
    }

    // Backup & Restore (SAF)
    fun exportBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = backupManager.writeExportToUri(context, uri)
            _backupState.value = result.fold(
                onSuccess = { bytes ->
                    BackupUiState.Message("Plaintext JSON backup exported ($bytes bytes).")
                },
                onFailure = { err ->
                    BackupUiState.Message("Export failed: ${err.message}", isError = true)
                }
            )
        }
    }

    fun inspectImportBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            when (val validation = backupManager.inspectImportUri(context, uri)) {
                is BackupValidationResult.Valid -> {
                    _backupState.value = BackupUiState.PendingRestore(validation.archive)
                }
                is BackupValidationResult.Invalid -> {
                    _backupState.value = BackupUiState.Message(validation.reason, isError = true)
                }
            }
        }
    }

    fun confirmPendingRestore() {
        val pending = _backupState.value as? BackupUiState.PendingRestore ?: return
        viewModelScope.launch {
            val result = backupManager.restoreValidatedArchive(pending.archive)
            _backupState.value = result.fold(
                onSuccess = { count ->
                    BackupUiState.Message("Restore complete ($count records imported).")
                },
                onFailure = { err ->
                    BackupUiState.Message("Restore failed: ${err.message}", isError = true)
                }
            )
        }
    }

    fun dismissBackupDialog() {
        _backupState.value = BackupUiState.Idle
    }

    fun resetAllLocalData() {
        viewModelScope.launch {
            backupManager.clearAllLocalData()
            _backupState.value = BackupUiState.Message("All local records have been cleared.")
        }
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
                backupManager = app.backupManager
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
