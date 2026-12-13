package com.myhealth.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_attachments")
data class MediaAttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val filePath: String = "",
    val mimeType: String = "image/jpeg",
    val extractedText: String = "",
    val source: String = SOURCE_BRIEFING,
    val chatMessageId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    companion object {
        const val SOURCE_BRIEFING = "briefing"
        const val SOURCE_CHAT = "chat"
    }
}
