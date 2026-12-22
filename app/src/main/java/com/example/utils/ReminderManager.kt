package com.example.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderManager(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    /**
     * Alarm set ho gaya to true (exact ya inexact fallback, dono).
     * Exact alarm ki permission na ho to inexact lagta hai, crash nahi.
     */
    fun scheduleReminder(
        chatId: String,
        chatName: String,
        messageId: String,
        messageText: String,
        timeMs: Long
    ): Boolean {
        val manager = alarmManager ?: return false
        if (timeMs <= System.currentTimeMillis()) return false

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

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    manager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, timeMs, pendingIntent
                    )
                } else {
                    manager.setExact(AlarmManager.RTC_WAKEUP, timeMs, pendingIntent)
                }
                return true
            } catch (e: Exception) {
                Log.w("ReminderManager", "Exact alarm failed, inexact fallback", e)
            }
        }

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMs, pendingIntent)
            } else {
                manager.set(AlarmManager.RTC_WAKEUP, timeMs, pendingIntent)
            }
            true
        } catch (e: Exception) {
            Log.e("ReminderManager", "Failed to schedule even inexact alarm", e)
            false
        }
    }

    fun cancelReminder(messageId: String) {
        val manager = alarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            messageId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            manager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    /** BootReceiver goAsync ke saath ye suspend version use karta hai. */
    suspend fun rescheduleAllFutureRemindersSuspend() {
        try {
            val db = AppDatabase.getInstance(context)
            val activeMessages =
                db.messageDao().getActiveRemindersDirect(System.currentTimeMillis())
            for (msg in activeMessages) {
                val chat = db.chatDao().getChatById(msg.chatId) ?: continue
                if (!chat.remindersAllowed) continue
                val reminderTime = msg.reminderAt ?: continue
                val chatName = if (chat.isPrivate) "Self Notes Reminder" else chat.title
                val textPreview = if (chat.isPrivate) {
                    "You have a note reminder."
                } else {
                    msg.text ?: msg.attachmentFileName ?: "Attachment note"
                }
                scheduleReminder(
                    chatId = msg.chatId,
                    chatName = chatName,
                    messageId = msg.id,
                    messageText = textPreview,
                    timeMs = reminderTime
                )
            }
        } catch (e: Exception) {
            Log.e("ReminderManager", "Error rescheduling reminders", e)
        }
    }

    fun rescheduleAllFutureReminders() {
        CoroutineScope(Dispatchers.IO).launch { rescheduleAllFutureRemindersSuspend() }
    }
}
