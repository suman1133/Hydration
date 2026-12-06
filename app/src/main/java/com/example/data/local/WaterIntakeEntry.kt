package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "water_intake_entries",
    indices = [
        Index(value = ["dateEpochDay"]),
        Index(value = ["timestampMillis"])
    ]
)
data class WaterIntakeEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMl: Int,
    val drinkType: String,
    val timestampMillis: Long,
    val dateEpochDay: Long
)
