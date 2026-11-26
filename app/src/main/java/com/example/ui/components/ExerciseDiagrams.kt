package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.domain.ExerciseDiagramType
import com.example.ui.theme.LocalAthleticaColors

@Composable
fun ExerciseDiagramCanvas(
    diagramType: ExerciseDiagramType,
    modifier: Modifier = Modifier
) {
    val ext = LocalAthleticaColors.current
    val primary = ext.electricBlue
    val secondary = ext.violetAccent
    val guide = ext.subtleBorder

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ext.obsidianPanel)
            .border(1.dp, ext.subtleBorder, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val floorY = h * 0.84f

            // Subtle floor & grid reference
            drawLine(
                color = guide,
                start = Offset(w * 0.08f, floorY),
                end = Offset(w * 0.92f, floorY),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )

            when (diagramType) {
                ExerciseDiagramType.INCLINE_PUSH_UP -> {
                    // Elevated surface on right
                    drawRect(
                        color = secondary.copy(alpha = 0.25f),
                        topLeft = Offset(w * 0.66f, floorY - h * 0.30f),
                        size = Size(w * 0.20f, h * 0.30f)
                    )
                    // Body inclined from feet to bench
                    drawLimb(Offset(w * 0.20f, floorY), Offset(w * 0.66f, h * 0.42f), primary, 9f)
                    // Arms to bench
                    drawLimb(Offset(w * 0.66f, h * 0.42f), Offset(w * 0.72f, floorY - h * 0.30f), secondary, 8f)
                    drawHead(Offset(w * 0.73f, h * 0.31f), h * 0.07f, primary)
                }

                ExerciseDiagramType.WALL_PUSH_UP -> {
                    // Wall on right
                    drawLine(secondary, Offset(w * 0.78f, h * 0.14f), Offset(w * 0.78f, floorY), 6f)
                    drawLimb(Offset(w * 0.46f, floorY), Offset(w * 0.56f, h * 0.40f), primary, 9f)
                    drawLimb(Offset(w * 0.56f, h * 0.40f), Offset(w * 0.78f, h * 0.43f), secondary, 8f)
                    drawHead(Offset(w * 0.58f, h * 0.28f), h * 0.07f, primary)
                }

                ExerciseDiagramType.SQUAT -> {
                    // Feet, shins, thighs, torso
                    drawLimb(Offset(w * 0.48f, floorY), Offset(w * 0.56f, h * 0.62f), primary, 9f)
                    drawLimb(Offset(w * 0.56f, h * 0.62f), Offset(w * 0.38f, h * 0.58f), primary, 9f)
                    drawLimb(Offset(w * 0.38f, h * 0.58f), Offset(w * 0.50f, h * 0.32f), secondary, 10f)
                    drawLimb(Offset(w * 0.50f, h * 0.35f), Offset(w * 0.68f, h * 0.38f), primary, 7f)
                    drawHead(Offset(w * 0.52f, h * 0.22f), h * 0.07f, primary)
                }

                ExerciseDiagramType.GLUTE_BRIDGE -> {
                    // Feet on floor, knees up, torso flat-to-bridge
                    drawLimb(Offset(w * 0.22f, floorY), Offset(w * 0.45f, h * 0.54f), primary, 10f) // back/hips
                    drawLimb(Offset(w * 0.45f, h * 0.54f), Offset(w * 0.66f, h * 0.54f), secondary, 10f) // thighs
                    drawLimb(Offset(w * 0.66f, h * 0.54f), Offset(w * 0.72f, floorY), primary, 9f) // shins
                    drawHead(Offset(w * 0.16f, floorY - h * 0.07f), h * 0.065f, primary)
                }

                ExerciseDiagramType.BIRD_DOG -> {
                    // Extended arm left, supporting arm, torso, extended leg right
                    drawLimb(Offset(w * 0.36f, h * 0.52f), Offset(w * 0.62f, h * 0.52f), primary, 10f)
                    drawLimb(Offset(w * 0.36f, h * 0.52f), Offset(w * 0.16f, h * 0.50f), secondary, 7f) // extended arm
                    drawLimb(Offset(w * 0.62f, h * 0.52f), Offset(w * 0.84f, h * 0.50f), secondary, 8f) // extended leg
                    drawLimb(Offset(w * 0.40f, h * 0.52f), Offset(w * 0.40f, floorY), primary, 7f) // support arm
                    drawLimb(Offset(w * 0.60f, h * 0.52f), Offset(w * 0.60f, floorY), primary, 8f) // support knee
                    drawHead(Offset(w * 0.30f, h * 0.42f), h * 0.06f, primary)
                }

                ExerciseDiagramType.CALF_RAISE -> {
                    // Standing tall on balls of feet with upward arrows
                    drawLimb(Offset(w * 0.50f, floorY - 10f), Offset(w * 0.50f, h * 0.54f), primary, 9f)
                    drawLimb(Offset(w * 0.50f, h * 0.54f), Offset(w * 0.50f, h * 0.28f), secondary, 10f)
                    drawHead(Offset(w * 0.50f, h * 0.18f), h * 0.065f, primary)
                    drawArrowUp(Offset(w * 0.68f, h * 0.65f), h * 0.18f, secondary)
                }

                ExerciseDiagramType.REVERSE_LUNGE -> {
                    drawLimb(Offset(w * 0.62f, floorY), Offset(w * 0.62f, h * 0.60f), primary, 9f) // front shin
                    drawLimb(Offset(w * 0.62f, h * 0.60f), Offset(w * 0.46f, h * 0.58f), primary, 9f) // front thigh
                    drawLimb(Offset(w * 0.46f, h * 0.58f), Offset(w * 0.32f, h * 0.74f), secondary, 8f) // back thigh
                    drawLimb(Offset(w * 0.32f, h * 0.74f), Offset(w * 0.22f, floorY), secondary, 8f) // back shin
                    drawLimb(Offset(w * 0.46f, h * 0.58f), Offset(w * 0.48f, h * 0.30f), primary, 10f) // torso
                    drawHead(Offset(w * 0.49f, h * 0.20f), h * 0.065f, primary)
                }

                ExerciseDiagramType.DUMBBELL_CURL -> {
                    drawLimb(Offset(w * 0.48f, floorY), Offset(w * 0.48f, h * 0.54f), primary, 9f)
                    drawLimb(Offset(w * 0.48f, h * 0.54f), Offset(w * 0.48f, h * 0.28f), primary, 10f)
                    drawLimb(Offset(w * 0.48f, h * 0.31f), Offset(w * 0.50f, h * 0.48f), secondary, 7f)
                    drawLimb(Offset(w * 0.50f, h * 0.48f), Offset(w * 0.63f, h * 0.36f), secondary, 7f)
                    drawCircle(secondary, radius = 10f, center = Offset(w * 0.65f, h * 0.35f))
                    drawHead(Offset(w * 0.48f, h * 0.18f), h * 0.065f, primary)
                }

                ExerciseDiagramType.FOREARM_PLANK -> {
                    // Straight horizontal body from toes on left to forearms on right
                    drawLimb(Offset(w * 0.20f, floorY), Offset(w * 0.70f, h * 0.58f), primary, 10f)
                    drawLimb(Offset(w * 0.70f, h * 0.58f), Offset(w * 0.70f, floorY - 6f), secondary, 8f)
                    drawLimb(Offset(w * 0.70f, floorY - 6f), Offset(w * 0.80f, floorY - 6f), secondary, 8f)
                    drawHead(Offset(w * 0.78f, h * 0.50f), h * 0.065f, primary)
                }

                ExerciseDiagramType.WALL_ANGEL -> {
                    drawLine(guide, Offset(w * 0.32f, h * 0.15f), Offset(w * 0.32f, floorY), 4f)
                    drawLimb(Offset(w * 0.50f, floorY), Offset(w * 0.50f, h * 0.30f), primary, 10f)
                    // Goalpost arms
                    drawLimb(Offset(w * 0.35f, h * 0.34f), Offset(w * 0.65f, h * 0.34f), secondary, 7f)
                    drawLimb(Offset(w * 0.35f, h * 0.34f), Offset(w * 0.35f, h * 0.19f), secondary, 7f)
                    drawLimb(Offset(w * 0.65f, h * 0.34f), Offset(w * 0.65f, h * 0.19f), secondary, 7f)
                    drawHead(Offset(w * 0.50f, h * 0.20f), h * 0.065f, primary)
                }

                ExerciseDiagramType.CHIN_TUCK -> {
                    drawLimb(Offset(w * 0.46f, floorY), Offset(w * 0.46f, h * 0.36f), primary, 11f)
                    drawHead(Offset(w * 0.46f, h * 0.24f), h * 0.085f, primary)
                    // Gentle horizontal glide-back arrow
                    drawLine(secondary, Offset(w * 0.68f, h * 0.24f), Offset(w * 0.56f, h * 0.24f), 6f, StrokeCap.Round)
                    drawArrowLeft(Offset(w * 0.56f, h * 0.24f), secondary)
                }

                ExerciseDiagramType.SHOULDER_SQUEEZE -> {
                    drawLimb(Offset(w * 0.50f, floorY), Offset(w * 0.50f, h * 0.30f), primary, 11f)
                    drawHead(Offset(w * 0.50f, h * 0.19f), h * 0.07f, primary)
                    // Inward arrows toward mid-back
                    drawLine(secondary, Offset(w * 0.30f, h * 0.38f), Offset(w * 0.43f, h * 0.38f), 6f, StrokeCap.Round)
                    drawLine(secondary, Offset(w * 0.70f, h * 0.38f), Offset(w * 0.57f, h * 0.38f), 6f, StrokeCap.Round)
                }

                ExerciseDiagramType.CAT_COW -> {
                    // Arched spine curve + limbs on mat
                    val path = Path().apply {
                        moveTo(w * 0.32f, h * 0.52f)
                        quadraticTo(w * 0.50f, h * 0.34f, w * 0.68f, h * 0.52f)
                    }
                    drawPath(path, color = secondary, style = Stroke(width = 10f, cap = StrokeCap.Round))
                    drawLimb(Offset(w * 0.32f, h * 0.52f), Offset(w * 0.32f, floorY), primary, 8f)
                    drawLimb(Offset(w * 0.68f, h * 0.52f), Offset(w * 0.68f, floorY), primary, 8f)
                    drawHead(Offset(w * 0.24f, h * 0.52f), h * 0.06f, primary)
                }

                ExerciseDiagramType.WALKING -> {
                    drawLimb(Offset(w * 0.46f, h * 0.52f), Offset(w * 0.34f, floorY), primary, 9f)
                    drawLimb(Offset(w * 0.46f, h * 0.52f), Offset(w * 0.62f, floorY), secondary, 9f)
                    drawLimb(Offset(w * 0.46f, h * 0.52f), Offset(w * 0.50f, h * 0.28f), primary, 10f)
                    drawLimb(Offset(w * 0.50f, h * 0.32f), Offset(w * 0.64f, h * 0.44f), secondary, 7f)
                    drawHead(Offset(w * 0.52f, h * 0.18f), h * 0.065f, primary)
                }

                ExerciseDiagramType.STEP_UP -> {
                    drawRect(
                        color = secondary.copy(alpha = 0.28f),
                        topLeft = Offset(w * 0.52f, floorY - h * 0.18f),
                        size = Size(w * 0.28f, h * 0.18f)
                    )
                    drawLimb(Offset(w * 0.36f, floorY), Offset(w * 0.46f, h * 0.52f), primary, 9f)
                    drawLimb(Offset(w * 0.46f, h * 0.52f), Offset(w * 0.62f, floorY - h * 0.18f), secondary, 9f)
                    drawLimb(Offset(w * 0.46f, h * 0.52f), Offset(w * 0.48f, h * 0.26f), primary, 10f)
                    drawHead(Offset(w * 0.50f, h * 0.16f), h * 0.065f, primary)
                }

                ExerciseDiagramType.SHADOWBOXING -> {
                    drawLimb(Offset(w * 0.38f, floorY), Offset(w * 0.46f, h * 0.54f), primary, 9f)
                    drawLimb(Offset(w * 0.58f, floorY), Offset(w * 0.46f, h * 0.54f), primary, 9f)
                    drawLimb(Offset(w * 0.46f, h * 0.54f), Offset(w * 0.48f, h * 0.28f), primary, 10f)
                    drawLimb(Offset(w * 0.48f, h * 0.32f), Offset(w * 0.74f, h * 0.30f), secondary, 8f)
                    drawCircle(secondary, radius = 9f, center = Offset(w * 0.76f, h * 0.30f))
                    drawHead(Offset(w * 0.48f, h * 0.18f), h * 0.065f, primary)
                }

                ExerciseDiagramType.WARMUP_MOBILITY, ExerciseDiagramType.COOLDOWN_STRETCH -> {
                    drawLimb(Offset(w * 0.50f, floorY), Offset(w * 0.50f, h * 0.30f), primary, 10f)
                    // Sweeping arc overhead
                    drawArc(
                        color = secondary,
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(w * 0.28f, h * 0.10f),
                        size = Size(w * 0.44f, h * 0.38f),
                        style = Stroke(width = 7f, cap = StrokeCap.Round)
                    )
                    drawHead(Offset(w * 0.50f, h * 0.20f), h * 0.065f, primary)
                }
            }
        }
    }
}

private fun DrawScope.drawLimb(start: Offset, end: Offset, color: Color, stroke: Float) {
    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = stroke,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawHead(center: Offset, radius: Float, color: Color) {
    drawCircle(color = color, radius = radius, center = center)
}

private fun DrawScope.drawArrowUp(base: Offset, height: Float, color: Color) {
    val tip = Offset(base.x, base.y - height)
    drawLine(color, base, tip, 5f, StrokeCap.Round)
    drawLine(color, tip, Offset(tip.x - 10f, tip.y + 12f), 5f, StrokeCap.Round)
    drawLine(color, tip, Offset(tip.x + 10f, tip.y + 12f), 5f, StrokeCap.Round)
}

private fun DrawScope.drawArrowLeft(tip: Offset, color: Color) {
    drawLine(color, tip, Offset(tip.x + 12f, tip.y - 9f), 5f, StrokeCap.Round)
    drawLine(color, tip, Offset(tip.x + 12f, tip.y + 9f), 5f, StrokeCap.Round)
}
