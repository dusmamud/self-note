package com.example.ui.screens.chatlist

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ChatEntity
import com.example.data.ChatRepository
import com.example.data.MessageEntity
import com.example.data.MessageRepository
import com.example.data.PreferencesManager
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream

class BackupModel(
    val chats: List<ChatEntity>,
    val messages: List<MessageEntity>
)

class ChatsViewModel(
    private val chatRepository: ChatRepository,
    private val messageRepository: MessageRepository,
    val preferencesManager: PreferencesManager
) : ViewModel() {

    val allChats: StateFlow<List<ChatEntity>> = chatRepository.getAllChatsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isReorderMode = MutableStateFlow(false)
    val isReorderMode: StateFlow<Boolean> = _isReorderMode

    fun toggleReorderMode() {
        _isReorderMode.value = !_isReorderMode.value
    }

    fun createChat(title: String, emoji: String? = null, accentColor: String? = null) {
        viewModelScope.launch {
            val position = chatRepository.getAllChatsDirect().size
            val chat = ChatEntity(
                title = title,
                emojiIcon = emoji,
                accentColor = accentColor,
                position = position
            )
            chatRepository.insertChat(chat)
        }
    }

    fun updateChat(chat: ChatEntity) {
        viewModelScope.launch {
            chatRepository.updateChat(chat.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun createOrUpdateChat(chat: ChatEntity) {
        viewModelScope.launch {
            chatRepository.insertChat(chat.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteChat(chat: ChatEntity) {
        viewModelScope.launch {
            val messages = messageRepository.getMessagesForChatDirect(chat.id)
            messageRepository.deleteMessages(messages)
            chatRepository.deleteChat(chat)
        }
    }

    fun togglePinChat(chat: ChatEntity) {
        viewModelScope.launch {
            chatRepository.updateChat(chat.copy(isPinned = !chat.isPinned, updatedAt = System.currentTimeMillis()))
        }
    }

    fun moveChatUp(chat: ChatEntity) {
        viewModelScope.launch {
            val chats = chatRepository.getAllChatsDirect()
            val index = chats.indexOfFirst { it.id == chat.id }
            if (index > 0) {
                val upperChat = chats[index - 1]
                val updatedThis = chat.copy(position = upperChat.position)
                val updatedUpper = upperChat.copy(position = chat.position)
                chatRepository.updateChat(updatedThis)
                chatRepository.updateChat(updatedUpper)
            }
        }
    }

    fun moveChatDown(chat: ChatEntity) {
        viewModelScope.launch {
            val chats = chatRepository.getAllChatsDirect()
            val index = chats.indexOfFirst { it.id == chat.id }
            if (index != -1 && index < chats.size - 1) {
                val lowerChat = chats[index + 1]
                val updatedThis = chat.copy(position = lowerChat.position)
                val updatedLower = lowerChat.copy(position = chat.position)
                chatRepository.updateChat(updatedThis)
                chatRepository.updateChat(updatedLower)
            }
        }
    }

    fun reorderChats(newOrderList: List<ChatEntity>) {
        viewModelScope.launch {
            val updatedList = newOrderList.mapIndexed { index, chat ->
                chat.copy(position = index)
            }
            chatRepository.updateChatPositions(updatedList)
        }
    }

    fun getMessagesFlow(chatId: String): Flow<List<MessageEntity>> {
        return messageRepository.getMessagesForChatFlow(chatId)
    }

    suspend fun exportBackup(outputStream: OutputStream?): Boolean = withContext(Dispatchers.IO) {
        if (outputStream == null) return@withContext false
        try {
            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val adapter = moshi.adapter(BackupModel::class.java)

            val chats = chatRepository.getAllChatsDirect()
            val messages = mutableListOf<MessageEntity>()
            for (c in chats) {
                messages.addAll(messageRepository.getMessagesForChatDirect(c.id))
            }
            val backup = BackupModel(chats, messages)
            val json = adapter.toJson(backup)
            outputStream.use { os ->
                os.write(json.toByteArray())
            }
            true
        } catch (e: Exception) {
            Log.e("ChatsViewModel", "Export failed", e)
            false
        }
    }

    suspend fun importBackup(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val contentResolver = context.contentResolver
            val inputStream = contentResolver.openInputStream(uri) ?: return@withContext false
            val reader = BufferedReader(InputStreamReader(inputStream))
            val json = reader.use { it.readText() }

            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val adapter = moshi.adapter(BackupModel::class.java)
            val backup = adapter.fromJson(json)

            if (backup != null) {
                for (chat in backup.chats) {
                    chatRepository.insertChat(chat)
                }
                for (msg in backup.messages) {
                    messageRepository.insertMessage(msg)
                }
                true
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e("ChatsViewModel", "Import failed", e)
            false
        }
    }
}

class ChatsViewModelFactory(
    private val chatRepository: ChatRepository,
    private val messageRepository: MessageRepository,
    private val preferencesManager: PreferencesManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChatsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ChatsViewModel(chatRepository, messageRepository, preferencesManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
