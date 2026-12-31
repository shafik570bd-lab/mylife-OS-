package com.mylifeos.app.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Phase 5 — Life Modules Room Entities & DAO
 *
 * Design safeguards preserved from the Master Blueprint:
 * - Tutoring stores minimal anonymized student labels (no unnecessary personal data).
 * - Finance is a manual offline ledger (no bank linking or auto-scraping).
 * - Habits avoid shaming metrics or streak penalties.
 * - Prayer stores simple private check-ins (no faith score, no hardcoded verses/rulings).
 */

@Entity(tableName = "tutoring_students")
data class TutoringStudentEntity(
    @PrimaryKey val id: String,
    val label: String,
    val subject: String,
    val scheduleNote: String,
    val ratePerLesson: Double,
    val homeworkNote: String? = null,
    val progressNote: String? = null
)

@Entity(
    tableName = "tutoring_lessons",
    indices = [
        Index(value = ["studentId"]),
        Index(value = ["dateIso"])
    ]
)
data class TutoringLessonEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val dateIso: String,
    val attended: Boolean,
    val paid: Boolean,
    val amount: Double,
    val prepNote: String? = null
)

@Entity(
    tableName = "finance_transactions",
    indices = [
        Index(value = ["dateIso"]),
        Index(value = ["kind"])
    ]
)
data class FinanceTransactionEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val kind: String, // "income" | "expense"
    val category: String,
    val description: String,
    val amount: Double,
    val source: String? = null
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val targetAmount: Double,
    val savedAmount: Double
)

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey val id: String,
    val label: String,
    val estimatedCost: Double? = null,
    val checked: Boolean = false
)

@Entity(
    tableName = "life_goals",
    indices = [Index(value = ["horizon"])]
)
data class LifeGoalEntity(
    @PrimaryKey val id: String,
    val horizon: String, // "short" | "medium" | "long"
    val category: String,
    val title: String,
    val progressPct: Int
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val schedule: String,
    val completedDatesCsv: String // ISO dates joined by ","
)

@Entity(
    tableName = "prayer_logs",
    indices = [Index(value = ["dateIso"])]
)
data class PrayerLogEntity(
    @PrimaryKey val id: String, // "${dateIso}_${prayerKey}"
    val dateIso: String,
    val prayerKey: String, // "fajr" | "dhuhr" | "asr" | "maghrib" | "isha"
    val scheduledTime: String,
    val checked: Boolean
)

@Entity(
    tableName = "journal_entries",
    indices = [
        Index(value = ["dateIso"]),
        Index(value = ["kind"])
    ]
)
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val kind: String, // "daily" | "gratitude" | "weekly" | "monthly" | "note"
    val moodTag: String? = null,
    val title: String,
    val body: String
)

@Dao
interface LifeModulesDao {
    // Tutoring
    @Query("SELECT * FROM tutoring_students ORDER BY label ASC")
    fun observeStudents(): Flow<List<TutoringStudentEntity>>

    @Query("SELECT * FROM tutoring_students ORDER BY label ASC")
    suspend fun getAllStudents(): List<TutoringStudentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(student: TutoringStudentEntity)

    @Query("DELETE FROM tutoring_students WHERE id = :id")
    suspend fun deleteStudent(id: String)

    @Query("SELECT * FROM tutoring_lessons ORDER BY dateIso DESC")
    fun observeLessons(): Flow<List<TutoringLessonEntity>>

    @Query("SELECT * FROM tutoring_lessons WHERE studentId = :studentId ORDER BY dateIso DESC")
    fun observeLessonsForStudent(studentId: String): Flow<List<TutoringLessonEntity>>

    @Query("SELECT * FROM tutoring_lessons ORDER BY dateIso DESC")
    suspend fun getAllLessons(): List<TutoringLessonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLesson(lesson: TutoringLessonEntity)

    @Query("UPDATE tutoring_lessons SET paid = :paid WHERE id = :id")
    suspend fun setLessonPaid(id: String, paid: Boolean)

    @Query("UPDATE tutoring_lessons SET attended = :attended WHERE id = :id")
    suspend fun setLessonAttended(id: String, attended: Boolean)

    @Query("DELETE FROM tutoring_lessons WHERE studentId = :studentId")
    suspend fun deleteLessonsForStudent(studentId: String)

    @Query("DELETE FROM tutoring_lessons WHERE id = :id")
    suspend fun deleteLessonById(id: String)

    /**
     * Deletes a student and their associated lessons atomically so no orphan lessons remain.
     */
    @androidx.room.Transaction
    suspend fun deleteStudentAndLessons(studentId: String) {
        deleteLessonsForStudent(studentId)
        deleteStudent(studentId)
    }

    // Finance
    @Query("SELECT * FROM finance_transactions ORDER BY dateIso DESC")
    fun observeTransactions(): Flow<List<FinanceTransactionEntity>>

    @Query("SELECT * FROM finance_transactions ORDER BY dateIso DESC")
    suspend fun getAllTransactions(): List<FinanceTransactionEntity>

    @Query("SELECT * FROM finance_transactions WHERE description LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' ORDER BY dateIso DESC")
    fun searchTransactions(query: String): Flow<List<FinanceTransactionEntity>>

    @Query("SELECT * FROM finance_transactions WHERE kind = :kind ORDER BY dateIso DESC")
    fun observeTransactionsByKind(kind: String): Flow<List<FinanceTransactionEntity>>

    @Query("SELECT * FROM finance_transactions WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso DESC")
    fun observeTransactionsForDateRange(startIso: String, endIso: String): Flow<List<FinanceTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(tx: FinanceTransactionEntity)

    @Query("DELETE FROM finance_transactions WHERE id = :id")
    suspend fun deleteTransaction(id: String)

    /**
     * Marks a tutoring lesson as paid and records the corresponding income entry atomically.
     */
    @androidx.room.Transaction
    suspend fun recordTutoringPaymentAndIncome(
        lessonId: String,
        incomeEntry: FinanceTransactionEntity
    ) {
        setLessonPaid(lessonId, true)
        upsertTransaction(incomeEntry)
    }

    @Query("SELECT * FROM savings_goals ORDER BY title ASC")
    fun observeSavingsGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals ORDER BY title ASC")
    suspend fun getAllSavingsGoals(): List<SavingsGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavingsGoal(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteSavingsGoalById(id: String)

    @Query("SELECT * FROM shopping_items ORDER BY checked ASC, label ASC")
    fun observeShoppingItems(): Flow<List<ShoppingItemEntity>>

    @Query("SELECT * FROM shopping_items ORDER BY checked ASC, label ASC")
    suspend fun getAllShoppingItems(): List<ShoppingItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShoppingItem(item: ShoppingItemEntity)

    @Query("UPDATE shopping_items SET checked = :checked WHERE id = :id")
    suspend fun setShoppingItemChecked(id: String, checked: Boolean)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    suspend fun deleteShoppingItem(id: String)

    // Goals
    @Query("SELECT * FROM life_goals ORDER BY horizon ASC, title ASC")
    fun observeLifeGoals(): Flow<List<LifeGoalEntity>>

    @Query("SELECT * FROM life_goals WHERE horizon = :horizon ORDER BY title ASC")
    fun observeLifeGoalsByHorizon(horizon: String): Flow<List<LifeGoalEntity>>

    @Query("SELECT * FROM life_goals ORDER BY horizon ASC, title ASC")
    suspend fun getAllLifeGoals(): List<LifeGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLifeGoal(goal: LifeGoalEntity)

    @Query("UPDATE life_goals SET progressPct = :pct WHERE id = :id")
    suspend fun updateLifeGoalProgress(id: String, pct: Int)

    @Query("DELETE FROM life_goals WHERE id = :id")
    suspend fun deleteLifeGoal(id: String)

    // Habits
    @Query("SELECT * FROM habits ORDER BY name ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY name ASC")
    suspend fun getAllHabits(): List<HabitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabit(id: String)

    // Prayer
    @Query("SELECT * FROM prayer_logs WHERE dateIso = :dateIso ORDER BY scheduledTime ASC")
    fun observePrayerLogsForDate(dateIso: String): Flow<List<PrayerLogEntity>>

    @Query("SELECT * FROM prayer_logs WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso DESC, scheduledTime ASC")
    fun observePrayerLogsForDateRange(startIso: String, endIso: String): Flow<List<PrayerLogEntity>>

    @Query("SELECT * FROM prayer_logs ORDER BY dateIso DESC, scheduledTime ASC")
    fun observeAllPrayerLogs(): Flow<List<PrayerLogEntity>>

    @Query("SELECT * FROM prayer_logs ORDER BY dateIso DESC, scheduledTime ASC")
    suspend fun getAllPrayerLogs(): List<PrayerLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrayerLog(log: PrayerLogEntity)

    // Journal
    @Query("SELECT * FROM journal_entries ORDER BY dateIso DESC")
    fun observeJournalEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE title LIKE '%' || :query || '%' OR body LIKE '%' || :query || '%' ORDER BY dateIso DESC")
    fun searchJournalEntries(query: String): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE kind = :kind ORDER BY dateIso DESC")
    fun observeJournalByKind(kind: String): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY dateIso DESC")
    suspend fun getAllJournalEntries(): List<JournalEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournalEntry(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteJournalEntry(id: String)

    // Backup clear helpers
    @Query("DELETE FROM tutoring_students") suspend fun clearStudents()
    @Query("DELETE FROM tutoring_lessons") suspend fun clearLessons()
    @Query("DELETE FROM finance_transactions") suspend fun clearTransactions()
    @Query("DELETE FROM savings_goals") suspend fun clearSavingsGoals()
    @Query("DELETE FROM shopping_items") suspend fun clearShoppingItems()
    @Query("DELETE FROM life_goals") suspend fun clearLifeGoals()
    @Query("DELETE FROM habits") suspend fun clearHabits()
    @Query("DELETE FROM prayer_logs") suspend fun clearPrayerLogs()
    @Query("DELETE FROM journal_entries") suspend fun clearJournalEntries()
}
