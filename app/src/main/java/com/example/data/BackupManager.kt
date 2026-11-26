package com.example.data

import com.example.domain.AthleticaBackup
import com.example.domain.EquipmentItem
import com.example.domain.PersistedRuntimeState
import com.example.domain.PostureSessionRecord
import com.example.domain.ScheduleDay
import com.example.domain.SeedData
import com.example.domain.UserProfile
import com.example.domain.WorkoutRecord
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object AthleticaJson {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val profileAdapter = moshi.adapter(UserProfile::class.java)
    val workoutAdapter = moshi.adapter(WorkoutRecord::class.java)
    val postureAdapter = moshi.adapter(PostureSessionRecord::class.java)
    val scheduleDayAdapter = moshi.adapter(ScheduleDay::class.java)
    val equipmentListAdapter = moshi.adapter<List<EquipmentItem>>(
        Types.newParameterizedType(List::class.java, EquipmentItem::class.java)
    )
    val runtimeStateAdapter = moshi.adapter(PersistedRuntimeState::class.java)
    val backupAdapter = moshi.adapter(AthleticaBackup::class.java).indent("  ")

    fun exportBackup(backup: AthleticaBackup): String {
        return backupAdapter.toJson(backup)
    }

    fun parseBackup(rawJson: String): Result<AthleticaBackup> {
        return runCatching {
            if (rawJson.isBlank()) {
                throw IllegalArgumentException("Backup file is empty.")
            }
            val parsed = backupAdapter.fromJson(rawJson)
                ?: throw IllegalArgumentException("Backup file could not be parsed.")
            if (parsed.schedule.size != 7 || parsed.schedule.map { it.dayKey }.toSet().size != 7) {
                throw IllegalArgumentException("Backup schedule must contain all 7 unique days of the week.")
            }
            val sanitizedWorkouts = parsed.workoutRecords
                .filter { it.id.isNotBlank() }
                .distinctBy { it.id }
                .map { w ->
                    w.copy(
                        durationMinutes = w.durationMinutes.coerceIn(1, 360),
                        totalSetsCompleted = w.totalSetsCompleted.coerceAtLeast(0),
                        totalRepsCompleted = w.totalRepsCompleted.coerceAtLeast(0),
                        xpEarned = w.xpEarned.coerceAtLeast(0),
                        bestPlankSeconds = w.bestPlankSeconds.coerceAtLeast(0)
                    )
                }
            val sanitizedPostures = parsed.postureSessions
                .filter { it.id.isNotBlank() }
                .distinctBy { it.id }
                .map { p ->
                    p.copy(
                        durationMinutes = p.durationMinutes.coerceIn(1, 120),
                        xpEarned = p.xpEarned.coerceAtLeast(0)
                    )
                }
            val sanitizedEquipment = parsed.equipment.ifEmpty { SeedData.initialEquipment }
            parsed.copy(
                workoutRecords = sanitizedWorkouts,
                postureSessions = sanitizedPostures,
                equipment = sanitizedEquipment
            )
        }
    }
}
