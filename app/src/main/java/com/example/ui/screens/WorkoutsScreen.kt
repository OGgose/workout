package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DayOfWeekKey
import com.example.domain.Exercise
import com.example.domain.ExerciseCategory
import com.example.domain.ScheduleDay
import com.example.domain.SeedData
import com.example.ui.components.AthleticaCard
import com.example.ui.components.ExerciseDiagramCanvas
import com.example.ui.theme.LocalAthleticaColors
import com.example.ui.viewmodel.AthleticaUiState

enum class WorkoutsSubTab(val label: String) {
    SCHEDULE("Schedule"),
    LIBRARY("Library"),
    TIMERS("Timers"),
    POSTURE("Posture")
}

@Composable
fun WorkoutsScreen(
    state: AthleticaUiState,
    initialSubTab: WorkoutsSubTab = WorkoutsSubTab.SCHEDULE,
    onStartWorkout: (ScheduleDay) -> Unit,
    onSwapScheduleDays: (DayOfWeekKey, DayOfWeekKey) -> Unit,
    onTogglePlank: () -> Unit,
    onResetPlank: (Int?) -> Unit,
    onLogPlank: () -> Unit,
    onToggleRest: () -> Unit,
    onResetRest: (Int?) -> Unit,
    onToggleExerciseTimer: () -> Unit,
    onResetExerciseTimer: (Int?) -> Unit,
    onToggleCardioInterval: () -> Unit,
    onResetCardioInterval: () -> Unit,
    onUpdateCardioConfig: (Int, Int, Int) -> Unit,
    onLogPostureSession: (List<String>, Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember(initialSubTab) { mutableStateOf(initialSubTab) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Training Hub", style = MaterialTheme.typography.headlineLarge)
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(WorkoutsSubTab.entries) { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("workouts_subtab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            when (activeTab) {
                WorkoutsSubTab.SCHEDULE -> {
                    item {
                        ScheduleSection(
                            schedule = state.schedule,
                            todayKey = state.todayDayKey,
                            onStartWorkout = onStartWorkout,
                            onSwapScheduleDays = onSwapScheduleDays
                        )
                    }
                }

                WorkoutsSubTab.LIBRARY -> {
                    item {
                        ExerciseLibrarySection(state = state)
                    }
                }

                WorkoutsSubTab.TIMERS -> {
                    item {
                        TimersStudioContent(
                            state = state,
                            onTogglePlank = onTogglePlank,
                            onResetPlank = onResetPlank,
                            onLogPlank = onLogPlank,
                            onToggleRest = onToggleRest,
                            onResetRest = onResetRest,
                            onToggleExercise = onToggleExerciseTimer,
                            onResetExercise = onResetExerciseTimer,
                            onToggleCardioInterval = onToggleCardioInterval,
                            onResetCardioInterval = onResetCardioInterval,
                            onUpdateCardioConfig = onUpdateCardioConfig
                        )
                    }
                }

                WorkoutsSubTab.POSTURE -> {
                    item {
                        PostureHubContent(
                            state = state,
                            onLogPostureSession = onLogPostureSession
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleSection(
    schedule: List<ScheduleDay>,
    todayKey: DayOfWeekKey,
    onStartWorkout: (ScheduleDay) -> Unit,
    onSwapScheduleDays: (DayOfWeekKey, DayOfWeekKey) -> Unit
) {
    val ext = LocalAthleticaColors.current
    var swapSourceDay by remember { mutableStateOf<ScheduleDay?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Missed sessions are never doubled—reschedule or swap days freely based on recovery.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        schedule.forEach { day ->
            val isToday = day.dayKey == todayKey
            AthleticaCard(
                borderColor = when {
                    isToday -> ext.electricBlue
                    day.isRecoveryDay -> ext.recoveryOrange.copy(alpha = 0.5f)
                    else -> ext.subtleBorder
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = day.dayKey.fullLabel.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isToday) ext.electricBlue else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isToday) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ext.electricBlue.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        "TODAY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.electricBlue,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(day.title, style = MaterialTheme.typography.titleLarge)
                        Text(
                            day.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (day.estimatedMinutes > 0) {
                        Text(
                            text = "${day.estimatedMinutes}m",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.violetAccent
                        )
                    }
                }

                if (day.exerciseIds.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val names = day.exerciseIds.mapNotNull { SeedData.exerciseMap[it]?.name }
                    Text(
                        text = names.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onStartWorkout(day) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (day.isRestDay) "Light Mobility" else "Start")
                    }
                    OutlinedButton(
                        onClick = { swapSourceDay = day },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "Reschedule day", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reschedule")
                    }
                }
            }
        }
    }

    swapSourceDay?.let { source ->
        AlertDialog(
            onDismissRequest = { swapSourceDay = null },
            title = { Text("Swap ${source.dayKey.fullLabel} (${source.title})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Pick another day to swap this programme with:")
                    schedule.filter { it.dayKey != source.dayKey }.forEach { target ->
                        OutlinedButton(
                            onClick = {
                                onSwapScheduleDays(source.dayKey, target.dayKey)
                                swapSourceDay = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${target.dayKey.fullLabel} — ${target.title}")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { swapSourceDay = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseLibrarySection(state: AthleticaUiState) {
    val ext = LocalAthleticaColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ExerciseCategory?>(null) }
    var selectedExercise by remember { mutableStateOf<Exercise?>(null) }

    val filteredExercises = remember(searchQuery, selectedCategory) {
        SeedData.exercises.filter { ex ->
            val matchesCat = selectedCategory == null || ex.category == selectedCategory
            val matchesSearch = searchQuery.isBlank() ||
                ex.name.contains(searchQuery, ignoreCase = true) ||
                ex.muscleGroups.contains(searchQuery, ignoreCase = true) ||
                ex.equipment.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesSearch
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text("Search exercises, muscles, equipment...") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("library_search_input")
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All") }
                )
            }
            items(ExerciseCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    label = { Text(cat.label) }
                )
            }
        }

        filteredExercises.forEach { ex ->
            AthleticaCard(
                modifier = Modifier.clickable { selectedExercise = ex }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ex.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${ex.category.label} · ${ex.muscleGroups}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ext.cardElevated
                    ) {
                        Text(
                            ex.repsLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.electricBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Equipment: ${ex.equipment} · Rest: ${ex.restSeconds}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Home Equipment Inventory & Safety Locks
        AthleticaCard(containerColor = ext.obsidianPanel) {
            Text("Home Equipment & Safety Rules", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            state.equipment.forEach { item ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = ext.cardElevated,
                    border = BorderStroke(
                        1.dp,
                        if (!item.isEnabledForBeginner) ext.recoveryOrange.copy(alpha = 0.6f) else ext.subtleBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!item.isEnabledForBeginner) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = "Locked for beginner safety",
                                tint = ext.recoveryOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Column {
                            Text(item.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                item.statusNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    selectedExercise?.let { ex ->
        AlertDialog(
            onDismissRequest = { selectedExercise = null },
            title = { Text(ex.name) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExerciseDiagramCanvas(
                        diagramType = ex.diagramType,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )
                    Text("${ex.category.label} · ${ex.difficulty}", style = MaterialTheme.typography.labelMedium, color = ext.electricBlue)
                    Text("Muscles: ${ex.muscleGroups}", style = MaterialTheme.typography.bodySmall)
                    Text("Equipment: ${ex.equipment}", style = MaterialTheme.typography.bodySmall)
                    Text("Prescription: ${ex.repsLabel} · Rest ${ex.restSeconds}s", style = MaterialTheme.typography.bodySmall)
                    Text("Instructions", style = MaterialTheme.typography.labelLarge, color = ext.electricBlue)
                    Text(ex.instructions, style = MaterialTheme.typography.bodyMedium)
                    Text("Common Mistakes", style = MaterialTheme.typography.labelLarge, color = ext.recoveryOrange)
                    Text(ex.commonMistakes, style = MaterialTheme.typography.bodyMedium)
                    Text("Safety Notes", style = MaterialTheme.typography.labelLarge, color = ext.completedGreen)
                    Text(ex.safetyNotes, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                Button(onClick = { selectedExercise = null }) { Text("Close") }
            }
        )
    }
}
