package com.example.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.AppDatabase
import kotlinx.coroutines.*

class ReminderManager(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun scheduleReminder(
        chatId: String,
        chatName: String,
        messageId: String,
        messageText: String,
        timeMs: Long
    ) {
        if (alarmManager == null) return

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("chatId", chatId)
            putExtra("messageId", messageId)
            putExtra("chatName", chatName)
            putExtra("messageText", messageText)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            messageId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    timeMs,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    timeMs,
                    pendingIntent
                )
            }
        } catch (e: Exception) {
            Log.e("ReminderManager", "Failed to schedule exact alarm, falling back to standard", e)
            try {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    timeMs,
                    pendingIntent
                )
            } catch (ex: Exception) {
                Log.e("ReminderManager", "Failed to schedule even standard alarm", ex)
            }
        }
    }

    fun cancelReminder(messageId: String) {
        if (alarmManager == null) return

        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            messageId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )

        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun rescheduleAllFutureReminders() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val activeMessages = db.messageDao().getActiveRemindersDirect(System.currentTimeMillis())
                for (msg in activeMessages) {
                    val chat = db.chatDao().getChatById(msg.chatId)
                    val chatName = chat?.title ?: "Chat"
                    val reminderTime = msg.reminderAt ?: continue
                    val textPreview = msg.text ?: msg.attachmentFileName ?: "Attachment note"
                    scheduleReminder(
                        chatId = msg.chatId,
                        chatName = chatName,
                        messageId = msg.id,
                        messageText = textPreview,
                        timeMs = reminderTime
                    )
                }
            } catch (e: Exception) {
                Log.e("ReminderManager", "Error rescheduling reminders on boot", e)
            }
        }
    }
}
