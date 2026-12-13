package com.myhealth.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages WHERE isDailyEvaluation = 0 ORDER BY timestampMs ASC")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE isDailyEvaluation = 1 ORDER BY timestampMs DESC LIMIT 1")
    fun observeLatestEvaluation(): Flow<ChatMessageEntity?>

    @Query("SELECT * FROM chat_messages WHERE isDailyEvaluation = 1 ORDER BY timestampMs DESC LIMIT :limit")
    fun observeRecentEvaluations(limit: Int = 14): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE isDailyEvaluation = 0")
    suspend fun clearChat()

    @Query("DELETE FROM chat_messages")
    suspend fun deleteAll()
}
