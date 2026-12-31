package com.mylifeos.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "planner_tasks",
    indices = [Index(value = ["dateIso"]), Index(value = ["routineId"])]
)
data class PlannerTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val dateIso: String,
    val dueTime: String? = null,
    val durationMinutes: Int? = null,
    val category: String,
    val priority: String = "medium",
    val done: Boolean = false,
    val kind: String = "task", // task | appointment | reminder
    val recurrence: String = "none", // none | daily | weekly | monthly | custom
    val notes: String? = null,
    val routineId: String? = null,
    val carriedFromDate: String? = null,
    val exactAlarmRequested: Boolean = false,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val recurrence: String,
    val active: Boolean = true
)

@Entity(
    tableName = "routine_steps",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["routineId"])]
)
data class RoutineStepEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val title: String,
    val startTime: String,
    val durationMinutes: Int,
    val category: String
)

@Entity(
    tableName = "goal_milestones",
    indices = [Index(value = ["level"]), Index(value = ["parentId"])]
)
data class GoalMilestoneEntity(
    @PrimaryKey val id: String,
    val level: String, // yearly | quarterly | monthly | weekly | daily
    val title: String,
    val periodLabel: String,
    val parentId: String? = null,
    val category: String,
    val status: String = "planned"
)

@Dao
interface PlannerTaskDao {
    @Query("SELECT * FROM planner_tasks WHERE dateIso = :dateIso OR recurrence = 'daily' ORDER BY dueTime ASC")
    fun observeForDate(dateIso: String): Flow<List<PlannerTaskEntity>>

    @Query("SELECT * FROM planner_tasks WHERE done = 0 AND recurrence = 'none' AND dateIso < :beforeDate ORDER BY dateIso ASC")
    fun observeCarryForwardCandidates(beforeDate: String): Flow<List<PlannerTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: PlannerTaskEntity)

    @Update
    suspend fun update(task: PlannerTaskEntity)

    @Delete
    suspend fun delete(task: PlannerTaskEntity)

    @Query("UPDATE planner_tasks SET carriedFromDate = dateIso, dateIso = :targetDate WHERE id IN (:ids)")
    suspend fun carryForward(ids: List<String>, targetDate: String)
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routines ORDER BY name ASC")
    fun observeRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routine_steps WHERE routineId = :routineId ORDER BY startTime ASC")
    suspend fun getSteps(routineId: String): List<RoutineStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutine(routine: RoutineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSteps(steps: List<RoutineStepEntity>)
}

@Dao
interface GoalMilestoneDao {
    @Query("SELECT * FROM goal_milestones")
    fun observeAll(): Flow<List<GoalMilestoneEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(node: GoalMilestoneEntity)

    @Delete
    suspend fun delete(node: GoalMilestoneEntity)
}
