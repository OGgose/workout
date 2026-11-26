package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.AthleticaRepository
import com.example.domain.DayOfWeekKey
import com.example.domain.FitnessRank
import com.example.domain.GamificationEngine
import com.example.domain.ReadinessCheckIn
import com.example.domain.ReadinessChoice
import com.example.domain.ReliableTimerState
import com.example.domain.SeedData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Project Athletica`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Project Athletica", appName)
    }

    @Test
    fun `initial seeding and JSON backup restore round trip works`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getInstance(context)
        val repo = AthleticaRepository(db)
        repo.resetAllData()

        val profile = repo.profileFlow.first()
        assertEquals("Yshué", profile.name)
        assertEquals("5'5\"", profile.height)
        assertEquals("Beginner", profile.experience)

        val schedule = repo.scheduleFlow.first()
        assertEquals(7, schedule.size)
        assertTrue(schedule.first { it.dayKey == DayOfWeekKey.WEDNESDAY }.isRecoveryDay)
        assertTrue(schedule.first { it.dayKey == DayOfWeekKey.SUNDAY }.isRestDay)

        val workouts = repo.workoutRecordsFlow.first()
        assertEquals(1, workouts.size)
        assertTrue(workouts.first().isPendingConfirmation)
        assertEquals(0, workouts.first().totalSetsCompleted)

        // Swap Monday & Tuesday and export/import JSON
        repo.swapScheduleDays(DayOfWeekKey.MONDAY, DayOfWeekKey.TUESDAY)
        val backupJson = repo.createBackupJson()
        repo.resetAllData()
        val restoreResult = repo.restoreBackupJson(backupJson)
        assertTrue(restoreResult.isSuccess)
        val restoredMon = repo.scheduleFlow.first().first { it.dayKey == DayOfWeekKey.MONDAY }
        assertEquals("Light Cardio", restoredMon.title)
    }

    @Test
    fun `timestamp timer accurately tracks pause and resume`() {
        val t0 = 1_000_000L
        var timer = ReliableTimerState(targetDurationMs = 60_000L).startOrResume(t0)
        assertEquals(15_000L, timer.elapsedMs(t0 + 15_000L))
        timer = timer.pause(t0 + 15_000L)
        assertEquals(15_000L, timer.elapsedMs(t0 + 45_000L)) // paused 30s
        timer = timer.startOrResume(t0 + 45_000L)
        assertEquals(25_000L, timer.elapsedMs(t0 + 55_000L))
        assertEquals(35_000L, timer.remainingMs(t0 + 55_000L))
    }

    @Test
    fun `gamification ranks and safety checks behave as specified`() {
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

        // Recovery guidance recommends recovery after Thursday's initial high leg fatigue
        val initialPending = SeedData.createInitialPendingSession()
        val friday = SeedData.initialSchedule.first { it.dayKey == DayOfWeekKey.FRIDAY }
        val guidance = GamificationEngine.evaluateRecoveryGuidance(initialPending, friday)
        assertTrue(guidance.shouldRecommendRecovery)
    }
}
