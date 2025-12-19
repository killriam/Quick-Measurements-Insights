package com.measureapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [Project::class, Measure::class, Measurement::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class MeasureDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun measureDao(): MeasureDao
    abstract fun measurementDao(): MeasurementDao

    companion object {
        @Volatile
        private var INSTANCE: MeasureDatabase? = null

        fun getDatabase(context: Context): MeasureDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MeasureDatabase::class.java,
                    "measure_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}


