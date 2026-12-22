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
import com.example.utils.FileHelper
import com.example.utils.ReminderManager
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * version 1 = purana plain JSON (sirf chats/messages, file nahi).
 * version 2 = ZIP: backup.json + files/<messageId>/<name> + topics/<chatId>/<name>,
 * JSON ke andar attachmentPath/imageIconPath zip-relative path hota hai.
 * Purane JSON me version field nahi hai, isliye default 1.
 */
class BackupModel(
    val version: Int = 1,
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
            val position = (chatRepository.getMaxPosition() ?: -1) + 1
            chatRepository.insertChat(
                ChatEntity(
                    title = title,
                    emojiIcon = emoji,
                    accentColor = accentColor,
                    position = position
                )
            )
        }
    }

    fun updateChat(chat: ChatEntity) {
        viewModelScope.launch {
            chatRepository.updateChat(chat.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun createOrUpdateChat(chat: ChatEntity) {
        viewModelScope.launch {
            val existing = chatRepository.getChatById(chat.id)
            val toSave = if (existing == null) {
                // Naya topic hamesha list ke end me; UI ka default position 0
                // purane topics se takrata tha.
                chat.copy(
                    position = (chatRepository.getMaxPosition() ?: -1) + 1,
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                chat.copy(updatedAt = System.currentTimeMillis())
            }
            chatRepository.insertChat(toSave)
        }
    }

    /**
     * Topic delete: pehle reminders cancel, attachment + avatar files
     * (sirf app filesDir ke andar wali), phir DB rows. FK CASCADE se
     * messages waise bhi chat ke saath delete hote hain.
     */
    fun deleteChat(chat: ChatEntity, context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val messages = messageRepository.getMessagesForChatDirect(chat.id)
                val reminderManager = ReminderManager(appContext)
                messages.forEach { msg ->
                    reminderManager.cancelReminder(msg.id)
                    FileHelper.deleteFileInsideAppStorage(appContext, msg.attachmentPath)
                }
                FileHelper.deleteFileInsideAppStorage(appContext, chat.imageIconPath)
                messageRepository.deleteMessages(messages)
                chatRepository.deleteChat(chat)
            } catch (e: Exception) {
                Log.e("ChatsViewModel", "deleteChat failed", e)
            }
        }
    }

    fun togglePinChat(chat: ChatEntity) {
        viewModelScope.launch {
            chatRepository.updateChat(
                chat.copy(isPinned = !chat.isPinned, updatedAt = System.currentTimeMillis())
            )
        }
    }

    fun moveChatUp(chat: ChatEntity) = moveChat(chat, -1)

    fun moveChatDown(chat: ChatEntity) = moveChat(chat, +1)

    private fun moveChat(chat: ChatEntity, delta: Int) {
        viewModelScope.launch {
            val chats = chatRepository.getAllChatsDirect().toMutableList()
            val index = chats.indexOfFirst { it.id == chat.id }
            val target = index + delta
            if (index == -1 || target !in chats.indices) return@launch
            val moved = chats.removeAt(index)
            chats.add(target, moved)
            // Positions normalize karke ek transaction me likho — duplicate
            // position par bhi move asal me hota hai.
            chatRepository.updateChatPositions(
                chats.mapIndexed { i, c -> c.copy(position = i) }
            )
        }
    }

    fun reorderChats(newOrderList: List<ChatEntity>) {
        viewModelScope.launch {
            chatRepository.updateChatPositions(
                newOrderList.mapIndexed { index, chat -> chat.copy(position = index) }
            )
        }
    }

    fun getMessagesFlow(chatId: String): Flow<List<MessageEntity>> {
        return messageRepository.getMessagesForChatFlow(chatId)
    }

    // ------------------------------------------------------------------
    // Backup export (ZIP, version 2)
    // ------------------------------------------------------------------

    suspend fun exportBackup(outputStream: OutputStream?): Boolean =
        withContext(Dispatchers.IO) {
            if (outputStream == null) return@withContext false
            try {
                val chats = chatRepository.getAllChatsDirect()
                val messages = mutableListOf<MessageEntity>()
                for (c in chats) {
                    messages.addAll(messageRepository.getMessagesForChatDirect(c.id))
                }

                // entryName -> asal file. Missing file par path null, export fail nahi.
                val zipFiles = LinkedHashMap<String, File>()

                val exportChats = chats.map { chat ->
                    val avatar = chat.imageIconPath?.let { File(it) }
                    if (avatar != null && avatar.isFile) {
                        val entry = "topics/${safeSegment(chat.id)}/" +
                            FileHelper.sanitizeFileName(avatar.name, "avatar")
                        zipFiles[entry] = avatar
                        chat.copy(imageIconPath = entry)
                    } else {
                        chat.copy(imageIconPath = null)
                    }
                }

                val exportMessages = messages.map { msg ->
                    val attachment = msg.attachmentPath?.let { File(it) }
                    if (attachment != null && attachment.isFile) {
                        val safeName = FileHelper.sanitizeFileName(
                            msg.attachmentFileName ?: attachment.name, "file"
                        )
                        val entry = "files/${safeSegment(msg.id)}/$safeName"
                        zipFiles[entry] = attachment
                        msg.copy(
                            attachmentPath = entry,
                            // Display name asal wala rakho; safe naam sirf zip entry ka hai.
                            attachmentFileName = msg.attachmentFileName ?: safeName,
                            attachmentFileSize = attachment.length()
                        )
                    } else {
                        msg.copy(attachmentPath = null)
                    }
                }

                val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
                val json = moshi.adapter(BackupModel::class.java).toJson(
                    BackupModel(version = 2, chats = exportChats, messages = exportMessages)
                )

                ZipOutputStream(BufferedOutputStream(outputStream)).use { zip ->
                    zip.putNextEntry(ZipEntry("backup.json"))
                    zip.write(json.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                    for ((entryName, file) in zipFiles) {
                        zip.putNextEntry(ZipEntry(entryName))
                        FileInputStream(file).use { input -> input.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
                true
            } catch (e: Exception) {
                Log.e("ChatsViewModel", "Export failed", e)
                false
            }
        }

    // ------------------------------------------------------------------
    // Backup import (ZIP v2 + purana plain JSON v1)
    // ------------------------------------------------------------------

    suspend fun importBackup(context: Context, uri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            var stagingDir: File? = null
            val finalFiles = mutableListOf<File>()
            try {
                val rawInput = appContext.contentResolver.openInputStream(uri)
                    ?: return@withContext false
                val input = BufferedInputStream(rawInput)

                val isZip = isZipStream(input)
                val backup: BackupModel
                // zip entry name -> staging file
                val stagedFiles = HashMap<String, File>()

                if (isZip) {
                    stagingDir = File(
                        appContext.filesDir,
                        "import_staging/${UUID.randomUUID()}"
                    ).apply { mkdirs() }
                    val jsonText = extractZip(input, stagingDir, stagedFiles)
                        ?: return@withContext false
                    backup = parseBackup(jsonText) ?: return@withContext false
                } else {
                    val jsonText = readLimitedText(input, MAX_JSON_BYTES)
                        ?: return@withContext false
                    backup = parseBackup(jsonText) ?: return@withContext false
                }
                input.close()

                if (!validateBackup(backup)) return@withContext false

                // Hamesha naye UUID: import kabhi existing data overwrite nahi karega.
                val chatIdMap = HashMap<String, String>()
                val messageIdMap = HashMap<String, String>()
                backup.chats.forEach { chatIdMap[it.id] = UUID.randomUUID().toString() }
                backup.messages.forEach { messageIdMap[it.id] = UUID.randomUUID().toString() }

                val basePosition = (chatRepository.getMaxPosition() ?: -1) + 1
                val sortedChats = backup.chats.sortedBy { it.position }

                val newChats = sortedChats.mapIndexed { index, chat ->
                    val newId = chatIdMap.getValue(chat.id)
                    val avatarPath = if (isZip) {
                        moveStagedFile(
                            appContext, stagedFiles, chat.imageIconPath,
                            destDir = "topics",
                            destName = "topic_${newId}_" +
                                FileHelper.sanitizeFileName(
                                    chat.imageIconPath?.substringAfterLast('/'), "avatar"
                                ),
                            finalFiles = finalFiles
                        )
                    } else {
                        null // plain JSON ka path dusre phone ka hai, bekaar hai
                    }
                    chat.copy(
                        id = newId,
                        title = chat.title.trim(),
                        imageIconPath = avatarPath,
                        position = basePosition + index
                    )
                }

                val newMessages = backup.messages.mapNotNull { msg ->
                    val newChatId = chatIdMap[msg.chatId] ?: return@mapNotNull null
                    val newId = messageIdMap.getValue(msg.id)
                    val attachmentPath = if (isZip) {
                        moveStagedFile(
                            appContext, stagedFiles, msg.attachmentPath,
                            destDir = "attachments",
                            destName = "file_${newId}_" +
                                FileHelper.sanitizeFileName(
                                    msg.attachmentFileName
                                        ?: msg.attachmentPath?.substringAfterLast('/'),
                                    "file"
                                ),
                            finalFiles = finalFiles
                        )
                    } else {
                        null // fileName rakha jata hai, path null
                    }
                    msg.copy(
                        id = newId,
                        chatId = newChatId,
                        attachmentPath = attachmentPath,
                        attachmentFileName = msg.attachmentFileName,
                        replyToMessageId = msg.replyToMessageId?.let { messageIdMap[it] }
                    )
                }

                // Ek transaction: fail ho to aadha import DB me nahi jayega.
                chatRepository.insertBackup(newChats, newMessages)

                // Future reminders dobara schedule; private ka text generic.
                val reminderManager = ReminderManager(appContext)
                val now = System.currentTimeMillis()
                val chatById = newChats.associateBy { it.id }
                newMessages.forEach { msg ->
                    val reminderAt = msg.reminderAt ?: return@forEach
                    if (reminderAt <= now) return@forEach
                    val chat = chatById[msg.chatId] ?: return@forEach
                    if (!chat.remindersAllowed) return@forEach
                    reminderManager.scheduleReminder(
                        chatId = msg.chatId,
                        chatName = if (chat.isPrivate) "Self Notes Reminder" else chat.title,
                        messageId = msg.id,
                        messageText = if (chat.isPrivate) {
                            "You have a note reminder."
                        } else {
                            msg.text ?: msg.attachmentFileName ?: "Attachment note"
                        },
                        timeMs = reminderAt
                    )
                }
                true
            } catch (e: Exception) {
                Log.e("ChatsViewModel", "Import failed", e)
                // Fail par extracted final files saaf karo.
                finalFiles.forEach { if (it.exists()) it.delete() }
                false
            } finally {
                stagingDir?.deleteRecursively()
            }
        }

    private fun isZipStream(input: BufferedInputStream): Boolean {
        input.mark(4)
        val magic = ByteArray(4)
        var read = 0
        while (read < 4) {
            val n = input.read(magic, read, 4 - read)
            if (n == -1) break
            read += n
        }
        input.reset()
        return read == 4 &&
            magic[0] == 'P'.code.toByte() && magic[1] == 'K'.code.toByte() &&
            magic[2] == 3.toByte() && magic[3] == 4.toByte()
    }

    /**
     * ZIP ko staging me extract karta hai. Zip-slip check, per-file 200MB,
     * total 500MB, entry count limit. backup.json ka text return karta hai,
     * koi bhi gadbad par null.
     */
    private fun extractZip(
        input: InputStream,
        stagingDir: File,
        stagedFiles: MutableMap<String, File>
    ): String? {
        var backupJson: String? = null
        var totalBytes = 0L
        var entryCount = 0
        val stagingCanonical = stagingDir.canonicalFile

        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entryCount++
                if (entryCount > MAX_ZIP_ENTRIES) return null
                val name = entry.name.replace('\\', '/')
                if (entry.isDirectory) {
                    zip.closeEntry()
                    continue
                }
                // Sirf expected entries; baaki ignore nahi, reject — saaf backup hi chalega.
                val isBackupJson = name == "backup.json"
                val isAttachment = name.startsWith("files/") || name.startsWith("topics/")
                if (!isBackupJson && !isAttachment) return null
                if (stagedFiles.containsKey(name) || (isBackupJson && backupJson != null)) {
                    return null // duplicate entry
                }

                if (isBackupJson) {
                    val bytes = readLimitedBytes(zip, MAX_JSON_BYTES) ?: return null
                    totalBytes += bytes.size
                    if (totalBytes > MAX_TOTAL_IMPORT_BYTES) return null
                    backupJson = String(bytes, Charsets.UTF_8)
                } else {
                    val dest = File(stagingDir, name)
                    // Zip-slip: canonical path staging ke andar hi hona chahiye.
                    if (!dest.canonicalFile.path.startsWith(
                            stagingCanonical.path + File.separator
                        )
                    ) {
                        return null
                    }
                    dest.parentFile?.mkdirs()
                    var fileBytes = 0L
                    FileOutputStream(dest).use { out ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = zip.read(buffer)
                            if (read == -1) break
                            fileBytes += read
                            totalBytes += read
                            if (fileBytes > FileHelper.MAX_ATTACHMENT_BYTES ||
                                totalBytes > MAX_TOTAL_IMPORT_BYTES
                            ) {
                                out.close()
                                dest.delete()
                                return null
                            }
                            out.write(buffer, 0, read)
                        }
                    }
                    stagedFiles[name] = dest
                }
                zip.closeEntry()
            }
        }
        return backupJson
    }

    private fun readLimitedBytes(input: InputStream, maxBytes: Long): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun readLimitedText(input: InputStream, maxBytes: Long): String? {
        val bytes = readLimitedBytes(input, maxBytes) ?: return null
        return String(bytes, Charsets.UTF_8)
    }

    private fun parseBackup(json: String): BackupModel? {
        return try {
            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            moshi.adapter(BackupModel::class.java).fromJson(json)
        } catch (e: Exception) {
            Log.e("ChatsViewModel", "Backup JSON parse failed", e)
            null
        }
    }

    private fun validateBackup(backup: BackupModel): Boolean {
        if (backup.version !in 1..2) return false
        if (backup.chats.size > MAX_IMPORT_CHATS) return false
        if (backup.messages.size > MAX_IMPORT_MESSAGES) return false
        // Duplicate purane ID par remap ambiguous hoga.
        if (backup.chats.map { it.id }.toSet().size != backup.chats.size) return false
        if (backup.messages.map { it.id }.toSet().size != backup.messages.size) return false

        val now = System.currentTimeMillis()
        val minTime = 946_684_800_000L // 2000-01-01
        val maxTime = now + 24L * 60 * 60 * 1000 // 1 din clock skew

        for (chat in backup.chats) {
            if (chat.id.isBlank() || chat.id.length > 128) return false
            if (chat.title.isBlank() || chat.title.length > 200) return false
            if ((chat.description?.length ?: 0) > 2000) return false
            if ((chat.emojiIcon?.length ?: 0) > 32) return false
            if ((chat.accentColor?.length ?: 0) > 32) return false
            if (chat.createdAt !in minTime..maxTime) return false
            if (chat.updatedAt !in minTime..maxTime) return false
        }
        for (msg in backup.messages) {
            if (msg.id.isBlank() || msg.id.length > 128) return false
            if (msg.side !in ALLOWED_SIDES) return false
            if (msg.type !in ALLOWED_TYPES) return false
            if ((msg.text?.length ?: 0) > 100_000) return false
            if ((msg.attachmentFileName?.length ?: 0) > 255) return false
            if ((msg.attachmentMimeType?.length ?: 0) > 128) return false
            val size = msg.attachmentFileSize
            if (size != null && (size < 0 || size > FileHelper.MAX_ATTACHMENT_BYTES)) {
                return false
            }
            val duration = msg.audioDurationMs
            if (duration != null && (duration < 0 || duration > 24L * 60 * 60 * 1000)) {
                return false
            }
            if (msg.createdAt !in minTime..maxTime) return false
            if (msg.updatedAt !in minTime..maxTime) return false
            val reminder = msg.reminderAt
            if (reminder != null && reminder > now + 10L * 365 * 24 * 60 * 60 * 1000) {
                return false
            }
        }
        return true
    }

    /**
     * Staging file ko final jagah copy karta hai. Entry missing ho to
     * null (path null ho jayega, import fail nahi hoga).
     */
    private fun moveStagedFile(
        context: Context,
        stagedFiles: Map<String, File>,
        entryName: String?,
        destDir: String,
        destName: String,
        finalFiles: MutableList<File>
    ): String? {
        if (entryName.isNullOrBlank()) return null
        val staged = stagedFiles[entryName.replace('\\', '/')] ?: return null
        if (!staged.isFile) return null
        val dir = File(context.filesDir, destDir).apply { mkdirs() }
        val dest = File(dir, FileHelper.sanitizeFileName(destName, "file"))
        finalFiles.add(dest) // copy fail ho to cleanup list me pehle se ho
        FileInputStream(staged).use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }
        return dest.absolutePath
    }

    private fun safeSegment(id: String): String =
        id.replace(Regex("[^A-Za-z0-9._-]"), "_").take(128).ifEmpty { "id" }

    private companion object {
        const val MAX_JSON_BYTES: Long = 50L * 1024 * 1024
        const val MAX_TOTAL_IMPORT_BYTES: Long = 500L * 1024 * 1024
        const val MAX_ZIP_ENTRIES = 10_000
        const val MAX_IMPORT_CHATS = 5_000
        const val MAX_IMPORT_MESSAGES = 100_000
        val ALLOWED_SIDES = setOf("LEFT", "RIGHT")
        val ALLOWED_TYPES = setOf("TEXT", "IMAGE", "VIDEO", "AUDIO", "FILE", "MARKDOWN")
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
