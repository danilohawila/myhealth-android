package com.myhealth.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaAttachmentDao {
    @Query("SELECT * FROM media_attachments WHERE source = 'briefing' ORDER BY dateIso DESC, createdAtMillis DESC")
    fun observeBriefingMedia(): Flow<List<MediaAttachmentEntity>>

    @Query("SELECT * FROM media_attachments WHERE source = 'chat' ORDER BY createdAtMillis ASC")
    fun observeChatMedia(): Flow<List<MediaAttachmentEntity>>

    @Query("SELECT * FROM media_attachments WHERE source = 'briefing' AND dateIso >= :fromDateIso ORDER BY dateIso DESC, createdAtMillis ASC")
    suspend fun getBriefingMediaFromDate(fromDateIso: String): List<MediaAttachmentEntity>

    @Query("SELECT * FROM media_attachments WHERE chatMessageId = :messageId ORDER BY createdAtMillis ASC")
    suspend fun getByChatMessageId(messageId: Long): List<MediaAttachmentEntity>

    @Query("SELECT * FROM media_attachments WHERE createdAtMillis < :cutoffMillis")
    suspend fun getOlderThan(cutoffMillis: Long): List<MediaAttachmentEntity>

    @Query("SELECT * FROM media_attachments WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MediaAttachmentEntity?

    @Insert
    suspend fun insert(attachment: MediaAttachmentEntity): Long

    @Query("UPDATE media_attachments SET extractedText = :text WHERE id = :id")
    suspend fun updateExtractedText(id: Long, text: String)

    @Query("DELETE FROM media_attachments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM media_attachments WHERE createdAtMillis < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long)

    @Query("SELECT * FROM media_attachments WHERE source = 'chat'")
    suspend fun getAllChatMedia(): List<MediaAttachmentEntity>

    @Query("DELETE FROM media_attachments WHERE source = 'chat'")
    suspend fun deleteAllChatMedia()

    @Query("SELECT * FROM media_attachments")
    suspend fun getAll(): List<MediaAttachmentEntity>

    @Query("DELETE FROM media_attachments")
    suspend fun deleteAll()
}
