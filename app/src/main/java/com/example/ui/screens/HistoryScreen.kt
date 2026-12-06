package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.WaterIntakeEntry
import com.example.data.model.DayBarData
import com.example.data.model.VolumeUnit
import com.example.ui.HydrationUiState
import com.example.ui.components.IntakeEntryCard
import com.example.ui.components.LinearGoalProgressBar
import com.example.ui.theme.LocalHydrationColors
import com.example.util.DateUtils

@Composable
fun HistoryScreen(
    uiState: HydrationUiState,
    onSelectDay: (Long) -> Unit,
    onDeleteEntry: (WaterIntakeEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedBar = uiState.weeklyBars.firstOrNull { it.epochDay == uiState.selectedHistoryDay }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = stringResource(R.string.history_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.history_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Streak & Weekly Summary Cards (2x2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = stringResource(R.string.current_streak_label),
                            value = stringResource(R.string.days_unit_format, uiState.currentStreak),
                            icon = Icons.Rounded.LocalFireDepartment,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("current_streak_card")
                        )
                        StatTile(
                            label = stringResource(R.string.best_streak_label),
                            value = stringResource(R.string.days_unit_format, uiState.bestStreak),
                            icon = Icons.Rounded.EmojiEvents,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("best_streak_card")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = stringResource(R.string.weekly_avg_label),
                            value = VolumeUnit.formatWithUnit(uiState.weeklyAverageMl, uiState.volumeUnit),
                            icon = Icons.Rounded.WaterDrop,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = stringResource(R.string.goals_met_label),
                            value = stringResource(R.string.goals_met_format, uiState.weeklyGoalDaysMet),
                            icon = Icons.Rounded.CheckCircle,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 7-Day Interactive Bar Chart Card
            item {
                WeeklyBarChartCard(
                    bars = uiState.weeklyBars,
                    selectedDay = uiState.selectedHistoryDay,
                    dailyGoalMl = uiState.dailyGoalMl,
                    volumeUnit = uiState.volumeUnit,
                    onSelectDay = onSelectDay
                )
            }

            // Selected Day Breakdown Card & Entries
            item {
                val dayTotalMl = selectedBar?.totalMl ?: uiState.selectedDayEntries.sumOf { it.amountMl }
                val dayRatio = if (uiState.dailyGoalMl <= 0) 0f else {
                    (dayTotalMl.toFloat() / uiState.dailyGoalMl.toFloat()).coerceIn(0f, 1f)
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.selected_day_entries_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = DateUtils.formatFullDate(uiState.selectedHistoryDay),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = VolumeUnit.formatWithUnit(dayTotalMl, uiState.volumeUnit),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        LinearGoalProgressBar(
                            progressFraction = dayRatio,
                            isGoalReached = dayTotalMl >= uiState.dailyGoalMl,
                            barHeight = 12.dp,
                            showMilestones = false
                        )
                    }
                }
            }

            if (uiState.selectedDayEntries.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = stringResource(R.string.selected_day_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        )
                    }
                }
            } else {
                items(
                    items = uiState.selectedDayEntries,
                    key = { it.id }
                ) { entry ->
                    IntakeEntryCard(
                        entry = entry,
                        dailyGoalMl = uiState.dailyGoalMl,
                        volumeUnit = uiState.volumeUnit,
                        onDelete = { onDeleteEntry(entry) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun WeeklyBarChartCard(
    bars: List<DayBarData>,
    selectedDay: Long,
    dailyGoalMl: Int,
    volumeUnit: VolumeUnit,
    onSelectDay: (Long) -> Unit
) {
    val hydrationColors = LocalHydrationColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline

    val maxScaleMl = maxOf(
        dailyGoalMl,
        bars.maxOfOrNull { it.totalMl } ?: 0,
        1000
    ) * 1.12f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weekly_chart_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.weekly_chart_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${stringResource(R.string.goal_line_label)}: ${VolumeUnit.formatWithUnit(dailyGoalMl, volumeUnit)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            // Custom Canvas 7-day bar chart
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .pointerInput(bars) {
                        detectTapGestures { offset ->
                            if (bars.isNotEmpty() && size.width > 0) {
                                val slotWidth = size.width.toFloat() / bars.size.toFloat()
                                val index = (offset.x / slotWidth).toInt().coerceIn(0, bars.lastIndex)
                                onSelectDay(bars[index].epochDay)
                            }
                        }
                    }
            ) {
                val barCount = bars.size.coerceAtLeast(1)
                val slotWidth = size.width / barCount.toFloat()
                val barWidth = (slotWidth * 0.46f).coerceAtMost(36.dp.toPx())
                val chartHeight = size.height

                // Dashed goal threshold line
                val goalRatio = (dailyGoalMl.toFloat() / maxScaleMl).coerceIn(0f, 1f)
                val goalY = chartHeight - (chartHeight * goalRatio)
                drawLine(
                    color = outlineColor.copy(alpha = 0.85f),
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )

                bars.forEachIndexed { index, bar ->
                    val centerX = slotWidth * index + slotWidth / 2f
                    val barLeft = centerX - barWidth / 2f
                    val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

                    // Background track column
                    drawRoundRect(
                        color = hydrationColors.waterTrack.copy(
                            alpha = if (bar.epochDay == selectedDay) 0.95f else 0.5f
                        ),
                        topLeft = Offset(barLeft, 0f),
                        size = Size(barWidth, chartHeight),
                        cornerRadius = corner
                    )

                    val fillRatio = (bar.totalMl.toFloat() / maxScaleMl).coerceIn(0f, 1f)
                    if (fillRatio > 0.01f) {
                        val fillHeight = (chartHeight * fillRatio).coerceAtLeast(barWidth * 0.7f)
                        val fillTop = chartHeight - fillHeight
                        val brush = if (bar.goalMet) {
                            Brush.verticalGradient(
                                colors = listOf(hydrationColors.waterWaveFront, hydrationColors.goalMetAccent),
                                startY = fillTop,
                                endY = chartHeight
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(hydrationColors.waterWaveBack, primaryColor),
                                startY = fillTop,
                                endY = chartHeight
                            )
                        }

                        drawRoundRect(
                            brush = brush,
                            topLeft = Offset(barLeft, fillTop),
                            size = Size(barWidth, fillHeight),
                            cornerRadius = corner
                        )
                    }
                }
            }

            // Interactive day pills under each bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                bars.forEach { bar ->
                    val isSelected = bar.epochDay == selectedDay
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectDay(bar.epochDay) }
                            .testTag("history_day_${bar.epochDay}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = bar.weekdayLabel.take(3),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected || bar.isToday) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = bar.dayNumberLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
