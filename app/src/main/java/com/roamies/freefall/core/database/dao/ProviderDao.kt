package com.roamies.freefall.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.roamies.freefall.core.database.entity.ProviderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProviderDao {
    @Query("SELECT * FROM providers ORDER BY is_active DESC, display_name ASC")
    fun observeAll(): Flow<List<ProviderEntity>>

    @Query("SELECT * FROM providers WHERE is_active = 1 LIMIT 1")
    fun observeActive(): Flow<ProviderEntity?>

    @Query("SELECT * FROM providers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProviderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(provider: ProviderEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(providers: List<ProviderEntity>)

    @Update
    suspend fun update(provider: ProviderEntity)

    @Query("UPDATE providers SET is_active = 0")
    suspend fun clearActive()

    @Query("UPDATE providers SET is_active = 1, updated_at_ms = :updatedAtMs WHERE id = :id")
    suspend fun markActive(id: String, updatedAtMs: Long)

    @Transaction
    suspend fun setActive(id: String, updatedAtMs: Long) {
        clearActive()
        markActive(id, updatedAtMs)
    }

    @Query("DELETE FROM providers WHERE id = :id")
    suspend fun deleteById(id: String)
}
