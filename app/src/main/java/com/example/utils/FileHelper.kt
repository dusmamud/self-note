package com.example.utils

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.*

object FileHelper {
    fun copyUriToLocal(context: Context, uri: Uri): LocalFileMetadata? {
        try {
            val contentResolver = context.contentResolver
            val fileName = getFileName(context, uri) ?: "attachment_${UUID.randomUUID()}"
            val mimeType = contentResolver.getType(uri) ?: getMimeTypeFromExtension(fileName) ?: "application/octet-stream"
            val fileSize = getFileSize(context, uri) ?: 0L

            val attachmentsDir = File(context.filesDir, "attachments")
            if (!attachmentsDir.exists()) {
                attachmentsDir.mkdirs()
            }

            val ext = getExtensionFromFilename(fileName) ?: ""
            val suffix = if (ext.isNotEmpty()) ".$ext" else ""
            val localFile = File(attachmentsDir, "file_${UUID.randomUUID()}$suffix")

            val inputStream: java.io.InputStream? = contentResolver.openInputStream(uri)
            if (inputStream != null) {
                val outputStream = FileOutputStream(localFile)
                val buffer = ByteArray(4 * 1024)
                var read: Int
                while (inputStream.read(buffer).also { read = it } != -1) {
                    outputStream.write(buffer, 0, read)
                }
                outputStream.flush()
                outputStream.close()
                inputStream.close()

                return LocalFileMetadata(
                    absolutePath = localFile.absolutePath,
                    fileName = fileName,
                    fileSize = fileSize,
                    mimeType = mimeType
                )
            }
        } catch (e: Exception) {
            Log.e("FileHelper", "Failed to copy URI to local", e)
        }
        return null
    }

    fun getFileName(context: Context, uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx != -1) result = cursor.getString(idx)
                }
            } finally {
                cursor?.close()
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/') ?: -1
            if (cut != -1) {
                result = result?.substring(cut + 1)
            }
        }
        return result
    }

    private fun getFileSize(context: Context, uri: Uri): Long? {
        var result: Long? = null
        if (uri.scheme == "content") {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx != -1) result = cursor.getLong(idx)
                }
            } finally {
                cursor?.close()
            }
        }
        return result
    }

    private fun getMimeTypeFromExtension(fileName: String): String? {
        val ext = getExtensionFromFilename(fileName) ?: return null
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext.lowercase())
    }

    private fun getExtensionFromFilename(fileName: String): String? {
        val lastIdx = fileName.lastIndexOf('.')
        if (lastIdx != -1 && lastIdx < fileName.length - 1) {
            return fileName.substring(lastIdx + 1)
        }
        return null
    }
}

data class LocalFileMetadata(
    val absolutePath: String,
    val fileName: String,
    val fileSize: Long,
    val mimeType: String
)
