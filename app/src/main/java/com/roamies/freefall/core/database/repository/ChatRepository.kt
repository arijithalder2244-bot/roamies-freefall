package com.roamies.freefall.core.database.repository

import com.roamies.freefall.core.database.dao.ConversationDao
import com.roamies.freefall.core.database.dao.MessageDao
import com.roamies.freefall.core.database.entity.ConversationEntity
import com.roamies.freefall.core.database.entity.MessageEntity
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun observeRecentConversations(limit: Int = 60): Flow<List<ConversationEntity>>
    fun searchConversations(query: String): Flow<List<ConversationEntity>>
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>>
    suspend fun getConversation(id: String): ConversationEntity?
    suspend fun getLatestMessage(conversationId: String): MessageEntity?
    suspend fun saveConversation(conversation: ConversationEntity)
    suspend fun saveMessage(message: MessageEntity)
    suspend fun deleteMessage(id: String)
    suspend fun deleteMessagesFrom(conversationId: String, fromMs: Long)
    suspend fun deleteConversation(id: String)
    suspend fun deleteAllConversations()
}

class RoomChatRepository(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao
) : ChatRepository {
    override fun observeRecentConversations(limit: Int): Flow<List<ConversationEntity>> =
        conversationDao.observeRecent(limit)

    override fun searchConversations(query: String): Flow<List<ConversationEntity>> =
        conversationDao.searchByTitle(query)

    override fun observeMessages(conversationId: String): Flow<List<MessageEntity>> =
        messageDao.observeForConversation(conversationId)

    override suspend fun getConversation(id: String): ConversationEntity? =
        conversationDao.getById(id)

    override suspend fun getLatestMessage(conversationId: String): MessageEntity? =
        messageDao.getLatestForConversation(conversationId)

    override suspend fun saveConversation(conversation: ConversationEntity) {
        conversationDao.upsert(conversation)
    }

    override suspend fun saveMessage(message: MessageEntity) {
        messageDao.upsert(message)
        conversationDao.touch(message.conversationId, message.createdAtMs)
    }

    override suspend fun deleteMessage(id: String) {
        messageDao.deleteById(id)
    }

    override suspend fun deleteMessagesFrom(conversationId: String, fromMs: Long) {
        messageDao.deleteFromTimestamp(conversationId, fromMs)
    }

    override suspend fun deleteConversation(id: String) {
        conversationDao.deleteById(id)
    }

    override suspend fun deleteAllConversations() {
        conversationDao.deleteAll()
    }
}
