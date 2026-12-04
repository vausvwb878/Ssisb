package com.example.cfproxytunnel.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

enum class LogCategory {
    INFO,
    SUCCESS,
    WARNING,
    ERROR,
    DEBUG,
}

@Entity(tableName = "connection_logs")
data class LogEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val category: String,
    val tag: String,
    val message: String,
)

@Dao
interface LogEntryDao {
    @Query("SELECT * FROM connection_logs ORDER BY id DESC LIMIT 1000")
    fun observeLogs(): Flow<List<LogEntryEntity>>

    @Query("SELECT * FROM connection_logs ORDER BY id ASC")
    suspend fun getAllChronological(): List<LogEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: LogEntryEntity)

    @Query("DELETE FROM connection_logs")
    suspend fun clearAll()

    @Query("DELETE FROM connection_logs WHERE id NOT IN (SELECT id FROM connection_logs ORDER BY id DESC LIMIT 1000)")
    suspend fun trimOld()
}
