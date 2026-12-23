package com.roamies.freefall.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.roamies.freefall.core.database.entity.TaskRunEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskRunDao {
    @Query("SELECT * FROM task_runs ORDER BY started_at_ms DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): Flow<List<TaskRunEntity>>

    @Query("SELECT * FROM task_runs WHERE task_type = :taskType ORDER BY started_at_ms DESC LIMIT :limit")
    fun observeByType(taskType: String, limit: Int = 50): Flow<List<TaskRunEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(taskRun: TaskRunEntity)

    @Query("DELETE FROM task_runs WHERE started_at_ms < :cutoffMs")
    suspend fun pruneOlderThan(cutoffMs: Long)

    @Query("DELETE FROM task_runs")
    suspend fun deleteAll()
}
