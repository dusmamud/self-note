package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY createdAt ASC")
    fun getMessagesForChatFlow(chatId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY createdAt ASC")
    suspend fun getMessagesForChatDirect(chatId: String): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE id = :id LIMIT 1")
    suspend fun getMessageById(id: String): MessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMessages(messages: List<MessageEntity>)

    @Update
    suspend fun updateMessage(message: MessageEntity)

    @Delete
    suspend fun deleteMessage(message: MessageEntity)

    @Delete
    suspend fun deleteMessages(messages: List<MessageEntity>)

    @Query("SELECT * FROM messages WHERE chatId = :chatId AND isPinned = 1 ORDER BY createdAt DESC")
    fun getPinnedMessagesForChatFlow(chatId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE isPinned = 1 ORDER BY createdAt DESC")
    fun getAllPinnedMessagesFlow(): Flow<List<MessageEntity>>

    // :query repository me escape hota hai (%, _ aur \ ke aage \), isliye ESCAPE zaroori hai.
    @Query("SELECT * FROM messages WHERE text LIKE '%' || :query || '%' ESCAPE '\\' OR attachmentFileName LIKE '%' || :query || '%' ESCAPE '\\' ORDER BY createdAt DESC")
    fun searchAllMessagesFlow(query: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE reminderAt IS NOT NULL AND reminderAt > :currentTime ORDER BY reminderAt ASC")
    suspend fun getActiveRemindersDirect(currentTime: Long): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE reminderAt IS NOT NULL ORDER BY reminderAt ASC")
    fun getAllMessagesWithRemindersFlow(): Flow<List<MessageEntity>>
}
