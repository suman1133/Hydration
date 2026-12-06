package com.example.data.repository

import com.example.data.local.WaterIntakeDao
import com.example.data.local.WaterIntakeEntry
import com.example.data.model.DailyTotal
import com.example.data.model.DrinkType
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow

class HydrationRepository(
    private val dao: WaterIntakeDao
) {
    fun observeEntriesForDay(epochDay: Long): Flow<List<WaterIntakeEntry>> {
        return dao.observeEntriesForDay(epochDay)
    }

    fun observeDailyTotalsInRange(startDay: Long, endDay: Long): Flow<List<DailyTotal>> {
        return dao.observeDailyTotalsInRange(startDay, endDay)
    }

    fun observeAllDailyTotals(): Flow<List<DailyTotal>> {
        return dao.observeAllDailyTotals()
    }

    suspend fun logIntake(
        amountMl: Int,
        drinkType: DrinkType,
        timestampMillis: Long = System.currentTimeMillis()
    ): WaterIntakeEntry {
        val epochDay = DateUtils.currentLocalEpochDay(timestampMillis)
        val entry = WaterIntakeEntry(
            amountMl = amountMl.coerceAtLeast(1),
            drinkType = drinkType.name,
            timestampMillis = timestampMillis,
            dateEpochDay = epochDay
        )
        val id = dao.insertEntry(entry)
        return entry.copy(id = id)
    }

    suspend fun restoreEntry(entry: WaterIntakeEntry): Long {
        return dao.insertEntry(entry)
    }

    suspend fun deleteEntryById(id: Long) {
        dao.deleteEntryById(id)
    }

    suspend fun clearDay(epochDay: Long) {
        dao.deleteEntriesForDay(epochDay)
    }
}
