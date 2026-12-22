package com.example.utils

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object FileHelper {
    const val MAX_ATTACHMENT_BYTES: Long = 200L * 1024 * 1024

    /**
     * URI ki file app ke attachments folder me copy karta hai.
     * Extension sanitize hoti hai, 200MB se badi file reject hoti hai
     * (stream count karke, partial file delete), aur asal copied size
     * return hota hai. IO dispatcher par call karna caller ki zimmedari hai.
     */
    fun copyUriToLocal(context: Context, uri: Uri): LocalFileMetadata? {
        var localFile: File? = null
        return try {
            val contentResolver = context.contentResolver
            val rawName = getFileName(context, uri) ?: "attachment_${UUID.randomUUID()}"
            val fileName = sanitizeFileName(rawName, "attachment")
            val mimeType = contentResolver.getType(uri)
                ?: getMimeTypeFromExtension(fileName)
                ?: "application/octet-stream"

            val declaredSize = getFileSize(context, uri)
            if (declaredSize != null && declaredSize > MAX_ATTACHMENT_BYTES) {
                Log.w("FileHelper", "Attachment too large: $declaredSize bytes")
                return null
            }

            val attachmentsDir = File(context.filesDir, "attachments")
            if (!attachmentsDir.exists() && !attachmentsDir.mkdirs()) return null

            val ext = sanitizeExtension(fileName)
            val suffix = if (ext.isNotEmpty()) ".$ext" else ""
            val dest = File(attachmentsDir, "file_${UUID.randomUUID()}$suffix")
            localFile = dest

            val input = contentResolver.openInputStream(uri) ?: return null
            var copied = 0L
            input.use { ins ->
                FileOutputStream(dest).use { out ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = ins.read(buffer)
                        if (read == -1) break
                        copied += read
                        if (copied > MAX_ATTACHMENT_BYTES) {
                            throw IllegalStateException("Attachment exceeds 200MB limit")
                        }
                        out.write(buffer, 0, read)
                    }
                    out.flush()
                }
            }

            LocalFileMetadata(
                absolutePath = dest.absolutePath,
                fileName = fileName,
                fileSize = copied,
                mimeType = mimeType
            )
        } catch (e: Exception) {
            Log.e("FileHelper", "Failed to copy URI to local", e)
            localFile?.let { if (it.exists()) it.delete() }
            null
        }
    }

    /** Sirf alphanumeric extension, max 10 chars. Path traversal impossible. */
    fun sanitizeExtension(fileName: String): String {
        val lastIdx = fileName.lastIndexOf('.')
        if (lastIdx == -1 || lastIdx == fileName.length - 1) return ""
        return fileName.substring(lastIdx + 1)
            .filter { it.isLetterOrDigit() }
            .take(10)
            .lowercase()
    }

    /** File name ko safe single segment banata hai (koi slash/dotdot nahi). */
    fun sanitizeFileName(name: String?, fallback: String): String {
        val base = (name ?: "")
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('.', '_', ' ')
        val cleaned = if (base.isEmpty() || base == "." || base == "..") fallback else base
        return cleaned.take(120)
    }

    /**
     * File sirf tab delete hoti hai jab canonical path app ke filesDir
     * ke andar ho. Imported/backup path se arbitrary file delete nahi hogi.
     */
    fun deleteFileInsideAppStorage(context: Context, path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return try {
            val base = context.filesDir.canonicalFile
            val target = File(path).canonicalFile
            val basePath = base.path + File.separator
            if (!target.path.startsWith(basePath)) {
                Log.w("FileHelper", "Refusing to delete outside app storage: $path")
                return false
            }
            if (target.isFile) target.delete() else false
        } catch (e: Exception) {
            Log.e("FileHelper", "Safe delete failed for $path", e)
            false
        }
    }

    fun getFileName(context: Context, uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx != -1) result = cursor.getString(idx)
                    }
                }
            } catch (e: Exception) {
                Log.w("FileHelper", "getFileName query failed", e)
            }
        }
        if (result == null) {
            result = uri.path?.substringAfterLast('/')
        }
        return result?.takeIf { it.isNotBlank() }
    }

    private fun getFileSize(context: Context, uri: Uri): Long? {
        if (uri.scheme != "content") return null
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx != -1 && !cursor.isNull(idx)) cursor.getLong(idx) else null
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun getMimeTypeFromExtension(fileName: String): String? {
        val ext = sanitizeExtension(fileName)
        if (ext.isEmpty()) return null
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
    }
}

data class LocalFileMetadata(
    val absolutePath: String,
    val fileName: String,
    val fileSize: Long,
    val mimeType: String
)
