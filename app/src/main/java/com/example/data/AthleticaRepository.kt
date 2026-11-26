package com.example.data

import androidx.room.withTransaction
import com.example.domain.AthleticaBackup
import com.example.domain.DateUtils
import com.example.domain.DayOfWeekKey
import com.example.domain.EquipmentItem
import com.example.domain.PersistedRuntimeState
import com.example.domain.PostureSessionRecord
import com.example.domain.ScheduleDay
import com.example.domain.SeedData
import com.example.domain.UserProfile
import com.example.domain.WorkoutRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AthleticaRepository(
    private val database: AppDatabase
) {
    private val dao = database.athleticaDao()

    companion object {
        private const val KEY_PROFILE = "user_profile"
        private const val KEY_EQUIPMENT = "equipment_list"
        private const val KEY_SEEDED = "initial_seeded_v1"
        private const val KEY_RUNTIME_STATE = "runtime_timers_draft_v1"
    }

    val profileFlow: Flow<UserProfile> = dao.observeConfig(KEY_PROFILE).map { entity ->
        entity?.let { runCatching { AthleticaJson.profileAdapter.fromJson(it.jsonPayload) }.getOrNull() }
            ?: SeedData.initialProfile
    }

    val equipmentFlow: Flow<List<EquipmentItem>> = dao.observeConfig(KEY_EQUIPMENT).map { entity ->
        entity?.let { runCatching { AthleticaJson.equipmentListAdapter.fromJson(it.jsonPayload) }.getOrNull() }
            ?: SeedData.initialEquipment
    }

    val scheduleFlow: Flow<List<ScheduleDay>> = dao.observeScheduleDays().map { list ->
        if (list.isEmpty()) {
            SeedData.initialSchedule
        } else {
            list.mapNotNull { entity ->
                runCatching { AthleticaJson.scheduleDayAdapter.fromJson(entity.jsonPayload) }.getOrNull()
            }.sortedBy { it.dayKey.orderIndex }
        }
    }

    val workoutRecordsFlow: Flow<List<WorkoutRecord>> = dao.observeWorkoutRecords().map { list ->
        list.mapNotNull { entity ->
            runCatching { AthleticaJson.workoutAdapter.fromJson(entity.jsonPayload) }.getOrNull()
        }
    }

    val postureSessionsFlow: Flow<List<PostureSessionRecord>> = dao.observePostureSessions().map { list ->
        list.mapNotNull { entity ->
            runCatching { AthleticaJson.postureAdapter.fromJson(entity.jsonPayload) }.getOrNull()
        }
    }

    suspend fun ensureSeeded() {
        val alreadySeeded = dao.getConfigOnce(KEY_SEEDED) != null
        if (alreadySeeded) return
        database.withTransaction {
            if (dao.getConfigOnce(KEY_SEEDED) != null) return@withTransaction
            dao.upsertConfig(
                AppConfigEntity(
                    KEY_PROFILE,
                    AthleticaJson.profileAdapter.toJson(SeedData.initialProfile)
                )
            )
            dao.upsertConfig(
                AppConfigEntity(
                    KEY_EQUIPMENT,
                    AthleticaJson.equipmentListAdapter.toJson(SeedData.initialEquipment)
                )
            )
            dao.insertScheduleDays(
                SeedData.initialSchedule.map { day ->
                    ScheduleDayEntity(day.dayKey.orderIndex, AthleticaJson.scheduleDayAdapter.toJson(day))
                }
            )
            val initialPending = SeedData.createInitialPendingSession()
            dao.upsertWorkoutRecord(
                WorkoutRecordEntity(
                    id = initialPending.id,
                    timestampMs = initialPending.timestampMs,
                    jsonPayload = AthleticaJson.workoutAdapter.toJson(initialPending)
                )
            )
            dao.upsertConfig(AppConfigEntity(KEY_SEEDED, "true"))
        }
    }

    suspend fun saveProfile(profile: UserProfile) {
        dao.upsertConfig(
            AppConfigEntity(
                KEY_PROFILE,
                AthleticaJson.profileAdapter.toJson(profile)
            )
        )
    }

    suspend fun saveEquipment(items: List<EquipmentItem>) {
        dao.upsertConfig(
            AppConfigEntity(
                KEY_EQUIPMENT,
                AthleticaJson.equipmentListAdapter.toJson(items)
            )
        )
    }

    suspend fun saveScheduleDay(day: ScheduleDay) {
        dao.insertScheduleDays(
            listOf(ScheduleDayEntity(day.dayKey.orderIndex, AthleticaJson.scheduleDayAdapter.toJson(day)))
        )
    }

    suspend fun swapScheduleDays(dayA: DayOfWeekKey, dayB: DayOfWeekKey) {
        if (dayA == dayB) return
        val current = dao.getScheduleDaysOnce().mapNotNull {
            runCatching { AthleticaJson.scheduleDayAdapter.fromJson(it.jsonPayload) }.getOrNull()
        }.ifEmpty { SeedData.initialSchedule }

        val itemA = current.find { it.dayKey == dayA } ?: return
        val itemB = current.find { it.dayKey == dayB } ?: return
        val updatedA = itemB.copy(dayKey = dayA)
        val updatedB = itemA.copy(dayKey = dayB)
        dao.insertScheduleDays(
            listOf(
                ScheduleDayEntity(updatedA.dayKey.orderIndex, AthleticaJson.scheduleDayAdapter.toJson(updatedA)),
                ScheduleDayEntity(updatedB.dayKey.orderIndex, AthleticaJson.scheduleDayAdapter.toJson(updatedB))
            )
        )
    }

    suspend fun saveWorkoutRecord(record: WorkoutRecord) {
        dao.upsertWorkoutRecord(
            WorkoutRecordEntity(
                id = record.id,
                timestampMs = record.timestampMs,
                jsonPayload = AthleticaJson.workoutAdapter.toJson(record)
            )
        )
    }

    suspend fun deleteWorkoutRecord(id: String) {
        dao.deleteWorkoutRecordById(id)
    }

    suspend fun savePostureSession(session: PostureSessionRecord) {
        dao.upsertPostureSession(
            PostureSessionEntity(
                id = session.id,
                timestampMs = session.timestampMs,
                jsonPayload = AthleticaJson.postureAdapter.toJson(session)
            )
        )
    }

    suspend fun loadRuntimeState(): PersistedRuntimeState? {
        val entity = dao.getConfigOnce(KEY_RUNTIME_STATE) ?: return null
        return runCatching { AthleticaJson.runtimeStateAdapter.fromJson(entity.jsonPayload) }.getOrNull()
    }

    suspend fun saveRuntimeState(state: PersistedRuntimeState) {
        dao.upsertConfig(
            AppConfigEntity(
                KEY_RUNTIME_STATE,
                AthleticaJson.runtimeStateAdapter.toJson(state)
            )
        )
    }

    suspend fun createBackupJson(): String {
        val profile = dao.getConfigOnce(KEY_PROFILE)?.let {
            runCatching { AthleticaJson.profileAdapter.fromJson(it.jsonPayload) }.getOrNull()
        } ?: SeedData.initialProfile

        val equipment = dao.getConfigOnce(KEY_EQUIPMENT)?.let {
            runCatching { AthleticaJson.equipmentListAdapter.fromJson(it.jsonPayload) }.getOrNull()
        } ?: SeedData.initialEquipment

        val schedule = dao.getScheduleDaysOnce().mapNotNull {
            runCatching { AthleticaJson.scheduleDayAdapter.fromJson(it.jsonPayload) }.getOrNull()
        }.ifEmpty { SeedData.initialSchedule }

        val workouts = dao.getAllWorkoutRecordsOnce().mapNotNull {
            runCatching { AthleticaJson.workoutAdapter.fromJson(it.jsonPayload) }.getOrNull()
        }

        val postures = dao.getAllPostureSessionsOnce().mapNotNull {
            runCatching { AthleticaJson.postureAdapter.fromJson(it.jsonPayload) }.getOrNull()
        }

        val backup = AthleticaBackup(
            schemaVersion = 1,
            exportedAtIso = DateUtils.nowUtcIso(),
            profile = profile,
            schedule = schedule.sortedBy { it.dayKey.orderIndex },
            workoutRecords = workouts,
            postureSessions = postures,
            equipment = equipment
        )
        return AthleticaJson.exportBackup(backup)
    }

    suspend fun restoreBackupJson(rawJson: String): Result<Unit> {
        val parsed = AthleticaJson.parseBackup(rawJson).getOrElse { return Result.failure(it) }
        return runCatching {
            database.withTransaction {
                dao.clearWorkoutRecords()
                dao.clearPostureSessions()
                dao.clearScheduleDays()
                dao.upsertConfig(
                    AppConfigEntity(KEY_PROFILE, AthleticaJson.profileAdapter.toJson(parsed.profile))
                )
                dao.upsertConfig(
                    AppConfigEntity(KEY_EQUIPMENT, AthleticaJson.equipmentListAdapter.toJson(parsed.equipment))
                )
                dao.insertScheduleDays(
                    parsed.schedule.map { day ->
                        ScheduleDayEntity(day.dayKey.orderIndex, AthleticaJson.scheduleDayAdapter.toJson(day))
                    }
                )
                dao.insertAllWorkoutRecords(
                    parsed.workoutRecords.map { w ->
                        WorkoutRecordEntity(w.id, w.timestampMs, AthleticaJson.workoutAdapter.toJson(w))
                    }
                )
                dao.insertAllPostureSessions(
                    parsed.postureSessions.map { p ->
                        PostureSessionEntity(p.id, p.timestampMs, AthleticaJson.postureAdapter.toJson(p))
                    }
                )
                dao.upsertConfig(AppConfigEntity(KEY_SEEDED, "true"))
            }
        }
    }

    suspend fun resetAllData() {
        database.withTransaction {
            dao.clearWorkoutRecords()
            dao.clearPostureSessions()
            dao.clearScheduleDays()
            dao.clearConfigs()
        }
        ensureSeeded()
    }
}
