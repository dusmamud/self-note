package com.example.ui.screens.thread

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.utils.AudioPlayer
import com.example.utils.AudioRecorder
import com.example.utils.ReminderManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

class ThreadViewModel(
    private val chatRepository: ChatRepository,
    private val messageRepository: MessageRepository,
    private val context: Context,
    val preferencesManager: PreferencesManager
) : ViewModel() {

    val audioRecorder = AudioRecorder(context)
    val audioPlayer = AudioPlayer(context)
    private val reminderManager = ReminderManager(context)

    private val _chatId = MutableStateFlow<String?>(null)
    val chatId: StateFlow<String?> = _chatId

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val currentChat: StateFlow<ChatEntity?> = _chatId.flatMapLatest { id ->
        if (id == null) flowOf<ChatEntity?>(null)
        else flow { emit(chatRepository.getChatById(id)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<MessageEntity>> = _chatId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList())
        else messageRepository.getMessagesForChatFlow(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive

    val filteredMessages: StateFlow<List<MessageEntity>> = combine(messages, searchQuery, _isSearchActive) { list, query, active ->
        if (!active || query.isEmpty()) list
        else list.filter { it.text?.contains(query, ignoreCase = true) == true || it.attachmentFileName?.contains(query, ignoreCase = true) == true }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pinnedMessages: StateFlow<List<MessageEntity>> = messages.map { list ->
        list.filter { it.isPinned }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isMultiSelectMode = MutableStateFlow(false)
    val isMultiSelectMode: StateFlow<Boolean> = _isMultiSelectMode

    private val _selectedMessageIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedMessageIds: StateFlow<Set<String>> = _selectedMessageIds

    private val _replyMessage = MutableStateFlow<MessageEntity?>(null)
    val replyMessage: StateFlow<MessageEntity?> = _replyMessage

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording

    private val _recordingDurationSeconds = MutableStateFlow(0)
    val recordingDurationSeconds: StateFlow<Int> = _recordingDurationSeconds

    private var recordingJob: Job? = null
    private var recordFile: File? = null

    fun setChatId(id: String) {
        _chatId.value = id
    }

    fun toggleSearch() {
        _isSearchActive.value = !_isSearchActive.value
        if (!_isSearchActive.value) {
            _searchQuery.value = ""
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleMultiSelect() {
        _isMultiSelectMode.value = !_isMultiSelectMode.value
        if (!_isMultiSelectMode.value) {
            _selectedMessageIds.value = emptySet()
        }
    }

    fun toggleMessageSelected(messageId: String) {
        val current = _selectedMessageIds.value.toMutableSet()
        if (current.contains(messageId)) {
            current.remove(messageId)
        } else {
            current.add(messageId)
        }
        _selectedMessageIds.value = current
        _isMultiSelectMode.value = current.isNotEmpty()
    }

    fun clearSelections() {
        _selectedMessageIds.value = emptySet()
        _isMultiSelectMode.value = false
    }

    fun setReplyTo(message: MessageEntity?) {
        _replyMessage.value = message
    }

    fun sendMessage(
        text: String?,
        side: String,
        type: String = "TEXT",
        attachmentPath: String? = null,
        attachmentMimeType: String? = null,
        attachmentFileName: String? = null,
        attachmentFileSize: Long? = null,
        audioDurationMs: Long? = null
    ) {
        val activeChatId = _chatId.value ?: return
        viewModelScope.launch {
            val message = MessageEntity(
                chatId = activeChatId,
                side = side,
                type = type,
                text = text,
                attachmentPath = attachmentPath,
                attachmentMimeType = attachmentMimeType,
                attachmentFileName = attachmentFileName,
                attachmentFileSize = attachmentFileSize,
                audioDurationMs = audioDurationMs,
                replyToMessageId = _replyMessage.value?.id
            )
            messageRepository.insertMessage(message)
            _replyMessage.value = null

            currentChat.value?.let { chat ->
                chatRepository.updateChat(chat.copy(updatedAt = System.currentTimeMillis()))
            }
        }
    }

    fun togglePinMessage(message: MessageEntity) {
        viewModelScope.launch {
            messageRepository.updateMessage(message.copy(isPinned = !message.isPinned))
        }
    }

    fun setReminder(message: MessageEntity, timeMs: Long) {
        viewModelScope.launch {
            messageRepository.updateMessage(message.copy(reminderAt = timeMs))
            val chatName = currentChat.value?.title ?: "Chat"
            val textPreview = message.text ?: message.attachmentFileName ?: "Attachment note"
            reminderManager.scheduleReminder(
                chatId = message.chatId,
                chatName = chatName,
                messageId = message.id,
                messageText = textPreview,
                timeMs = timeMs
            )
        }
    }

    fun deleteMessage(message: MessageEntity) {
        viewModelScope.launch {
            messageRepository.deleteMessage(message)
            reminderManager.cancelReminder(message.id)
            if (message.type == "AUDIO" || message.attachmentPath != null) {
                val file = File(message.attachmentPath ?: "")
                if (file.exists()) file.delete()
            }
        }
    }

    fun deleteSelectedMessages() {
        val selectedIds = _selectedMessageIds.value
        if (selectedIds.isEmpty()) return
        viewModelScope.launch {
            val msgsToDelete = messages.value.filter { selectedIds.contains(it.id) }
            messageRepository.deleteMessages(msgsToDelete)
            msgsToDelete.forEach {
                reminderManager.cancelReminder(it.id)
                if (it.attachmentPath != null) {
                    val file = File(it.attachmentPath)
                    if (file.exists()) file.delete()
                }
            }
            clearSelections()
        }
    }

    fun pinSelectedMessages() {
        val selectedIds = _selectedMessageIds.value
        if (selectedIds.isEmpty()) return
        viewModelScope.launch {
            messages.value.filter { selectedIds.contains(it.id) }.forEach {
                messageRepository.updateMessage(it.copy(isPinned = !it.isPinned))
            }
            clearSelections()
        }
    }

    fun clearChat() {
        val activeChatId = _chatId.value ?: return
        viewModelScope.launch {
            val list = messages.value
            messageRepository.deleteMessages(list)
            list.forEach {
                reminderManager.cancelReminder(it.id)
                if (it.attachmentPath != null) {
                    val file = File(it.attachmentPath)
                    if (file.exists()) file.delete()
                }
            }
        }
    }

    fun copySelectedMessagesText(context: Context) {
        val selectedIds = _selectedMessageIds.value
        if (selectedIds.isEmpty()) return
        val copiedText = messages.value
            .filter { selectedIds.contains(it.id) && it.text != null }
            .sortedBy { it.createdAt }
            .joinToString("\n") { "[${it.side}] ${it.text}" }

        if (copiedText.isNotEmpty()) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Copied Messages", copiedText)
            clipboard.setPrimaryClip(clip)
        }
        clearSelections()
    }

    fun shareSelectedMessages(context: Context) {
        val selectedIds = _selectedMessageIds.value
        if (selectedIds.isEmpty()) return
        val itemsToSend = messages.value.filter { selectedIds.contains(it.id) }.sortedBy { it.createdAt }

        val shareIntent = Intent().apply {
            action = Intent.ACTION_SEND_MULTIPLE
            type = "*/*"
        }

        val uris = ArrayList<Uri>()
        val textBuilder = java.lang.StringBuilder()

        itemsToSend.forEach { msg ->
            if (msg.text != null) {
                textBuilder.append("[${msg.side}] ${msg.text}\n")
            }
            if (msg.attachmentPath != null) {
                val file = File(msg.attachmentPath)
                if (file.exists()) {
                    try {
                        val uri = FileProvider.getUriForFile(
                            context,
                            "com.aistudio.selfnotes.pqlxtw.fileprovider",
                            file
                        )
                        uris.add(uri)
                    } catch (e: Exception) {
                        Log.e("ThreadViewModel", "Failed to share file uri", e)
                    }
                }
            }
        }

        if (textBuilder.isNotEmpty()) {
            shareIntent.putExtra(Intent.EXTRA_TEXT, textBuilder.toString())
        }

        if (uris.isNotEmpty()) {
            shareIntent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } else {
            shareIntent.action = Intent.ACTION_SEND
            shareIntent.type = "text/plain"
        }

        val chooser = Intent.createChooser(shareIntent, "Share Self Notes")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        clearSelections()
    }

    fun startRecordingVoice() {
        val attachmentsDir = File(context.filesDir, "attachments")
        if (!attachmentsDir.exists()) {
            attachmentsDir.mkdirs()
        }
        val file = File(attachmentsDir, "voice_record_${System.currentTimeMillis()}.m4a")
        recordFile = file

        _isRecording.value = true
        _recordingDurationSeconds.value = 0
        audioRecorder.startRecording(file)

        recordingJob = viewModelScope.launch {
            while (_isRecording.value) {
                delay(1000)
                _recordingDurationSeconds.value += 1
            }
        }
    }

    fun stopRecordingVoiceAndSend(side: String) {
        _isRecording.value = false
        recordingJob?.cancel()
        recordingJob = null

        val file = audioRecorder.stopRecording()
        val durationMs = _recordingDurationSeconds.value * 1000L
        if (file != null && file.exists() && file.length() > 0 && durationMs > 0) {
            sendMessage(
                text = null,
                side = side,
                type = "AUDIO",
                attachmentPath = file.absolutePath,
                attachmentMimeType = "audio/mp4",
                attachmentFileName = file.name,
                attachmentFileSize = file.length(),
                audioDurationMs = durationMs
            )
        } else {
            file?.delete()
        }
        recordFile = null
    }

    fun cancelRecordingVoice() {
        _isRecording.value = false
        recordingJob?.cancel()
        recordingJob = null
        audioRecorder.cancelRecording()
        recordFile = null
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.stop()
    }
}

class ThreadViewModelFactory(
    private val chatRepository: ChatRepository,
    private val messageRepository: MessageRepository,
    private val context: Context,
    private val preferencesManager: PreferencesManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ThreadViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ThreadViewModel(chatRepository, messageRepository, context, preferencesManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
