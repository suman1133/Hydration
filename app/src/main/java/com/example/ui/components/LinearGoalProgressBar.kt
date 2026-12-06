package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalHydrationColors

@Composable
fun LinearGoalProgressBar(
    progressFraction: Float,
    isGoalReached: Boolean,
    modifier: Modifier = Modifier,
    barHeight: Dp = 18.dp,
    showMilestones: Boolean = true
) {
    val hydrationColors = LocalHydrationColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface

    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessLow
        ),
        label = "linear_goal_progress"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
        ) {
            val corner = size.height / 2f

            // Track
            drawRoundRect(
                color = hydrationColors.waterTrack,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(corner, corner)
            )

            // Animated fill
            val fillWidth = (size.width * animatedProgress).coerceAtLeast(
                if (animatedProgress > 0.005f) size.height else 0f
            ).coerceAtMost(size.width)

            if (fillWidth > 0f) {
                val fillBrush = Brush.horizontalGradient(
                    colors = if (isGoalReached) {
                        listOf(hydrationColors.waterWaveFront, hydrationColors.goalMetAccent)
                    } else {
                        listOf(hydrationColors.waterWaveBack, hydrationColors.waterWaveFront, primaryColor)
                    }
                )
                drawRoundRect(
                    brush = fillBrush,
                    topLeft = Offset.Zero,
                    size = Size(fillWidth, size.height),
                    cornerRadius = CornerRadius(corner, corner)
                )
            }

            // Milestone tick notches at 25%, 50%, 75%
            if (showMilestones) {
                listOf(0.25f, 0.50f, 0.75f).forEach { fraction ->
                    val x = size.width * fraction
                    val passed = animatedProgress >= fraction
                    drawLine(
                        color = if (passed) {
                            surfaceColor.copy(alpha = 0.55f)
                        } else {
                            hydrationColors.bottleStroke.copy(alpha = 0.35f)
                        },
                        start = Offset(x, size.height * 0.22f),
                        end = Offset(x, size.height * 0.78f),
                        strokeWidth = 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        if (showMilestones) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(
                    0f to "0%",
                    0.25f to "25%",
                    0.50f to "50%",
                    0.75f to "75%",
                    1.0f to "100%"
                ).forEach { (threshold, label) ->
                    val reached = progressFraction >= threshold && (threshold > 0f || progressFraction > 0f)
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (reached) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (reached) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun MiniIntakeProgressBar(
    fractionOfGoal: Float,
    modifier: Modifier = Modifier
) {
    val hydrationColors = LocalHydrationColors.current
    val animated by animateFloatAsState(
        targetValue = fractionOfGoal.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mini_intake_bar"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
    ) {
        val corner = size.height / 2f
        drawRoundRect(
            color = hydrationColors.waterTrack,
            size = size,
            cornerRadius = CornerRadius(corner, corner)
        )
        val fillWidth = (size.width * animated).coerceAtLeast(if (animated > 0f) size.height else 0f)
        if (fillWidth > 0f) {
            drawRoundRect(
                color = hydrationColors.waterWaveFront,
                size = Size(fillWidth.coerceAtMost(size.width), size.height),
                cornerRadius = CornerRadius(corner, corner)
            )
        }
    }
}
