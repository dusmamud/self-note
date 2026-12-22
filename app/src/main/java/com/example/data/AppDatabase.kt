package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [ChatEntity::class, MessageEntity::class], version = 3, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun messageDao(): MessageDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * v2 -> v3: messages.chatId par ForeignKey (CASCADE) + index.
         * Table recreate karke data copy hota hai; orphan messages
         * (jinki chat exist nahi karti) drop ho jate hain.
         * Destructive fallback bilkul nahi hai.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `messages_new` (" +
                        "`id` TEXT NOT NULL, `chatId` TEXT NOT NULL, " +
                        "`side` TEXT NOT NULL, `type` TEXT NOT NULL, `text` TEXT, " +
                        "`attachmentPath` TEXT, `attachmentMimeType` TEXT, " +
                        "`attachmentFileName` TEXT, `attachmentFileSize` INTEGER, " +
                        "`audioDurationMs` INTEGER, `replyToMessageId` TEXT, " +
                        "`isPinned` INTEGER NOT NULL, `reminderAt` INTEGER, " +
                        "`isEdited` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`chatId`) REFERENCES `chats`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL(
                    "INSERT INTO `messages_new` (`id`, `chatId`, `side`, `type`, `text`, " +
                        "`attachmentPath`, `attachmentMimeType`, `attachmentFileName`, " +
                        "`attachmentFileSize`, `audioDurationMs`, `replyToMessageId`, " +
                        "`isPinned`, `reminderAt`, `isEdited`, `createdAt`, `updatedAt`) " +
                        "SELECT `id`, `chatId`, `side`, `type`, `text`, `attachmentPath`, " +
                        "`attachmentMimeType`, `attachmentFileName`, `attachmentFileSize`, " +
                        "`audioDurationMs`, `replyToMessageId`, `isPinned`, `reminderAt`, " +
                        "`isEdited`, `createdAt`, `updatedAt` FROM `messages` " +
                        "WHERE `chatId` IN (SELECT `id` FROM `chats`)"
                )
                db.execSQL("DROP TABLE `messages`")
                db.execSQL("ALTER TABLE `messages_new` RENAME TO `messages`")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_messages_chatId` ON `messages` (`chatId`)"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "selfnotes_database"
                )
                    .addMigrations(MIGRATION_2_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
