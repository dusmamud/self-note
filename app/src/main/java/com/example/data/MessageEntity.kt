package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatEntity::class,
            parentColumns = ["id"],
            childColumns = ["chatId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["chatId"])]
)
data class MessageEntity(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    val chatId: String,
    val side: String, // "LEFT" or "RIGHT"
    val type: String, // "TEXT", "IMAGE", "VIDEO", "AUDIO", "FILE", "MARKDOWN"
    val text: String? = null,
    val attachmentPath: String? = null,
    val attachmentMimeType: String? = null,
    val attachmentFileName: String? = null,
    val attachmentFileSize: Long? = null,
    val audioDurationMs: Long? = null,
    val replyToMessageId: String? = null,
    val isPinned: Boolean = false,
    val reminderAt: Long? = null,
    val isEdited: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
