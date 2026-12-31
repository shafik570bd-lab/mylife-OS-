package com.mylifeos.app.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "dashboard_sections")
data class DashboardSectionEntity(
    @PrimaryKey val sectionKey: String,
    val displayOrder: Int,
    val isVisible: Boolean = true,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "quick_captures",
    indices = [Index(value = ["createdAtEpochMs"])]
)
data class QuickCaptureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val category: String,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ai_action_logs",
    indices = [Index(value = ["timestampEpochMs"])]
)
data class AiActionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userPrompt: String,
    val proposedAction: String,
    val approvalStatus: String,
    val timestampEpochMs: Long = System.currentTimeMillis()
)

@Dao
interface DashboardSectionDao {
    @Query("SELECT * FROM dashboard_sections ORDER BY displayOrder ASC")
    fun observeSections(): Flow<List<DashboardSectionEntity>>

    @Query("SELECT * FROM dashboard_sections ORDER BY displayOrder ASC")
    suspend fun getAll(): List<DashboardSectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSection(section: DashboardSectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sections: List<DashboardSectionEntity>)

    @Query("UPDATE dashboard_sections SET isVisible = :visible, updatedAtEpochMs = :updatedAt WHERE sectionKey = :sectionKey")
    suspend fun setVisibility(sectionKey: String, visible: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM dashboard_sections")
    suspend fun clearAll()
}

@Dao
interface QuickCaptureDao {
    @Query("SELECT * FROM quick_captures ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<QuickCaptureEntity>>

    @Query("SELECT * FROM quick_captures ORDER BY createdAtEpochMs DESC")
    suspend fun getAll(): List<QuickCaptureEntity>

    @Query("SELECT * FROM quick_captures WHERE content LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' ORDER BY createdAtEpochMs DESC")
    fun search(query: String): Flow<List<QuickCaptureEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: QuickCaptureEntity): Long

    @Query("UPDATE quick_captures SET content = :content, category = :category WHERE id = :id")
    suspend fun updateContent(id: Long, content: String, category: String)

    @Query("DELETE FROM quick_captures WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM quick_captures")
    suspend fun clearAll()
}

@Dao
interface AiActionLogDao {
    @Query("SELECT * FROM ai_action_logs ORDER BY timestampEpochMs DESC")
    fun observeLogs(): Flow<List<AiActionLogEntity>>

    @Query("SELECT * FROM ai_action_logs ORDER BY timestampEpochMs DESC")
    suspend fun getAll(): List<AiActionLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: AiActionLogEntity): Long

    @Query("DELETE FROM ai_action_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM ai_action_logs")
    suspend fun clearAll()
}
