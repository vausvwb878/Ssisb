package com.example.cfproxytunnel.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "port_profiles")
data class PortProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val portsCsv: String,
    val preferTls: Boolean,
    val timeoutMs: Int,
) {
    fun portList(): List<Int> = portsCsv.split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..65535 }
}

@Dao
interface PortProfileDao {
    @Query("SELECT * FROM port_profiles ORDER BY name ASC")
    fun observeAll(): Flow<List<PortProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: PortProfileEntity)

    @Query("DELETE FROM port_profiles WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM port_profiles")
    suspend fun count(): Int
}
