package com.roamies.freefall.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.roamies.freefall.core.database.dao.ConversationDao
import com.roamies.freefall.core.database.dao.MemoryDao
import com.roamies.freefall.core.database.dao.MessageDao
import com.roamies.freefall.core.database.dao.ProviderDao
import com.roamies.freefall.core.database.dao.ReminderDao
import com.roamies.freefall.core.database.dao.SkillDao
import com.roamies.freefall.core.database.dao.TaskRunDao
import com.roamies.freefall.core.database.dao.UsageLogDao
import com.roamies.freefall.core.database.entity.ConversationEntity
import com.roamies.freefall.core.database.entity.MemoryEntity
import com.roamies.freefall.core.database.entity.MessageEntity
import com.roamies.freefall.core.database.entity.ProviderEntity
import com.roamies.freefall.core.database.entity.ReminderEntity
import com.roamies.freefall.core.database.entity.SkillEntity
import com.roamies.freefall.core.database.entity.TaskRunEntity
import com.roamies.freefall.core.database.entity.UsageLogEntity

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        MemoryEntity::class,
        ReminderEntity::class,
        SkillEntity::class,
        TaskRunEntity::class,
        UsageLogEntity::class,
        ProviderEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RoamiesDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun memoryDao(): MemoryDao
    abstract fun reminderDao(): ReminderDao
    abstract fun skillDao(): SkillDao
    abstract fun taskRunDao(): TaskRunDao
    abstract fun usageLogDao(): UsageLogDao
    abstract fun providerDao(): ProviderDao

    companion object {
        const val DATABASE_NAME = "roamies_freefall.db"

        /**
         * Explicit migration registry so future schema bumps preserve user data
         * instead of falling back to destructive recreation.
         */
        val ALL_MIGRATIONS: Array<Migration> = emptyArray()

        @Volatile
        private var INSTANCE: RoamiesDatabase? = null

        fun getInstance(context: Context): RoamiesDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RoamiesDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .addCallback(SeedDefaultsCallback)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private val SeedDefaultsCallback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                val now = System.currentTimeMillis()
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO providers
                    (id, provider_type, display_name, base_url, default_model, supports_vision, supports_streaming, requires_api_key, is_enabled, is_active, updated_at_ms)
                    VALUES
                    ('demo', 'demo', 'DemoProvider (Offline)', '', 'demo-local-v1', 0, 1, 0, 1, 1, $now),
                    ('gemini', 'gemini', 'Google Gemini', 'https://generativelanguage.googleapis.com', 'gemini-2.5-flash', 1, 1, 1, 1, 0, $now),
                    ('openrouter', 'openrouter', 'OpenRouter', 'https://openrouter.ai/api/v1', 'google/gemini-2.5-flash', 1, 1, 1, 1, 0, $now),
                    ('ollama', 'ollama', 'Ollama (Local)', 'http://127.0.0.1:11434', 'qwen2.5:3b', 0, 1, 0, 1, 0, $now)
                    """.trimIndent()
                )
            }
        }
    }
}
