package com.example.data.model

data class DailyTotal(
    val dateEpochDay: Long,
    val totalMl: Int
)

data class DayBarData(
    val epochDay: Long,
    val weekdayLabel: String,
    val dayNumberLabel: String,
    val totalMl: Int,
    val goalMl: Int,
    val isToday: Boolean
) {
    val progressRatio: Float
        get() = if (goalMl <= 0) 0f else (totalMl.toFloat() / goalMl.toFloat()).coerceAtLeast(0f)

    val goalMet: Boolean
        get() = goalMl > 0 && totalMl >= goalMl
}

data class UserPreferences(
    val dailyGoalMl: Int = DEFAULT_GOAL_ML,
    val volumeUnit: VolumeUnit = VolumeUnit.ML,
    val remindersEnabled: Boolean = false,
    val reminderIntervalMinutes: Int = DEFAULT_INTERVAL_MINUTES,
    val reminderStartMinutes: Int = DEFAULT_START_MINUTES,
    val reminderEndMinutes: Int = DEFAULT_END_MINUTES
) {
    companion object {
        const val DEFAULT_GOAL_ML = 2250
        const val MIN_GOAL_ML = 1000
        const val MAX_GOAL_ML = 4500
        const val DEFAULT_INTERVAL_MINUTES = 120
        const val DEFAULT_START_MINUTES = 8 * 60
        const val DEFAULT_END_MINUTES = 21 * 60
    }
}
