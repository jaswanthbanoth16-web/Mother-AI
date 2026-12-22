package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "screen_time_cache")
data class ScreenTimeAppEntity(
    @PrimaryKey val id: String, // dateKey_packageName
    val dateKey: String,
    val packageName: String,
    val appName: String,
    val minutesUsed: Int,
    val updatedAtMillis: Long
)

@Entity(tableName = "geofence_telemetry_cache")
data class GeofenceTelemetryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val status: String,
    val eventType: String,
    val latitude: Double?,
    val longitude: Double?,
    val accuracyMeters: Float?,
    val note: String,
    val recordedAtMillis: Long
)

@Entity(tableName = "mother_memory_cache")
data class MotherMemoryCacheEntity(
    @PrimaryKey val memoryKey: String,
    val summary: String,
    val updatedAtMillis: Long
)

@Dao
interface ScreenTimeCacheDao {
    @Query("SELECT * FROM screen_time_cache WHERE dateKey = :dateKey ORDER BY minutesUsed DESC")
    fun observeDayUsage(dateKey: String): Flow<List<ScreenTimeAppEntity>>

    @Query("SELECT dateKey, SUM(minutesUsed) as totalMinutes FROM screen_time_cache GROUP BY dateKey ORDER BY dateKey DESC LIMIT 7")
    fun observeWeeklyTotals(): Flow<List<DailyScreenTotal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ScreenTimeAppEntity>)

    @Query("DELETE FROM screen_time_cache WHERE dateKey = :dateKey")
    suspend fun clearDay(dateKey: String)
}

data class DailyScreenTotal(
    val dateKey: String,
    val totalMinutes: Int
)

@Dao
interface GeofenceTelemetryDao {
    @Query("SELECT * FROM geofence_telemetry_cache ORDER BY recordedAtMillis DESC LIMIT 30")
    fun observeRecentEvents(): Flow<List<GeofenceTelemetryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: GeofenceTelemetryEntity)
}

@Dao
interface MotherMemoryDao {
    @Query("SELECT * FROM mother_memory_cache ORDER BY updatedAtMillis DESC")
    fun observeMemories(): Flow<List<MotherMemoryCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(memory: MotherMemoryCacheEntity)

    @Query("DELETE FROM mother_memory_cache")
    suspend fun clearAll()
}

@Database(
    entities = [
        ScreenTimeAppEntity::class,
        GeofenceTelemetryEntity::class,
        MotherMemoryCacheEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MotherLocalDatabase : RoomDatabase() {
    abstract fun screenTimeDao(): ScreenTimeCacheDao
    abstract fun geofenceDao(): GeofenceTelemetryDao
    abstract fun memoryDao(): MotherMemoryDao

    companion object {
        @Volatile
        private var INSTANCE: MotherLocalDatabase? = null

        fun getInstance(context: Context): MotherLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MotherLocalDatabase::class.java,
                    "mother_ai_local_cache.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
