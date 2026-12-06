package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DrinkType
import com.example.data.model.VolumeUnit
import com.example.data.remote.SharedIntakeLog
import com.example.data.remote.UserHydrationProfile
import com.example.ui.HydrationUiState
import com.example.ui.PartnerUiState
import com.example.ui.components.LinearGoalProgressBar
import com.example.ui.components.MiniIntakeProgressBar
import com.example.ui.components.WaveBottleCanvas
import com.example.ui.components.drinkTypeIcon
import com.example.ui.theme.LocalHydrationColors
import com.example.util.DateUtils
import kotlin.math.roundToInt

@Composable
fun PartnerScreen(
    hydrationState: HydrationUiState,
    partnerState: PartnerUiState,
    onPairWithCode: (String) -> Unit,
    onUnpair: () -> Unit,
    onCopyFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var showUnpairDialog by remember { mutableStateOf(false) }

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
                        text = stringResource(R.string.partner_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.partner_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (partnerState.errorMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = partnerState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (!partnerState.isPaired) {
                // Unpaired: Invite code + Enter partner code
                item {
                    OwnInviteCodeCard(
                        pairCode = partnerState.ownProfile?.pairCode,
                        onCopy = { code ->
                            clipboardManager.setText(AnnotatedString(code))
                            onCopyFeedback()
                        },
                        onShare = { code ->
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    context.getString(R.string.partner_share_message_format, code)
                                )
                            }
                            context.startActivity(Intent.createChooser(sendIntent, null))
                        }
                    )
                }

                item {
                    PairWithCodeCard(
                        isPending = partnerState.isActionPending,
                        onConnect = onPairWithCode
                    )
                }
            } else {
                val partner = partnerState.partnerProfile
                val partnerName = partner?.displayName?.ifBlank { "Partner" } ?: "Partner"
                val partnerGoalMl = (partner?.dailyGoalMl ?: 2250L).toInt().coerceAtLeast(1000)
                val partnerTotalMl = if (partner?.todayEpochDay == hydrationState.todayEpochDay) {
                    partner.todayTotalMl.toInt().coerceAtLeast(0)
                } else {
                    0
                }
                val partnerProgress = (partnerTotalMl.toFloat() / partnerGoalMl.toFloat()).coerceIn(0f, 1f)
                val partnerPercent = ((partnerTotalMl.toFloat() / partnerGoalMl.toFloat()) * 100f).roundToInt()

                item {
                    PartnerHeroHydrationCard(
                        partner = partner,
                        partnerName = partnerName,
                        partnerTotalMl = partnerTotalMl,
                        partnerGoalMl = partnerGoalMl,
                        partnerProgress = partnerProgress,
                        partnerPercent = partnerPercent,
                        todayEpochDay = hydrationState.todayEpochDay,
                        volumeUnit = hydrationState.volumeUnit,
                        isActionPending = partnerState.isActionPending,
                        onRequestUnpair = { showUnpairDialog = true }
                    )
                }

                item {
                    TodayTogetherComparisonCard(
                        youTotalMl = hydrationState.todayTotalMl,
                        youGoalMl = hydrationState.dailyGoalMl,
                        partnerName = partnerName,
                        partnerTotalMl = partnerTotalMl,
                        partnerGoalMl = partnerGoalMl,
                        volumeUnit = hydrationState.volumeUnit
                    )
                }

                item {
                    Text(
                        text = stringResource(R.string.partner_drinks_today_title, partnerName),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (partnerState.partnerTodayLogs.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WaterDrop,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = stringResource(R.string.partner_drinks_empty_format, partnerName),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = partnerState.partnerTodayLogs,
                        key = { it.id }
                    ) { log ->
                        SharedDrinkRow(
                            log = log,
                            partnerGoalMl = partnerGoalMl,
                            volumeUnit = hydrationState.volumeUnit
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showUnpairDialog) {
        val partnerName = partnerState.partnerProfile?.displayName?.ifBlank { "Partner" } ?: "Partner"
        AlertDialog(
            onDismissRequest = { showUnpairDialog = false },
            title = { Text(stringResource(R.string.partner_unpair_confirm_title, partnerName)) },
            text = { Text(stringResource(R.string.partner_unpair_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnpairDialog = false
                        onUnpair()
                    },
                    modifier = Modifier.testTag("confirm_unpair_button")
                ) {
                    Text(stringResource(R.string.partner_unpair_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnpairDialog = false }) {
                    Text(stringResource(R.string.cancel_button))
                }
            }
        )
    }
}

@Composable
private fun OwnInviteCodeCard(
    pairCode: String?,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.partner_your_code_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.partner_your_code_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (pairCode == null) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = pairCode.chunked(3).joinToString(" "),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 4.sp
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.testTag("own_pair_code_text")
                        )
                    }
                }
            }

            if (pairCode != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onCopy(pairCode) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("copy_pair_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.partner_copy_code))
                    }
                    OutlinedButton(
                        onClick = { onShare(pairCode) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("share_pair_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.partner_share_code))
                    }
                }
            }
        }
    }
}

@Composable
private fun PairWithCodeCard(
    isPending: Boolean,
    onConnect: (String) -> Unit
) {
    var codeInput by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.partner_connect_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.partner_connect_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = codeInput,
                onValueChange = { raw ->
                    codeInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                },
                label = { Text(stringResource(R.string.partner_code_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("partner_code_input")
            )

            Button(
                onClick = { onConnect(codeInput) },
                enabled = codeInput.length == 6 && !isPending,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("connect_partner_button")
            ) {
                if (isPending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(stringResource(R.string.partner_connect_button))
            }
        }
    }
}

@Composable
private fun PartnerHeroHydrationCard(
    partner: UserHydrationProfile?,
    partnerName: String,
    partnerTotalMl: Int,
    partnerGoalMl: Int,
    partnerProgress: Float,
    partnerPercent: Int,
    todayEpochDay: Long,
    volumeUnit: VolumeUnit,
    isActionPending: Boolean,
    onRequestUnpair: () -> Unit
) {
    val hydrationColors = LocalHydrationColors.current
    val isGoalMet = partnerTotalMl >= partnerGoalMl

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("partner_hero_card"),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(9.dp)
                        )
                    }
                    Column {
                        Text(
                            text = partnerName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.partner_paired_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            val streak = (partner?.currentStreak ?: 0L).toInt()
                            if (streak > 0) {
                                Text(
                                    text = "• ${stringResource(R.string.streak_days_format, streak)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                TextButton(
                    onClick = onRequestUnpair,
                    enabled = !isActionPending,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("unpair_partner_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LinkOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.partner_unpair_button))
                }
            }

            if (partner == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.partner_waiting_sync),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WaveBottleCanvas(
                        progressFraction = partnerProgress,
                        progressPercent = partnerPercent,
                        isGoalReached = isGoalMet,
                        modifier = Modifier
                            .width(114.dp)
                            .height(160.dp)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = VolumeUnit.formatWithUnit(partnerTotalMl, volumeUnit),
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(
                                R.string.of_goal_format,
                                VolumeUnit.formatWithUnit(partnerGoalMl, volumeUnit)
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (isGoalMet) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        } else if (
                            partner.todayEpochDay == todayEpochDay &&
                            partner.lastDrinkAmountMl != null &&
                            partner.lastDrinkAtMillis != null
                        ) {
                            val lastType = DrinkType.fromStorage(partner.lastDrinkType)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.partner_last_sip_format,
                                        VolumeUnit.formatWithUnit(partner.lastDrinkAmountMl.toInt(), volumeUnit),
                                        lastType.displayName,
                                        DateUtils.formatTime(partner.lastDrinkAtMillis)
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                LinearGoalProgressBar(
                    progressFraction = partnerProgress,
                    isGoalReached = isGoalMet
                )
            }
        }
    }
}

@Composable
private fun TodayTogetherComparisonCard(
    youTotalMl: Int,
    youGoalMl: Int,
    partnerName: String,
    partnerTotalMl: Int,
    partnerGoalMl: Int,
    volumeUnit: VolumeUnit
) {
    val youRatio = if (youGoalMl <= 0) 0f else (youTotalMl.toFloat() / youGoalMl.toFloat()).coerceIn(0f, 1f)
    val partnerRatio = if (partnerGoalMl <= 0) 0f else (partnerTotalMl.toFloat() / partnerGoalMl.toFloat()).coerceIn(0f, 1f)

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.partner_comparison_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.partner_you_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = VolumeUnit.formatWithUnit(youTotalMl, volumeUnit),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearGoalProgressBar(
                    progressFraction = youRatio,
                    isGoalReached = youTotalMl >= youGoalMl,
                    barHeight = 10.dp,
                    showMilestones = false
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = partnerName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = VolumeUnit.formatWithUnit(partnerTotalMl, volumeUnit),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                LinearGoalProgressBar(
                    progressFraction = partnerRatio,
                    isGoalReached = partnerTotalMl >= partnerGoalMl,
                    barHeight = 10.dp,
                    showMilestones = false
                )
            }
        }
    }
}

@Composable
private fun SharedDrinkRow(
    log: SharedIntakeLog,
    partnerGoalMl: Int,
    volumeUnit: VolumeUnit
) {
    val drinkType = DrinkType.fromStorage(log.drinkType)
    val amount = log.amountMl.toInt().coerceAtLeast(1)
    val fractionOfGoal = if (partnerGoalMl <= 0) 0f else amount.toFloat() / partnerGoalMl.toFloat()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Icon(
                    imageVector = drinkTypeIcon(drinkType),
                    contentDescription = stringResource(R.string.drink_icon_cd),
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = VolumeUnit.formatWithUnit(amount, volumeUnit),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = DateUtils.formatTime(log.loggedAtMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = drinkType.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                MiniIntakeProgressBar(fractionOfGoal = fractionOfGoal)
            }
        }
    }
}
