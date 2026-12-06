package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object DateUtils {
    private val millisPerDay = TimeUnit.DAYS.toMillis(1)

    fun currentLocalEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val local = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                local.get(Calendar.YEAR),
                local.get(Calendar.MONTH),
                local.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return utc.timeInMillis / millisPerDay
    }

    fun formatFullDate(epochDay: Long, locale: Locale = Locale.getDefault()): String {
        val date = utcCalendarFromEpochDay(epochDay).time
        val formatter = SimpleDateFormat("EEE, MMM d", locale).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(date)
    }

    fun formatShortWeekday(epochDay: Long, locale: Locale = Locale.getDefault()): String {
        val date = utcCalendarFromEpochDay(epochDay).time
        val formatter = SimpleDateFormat("EEE", locale).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(date)
    }

    fun formatDayNumber(epochDay: Long, locale: Locale = Locale.getDefault()): String {
        val date = utcCalendarFromEpochDay(epochDay).time
        val formatter = SimpleDateFormat("d", locale).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(date)
    }

    fun formatTime(timestampMillis: Long, locale: Locale = Locale.getDefault()): String {
        val formatter = SimpleDateFormat("h:mm a", locale)
        return formatter.format(timestampMillis)
    }

    fun formatMinutesOfDay(minutesFromMidnight: Int): String {
        val clamped = minutesFromMidnight.coerceIn(0, 23 * 60 + 59)
        val hour24 = clamped / 60
        val minute = clamped % 60
        val period = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.getDefault(), "%d:%02d %s", hour12, minute, period)
    }

    fun currentMinutesOfDay(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    private fun utcCalendarFromEpochDay(epochDay: Long): Calendar {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * millisPerDay
        }
    }
}
