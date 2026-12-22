package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chats")
data class ChatEntity(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val emojiIcon: String? = null,
    val imageIconPath: String? = null,
    val accentColor: String? = null,
    val description: String? = null,
    val isPrivate: Boolean = false,
    val remindersAllowed: Boolean = true,
    val showInWidget: Boolean = true,
    val position: Int = 0,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
