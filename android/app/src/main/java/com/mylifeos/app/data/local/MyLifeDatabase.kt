package com.mylifeos.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DashboardSectionEntity::class,
        QuickCaptureEntity::class,
        AiActionLogEntity::class,
        PlannerTaskEntity::class,
        RoutineEntity::class,
        RoutineStepEntity::class,
        GoalMilestoneEntity::class,
        MealEntryEntity::class,
        WaterLogEntity::class,
        ExerciseEntryEntity::class,
        PhysicalHealthRecordEntity::class,
        WellbeingCheckInEntity::class,
        SleepRecordEntity::class,
        StudyCourseEntity::class,
        StudySessionEntity::class,
        StudyNoteEntity::class,
        AcademicItemEntity::class,
        FlashcardEntity::class,
        ReadingItemEntity::class,
        ResearchStageEntity::class,
        TutoringStudentEntity::class,
        TutoringLessonEntity::class,
        FinanceTransactionEntity::class,
        SavingsGoalEntity::class,
        ShoppingItemEntity::class,
        LifeGoalEntity::class,
        HabitEntity::class,
        PrayerLogEntity::class,
        JournalEntryEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class MyLifeDatabase : RoomDatabase() {
    abstract fun dashboardSectionDao(): DashboardSectionDao
    abstract fun quickCaptureDao(): QuickCaptureDao
    abstract fun aiActionLogDao(): AiActionLogDao
    abstract fun plannerTaskDao(): PlannerTaskDao
    abstract fun routineDao(): RoutineDao
    abstract fun goalMilestoneDao(): GoalMilestoneDao
    abstract fun mealDao(): MealDao
    abstract fun waterLogDao(): WaterLogDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun physicalHealthDao(): PhysicalHealthDao
    abstract fun wellbeingDao(): WellbeingDao
    abstract fun sleepDao(): SleepDao
    abstract fun studyDao(): StudyDao
    abstract fun lifeModulesDao(): LifeModulesDao

    companion object {
        const val DATABASE_NAME = "mylife_os.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `planner_tasks` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `dueTime` TEXT,
                        `durationMinutes` INTEGER,
                        `category` TEXT NOT NULL,
                        `priority` TEXT NOT NULL,
                        `done` INTEGER NOT NULL,
                        `kind` TEXT NOT NULL,
                        `recurrence` TEXT NOT NULL,
                        `notes` TEXT,
                        `routineId` TEXT,
                        `carriedFromDate` TEXT,
                        `exactAlarmRequested` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_planner_tasks_dateIso` ON `planner_tasks` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_planner_tasks_routineId` ON `planner_tasks` (`routineId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `routines` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `recurrence` TEXT NOT NULL,
                        `active` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `routine_steps` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `routineId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `startTime` TEXT NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        FOREIGN KEY(`routineId`) REFERENCES `routines`(`id`) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_routine_steps_routineId` ON `routine_steps` (`routineId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `goal_milestones` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `level` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `periodLabel` TEXT NOT NULL,
                        `parentId` TEXT,
                        `category` TEXT NOT NULL,
                        `status` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_milestones_level` ON `goal_milestones` (`level`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_milestones_parentId` ON `goal_milestones` (`parentId`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `meal_entries` (`id` TEXT NOT NULL PRIMARY KEY, `dateIso` TEXT NOT NULL, `time` TEXT NOT NULL, `slot` TEXT NOT NULL, `description` TEXT NOT NULL, `portion` TEXT, `optionalCalories` INTEGER, `optionalProteinG` INTEGER, `nutritionIsEstimate` INTEGER NOT NULL, `photoUri` TEXT, `notes` TEXT)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_meal_entries_dateIso` ON `meal_entries` (`dateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `water_logs` (`id` TEXT NOT NULL PRIMARY KEY, `dateIso` TEXT NOT NULL, `time` TEXT NOT NULL, `amountMl` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_water_logs_dateIso` ON `water_logs` (`dateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `exercise_entries` (`id` TEXT NOT NULL PRIMARY KEY, `dateIso` TEXT NOT NULL, `type` TEXT NOT NULL, `customName` TEXT, `durationMinutes` INTEGER NOT NULL, `distanceKm` REAL, `intensity` TEXT NOT NULL, `notes` TEXT)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_entries_dateIso` ON `exercise_entries` (`dateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `physical_health_records` (`id` TEXT NOT NULL PRIMARY KEY, `kind` TEXT NOT NULL, `title` TEXT NOT NULL, `startDateIso` TEXT NOT NULL, `endDateIso` TEXT, `selfReportedSeverity` INTEGER, `weightKg` REAL, `observations` TEXT, `recoveryNotes` TEXT)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_physical_health_records_startDateIso` ON `physical_health_records` (`startDateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `wellbeing_checkins` (`id` TEXT NOT NULL PRIMARY KEY, `dateIso` TEXT NOT NULL, `mood` INTEGER NOT NULL, `stress` INTEGER NOT NULL, `motivation` INTEGER NOT NULL, `energy` INTEGER NOT NULL, `emotionalState` TEXT NOT NULL, `reflection` TEXT)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_wellbeing_checkins_dateIso` ON `wellbeing_checkins` (`dateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `sleep_records` (`id` TEXT NOT NULL PRIMARY KEY, `dateIso` TEXT NOT NULL, `bedtime` TEXT NOT NULL, `wakeTime` TEXT NOT NULL, `durationMinutes` INTEGER NOT NULL, `quality` INTEGER NOT NULL, `daytimeTiredness` INTEGER NOT NULL, `isRestDay` INTEGER NOT NULL, `notes` TEXT)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sleep_records_dateIso` ON `sleep_records` (`dateIso`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `study_courses` (`id` TEXT NOT NULL PRIMARY KEY, `code` TEXT NOT NULL, `title` TEXT NOT NULL, `semester` TEXT NOT NULL, `instructor` TEXT)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `study_sessions` (`id` TEXT NOT NULL PRIMARY KEY, `dateIso` TEXT NOT NULL, `courseId` TEXT, `topic` TEXT NOT NULL, `durationMinutes` INTEGER NOT NULL, `mode` TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_sessions_dateIso` ON `study_sessions` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_sessions_courseId` ON `study_sessions` (`courseId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `study_notes` (`id` TEXT NOT NULL PRIMARY KEY, `courseId` TEXT, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `updatedAtIso` TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_notes_courseId` ON `study_notes` (`courseId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `academic_items` (`id` TEXT NOT NULL PRIMARY KEY, `courseId` TEXT, `kind` TEXT NOT NULL, `title` TEXT NOT NULL, `dueDateIso` TEXT NOT NULL, `completed` INTEGER NOT NULL, `notes` TEXT)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_academic_items_dueDateIso` ON `academic_items` (`dueDateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `flashcards` (`id` TEXT NOT NULL PRIMARY KEY, `courseId` TEXT, `front` TEXT NOT NULL, `back` TEXT NOT NULL, `intervalDays` INTEGER NOT NULL, `easeFactor` REAL NOT NULL, `nextReviewDateIso` TEXT NOT NULL, `reviewCount` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_flashcards_nextReviewDateIso` ON `flashcards` (`nextReviewDateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `reading_items` (`id` TEXT NOT NULL PRIMARY KEY, `title` TEXT NOT NULL, `author` TEXT, `kind` TEXT NOT NULL, `status` TEXT NOT NULL, `currentPage` INTEGER NOT NULL, `totalPages` INTEGER NOT NULL, `notes` TEXT)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `research_stages` (`id` TEXT NOT NULL PRIMARY KEY, `level` TEXT NOT NULL, `title` TEXT NOT NULL, `targetPeriod` TEXT NOT NULL, `milestoneSummary` TEXT NOT NULL, `status` TEXT NOT NULL)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `tutoring_students` (`id` TEXT NOT NULL PRIMARY KEY, `label` TEXT NOT NULL, `subject` TEXT NOT NULL, `scheduleNote` TEXT NOT NULL, `ratePerLesson` REAL NOT NULL, `homeworkNote` TEXT, `progressNote` TEXT)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `tutoring_lessons` (`id` TEXT NOT NULL PRIMARY KEY, `studentId` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `attended` INTEGER NOT NULL, `paid` INTEGER NOT NULL, `amount` REAL NOT NULL, `prepNote` TEXT)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tutoring_lessons_studentId` ON `tutoring_lessons` (`studentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tutoring_lessons_dateIso` ON `tutoring_lessons` (`dateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `finance_transactions` (`id` TEXT NOT NULL PRIMARY KEY, `dateIso` TEXT NOT NULL, `kind` TEXT NOT NULL, `category` TEXT NOT NULL, `description` TEXT NOT NULL, `amount` REAL NOT NULL, `source` TEXT)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_transactions_dateIso` ON `finance_transactions` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_transactions_kind` ON `finance_transactions` (`kind`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `savings_goals` (`id` TEXT NOT NULL PRIMARY KEY, `title` TEXT NOT NULL, `targetAmount` REAL NOT NULL, `savedAmount` REAL NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `shopping_items` (`id` TEXT NOT NULL PRIMARY KEY, `label` TEXT NOT NULL, `estimatedCost` REAL, `checked` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `life_goals` (`id` TEXT NOT NULL PRIMARY KEY, `horizon` TEXT NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `progressPct` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_life_goals_horizon` ON `life_goals` (`horizon`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `habits` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `schedule` TEXT NOT NULL, `completedDatesCsv` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `prayer_logs` (`id` TEXT NOT NULL PRIMARY KEY, `dateIso` TEXT NOT NULL, `prayerKey` TEXT NOT NULL, `scheduledTime` TEXT NOT NULL, `checked` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_prayer_logs_dateIso` ON `prayer_logs` (`dateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `journal_entries` (`id` TEXT NOT NULL PRIMARY KEY, `dateIso` TEXT NOT NULL, `kind` TEXT NOT NULL, `moodTag` TEXT, `title` TEXT NOT NULL, `body` TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_dateIso` ON `journal_entries` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_kind` ON `journal_entries` (`kind`)")
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5
        )
    }
}
