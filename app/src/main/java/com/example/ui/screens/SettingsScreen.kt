package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.shape.CircleShape
import com.example.R
import com.example.data.model.UserPreferences
import com.example.data.model.VolumeUnit
import com.example.notifications.HydrationNotificationHelper
import com.example.ui.HydrationUiState
import com.example.ui.theme.LocalHydrationColors
import com.example.util.DateUtils
import kotlin.math.roundToInt

private enum class PendingNotificationAction {
    ENABLE_REMINDERS,
    SEND_TEST
}

private enum class EditingWindowBound {
    START,
    END
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class,
    ExperimentalFoundationApi::class
)
@Composable
fun SettingsScreen(
    uiState: HydrationUiState,
    accountDisplayName: String,
    onSetDailyGoalMl: (Int) -> Unit,
    onSetVolumeUnit: (VolumeUnit) -> Unit,
    onSetRemindersEnabled: (Boolean) -> Unit,
    onSetReminderInterval: (Int) -> Unit,
    onSetReminderWindow: (startMinutes: Int, endMinutes: Int) -> Unit,
    onSendTestNotification: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val prefs = uiState.preferences

    var permissionDeniedBanner by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<PendingNotificationAction?>(null) }
    var editingBound by remember { mutableStateOf<EditingWindowBound?>(null) }
    var showSecretLoveDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedBanner = false
            when (pendingAction) {
                PendingNotificationAction.ENABLE_REMINDERS -> onSetRemindersEnabled(true)
                PendingNotificationAction.SEND_TEST -> onSendTestNotification()
                null -> Unit
            }
        } else {
            permissionDeniedBanner = true
            onSetRemindersEnabled(false)
        }
        pendingAction = null
    }

    fun executeWithNotificationPermission(action: PendingNotificationAction, block: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !HydrationNotificationHelper.hasNotificationPermission(context)
        ) {
            pendingAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            permissionDeniedBanner = false
            block()
        }
    }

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
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Daily Goal Card
            item {
                SettingsSectionCard(
                    title = stringResource(R.string.daily_goal_title),
                    subtitle = stringResource(R.string.daily_goal_desc),
                    icon = Icons.Rounded.Tune
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = VolumeUnit.formatWithUnit(prefs.dailyGoalMl, prefs.volumeUnit),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Slider(
                        value = prefs.dailyGoalMl.toFloat(),
                        onValueChange = { raw ->
                            val stepped = ((raw / 50f).roundToInt() * 50)
                                .coerceIn(UserPreferences.MIN_GOAL_ML, UserPreferences.MAX_GOAL_ML)
                            onSetDailyGoalMl(stepped)
                        },
                        valueRange = UserPreferences.MIN_GOAL_ML.toFloat()..UserPreferences.MAX_GOAL_ML.toFloat(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_goal_slider")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1750, 2250, 2750, 3250).forEach { goalOptionMl ->
                            FilterChip(
                                selected = prefs.dailyGoalMl == goalOptionMl,
                                onClick = { onSetDailyGoalMl(goalOptionMl) },
                                label = { Text(VolumeUnit.formatWithUnit(goalOptionMl, prefs.volumeUnit)) },
                                modifier = Modifier.testTag("goal_preset_$goalOptionMl")
                            )
                        }
                    }
                }
            }

            // Unit Preference Card
            item {
                SettingsSectionCard(
                    title = stringResource(R.string.unit_title),
                    subtitle = stringResource(R.string.unit_desc),
                    icon = Icons.Rounded.Straighten
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        VolumeUnit.entries.forEachIndexed { index, unit ->
                            SegmentedButton(
                                selected = prefs.volumeUnit == unit,
                                onClick = { onSetVolumeUnit(unit) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = VolumeUnit.entries.size
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag(
                                        if (unit == VolumeUnit.ML) "unit_ml_button" else "unit_oz_button"
                                    )
                            ) {
                                Text(unit.fullLabel)
                            }
                        }
                    }
                }
            }

            // Hydration Reminders Card
            item {
                SettingsSectionCard(
                    title = stringResource(R.string.reminders_title),
                    subtitle = stringResource(R.string.reminders_desc),
                    icon = Icons.Rounded.NotificationsActive
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.reminders_enable_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = prefs.remindersEnabled,
                            onCheckedChange = { wantEnabled ->
                                if (wantEnabled) {
                                    executeWithNotificationPermission(PendingNotificationAction.ENABLE_REMINDERS) {
                                        onSetRemindersEnabled(true)
                                    }
                                } else {
                                    onSetRemindersEnabled(false)
                                }
                            },
                            modifier = Modifier.testTag("reminders_switch")
                        )
                    }

                    AnimatedVisibility(visible = permissionDeniedBanner) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.notification_permission_denied),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                TextButton(
                                    onClick = {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        )
                                        context.startActivity(intent)
                                    }
                                ) {
                                    Text(stringResource(R.string.open_app_settings))
                                }
                            }
                        }
                    }

                    // Interval Selection
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.reminders_interval_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                60 to "1 hr",
                                90 to "1.5 hr",
                                120 to "2 hr",
                                180 to "3 hr"
                            ).forEach { (minutes, label) ->
                                FilterChip(
                                    selected = prefs.reminderIntervalMinutes == minutes,
                                    onClick = { onSetReminderInterval(minutes) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("interval_chip_$minutes")
                                )
                            }
                        }
                    }

                    // Active Window Time Pickers
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.reminders_window_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { editingBound = EditingWindowBound.START },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("reminder_start_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "${stringResource(R.string.reminders_start_label)}: ${
                                        DateUtils.formatMinutesOfDay(prefs.reminderStartMinutes)
                                    }"
                                )
                            }

                            OutlinedButton(
                                onClick = { editingBound = EditingWindowBound.END },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("reminder_end_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "${stringResource(R.string.reminders_end_label)}: ${
                                        DateUtils.formatMinutesOfDay(prefs.reminderEndMinutes)
                                    }"
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            executeWithNotificationPermission(PendingNotificationAction.SEND_TEST) {
                                onSendTestNotification()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("test_notification_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.reminders_test_button))
                    }
                }
            }

            // Account & Sync Card
            item {
                SettingsSectionCard(
                    title = stringResource(R.string.account_title),
                    subtitle = stringResource(R.string.account_desc),
                    icon = Icons.Rounded.AccountCircle
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = accountDisplayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.account_sign_out))
                        }
                    }
                }
            }

            // About Card (last item in Settings; long-press reveals hidden message)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(24.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                showSecretLoveDialog = true
                            }
                        )
                        .testTag("about_card"),
                    shape = RoundedCornerShape(24.dp),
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.about_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.about_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.about_version),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.about_tagline),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    editingBound?.let { bound ->
        val currentMinutes = if (bound == EditingWindowBound.START) {
            prefs.reminderStartMinutes
        } else {
            prefs.reminderEndMinutes
        }
        val timePickerState = rememberTimePickerState(
            initialHour = currentMinutes / 60,
            initialMinute = currentMinutes % 60,
            is24Hour = false
        )

        AlertDialog(
            onDismissRequest = { editingBound = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updated = timePickerState.hour * 60 + timePickerState.minute
                        if (bound == EditingWindowBound.START) {
                            onSetReminderWindow(updated, prefs.reminderEndMinutes)
                        } else {
                            onSetReminderWindow(prefs.reminderStartMinutes, updated)
                        }
                        editingBound = null
                    }
                ) {
                    Text(stringResource(R.string.time_picker_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingBound = null }) {
                    Text(stringResource(R.string.cancel_button))
                }
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }

    if (showSecretLoveDialog) {
        val hydrationColors = LocalHydrationColors.current
        Dialog(onDismissRequest = { showSecretLoveDialog = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("secret_love_dialog"),
                shape = RoundedCornerShape(28.dp),
                color = hydrationColors.secretPinkBackground,
                border = BorderStroke(1.5.dp, hydrationColors.secretPinkAccent),
                tonalElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = hydrationColors.secretPinkAccent.copy(alpha = 0.2f),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = hydrationColors.secretPinkAccent,
                            modifier = Modifier.padding(16.dp)
                        )
                    }

                    Text(
                        text = stringResource(R.string.secret_love_message),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = hydrationColors.onSecretPink,
                        textAlign = TextAlign.Center
                    )

                    TextButton(
                        onClick = { showSecretLoveDialog = false },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("secret_love_close_button")
                    ) {
                        Text(
                            text = stringResource(R.string.secret_love_close),
                            color = hydrationColors.secretPinkAccent,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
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
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}
