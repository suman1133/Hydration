package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.WaterIntakeEntry
import com.example.data.model.DefaultPresets
import com.example.data.model.DrinkPreset
import com.example.data.model.DrinkType
import com.example.data.model.VolumeUnit
import com.example.ui.HydrationUiState
import com.example.ui.components.CustomAmountSheet
import com.example.ui.components.IntakeEntryCard
import com.example.ui.components.LinearGoalProgressBar
import com.example.ui.components.WaveBottleCanvas
import com.example.ui.theme.LocalHydrationColors
import com.example.util.DateUtils

@Composable
fun TodayScreen(
    uiState: HydrationUiState,
    onAddIntake: (amountMl: Int, drinkType: DrinkType) -> Unit,
    onDeleteEntry: (WaterIntakeEntry) -> Unit,
    onToggleUnit: (VolumeUnit) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCustomSheet by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        MaterialTheme.colorScheme.background
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Greeting & Unit/Streak Bar
            item {
                TodayHeader(
                    epochDay = uiState.todayEpochDay,
                    currentStreak = uiState.currentStreak,
                    volumeUnit = uiState.volumeUnit,
                    onToggleUnit = onToggleUnit
                )
            }

            // Hero Hydration Vessel & Linear Progress Bar
            item {
                HeroHydrationCard(uiState = uiState)
            }

            // Quick-Add Presets & Custom Trigger
            item {
                QuickAddSection(
                    volumeUnit = uiState.volumeUnit,
                    onPresetClick = { preset ->
                        onAddIntake(preset.amountMl, preset.drinkType)
                    },
                    onCustomClick = { showCustomSheet = true }
                )
            }

            // Today's Log Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.today_log_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (uiState.todayEntries.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = stringResource(R.string.entries_count_format, uiState.todayEntries.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (uiState.todayEntries.isEmpty()) {
                item {
                    EmptyTodayLogCard()
                }
            } else {
                items(
                    items = uiState.todayEntries,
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

    if (showCustomSheet) {
        CustomAmountSheet(
            volumeUnit = uiState.volumeUnit,
            onDismiss = { showCustomSheet = false },
            onConfirm = { amountMl, drinkType ->
                onAddIntake(amountMl, drinkType)
                showCustomSheet = false
            }
        )
    }
}

@Composable
private fun TodayHeader(
    epochDay: Long,
    currentStreak: Int,
    volumeUnit: VolumeUnit,
    onToggleUnit: (VolumeUnit) -> Unit
) {
    val hydrationColors = LocalHydrationColors.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = DateUtils.formatFullDate(epochDay),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.today_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentStreak > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = hydrationColors.streakBadge,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.streak_days_format, currentStreak),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        val next = if (volumeUnit == VolumeUnit.ML) VolumeUnit.FL_OZ else VolumeUnit.ML
                        onToggleUnit(next)
                    }
                    .testTag("quick_unit_toggle")
            ) {
                Text(
                    text = volumeUnit.shortLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroHydrationCard(uiState: HydrationUiState) {
    val hydrationColors = LocalHydrationColors.current
    val unit = uiState.volumeUnit

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_hydration_card"),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WaveBottleCanvas(
                    progressFraction = uiState.progressFraction,
                    progressPercent = uiState.progressPercent,
                    isGoalReached = uiState.isGoalReached,
                    modifier = Modifier
                        .width(126.dp)
                        .height(176.dp)
                        .testTag("wave_bottle_canvas")
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = VolumeUnit.formatWithUnit(uiState.todayTotalMl, unit),
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = stringResource(
                            R.string.of_goal_format,
                            VolumeUnit.formatWithUnit(uiState.dailyGoalMl, unit)
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    AnimatedVisibility(
                        visible = uiState.isGoalReached,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = hydrationColors.goalMetAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.goal_reached_badge),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    if (!uiState.isGoalReached) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.remaining_to_goal_format,
                                    VolumeUnit.formatWithUnit(uiState.remainingMl, unit)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    } else if (uiState.todayTotalMl > uiState.dailyGoalMl) {
                        val extraMl = uiState.todayTotalMl - uiState.dailyGoalMl
                        Text(
                            text = stringResource(
                                R.string.over_goal_format,
                                VolumeUnit.formatWithUnit(extraMl, unit)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            // Linear Progress Bar with 25% / 50% / 75% / 100% milestone markers
            LinearGoalProgressBar(
                progressFraction = uiState.progressFraction,
                isGoalReached = uiState.isGoalReached,
                modifier = Modifier.testTag("daily_linear_progress_bar")
            )
        }
    }
}

@Composable
private fun QuickAddSection(
    volumeUnit: VolumeUnit,
    onPresetClick: (DrinkPreset) -> Unit,
    onCustomClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.quick_add_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            FilledTonalButton(
                onClick = onCustomClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("custom_add_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.custom_add_label))
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val presets = DefaultPresets.items
            if (maxWidth >= 520.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    presets.forEach { preset ->
                        QuickAddPresetCard(
                            preset = preset,
                            volumeUnit = volumeUnit,
                            onClick = { onPresetClick(preset) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickAddPresetCard(
                            preset = presets[0],
                            volumeUnit = volumeUnit,
                            onClick = { onPresetClick(presets[0]) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickAddPresetCard(
                            preset = presets[1],
                            volumeUnit = volumeUnit,
                            onClick = { onPresetClick(presets[1]) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickAddPresetCard(
                            preset = presets[2],
                            volumeUnit = volumeUnit,
                            onClick = { onPresetClick(presets[2]) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickAddPresetCard(
                            preset = presets[3],
                            volumeUnit = volumeUnit,
                            onClick = { onPresetClick(presets[3]) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAddPresetCard(
    preset: DrinkPreset,
    volumeUnit: VolumeUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("quick_add_${preset.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalDrink,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(8.dp)
                )
            }

            Column {
                Text(
                    text = "+${VolumeUnit.formatWithUnit(preset.amountMl, volumeUnit)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyTodayLogCard() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_today_log_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.size(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WaterDrop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Text(
                text = stringResource(R.string.today_log_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.today_log_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
