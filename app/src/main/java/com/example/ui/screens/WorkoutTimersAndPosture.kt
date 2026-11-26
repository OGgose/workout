package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.domain.SeedData
import com.example.ui.components.AthleticaCard
import com.example.ui.components.formatSecondsMmSs
import com.example.ui.theme.LocalAthleticaColors
import com.example.ui.viewmodel.AthleticaUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimersStudioContent(
    state: AthleticaUiState,
    onTogglePlank: () -> Unit,
    onResetPlank: (Int?) -> Unit,
    onLogPlank: () -> Unit,
    onToggleRest: () -> Unit,
    onResetRest: (Int?) -> Unit,
    onToggleExercise: () -> Unit,
    onResetExercise: (Int?) -> Unit,
    onToggleCardioInterval: () -> Unit,
    onResetCardioInterval: () -> Unit,
    onUpdateCardioConfig: (workSec: Int, recoverySec: Int, rounds: Int) -> Unit
) {
    val ext = LocalAthleticaColors.current
    val nowMs = state.nowMs

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // A. Plank Timer
        val plankElapsedSec = (state.plankTimer.elapsedMs(nowMs) / 1000L).toInt()
        val plankTargetSec = (state.plankTimer.targetDurationMs / 1000L).toInt().coerceAtLeast(10)
        val plankProgress = (plankElapsedSec.toFloat() / plankTargetSec.toFloat()).coerceIn(0f, 1f)

        AthleticaCard(borderColor = ext.electricBlue) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = ext.electricBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Plank Timer", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    text = "${plankElapsedSec}s / ${plankTargetSec}s",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (plankElapsedSec >= plankTargetSec) ext.completedGreen else ext.electricBlue
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { plankProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(10.dp)),
                color = if (plankElapsedSec >= plankTargetSec) ext.completedGreen else ext.electricBlue,
                trackColor = ext.cardElevated,
                strokeCap = StrokeCap.Round
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(20, 30, 45, 60).forEach { sec ->
                    FilterChip(
                        selected = plankTargetSec == sec,
                        onClick = { onResetPlank(sec) },
                        label = { Text("${sec}s") }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onTogglePlank,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("plank_timer_toggle")
                ) {
                    Icon(if (state.plankTimer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (state.plankTimer.isRunning) "Pause" else if (plankElapsedSec > 0) "Resume" else "Start")
                }
                OutlinedButton(
                    onClick = { onResetPlank(null) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset plank timer")
                }
                Button(
                    onClick = onLogPlank,
                    enabled = plankElapsedSec >= 5,
                    modifier = Modifier.height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.completedGreen)
                ) {
                    Text("Log +10 XP")
                }
            }
        }

        // B. Rest Timer
        val restRemaining = (state.standaloneRestTimer.remainingMs(nowMs) / 1000L).toInt()
        val restTarget = (state.standaloneRestTimer.targetDurationMs / 1000L).toInt()
        AthleticaCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Rest Timer", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = formatSecondsMmSs(restRemaining),
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (restRemaining == 0) ext.completedGreen else ext.violetAccent
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(30, 45, 60, 90, 120).forEach { sec ->
                    FilterChip(
                        selected = restTarget == sec,
                        onClick = { onResetRest(sec) },
                        label = { Text("${sec}s") }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onToggleRest,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(if (state.standaloneRestTimer.isRunning) "Pause" else "Start / Resume")
                }
                OutlinedButton(
                    onClick = { onResetRest(null) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Reset")
                }
            }
        }

        // C. Exercise Countdown Timer
        val exRemaining = (state.exerciseTimer.remainingMs(nowMs) / 1000L).toInt()
        val exTarget = (state.exerciseTimer.targetDurationMs / 1000L).toInt()
        AthleticaCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Exercise Timer", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = formatSecondsMmSs(exRemaining),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ext.electricBlue
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(60 to "1m", 180 to "3m", 300 to "5m", 600 to "10m").forEach { (sec, label) ->
                    FilterChip(
                        selected = exTarget == sec,
                        onClick = { onResetExercise(sec) },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onToggleExercise,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(if (state.exerciseTimer.isRunning) "Pause" else "Start")
                }
                OutlinedButton(
                    onClick = { onResetExercise(null) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Reset")
                }
            }
        }

        // D. Cardio Interval Timer
        val cardioSnap = state.cardioIntervalTimer.snapshot(nowMs)
        var workSec by remember(state.cardioIntervalTimer.workSeconds) { mutableIntStateOf(state.cardioIntervalTimer.workSeconds) }
        var recSec by remember(state.cardioIntervalTimer.recoverySeconds) { mutableIntStateOf(state.cardioIntervalTimer.recoverySeconds) }
        var rounds by remember(state.cardioIntervalTimer.totalRounds) { mutableIntStateOf(state.cardioIntervalTimer.totalRounds) }

        AthleticaCard(
            borderColor = if (cardioSnap.isWorkPhase) ext.electricBlue else ext.completedGreen
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Rounded.DirectionsRun, contentDescription = null, tint = ext.violetAccent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cardio Interval Timer", style = MaterialTheme.typography.titleLarge)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (cardioSnap.isComplete) ext.completedGreenBg
                    else if (cardioSnap.isWorkPhase) ext.electricBlue.copy(alpha = 0.2f)
                    else ext.recoveryOrangeBg
                ) {
                    Text(
                        text = when {
                            cardioSnap.isComplete -> "DONE"
                            cardioSnap.isWorkPhase -> "WORK · R${cardioSnap.currentRound}/${cardioSnap.totalRounds}"
                            else -> "RECOVER · R${cardioSnap.currentRound}/${cardioSnap.totalRounds}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (cardioSnap.isWorkPhase) ext.electricBlue else ext.recoveryOrange,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formatSecondsMmSs(cardioSnap.phaseRemainingSeconds),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Total remaining: ${formatSecondsMmSs(cardioSnap.totalRemainingSeconds)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = workSec == 30 && recSec == 30,
                    onClick = {
                        workSec = 30; recSec = 30
                        onUpdateCardioConfig(30, 30, rounds)
                    },
                    label = { Text("30s/30s") }
                )
                FilterChip(
                    selected = workSec == 40 && recSec == 20,
                    onClick = {
                        workSec = 40; recSec = 20
                        onUpdateCardioConfig(40, 20, rounds)
                    },
                    label = { Text("40s/20s") }
                )
                FilterChip(
                    selected = rounds == 5,
                    onClick = {
                        rounds = if (rounds == 5) 8 else 5
                        onUpdateCardioConfig(workSec, recSec, rounds)
                    },
                    label = { Text("$rounds Rounds") }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onToggleCardioInterval,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(if (state.cardioIntervalTimer.isRunning) "Pause" else "Start")
                }
                OutlinedButton(
                    onClick = onResetCardioInterval,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Reset")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostureHubContent(
    state: AthleticaUiState,
    onLogPostureSession: (selectedExercises: List<String>, durationMinutes: Int, notes: String) -> Unit
) {
    val ext = LocalAthleticaColors.current
    val postureExercises = remember {
        listOf("Wall Angels", "Chin Tucks", "Shoulder Blade Squeezes", "Cat-Cow", "Bird Dogs")
    }
    val selected = remember {
        mutableStateListOf("Wall Angels", "Chin Tucks", "Shoulder Blade Squeezes")
    }
    var durationMin by remember { mutableIntStateOf(8) }
    var notes by remember { mutableStateOf("") }

    val cutoffIso = remember(state.nowMs) { DateUtils.isoDaysAgo(6, state.nowMs) }
    val todayIso = remember(state.nowMs) { DateUtils.todayIso(state.nowMs) }
    val weeklyPostureCount = remember(state.postureSessions, state.workoutRecords, cutoffIso, todayIso) {
        val standalone = state.postureSessions.count {
            DateUtils.isWithinInclusiveIsoRange(it.dateIso, cutoffIso, todayIso)
        }
        val inWorkouts = state.workoutRecords.count { record ->
            DateUtils.isWithinInclusiveIsoRange(record.dateIso, cutoffIso, todayIso) && (
                record.isPostureSession || record.exercisesPerformed.any {
                    SeedData.exerciseMap[it.exerciseId]?.isPostureFocused == true
                }
                )
        }
        standalone + inWorkouts
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Hero Banner Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = ext.obsidianPanel,
            border = BorderStroke(1.dp, ext.subtleBorder)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.img_posture_guide),
                    contentDescription = "Posture alignment illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.32f)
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = ext.electricBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Posture Practice Hub", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = "Weekly posture activity: $weeklyPostureCount sessions this week",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.completedGreen
                    )
                    Text(
                        text = "Gentle postural movement supports comfort and body awareness. Avoid forcing a stiff, rigid posture.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Record Posture Practice Session
        AthleticaCard {
            Text("Log Posture Practice", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            postureExercises.forEach { name ->
                val isChecked = selected.contains(name)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { checked ->
                            if (checked && !isChecked) selected.add(name)
                            else if (!checked) selected.remove(name)
                        }
                    )
                    Text(name, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 8, 12, 15).forEach { min ->
                    FilterChip(
                        selected = durationMin == min,
                        onClick = { durationMin = min },
                        label = { Text("${min}m") }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Comfort or break notes (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    onLogPostureSession(selected.toList(), durationMin, notes)
                    notes = ""
                },
                enabled = selected.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("log_posture_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Record Posture Session")
            }
        }

        // Educational Reminders (Non-diagnostic)
        AthleticaCard(containerColor = ext.obsidianPanel) {
            Text("Everyday Ergonomics & Movement", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            SeedData.postureEducationalReminders.forEach { tip ->
                Text(
                    text = "• $tip",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 3.dp)
                )
            }
        }
    }
}
