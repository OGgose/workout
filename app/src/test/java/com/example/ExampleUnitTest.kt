package com.example

import com.example.data.AthleticaJson
import com.example.domain.ActiveWorkoutState
import com.example.domain.AthleticaBackup
import com.example.domain.CardioIntervalState
import com.example.domain.DateUtils
import com.example.domain.DayOfWeekKey
import com.example.domain.DetailedAttributeKey
import com.example.domain.FitnessRank
import com.example.domain.GamificationEngine
import com.example.domain.HomeAttributeKey
import com.example.domain.PersistedRuntimeState
import com.example.domain.PostureSessionRecord
import com.example.domain.ReadinessCheckIn
import com.example.domain.ReadinessChoice
import com.example.domain.ReliableTimerState
import com.example.domain.SeedData
import com.example.domain.UserProfile
import com.example.domain.WorkoutExerciseSummary
import com.example.domain.WorkoutRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `attribute XP and achievements update accurately from workout records`() {
        val nowMs = System.currentTimeMillis()
        val todayIso = DateUtils.todayIso(nowMs)
        val workout = WorkoutRecord(
            id = "w1",
            dateIso = todayIso,
            timestampMs = nowMs,
            dayOfWeek = DayOfWeekKey.MONDAY,
            workoutName = "Strength A + Posture",
            durationMinutes = 25,
            exercisesPerformed = listOf(
                WorkoutExerciseSummary(
                    exerciseId = "incline_push_ups",
                    exerciseName = "Incline Push-Ups",
                    categoryName = "Chest",
                    setsCompleted = 2,
                    repsPerSetCompleted = listOf(8, 8),
                    durationSecondsLogged = 0,
                    xpAwarded = 20
                ),
                WorkoutExerciseSummary(
                    exerciseId = "forearm_planks",
                    exerciseName = "Forearm Planks",
                    categoryName = "Core",
                    setsCompleted = 1,
                    repsPerSetCompleted = emptyList(),
                    durationSecondsLogged = 25,
                    xpAwarded = 10
                )
            ),
            totalSetsCompleted = 3,
            totalRepsCompleted = 16,
            timerRecordsSummary = "Plank 25s",
            perceivedDifficulty = "Moderate",
            fatigueFeedback = "Manageable",
            notes = "",
            xpEarned = 50,
            isStrengthSession = true,
            bestPlankSeconds = 25
        )
        val posture = PostureSessionRecord(
            id = "p1",
            dateIso = todayIso,
            timestampMs = nowMs,
            exercisesCompleted = listOf("Wall Angels", "Chin Tucks"),
            durationMinutes = 8,
            notes = "",
            xpEarned = 10
        )

        val totalXp = GamificationEngine.calculateTotalXp(listOf(workout), listOf(posture))
        assertEquals(60, totalXp)

        val homeAttrs = GamificationEngine.calculateHomeAttributeXp(listOf(workout), listOf(posture))
        assertEquals(20, homeAttrs[HomeAttributeKey.UPPER_BODY_STRENGTH])
        assertEquals(30, homeAttrs[HomeAttributeKey.CORE_STABILITY])
        assertEquals(10, homeAttrs[HomeAttributeKey.MOBILITY])

        val detailedAttrs = GamificationEngine.calculateDetailedAttributeXp(listOf(workout), listOf(posture))
        assertEquals(20, detailedAttrs[DetailedAttributeKey.CHEST])
        assertEquals(10, detailedAttrs[DetailedAttributeKey.CORE])
        assertEquals(10, detailedAttrs[DetailedAttributeKey.MOBILITY])

        val achievements = GamificationEngine.evaluateAchievements(listOf(workout), listOf(posture), SeedData.initialSchedule, nowMs)
        assertTrue(achievements.first { it.title == "FIRST STEPS" }.isUnlocked)
        assertEquals(1, achievements.first { it.title == "CORE BUILDER" }.currentProgress)
        assertTrue(GamificationEngine.calculateStreakDays(listOf(workout), listOf(posture), SeedData.initialSchedule, nowMs) >= 1)
        assertTrue(GamificationEngine.weeklyCompletionRatePercent(listOf(workout), SeedData.initialSchedule, nowMs) > 0)
    }

    @Test
    fun `streak bridges scheduled rest and recovery days without resetting`() {
        // 2026-11-26 is Thursday; Wednesday is 2026-11-25 (scheduled Recovery), Tuesday is 2026-11-24
        val nowMs = DateUtils.parseIsoToEpochDayStartMs("2026-11-26")!! + 12 * 3600_000L
        val tueWorkout = SeedData.createInitialPendingSession(nowMs).copy(id = "tue", dateIso = "2026-11-24")
        val thuWorkout = SeedData.createInitialPendingSession(nowMs).copy(id = "thu", dateIso = "2026-11-26")

        val streak = GamificationEngine.calculateStreakDays(
            workoutRecords = listOf(tueWorkout, thuWorkout),
            postureSessions = emptyList(),
            schedule = SeedData.initialSchedule,
            nowMs = nowMs
        )
        assertEquals(2, streak)
    }

    @Test
    fun `timestamp timer cardio interval and persisted runtime state work reliably`() {
        val t0 = 1_000_000L
        var timer = ReliableTimerState(targetDurationMs = 60_000L).startOrResume(t0)
        assertEquals(15_000L, timer.elapsedMs(t0 + 15_000L))
        timer = timer.pause(t0 + 15_000L)
        assertEquals(15_000L, timer.elapsedMs(t0 + 45_000L))
        timer = timer.startOrResume(t0 + 45_000L)
        assertEquals(25_000L, timer.elapsedMs(t0 + 55_000L))
        assertEquals(35_000L, timer.remainingMs(t0 + 55_000L))

        val cardio = CardioIntervalState(workSeconds = 40, recoverySeconds = 20, totalRounds = 3)
            .startOrResume(t0)
        val workSnap = cardio.snapshot(t0 + 10_000L)
        assertTrue(workSnap.isWorkPhase)
        assertEquals(1, workSnap.currentRound)
        assertEquals(30, workSnap.phaseRemainingSeconds)

        val recSnap = cardio.snapshot(t0 + 45_000L)
        assertFalse(recSnap.isWorkPhase)
        assertEquals(1, recSnap.currentRound)
        assertEquals(15, recSnap.phaseRemainingSeconds)

        // PersistedRuntimeState round-trip preserves active timers and workout sets across app reopen
        val runtime = PersistedRuntimeState(
            plankTimer = timer,
            cardioIntervalTimer = cardio,
            activeWorkout = ActiveWorkoutState(
                sessionId = "sess_1",
                dayKey = DayOfWeekKey.MONDAY,
                workoutName = "Strength A + Posture",
                isRecoverySession = false,
                exerciseIds = listOf("incline_push_ups"),
                completedSetKeys = setOf("sess_1_incline_push_ups_1"),
                sessionXpEarned = 10
            )
        )
        val json = AthleticaJson.runtimeStateAdapter.toJson(runtime)
        val restored = AthleticaJson.runtimeStateAdapter.fromJson(json)
        assertNotNull(restored)
        assertTrue(restored!!.plankTimer.isRunning)
        val active = restored.activeWorkout!!
        assertEquals(10, active.sessionXpEarned)
        assertTrue(active.completedSetKeys.contains("sess_1_incline_push_ups_1"))
    }

    @Test
    fun `gamification levels ranks safety check-ins and recovery recency work correctly`() {
        val lvl1 = GamificationEngine.calculateLevelProgress(0)
        assertEquals(1, lvl1.level)
        assertEquals(FitnessRank.ROOKIE, lvl1.rank)

        val lvl6 = GamificationEngine.calculateLevelProgress(GamificationEngine.xpRequiredForLevel(6))
        assertEquals(6, lvl6.level)
        assertEquals(FitnessRank.TRAINEE, lvl6.rank)

        val painCheck = ReadinessCheckIn(
            muscleFeeling = ReadinessChoice.PAIN_OR_SYMPTOMS,
            hasUnusualPain = true
        )
        assertTrue(painCheck.requiresImmediateStop)

        val fatigueCheck = ReadinessCheckIn(
            muscleFeeling = ReadinessChoice.SIGNIFICANT_SORENESS,
            feelsRecoveredFromLast = false
        )
        assertFalse(fatigueCheck.requiresImmediateStop)
        assertTrue(fatigueCheck.recommendsRecoveryInstead)

        val nowMs = 1_700_000_000_000L
        val recentHighFatigue = SeedData.createInitialPendingSession(nowMs)
        val friday = SeedData.initialSchedule.first { it.dayKey == DayOfWeekKey.FRIDAY }
        assertTrue(GamificationEngine.evaluateRecoveryGuidance(recentHighFatigue, friday, nowMs).shouldRecommendRecovery)

        // Stale high fatigue (> 48h ago) should NOT permanently block a normal training day
        val staleHighFatigue = recentHighFatigue.copy(timestampMs = nowMs - 72L * 3600_000L)
        assertFalse(GamificationEngine.evaluateRecoveryGuidance(staleHighFatigue, friday, nowMs).shouldRecommendRecovery)
    }

    @Test
    fun `JSON backup export and import round trip sanitizes records and rejects invalid input`() {
        val dupA = SeedData.createInitialPendingSession(1_700_000_000_000L).copy(xpEarned = -10, durationMinutes = 0)
        val dupB = dupA.copy(notes = "duplicate id")
        val backup = AthleticaBackup(
            schemaVersion = 1,
            exportedAtIso = "2026-11-26T12:00:00Z",
            profile = UserProfile(name = "Yshué", darkTheme = true),
            schedule = SeedData.initialSchedule,
            workoutRecords = listOf(dupA, dupB),
            postureSessions = emptyList(),
            equipment = SeedData.initialEquipment
        )
        val json = AthleticaJson.exportBackup(backup)
        val parsed = AthleticaJson.parseBackup(json)
        assertTrue(parsed.isSuccess)
        val restored = parsed.getOrThrow()
        assertEquals("Yshué", restored.profile.name)
        assertEquals(7, restored.schedule.size)
        assertEquals(1, restored.workoutRecords.size)
        assertEquals(0, restored.workoutRecords.first().xpEarned)
        assertEquals(1, restored.workoutRecords.first().durationMinutes)

        assertTrue(AthleticaJson.parseBackup("{ invalid json }").isFailure)
        assertTrue(AthleticaJson.parseBackup("   ").isFailure)
    }
}
