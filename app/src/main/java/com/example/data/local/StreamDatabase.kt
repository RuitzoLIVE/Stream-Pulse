package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MetricSnapshot::class, ChannelProfileEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class StreamDatabase : RoomDatabase() {
    abstract fun metricsDao(): StreamMetricsDao

    companion object {
        @Volatile
        private var instance: StreamDatabase? = null

        fun getInstance(context: Context): StreamDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    StreamDatabase::class.java,
                    "streampulse_metrics.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
