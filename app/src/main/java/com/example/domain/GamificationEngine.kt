package com.example.domain

import kotlin.math.roundToInt

object GamificationEngine {

    const val WORKOUT_COMPLETION_BONUS_XP = 20
    const val POSTURE_SESSION_BONUS_XP = 10

    // Early levels (1-5) are easily achievable without excessive training; scales smoothly to Level 50.
    private val levelThresholds: List<Int> = buildList {
        add(0) // Index 0 unused
        add(0) // Level 1 starts at 0 XP
        var cumulative = 0
        for (level in 2..50) {
            val step = when {
                level <= 5 -> 35 + (level - 2) * 15 // 35, 50, 65, 80
                level <= 10 -> 90 + (level - 6) * 20
                level <= 20 -> 190 + (level - 11) * 30
                level <= 35 -> 490 + (level - 21) * 40
                else -> 1090 + (level - 36) * 55
            }
            cumulative += step
            add(cumulative)
        }
    }

    fun xpRequiredForLevel(level: Int): Int {
        val clamped = level.coerceIn(1, 50)
        return levelThresholds[clamped]
    }

    fun rankForLevel(level: Int): FitnessRank {
        return when {
            level <= 5 -> FitnessRank.ROOKIE
            level <= 10 -> FitnessRank.TRAINEE
            level <= 20 -> FitnessRank.ATHLETE
            level <= 35 -> FitnessRank.ADVANCED_ATHLETE
            else -> FitnessRank.ELITE
        }
    }

    fun calculateLevelProgress(totalXp: Int): LevelProgress {
        val safeXp = totalXp.coerceAtLeast(0)
        var currentLevel = 1
        for (lvl in 1..50) {
            if (safeXp >= levelThresholds[lvl]) {
                currentLevel = lvl
            } else {
                break
            }
        }
        val floor = levelThresholds[currentLevel]
        val next = if (currentLevel < 50) levelThresholds[currentLevel + 1] else floor + 1000
        val span = (next - floor).coerceAtLeast(1)
        val into = (safeXp - floor).coerceAtLeast(0)
        val fraction = if (currentLevel >= 50) 1f else (into.toFloat() / span.toFloat()).coerceIn(0f, 1f)
        return LevelProgress(
            level = currentLevel,
            rank = rankForLevel(currentLevel),
            totalXp = safeXp,
            currentLevelFloorXp = floor,
            nextLevelXp = next,
            xpIntoLevel = into,
            xpNeededForNext = if (currentLevel >= 50) 0 else (next - safeXp).coerceAtLeast(0),
            fraction = fraction
        )
    }

    fun calculateTotalXp(
        workoutRecords: List<WorkoutRecord>,
        postureSessions: List<PostureSessionRecord>
    ): Int {
        val workoutXp = workoutRecords.sumOf { it.xpEarned.coerceAtLeast(0) }
        val postureXp = postureSessions.sumOf { it.xpEarned.coerceAtLeast(0) }
        return workoutXp + postureXp
    }

    fun calculateHomeAttributeXp(
        workoutRecords: List<WorkoutRecord>,
        postureSessions: List<PostureSessionRecord>
    ): Map<HomeAttributeKey, Int> {
        val map = HomeAttributeKey.entries.associateWith { 0 }.toMutableMap()
        workoutRecords.forEach { record ->
            record.exercisesPerformed.forEach { summary ->
                val ex = SeedData.exerciseMap[summary.exerciseId]
                if (ex != null && summary.xpAwarded > 0) {
                    ex.homeAttributes.forEach { attr ->
                        map[attr] = (map[attr] ?: 0) + summary.xpAwarded
                    }
                }
            }
        }
        postureSessions.forEach { session ->
            val mobilityGain = (session.exercisesCompleted.size * 5).coerceAtLeast(5)
            map[HomeAttributeKey.MOBILITY] = (map[HomeAttributeKey.MOBILITY] ?: 0) + mobilityGain
            map[HomeAttributeKey.COORDINATION] = (map[HomeAttributeKey.COORDINATION] ?: 0) + 3
        }
        return map
    }

    fun calculateDetailedAttributeXp(
        workoutRecords: List<WorkoutRecord>,
        postureSessions: List<PostureSessionRecord>
    ): Map<DetailedAttributeKey, Int> {
        val map = DetailedAttributeKey.entries.associateWith { 0 }.toMutableMap()
        workoutRecords.forEach { record ->
            record.exercisesPerformed.forEach { summary ->
                val ex = SeedData.exerciseMap[summary.exerciseId]
                if (ex != null && summary.xpAwarded > 0) {
                    map[ex.detailedAttribute] = (map[ex.detailedAttribute] ?: 0) + summary.xpAwarded
                }
            }
        }
        postureSessions.forEach { session ->
            map[DetailedAttributeKey.MOBILITY] = (map[DetailedAttributeKey.MOBILITY] ?: 0) +
                (session.exercisesCompleted.size * 5).coerceAtLeast(5)
        }
        return map
    }

    fun evaluateAchievements(
        workoutRecords: List<WorkoutRecord>,
        postureSessions: List<PostureSessionRecord>,
        schedule: List<ScheduleDay> = SeedData.initialSchedule,
        nowMs: Long = System.currentTimeMillis()
    ): List<AchievementStatus> {
        val totalWorkouts = workoutRecords.size
        val strengthSessions = workoutRecords.count { it.isStrengthSession }
        val cardioSessions = workoutRecords.count { it.isCardioSession }
        val plankSessions = workoutRecords.count { record ->
            record.bestPlankSeconds > 0 || record.exercisesPerformed.any { it.exerciseId == "forearm_planks" && it.setsCompleted > 0 }
        }
        val postureSessionsCount = postureSessions.size + workoutRecords.count {
            it.isPostureSession || it.exercisesPerformed.any { ex ->
                SeedData.exerciseMap[ex.exerciseId]?.isPostureFocused == true
            }
        }
        val targetWeeklyDays = schedule.count { !it.isRestDay && !it.isRecoveryDay }.coerceIn(1, 7)
        val distinctDaysThisWeek = countActiveDaysLast7(workoutRecords, postureSessions, nowMs)

        return listOf(
            AchievementStatus(
                id = AchievementId.FIRST_STEPS,
                title = "FIRST STEPS",
                description = "Complete your first workout.",
                currentProgress = totalWorkouts.coerceAtMost(1),
                targetProgress = 1,
                isUnlocked = totalWorkouts >= 1
            ),
            AchievementStatus(
                id = AchievementId.CONSISTENCY,
                title = "CONSISTENCY",
                description = "Complete three workouts.",
                currentProgress = totalWorkouts.coerceAtMost(3),
                targetProgress = 3,
                isUnlocked = totalWorkouts >= 3
            ),
            AchievementStatus(
                id = AchievementId.IRON_FOUNDATION,
                title = "IRON FOUNDATION",
                description = "Complete ten strength sessions.",
                currentProgress = strengthSessions.coerceAtMost(10),
                targetProgress = 10,
                isUnlocked = strengthSessions >= 10
            ),
            AchievementStatus(
                id = AchievementId.CORE_BUILDER,
                title = "CORE BUILDER",
                description = "Complete ten plank sessions.",
                currentProgress = plankSessions.coerceAtMost(10),
                targetProgress = 10,
                isUnlocked = plankSessions >= 10
            ),
            AchievementStatus(
                id = AchievementId.ENDURANCE,
                title = "ENDURANCE",
                description = "Complete five cardio sessions.",
                currentProgress = cardioSessions.coerceAtMost(5),
                targetProgress = 5,
                isUnlocked = cardioSessions >= 5
            ),
            AchievementStatus(
                id = AchievementId.POSTURE_PRACTICE,
                title = "POSTURE PRACTICE",
                description = "Complete ten posture sessions.",
                currentProgress = postureSessionsCount.coerceAtMost(10),
                targetProgress = 10,
                isUnlocked = postureSessionsCount >= 10
            ),
            AchievementStatus(
                id = AchievementId.ONE_WEEK_STRONG,
                title = "ONE WEEK STRONG",
                description = "Complete a balanced week of scheduled activity, respecting recovery days.",
                currentProgress = distinctDaysThisWeek.coerceAtMost(targetWeeklyDays),
                targetProgress = targetWeeklyDays,
                isUnlocked = distinctDaysThisWeek >= targetWeeklyDays
            )
        )
    }

    private fun countActiveDaysLast7(
        workoutRecords: List<WorkoutRecord>,
        postureSessions: List<PostureSessionRecord>,
        nowMs: Long
    ): Int {
        val cutoffIso = DateUtils.isoDaysAgo(6, nowMs)
        val todayIso = DateUtils.todayIso(nowMs)
        val activeDates = buildSet {
            workoutRecords.forEach {
                if (DateUtils.isWithinInclusiveIsoRange(it.dateIso, cutoffIso, todayIso)) {
                    add(it.dateIso)
                }
            }
            postureSessions.forEach {
                if (DateUtils.isWithinInclusiveIsoRange(it.dateIso, cutoffIso, todayIso)) {
                    add(it.dateIso)
                }
            }
        }
        return activeDates.size
    }

    /**
     * Counts consecutive active training days while respecting scheduled Rest/Recovery days
     * so resting on Sunday or Wednesday does not unfairly wipe out a user's streak.
     */
    fun calculateStreakDays(
        workoutRecords: List<WorkoutRecord>,
        postureSessions: List<PostureSessionRecord>,
        schedule: List<ScheduleDay> = SeedData.initialSchedule,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val activeDates = buildSet {
            workoutRecords.forEach { if (DateUtils.parseIsoToEpochDayStartMs(it.dateIso) != null) add(it.dateIso) }
            postureSessions.forEach { if (DateUtils.parseIsoToEpochDayStartMs(it.dateIso) != null) add(it.dateIso) }
        }
        if (activeDates.isEmpty()) return 0

        val restOrRecoveryDays = schedule.filter { it.isRestDay || it.isRecoveryDay }
            .map { it.dayKey }
            .toSet()

        var streak = 0
        var cursorIso = DateUtils.todayIso(nowMs)
        // If nothing logged yet today, start checking from yesterday so active streaks stay alive during the day
        if (!activeDates.contains(cursorIso)) {
            cursorIso = DateUtils.isoDaysAgo(1, nowMs)
        }

        var lookbackSteps = 0
        var consecutiveRestBridged = 0
        while (lookbackSteps < 365) {
            if (activeDates.contains(cursorIso)) {
                streak++
                consecutiveRestBridged = 0
            } else {
                val dayKey = DateUtils.dayOfWeekKeyFromIso(cursorIso)
                if (dayKey != null && restOrRecoveryDays.contains(dayKey) && consecutiveRestBridged < 2) {
                    consecutiveRestBridged++
                } else {
                    break
                }
            }
            cursorIso = DateUtils.minusDaysIso(cursorIso, 1) ?: break
            lookbackSteps++
        }
        return streak
    }

    data class RecoveryGuidance(
        val shouldRecommendRecovery: Boolean,
        val headline: String,
        val reason: String,
        val lastWorkoutDate: String,
        val lastDifficulty: String,
        val lastFatigue: String
    )

    fun evaluateRecoveryGuidance(
        latestRecord: WorkoutRecord?,
        todaySchedule: ScheduleDay,
        nowMs: Long = System.currentTimeMillis()
    ): RecoveryGuidance {
        if (latestRecord == null) {
            return RecoveryGuidance(
                shouldRecommendRecovery = todaySchedule.isRecoveryDay,
                headline = if (todaySchedule.isRecoveryDay) "Scheduled Recovery" else "Fresh & Ready",
                reason = if (todaySchedule.isRecoveryDay) "Today is planned for recovery or rest." else "No fatigue logged yet. Start comfortably.",
                lastWorkoutDate = "None yet",
                lastDifficulty = "—",
                lastFatigue = "None reported"
            )
        }
        val fatigueLower = latestRecord.fatigueFeedback.lowercase()
        val isRecentSession = (nowMs - latestRecord.timestampMs) <= 48L * 3600_000L
        val hasHighFatigue = isRecentSession && (
            fatigueLower.contains("high") ||
                fatigueLower.contains("significant") ||
                fatigueLower.contains("tired") ||
                fatigueLower.contains("pain")
            )

        val recommendRecovery = todaySchedule.isRecoveryDay || hasHighFatigue
        val headline = when {
            hasHighFatigue -> "Recovery Recommended"
            todaySchedule.isRestDay -> "Full Rest Day"
            todaySchedule.isRecoveryDay -> "Active Recovery Day"
            else -> "Ready to Train"
        }
        val reason = when {
            hasHighFatigue -> "Recent session reported ${latestRecord.fatigueFeedback.lowercase()}. Prioritize recovery, light walking, or gentle mobility regardless of XP."
            todaySchedule.isRestDay -> "Scheduled for full rest so your muscles and joints adapt."
            todaySchedule.isRecoveryDay -> "Today is a light recovery day. Optional walking and gentle mobility only."
            else -> "Last session difficulty was ${latestRecord.perceivedDifficulty} with manageable fatigue."
        }
        return RecoveryGuidance(
            shouldRecommendRecovery = recommendRecovery,
            headline = headline,
            reason = reason,
            lastWorkoutDate = latestRecord.dateIso,
            lastDifficulty = latestRecord.perceivedDifficulty,
            lastFatigue = latestRecord.fatigueFeedback
        )
    }

    fun weeklyCompletionRatePercent(
        workoutRecords: List<WorkoutRecord>,
        schedule: List<ScheduleDay>,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val scheduledTrainingDays = schedule.count { !it.isRestDay }.coerceAtLeast(1)
        val cutoffIso = DateUtils.isoDaysAgo(6, nowMs)
        val todayIso = DateUtils.todayIso(nowMs)
        val completedThisWeek = workoutRecords
            .filter { DateUtils.isWithinInclusiveIsoRange(it.dateIso, cutoffIso, todayIso) }
            .map { it.dateIso }
            .distinct()
            .size
        return ((completedThisWeek.toFloat() / scheduledTrainingDays.toFloat()) * 100f)
            .roundToInt()
            .coerceIn(0, 100)
    }
}
