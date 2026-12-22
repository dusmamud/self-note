package com.example.feature.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.ChatEntity
import com.example.data.MessageEntity
import com.example.data.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SelfNotesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val views = buildRemoteViews(context, appWidgetIds.firstOrNull() ?: 0)
                for (appWidgetId in appWidgetIds) {
                    // Har widget ke liye alag PendingIntent request code chahiye,
                    // isliye views per-id dobara bante hain.
                    appWidgetManager.updateAppWidget(
                        appWidgetId,
                        if (appWidgetId == appWidgetIds.firstOrNull()) views
                        else buildRemoteViews(context, appWidgetId)
                    )
                }
            } catch (e: Exception) {
                // Widget update fail ho to purana content rehne do, crash mat karo.
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        /**
         * Saare placed widgets ko update ka broadcast bhejta hai.
         * @return true agar kam se kam ek widget placed hai aur update bheja gaya.
         */
        fun updateAllWidgets(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, SelfNotesWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return false
            val intent = Intent(context, SelfNotesWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
            return true
        }

        fun placedWidgetCount(context: Context): Int {
            return AppWidgetManager.getInstance(context)
                .getAppWidgetIds(ComponentName(context, SelfNotesWidgetProvider::class.java))
                .size
        }

        private suspend fun buildRemoteViews(context: Context, appWidgetId: Int): RemoteViews {
            val preferences = PreferencesManager(context.applicationContext)
            val defaultTopicId = preferences.widgetDefaultTopicIdFlow.first()
            val themeMode = preferences.widgetThemeModeFlow.first()
            val showBadge = preferences.widgetShowBadgeFlow.first()
            val notesCount = preferences.widgetNotesCountFlow.first().coerceIn(1, 10)
            val compact = preferences.widgetCompactFlow.first()
            val quickAdd = preferences.widgetQuickAddFlow.first()

            val database = AppDatabase.getInstance(context.applicationContext)
            val chats = database.chatDao().getAllChatsDirect()
            val topic: ChatEntity? = chats.firstOrNull { it.id == defaultTopicId }
                ?: chats.firstOrNull { it.showInWidget }
                ?: chats.firstOrNull()

            val messages: List<MessageEntity> = topic?.let {
                database.messageDao().getMessagesForChatDirect(it.id)
            } ?: emptyList()

            val views = RemoteViews(context.packageName, R.layout.widget_self_notes)

            // Theme: Light / Dark / Adaptive (system night mode).
            val systemDark = (context.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            val dark = when (themeMode) {
                "Dark" -> true
                "Light" -> false
                else -> systemDark
            }
            val backgroundColor = if (dark) Color.parseColor("#1C1C1C") else Color.WHITE
            val titleColor = if (dark) Color.WHITE else Color.parseColor("#1C1C1C")
            val bodyColor = if (dark) Color.parseColor("#D6D6D6") else Color.parseColor("#3A3A3A")
            views.setInt(R.id.widget_root, "setBackgroundColor", backgroundColor)
            views.setTextColor(R.id.widget_title, titleColor)
            views.setTextColor(R.id.widget_preview, bodyColor)
            views.setTextColor(R.id.widget_badge, bodyColor)

            if (topic == null) {
                views.setTextViewText(R.id.widget_title, "Self Notes")
                views.setTextViewText(
                    R.id.widget_preview,
                    "No topic yet. Tap to open Self Notes."
                )
                views.setViewVisibility(R.id.widget_badge, View.GONE)
            } else {
                val emoji = topic.emojiIcon?.takeIf { it.isNotBlank() }
                views.setTextViewText(
                    R.id.widget_title,
                    if (emoji != null) "$emoji ${topic.title}" else topic.title
                )

                // Private topic: na note ka text, na count — kuch leak nahi hoga.
                if (topic.isPrivate) {
                    views.setTextViewText(R.id.widget_preview, "Private topic")
                    views.setViewVisibility(R.id.widget_badge, View.GONE)
                } else {
                    if (showBadge) {
                        views.setViewVisibility(R.id.widget_badge, View.VISIBLE)
                        views.setTextViewText(R.id.widget_badge, "${messages.size}")
                    } else {
                        views.setViewVisibility(R.id.widget_badge, View.GONE)
                    }
                    views.setTextViewText(
                        R.id.widget_preview,
                        previewText(messages, notesCount, compact)
                    )
                }
            }

            views.setInt(R.id.widget_preview, "setMaxLines", if (compact) 1 else 3)
            views.setViewVisibility(
                R.id.widget_quick_capture,
                if (quickAdd) View.VISIBLE else View.GONE
            )

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("open_quick_capture", true)
                topic?.let { putExtra("chatId", it.id) }
                // PendingIntent extras alag rakhne ke liye unique data URI.
                data = Uri.parse("selfnotes://widget/$appWidgetId/${topic?.id ?: "none"}")
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            views.setOnClickPendingIntent(R.id.widget_quick_capture, pendingIntent)

            return views
        }

        private fun previewText(
            messages: List<MessageEntity>,
            notesCount: Int,
            compact: Boolean
        ): String {
            if (messages.isEmpty()) return "No notes yet. Tap to capture one."
            val shown = if (compact) messages.takeLast(1) else messages.takeLast(notesCount)
            return shown.joinToString(separator = "\n") { message ->
                val text = message.text?.trim()?.takeIf { it.isNotEmpty() }
                when {
                    text != null -> "• $text"
                    message.type == "IMAGE" -> "• [Image]"
                    message.type == "VIDEO" -> "• [Video]"
                    message.type == "AUDIO" -> "• [Voice note]"
                    message.type == "FILE" -> "• [File]"
                    else -> "• [Note]"
                }
            }
        }
    }
}
