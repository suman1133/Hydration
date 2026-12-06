package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.UserPreferences
import com.example.data.model.VolumeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dewdropDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dewdrop_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val DAILY_GOAL_ML = intPreferencesKey("daily_goal_ml")
        val VOLUME_UNIT = stringPreferencesKey("volume_unit")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_INTERVAL_MINUTES = intPreferencesKey("reminder_interval_minutes")
        val REMINDER_START_MINUTES = intPreferencesKey("reminder_start_minutes")
        val REMINDER_END_MINUTES = intPreferencesKey("reminder_end_minutes")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dewdropDataStore.data.map { prefs ->
        UserPreferences(
            dailyGoalMl = (prefs[Keys.DAILY_GOAL_ML] ?: UserPreferences.DEFAULT_GOAL_ML)
                .coerceIn(UserPreferences.MIN_GOAL_ML, UserPreferences.MAX_GOAL_ML),
            volumeUnit = VolumeUnit.fromStorage(prefs[Keys.VOLUME_UNIT]),
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: false,
            reminderIntervalMinutes = prefs[Keys.REMINDER_INTERVAL_MINUTES]
                ?: UserPreferences.DEFAULT_INTERVAL_MINUTES,
            reminderStartMinutes = prefs[Keys.REMINDER_START_MINUTES]
                ?: UserPreferences.DEFAULT_START_MINUTES,
            reminderEndMinutes = prefs[Keys.REMINDER_END_MINUTES]
                ?: UserPreferences.DEFAULT_END_MINUTES
        )
    }

    suspend fun setDailyGoalMl(goalMl: Int) {
        val clamped = goalMl.coerceIn(UserPreferences.MIN_GOAL_ML, UserPreferences.MAX_GOAL_ML)
        context.dewdropDataStore.edit { prefs ->
            prefs[Keys.DAILY_GOAL_ML] = clamped
        }
    }

    suspend fun setVolumeUnit(unit: VolumeUnit) {
        context.dewdropDataStore.edit { prefs ->
            prefs[Keys.VOLUME_UNIT] = unit.name
        }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dewdropDataStore.edit { prefs ->
            prefs[Keys.REMINDERS_ENABLED] = enabled
        }
    }

    suspend fun setReminderIntervalMinutes(intervalMinutes: Int) {
        context.dewdropDataStore.edit { prefs ->
            prefs[Keys.REMINDER_INTERVAL_MINUTES] = intervalMinutes.coerceIn(30, 360)
        }
    }

    suspend fun setReminderWindow(startMinutes: Int, endMinutes: Int) {
        context.dewdropDataStore.edit { prefs ->
            prefs[Keys.REMINDER_START_MINUTES] = startMinutes.coerceIn(0, 23 * 60 + 59)
            prefs[Keys.REMINDER_END_MINUTES] = endMinutes.coerceIn(0, 23 * 60 + 59)
        }
    }
}
