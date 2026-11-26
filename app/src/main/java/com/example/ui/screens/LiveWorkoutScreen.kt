package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.ActiveWorkoutState
import com.example.domain.SeedData
import com.example.ui.components.AthleticaCard
import com.example.ui.components.ExerciseDiagramCanvas
import com.example.ui.components.formatSecondsMmSs
import com.example.ui.theme.LocalAthleticaColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveWorkoutScreen(
    activeState: ActiveWorkoutState,
    nowMs: Long,
    onAdjustReps: (Int) -> Unit,
    onCompleteSet: () -> Unit,
    onNextSetOrExercise: () -> Unit,
    onSkipExercise: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleRestTimer: () -> Unit,
    onAdjustRestSeconds: (Int) -> Unit,
    onToggleExerciseTimer: () -> Unit,
    onResetExerciseTimer: (Int) -> Unit,
    onFinishWorkout: (difficulty: String, fatigue: String, notes: String) -> Unit,
    onCancelWorkout: () -> Unit
) {
    val ext = LocalAthleticaColors.current
    val exerciseId = activeState.exerciseIds.getOrNull(activeState.currentExerciseIndex)
    val exercise = exerciseId?.let { SeedData.exerciseMap[it] }
    var showFormDetails by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    BackHandler {
        showDiscardDialog = true
    }

    val workoutElapsedSec = (activeState.workoutTimer.elapsedMs(nowMs) / 1000L).toInt()
    val restRemainingSec = (activeState.restTimer.remainingMs(nowMs) / 1000L).toInt()
    val exerciseRemainingSec = (activeState.exerciseTimer.remainingMs(nowMs) / 1000L).toInt()
    val exerciseElapsedSec = (activeState.exerciseTimer.elapsedMs(nowMs) / 1000L).toInt()

    val currentSetKey = "${activeState.sessionId}_${exerciseId}_${activeState.currentSetNumber}"
    val isCurrentSetAlreadyLogged = activeState.completedSetKeys.contains(currentSetKey)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header with Overall Workout Timer & Pause/End controls
                item {
                    AthleticaCard(containerColor = ext.obsidianPanel) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeState.workoutName,
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Exercise ${activeState.currentExerciseIndex + 1} of ${activeState.exerciseIds.size} · ${activeState.sessionXpEarned} XP earned",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.electricBlue
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ext.cardElevated
                            ) {
                                Text(
                                    text = formatSecondsMmSs(workoutElapsedSec),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        val overallProgress = ((activeState.currentExerciseIndex + 1).toFloat() /
                            activeState.exerciseIds.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { overallProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            color = ext.electricBlue,
                            trackColor = ext.cardElevated,
                            strokeCap = StrokeCap.Round
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onTogglePause,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("live_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (activeState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (activeState.isPaused) "Resume" else "Pause")
                            }
                            Button(
                                onClick = { showFinishDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("live_end_workout_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = ext.completedGreen)
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("End & Save")
                            }
                        }
                    }
                }

                // Current Exercise Interface
                if (exercise != null) {
                    item {
                        AthleticaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ext.violetAccent.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = exercise.category.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.violetAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = "Set ${activeState.currentSetNumber} of ${exercise.defaultSets}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ext.electricBlue
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = exercise.name,
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = "Target: ${exercise.repsLabel} · Equipment: ${exercise.equipment}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            ExerciseDiagramCanvas(
                                diagramType = exercise.diagramType,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Manual Repetition Adjuster OR Timed Exercise Controls
                            if (!exercise.isTimeBased) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ext.obsidianPanel,
                                    border = BorderStroke(1.dp, ext.subtleBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Completed Reps", style = MaterialTheme.typography.labelMedium)
                                            Text(
                                                "Target: ${exercise.defaultReps}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onAdjustReps(-1) },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("reps_minus_button")
                                            ) {
                                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease reps")
                                            }
                                            Text(
                                                text = "${activeState.adjustedReps}",
                                                style = MaterialTheme.typography.headlineMedium,
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            )
                                            IconButton(
                                                onClick = { onAdjustReps(1) },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("reps_plus_button")
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = "Increase reps")
                                            }
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ext.obsidianPanel,
                                    border = BorderStroke(1.dp, ext.subtleBorder)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text("Exercise Timer", style = MaterialTheme.typography.labelMedium)
                                                Text(
                                                    "Elapsed: ${formatSecondsMmSs(exerciseElapsedSec)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = formatSecondsMmSs(exerciseRemainingSec),
                                                style = MaterialTheme.typography.headlineLarge,
                                                color = ext.electricBlue
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = onToggleExerciseTimer,
                                                enabled = !activeState.isPaused,
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Icon(
                                                    if (activeState.exerciseTimer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                    contentDescription = null
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (activeState.exerciseTimer.isRunning) "Pause" else "Start")
                                            }
                                            OutlinedButton(
                                                onClick = { onResetExerciseTimer(exercise.defaultDurationSeconds.coerceAtLeast(10)) },
                                                enabled = !activeState.isPaused,
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = "Reset exercise timer")
                                            }
                                        }
                                    }
                                }
                            }

                            // Completion XP Banner Animation
                            AnimatedVisibility(
                                visible = activeState.lastSetXpBanner != null,
                                enter = fadeIn() + scaleIn(),
                                exit = fadeOut()
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = ext.completedGreenBg,
                                    border = BorderStroke(1.dp, ext.completedGreen)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = ext.completedGreen
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = activeState.lastSetXpBanner ?: "",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ext.completedGreen
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Action Buttons: Complete Set, Next, Skip
                            Button(
                                onClick = onCompleteSet,
                                enabled = !isCurrentSetAlreadyLogged && !activeState.isPaused,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("complete_set_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCurrentSetAlreadyLogged) ext.completedGreen else ext.electricBlue
                                )
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (isCurrentSetAlreadyLogged) "Set ${activeState.currentSetNumber} Completed"
                                    else "Complete Set (+${exercise.xpPerSet} XP)"
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            val isFinalSetOfLastExercise = activeState.currentSetNumber >= exercise.defaultSets &&
                                activeState.currentExerciseIndex >= activeState.exerciseIds.lastIndex
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        if (isFinalSetOfLastExercise) {
                                            showFinishDialog = true
                                        } else {
                                            onNextSetOrExercise()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("next_set_or_exercise_button")
                                ) {
                                    Text(
                                        when {
                                            activeState.currentSetNumber < exercise.defaultSets -> "Next Set"
                                            activeState.currentExerciseIndex < activeState.exerciseIds.lastIndex -> "Next Exercise"
                                            else -> "Finish Workout"
                                        }
                                    )
                                }
                                OutlinedButton(
                                    onClick = onSkipExercise,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("skip_exercise_button")
                                ) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Skip")
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            TextButton(
                                onClick = { showFormDetails = !showFormDetails },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (showFormDetails) "Hide Instructions & Form Cues" else "Show Instructions & Safety Notes")
                                Icon(
                                    imageVector = if (showFormDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null
                                )
                            }

                            AnimatedVisibility(visible = showFormDetails) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Instructions", style = MaterialTheme.typography.labelLarge, color = ext.electricBlue)
                                    Text(exercise.instructions, style = MaterialTheme.typography.bodyMedium)
                                    Text("Common Mistakes", style = MaterialTheme.typography.labelLarge, color = ext.recoveryOrange)
                                    Text(exercise.commonMistakes, style = MaterialTheme.typography.bodyMedium)
                                    Text("Safety Note", style = MaterialTheme.typography.labelLarge, color = ext.completedGreen)
                                    Text(exercise.safetyNotes, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                // Rest Timer Card
                item {
                    AthleticaCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = ext.violetAccent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Rest Timer", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = formatSecondsMmSs(restRemainingSec),
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (restRemainingSec == 0) ext.completedGreen else ext.violetAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onToggleRestTimer,
                                enabled = !activeState.isPaused,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(if (activeState.restTimer.isRunning) "Pause Rest" else "Start Rest")
                            }
                            listOf(30, 60, 90).forEach { sec ->
                                OutlinedButton(
                                    onClick = { onAdjustRestSeconds(sec) },
                                    enabled = !activeState.isPaused,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("${sec}s")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFinishDialog) {
        FinishWorkoutDialog(
            setsCompleted = activeState.completedSetKeys.size,
            onDismiss = { showFinishDialog = false },
            onConfirm = { diff, fatigue, notes ->
                showFinishDialog = false
                onFinishWorkout(diff, fatigue, notes)
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Leave Live Workout?") },
            text = { Text("You can save your progress so far or discard this session.") },
            confirmButton = {
                Button(onClick = {
                    showDiscardDialog = false
                    showFinishDialog = true
                }) {
                    Text("Save & End")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showDiscardDialog = false
                        onCancelWorkout()
                    }) {
                        Text("Discard", color = ext.safetyRed)
                    }
                    TextButton(onClick = { showDiscardDialog = false }) {
                        Text("Keep Training")
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FinishWorkoutDialog(
    setsCompleted: Int,
    onDismiss: () -> Unit,
    onConfirm: (difficulty: String, fatigue: String, notes: String) -> Unit
) {
    var difficulty by remember { mutableStateOf("Moderate") }
    var fatigue by remember { mutableStateOf("Manageable") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Complete & Save Workout") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Sets logged: $setsCompleted. Remember to finish with calm breathing and cooldown. Muscle shaking or exhaustion is never a goal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Perceived Difficulty", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Easy", "Moderate", "Challenging").forEach { opt ->
                        FilterChip(
                            selected = difficulty == opt,
                            onClick = { difficulty = opt },
                            label = { Text(opt) }
                        )
                    }
                }
                Text("Fatigue Feedback", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Fresh", "Manageable", "High fatigue").forEach { opt ->
                        FilterChip(
                            selected = fatigue == opt,
                            onClick = { fatigue = opt },
                            label = { Text(opt) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Session notes (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(difficulty, fatigue, notes) },
                modifier = Modifier.testTag("save_workout_confirm_button")
            ) {
                Text("Save Workout")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Back")
            }
        }
    )
}
