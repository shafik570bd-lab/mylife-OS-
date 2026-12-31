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

@Entity(tableName = "meal_entries", indices = [Index(value = ["dateIso"])])
data class MealEntryEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val time: String,
    val slot: String, // breakfast | lunch | dinner | snack
    val description: String,
    val portion: String? = null,
    val optionalCalories: Int? = null,
    val optionalProteinG: Int? = null,
    val nutritionIsEstimate: Boolean = false,
    val photoUri: String? = null,
    val notes: String? = null
)

@Entity(tableName = "water_logs", indices = [Index(value = ["dateIso"])])
data class WaterLogEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val time: String,
    val amountMl: Int
)

@Entity(tableName = "exercise_entries", indices = [Index(value = ["dateIso"])])
data class ExerciseEntryEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val type: String,
    val customName: String? = null,
    val durationMinutes: Int,
    val distanceKm: Double? = null,
    val intensity: String, // light | moderate | vigorous
    val notes: String? = null
)

@Entity(tableName = "physical_health_records", indices = [Index(value = ["startDateIso"])])
data class PhysicalHealthRecordEntity(
    @PrimaryKey val id: String,
    val kind: String, // condition | illness | symptom | medication | appointment | weight
    val title: String,
    val startDateIso: String,
    val endDateIso: String? = null,
    val selfReportedSeverity: Int? = null,
    val weightKg: Double? = null,
    val observations: String? = null,
    val recoveryNotes: String? = null
)

@Entity(tableName = "wellbeing_checkins", indices = [Index(value = ["dateIso"])])
data class WellbeingCheckInEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val mood: Int,
    val stress: Int,
    val motivation: Int,
    val energy: Int,
    val emotionalState: String,
    val reflection: String? = null
)

@Entity(tableName = "sleep_records", indices = [Index(value = ["dateIso"])])
data class SleepRecordEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val bedtime: String,
    val wakeTime: String,
    val durationMinutes: Int,
    val quality: Int,
    val daytimeTiredness: Int,
    val isRestDay: Boolean = false,
    val notes: String? = null
)

@Dao
interface MealDao {
    @Query("SELECT * FROM meal_entries ORDER BY dateIso DESC, time DESC")
    fun observeAll(): Flow<List<MealEntryEntity>>

    @Query("SELECT * FROM meal_entries ORDER BY dateIso DESC, time DESC")
    suspend fun getAll(): List<MealEntryEntity>

    @Query("SELECT * FROM meal_entries WHERE dateIso = :dateIso ORDER BY time DESC")
    fun observeForDate(dateIso: String): Flow<List<MealEntryEntity>>

    @Query("SELECT * FROM meal_entries WHERE description LIKE '%' || :query || '%' OR slot LIKE '%' || :query || '%' OR COALESCE(notes, '') LIKE '%' || :query || '%' ORDER BY dateIso DESC, time DESC")
    fun search(query: String): Flow<List<MealEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: MealEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<MealEntryEntity>)

    @Delete
    suspend fun delete(entry: MealEntryEntity)

    @Query("DELETE FROM meal_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM meal_entries")
    suspend fun clearAll()
}

@Dao
interface WaterLogDao {
    @Query("SELECT * FROM water_logs WHERE dateIso = :dateIso ORDER BY time DESC")
    fun observeForDate(dateIso: String): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs ORDER BY dateIso DESC, time DESC")
    fun observeAll(): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs ORDER BY dateIso DESC, time DESC")
    suspend fun getAll(): List<WaterLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: WaterLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<WaterLogEntity>)

    @Query("DELETE FROM water_logs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM water_logs")
    suspend fun clearAll()
}

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercise_entries ORDER BY dateIso DESC")
    fun observeAll(): Flow<List<ExerciseEntryEntity>>

    @Query("SELECT * FROM exercise_entries ORDER BY dateIso DESC")
    suspend fun getAll(): List<ExerciseEntryEntity>

    @Query("SELECT * FROM exercise_entries WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso DESC")
    fun observeForDateRange(startIso: String, endIso: String): Flow<List<ExerciseEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: ExerciseEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<ExerciseEntryEntity>)

    @Delete
    suspend fun delete(entry: ExerciseEntryEntity)

    @Query("DELETE FROM exercise_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM exercise_entries")
    suspend fun clearAll()
}

@Dao
interface PhysicalHealthDao {
    @Query("SELECT * FROM physical_health_records ORDER BY startDateIso DESC")
    fun observeAll(): Flow<List<PhysicalHealthRecordEntity>>

    @Query("SELECT * FROM physical_health_records ORDER BY startDateIso DESC")
    suspend fun getAll(): List<PhysicalHealthRecordEntity>

    @Query("SELECT * FROM physical_health_records WHERE title LIKE '%' || :query || '%' OR kind LIKE '%' || :query || '%' OR COALESCE(observations, '') LIKE '%' || :query || '%' ORDER BY startDateIso DESC")
    fun search(query: String): Flow<List<PhysicalHealthRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: PhysicalHealthRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<PhysicalHealthRecordEntity>)

    @Query("DELETE FROM physical_health_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM physical_health_records")
    suspend fun clearAll()
}

@Dao
interface WellbeingDao {
    @Query("SELECT * FROM wellbeing_checkins ORDER BY dateIso DESC")
    fun observeAll(): Flow<List<WellbeingCheckInEntity>>

    @Query("SELECT * FROM wellbeing_checkins ORDER BY dateIso DESC")
    suspend fun getAll(): List<WellbeingCheckInEntity>

    @Query("SELECT * FROM wellbeing_checkins WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso DESC")
    fun observeForDateRange(startIso: String, endIso: String): Flow<List<WellbeingCheckInEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: WellbeingCheckInEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<WellbeingCheckInEntity>)

    @Query("DELETE FROM wellbeing_checkins WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM wellbeing_checkins")
    suspend fun clearAll()
}

@Dao
interface SleepDao {
    @Query("SELECT * FROM sleep_records ORDER BY dateIso DESC")
    fun observeAll(): Flow<List<SleepRecordEntity>>

    @Query("SELECT * FROM sleep_records ORDER BY dateIso DESC")
    suspend fun getAll(): List<SleepRecordEntity>

    @Query("SELECT * FROM sleep_records WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso DESC")
    fun observeForDateRange(startIso: String, endIso: String): Flow<List<SleepRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SleepRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<SleepRecordEntity>)

    @Query("DELETE FROM sleep_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM sleep_records")
    suspend fun clearAll()
}
