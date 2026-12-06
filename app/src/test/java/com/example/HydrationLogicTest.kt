package com.example

import com.example.data.model.VolumeUnit
import com.example.ui.HydrationViewModel
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class HydrationLogicTest {

    @Test
    fun volumeUnit_conversionsAndFormatting_areAccurate() {
        assertEquals(8.5f, VolumeUnit.mlToFlOz(250), 0.1f)
        assertEquals(251, VolumeUnit.flOzToMl(8.5f))
        assertEquals("2,250 ml", VolumeUnit.formatWithUnit(2250, VolumeUnit.ML))
        assertEquals("16.9 fl oz", VolumeUnit.formatWithUnit(500, VolumeUnit.FL_OZ))
    }

    @Test
    fun calculateStreaks_handlesActiveAndBestStreaks() {
        val today = 20000L
        val totals = mapOf(
            today - 10 to 2500,
            today - 9 to 2300,
            today - 8 to 2400,
            today - 7 to 2250, // 4-day best streak
            today - 2 to 2300,
            today - 1 to 2250, // active streak of 2 even before today hits goal
            today to 1000
        )

        val (current, best) = HydrationViewModel.calculateStreaks(
            totalsByDay = totals,
            todayDay = today,
            goalMl = 2250
        )
        assertEquals(2, current)
        assertEquals(4, best)

        val (currentWithToday, bestWithToday) = HydrationViewModel.calculateStreaks(
            totalsByDay = totals + (today to 2400),
            todayDay = today,
            goalMl = 2250
        )
        assertEquals(3, currentWithToday)
        assertEquals(4, bestWithToday)
    }

    @Test
    fun dateUtils_formatsMinutesOfDay() {
        assertEquals("8:00 AM", DateUtils.formatMinutesOfDay(8 * 60))
        assertEquals("12:30 PM", DateUtils.formatMinutesOfDay(12 * 60 + 30))
        assertEquals("9:00 PM", DateUtils.formatMinutesOfDay(21 * 60))
        assertEquals("12:00 AM", DateUtils.formatMinutesOfDay(0))
    }
}
