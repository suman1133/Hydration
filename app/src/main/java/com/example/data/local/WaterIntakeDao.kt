package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.DailyTotal
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterIntakeDao {
    @Query("SELECT * FROM water_intake_entries WHERE dateEpochDay = :epochDay ORDER BY timestampMillis DESC")
    fun observeEntriesForDay(epochDay: Long): Flow<List<WaterIntakeEntry>>

    @Query(
        "SELECT dateEpochDay, COALESCE(SUM(amountMl), 0) AS totalMl " +
            "FROM water_intake_entries " +
            "WHERE dateEpochDay BETWEEN :startDay AND :endDay " +
            "GROUP BY dateEpochDay " +
            "ORDER BY dateEpochDay ASC"
    )
    fun observeDailyTotalsInRange(startDay: Long, endDay: Long): Flow<List<DailyTotal>>

    @Query(
        "SELECT dateEpochDay, COALESCE(SUM(amountMl), 0) AS totalMl " +
            "FROM water_intake_entries " +
            "GROUP BY dateEpochDay " +
            "ORDER BY dateEpochDay ASC"
    )
    fun observeAllDailyTotals(): Flow<List<DailyTotal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: WaterIntakeEntry): Long

    @Query("DELETE FROM water_intake_entries WHERE id = :id")
    suspend fun deleteEntryById(id: Long)

    @Query("DELETE FROM water_intake_entries WHERE dateEpochDay = :epochDay")
    suspend fun deleteEntriesForDay(epochDay: Long)
}
