package com.myhealth.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [ChatMessageEntity::class, MediaAttachmentEntity::class], version = 4, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun mediaAttachmentDao(): MediaAttachmentDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN windowDays INTEGER NOT NULL DEFAULT 7")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS workout_notes (dateIso TEXT NOT NULL, content TEXT NOT NULL, updatedAtMillis INTEGER NOT NULL, PRIMARY KEY(dateIso))"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS media_attachments (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, dateIso TEXT NOT NULL, filePath TEXT NOT NULL, mimeType TEXT NOT NULL, extractedText TEXT NOT NULL, source TEXT NOT NULL, chatMessageId INTEGER, createdAtMillis INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT INTO media_attachments (dateIso, filePath, mimeType, extractedText, source, chatMessageId, createdAtMillis) SELECT dateIso, '', 'text/plain', content, 'briefing', NULL, updatedAtMillis FROM workout_notes"
                )
                db.execSQL("DROP TABLE IF EXISTS workout_notes")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "myhealth.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
