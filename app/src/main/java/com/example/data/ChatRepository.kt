package com.example.data

import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun getAllChatsFlow(): Flow<List<ChatEntity>>
    suspend fun getAllChatsDirect(): List<ChatEntity>
    suspend fun getChatById(id: String): ChatEntity?
    fun getChatFlow(id: String): Flow<ChatEntity?>
    suspend fun getMaxPosition(): Int?
    suspend fun insertChat(chat: ChatEntity)
    suspend fun insertBackup(chats: List<ChatEntity>, messages: List<MessageEntity>)
    suspend fun updateChat(chat: ChatEntity)
    suspend fun deleteChat(chat: ChatEntity)
    suspend fun updateChatPositions(chats: List<ChatEntity>)
}

class ChatRepositoryImpl(private val chatDao: ChatDao) : ChatRepository {
    override fun getAllChatsFlow(): Flow<List<ChatEntity>> = chatDao.getAllChatsFlow()
    override suspend fun getAllChatsDirect(): List<ChatEntity> = chatDao.getAllChatsDirect()
    override suspend fun getChatById(id: String): ChatEntity? = chatDao.getChatById(id)
    override fun getChatFlow(id: String): Flow<ChatEntity?> = chatDao.getChatFlow(id)
    override suspend fun getMaxPosition(): Int? = chatDao.getMaxPosition()
    override suspend fun insertChat(chat: ChatEntity) = chatDao.insertChat(chat)
    override suspend fun insertBackup(chats: List<ChatEntity>, messages: List<MessageEntity>) =
        chatDao.insertBackup(chats, messages)
    override suspend fun updateChat(chat: ChatEntity) = chatDao.updateChat(chat)
    override suspend fun deleteChat(chat: ChatEntity) = chatDao.deleteChat(chat)
    override suspend fun updateChatPositions(chats: List<ChatEntity>) =
        chatDao.updateChatPositions(chats)
}
