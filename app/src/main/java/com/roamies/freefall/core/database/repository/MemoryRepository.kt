package com.roamies.freefall.core.database.repository

import com.roamies.freefall.core.database.dao.MemoryDao
import com.roamies.freefall.core.database.entity.MemoryEntity
import kotlinx.coroutines.flow.Flow

interface MemoryRepository {
    fun observeAll(): Flow<List<MemoryEntity>>
    fun observeCount(): Flow<Int>
    fun observeByCategory(category: String): Flow<List<MemoryEntity>>
    fun search(query: String): Flow<List<MemoryEntity>>
    suspend fun getApprovedForContext(): List<MemoryEntity>
    suspend fun save(memory: MemoryEntity)
    suspend fun delete(id: String)
    suspend fun forgetEverything()
}

class RoomMemoryRepository(
    private val memoryDao: MemoryDao
) : MemoryRepository {
    override fun observeAll(): Flow<List<MemoryEntity>> = memoryDao.observeAll()
    override fun observeCount(): Flow<Int> = memoryDao.observeCount()
    override fun observeByCategory(category: String): Flow<List<MemoryEntity>> =
        memoryDao.observeByCategory(category)

    override fun search(query: String): Flow<List<MemoryEntity>> = memoryDao.search(query)
    override suspend fun getApprovedForContext(): List<MemoryEntity> =
        memoryDao.getApprovedForContext()

    override suspend fun save(memory: MemoryEntity) {
        require(memory.userApproved) {
            "Unapproved memories cannot be persisted without explicit user consent."
        }
        memoryDao.upsert(memory)
    }

    override suspend fun delete(id: String) {
        memoryDao.deleteById(id)
    }

    override suspend fun forgetEverything() {
        memoryDao.forgetEverything()
    }
}
