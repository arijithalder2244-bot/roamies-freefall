package com.roamies.freefall.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.roamies.freefall.core.database.entity.SkillEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SkillDao {
    @Query("SELECT * FROM skills ORDER BY category ASC, name ASC")
    fun observeAll(): Flow<List<SkillEntity>>

    @Query("SELECT * FROM skills WHERE is_enabled = 1 AND is_trusted = 1 ORDER BY name ASC")
    fun observeRunnable(): Flow<List<SkillEntity>>

    @Query("SELECT * FROM skills WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SkillEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(skill: SkillEntity)

    @Update
    suspend fun update(skill: SkillEntity)

    @Query("UPDATE skills SET is_enabled = :enabled, updated_at_ms = :updatedAtMs WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean, updatedAtMs: Long)

    @Query("DELETE FROM skills WHERE id = :id")
    suspend fun deleteById(id: String)
}
