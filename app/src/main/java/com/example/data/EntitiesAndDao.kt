package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "workout_records")
data class WorkoutRecordEntity(
    @PrimaryKey val id: String,
    val timestampMs: Long,
    val jsonPayload: String
)

@Entity(tableName = "posture_sessions")
data class PostureSessionEntity(
    @PrimaryKey val id: String,
    val timestampMs: Long,
    val jsonPayload: String
)

@Entity(tableName = "schedule_days")
data class ScheduleDayEntity(
    @PrimaryKey val dayOrder: Int,
    val jsonPayload: String
)

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey val key: String,
    val jsonPayload: String
)

@Dao
interface AthleticaDao {
    @Query("SELECT * FROM workout_records ORDER BY timestampMs DESC")
    fun observeWorkoutRecords(): Flow<List<WorkoutRecordEntity>>

    @Query("SELECT * FROM workout_records ORDER BY timestampMs DESC")
    suspend fun getAllWorkoutRecordsOnce(): List<WorkoutRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkoutRecord(entity: WorkoutRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllWorkoutRecords(entities: List<WorkoutRecordEntity>)

    @Query("DELETE FROM workout_records WHERE id = :id")
    suspend fun deleteWorkoutRecordById(id: String)

    @Query("DELETE FROM workout_records")
    suspend fun clearWorkoutRecords()

    @Query("SELECT * FROM posture_sessions ORDER BY timestampMs DESC")
    fun observePostureSessions(): Flow<List<PostureSessionEntity>>

    @Query("SELECT * FROM posture_sessions ORDER BY timestampMs DESC")
    suspend fun getAllPostureSessionsOnce(): List<PostureSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPostureSession(entity: PostureSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllPostureSessions(entities: List<PostureSessionEntity>)

    @Query("DELETE FROM posture_sessions")
    suspend fun clearPostureSessions()

    @Query("SELECT * FROM schedule_days ORDER BY dayOrder ASC")
    fun observeScheduleDays(): Flow<List<ScheduleDayEntity>>

    @Query("SELECT * FROM schedule_days ORDER BY dayOrder ASC")
    suspend fun getScheduleDaysOnce(): List<ScheduleDayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduleDays(entities: List<ScheduleDayEntity>)

    @Query("DELETE FROM schedule_days")
    suspend fun clearScheduleDays()

    @Query("SELECT * FROM app_config WHERE `key` = :key LIMIT 1")
    fun observeConfig(key: String): Flow<AppConfigEntity?>

    @Query("SELECT * FROM app_config WHERE `key` = :key LIMIT 1")
    suspend fun getConfigOnce(key: String): AppConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(entity: AppConfigEntity)

    @Query("DELETE FROM app_config")
    suspend fun clearConfigs()
}
