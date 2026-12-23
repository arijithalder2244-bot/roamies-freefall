package com.roamies.freefall.core.database.repository

import com.roamies.freefall.core.database.dao.ReminderDao
import com.roamies.freefall.core.database.entity.ReminderEntity
import kotlinx.coroutines.flow.Flow

interface ReminderRepository {
    fun observeActive(): Flow<List<ReminderEntity>>
    fun observeCompleted(): Flow<List<ReminderEntity>>
    suspend fun getById(id: String): ReminderEntity?
    suspend fun save(reminder: ReminderEntity)
    suspend fun setCompleted(id: String, completed: Boolean, nowMs: Long = System.currentTimeMillis())
    suspend fun delete(id: String)
}

class RoomReminderRepository(
    private val reminderDao: ReminderDao
) : ReminderRepository {
    override fun observeActive(): Flow<List<ReminderEntity>> = reminderDao.observeActive()
    override fun observeCompleted(): Flow<List<ReminderEntity>> = reminderDao.observeCompleted()
    override suspend fun getById(id: String): ReminderEntity? = reminderDao.getById(id)

    override suspend fun save(reminder: ReminderEntity) {
        reminderDao.upsert(reminder)
    }

    override suspend fun setCompleted(id: String, completed: Boolean, nowMs: Long) {
        reminderDao.setCompleted(id, completed, if (completed) nowMs else null)
    }

    override suspend fun delete(id: String) {
        reminderDao.deleteById(id)
    }
}
