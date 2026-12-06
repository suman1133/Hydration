package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DewdropDatabase
import com.example.data.local.WaterIntakeEntry
import com.example.data.model.DailyTotal
import com.example.data.model.DayBarData
import com.example.data.model.DrinkType
import com.example.data.model.UserPreferences
import com.example.data.model.VolumeUnit
import com.example.data.repository.HydrationRepository
import com.example.data.repository.PreferencesRepository
import com.example.notifications.HydrationReminderScheduler
import com.example.util.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class HydrationUiState(
    val todayEpochDay: Long = DateUtils.currentLocalEpochDay(),
    val selectedHistoryDay: Long = DateUtils.currentLocalEpochDay(),
    val preferences: UserPreferences = UserPreferences(),
    val todayEntries: List<WaterIntakeEntry> = emptyList(),
    val selectedDayEntries: List<WaterIntakeEntry> = emptyList(),
    val todayTotalMl: Int = 0,
    val weeklyBars: List<DayBarData> = emptyList(),
    val weeklyAverageMl: Int = 0,
    val weeklyGoalDaysMet: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val isLoading: Boolean = true
) {
    val dailyGoalMl: Int
        get() = preferences.dailyGoalMl

    val volumeUnit: VolumeUnit
        get() = preferences.volumeUnit

    val progressFraction: Float
        get() = if (dailyGoalMl <= 0) 0f else (todayTotalMl.toFloat() / dailyGoalMl.toFloat()).coerceIn(0f, 1f)

    val rawProgressRatio: Float
        get() = if (dailyGoalMl <= 0) 0f else (todayTotalMl.toFloat() / dailyGoalMl.toFloat()).coerceAtLeast(0f)

    val progressPercent: Int
        get() = (rawProgressRatio * 100f).roundToInt()

    val remainingMl: Int
        get() = (dailyGoalMl - todayTotalMl).coerceAtLeast(0)

    val isGoalReached: Boolean
        get() = todayTotalMl >= dailyGoalMl && dailyGoalMl > 0
}

sealed interface HydrationUiEvent {
    data class EntryAdded(val entry: WaterIntakeEntry) : HydrationUiEvent
    data class EntryDeleted(val entry: WaterIntakeEntry) : HydrationUiEvent
    data object TestNotificationSent : HydrationUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class HydrationViewModel(application: Application) : AndroidViewModel(application) {

    private val database = DewdropDatabase.getInstance(application)
    private val hydrationRepository = HydrationRepository(database.waterIntakeDao())
    private val preferencesRepository = PreferencesRepository(application)

    private val todayEpochDayFlow = MutableStateFlow(DateUtils.currentLocalEpochDay())
    private val selectedHistoryDayFlow = MutableStateFlow(DateUtils.currentLocalEpochDay())

    private val _events = MutableSharedFlow<HydrationUiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<HydrationUiEvent> = _events.asSharedFlow()

    private val todayEntriesFlow = todayEpochDayFlow.flatMapLatest { day ->
        hydrationRepository.observeEntriesForDay(day)
    }

    private val selectedDayEntriesFlow = selectedHistoryDayFlow.flatMapLatest { day ->
        hydrationRepository.observeEntriesForDay(day)
    }

    private val allDailyTotalsFlow = hydrationRepository.observeAllDailyTotals()

    val uiState: StateFlow<HydrationUiState> = combine(
        todayEpochDayFlow,
        selectedHistoryDayFlow,
        preferencesRepository.preferencesFlow,
        todayEntriesFlow,
        selectedDayEntriesFlow,
        allDailyTotalsFlow
    ) { values ->
        val todayDay = values[0] as Long
        val selectedDay = values[1] as Long
        val prefs = values[2] as UserPreferences
        @Suppress("UNCHECKED_CAST")
        val todayEntries = values[3] as List<WaterIntakeEntry>
        @Suppress("UNCHECKED_CAST")
        val selectedDayEntries = values[4] as List<WaterIntakeEntry>
        @Suppress("UNCHECKED_CAST")
        val allTotals = values[5] as List<DailyTotal>

        val todayTotalMl = todayEntries.sumOf { it.amountMl }
        val totalsByDay = allTotals.associate { it.dateEpochDay to it.totalMl }

        val weeklyBars = (0L..6L).map { offset ->
            val day = todayDay - (6L - offset)
            DayBarData(
                epochDay = day,
                weekdayLabel = DateUtils.formatShortWeekday(day),
                dayNumberLabel = DateUtils.formatDayNumber(day),
                totalMl = totalsByDay[day] ?: 0,
                goalMl = prefs.dailyGoalMl,
                isToday = day == todayDay
            )
        }

        val weeklyAverageMl = if (weeklyBars.isEmpty()) 0 else weeklyBars.sumOf { it.totalMl } / weeklyBars.size
        val weeklyGoalDaysMet = weeklyBars.count { it.goalMet }
        val (currentStreak, bestStreak) = calculateStreaks(
            totalsByDay = totalsByDay,
            todayDay = todayDay,
            goalMl = prefs.dailyGoalMl
        )

        HydrationUiState(
            todayEpochDay = todayDay,
            selectedHistoryDay = selectedDay,
            preferences = prefs,
            todayEntries = todayEntries,
            selectedDayEntries = selectedDayEntries,
            todayTotalMl = todayTotalMl,
            weeklyBars = weeklyBars,
            weeklyAverageMl = weeklyAverageMl,
            weeklyGoalDaysMet = weeklyGoalDaysMet,
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HydrationUiState()
    )

    fun refreshCurrentDay() {
        val current = DateUtils.currentLocalEpochDay()
        val previousToday = todayEpochDayFlow.value
        if (current != previousToday) {
            todayEpochDayFlow.value = current
            if (selectedHistoryDayFlow.value == previousToday) {
                selectedHistoryDayFlow.value = current
            }
        }
    }

    fun selectHistoryDay(epochDay: Long) {
        selectedHistoryDayFlow.value = epochDay
    }

    fun addIntake(amountMl: Int, drinkType: DrinkType = DrinkType.WATER) {
        val clamped = amountMl.coerceIn(10, 5000)
        viewModelScope.launch {
            val saved = hydrationRepository.logIntake(
                amountMl = clamped,
                drinkType = drinkType
            )
            _events.emit(HydrationUiEvent.EntryAdded(saved))
        }
    }

    fun deleteEntry(entry: WaterIntakeEntry) {
        viewModelScope.launch {
            hydrationRepository.deleteEntryById(entry.id)
            _events.emit(HydrationUiEvent.EntryDeleted(entry))
        }
    }

    fun restoreEntry(entry: WaterIntakeEntry) {
        viewModelScope.launch {
            hydrationRepository.restoreEntry(entry)
        }
    }

    fun setDailyGoalMl(goalMl: Int) {
        viewModelScope.launch {
            preferencesRepository.setDailyGoalMl(goalMl)
        }
    }

    fun setVolumeUnit(unit: VolumeUnit) {
        viewModelScope.launch {
            preferencesRepository.setVolumeUnit(unit)
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRemindersEnabled(enabled)
            val interval = uiState.value.preferences.reminderIntervalMinutes
            HydrationReminderScheduler.syncSchedule(
                context = getApplication(),
                enabled = enabled,
                intervalMinutes = interval
            )
        }
    }

    fun setReminderIntervalMinutes(intervalMinutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setReminderIntervalMinutes(intervalMinutes)
            if (uiState.value.preferences.remindersEnabled) {
                HydrationReminderScheduler.syncSchedule(
                    context = getApplication(),
                    enabled = true,
                    intervalMinutes = intervalMinutes
                )
            }
        }
    }

    fun setReminderWindow(startMinutes: Int, endMinutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setReminderWindow(startMinutes, endMinutes)
        }
    }

    fun sendTestNotification() {
        HydrationReminderScheduler.sendTestNotification(getApplication())
        viewModelScope.launch {
            _events.emit(HydrationUiEvent.TestNotificationSent)
        }
    }

    companion object {
        fun calculateStreaks(
            totalsByDay: Map<Long, Int>,
            todayDay: Long,
            goalMl: Int
        ): Pair<Int, Int> {
            if (goalMl <= 0 || totalsByDay.isEmpty()) return 0 to 0

            val goalMetDays = totalsByDay.filterValues { it >= goalMl }.keys.sorted()
            if (goalMetDays.isEmpty()) return 0 to 0

            // Best streak across all recorded days
            var bestStreak = 1
            var running = 1
            for (i in 1 until goalMetDays.size) {
                if (goalMetDays[i] == goalMetDays[i - 1] + 1L) {
                    running += 1
                    if (running > bestStreak) bestStreak = running
                } else {
                    running = 1
                }
            }

            // Current streak: starts from today if met today, otherwise from yesterday
            var currentStreak = 0
            var cursor = if ((totalsByDay[todayDay] ?: 0) >= goalMl) {
                todayDay
            } else {
                todayDay - 1L
            }
            while ((totalsByDay[cursor] ?: 0) >= goalMl) {
                currentStreak += 1
                cursor -= 1L
            }

            return currentStreak to bestStreak
        }
    }
}
