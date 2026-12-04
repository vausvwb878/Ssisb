package com.example.cfproxytunnel.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TunnelConfigDao {
    @Query("SELECT * FROM tunnel_configs ORDER BY isDefault DESC, updatedAt DESC")
    fun observeAll(): Flow<List<TunnelConfigEntity>>

    @Query("SELECT * FROM tunnel_configs ORDER BY isDefault DESC, updatedAt DESC")
    suspend fun getAllOnce(): List<TunnelConfigEntity>

    @Query("SELECT * FROM tunnel_configs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TunnelConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TunnelConfigEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<TunnelConfigEntity>)

    @Query("DELETE FROM tunnel_configs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE tunnel_configs SET isDefault = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun setDefault(id: String)

    @Query("UPDATE tunnel_configs SET lastLatencyMs = :latencyMs WHERE id = :id")
    suspend fun updateLatency(id: String, latencyMs: Int)

    @Query("SELECT COUNT(*) FROM tunnel_configs")
    suspend fun count(): Int
}
