package com.example.data

import kotlinx.coroutines.flow.Flow

interface MessageRepository {
    fun getMessagesForChatFlow(chatId: String): Flow<List<MessageEntity>>
    suspend fun getMessagesForChatDirect(chatId: String): List<MessageEntity>
    suspend fun getMessageById(id: String): MessageEntity?
    suspend fun insertMessage(message: MessageEntity)
    suspend fun insertMessages(messages: List<MessageEntity>)
    suspend fun updateMessage(message: MessageEntity)
    suspend fun deleteMessage(message: MessageEntity)
    suspend fun deleteMessages(messages: List<MessageEntity>)
    fun getPinnedMessagesForChatFlow(chatId: String): Flow<List<MessageEntity>>
    fun getAllPinnedMessagesFlow(): Flow<List<MessageEntity>>
    fun searchAllMessagesFlow(query: String): Flow<List<MessageEntity>>
    suspend fun getActiveRemindersDirect(currentTime: Long): List<MessageEntity>
    fun getAllMessagesWithRemindersFlow(): Flow<List<MessageEntity>>
}

class MessageRepositoryImpl(private val messageDao: MessageDao) : MessageRepository {
    override fun getMessagesForChatFlow(chatId: String): Flow<List<MessageEntity>> =
        messageDao.getMessagesForChatFlow(chatId)
    override suspend fun getMessagesForChatDirect(chatId: String): List<MessageEntity> =
        messageDao.getMessagesForChatDirect(chatId)
    override suspend fun getMessageById(id: String): MessageEntity? =
        messageDao.getMessageById(id)
    override suspend fun insertMessage(message: MessageEntity) = messageDao.insertMessage(message)
    override suspend fun insertMessages(messages: List<MessageEntity>) =
        messageDao.insertMessages(messages)
    override suspend fun updateMessage(message: MessageEntity) = messageDao.updateMessage(message)
    override suspend fun deleteMessage(message: MessageEntity) = messageDao.deleteMessage(message)
    override suspend fun deleteMessages(messages: List<MessageEntity>) =
        messageDao.deleteMessages(messages)
    override fun getPinnedMessagesForChatFlow(chatId: String): Flow<List<MessageEntity>> =
        messageDao.getPinnedMessagesForChatFlow(chatId)
    override fun getAllPinnedMessagesFlow(): Flow<List<MessageEntity>> =
        messageDao.getAllPinnedMessagesFlow()

    override fun searchAllMessagesFlow(query: String): Flow<List<MessageEntity>> {
        // LIKE wildcard escape: \ pehle, phir % aur _ (DAO me ESCAPE '\\' hai).
        val escaped = query
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
        return messageDao.searchAllMessagesFlow(escaped)
    }

    override suspend fun getActiveRemindersDirect(currentTime: Long): List<MessageEntity> =
        messageDao.getActiveRemindersDirect(currentTime)
    override fun getAllMessagesWithRemindersFlow(): Flow<List<MessageEntity>> =
        messageDao.getAllMessagesWithRemindersFlow()
}
