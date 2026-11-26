package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.UserProfile
import com.example.ui.components.AthleticaCard
import com.example.ui.theme.LocalAthleticaColors
import com.example.ui.viewmodel.AthleticaUiState
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    state: AthleticaUiState,
    onUpdateProfile: (UserProfile) -> Unit,
    onExportJsonRequested: suspend () -> String,
    onImportJson: (String) -> Unit,
    onOpenScheduleTab: () -> Unit,
    onResetData: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalAthleticaColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showResistanceDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportJsonRequested()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    onShowMessage("Backup exported successfully.")
                }.onFailure {
                    onShowMessage("Export failed: ${it.message}")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader().readText()
                    } ?: throw IllegalStateException("Could not read selected file.")
                }.onSuccess { rawJson ->
                    onImportJson(rawJson)
                }.onFailure {
                    onShowMessage("Could not open backup: ${it.message}")
                }
            }
        }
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
                Text("Profile & Settings", style = MaterialTheme.typography.headlineLarge)
            }

            // Athlete Profile Card
            item {
                val p = state.profile
                AthleticaCard(borderColor = ext.electricBlue) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = ext.electricBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(p.name, style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "${p.experience} · ${p.height} · ${p.trainingLocation}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { showEditProfileDialog = true },
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    ProfileInfoRow("Session Time", p.availableSessionTime)
                    ProfileInfoRow("Preferred Time", p.preferredTrainingTime)
                    ProfileInfoRow("Primary Objective", p.primaryObjective)
                    ProfileInfoRow("Secondary Objectives", p.secondaryObjectives)
                }
            }

            // Preferences & Equipment Settings
            item {
                val p = state.profile
                AthleticaCard {
                    Text("Preferences & Equipment", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(10.dp))

                    SettingSwitchRow(
                        title = "Dark Charcoal Theme",
                        subtitle = "Switch between dark athletic mode and light mode",
                        checked = p.darkTheme,
                        onCheckedChange = { onUpdateProfile(p.copy(darkTheme = it)) }
                    )
                    SettingSwitchRow(
                        title = "Timer Sound Notifications",
                        subtitle = "Play subtle audio chime when timers finish",
                        checked = p.soundEnabled,
                        onCheckedChange = { onUpdateProfile(p.copy(soundEnabled = it)) }
                    )
                    SettingSwitchRow(
                        title = "Show Detailed XP Counters",
                        subtitle = "Display exact XP values on Home & Progression",
                        checked = p.showDetailedXp,
                        onCheckedChange = { onUpdateProfile(p.copy(showDetailedXp = it)) }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenScheduleTab,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Schedule")
                        }
                        OutlinedButton(
                            onClick = { showResistanceDialog = true },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(if (p.resistanceBandConfirmed) "Band Confirmed" else "Confirm Bands")
                        }
                    }
                }
            }

            // JSON Backup & Restore + Reset
            item {
                AthleticaCard(containerColor = ext.obsidianPanel) {
                    Text("Offline Data & Backup", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "All workouts, timers, achievements, and profile data live locally on your device. Export JSON to transfer between devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { exportLauncher.launch("project_athletica_backup.json") },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_json_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_json_button")
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_data_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.safetyRed)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Application Data")
                    }
                }
            }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            profile = state.profile,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                onUpdateProfile(updated)
                showEditProfileDialog = false
            }
        )
    }

    if (showResistanceDialog) {
        var bandType by remember { mutableStateOf(state.profile.resistanceBandType) }
        AlertDialog(
            onDismissRequest = { showResistanceDialog = false },
            title = { Text("Confirm Resistance Equipment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Resistance equipment with handles is held back until you confirm the exact type (e.g., light latex tube, fabric loop, adjustable cable).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = bandType,
                        onValueChange = { bandType = it },
                        label = { Text("Resistance Equipment Type") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(
                        state.profile.copy(
                            resistanceBandConfirmed = true,
                            resistanceBandType = bandType.ifBlank { "Confirmed light resistance band" }
                        )
                    )
                    showResistanceDialog = false
                }) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResistanceDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset All Data?") },
            text = {
                Text("This clears your workout history, XP, achievements, and profile changes back to initial defaults. Consider exporting a JSON backup first.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetData()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.safetyRed)
                ) {
                    Text("Reset Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (UserProfile) -> Unit
) {
    var name by remember { mutableStateOf(profile.name) }
    var height by remember { mutableStateOf(profile.height) }
    var experience by remember { mutableStateOf(profile.experience) }
    var location by remember { mutableStateOf(profile.trainingLocation) }
    var sessionTime by remember { mutableStateOf(profile.availableSessionTime) }
    var preferredTime by remember { mutableStateOf(profile.preferredTrainingTime) }
    var primaryObj by remember { mutableStateOf(profile.primaryObjective) }
    var secondaryObj by remember { mutableStateOf(profile.secondaryObjectives) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Athlete Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = height, onValueChange = { height = it }, label = { Text("Height") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = experience, onValueChange = { experience = it }, label = { Text("Experience") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Training Location") }, singleLine = true)
                OutlinedTextField(value = sessionTime, onValueChange = { sessionTime = it }, label = { Text("Available Session Time") }, singleLine = true)
                OutlinedTextField(value = preferredTime, onValueChange = { preferredTime = it }, label = { Text("Preferred Time") }, singleLine = true)
                OutlinedTextField(value = primaryObj, onValueChange = { primaryObj = it }, label = { Text("Primary Objective") })
                OutlinedTextField(value = secondaryObj, onValueChange = { secondaryObj = it }, label = { Text("Secondary Objectives") })
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    profile.copy(
                        name = name.ifBlank { profile.name },
                        height = height.ifBlank { profile.height },
                        experience = experience.ifBlank { profile.experience },
                        trainingLocation = location.ifBlank { profile.trainingLocation },
                        availableSessionTime = sessionTime.ifBlank { profile.availableSessionTime },
                        preferredTrainingTime = preferredTime.ifBlank { profile.preferredTrainingTime },
                        primaryObjective = primaryObj.ifBlank { profile.primaryObjective },
                        secondaryObjectives = secondaryObj.ifBlank { profile.secondaryObjectives }
                    )
                )
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
