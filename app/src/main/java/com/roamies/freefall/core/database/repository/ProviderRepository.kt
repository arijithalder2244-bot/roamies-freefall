package com.roamies.freefall.core.database.repository

import com.roamies.freefall.core.database.dao.ProviderDao
import com.roamies.freefall.core.database.entity.ProviderEntity
import kotlinx.coroutines.flow.Flow

interface ProviderRepository {
    fun observeAll(): Flow<List<ProviderEntity>>
    fun observeActive(): Flow<ProviderEntity?>
    suspend fun getById(id: String): ProviderEntity?
    suspend fun save(provider: ProviderEntity)
    suspend fun setActive(id: String, nowMs: Long = System.currentTimeMillis())
    suspend fun delete(id: String)
}

class RoomProviderRepository(
    private val providerDao: ProviderDao
) : ProviderRepository {
    override fun observeAll(): Flow<List<ProviderEntity>> = providerDao.observeAll()
    override fun observeActive(): Flow<ProviderEntity?> = providerDao.observeActive()
    override suspend fun getById(id: String): ProviderEntity? = providerDao.getById(id)

    override suspend fun save(provider: ProviderEntity) {
        providerDao.upsert(provider)
    }

    override suspend fun setActive(id: String, nowMs: Long) {
        providerDao.setActive(id, nowMs)
    }

    override suspend fun delete(id: String) {
        providerDao.deleteById(id)
    }
}
