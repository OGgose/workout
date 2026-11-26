package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.RankUpDialog
import com.example.ui.components.SafetyCheckInBottomSheet
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveWorkoutScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.WorkoutsScreen
import com.example.ui.screens.WorkoutsSubTab
import com.example.ui.theme.AthleticaTheme
import com.example.ui.theme.LocalAthleticaColors
import com.example.ui.viewmodel.AthleticaViewModel

enum class MainNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    WORKOUTS("Workouts", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter),
    PROGRESS("Progress", Icons.AutoMirrored.Filled.ShowChart, Icons.AutoMirrored.Outlined.ShowChart),
    ACHIEVEMENTS("Achievements", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: AthleticaViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            AthleticaTheme(darkTheme = state.profile.darkTheme) {
                AthleticaAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun AthleticaAppRoot(viewModel: AthleticaViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(MainNavTab.HOME) }
    var workoutsInitialSubTab by rememberSaveable { mutableStateOf(WorkoutsSubTab.SCHEDULE) }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    if (currentTab != MainNavTab.HOME && state.activeWorkout == null) {
        BackHandler {
            currentTab = MainNavTab.HOME
        }
    }

    val activeWorkout = state.activeWorkout
    if (activeWorkout != null) {
        LiveWorkoutScreen(
            activeState = activeWorkout,
            nowMs = state.nowMs,
            onAdjustReps = viewModel::adjustLiveReps,
            onCompleteSet = viewModel::completeCurrentSet,
            onNextSetOrExercise = viewModel::advanceAfterSetOrMoveNext,
            onSkipExercise = viewModel::skipCurrentExercise,
            onTogglePause = viewModel::toggleLiveWorkoutPause,
            onToggleRestTimer = viewModel::toggleLiveRestTimer,
            onAdjustRestSeconds = viewModel::adjustLiveRestSeconds,
            onToggleExerciseTimer = viewModel::toggleLiveExerciseTimer,
            onResetExerciseTimer = viewModel::resetLiveExerciseTimer,
            onFinishWorkout = viewModel::finishLiveWorkout,
            onCancelWorkout = viewModel::cancelLiveWorkout
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 720.dp
            val ext = LocalAthleticaColors.current

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = ext.obsidianPanel,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            MainNavTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize()
                ) {
                    if (useNavRail) {
                        NavigationRail(containerColor = ext.obsidianPanel) {
                            MainNavTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    when (currentTab) {
                        MainNavTab.HOME -> {
                            HomeScreen(
                                state = state,
                                onStartWorkout = viewModel::requestStartWorkout,
                                onConfirmPendingSession = viewModel::confirmPendingSession,
                                onOpenScheduleTab = {
                                    workoutsInitialSubTab = WorkoutsSubTab.SCHEDULE
                                    currentTab = MainNavTab.WORKOUTS
                                }
                            )
                        }

                        MainNavTab.WORKOUTS -> {
                            WorkoutsScreen(
                                state = state,
                                initialSubTab = workoutsInitialSubTab,
                                onStartWorkout = viewModel::requestStartWorkout,
                                onSwapScheduleDays = viewModel::swapScheduleDays,
                                onTogglePlank = viewModel::togglePlankTimer,
                                onResetPlank = viewModel::resetPlankTimer,
                                onLogPlank = viewModel::logStandalonePlank,
                                onToggleRest = viewModel::toggleStandaloneRestTimer,
                                onResetRest = viewModel::resetStandaloneRestTimer,
                                onToggleExerciseTimer = viewModel::toggleExerciseTimer,
                                onResetExerciseTimer = viewModel::resetExerciseTimer,
                                onToggleCardioInterval = viewModel::toggleCardioIntervalTimer,
                                onResetCardioInterval = viewModel::resetCardioIntervalTimer,
                                onUpdateCardioConfig = viewModel::updateCardioIntervalConfig,
                                onLogPostureSession = viewModel::logPostureSession
                            )
                        }

                        MainNavTab.PROGRESS -> {
                            ProgressScreen(
                                state = state,
                                onUpdateWorkoutRecord = viewModel::updateWorkoutRecord,
                                onDeleteWorkoutRecord = viewModel::deleteWorkoutRecord
                            )
                        }

                        MainNavTab.ACHIEVEMENTS -> {
                            AchievementsScreen(state = state)
                        }

                        MainNavTab.PROFILE -> {
                            ProfileScreen(
                                state = state,
                                onUpdateProfile = viewModel::updateProfile,
                                onExportJsonRequested = viewModel::exportBackupJson,
                                onImportJson = viewModel::importBackupJson,
                                onOpenScheduleTab = {
                                    workoutsInitialSubTab = WorkoutsSubTab.SCHEDULE
                                    currentTab = MainNavTab.WORKOUTS
                                },
                                onResetData = viewModel::resetAllData,
                                onShowMessage = viewModel::showStatusMessage
                            )
                        }
                    }
                }
            }
        }
    }

    state.safetyCheckTargetDay?.let { targetDay ->
        SafetyCheckInBottomSheet(
            targetDay = targetDay,
            onDismiss = viewModel::dismissSafetyCheck,
            onStartPlannedWorkout = {
                viewModel.beginWorkoutFromCheckIn(targetDay, useRecoveryAlternative = false)
            },
            onStartRecoveryInstead = {
                viewModel.beginWorkoutFromCheckIn(targetDay, useRecoveryAlternative = true)
            }
        )
    }

    state.rankUpBanner?.let { newRank ->
        RankUpDialog(
            newRank = newRank,
            onDismiss = viewModel::clearRankUpBanner
        )
    }
}
