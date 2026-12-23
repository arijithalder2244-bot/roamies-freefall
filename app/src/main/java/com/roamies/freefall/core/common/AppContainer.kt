package com.roamies.freefall.core.common

import android.content.Context
import com.roamies.freefall.core.ai.AiProviderRegistry
import com.roamies.freefall.core.ai.ConnectionTester
import com.roamies.freefall.core.database.RoamiesDatabase
import com.roamies.freefall.core.database.repository.ChatRepository
import com.roamies.freefall.core.database.repository.MemoryRepository
import com.roamies.freefall.core.database.repository.ProviderRepository
import com.roamies.freefall.core.database.repository.ReminderRepository
import com.roamies.freefall.core.database.repository.RoomChatRepository
import com.roamies.freefall.core.database.repository.RoomMemoryRepository
import com.roamies.freefall.core.database.repository.RoomProviderRepository
import com.roamies.freefall.core.database.repository.RoomReminderRepository
import com.roamies.freefall.core.database.repository.RoomSkillRepository
import com.roamies.freefall.core.database.repository.RoomUsageAndTaskRepository
import com.roamies.freefall.core.database.repository.SkillRepository
import com.roamies.freefall.core.database.repository.UsageAndTaskRepository
import com.roamies.freefall.core.datastore.PreferencesManager
import com.roamies.freefall.core.networking.HttpClientFactory
import com.roamies.freefall.core.safety.SafetyAuditSink
import com.roamies.freefall.core.safety.SafetyGate
import com.roamies.freefall.core.security.SecureCredentialVault
import com.roamies.freefall.service.voice.TextToSpeechManager
import okhttp3.OkHttpClient

/**
 * Lightweight manual dependency container (no Hilt/Kapt overhead for faster
 * cloud and phone-friendly builds).
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: RoamiesDatabase by lazy {
        RoamiesDatabase.getInstance(appContext)
    }

    val preferencesManager: PreferencesManager by lazy {
        PreferencesManager(appContext)
    }

    val credentialVault: SecureCredentialVault by lazy {
        SecureCredentialVault(appContext)
    }

    val httpClient: OkHttpClient by lazy {
        HttpClientFactory.createDefaultClient()
    }

    val aiProviderRegistry: AiProviderRegistry by lazy {
        AiProviderRegistry(
            httpClient = httpClient,
            credentialVault = credentialVault
        )
    }

    val connectionTester: ConnectionTester by lazy {
        ConnectionTester(
            httpClient = httpClient,
            credentialVault = credentialVault
        )
    }

    val textToSpeechManager: TextToSpeechManager by lazy {
        TextToSpeechManager(appContext)
    }

    val chatRepository: ChatRepository by lazy {
        RoomChatRepository(database.conversationDao(), database.messageDao())
    }

    val memoryRepository: MemoryRepository by lazy {
        RoomMemoryRepository(database.memoryDao())
    }

    val reminderRepository: ReminderRepository by lazy {
        RoomReminderRepository(database.reminderDao())
    }

    val skillRepository: SkillRepository by lazy {
        RoomSkillRepository(database.skillDao())
    }

    val usageAndTaskRepository: UsageAndTaskRepository by lazy {
        RoomUsageAndTaskRepository(database.usageLogDao(), database.taskRunDao())
    }

    val providerRepository: ProviderRepository by lazy {
        RoomProviderRepository(database.providerDao())
    }

    val safetyGate: SafetyGate by lazy {
        SafetyGate(
            auditSink = SafetyAuditSink { entry ->
                usageAndTaskRepository.recordTaskRun(entry)
            }
        )
    }
}
