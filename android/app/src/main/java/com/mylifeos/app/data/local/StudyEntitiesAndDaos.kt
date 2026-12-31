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
    @Query("SELECT * FROM study_courses ORDER BY title ASC")
    fun observeCourses(): Flow<List<StudyCourseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCourse(course: StudyCourseEntity)

    @Query("SELECT * FROM study_sessions ORDER BY dateIso DESC")
    fun observeSessions(): Flow<List<StudySessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: StudySessionEntity)

    @Query("SELECT * FROM academic_items ORDER BY dueDateIso ASC")
    fun observeAcademicItems(): Flow<List<AcademicItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAcademicItem(item: AcademicItemEntity)

    @Query("SELECT * FROM flashcards WHERE nextReviewDateIso <= :todayIso")
    fun observeDueFlashcards(todayIso: String): Flow<List<FlashcardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlashcard(card: FlashcardEntity)

    @Delete
    suspend fun deleteFlashcard(card: FlashcardEntity)
}
