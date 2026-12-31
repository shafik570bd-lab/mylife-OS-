package com.mylifeos.app.data.repository

import com.mylifeos.app.data.local.AcademicItemEntity
import com.mylifeos.app.data.local.ExerciseDao
import com.mylifeos.app.data.local.ExerciseEntryEntity
import com.mylifeos.app.data.local.FinanceTransactionEntity
import com.mylifeos.app.data.local.FlashcardEntity
import com.mylifeos.app.data.local.GoalMilestoneDao
import com.mylifeos.app.data.local.GoalMilestoneEntity
import com.mylifeos.app.data.local.HabitEntity
import com.mylifeos.app.data.local.JournalEntryEntity
import com.mylifeos.app.data.local.LifeGoalEntity
import com.mylifeos.app.data.local.LifeModulesDao
import com.mylifeos.app.data.local.MealDao
import com.mylifeos.app.data.local.MealEntryEntity
import com.mylifeos.app.data.local.PhysicalHealthDao
import com.mylifeos.app.data.local.PhysicalHealthRecordEntity
import com.mylifeos.app.data.local.PlannerTaskDao
import com.mylifeos.app.data.local.PlannerTaskEntity
import com.mylifeos.app.data.local.PrayerLogEntity
import com.mylifeos.app.data.local.ReadingItemEntity
import com.mylifeos.app.data.local.ResearchStageEntity
import com.mylifeos.app.data.local.RoutineDao
import com.mylifeos.app.data.local.RoutineEntity
import com.mylifeos.app.data.local.RoutineStepEntity
import com.mylifeos.app.data.local.SavingsGoalEntity
import com.mylifeos.app.data.local.ShoppingItemEntity
import com.mylifeos.app.data.local.SleepDao
import com.mylifeos.app.data.local.SleepRecordEntity
import com.mylifeos.app.data.local.StudyCourseEntity
import com.mylifeos.app.data.local.StudyDao
import com.mylifeos.app.data.local.StudyNoteEntity
import com.mylifeos.app.data.local.StudySessionEntity
import com.mylifeos.app.data.local.TutoringLessonEntity
import com.mylifeos.app.data.local.TutoringStudentEntity
import com.mylifeos.app.data.local.WaterLogDao
import com.mylifeos.app.data.local.WaterLogEntity
import com.mylifeos.app.data.local.WellbeingCheckInEntity
import com.mylifeos.app.data.local.WellbeingDao
import kotlinx.coroutines.flow.Flow

class PlannerRepository(
    private val taskDao: PlannerTaskDao,
    private val routineDao: RoutineDao,
    private val milestoneDao: GoalMilestoneDao
) {
    fun observeAllTasks(): Flow<List<PlannerTaskEntity>> = taskDao.observeAll()
    fun observeTasksForDate(dateIso: String): Flow<List<PlannerTaskEntity>> = taskDao.observeForDate(dateIso)
    fun observeTasksForRange(startIso: String, endIso: String): Flow<List<PlannerTaskEntity>> =
        taskDao.observeForDateRange(startIso, endIso)
    fun observeTasksByStatus(done: Boolean): Flow<List<PlannerTaskEntity>> = taskDao.observeByStatus(done)
    fun searchTasks(query: String): Flow<List<PlannerTaskEntity>> = taskDao.search(query.trim())
    fun observeCarryForwardCandidates(beforeDate: String): Flow<List<PlannerTaskEntity>> =
        taskDao.observeCarryForwardCandidates(beforeDate)
    fun observeRoutines(): Flow<List<RoutineEntity>> = routineDao.observeRoutines()
    fun observeRoutineSteps(routineId: String): Flow<List<RoutineStepEntity>> = routineDao.observeSteps(routineId)
    fun observeMilestones(): Flow<List<GoalMilestoneEntity>> = milestoneDao.observeAll()

    suspend fun getTaskById(id: String): PlannerTaskEntity? = taskDao.getById(id)
    suspend fun getActiveReminders(): List<PlannerTaskEntity> = taskDao.getActiveReminders()

    suspend fun upsertTask(task: PlannerTaskEntity) {
        require(task.id.isNotBlank()) { "Task id cannot be blank." }
        require(task.title.isNotBlank()) { "Task title cannot be blank." }
        taskDao.upsert(task.copy(title = task.title.trim(), updatedAtEpochMs = System.currentTimeMillis()))
    }

    suspend fun setTaskDone(id: String, done: Boolean) {
        require(id.isNotBlank()) { "Task id cannot be blank." }
        taskDao.setDone(id, done)
    }

    suspend fun deleteTaskById(id: String) = taskDao.deleteById(id)

    suspend fun carryForward(ids: List<String>, targetDate: String) {
        if (ids.isNotEmpty()) taskDao.carryForward(ids, targetDate)
    }

    suspend fun upsertRoutine(routine: RoutineEntity, steps: List<RoutineStepEntity>) {
        require(routine.name.isNotBlank()) { "Routine name cannot be blank." }
        routineDao.upsertRoutineWithSteps(routine.copy(name = routine.name.trim()), steps)
    }

    suspend fun deleteRoutineById(id: String) = routineDao.deleteRoutineById(id)
    suspend fun upsertMilestone(node: GoalMilestoneEntity) {
        require(node.title.isNotBlank()) { "Milestone title cannot be blank." }
        milestoneDao.upsert(node.copy(title = node.title.trim()))
    }
    suspend fun updateMilestoneStatus(id: String, status: String) = milestoneDao.updateStatus(id, status)
    suspend fun deleteMilestoneById(id: String) = milestoneDao.deleteById(id)
}

class HealthRepository(
    private val mealDao: MealDao,
    private val waterLogDao: WaterLogDao,
    private val exerciseDao: ExerciseDao,
    private val physicalHealthDao: PhysicalHealthDao,
    private val wellbeingDao: WellbeingDao,
    private val sleepDao: SleepDao
) {
    fun observeMeals(): Flow<List<MealEntryEntity>> = mealDao.observeAll()
    fun observeMealsForDate(dateIso: String): Flow<List<MealEntryEntity>> = mealDao.observeForDate(dateIso)
    fun searchMeals(query: String): Flow<List<MealEntryEntity>> = mealDao.search(query.trim())
    fun observeWaterForDate(dateIso: String): Flow<List<WaterLogEntity>> = waterLogDao.observeForDate(dateIso)
    fun observeAllWater(): Flow<List<WaterLogEntity>> = waterLogDao.observeAll()
    fun observeExercises(): Flow<List<ExerciseEntryEntity>> = exerciseDao.observeAll()
    fun observePhysicalHealth(): Flow<List<PhysicalHealthRecordEntity>> = physicalHealthDao.observeAll()
    fun searchPhysicalHealth(query: String): Flow<List<PhysicalHealthRecordEntity>> = physicalHealthDao.search(query.trim())
    fun observeWellbeing(): Flow<List<WellbeingCheckInEntity>> = wellbeingDao.observeAll()
    fun observeSleep(): Flow<List<SleepRecordEntity>> = sleepDao.observeAll()

    suspend fun upsertMeal(entry: MealEntryEntity) {
        require(entry.description.isNotBlank()) { "Meal description cannot be blank." }
        mealDao.upsert(entry.copy(description = entry.description.trim()))
    }
    suspend fun deleteMealById(id: String) = mealDao.deleteById(id)

    suspend fun upsertWater(entry: WaterLogEntity) {
        require(entry.amountMl > 0) { "Water amount must be greater than 0 ml." }
        waterLogDao.upsert(entry)
    }
    suspend fun deleteWaterById(id: String) = waterLogDao.deleteById(id)

    suspend fun upsertExercise(entry: ExerciseEntryEntity) {
        require(entry.type.isNotBlank()) { "Exercise type cannot be blank." }
        require(entry.durationMinutes > 0) { "Exercise duration must be positive." }
        exerciseDao.upsert(entry.copy(type = entry.type.trim()))
    }
    suspend fun deleteExerciseById(id: String) = exerciseDao.deleteById(id)

    suspend fun upsertPhysicalHealth(entry: PhysicalHealthRecordEntity) {
        require(entry.title.isNotBlank()) { "Health record title cannot be blank." }
        physicalHealthDao.upsert(entry.copy(title = entry.title.trim()))
    }
    suspend fun deletePhysicalHealthById(id: String) = physicalHealthDao.deleteById(id)

    suspend fun upsertWellbeing(entry: WellbeingCheckInEntity) {
        wellbeingDao.upsert(
            entry.copy(
                mood = entry.mood.coerceIn(1, 5),
                stress = entry.stress.coerceIn(1, 5),
                motivation = entry.motivation.coerceIn(1, 5),
                energy = entry.energy.coerceIn(1, 5)
            )
        )
    }
    suspend fun deleteWellbeingById(id: String) = wellbeingDao.deleteById(id)

    suspend fun upsertSleep(entry: SleepRecordEntity) {
        require(entry.durationMinutes > 0) { "Sleep duration must be positive." }
        sleepDao.upsert(entry.copy(quality = entry.quality.coerceIn(1, 5)))
    }
    suspend fun deleteSleepById(id: String) = sleepDao.deleteById(id)
}

class StudyRepository(private val studyDao: StudyDao) {
    fun observeCourses(): Flow<List<StudyCourseEntity>> = studyDao.observeCourses()
    fun searchCourses(query: String): Flow<List<StudyCourseEntity>> = studyDao.searchCourses(query.trim())
    fun observeSessions(): Flow<List<StudySessionEntity>> = studyDao.observeSessions()
    fun observeSessionsForCourse(courseId: String): Flow<List<StudySessionEntity>> =
        studyDao.observeSessionsForCourse(courseId)
    fun observeNotes(): Flow<List<StudyNoteEntity>> = studyDao.observeNotes()
    fun searchNotes(query: String): Flow<List<StudyNoteEntity>> = studyDao.searchNotes(query.trim())
    fun observeAcademicItems(): Flow<List<AcademicItemEntity>> = studyDao.observeAcademicItems()
    fun observeAllFlashcards(): Flow<List<FlashcardEntity>> = studyDao.observeAllFlashcards()
    fun observeDueFlashcards(todayIso: String): Flow<List<FlashcardEntity>> =
        studyDao.observeDueFlashcards(todayIso)
    fun observeReadingItems(): Flow<List<ReadingItemEntity>> = studyDao.observeReadingItems()
    fun searchReadingItems(query: String): Flow<List<ReadingItemEntity>> = studyDao.searchReadingItems(query.trim())
    fun observeResearchStages(): Flow<List<ResearchStageEntity>> = studyDao.observeResearchStages()

    suspend fun upsertCourse(course: StudyCourseEntity) {
        require(course.title.isNotBlank()) { "Course title cannot be blank." }
        studyDao.upsertCourse(course.copy(title = course.title.trim()))
    }
    suspend fun deleteCourseById(id: String) = studyDao.deleteCourseById(id)

    suspend fun upsertSession(session: StudySessionEntity) {
        require(session.topic.isNotBlank()) { "Study topic cannot be blank." }
        require(session.durationMinutes > 0) { "Study duration must be positive." }
        studyDao.upsertSession(session.copy(topic = session.topic.trim()))
    }
    suspend fun deleteSessionById(id: String) = studyDao.deleteSessionById(id)

    suspend fun upsertNote(note: StudyNoteEntity) {
        require(note.title.isNotBlank() || note.content.isNotBlank()) { "Study note cannot be empty." }
        studyDao.upsertNote(note)
    }
    suspend fun deleteNoteById(id: String) = studyDao.deleteNoteById(id)

    suspend fun upsertAcademicItem(item: AcademicItemEntity) {
        require(item.title.isNotBlank()) { "Academic item title cannot be blank." }
        studyDao.upsertAcademicItem(item.copy(title = item.title.trim()))
    }
    suspend fun setAcademicItemCompleted(id: String, completed: Boolean) =
        studyDao.setAcademicItemCompleted(id, completed)
    suspend fun deleteAcademicItemById(id: String) = studyDao.deleteAcademicItemById(id)

    suspend fun upsertFlashcard(card: FlashcardEntity) {
        require(card.front.isNotBlank() && card.back.isNotBlank()) { "Flashcard front and back are required." }
        studyDao.upsertFlashcard(card.copy(intervalDays = card.intervalDays.coerceAtLeast(1)))
    }
    suspend fun deleteFlashcardById(id: String) = studyDao.deleteFlashcardById(id)

    suspend fun upsertReadingItem(item: ReadingItemEntity) {
        require(item.title.isNotBlank()) { "Reading item title cannot be blank." }
        val total = item.totalPages.coerceAtLeast(1)
        studyDao.upsertReadingItem(item.copy(totalPages = total, currentPage = item.currentPage.coerceIn(0, total)))
    }
    suspend fun updateReadingProgress(id: String, currentPage: Int, status: String) =
        studyDao.updateReadingProgress(id, currentPage.coerceAtLeast(0), status)
    suspend fun deleteReadingItemById(id: String) = studyDao.deleteReadingItemById(id)

    suspend fun upsertResearchStage(stage: ResearchStageEntity) {
        require(stage.title.isNotBlank()) { "Research stage title cannot be blank." }
        studyDao.upsertResearchStage(stage.copy(title = stage.title.trim()))
    }
    suspend fun updateResearchStageStatus(id: String, status: String) =
        studyDao.updateResearchStageStatus(id, status)
    suspend fun deleteResearchStageById(id: String) = studyDao.deleteResearchStageById(id)
}

class LifeModulesRepository(private val dao: LifeModulesDao) {
    fun observeStudents(): Flow<List<TutoringStudentEntity>> = dao.observeStudents()
    fun observeLessons(): Flow<List<TutoringLessonEntity>> = dao.observeLessons()
    fun observeLessonsForStudent(studentId: String): Flow<List<TutoringLessonEntity>> =
        dao.observeLessonsForStudent(studentId)
    fun observeTransactions(): Flow<List<FinanceTransactionEntity>> = dao.observeTransactions()
    fun searchTransactions(query: String): Flow<List<FinanceTransactionEntity>> =
        dao.searchTransactions(query.trim())
    fun observeSavingsGoals(): Flow<List<SavingsGoalEntity>> = dao.observeSavingsGoals()
    fun observeShoppingItems(): Flow<List<ShoppingItemEntity>> = dao.observeShoppingItems()
    fun observeLifeGoals(): Flow<List<LifeGoalEntity>> = dao.observeLifeGoals()
    fun observeHabits(): Flow<List<HabitEntity>> = dao.observeHabits()
    fun observePrayerLogsForDate(dateIso: String): Flow<List<PrayerLogEntity>> =
        dao.observePrayerLogsForDate(dateIso)
    fun observeAllPrayerLogs(): Flow<List<PrayerLogEntity>> = dao.observeAllPrayerLogs()
    fun observeJournalEntries(): Flow<List<JournalEntryEntity>> = dao.observeJournalEntries()
    fun searchJournalEntries(query: String): Flow<List<JournalEntryEntity>> =
        dao.searchJournalEntries(query.trim())

    suspend fun upsertStudent(student: TutoringStudentEntity) {
        require(student.label.isNotBlank() && student.subject.isNotBlank()) { "Student label and subject are required." }
        require(student.ratePerLesson >= 0.0) { "Lesson rate cannot be negative." }
        dao.upsertStudent(student.copy(label = student.label.trim(), subject = student.subject.trim()))
    }
    suspend fun deleteStudentAndLessons(id: String) = dao.deleteStudentAndLessons(id)

    suspend fun upsertLesson(lesson: TutoringLessonEntity) {
        require(lesson.amount >= 0.0) { "Lesson amount cannot be negative." }
        dao.upsertLesson(lesson)
    }
    suspend fun setLessonPaid(id: String, paid: Boolean) = dao.setLessonPaid(id, paid)
    suspend fun setLessonAttended(id: String, attended: Boolean) = dao.setLessonAttended(id, attended)
    suspend fun deleteLessonById(id: String) = dao.deleteLessonById(id)

    suspend fun recordTutoringPaymentAndIncome(
        lessonId: String,
        incomeEntry: FinanceTransactionEntity
    ) {
        require(incomeEntry.amount >= 0.0) { "Payment amount cannot be negative." }
        dao.recordTutoringPaymentAndIncome(lessonId, incomeEntry)
    }

    suspend fun upsertTransaction(tx: FinanceTransactionEntity) {
        require(tx.description.isNotBlank()) { "Transaction description cannot be blank." }
        require(tx.amount > 0.0) { "Transaction amount must be positive." }
        require(tx.kind == "income" || tx.kind == "expense") { "Transaction kind must be income or expense." }
        dao.upsertTransaction(tx.copy(description = tx.description.trim()))
    }
    suspend fun deleteTransaction(id: String) = dao.deleteTransaction(id)

    suspend fun upsertSavingsGoal(goal: SavingsGoalEntity) {
        require(goal.title.isNotBlank()) { "Savings goal title cannot be blank." }
        require(goal.targetAmount > 0.0) { "Target amount must be positive." }
        dao.upsertSavingsGoal(goal.copy(savedAmount = goal.savedAmount.coerceAtLeast(0.0)))
    }
    suspend fun deleteSavingsGoalById(id: String) = dao.deleteSavingsGoalById(id)

    suspend fun upsertShoppingItem(item: ShoppingItemEntity) {
        require(item.label.isNotBlank()) { "Shopping item label cannot be blank." }
        dao.upsertShoppingItem(item.copy(label = item.label.trim()))
    }
    suspend fun setShoppingItemChecked(id: String, checked: Boolean) = dao.setShoppingItemChecked(id, checked)
    suspend fun deleteShoppingItem(id: String) = dao.deleteShoppingItem(id)

    suspend fun upsertLifeGoal(goal: LifeGoalEntity) {
        require(goal.title.isNotBlank()) { "Goal title cannot be blank." }
        dao.upsertLifeGoal(goal.copy(title = goal.title.trim(), progressPct = goal.progressPct.coerceIn(0, 100)))
    }
    suspend fun updateLifeGoalProgress(id: String, pct: Int) =
        dao.updateLifeGoalProgress(id, pct.coerceIn(0, 100))
    suspend fun deleteLifeGoal(id: String) = dao.deleteLifeGoal(id)

    suspend fun upsertHabit(habit: HabitEntity) {
        require(habit.name.isNotBlank()) { "Habit name cannot be blank." }
        dao.upsertHabit(habit.copy(name = habit.name.trim()))
    }
    suspend fun deleteHabit(id: String) = dao.deleteHabit(id)

    suspend fun upsertPrayerLog(log: PrayerLogEntity) = dao.upsertPrayerLog(log)

    suspend fun upsertJournalEntry(entry: JournalEntryEntity) {
        require(entry.title.isNotBlank() || entry.body.isNotBlank()) { "Journal entry cannot be empty." }
        dao.upsertJournalEntry(entry)
    }
    suspend fun deleteJournalEntry(id: String) = dao.deleteJournalEntry(id)
}
