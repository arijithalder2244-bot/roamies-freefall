package com.roamies.freefall.core.database.repository

import com.roamies.freefall.core.database.dao.SkillDao
import com.roamies.freefall.core.database.entity.SkillEntity
import kotlinx.coroutines.flow.Flow

interface SkillRepository {
    fun observeAll(): Flow<List<SkillEntity>>
    fun observeRunnable(): Flow<List<SkillEntity>>
    suspend fun getById(id: String): SkillEntity?
    suspend fun save(skill: SkillEntity)
    suspend fun setEnabled(id: String, enabled: Boolean, nowMs: Long = System.currentTimeMillis())
    suspend fun delete(id: String)
}

class RoomSkillRepository(
    private val skillDao: SkillDao
) : SkillRepository {
    override fun observeAll(): Flow<List<SkillEntity>> = skillDao.observeAll()
    override fun observeRunnable(): Flow<List<SkillEntity>> = skillDao.observeRunnable()
    override suspend fun getById(id: String): SkillEntity? = skillDao.getById(id)

    override suspend fun save(skill: SkillEntity) {
        skillDao.upsert(skill)
    }

    override suspend fun setEnabled(id: String, enabled: Boolean, nowMs: Long) {
        skillDao.setEnabled(id, enabled, nowMs)
    }

    override suspend fun delete(id: String) {
        skillDao.deleteById(id)
    }
}
