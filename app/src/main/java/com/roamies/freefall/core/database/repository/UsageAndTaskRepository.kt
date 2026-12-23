package com.roamies.freefall.core.database.repository

import com.roamies.freefall.core.database.dao.TaskRunDao
import com.roamies.freefall.core.database.dao.UsageLogDao
import com.roamies.freefall.core.database.entity.TaskRunEntity
import com.roamies.freefall.core.database.entity.UsageLogEntity
import kotlinx.coroutines.flow.Flow

interface UsageAndTaskRepository {
    fun observeTokensSince(sinceMs: Long): Flow<Int>
    fun observeLastLatencyMs(): Flow<Long?>
    fun observeRecentUsage(limit: Int = 50): Flow<List<UsageLogEntity>>
    fun observeRecentTaskRuns(limit: Int = 100): Flow<List<TaskRunEntity>>
    suspend fun recordUsage(log: UsageLogEntity)
    suspend fun recordTaskRun(taskRun: TaskRunEntity)
    suspend fun pruneOldLogs(retentionDays: Int = 7, nowMs: Long = System.currentTimeMillis())
}

class RoomUsageAndTaskRepository(
    private val usageLogDao: UsageLogDao,
    private val taskRunDao: TaskRunDao
) : UsageAndTaskRepository {
    override fun observeTokensSince(sinceMs: Long): Flow<Int> =
        usageLogDao.observeTokensSince(sinceMs)

    override fun observeLastLatencyMs(): Flow<Long?> =
        usageLogDao.observeLastLatencyMs()

    override fun observeRecentUsage(limit: Int): Flow<List<UsageLogEntity>> =
        usageLogDao.observeRecent(limit)

    override fun observeRecentTaskRuns(limit: Int): Flow<List<TaskRunEntity>> =
        taskRunDao.observeRecent(limit)

    override suspend fun recordUsage(log: UsageLogEntity) {
        usageLogDao.insert(log)
    }

    override suspend fun recordTaskRun(taskRun: TaskRunEntity) {
        taskRunDao.upsert(taskRun)
    }

    override suspend fun pruneOldLogs(retentionDays: Int, nowMs: Long) {
        val cutoffMs = nowMs - (retentionDays * 24L * 60L * 60L * 1000L)
        usageLogDao.pruneOlderThan(cutoffMs)
        taskRunDao.pruneOlderThan(cutoffMs)
    }
}
