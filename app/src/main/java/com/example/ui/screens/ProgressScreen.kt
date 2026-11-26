package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DateUtils
import com.example.domain.DetailedAttributeKey
import com.example.domain.WorkoutRecord
import com.example.ui.components.AthleticaCard
import com.example.ui.components.AttributeProgressRow
import com.example.ui.components.WorkoutRecordEditDialog
import com.example.ui.components.formatSecondsMmSs
import com.example.ui.theme.LocalAthleticaColors
import com.example.ui.viewmodel.AthleticaUiState

@Composable
fun ProgressScreen(
    state: AthleticaUiState,
    onUpdateWorkoutRecord: (WorkoutRecord) -> Unit,
    onDeleteWorkoutRecord: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalAthleticaColors.current
    var isMonthlyView by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<WorkoutRecord?>(null) }

    val todayIso = remember(state.nowMs) { DateUtils.todayIso(state.nowMs) }
    val chartBuckets = remember(state.workoutRecords, state.postureSessions, isMonthlyView, todayIso) {
        if (!isMonthlyView) {
            // Last 7 days
            (6 downTo 0).map { daysAgo ->
                val iso = DateUtils.isoDaysAgo(daysAgo, state.nowMs)
                val mins = state.workoutRecords.filter { it.dateIso == iso }.sumOf { it.durationMinutes } +
                    state.postureSessions.filter { it.dateIso == iso }.sumOf { it.durationMinutes }
                val xp = state.workoutRecords.filter { it.dateIso == iso }.sumOf { it.xpEarned } +
                    state.postureSessions.filter { it.dateIso == iso }.sumOf { it.xpEarned }
                Triple(DateUtils.shortDayLabel(iso), mins, xp)
            }
        } else {
            // Last 4 weeks
            (3 downTo 0).map { weeksAgo ->
                val endIso = DateUtils.isoDaysAgo(weeksAgo * 7, state.nowMs)
                val startIso = DateUtils.isoDaysAgo(weeksAgo * 7 + 6, state.nowMs)
                val mins = state.workoutRecords
                    .filter { DateUtils.isWithinInclusiveIsoRange(it.dateIso, startIso, endIso) }
                    .sumOf { it.durationMinutes } +
                    state.postureSessions
                        .filter { DateUtils.isWithinInclusiveIsoRange(it.dateIso, startIso, endIso) }
                        .sumOf { it.durationMinutes }
                val xp = state.workoutRecords
                    .filter { DateUtils.isWithinInclusiveIsoRange(it.dateIso, startIso, endIso) }
                    .sumOf { it.xpEarned } +
                    state.postureSessions
                        .filter { DateUtils.isWithinInclusiveIsoRange(it.dateIso, startIso, endIso) }
                        .sumOf { it.xpEarned }
                Triple("W-${weeksAgo + 1}", mins, xp)
            }
        }
    }

    val periodWorkouts = remember(state.workoutRecords, isMonthlyView, todayIso) {
        val cutoffIso = DateUtils.isoDaysAgo(if (isMonthlyView) 29 else 6, state.nowMs)
        state.workoutRecords.filter { DateUtils.isWithinInclusiveIsoRange(it.dateIso, cutoffIso, todayIso) }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Progress & History", style = MaterialTheme.typography.headlineLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = !isMonthlyView,
                            onClick = { isMonthlyView = false },
                            label = { Text("Weekly") },
                            modifier = Modifier.testTag("progress_weekly_chip")
                        )
                        FilterChip(
                            selected = isMonthlyView,
                            onClick = { isMonthlyView = true },
                            label = { Text("Monthly") },
                            modifier = Modifier.testTag("progress_monthly_chip")
                        )
                    }
                }
            }

            // Period Chart Card
            item {
                AthleticaCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.ShowChart, contentDescription = null, tint = ext.electricBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isMonthlyView) "Monthly Activity (Minutes & XP)" else "Weekly Activity (Minutes & XP)",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${periodWorkouts.size} workouts · ${periodWorkouts.sumOf { it.durationMinutes }} min · ${periodWorkouts.sumOf { it.totalSetsCompleted }} sets",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.electricBlue
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    val maxMinutes = (chartBuckets.maxOfOrNull { it.second } ?: 30).coerceAtLeast(30)
                    val barColor = ext.electricBlue
                    val trackColor = ext.cardElevated

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        val barCount = chartBuckets.size.coerceAtLeast(1)
                        val slotW = size.width / barCount
                        val barW = (slotW * 0.48f).coerceAtMost(44f)
                        chartBuckets.forEachIndexed { idx, (_, mins, _) ->
                            val x = idx * slotW + (slotW - barW) / 2f
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(x, 8f),
                                size = Size(barW, size.height - 16f),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                            val frac = (mins.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
                            val barH = ((size.height - 16f) * frac).coerceAtLeast(if (mins > 0) 12f else 0f)
                            if (barH > 0f) {
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(x, size.height - 8f - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        chartBuckets.forEach { (label, mins, _) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(label, style = MaterialTheme.typography.labelSmall)
                                Text(
                                    "${mins}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Cardio, Plank & Posture Highlights
            item {
                val bestPlank = state.workoutRecords.maxOfOrNull { it.bestPlankSeconds } ?: 0
                val cardioCount = state.workoutRecords.count { it.isCardioSession }
                val postureCount = state.postureSessions.size + state.workoutRecords.count { it.isPostureSession }

                AthleticaCard(containerColor = ext.obsidianPanel) {
                    Text("Modality Summary", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Best Plank", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(if (bestPlank > 0) formatSecondsMmSs(bestPlank) else "Not logged", style = MaterialTheme.typography.titleMedium)
                        }
                        Column {
                            Text("Cardio Sessions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$cardioCount", style = MaterialTheme.typography.titleMedium, color = ext.electricBlue)
                        }
                        Column {
                            Text("Posture Sessions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$postureCount", style = MaterialTheme.typography.titleMedium, color = ext.completedGreen)
                        }
                    }
                }
            }

            // Detailed Attribute Participation Breakdown
            item {
                AthleticaCard {
                    Text("Training Participation Breakdown", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "XP reflects exercise consistency and volume—not medical measurements of muscle growth.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DetailedAttributeKey.entries.forEachIndexed { idx, attr ->
                            val xp = state.detailedAttributes[attr] ?: 0
                            AttributeProgressRow(
                                label = attr.label,
                                xpValue = xp,
                                targetScale = 100,
                                accentColor = if (idx % 2 == 0) ext.electricBlue else ext.violetAccent
                            )
                        }
                    }
                }
            }

            // Personal Workout History
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = ext.violetAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Workout History (${state.workoutRecords.size})", style = MaterialTheme.typography.titleLarge)
                }
            }

            if (state.workoutRecords.isEmpty()) {
                item {
                    AthleticaCard {
                        Text(
                            "No workout records yet. Start your first session from Home or Workouts!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(state.workoutRecords, key = { it.id }) { record ->
                    AthleticaCard(
                        borderColor = if (record.isPendingConfirmation) ext.recoveryOrange else ext.subtleBorder,
                        modifier = Modifier.clickable { editingRecord = record }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(record.workoutName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${record.dateIso} · ${record.dayOfWeek.fullLabel} · ${record.durationMinutes} min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ext.electricBlue.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        "+${record.xpEarned} XP",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ext.electricBlue,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Edit workout record",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Difficulty: ${record.perceivedDifficulty} · Fatigue: ${record.fatigueFeedback}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        if (record.exercisesPerformed.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val exLine = record.exercisesPerformed.joinToString(", ") {
                                val repsInfo = if (it.repsPerSetCompleted.isNotEmpty()) {
                                    " (${it.repsPerSetCompleted.joinToString("/")} reps)"
                                } else ""
                                "${it.exerciseName}: ${it.setsCompleted}s$repsInfo"
                            }
                            Text(
                                text = exLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (record.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Notes: ${record.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    editingRecord?.let { rec ->
        WorkoutRecordEditDialog(
            record = rec,
            isConfirmationMode = rec.isPendingConfirmation,
            onDismiss = { editingRecord = null },
            onSave = { updated ->
                onUpdateWorkoutRecord(updated)
                editingRecord = null
            },
            onDelete = {
                onDeleteWorkoutRecord(rec.id)
                editingRecord = null
            }
        )
    }
}
