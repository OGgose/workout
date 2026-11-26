package com.example.domain

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UserProfile(
    val name: String = "Yshué",
    val height: String = "5'5\"",
    val experience: String = "Beginner",
    val trainingLocation: String = "Home gym",
    val availableSessionTime: String = "20–30 minutes",
    val preferredTrainingTime: String = "Flexible",
    val primaryObjective: String = "General athletic fitness and strength development",
    val secondaryObjectives: String = "Endurance, mobility, coordination and posture",
    val darkTheme: Boolean = true,
    val soundEnabled: Boolean = true,
    val showDetailedXp: Boolean = true,
    val resistanceBandConfirmed: Boolean = false,
    val resistanceBandType: String = "Unconfirmed (handles attached)"
)

enum class DayOfWeekKey(val shortLabel: String, val fullLabel: String, val orderIndex: Int) {
    MONDAY("Mon", "Monday", 1),
    TUESDAY("Tue", "Tuesday", 2),
    WEDNESDAY("Wed", "Wednesday", 3),
    THURSDAY("Thu", "Thursday", 4),
    FRIDAY("Fri", "Friday", 5),
    SATURDAY("Sat", "Saturday", 6),
    SUNDAY("Sun", "Sunday", 7)
}

@JsonClass(generateAdapter = true)
data class ScheduleDay(
    val dayKey: DayOfWeekKey,
    val title: String,
    val subtitle: String,
    val estimatedMinutes: Int,
    val exerciseIds: List<String>,
    val isRecoveryDay: Boolean,
    val isRestDay: Boolean = false,
    val notes: String = ""
)

enum class ExerciseCategory(val label: String) {
    CHEST("Chest"),
    BACK("Back"),
    SHOULDERS("Shoulders"),
    ARMS("Arms"),
    LEGS("Legs"),
    CORE("Core"),
    CARDIO("Cardio"),
    MOBILITY("Mobility"),
    POSTURE("Posture")
}

enum class ExerciseDiagramType {
    INCLINE_PUSH_UP,
    WALL_PUSH_UP,
    SQUAT,
    GLUTE_BRIDGE,
    BIRD_DOG,
    CALF_RAISE,
    REVERSE_LUNGE,
    DUMBBELL_CURL,
    FOREARM_PLANK,
    WALL_ANGEL,
    CHIN_TUCK,
    SHOULDER_SQUEEZE,
    CAT_COW,
    WALKING,
    STEP_UP,
    SHADOWBOXING,
    WARMUP_MOBILITY,
    COOLDOWN_STRETCH
}

enum class HomeAttributeKey(val label: String) {
    UPPER_BODY_STRENGTH("Upper-body strength"),
    LOWER_BODY_STRENGTH("Lower-body strength"),
    CORE_STABILITY("Core stability"),
    CARDIO_ENDURANCE("Cardiovascular endurance"),
    MOBILITY("Mobility"),
    COORDINATION("Coordination")
}

enum class DetailedAttributeKey(val label: String) {
    ARMS("Arms"),
    CHEST("Chest"),
    BACK("Back"),
    LEGS("Legs"),
    CORE("Core"),
    ENDURANCE("Endurance"),
    MOBILITY("Mobility")
}

data class Exercise(
    val id: String,
    val name: String,
    val category: ExerciseCategory,
    val muscleGroups: String,
    val difficulty: String,
    val equipment: String,
    val instructions: String,
    val defaultSets: Int,
    val defaultReps: Int,
    val defaultDurationSeconds: Int,
    val repsLabel: String,
    val isTimeBased: Boolean,
    val restSeconds: Int,
    val commonMistakes: String,
    val safetyNotes: String,
    val xpPerSet: Int,
    val homeAttributes: List<HomeAttributeKey>,
    val detailedAttribute: DetailedAttributeKey,
    val diagramType: ExerciseDiagramType,
    val isBeginnerSafe: Boolean = true,
    val isPostureFocused: Boolean = false
)

@JsonClass(generateAdapter = true)
data class EquipmentItem(
    val id: String,
    val name: String,
    val statusNote: String,
    val isEnabledForBeginner: Boolean,
    val requiresConfirmation: Boolean = false,
    val isConfirmed: Boolean = true
)

enum class FitnessRank(val title: String, val minLevel: Int, val maxLevel: Int) {
    ROOKIE("Rookie", 1, 5),
    TRAINEE("Trainee", 6, 10),
    ATHLETE("Athlete", 11, 20),
    ADVANCED_ATHLETE("Advanced Athlete", 21, 35),
    ELITE("Elite", 36, 50)
}

data class LevelProgress(
    val level: Int,
    val rank: FitnessRank,
    val totalXp: Int,
    val currentLevelFloorXp: Int,
    val nextLevelXp: Int,
    val xpIntoLevel: Int,
    val xpNeededForNext: Int,
    val fraction: Float
)

enum class AchievementId {
    FIRST_STEPS,
    CONSISTENCY,
    IRON_FOUNDATION,
    CORE_BUILDER,
    ENDURANCE,
    POSTURE_PRACTICE,
    ONE_WEEK_STRONG
}

data class AchievementStatus(
    val id: AchievementId,
    val title: String,
    val description: String,
    val currentProgress: Int,
    val targetProgress: Int,
    val isUnlocked: Boolean
)

enum class ReadinessChoice(val label: String, val description: String) {
    FEELING_GOOD("Feeling good", "Ready for today's planned training at comfortable effort."),
    MILD_SORENESS("Mild muscle soreness", "Normal beginner adaptation. Keep movements controlled."),
    SIGNIFICANT_SORENESS("Significant soreness", "Recovery day or gentle mobility is recommended today."),
    UNUSUALLY_TIRED("Feeling unusually tired", "Prioritize rest or light recovery movement today."),
    PAIN_OR_SYMPTOMS("Pain or unusual symptoms", "Stop workout flow and consult a trusted adult or medical advisor.")
}

@JsonClass(generateAdapter = true)
data class ReadinessCheckIn(
    val muscleFeeling: ReadinessChoice = ReadinessChoice.FEELING_GOOD,
    val hasUnusualPain: Boolean = false,
    val hasDizzinessOrWeakness: Boolean = false,
    val feelsRecoveredFromLast: Boolean = true
) {
    val requiresImmediateStop: Boolean
        get() = muscleFeeling == ReadinessChoice.PAIN_OR_SYMPTOMS || hasUnusualPain || hasDizzinessOrWeakness

    val recommendsRecoveryInstead: Boolean
        get() = !requiresImmediateStop && (
            muscleFeeling == ReadinessChoice.SIGNIFICANT_SORENESS ||
                muscleFeeling == ReadinessChoice.UNUSUALLY_TIRED ||
                !feelsRecoveredFromLast
            )
}

@JsonClass(generateAdapter = true)
data class WorkoutExerciseSummary(
    val exerciseId: String,
    val exerciseName: String,
    val categoryName: String,
    val setsCompleted: Int,
    val repsPerSetCompleted: List<Int>,
    val durationSecondsLogged: Int,
    val xpAwarded: Int
)

@JsonClass(generateAdapter = true)
data class WorkoutRecord(
    val id: String,
    val dateIso: String,
    val timestampMs: Long,
    val dayOfWeek: DayOfWeekKey,
    val workoutName: String,
    val durationMinutes: Int,
    val exercisesPerformed: List<WorkoutExerciseSummary>,
    val totalSetsCompleted: Int,
    val totalRepsCompleted: Int,
    val timerRecordsSummary: String,
    val perceivedDifficulty: String,
    val fatigueFeedback: String,
    val notes: String,
    val xpEarned: Int,
    val isPendingConfirmation: Boolean = false,
    val isRecoverySession: Boolean = false,
    val isCardioSession: Boolean = false,
    val isStrengthSession: Boolean = false,
    val isPostureSession: Boolean = false,
    val bestPlankSeconds: Int = 0
)

@JsonClass(generateAdapter = true)
data class PostureSessionRecord(
    val id: String,
    val dateIso: String,
    val timestampMs: Long,
    val exercisesCompleted: List<String>,
    val durationMinutes: Int,
    val notes: String,
    val xpEarned: Int
)

@JsonClass(generateAdapter = true)
data class ReliableTimerState(
    val targetDurationMs: Long,
    val startedAtEpochMs: Long? = null,
    val accumulatedElapsedMs: Long = 0L,
    val isRunning: Boolean = false
) {
    fun elapsedMs(nowMs: Long = System.currentTimeMillis()): Long {
        val liveDelta = if (isRunning && startedAtEpochMs != null) {
            (nowMs - startedAtEpochMs).coerceAtLeast(0L)
        } else {
            0L
        }
        return accumulatedElapsedMs + liveDelta
    }

    fun remainingMs(nowMs: Long = System.currentTimeMillis()): Long {
        return (targetDurationMs - elapsedMs(nowMs)).coerceAtLeast(0L)
    }

    fun isFinished(nowMs: Long = System.currentTimeMillis()): Boolean {
        return targetDurationMs > 0L && elapsedMs(nowMs) >= targetDurationMs
    }

    fun startOrResume(nowMs: Long = System.currentTimeMillis()): ReliableTimerState {
        if (isRunning) return this
        return copy(startedAtEpochMs = nowMs, isRunning = true)
    }

    fun pause(nowMs: Long = System.currentTimeMillis()): ReliableTimerState {
        if (!isRunning) return this
        return copy(
            accumulatedElapsedMs = elapsedMs(nowMs),
            startedAtEpochMs = null,
            isRunning = false
        )
    }

    fun reset(newTargetMs: Long = targetDurationMs): ReliableTimerState {
        return ReliableTimerState(
            targetDurationMs = newTargetMs,
            startedAtEpochMs = null,
            accumulatedElapsedMs = 0L,
            isRunning = false
        )
    }
}

@JsonClass(generateAdapter = true)
data class CardioIntervalState(
    val workSeconds: Int = 40,
    val recoverySeconds: Int = 20,
    val totalRounds: Int = 5,
    val startedAtEpochMs: Long? = null,
    val accumulatedElapsedMs: Long = 0L,
    val isRunning: Boolean = false
) {
    data class Snapshot(
        val currentRound: Int,
        val totalRounds: Int,
        val isWorkPhase: Boolean,
        val phaseRemainingSeconds: Int,
        val totalRemainingSeconds: Int,
        val isComplete: Boolean
    )

    fun snapshot(nowMs: Long = System.currentTimeMillis()): Snapshot {
        val elapsedMs = accumulatedElapsedMs + if (isRunning && startedAtEpochMs != null) {
            (nowMs - startedAtEpochMs).coerceAtLeast(0L)
        } else {
            0L
        }
        val elapsedSec = (elapsedMs / 1000L).toInt()
        val roundDuration = (workSeconds + recoverySeconds).coerceAtLeast(1)
        val totalSeconds = totalRounds * roundDuration
        if (elapsedSec >= totalSeconds) {
            return Snapshot(
                currentRound = totalRounds,
                totalRounds = totalRounds,
                isWorkPhase = false,
                phaseRemainingSeconds = 0,
                totalRemainingSeconds = 0,
                isComplete = true
            )
        }
        val roundIndex = (elapsedSec / roundDuration) + 1
        val secInRound = elapsedSec % roundDuration
        val isWork = secInRound < workSeconds
        val phaseRem = if (isWork) workSeconds - secInRound else roundDuration - secInRound
        return Snapshot(
            currentRound = roundIndex,
            totalRounds = totalRounds,
            isWorkPhase = isWork,
            phaseRemainingSeconds = phaseRem,
            totalRemainingSeconds = totalSeconds - elapsedSec,
            isComplete = false
        )
    }

    fun startOrResume(nowMs: Long = System.currentTimeMillis()): CardioIntervalState =
        if (isRunning) this else copy(startedAtEpochMs = nowMs, isRunning = true)

    fun pause(nowMs: Long = System.currentTimeMillis()): CardioIntervalState {
        if (!isRunning) return this
        val liveDelta = if (startedAtEpochMs != null) (nowMs - startedAtEpochMs).coerceAtLeast(0L) else 0L
        return copy(
            accumulatedElapsedMs = accumulatedElapsedMs + liveDelta,
            startedAtEpochMs = null,
            isRunning = false
        )
    }

    fun reset(): CardioIntervalState = copy(
        startedAtEpochMs = null,
        accumulatedElapsedMs = 0L,
        isRunning = false
    )
}

@JsonClass(generateAdapter = true)
data class ActiveWorkoutState(
    val sessionId: String,
    val dayKey: DayOfWeekKey,
    val workoutName: String,
    val isRecoverySession: Boolean,
    val exerciseIds: List<String>,
    val currentExerciseIndex: Int = 0,
    val currentSetNumber: Int = 1,
    val adjustedReps: Int = 8,
    val completedSetKeys: Set<String> = emptySet(),
    val skippedExerciseIds: Set<String> = emptySet(),
    val exerciseSummaries: Map<String, WorkoutExerciseSummary> = emptyMap(),
    val workoutTimer: ReliableTimerState = ReliableTimerState(targetDurationMs = 0L),
    val restTimer: ReliableTimerState = ReliableTimerState(targetDurationMs = 60_000L),
    val exerciseTimer: ReliableTimerState = ReliableTimerState(targetDurationMs = 60_000L),
    val isPaused: Boolean = false,
    val sessionXpEarned: Int = 0,
    val lastSetXpBanner: String? = null,
    val bestPlankSecondsInSession: Int = 0,
    val timerRecordsLog: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PersistedRuntimeState(
    val plankTimer: ReliableTimerState = ReliableTimerState(targetDurationMs = 20_000L),
    val standaloneRestTimer: ReliableTimerState = ReliableTimerState(targetDurationMs = 60_000L),
    val exerciseTimer: ReliableTimerState = ReliableTimerState(targetDurationMs = 180_000L),
    val cardioIntervalTimer: CardioIntervalState = CardioIntervalState(),
    val activeWorkout: ActiveWorkoutState? = null
)

@JsonClass(generateAdapter = true)
data class AthleticaBackup(
    val schemaVersion: Int = 1,
    val exportedAtIso: String,
    val profile: UserProfile,
    val schedule: List<ScheduleDay>,
    val workoutRecords: List<WorkoutRecord>,
    val postureSessions: List<PostureSessionRecord>,
    val equipment: List<EquipmentItem>
)
