package com.mylifeos.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "study_courses")
data class StudyCourseEntity(
    @PrimaryKey val id: String,
    val code: String,
    val title: String,
    val semester: String,
    val instructor: String? = null
)

@Entity(tableName = "study_sessions", indices = [Index(value = ["dateIso"]), Index(value = ["courseId"])])
data class StudySessionEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val courseId: String? = null,
    val topic: String,
    val durationMinutes: Int,
    val mode: String // focus | pomodoro | revision
)

@Entity(tableName = "study_notes", indices = [Index(value = ["courseId"])])
data class StudyNoteEntity(
    @PrimaryKey val id: String,
    val courseId: String? = null,
    val title: String,
    val content: String,
    val updatedAtIso: String
)

@Entity(tableName = "academic_items", indices = [Index(value = ["dueDateIso"])])
data class AcademicItemEntity(
    @PrimaryKey val id: String,
    val courseId: String? = null,
    val kind: String, // assignment | exam | revision
    val title: String,
    val dueDateIso: String,
    val completed: Boolean = false,
    val notes: String? = null
)

@Entity(tableName = "flashcards", indices = [Index(value = ["nextReviewDateIso"])])
data class FlashcardEntity(
    @PrimaryKey val id: String,
    val courseId: String? = null,
    val front: String,
    val back: String,
    val intervalDays: Int = 1,
    val easeFactor: Double = 2.3,
    val nextReviewDateIso: String,
    val reviewCount: Int = 0
)

@Entity(tableName = "reading_items")
data class ReadingItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String? = null,
    val kind: String, // book | paper | article
    val status: String, // to_read | reading | finished
    val currentPage: Int = 0,
    val totalPages: Int = 1,
    val notes: String? = null
)

@Entity(tableName = "research_stages")
data class ResearchStageEntity(
    @PrimaryKey val id: String,
    val level: String, // undergraduate | masters | phd
    val title: String,
    val targetPeriod: String,
    val milestoneSummary: String,
    val status: String // planned | active | completed
)

@Dao
interface StudyDao {
    // Courses
    @Query("SELECT * FROM study_courses ORDER BY title ASC")
    fun observeCourses(): Flow<List<StudyCourseEntity>>

    @Query("SELECT * FROM study_courses ORDER BY title ASC")
    suspend fun getAllCourses(): List<StudyCourseEntity>

    @Query("SELECT * FROM study_courses WHERE code LIKE '%' || :query || '%' OR title LIKE '%' || :query || '%' ORDER BY title ASC")
    fun searchCourses(query: String): Flow<List<StudyCourseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCourse(course: StudyCourseEntity)

    @Query("DELETE FROM study_courses WHERE id = :id")
    suspend fun deleteCourseById(id: String)

    // Sessions
    @Query("SELECT * FROM study_sessions ORDER BY dateIso DESC")
    fun observeSessions(): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions ORDER BY dateIso DESC")
    suspend fun getAllSessions(): List<StudySessionEntity>

    @Query("SELECT * FROM study_sessions WHERE courseId = :courseId ORDER BY dateIso DESC")
    fun observeSessionsForCourse(courseId: String): Flow<List<StudySessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: StudySessionEntity)

    @Query("DELETE FROM study_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: String)

    // Notes
    @Query("SELECT * FROM study_notes ORDER BY updatedAtIso DESC")
    fun observeNotes(): Flow<List<StudyNoteEntity>>

    @Query("SELECT * FROM study_notes ORDER BY updatedAtIso DESC")
    suspend fun getAllNotes(): List<StudyNoteEntity>

    @Query("SELECT * FROM study_notes WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' ORDER BY updatedAtIso DESC")
    fun searchNotes(query: String): Flow<List<StudyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: StudyNoteEntity)

    @Query("DELETE FROM study_notes WHERE id = :id")
    suspend fun deleteNoteById(id: String)

    // Academic items (assignments, exams, revision)
    @Query("SELECT * FROM academic_items ORDER BY dueDateIso ASC")
    fun observeAcademicItems(): Flow<List<AcademicItemEntity>>

    @Query("SELECT * FROM academic_items ORDER BY dueDateIso ASC")
    suspend fun getAllAcademicItems(): List<AcademicItemEntity>

    @Query("SELECT * FROM academic_items WHERE completed = :completed ORDER BY dueDateIso ASC")
    fun observeAcademicItemsByStatus(completed: Boolean): Flow<List<AcademicItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAcademicItem(item: AcademicItemEntity)

    @Query("UPDATE academic_items SET completed = :completed WHERE id = :id")
    suspend fun setAcademicItemCompleted(id: String, completed: Boolean)

    @Query("DELETE FROM academic_items WHERE id = :id")
    suspend fun deleteAcademicItemById(id: String)

    // Flashcards
    @Query("SELECT * FROM flashcards ORDER BY nextReviewDateIso ASC")
    fun observeAllFlashcards(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards ORDER BY nextReviewDateIso ASC")
    suspend fun getAllFlashcards(): List<FlashcardEntity>

    @Query("SELECT * FROM flashcards WHERE nextReviewDateIso <= :todayIso")
    fun observeDueFlashcards(todayIso: String): Flow<List<FlashcardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlashcard(card: FlashcardEntity)

    @Delete
    suspend fun deleteFlashcard(card: FlashcardEntity)

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteFlashcardById(id: String)

    // Reading items
    @Query("SELECT * FROM reading_items ORDER BY title ASC")
    fun observeReadingItems(): Flow<List<ReadingItemEntity>>

    @Query("SELECT * FROM reading_items ORDER BY title ASC")
    suspend fun getAllReadingItems(): List<ReadingItemEntity>

    @Query("SELECT * FROM reading_items WHERE title LIKE '%' || :query || '%' OR COALESCE(author, '') LIKE '%' || :query || '%' ORDER BY title ASC")
    fun searchReadingItems(query: String): Flow<List<ReadingItemEntity>>

    @Query("SELECT * FROM reading_items WHERE status = :status ORDER BY title ASC")
    fun observeReadingByStatus(status: String): Flow<List<ReadingItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReadingItem(item: ReadingItemEntity)

    @Query("UPDATE reading_items SET currentPage = :currentPage, status = :status WHERE id = :id")
    suspend fun updateReadingProgress(id: String, currentPage: Int, status: String)

    @Query("DELETE FROM reading_items WHERE id = :id")
    suspend fun deleteReadingItemById(id: String)

    // Research progression stages
    @Query("SELECT * FROM research_stages ORDER BY targetPeriod ASC, title ASC")
    fun observeResearchStages(): Flow<List<ResearchStageEntity>>

    @Query("SELECT * FROM research_stages WHERE level = :level ORDER BY targetPeriod ASC, title ASC")
    fun observeResearchByLevel(level: String): Flow<List<ResearchStageEntity>>

    @Query("SELECT * FROM research_stages ORDER BY targetPeriod ASC, title ASC")
    suspend fun getAllResearchStages(): List<ResearchStageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResearchStage(stage: ResearchStageEntity)

    @Query("UPDATE research_stages SET status = :status WHERE id = :id")
    suspend fun updateResearchStageStatus(id: String, status: String)

    @Query("DELETE FROM research_stages WHERE id = :id")
    suspend fun deleteResearchStageById(id: String)

    // Backup clear helpers
    @Query("DELETE FROM study_courses") suspend fun clearCourses()
    @Query("DELETE FROM study_sessions") suspend fun clearSessions()
    @Query("DELETE FROM study_notes") suspend fun clearNotes()
    @Query("DELETE FROM academic_items") suspend fun clearAcademicItems()
    @Query("DELETE FROM flashcards") suspend fun clearFlashcards()
    @Query("DELETE FROM reading_items") suspend fun clearReadingItems()
    @Query("DELETE FROM research_stages") suspend fun clearResearchStages()
}
