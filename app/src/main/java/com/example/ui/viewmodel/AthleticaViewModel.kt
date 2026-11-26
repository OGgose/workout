package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AthleticaRepository
import com.example.data.SoundAndHapticsHelper
import com.example.domain.AchievementStatus
import com.example.domain.ActiveWorkoutState
import com.example.domain.CardioIntervalState
import com.example.domain.DateUtils
import com.example.domain.DayOfWeekKey
import com.example.domain.DetailedAttributeKey
import com.example.domain.EquipmentItem
import com.example.domain.FitnessRank
import com.example.domain.GamificationEngine
import com.example.domain.HomeAttributeKey
import com.example.domain.LevelProgress
import com.example.domain.PersistedRuntimeState
import com.example.domain.PostureSessionRecord
import com.example.domain.ReliableTimerState
import com.example.domain.ScheduleDay
import com.example.domain.SeedData
import com.example.domain.UserProfile
import com.example.domain.WorkoutExerciseSummary
import com.example.domain.WorkoutRecord
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class DashboardQuickStats(
    val totalWorkouts: Int = 0,
    val totalExerciseMinutes: Int = 0,
    val totalSetsCompleted: Int = 0,
    val bestPlankSeconds: Int = 0,
    val totalCardioSessions: Int = 0,
    val weeklyCompletionPercent: Int = 0
)

data class AthleticaUiState(
    val isReady: Boolean = false,
    val profile: UserProfile = SeedData.initialProfile,
    val equipment: List<EquipmentItem> = SeedData.initialEquipment,
    val schedule: List<ScheduleDay> = SeedData.initialSchedule,
    val workoutRecords: List<WorkoutRecord> = emptyList(),
    val postureSessions: List<PostureSessionRecord> = emptyList(),
    val levelProgress: LevelProgress = GamificationEngine.calculateLevelProgress(0),
    val streakDays: Int = 0,
    val homeAttributes: Map<HomeAttributeKey, Int> = emptyMap(),
    val detailedAttributes: Map<DetailedAttributeKey, Int> = emptyMap(),
    val achievements: List<AchievementStatus> = emptyList(),
    val quickStats: DashboardQuickStats = DashboardQuickStats(),
    val todayDayKey: DayOfWeekKey = SeedData.currentDayOfWeekKey(),
    val recoveryGuidance: GamificationEngine.RecoveryGuidance = GamificationEngine.evaluateRecoveryGuidance(
        null,
        SeedData.initialSchedule.first()
    ),
    val pendingConfirmationRecord: WorkoutRecord? = null,
    val plankTimer: ReliableTimerState = ReliableTimerState(targetDurationMs = 20_000L),
    val standaloneRestTimer: ReliableTimerState = ReliableTimerState(targetDurationMs = 60_000L),
    val exerciseTimer: ReliableTimerState = ReliableTimerState(targetDurationMs = 180_000L),
    val cardioIntervalTimer: CardioIntervalState = CardioIntervalState(),
    val nowMs: Long = System.currentTimeMillis(),
    val activeWorkout: ActiveWorkoutState? = null,
    val safetyCheckTargetDay: ScheduleDay? = null,
    val rankUpBanner: FitnessRank? = null,
    val statusMessage: String? = null
)

class AthleticaViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val repository = AthleticaRepository(database)
    private val soundHelper = SoundAndHapticsHelper(application)

    private val _plankTimer = MutableStateFlow(ReliableTimerState(targetDurationMs = 20_000L))
    private val _standaloneRestTimer = MutableStateFlow(ReliableTimerState(targetDurationMs = 60_000L))
    private val _exerciseTimer = MutableStateFlow(ReliableTimerState(targetDurationMs = 180_000L))
    private val _cardioIntervalTimer = MutableStateFlow(CardioIntervalState())
    private val _activeWorkout = MutableStateFlow<ActiveWorkoutState?>(null)
    private val _safetyCheckTargetDay = MutableStateFlow<ScheduleDay?>(null)
    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    private val _rankUpBanner = MutableStateFlow<FitnessRank?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _isSeeded = MutableStateFlow(false)

    private var lastRestChimeSessionTime = 0L
    private var lastLiveExerciseChimeTime = 0L
    private var lastPlankChimeTime = 0L
    private var lastStandaloneRestChimeTime = 0L
    private var lastExerciseChimeTime = 0L
    private var lastCardioPhaseKey: String? = null

    private data class TimerBundle(
        val plank: ReliableTimerState,
        val rest: ReliableTimerState,
        val exercise: ReliableTimerState,
        val cardio: CardioIntervalState,
        val activeWorkout: ActiveWorkoutState?,
        val nowMs: Long
    )

    private val timerBundleFlow = combine(
        _plankTimer,
        _standaloneRestTimer,
        _exerciseTimer,
        _cardioIntervalTimer,
        _activeWorkout,
        _nowMs
    ) { values ->
        TimerBundle(
            plank = values[0] as ReliableTimerState,
            rest = values[1] as ReliableTimerState,
            exercise = values[2] as ReliableTimerState,
            cardio = values[3] as CardioIntervalState,
            activeWorkout = values[4] as ActiveWorkoutState?,
            nowMs = values[5] as Long
        )
    }

    private data class DataBundle(
        val profile: UserProfile,
        val equipment: List<EquipmentItem>,
        val schedule: List<ScheduleDay>,
        val workouts: List<WorkoutRecord>,
        val postures: List<PostureSessionRecord>
    )

    private val dataBundleFlow = combine(
        repository.profileFlow,
        repository.equipmentFlow,
        repository.scheduleFlow,
        repository.workoutRecordsFlow,
        repository.postureSessionsFlow
    ) { profile, equipment, schedule, workouts, postures ->
        DataBundle(profile, equipment, schedule, workouts, postures)
    }

    val uiState: StateFlow<AthleticaUiState> = combine(
        dataBundleFlow,
        timerBundleFlow,
        _safetyCheckTargetDay,
        _rankUpBanner,
        _statusMessage,
        _isSeeded
    ) { values ->
        val data = values[0] as DataBundle
        val timers = values[1] as TimerBundle
        val safetyTarget = values[2] as ScheduleDay?
        val rankUp = values[3] as FitnessRank?
        val statusMsg = values[4] as String?
        val seeded = values[5] as Boolean

        val totalXp = GamificationEngine.calculateTotalXp(data.workouts, data.postures)
        val levelProgress = GamificationEngine.calculateLevelProgress(totalXp)
        val todayKey = SeedData.currentDayOfWeekKey(timers.nowMs)
        val todaySchedule = data.schedule.find { it.dayKey == todayKey } ?: data.schedule.first()
        val latestRecord = data.workouts.maxByOrNull { it.timestampMs }

        val quickStats = DashboardQuickStats(
            totalWorkouts = data.workouts.size,
            totalExerciseMinutes = data.workouts.sumOf { it.durationMinutes } +
                data.postures.sumOf { it.durationMinutes },
            totalSetsCompleted = data.workouts.sumOf { it.totalSetsCompleted },
            bestPlankSeconds = data.workouts.maxOfOrNull { it.bestPlankSeconds } ?: 0,
            totalCardioSessions = data.workouts.count { it.isCardioSession },
            weeklyCompletionPercent = GamificationEngine.weeklyCompletionRatePercent(
                data.workouts,
                data.schedule,
                timers.nowMs
            )
        )

        AthleticaUiState(
            isReady = seeded,
            profile = data.profile,
            equipment = data.equipment,
            schedule = data.schedule,
            workoutRecords = data.workouts,
            postureSessions = data.postures,
            levelProgress = levelProgress,
            streakDays = GamificationEngine.calculateStreakDays(
                data.workouts,
                data.postures,
                data.schedule,
                timers.nowMs
            ),
            homeAttributes = GamificationEngine.calculateHomeAttributeXp(data.workouts, data.postures),
            detailedAttributes = GamificationEngine.calculateDetailedAttributeXp(data.workouts, data.postures),
            achievements = GamificationEngine.evaluateAchievements(
                data.workouts,
                data.postures,
                data.schedule,
                timers.nowMs
            ),
            quickStats = quickStats,
            todayDayKey = todayKey,
            recoveryGuidance = GamificationEngine.evaluateRecoveryGuidance(
                latestRecord,
                todaySchedule,
                timers.nowMs
            ),
            pendingConfirmationRecord = data.workouts.firstOrNull { it.isPendingConfirmation },
            plankTimer = timers.plank,
            standaloneRestTimer = timers.rest,
            exerciseTimer = timers.exercise,
            cardioIntervalTimer = timers.cardio,
            nowMs = timers.nowMs,
            activeWorkout = timers.activeWorkout,
            safetyCheckTargetDay = safetyTarget,
            rankUpBanner = rankUp,
            statusMessage = statusMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AthleticaUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.loadRuntimeState()?.let { saved ->
                _plankTimer.value = saved.plankTimer
                _standaloneRestTimer.value = saved.standaloneRestTimer
                _exerciseTimer.value = saved.exerciseTimer
                _cardioIntervalTimer.value = saved.cardioIntervalTimer
                _activeWorkout.value = saved.activeWorkout
            }
            _isSeeded.value = true
        }
        startTimestampTicker()
    }

    override fun onCleared() {
        super.onCleared()
        soundHelper.release()
    }

    private fun persistRuntimeState() {
        val snapshot = PersistedRuntimeState(
            plankTimer = _plankTimer.value,
            standaloneRestTimer = _standaloneRestTimer.value,
            exerciseTimer = _exerciseTimer.value,
            cardioIntervalTimer = _cardioIntervalTimer.value,
            activeWorkout = _activeWorkout.value
        )
        viewModelScope.launch {
            repository.saveRuntimeState(snapshot)
        }
    }

    private fun startTimestampTicker() {
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _nowMs.value = now
                checkTimerCompletions(now)
                delay(250L)
            }
        }
    }

    private fun checkTimerCompletions(now: Long) {
        val soundEnabled = uiState.value.profile.soundEnabled
        var runtimeChanged = false

        val plank = _plankTimer.value
        if (plank.isRunning && plank.isFinished(now) && now - lastPlankChimeTime > 3000L) {
            lastPlankChimeTime = now
            _plankTimer.value = plank.pause(now)
            soundHelper.notifyTimerComplete(soundEnabled)
            runtimeChanged = true
        }

        val rest = _standaloneRestTimer.value
        if (rest.isRunning && rest.isFinished(now) && now - lastStandaloneRestChimeTime > 3000L) {
            lastStandaloneRestChimeTime = now
            _standaloneRestTimer.value = rest.pause(now)
            soundHelper.notifyTimerComplete(soundEnabled)
            runtimeChanged = true
        }

        val exTimer = _exerciseTimer.value
        if (exTimer.isRunning && exTimer.isFinished(now) && now - lastExerciseChimeTime > 3000L) {
            lastExerciseChimeTime = now
            _exerciseTimer.value = exTimer.pause(now)
            soundHelper.notifyTimerComplete(soundEnabled)
            runtimeChanged = true
        }

        val cardio = _cardioIntervalTimer.value
        if (cardio.isRunning) {
            val snap = cardio.snapshot(now)
            val phaseKey = "${snap.currentRound}_${snap.isWorkPhase}_${snap.isComplete}"
            if (lastCardioPhaseKey != null && lastCardioPhaseKey != phaseKey) {
                soundHelper.notifyTimerComplete(soundEnabled)
            }
            lastCardioPhaseKey = phaseKey
            if (snap.isComplete) {
                _cardioIntervalTimer.value = cardio.pause(now)
                runtimeChanged = true
            }
        } else {
            lastCardioPhaseKey = null
        }

        val active = _activeWorkout.value
        if (active != null) {
            var updatedActive = active
            if (active.restTimer.isRunning && active.restTimer.isFinished(now) &&
                now - lastRestChimeSessionTime > 3000L
            ) {
                lastRestChimeSessionTime = now
                updatedActive = updatedActive.copy(restTimer = updatedActive.restTimer.pause(now))
                soundHelper.notifyTimerComplete(soundEnabled)
                runtimeChanged = true
            }
            if (active.exerciseTimer.isRunning && active.exerciseTimer.isFinished(now) &&
                now - lastLiveExerciseChimeTime > 3000L
            ) {
                lastLiveExerciseChimeTime = now
                updatedActive = updatedActive.copy(exerciseTimer = updatedActive.exerciseTimer.pause(now))
                soundHelper.notifyTimerComplete(soundEnabled)
                runtimeChanged = true
            }
            if (updatedActive !== active) {
                _activeWorkout.value = updatedActive
            }
        }

        if (runtimeChanged) {
            persistRuntimeState()
        }
    }

    private fun checkAndTriggerRankUp(previousTotalXp: Int, addedXp: Int) {
        if (addedXp <= 0) return
        val oldRank = GamificationEngine.calculateLevelProgress(previousTotalXp).rank
        val newRank = GamificationEngine.calculateLevelProgress(previousTotalXp + addedXp).rank
        if (newRank.minLevel > oldRank.minLevel) {
            _rankUpBanner.value = newRank
        }
    }

    // --- Safety Check-In & Live Workout ---

    fun requestStartWorkout(day: ScheduleDay) {
        _safetyCheckTargetDay.value = day
    }

    fun dismissSafetyCheck() {
        _safetyCheckTargetDay.value = null
    }

    fun beginWorkoutFromCheckIn(day: ScheduleDay, useRecoveryAlternative: Boolean) {
        _safetyCheckTargetDay.value = null
        val exerciseIds = if (useRecoveryAlternative) {
            listOf("comfortable_walking", "cat_cow", "wall_angels", "chin_tucks", "cooldown_stretch")
        } else {
            day.exerciseIds.ifEmpty {
                listOf("comfortable_walking", "cat_cow", "wall_angels")
            }
        }
        val firstEx = SeedData.exerciseMap[exerciseIds.first()]
        val now = System.currentTimeMillis()
        _activeWorkout.value = ActiveWorkoutState(
            sessionId = UUID.randomUUID().toString(),
            dayKey = day.dayKey,
            workoutName = if (useRecoveryAlternative) "Recovery & Mobility Flow" else day.title,
            isRecoverySession = useRecoveryAlternative || day.isRecoveryDay,
            exerciseIds = exerciseIds,
            currentExerciseIndex = 0,
            currentSetNumber = 1,
            adjustedReps = firstEx?.defaultReps ?: 8,
            workoutTimer = ReliableTimerState(targetDurationMs = 0L).startOrResume(now),
            restTimer = ReliableTimerState(targetDurationMs = ((firstEx?.restSeconds ?: 60) * 1000L)),
            exerciseTimer = ReliableTimerState(
                targetDurationMs = ((firstEx?.defaultDurationSeconds ?: 60).coerceAtLeast(10) * 1000L)
            )
        )
        persistRuntimeState()
    }

    fun adjustLiveReps(delta: Int) {
        _activeWorkout.update { state ->
            state?.copy(adjustedReps = (state.adjustedReps + delta).coerceIn(1, 100))
        }
        persistRuntimeState()
    }

    fun completeCurrentSet() {
        val state = _activeWorkout.value ?: return
        val exId = state.exerciseIds.getOrNull(state.currentExerciseIndex) ?: return
        val exercise = SeedData.exerciseMap[exId] ?: return
        val setKey = "${state.sessionId}_${exId}_${state.currentSetNumber}"
        if (state.completedSetKeys.contains(setKey)) {
            _statusMessage.value = "Set ${state.currentSetNumber} already logged (duplicate XP prevented)."
            return
        }

        val now = System.currentTimeMillis()
        val xpAward = exercise.xpPerSet
        val existingSummary = state.exerciseSummaries[exId]
        val actualElapsedSec = (state.exerciseTimer.elapsedMs(now) / 1000L).toInt()
        val loggedDuration = if (exercise.isTimeBased) {
            if (actualElapsedSec > 0) actualElapsedSec else exercise.defaultDurationSeconds
        } else {
            0
        }
        val updatedSummary = if (existingSummary == null) {
            WorkoutExerciseSummary(
                exerciseId = exId,
                exerciseName = exercise.name,
                categoryName = exercise.category.label,
                setsCompleted = 1,
                repsPerSetCompleted = if (exercise.isTimeBased) emptyList() else listOf(state.adjustedReps),
                durationSecondsLogged = loggedDuration,
                xpAwarded = xpAward
            )
        } else {
            existingSummary.copy(
                setsCompleted = existingSummary.setsCompleted + 1,
                repsPerSetCompleted = if (exercise.isTimeBased) existingSummary.repsPerSetCompleted
                else existingSummary.repsPerSetCompleted + state.adjustedReps,
                durationSecondsLogged = existingSummary.durationSecondsLogged + loggedDuration,
                xpAwarded = existingSummary.xpAwarded + xpAward
            )
        }

        val newBestPlank = if (exId == "forearm_planks") {
            maxOf(state.bestPlankSecondsInSession, loggedDuration)
        } else {
            state.bestPlankSecondsInSession
        }

        val newTimerLogs = if (exercise.isTimeBased) {
            state.timerRecordsLog + "${exercise.name}: ${loggedDuration}s"
        } else {
            state.timerRecordsLog
        }

        val restDurationMs = (exercise.restSeconds.coerceAtLeast(15) * 1000L)
        val startedRestTimer = ReliableTimerState(targetDurationMs = restDurationMs).startOrResume(now)
        soundHelper.vibrateShort()

        _activeWorkout.value = state.copy(
            completedSetKeys = state.completedSetKeys + setKey,
            exerciseSummaries = state.exerciseSummaries + (exId to updatedSummary),
            sessionXpEarned = state.sessionXpEarned + xpAward,
            lastSetXpBanner = "+$xpAward XP · Set ${state.currentSetNumber} Logged!",
            restTimer = startedRestTimer,
            exerciseTimer = state.exerciseTimer.pause(now),
            bestPlankSecondsInSession = newBestPlank,
            timerRecordsLog = newTimerLogs
        )
        persistRuntimeState()
    }

    fun advanceAfterSetOrMoveNext() {
        val state = _activeWorkout.value ?: return
        val exId = state.exerciseIds.getOrNull(state.currentExerciseIndex) ?: return
        val exercise = SeedData.exerciseMap[exId] ?: return
        val now = System.currentTimeMillis()

        if (state.currentSetNumber < exercise.defaultSets) {
            _activeWorkout.value = state.copy(
                currentSetNumber = state.currentSetNumber + 1,
                lastSetXpBanner = null,
                restTimer = state.restTimer.reset(exercise.restSeconds * 1000L),
                exerciseTimer = ReliableTimerState(
                    targetDurationMs = (exercise.defaultDurationSeconds.coerceAtLeast(10) * 1000L)
                )
            )
        } else if (state.currentExerciseIndex < state.exerciseIds.lastIndex) {
            val nextIdx = state.currentExerciseIndex + 1
            val nextEx = SeedData.exerciseMap[state.exerciseIds[nextIdx]]
            _activeWorkout.value = state.copy(
                currentExerciseIndex = nextIdx,
                currentSetNumber = 1,
                adjustedReps = nextEx?.defaultReps ?: 8,
                lastSetXpBanner = null,
                restTimer = state.restTimer.reset(((nextEx?.restSeconds ?: 60) * 1000L)),
                exerciseTimer = ReliableTimerState(
                    targetDurationMs = ((nextEx?.defaultDurationSeconds ?: 60).coerceAtLeast(10) * 1000L)
                )
            )
        } else {
            _activeWorkout.value = state.copy(
                lastSetXpBanner = "All exercises reviewed! Tap End & Save Workout when ready.",
                restTimer = state.restTimer.pause(now)
            )
        }
        persistRuntimeState()
    }

    fun skipCurrentExercise() {
        val state = _activeWorkout.value ?: return
        val exId = state.exerciseIds.getOrNull(state.currentExerciseIndex) ?: return
        if (state.currentExerciseIndex < state.exerciseIds.lastIndex) {
            val nextIdx = state.currentExerciseIndex + 1
            val nextEx = SeedData.exerciseMap[state.exerciseIds[nextIdx]]
            _activeWorkout.value = state.copy(
                currentExerciseIndex = nextIdx,
                currentSetNumber = 1,
                adjustedReps = nextEx?.defaultReps ?: 8,
                skippedExerciseIds = state.skippedExerciseIds + exId,
                lastSetXpBanner = null,
                restTimer = ReliableTimerState(targetDurationMs = ((nextEx?.restSeconds ?: 60) * 1000L)),
                exerciseTimer = ReliableTimerState(
                    targetDurationMs = ((nextEx?.defaultDurationSeconds ?: 60).coerceAtLeast(10) * 1000L)
                )
            )
        } else {
            _activeWorkout.value = state.copy(
                skippedExerciseIds = state.skippedExerciseIds + exId,
                lastSetXpBanner = "Last exercise skipped. Tap End & Save Workout."
            )
        }
        persistRuntimeState()
    }

    fun toggleLiveWorkoutPause() {
        val state = _activeWorkout.value ?: return
        val now = System.currentTimeMillis()
        if (state.isPaused) {
            _activeWorkout.value = state.copy(
                isPaused = false,
                workoutTimer = state.workoutTimer.startOrResume(now)
            )
        } else {
            _activeWorkout.value = state.copy(
                isPaused = true,
                workoutTimer = state.workoutTimer.pause(now),
                restTimer = state.restTimer.pause(now),
                exerciseTimer = state.exerciseTimer.pause(now)
            )
        }
        persistRuntimeState()
    }

    fun toggleLiveRestTimer() {
        val state = _activeWorkout.value ?: return
        if (state.isPaused) return
        val now = System.currentTimeMillis()
        val updated = if (state.restTimer.isRunning) state.restTimer.pause(now) else state.restTimer.startOrResume(now)
        _activeWorkout.value = state.copy(restTimer = updated)
        persistRuntimeState()
    }

    fun adjustLiveRestSeconds(newSeconds: Int) {
        val state = _activeWorkout.value ?: return
        _activeWorkout.value = state.copy(
            restTimer = ReliableTimerState(targetDurationMs = newSeconds.coerceIn(15, 300) * 1000L)
        )
        persistRuntimeState()
    }

    fun toggleLiveExerciseTimer() {
        val state = _activeWorkout.value ?: return
        if (state.isPaused) return
        val now = System.currentTimeMillis()
        val updated = if (state.exerciseTimer.isRunning) state.exerciseTimer.pause(now) else state.exerciseTimer.startOrResume(now)
        _activeWorkout.value = state.copy(exerciseTimer = updated)
        persistRuntimeState()
    }

    fun resetLiveExerciseTimer(seconds: Int) {
        val state = _activeWorkout.value ?: return
        _activeWorkout.value = state.copy(
            exerciseTimer = ReliableTimerState(targetDurationMs = seconds.coerceIn(5, 3600) * 1000L)
        )
        persistRuntimeState()
    }

    fun finishLiveWorkout(
        perceivedDifficulty: String,
        fatigueFeedback: String,
        notes: String
    ) {
        val state = _activeWorkout.value ?: return
        val now = System.currentTimeMillis()
        val previousTotalXp = uiState.value.levelProgress.totalXp

        // Prevent duplicate record creation if sessionId already saved
        if (uiState.value.workoutRecords.any { it.id == state.sessionId }) {
            _activeWorkout.value = null
            persistRuntimeState()
            return
        }

        val summaries = state.exerciseSummaries.values.toList()
        val totalSets = summaries.sumOf { it.setsCompleted }
        val totalReps = summaries.sumOf { it.repsPerSetCompleted.sum() }
        val durationMin = ((state.workoutTimer.elapsedMs(now) / 60_000L).toInt()).coerceAtLeast(1)

        // Never reward skipping recovery or pushing through excessive fatigue/pain
        val fatigueLower = fatigueFeedback.lowercase()
        val highFatigue = fatigueLower.contains("high") || fatigueLower.contains("significant") || fatigueLower.contains("pain")
        val completionBonus = if (totalSets > 0 && !highFatigue) GamificationEngine.WORKOUT_COMPLETION_BONUS_XP else 0
        val totalXp = state.sessionXpEarned + completionBonus

        val isCardio = summaries.any { it.categoryName == "Cardio" } || state.workoutName.contains("Cardio", ignoreCase = true)
        val isStrength = summaries.any { it.categoryName in listOf("Chest", "Legs", "Arms", "Core", "Shoulders", "Back") } ||
            state.workoutName.contains("Strength", ignoreCase = true)
        val isPosture = summaries.any { it.categoryName == "Posture" }

        val record = WorkoutRecord(
            id = state.sessionId,
            dateIso = DateUtils.todayIso(now),
            timestampMs = now,
            dayOfWeek = state.dayKey,
            workoutName = state.workoutName,
            durationMinutes = durationMin,
            exercisesPerformed = summaries,
            totalSetsCompleted = totalSets,
            totalRepsCompleted = totalReps,
            timerRecordsSummary = state.timerRecordsLog.joinToString(" • ").ifBlank { "$durationMin min active session" },
            perceivedDifficulty = perceivedDifficulty,
            fatigueFeedback = fatigueFeedback,
            notes = notes,
            xpEarned = totalXp,
            isPendingConfirmation = false,
            isRecoverySession = state.isRecoverySession,
            isCardioSession = isCardio,
            isStrengthSession = isStrength,
            isPostureSession = isPosture,
            bestPlankSeconds = state.bestPlankSecondsInSession
        )

        _activeWorkout.value = null
        persistRuntimeState()
        viewModelScope.launch {
            repository.saveWorkoutRecord(record)
            checkAndTriggerRankUp(previousTotalXp, totalXp)
            _statusMessage.value = "Workout saved! Earned $totalXp XP."
        }
    }

    fun cancelLiveWorkout() {
        _activeWorkout.value = null
        persistRuntimeState()
    }

    // --- Standalone Built-in Timestamp Timers ---

    fun togglePlankTimer() {
        val now = System.currentTimeMillis()
        _plankTimer.update { if (it.isRunning) it.pause(now) else it.startOrResume(now) }
        persistRuntimeState()
    }

    fun resetPlankTimer(targetSeconds: Int? = null) {
        _plankTimer.update {
            val targetMs = (targetSeconds?.coerceIn(10, 300)?.times(1000L)) ?: it.targetDurationMs
            it.reset(targetMs)
        }
        persistRuntimeState()
    }

    fun logStandalonePlank() {
        val now = System.currentTimeMillis()
        val elapsedSec = (_plankTimer.value.elapsedMs(now) / 1000L).toInt().coerceAtLeast(1)
        val previousTotalXp = uiState.value.levelProgress.totalXp
        val xpAward = 10
        val record = WorkoutRecord(
            id = UUID.randomUUID().toString(),
            dateIso = DateUtils.todayIso(now),
            timestampMs = now,
            dayOfWeek = SeedData.currentDayOfWeekKey(now),
            workoutName = "Plank Core Practice",
            durationMinutes = (elapsedSec / 60).coerceAtLeast(1),
            exercisesPerformed = listOf(
                WorkoutExerciseSummary(
                    exerciseId = "forearm_planks",
                    exerciseName = "Forearm Planks",
                    categoryName = "Core",
                    setsCompleted = 1,
                    repsPerSetCompleted = emptyList(),
                    durationSecondsLogged = elapsedSec,
                    xpAwarded = xpAward
                )
            ),
            totalSetsCompleted = 1,
            totalRepsCompleted = 0,
            timerRecordsSummary = "Forearm Plank: ${elapsedSec}s",
            perceivedDifficulty = "Moderate",
            fatigueFeedback = "Manageable",
            notes = "Logged from Plank Timer",
            xpEarned = xpAward,
            isStrengthSession = false,
            bestPlankSeconds = elapsedSec
        )
        _plankTimer.update { it.reset() }
        persistRuntimeState()
        viewModelScope.launch {
            repository.saveWorkoutRecord(record)
            checkAndTriggerRankUp(previousTotalXp, xpAward)
            _statusMessage.value = "Plank (${elapsedSec}s) logged! +$xpAward XP."
        }
    }

    fun toggleStandaloneRestTimer() {
        val now = System.currentTimeMillis()
        _standaloneRestTimer.update { if (it.isRunning) it.pause(now) else it.startOrResume(now) }
        persistRuntimeState()
    }

    fun resetStandaloneRestTimer(seconds: Int? = null) {
        _standaloneRestTimer.update {
            val ms = (seconds?.coerceIn(15, 300)?.times(1000L)) ?: it.targetDurationMs
            it.reset(ms)
        }
        persistRuntimeState()
    }

    fun toggleExerciseTimer() {
        val now = System.currentTimeMillis()
        _exerciseTimer.update { if (it.isRunning) it.pause(now) else it.startOrResume(now) }
        persistRuntimeState()
    }

    fun resetExerciseTimer(seconds: Int? = null) {
        _exerciseTimer.update {
            val ms = (seconds?.coerceIn(10, 3600)?.times(1000L)) ?: it.targetDurationMs
            it.reset(ms)
        }
        persistRuntimeState()
    }

    fun toggleCardioIntervalTimer() {
        val now = System.currentTimeMillis()
        _cardioIntervalTimer.update { if (it.isRunning) it.pause(now) else it.startOrResume(now) }
        persistRuntimeState()
    }

    fun resetCardioIntervalTimer() {
        _cardioIntervalTimer.update { it.reset() }
        persistRuntimeState()
    }

    fun updateCardioIntervalConfig(workSec: Int, recoverySec: Int, rounds: Int) {
        _cardioIntervalTimer.value = CardioIntervalState(
            workSeconds = workSec.coerceIn(10, 300),
            recoverySeconds = recoverySec.coerceIn(10, 180),
            totalRounds = rounds.coerceIn(1, 20)
        )
        persistRuntimeState()
    }

    // --- Pending Session, History, Posture, Schedule, Profile, Backup ---

    fun confirmPendingSession(updated: WorkoutRecord) {
        viewModelScope.launch {
            repository.saveWorkoutRecord(updated.copy(isPendingConfirmation = false))
            _statusMessage.value = "First session record confirmed."
        }
    }

    fun updateWorkoutRecord(record: WorkoutRecord) {
        viewModelScope.launch {
            repository.saveWorkoutRecord(record)
            _statusMessage.value = "Workout record updated."
        }
    }

    fun deleteWorkoutRecord(id: String) {
        viewModelScope.launch {
            repository.deleteWorkoutRecord(id)
            _statusMessage.value = "Workout record removed."
        }
    }

    fun logPostureSession(selectedExerciseNames: List<String>, durationMinutes: Int, notes: String) {
        if (selectedExerciseNames.isEmpty()) return
        val now = System.currentTimeMillis()
        val previousTotalXp = uiState.value.levelProgress.totalXp
        val xp = (selectedExerciseNames.size * 5).coerceAtLeast(GamificationEngine.POSTURE_SESSION_BONUS_XP)
        val session = PostureSessionRecord(
            id = UUID.randomUUID().toString(),
            dateIso = DateUtils.todayIso(now),
            timestampMs = now,
            exercisesCompleted = selectedExerciseNames,
            durationMinutes = durationMinutes.coerceIn(2, 45),
            notes = notes,
            xpEarned = xp
        )
        viewModelScope.launch {
            repository.savePostureSession(session)
            checkAndTriggerRankUp(previousTotalXp, xp)
            _statusMessage.value = "Posture practice logged! +$xp XP."
        }
    }

    fun swapScheduleDays(dayA: DayOfWeekKey, dayB: DayOfWeekKey) {
        viewModelScope.launch {
            repository.swapScheduleDays(dayA, dayB)
            _statusMessage.value = "Swapped ${dayA.shortLabel} and ${dayB.shortLabel}."
        }
    }

    fun updateScheduleDay(day: ScheduleDay) {
        viewModelScope.launch {
            repository.saveScheduleDay(day)
            _statusMessage.value = "${day.dayKey.fullLabel} updated."
        }
    }

    fun updateProfile(profile: UserProfile) {
        viewModelScope.launch {
            repository.saveProfile(profile)
            if (profile.resistanceBandConfirmed) {
                val updatedEq = uiState.value.equipment.map { item ->
                    if (item.id == "eq_resistance_handles") {
                        item.copy(
                            isConfirmed = true,
                            isEnabledForBeginner = true,
                            statusNote = "Confirmed type: ${profile.resistanceBandType}"
                        )
                    } else item
                }
                repository.saveEquipment(updatedEq)
            }
            _statusMessage.value = "Profile & settings saved."
        }
    }

    suspend fun exportBackupJson(): String = repository.createBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            val result = repository.restoreBackupJson(rawJson)
            _statusMessage.value = if (result.isSuccess) {
                "Backup restored successfully!"
            } else {
                "Import failed: ${result.exceptionOrNull()?.message ?: "Invalid JSON"}"
            }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            _activeWorkout.value = null
            _plankTimer.value = ReliableTimerState(targetDurationMs = 20_000L)
            _standaloneRestTimer.value = ReliableTimerState(targetDurationMs = 60_000L)
            _exerciseTimer.value = ReliableTimerState(targetDurationMs = 180_000L)
            _cardioIntervalTimer.value = CardioIntervalState()
            repository.resetAllData()
            _statusMessage.value = "Application data reset to defaults."
        }
    }

    fun clearRankUpBanner() {
        _rankUpBanner.value = null
    }

    fun showStatusMessage(message: String) {
        _statusMessage.value = message
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
