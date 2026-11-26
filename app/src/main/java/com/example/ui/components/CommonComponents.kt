package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.FitnessRank
import com.example.domain.ReadinessCheckIn
import com.example.domain.ReadinessChoice
import com.example.domain.ScheduleDay
import com.example.domain.WorkoutRecord
import com.example.ui.theme.LocalAthleticaColors

fun formatSecondsMmSs(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}

@Composable
fun AthleticaCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = LocalAthleticaColors.current.subtleBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun AttributeProgressRow(
    label: String,
    xpValue: Int,
    targetScale: Int = 120,
    accentColor: Color = LocalAthleticaColors.current.electricBlue
) {
    val progress by animateFloatAsState(
        targetValue = (xpValue.toFloat() / targetScale.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(500),
        label = "attr_progress"
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "$xpValue XP",
                style = MaterialTheme.typography.labelMedium,
                color = accentColor
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(8.dp)),
            color = accentColor,
            trackColor = LocalAthleticaColors.current.cardElevated,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalAthleticaColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = ext.obsidianPanel,
        border = BorderStroke(1.dp, ext.subtleBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafetyCheckInBottomSheet(
    targetDay: ScheduleDay,
    onDismiss: () -> Unit,
    onStartPlannedWorkout: () -> Unit,
    onStartRecoveryInstead: () -> Unit
) {
    val ext = LocalAthleticaColors.current
    var checkIn by remember { mutableStateOf(ReadinessCheckIn()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.HealthAndSafety,
                    contentDescription = "Safety Check-in",
                    tint = ext.electricBlue,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Pre-Workout Safety & Readiness",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Required check before starting ${targetDay.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "1. How are your muscles feeling today?",
                style = MaterialTheme.typography.titleMedium
            )

            ReadinessChoice.entries.forEach { choice ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (checkIn.muscleFeeling == choice) {
                        if (choice == ReadinessChoice.PAIN_OR_SYMPTOMS) ext.safetyRedBg else ext.cardElevated
                    } else ext.obsidianPanel,
                    border = BorderStroke(
                        1.dp,
                        if (checkIn.muscleFeeling == choice) ext.electricBlue else ext.subtleBorder
                    ),
                    onClick = { checkIn = checkIn.copy(muscleFeeling = choice) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = checkIn.muscleFeeling == choice,
                            onClick = { checkIn = checkIn.copy(muscleFeeling = choice) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(choice.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                choice.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Text(
                text = "2. Quick Safety Questions",
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = checkIn.hasUnusualPain,
                    onCheckedChange = { checkIn = checkIn.copy(hasUnusualPain = it) }
                )
                Text("Any unusual or sharp pain?", style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = checkIn.hasDizzinessOrWeakness,
                    onCheckedChange = { checkIn = checkIn.copy(hasDizzinessOrWeakness = it) }
                )
                Text("Any dizziness or unusual weakness?", style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = checkIn.feelsRecoveredFromLast,
                    onCheckedChange = { checkIn = checkIn.copy(feelsRecoveredFromLast = it) }
                )
                Text("I feel recovered enough from my last session", style = MaterialTheme.typography.bodyMedium)
            }

            if (checkIn.requiresImmediateStop) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.safetyRedBg,
                    border = BorderStroke(1.dp, ext.safetyRed)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = ext.safetyRed)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Workout Paused for Safety",
                                style = MaterialTheme.typography.titleMedium,
                                color = ext.safetyRed
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Because you reported pain, dizziness, or unusual weakness, please stop today's workout flow, rest, tell a trusted adult, and seek appropriate medical advice. Never train through pain.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("safety_stop_close_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.safetyRed)
                ) {
                    Text("Close & Rest Safely")
                }
            } else if (checkIn.recommendsRecoveryInstead) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.recoveryOrangeBg,
                    border = BorderStroke(1.dp, ext.recoveryOrange)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Recovery Recommended Today",
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.recoveryOrange
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "With noticeable soreness or tiredness, switching to gentle recovery mobility helps your body adapt safely without training to exhaustion.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Button(
                    onClick = onStartRecoveryInstead,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("switch_to_recovery_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.recoveryOrange)
                ) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Switch to Gentle Recovery Flow")
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Rest Today Instead")
                }
            } else {
                Text(
                    "Safety reminder: Focus on smooth control. Muscle shaking or exhaustion is never a goal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onStartPlannedWorkout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_start_workout_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Begin ${targetDay.title}")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutRecordEditDialog(
    record: WorkoutRecord,
    isConfirmationMode: Boolean,
    onDismiss: () -> Unit,
    onSave: (WorkoutRecord) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var durationStr by remember { mutableStateOf(record.durationMinutes.toString()) }
    var setsStr by remember { mutableStateOf(record.totalSetsCompleted.toString()) }
    var repsStr by remember { mutableStateOf(record.totalRepsCompleted.toString()) }
    var difficulty by remember { mutableStateOf(record.perceivedDifficulty) }
    var fatigue by remember { mutableStateOf(record.fatigueFeedback) }
    var notes by remember { mutableStateOf(record.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isConfirmationMode) "Confirm Initial Thursday Session"
                else "Edit Workout Record"
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = record.workoutName,
                    style = MaterialTheme.typography.titleMedium,
                    color = LocalAthleticaColors.current.electricBlue
                )
                OutlinedTextField(
                    value = durationStr,
                    onValueChange = { durationStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Duration (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = setsStr,
                        onValueChange = { setsStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Sets (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = repsStr,
                        onValueChange = { repsStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Reps (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Perceived Difficulty", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Easy", "Moderate", "Challenging").forEach { option ->
                        FilterChip(
                            selected = difficulty == option,
                            onClick = { difficulty = option },
                            label = { Text(option) }
                        )
                    }
                }
                OutlinedTextField(
                    value = fatigue,
                    onValueChange = { fatigue = it },
                    label = { Text("Fatigue Feedback") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updated = record.copy(
                        durationMinutes = durationStr.toIntOrNull()?.coerceIn(1, 240) ?: record.durationMinutes,
                        totalSetsCompleted = setsStr.toIntOrNull()?.coerceAtLeast(0) ?: record.totalSetsCompleted,
                        totalRepsCompleted = repsStr.toIntOrNull()?.coerceAtLeast(0) ?: record.totalRepsCompleted,
                        perceivedDifficulty = difficulty.ifBlank { "Moderate" },
                        fatigueFeedback = fatigue.ifBlank { "Manageable" },
                        notes = notes,
                        isPendingConfirmation = false
                    )
                    onSave(updated)
                }
            ) {
                Text(if (isConfirmationMode) "Confirm & Save" else "Save Changes")
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null && !isConfirmationMode) {
                    TextButton(onClick = onDelete) {
                        Text("Delete", color = LocalAthleticaColors.current.safetyRed)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
fun RankUpDialog(
    newRank: FitnessRank,
    onDismiss: () -> Unit
) {
    val ext = LocalAthleticaColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = ext.electricBlue,
                modifier = Modifier.size(36.dp)
            )
        },
        title = { Text("Rank Up! ${newRank.title}") },
        text = {
            Text(
                "You reached ${newRank.title} rank (Levels ${newRank.minLevel}–${newRank.maxLevel}) through consistent, balanced training and recovery.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Continue")
            }
        }
    )
}
