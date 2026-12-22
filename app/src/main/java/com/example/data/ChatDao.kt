package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chats ORDER BY isPinned DESC, position ASC, updatedAt DESC")
    fun getAllChatsFlow(): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats ORDER BY position ASC, updatedAt DESC")
    suspend fun getAllChatsDirect(): List<ChatEntity>

    @Query("SELECT * FROM chats WHERE id = :id LIMIT 1")
    suspend fun getChatById(id: String): ChatEntity?

    @Query("SELECT * FROM chats WHERE id = :id LIMIT 1")
    fun getChatFlow(id: String): Flow<ChatEntity?>

    @Query("SELECT MAX(position) FROM chats")
    suspend fun getMaxPosition(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChat(chat: ChatEntity)

    /** Import ke liye ABORT: existing row kabhi overwrite nahi hogi. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertChats(chats: List<ChatEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMessagesForImport(messages: List<MessageEntity>)

    /** Backup import ek transaction me; kuch fail ho to poora rollback. */
    @Transaction
    suspend fun insertBackup(chats: List<ChatEntity>, messages: List<MessageEntity>) {
        insertChats(chats)
        insertMessagesForImport(messages)
    }

    @Update
    suspend fun updateChat(chat: ChatEntity)

    @Delete
    suspend fun deleteChat(chat: ChatEntity)

    @Transaction
    suspend fun updateChatPositions(chats: List<ChatEntity>) {
        chats.forEach { chat -> updateChat(chat) }
    }
}
