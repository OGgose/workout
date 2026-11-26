package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.FitnessRank
import com.example.ui.components.AthleticaCard
import com.example.ui.theme.LocalAthleticaColors
import com.example.ui.viewmodel.AthleticaUiState

@Composable
fun AchievementsScreen(
    state: AthleticaUiState,
    modifier: Modifier = Modifier
) {
    val ext = LocalAthleticaColors.current
    val unlockedCount = state.achievements.count { it.isUnlocked }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Ranks & Achievements", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "$unlockedCount of ${state.achievements.size} milestones unlocked",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Rank Ladder
            item {
                AthleticaCard(containerColor = ext.obsidianPanel, borderColor = ext.violetAccent) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MilitaryTech, contentDescription = null, tint = ext.violetAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Athletic Rank Ladder", style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FitnessRank.entries.forEach { rank ->
                            val isCurrent = state.levelProgress.rank == rank
                            val isReached = state.levelProgress.level >= rank.minLevel
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isCurrent) ext.electricBlue.copy(alpha = 0.16f) else ext.cardElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (isCurrent) ext.electricBlue else ext.subtleBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rank.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCurrent) ext.electricBlue else if (isReached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (isCurrent) "CURRENT · LVL ${state.levelProgress.level}" else "Levels ${rank.minLevel}–${rank.maxLevel}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isCurrent) ext.electricBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Achievements Grid/List
            items(state.achievements, key = { it.id.name }) { ach ->
                AthleticaCard(
                    containerColor = if (ach.isUnlocked) ext.completedGreenBg else MaterialTheme.colorScheme.surface,
                    borderColor = if (ach.isUnlocked) ext.completedGreen else ext.subtleBorder
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (ach.isUnlocked) ext.completedGreen.copy(alpha = 0.2f) else ext.cardElevated,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (ach.isUnlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                    contentDescription = if (ach.isUnlocked) "Unlocked" else "Locked",
                                    tint = if (ach.isUnlocked) ext.completedGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ach.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ach.isUnlocked) ext.completedGreen else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${ach.currentProgress}/${ach.targetProgress}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (ach.isUnlocked) ext.completedGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = ach.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val frac = (ach.currentProgress.toFloat() / ach.targetProgress.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(7.dp)),
                                color = if (ach.isUnlocked) ext.completedGreen else ext.electricBlue,
                                trackColor = ext.cardElevated,
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }
    }
}
