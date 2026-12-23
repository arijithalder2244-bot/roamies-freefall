package com.roamies.freefall.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.roamies.freefall.core.database.entity.UsageLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UsageLogDao {
    @Query("SELECT COALESCE(SUM(total_tokens), 0) FROM usage_logs WHERE created_at_ms >= :sinceMs")
    fun observeTokensSince(sinceMs: Long): Flow<Int>

    @Query("SELECT latency_ms FROM usage_logs ORDER BY created_at_ms DESC LIMIT 1")
    fun observeLastLatencyMs(): Flow<Long?>

    @Query("SELECT * FROM usage_logs ORDER BY created_at_ms DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<UsageLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: UsageLogEntity)

    @Query("DELETE FROM usage_logs WHERE created_at_ms < :cutoffMs")
    suspend fun pruneOlderThan(cutoffMs: Long)
}
