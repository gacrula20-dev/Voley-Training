package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrainingSessionEntity::class,
        TrainingBlockEntity::class,
        ActionSequenceEntity::class,
        DrillEntity::class,
        SavedDiagramEntity::class,
        TacticalAnimationEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class VoleyDatabase : RoomDatabase() {
    abstract fun voleyDao(): VoleyDao

    companion object {
        @Volatile
        private var INSTANCE: VoleyDatabase? = null

        fun getInstance(context: Context): VoleyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VoleyDatabase::class.java,
                    "voley_plan_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
