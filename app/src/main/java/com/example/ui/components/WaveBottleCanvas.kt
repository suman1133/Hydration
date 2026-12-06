package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalHydrationColors
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun WaveBottleCanvas(
    progressFraction: Float,
    progressPercent: Int,
    isGoalReached: Boolean,
    modifier: Modifier = Modifier
) {
    val hydrationColors = LocalHydrationColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface

    val animatedFill by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = 0.74f,
            stiffness = Spring.StiffnessLow
        ),
        label = "bottle_fill_level"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "bottle_wave_motion")
    val phase1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase_1"
    )
    val phase2 by infiniteTransition.animateFloat(
        initialValue = (2f * PI).toFloat(),
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase_2"
    )

    val bottleDescription = stringResource(R.string.bottle_cd, progressPercent)

    Box(
        modifier = modifier.semantics {
            contentDescription = bottleDescription
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val strokePx = 2.6.dp.toPx()

            // Carafe / bottle proportions derived dynamically from DrawScope size
            val bottleWidth = w * 0.74f
            val left = (w - bottleWidth) / 2f
            val right = left + bottleWidth
            val capHeight = h * 0.06f
            val capWidth = bottleWidth * 0.44f
            val capLeft = (w - capWidth) / 2f
            val neckWidth = bottleWidth * 0.38f
            val neckLeft = (w - neckWidth) / 2f
            val neckRight = neckLeft + neckWidth

            val topY = h * 0.08f
            val neckBottomY = h * 0.19f
            val shoulderBottomY = h * 0.30f
            val bottomY = h * 0.96f
            val bodyCornerRadius = bottleWidth * 0.22f

            fun buildBottlePath(inset: Float): Path {
                val bLeft = left + inset
                val bRight = right - inset
                val bBottom = bottomY - inset
                val nLeft = neckLeft + inset * 0.6f
                val nRight = neckRight - inset * 0.6f
                val bTop = topY + inset * 0.6f
                val corner = (bodyCornerRadius - inset).coerceAtLeast(6f)

                return Path().apply {
                    moveTo(nLeft, bTop)
                    lineTo(nRight, bTop)
                    lineTo(nRight, neckBottomY)
                    cubicTo(
                        nRight, shoulderBottomY - (shoulderBottomY - neckBottomY) * 0.35f,
                        bRight, neckBottomY + (shoulderBottomY - neckBottomY) * 0.35f,
                        bRight, shoulderBottomY
                    )
                    lineTo(bRight, bBottom - corner)
                    quadraticTo(bRight, bBottom, bRight - corner, bBottom)
                    lineTo(bLeft + corner, bBottom)
                    quadraticTo(bLeft, bBottom, bLeft, bBottom - corner)
                    lineTo(bLeft, shoulderBottomY)
                    cubicTo(
                        bLeft, neckBottomY + (shoulderBottomY - neckBottomY) * 0.35f,
                        nLeft, shoulderBottomY - (shoulderBottomY - neckBottomY) * 0.35f,
                        nLeft, neckBottomY
                    )
                    close()
                }
            }

            val outerPath = buildBottlePath(0f)
            val innerPath = buildBottlePath(strokePx * 1.4f)

            // Bottle interior tint
            drawPath(
                path = outerPath,
                color = hydrationColors.bottleGlassTint
            )

            // Liquid clipped inside inner bottle silhouette
            clipPath(innerPath) {
                val fillSpan = bottomY - topY
                val waterY = bottomY - (fillSpan * animatedFill)

                if (animatedFill > 0.005f) {
                    val ampScale = when {
                        animatedFill < 0.06f -> animatedFill / 0.06f
                        animatedFill > 0.94f -> (1f - animatedFill) / 0.06f
                        else -> 1f
                    }.coerceIn(0.15f, 1f)

                    val backAmp = h * 0.022f * ampScale
                    val frontAmp = h * 0.028f * ampScale

                    val backWavePath = Path().apply {
                        moveTo(left - 10f, bottomY + 10f)
                        lineTo(left - 10f, waterY)
                        val step = 6f
                        var x = left - 10f
                        while (x <= right + 10f) {
                            val normalizedX = (x - left) / bottleWidth
                            val y = waterY + sin(normalizedX * 2f * PI.toFloat() + phase2) * backAmp
                            lineTo(x, y)
                            x += step
                        }
                        lineTo(right + 10f, bottomY + 10f)
                        close()
                    }

                    drawPath(
                        path = backWavePath,
                        color = hydrationColors.waterWaveBack.copy(alpha = 0.65f)
                    )

                    val frontWavePath = Path().apply {
                        moveTo(left - 10f, bottomY + 10f)
                        lineTo(left - 10f, waterY)
                        val step = 6f
                        var x = left - 10f
                        while (x <= right + 10f) {
                            val normalizedX = (x - left) / bottleWidth
                            val y = waterY + sin(normalizedX * 2.2f * PI.toFloat() + phase1) * frontAmp
                            lineTo(x, y)
                            x += step
                        }
                        lineTo(right + 10f, bottomY + 10f)
                        close()
                    }

                    val frontBrush = Brush.verticalGradient(
                        colors = if (isGoalReached) {
                            listOf(
                                hydrationColors.waterWaveFront,
                                hydrationColors.goalMetAccent
                            )
                        } else {
                            listOf(
                                hydrationColors.waterWaveFront,
                                primaryColor
                            )
                        },
                        startY = waterY,
                        endY = bottomY
                    )

                    drawPath(
                        path = frontWavePath,
                        brush = frontBrush
                    )
                }

                // Subtle graduation lines along right side of glass
                listOf(0.25f, 0.50f, 0.75f).forEach { mark ->
                    val markY = bottomY - (bottomY - shoulderBottomY) * mark
                    drawLine(
                        color = hydrationColors.bottleStroke.copy(alpha = 0.45f),
                        start = Offset(right - bottleWidth * 0.19f, markY),
                        end = Offset(right - strokePx * 2f, markY),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Soft vertical specular reflection on left wall
                drawLine(
                    color = surfaceColor.copy(alpha = 0.45f),
                    start = Offset(left + bottleWidth * 0.14f, shoulderBottomY + h * 0.04f),
                    end = Offset(left + bottleWidth * 0.14f, bottomY - h * 0.10f),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Bottle outline
            drawPath(
                path = outerPath,
                color = hydrationColors.bottleStroke,
                style = Stroke(width = strokePx)
            )

            // Minimalist mineral cork/cap
            val capRect = RoundRect(
                rect = Rect(
                    offset = Offset(capLeft, topY - capHeight * 0.78f),
                    size = Size(capWidth, capHeight)
                ),
                cornerRadius = CornerRadius(capHeight * 0.45f, capHeight * 0.45f)
            )
            val capPath = Path().apply { addRoundRect(capRect) }
            drawPath(
                path = capPath,
                color = hydrationColors.bottleStroke.copy(alpha = 0.25f)
            )
            drawPath(
                path = capPath,
                color = hydrationColors.bottleStroke,
                style = Stroke(width = strokePx * 0.9f)
            )
        }

        // Crisp readable percentage pill centered inside the vessel body
        Surface(
            modifier = Modifier.padding(top = 28.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            tonalElevation = 2.dp
        ) {
            Text(
                text = "$progressPercent%",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (isGoalReached) {
                    hydrationColors.goalMetAccent
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}
