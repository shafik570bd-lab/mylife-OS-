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
    fun observeCarryForwardCandidates(beforeDate: String): Flow<List<PlannerTaskEntity>> =
        taskDao.observeCarryForwardCandidates(beforeDate)
    fun observeRoutines(): Flow<List<RoutineEntity>> = routineDao.observeRoutines()
    fun observeMilestones(): Flow<List<GoalMilestoneEntity>> = milestoneDao.observeAll()

    suspend fun getActiveReminders(): List<PlannerTaskEntity> = taskDao.getActiveReminders()
    suspend fun upsertTask(task: PlannerTaskEntity) = taskDao.upsert(task)
    suspend fun setTaskDone(id: String, done: Boolean) = taskDao.setDone(id, done)
    suspend fun deleteTaskById(id: String) = taskDao.deleteById(id)
    suspend fun carryForward(ids: List<String>, targetDate: String) {
        if (ids.isNotEmpty()) taskDao.carryForward(ids, targetDate)
    }

    suspend fun upsertRoutine(routine: RoutineEntity, steps: List<RoutineStepEntity>) {
        routineDao.upsertRoutine(routine)
        if (steps.isNotEmpty()) routineDao.upsertSteps(steps)
    }

    suspend fun deleteRoutineById(id: String) = routineDao.deleteRoutineById(id)
    suspend fun upsertMilestone(node: GoalMilestoneEntity) = milestoneDao.upsert(node)
    suspend fun deleteMilestone(node: GoalMilestoneEntity) = milestoneDao.delete(node)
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
    fun observeWaterForDate(dateIso: String): Flow<List<WaterLogEntity>> = waterLogDao.observeForDate(dateIso)
    fun observeAllWater(): Flow<List<WaterLogEntity>> = waterLogDao.observeAll()
    fun observeExercises(): Flow<List<ExerciseEntryEntity>> = exerciseDao.observeAll()
    fun observePhysicalHealth(): Flow<List<PhysicalHealthRecordEntity>> = physicalHealthDao.observeAll()
    fun observeWellbeing(): Flow<List<WellbeingCheckInEntity>> = wellbeingDao.observeAll()
    fun observeSleep(): Flow<List<SleepRecordEntity>> = sleepDao.observeAll()

    suspend fun upsertMeal(entry: MealEntryEntity) = mealDao.upsert(entry)
    suspend fun deleteMealById(id: String) = mealDao.deleteById(id)

    suspend fun upsertWater(entry: WaterLogEntity) = waterLogDao.upsert(entry)
    suspend fun deleteWaterById(id: String) = waterLogDao.deleteById(id)

    suspend fun upsertExercise(entry: ExerciseEntryEntity) = exerciseDao.upsert(entry)
    suspend fun deleteExerciseById(id: String) = exerciseDao.deleteById(id)

    suspend fun upsertPhysicalHealth(entry: PhysicalHealthRecordEntity) = physicalHealthDao.upsert(entry)
    suspend fun deletePhysicalHealthById(id: String) = physicalHealthDao.deleteById(id)

    suspend fun upsertWellbeing(entry: WellbeingCheckInEntity) = wellbeingDao.upsert(entry)
    suspend fun deleteWellbeingById(id: String) = wellbeingDao.deleteById(id)

    suspend fun upsertSleep(entry: SleepRecordEntity) = sleepDao.upsert(entry)
    suspend fun deleteSleepById(id: String) = sleepDao.deleteById(id)
}

class StudyRepository(private val studyDao: StudyDao) {
    fun observeCourses(): Flow<List<StudyCourseEntity>> = studyDao.observeCourses()
    fun observeSessions(): Flow<List<StudySessionEntity>> = studyDao.observeSessions()
    fun observeNotes(): Flow<List<StudyNoteEntity>> = studyDao.observeNotes()
    fun observeAcademicItems(): Flow<List<AcademicItemEntity>> = studyDao.observeAcademicItems()
    fun observeAllFlashcards(): Flow<List<FlashcardEntity>> = studyDao.observeAllFlashcards()
    fun observeDueFlashcards(todayIso: String): Flow<List<FlashcardEntity>> =
        studyDao.observeDueFlashcards(todayIso)
    fun observeReadingItems(): Flow<List<ReadingItemEntity>> = studyDao.observeReadingItems()
    fun observeResearchStages(): Flow<List<ResearchStageEntity>> = studyDao.observeResearchStages()

    suspend fun upsertCourse(course: StudyCourseEntity) = studyDao.upsertCourse(course)
    suspend fun deleteCourseById(id: String) = studyDao.deleteCourseById(id)

    suspend fun upsertSession(session: StudySessionEntity) = studyDao.upsertSession(session)
    suspend fun deleteSessionById(id: String) = studyDao.deleteSessionById(id)

    suspend fun upsertNote(note: StudyNoteEntity) = studyDao.upsertNote(note)
    suspend fun deleteNoteById(id: String) = studyDao.deleteNoteById(id)

    suspend fun upsertAcademicItem(item: AcademicItemEntity) = studyDao.upsertAcademicItem(item)
    suspend fun setAcademicItemCompleted(id: String, completed: Boolean) =
        studyDao.setAcademicItemCompleted(id, completed)
    suspend fun deleteAcademicItemById(id: String) = studyDao.deleteAcademicItemById(id)

    suspend fun upsertFlashcard(card: FlashcardEntity) = studyDao.upsertFlashcard(card)
    suspend fun deleteFlashcardById(id: String) = studyDao.deleteFlashcardById(id)

    suspend fun upsertReadingItem(item: ReadingItemEntity) = studyDao.upsertReadingItem(item)
    suspend fun updateReadingProgress(id: String, currentPage: Int, status: String) =
        studyDao.updateReadingProgress(id, currentPage, status)
    suspend fun deleteReadingItemById(id: String) = studyDao.deleteReadingItemById(id)

    suspend fun upsertResearchStage(stage: ResearchStageEntity) = studyDao.upsertResearchStage(stage)
    suspend fun updateResearchStageStatus(id: String, status: String) =
        studyDao.updateResearchStageStatus(id, status)
    suspend fun deleteResearchStageById(id: String) = studyDao.deleteResearchStageById(id)
}

class LifeModulesRepository(private val dao: LifeModulesDao) {
    fun observeStudents(): Flow<List<TutoringStudentEntity>> = dao.observeStudents()
    fun observeLessons(): Flow<List<TutoringLessonEntity>> = dao.observeLessons()
    fun observeTransactions(): Flow<List<FinanceTransactionEntity>> = dao.observeTransactions()
    fun observeSavingsGoals(): Flow<List<SavingsGoalEntity>> = dao.observeSavingsGoals()
    fun observeShoppingItems(): Flow<List<ShoppingItemEntity>> = dao.observeShoppingItems()
    fun observeLifeGoals(): Flow<List<LifeGoalEntity>> = dao.observeLifeGoals()
    fun observeHabits(): Flow<List<HabitEntity>> = dao.observeHabits()
    fun observePrayerLogsForDate(dateIso: String): Flow<List<PrayerLogEntity>> =
        dao.observePrayerLogsForDate(dateIso)
    fun observeJournalEntries(): Flow<List<JournalEntryEntity>> = dao.observeJournalEntries()

    suspend fun upsertStudent(student: TutoringStudentEntity) = dao.upsertStudent(student)
    suspend fun deleteStudent(id: String) = dao.deleteStudent(id)
    suspend fun upsertLesson(lesson: TutoringLessonEntity) = dao.upsertLesson(lesson)
    suspend fun setLessonPaid(id: String, paid: Boolean) = dao.setLessonPaid(id, paid)
    suspend fun deleteLessonById(id: String) = dao.deleteLessonById(id)

    suspend fun recordTutoringPaymentAndIncome(
        lessonId: String,
        incomeEntry: FinanceTransactionEntity
    ) = dao.recordTutoringPaymentAndIncome(lessonId, incomeEntry)

    suspend fun upsertTransaction(tx: FinanceTransactionEntity) = dao.upsertTransaction(tx)
    suspend fun deleteTransaction(id: String) = dao.deleteTransaction(id)

    suspend fun upsertSavingsGoal(goal: SavingsGoalEntity) = dao.upsertSavingsGoal(goal)
    suspend fun deleteSavingsGoalById(id: String) = dao.deleteSavingsGoalById(id)

    suspend fun upsertShoppingItem(item: ShoppingItemEntity) = dao.upsertShoppingItem(item)
    suspend fun deleteShoppingItem(id: String) = dao.deleteShoppingItem(id)

    suspend fun upsertLifeGoal(goal: LifeGoalEntity) = dao.upsertLifeGoal(goal)
    suspend fun updateLifeGoalProgress(id: String, pct: Int) =
        dao.updateLifeGoalProgress(id, pct.coerceIn(0, 100))
    suspend fun deleteLifeGoal(id: String) = dao.deleteLifeGoal(id)

    suspend fun upsertHabit(habit: HabitEntity) = dao.upsertHabit(habit)
    suspend fun deleteHabit(id: String) = dao.deleteHabit(id)

    suspend fun upsertPrayerLog(log: PrayerLogEntity) = dao.upsertPrayerLog(log)

    suspend fun upsertJournalEntry(entry: JournalEntryEntity) = dao.upsertJournalEntry(entry)
    suspend fun deleteJournalEntry(id: String) = dao.deleteJournalEntry(id)
}
