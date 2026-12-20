package com.example.persistence.database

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

@Entity(tableName = "world_slots")
data class WorldSlotEntity(
    @PrimaryKey val worldId: String,
    val name: String,
    val seed: Long,
    val difficultyId: String,
    val schemaVersion: Int,
    val dayNumber: Int,
    val discoveredBiomesCount: Int,
    val playTimeSeconds: Long,
    val payloadSha256: String,
    val integrityStatus: String,
    val encrypted: Boolean,
    val sizeBytes: Long,
    val createdAtEpochMs: Long,
    val lastPlayedAtEpochMs: Long
)

@Dao
interface WorldSlotDao {
    @Query("SELECT * FROM world_slots ORDER BY lastPlayedAtEpochMs DESC")
    fun observeAllWorlds(): Flow<List<WorldSlotEntity>>

    @Query("SELECT * FROM world_slots ORDER BY lastPlayedAtEpochMs DESC")
    suspend fun getAllWorldsOnce(): List<WorldSlotEntity>

    @Query("SELECT * FROM world_slots WHERE worldId = :worldId LIMIT 1")
    suspend fun getWorldById(worldId: String): WorldSlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorld(entity: WorldSlotEntity)

    @Query("DELETE FROM world_slots WHERE worldId = :worldId")
    suspend fun deleteWorld(worldId: String)
}

@Database(entities = [WorldSlotEntity::class], version = 1, exportSchema = false)
abstract class TerrafoldDatabase : RoomDatabase() {
    abstract fun worldSlotDao(): WorldSlotDao

    companion object {
        @Volatile
        private var INSTANCE: TerrafoldDatabase? = null

        fun getInstance(context: Context): TerrafoldDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TerrafoldDatabase::class.java,
                    "terrafold_registry.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
