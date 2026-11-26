package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DateUtils
import com.example.domain.HomeAttributeKey
import com.example.domain.ScheduleDay
import com.example.domain.SeedData
import com.example.domain.WorkoutRecord
import com.example.ui.components.AthleticaCard
import com.example.ui.components.AttributeProgressRow
import com.example.ui.components.StatTile
import com.example.ui.components.WorkoutRecordEditDialog
import com.example.ui.components.formatSecondsMmSs
import com.example.ui.theme.LocalAthleticaColors
import com.example.ui.viewmodel.AthleticaUiState

@Composable
fun HomeScreen(
    state: AthleticaUiState,
    onStartWorkout: (ScheduleDay) -> Unit,
    onConfirmPendingSession: (WorkoutRecord) -> Unit,
    onOpenScheduleTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalAthleticaColors.current
    val todaySchedule = remember(state.schedule, state.todayDayKey) {
        state.schedule.find { it.dayKey == state.todayDayKey } ?: state.schedule.first()
    }
    val todayExercises = remember(todaySchedule) {
        todaySchedule.exerciseIds.mapNotNull { SeedData.exerciseMap[it] }
    }
    val totalPlannedSets = remember(todayExercises) {
        todayExercises.sumOf { it.defaultSets }
    }
    val todayIso = remember(state.nowMs) { DateUtils.todayIso(state.nowMs) }
    val completedSetsLoggedToday = remember(state.workoutRecords, todayIso) {
        state.workoutRecords
            .filter { it.dateIso == todayIso && !it.isPendingConfirmation }
            .sumOf { it.totalSetsCompleted }
    }
    val hasCompletedToday = remember(state.workoutRecords, todayIso) {
        state.workoutRecords.any { it.dateIso == todayIso && !it.isPendingConfirmation }
    }
    val activeSetsDoneToday = state.activeWorkout?.let { active ->
        if (active.dayKey == state.todayDayKey) active.completedSetKeys.size else 0
    } ?: 0
    val setsRemaining = (totalPlannedSets - completedSetsLoggedToday - activeSetsDoneToday).coerceAtLeast(0)

    var showPendingDialog by remember { mutableStateOf(false) }

    val greeting = remember(state.nowMs) {
        val hour = DateUtils.currentHourOfDay(state.nowMs)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val xpProgressAnim by animateFloatAsState(
        targetValue = state.levelProgress.fraction,
        animationSpec = tween(600),
        label = "xp_bar"
    )

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // A. Welcome & RPG Status Hero Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = ext.obsidianPanel,
                    border = BorderStroke(1.dp, ext.subtleBorder)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_athletica_hero),
                            contentDescription = "Project Athletica athletic backdrop",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(0.28f)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            ext.obsidianPanel.copy(alpha = 0.45f),
                                            ext.obsidianPanel.copy(alpha = 0.92f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "$greeting, ${state.profile.name}",
                                        style = MaterialTheme.typography.headlineLarge
                                    )
                                    Text(
                                        text = "${state.profile.experience} · ${state.profile.trainingLocation}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ext.electricBlue.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, ext.electricBlue)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = "Training streak",
                                            tint = ext.recoveryOrange,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${state.streakDays}d streak",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ext.violetAccent.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, ext.violetAccent)
                                    ) {
                                        Text(
                                            text = "LVL ${state.levelProgress.level} · ${state.levelProgress.rank.title.uppercase()}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ext.violetAccent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                if (state.profile.showDetailedXp) {
                                    Text(
                                        text = "${state.levelProgress.totalXp} Total XP",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ext.electricBlue
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LinearProgressIndicator(
                                    progress = { xpProgressAnim },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    color = ext.electricBlue,
                                    trackColor = ext.cardElevated,
                                    strokeCap = StrokeCap.Round
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${state.levelProgress.xpIntoLevel} XP in level",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${state.levelProgress.xpNeededForNext} XP to Level ${state.levelProgress.level + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Initial Pending First-Session Log Confirmation Banner (Section 16)
            state.pendingConfirmationRecord?.let { pending ->
                item {
                    AthleticaCard(
                        containerColor = ext.recoveryOrangeBg,
                        borderColor = ext.recoveryOrange
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = ext.recoveryOrange
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Confirm Today's Initial Session",
                                style = MaterialTheme.typography.titleMedium,
                                color = ext.recoveryOrange
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${pending.workoutName} · ~${pending.durationMinutes} min · ${pending.perceivedDifficulty} · ${pending.fatigueFeedback}. Review or edit before locking into your log.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onConfirmPendingSession(pending) },
                                modifier = Modifier.testTag("confirm_pending_session_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = ext.completedGreen)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Confirm")
                            }
                            OutlinedButton(
                                onClick = { showPendingDialog = true },
                                modifier = Modifier.testTag("edit_pending_session_btn")
                            ) {
                                Text("Edit Details")
                            }
                        }
                    }
                }
            }

            // B. Today's Workout Card
            item {
                val isRecoveryRecommended = state.recoveryGuidance.shouldRecommendRecovery
                AthleticaCard(
                    borderColor = if (isRecoveryRecommended) ext.recoveryOrange else ext.electricBlue
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = ext.electricBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${todaySchedule.dayKey.fullLabel.uppercase()} · TODAY'S PLAN",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.electricBlue
                            )
                        }
                        if (hasCompletedToday && setsRemaining == 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ext.completedGreenBg,
                                border = BorderStroke(1.dp, ext.completedGreen)
                            ) {
                                Text(
                                    text = "COMPLETED TODAY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.completedGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else if (todaySchedule.isRecoveryDay || isRecoveryRecommended) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ext.recoveryOrangeBg,
                                border = BorderStroke(1.dp, ext.recoveryOrange)
                            ) {
                                Text(
                                    text = if (todaySchedule.isRestDay) "REST DAY" else "RECOVERY FOCUS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.recoveryOrange,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = todaySchedule.title,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = todaySchedule.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ext.cardElevated
                        ) {
                            Text(
                                text = if (todaySchedule.estimatedMinutes > 0) "${todaySchedule.estimatedMinutes} min est." else "Rest",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ext.cardElevated
                        ) {
                            Text(
                                text = "$setsRemaining sets left today",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.violetAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (todayExercises.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            todayExercises.forEachIndexed { idx, ex ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${ex.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = ex.repsLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No structured sets scheduled. Enjoy restful sleep, hydration, and light everyday movement.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onStartWorkout(todaySchedule) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("home_start_workout_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    todaySchedule.isRestDay -> "Optional Mobility"
                                    isRecoveryRecommended -> "Start Recovery Check"
                                    else -> "Start Workout"
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenScheduleTab,
                            modifier = Modifier.height(50.dp)
                        ) {
                            Text("Schedule")
                        }
                    }
                }
            }

            // E. Recovery Indicator Card
            item {
                val guidance = state.recoveryGuidance
                AthleticaCard(
                    containerColor = if (guidance.shouldRecommendRecovery) ext.recoveryOrangeBg else MaterialTheme.colorScheme.surface,
                    borderColor = if (guidance.shouldRecommendRecovery) ext.recoveryOrange else ext.subtleBorder
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.SelfImprovement,
                                contentDescription = null,
                                tint = if (guidance.shouldRecommendRecovery) ext.recoveryOrange else ext.completedGreen
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Recovery Status · ${guidance.headline}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (guidance.shouldRecommendRecovery) ext.recoveryOrange else ext.completedGreen
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = guidance.reason,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Last: ${guidance.lastWorkoutDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Difficulty: ${guidance.lastDifficulty}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Fatigue: ${guidance.lastFatigue}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // D. Quick Statistics Grid
            item {
                Text(
                    text = "Quick Statistics",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = "Workouts",
                            value = "${state.quickStats.totalWorkouts}",
                            icon = Icons.Rounded.FitnessCenter,
                            accent = ext.electricBlue,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Minutes",
                            value = "${state.quickStats.totalExerciseMinutes}m",
                            icon = Icons.Rounded.Timer,
                            accent = ext.violetAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = "Sets Logged",
                            value = "${state.quickStats.totalSetsCompleted}",
                            icon = Icons.Rounded.Bolt,
                            accent = ext.completedGreen,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Best Plank",
                            value = if (state.quickStats.bestPlankSeconds > 0) formatSecondsMmSs(state.quickStats.bestPlankSeconds) else "—",
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            accent = ext.electricBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = "Cardio Sessions",
                            value = "${state.quickStats.totalCardioSessions}",
                            icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                            accent = ext.violetAccent,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Weekly Rate",
                            value = "${state.quickStats.weeklyCompletionPercent}%",
                            icon = Icons.Rounded.CheckCircle,
                            accent = ext.completedGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // C. Fitness Attributes
            item {
                AthleticaCard {
                    Text(
                        text = "Athletic Attributes",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Earned through logged exercise participation—not medical measurements.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HomeAttributeKey.entries.forEachIndexed { idx, attr ->
                            val xp = state.homeAttributes[attr] ?: 0
                            val accent = when (idx % 3) {
                                0 -> ext.electricBlue
                                1 -> ext.violetAccent
                                else -> ext.completedGreen
                            }
                            AttributeProgressRow(
                                label = attr.label,
                                xpValue = xp,
                                targetScale = 120,
                                accentColor = accent
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPendingDialog && state.pendingConfirmationRecord != null) {
        WorkoutRecordEditDialog(
            record = state.pendingConfirmationRecord,
            isConfirmationMode = true,
            onDismiss = { showPendingDialog = false },
            onSave = { updated ->
                onConfirmPendingSession(updated)
                showPendingDialog = false
            }
        )
    }
}
