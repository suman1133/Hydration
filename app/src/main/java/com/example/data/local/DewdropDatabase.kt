package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [WaterIntakeEntry::class],
    version = 1,
    exportSchema = false
)
abstract class DewdropDatabase : RoomDatabase() {
    abstract fun waterIntakeDao(): WaterIntakeDao

    companion object {
        @Volatile
        private var instance: DewdropDatabase? = null

        fun getInstance(context: Context): DewdropDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DewdropDatabase::class.java,
                    "dewdrop_hydration.db"
                ).build().also { instance = it }
            }
        }
    }
}
