package com.myhealth.app.data.ai

import com.myhealth.app.data.health.HealthContextPayload
import com.myhealth.app.data.local.ChatDao
import com.myhealth.app.data.local.ChatMessageEntity
import com.myhealth.app.data.local.MediaAttachmentDao
import com.myhealth.app.data.local.MediaAttachmentEntity
import com.myhealth.app.data.local.MediaStorage
import com.myhealth.app.data.local.UserSettings
import com.myhealth.app.data.local.toUserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class CoachRepository(
    private val aiClient: OpenCodeGoClient,
    private val chatDao: ChatDao,
    private val mediaDao: MediaAttachmentDao,
    private val imageEncoder: (String) -> String? = { MediaStorage.encodeAsDataUri(it) }
) {
    val chatMessages: Flow<List<ChatMessageEntity>> = chatDao.observeChatMessages()
    val latestEvaluation: Flow<ChatMessageEntity?> = chatDao.observeLatestEvaluation()
    val recentEvaluations: Flow<List<ChatMessageEntity>> = chatDao.observeRecentEvaluations(14)
    val briefingMedia: Flow<List<MediaAttachmentEntity>> = mediaDao.observeBriefingMedia()
    val chatMedia: Flow<List<MediaAttachmentEntity>> = mediaDao.observeChatMedia()

    suspend fun listModels(apiKey: String, baseUrl: String): Result<List<String>> =
        aiClient.listModels(apiKey, baseUrl)

    suspend fun analyzeAndSaveBriefingMedia(
        dateIso: String,
        filePath: String,
        settings: UserSettings,
        deleteFileOnFailure: (String) -> Unit = { MediaStorage.deleteFile(it) }
    ): Result<MediaAttachmentEntity> {
        val dataUri = imageEncoder(filePath)
            ?: return Result.failure(IllegalStateException("Failed to read image file."))
        val (systemPrompt, userPrompt) = CoachPromptBuilder.buildMediaAnalysisPrompt()
        val messages = listOf(
            ChatMessage("system", systemPrompt),
            ChatMessage("user", userPrompt, imageDataUris = listOf(dataUri))
        )
        return aiClient.chatCompletion(
            apiKey = settings.apiKey,
            model = settings.selectedModel,
            messages = messages,
            baseUrl = settings.baseUrl
        ).fold(
            onSuccess = { reply ->
                val entity = MediaAttachmentEntity(
                    dateIso = dateIso,
                    filePath = filePath,
                    mimeType = "image/jpeg",
                    extractedText = reply,
                    source = MediaAttachmentEntity.SOURCE_BRIEFING
                )
                val insertedId = mediaDao.insert(entity)
                Result.success(entity.copy(id = insertedId))
            },
            onFailure = { err ->
                deleteFileOnFailure(filePath)
                Result.failure(err)
            }
        )
    }

    suspend fun updateMediaText(id: Long, text: String) {
        mediaDao.updateExtractedText(id, text)
    }

    suspend fun addManualBriefingNote(dateIso: String, text: String = ""): Long {
        return mediaDao.insert(
            MediaAttachmentEntity(
                dateIso = dateIso,
                filePath = "",
                mimeType = "text/plain",
                extractedText = text,
                source = MediaAttachmentEntity.SOURCE_BRIEFING
            )
        )
    }

    suspend fun deleteMedia(
        id: Long,
        deleteFile: (String) -> Unit = { MediaStorage.deleteFile(it) }
    ) {
        val existing = mediaDao.getById(id) ?: return
        if (existing.filePath.isNotBlank()) deleteFile(existing.filePath)
        mediaDao.deleteById(id)
    }

    suspend fun pruneExpiredMedia(
        retentionDays: Int,
        nowMillis: Long = System.currentTimeMillis(),
        deleteFile: (String) -> Unit = { MediaStorage.deleteFile(it) }
    ): Int {
        val cutoff = nowMillis - retentionDays.coerceAtLeast(1) * 24L * 60L * 60L * 1000L
        val expired = mediaDao.getOlderThan(cutoff)
        if (expired.isEmpty()) return 0
        expired.forEach { if (it.filePath.isNotBlank()) deleteFile(it.filePath) }
        mediaDao.deleteOlderThan(cutoff)
        return expired.size
    }

    suspend fun generateDailyBriefing(
        context: HealthContextPayload,
        settings: UserSettings,
        checkInNote: String? = null
    ): Result<String> {
        val workoutsText = formatWorkoutNotesForWindow(context.windowDays)
        val userPrompt = CoachPromptBuilder.buildBriefingUserPrompt(context, checkInNote, workoutsText)
        val systemPrompt = CoachPromptBuilder.buildSystemPrompt(context, settings.toUserProfile())
        val messages = listOf(
            ChatMessage("system", systemPrompt),
            ChatMessage("user", userPrompt)
        )
        return aiClient.chatCompletion(
            apiKey = settings.apiKey,
            model = settings.selectedModel,
            messages = messages,
            baseUrl = settings.baseUrl
        ).onSuccess { reply ->
            chatDao.insert(
                ChatMessageEntity(
                    role = "assistant",
                    content = reply,
                    isDailyEvaluation = true,
                    windowDays = context.windowDays
                )
            )
        }
    }

    suspend fun generateDailyBriefingStream(
        context: HealthContextPayload,
        settings: UserSettings,
        checkInNote: String? = null,
        onPartial: (String) -> Unit
    ): Result<String> {
        val workoutsText = formatWorkoutNotesForWindow(context.windowDays)
        val userPrompt = CoachPromptBuilder.buildBriefingUserPrompt(context, checkInNote, workoutsText)
        val systemPrompt = CoachPromptBuilder.buildSystemPrompt(context, settings.toUserProfile())
        val messages = listOf(
            ChatMessage("system", systemPrompt),
            ChatMessage("user", userPrompt)
        )
        return aiClient.chatCompletionStream(
            apiKey = settings.apiKey,
            model = settings.selectedModel,
            messages = messages,
            baseUrl = settings.baseUrl,
            onPartial = onPartial
        ).onSuccess { reply ->
            chatDao.insert(
                ChatMessageEntity(
                    role = "assistant",
                    content = reply,
                    isDailyEvaluation = true,
                    windowDays = context.windowDays
                )
            )
        }
    }

    suspend fun sendChatMessage(
        text: String,
        context: HealthContextPayload?,
        settings: UserSettings,
        imageFilePaths: List<String> = emptyList()
    ): Result<String> {
        val userMsgId = chatDao.insert(ChatMessageEntity(role = "user", content = text))
        val todayIso = LocalDate.now().toString()
        imageFilePaths.forEach { path ->
            mediaDao.insert(
                MediaAttachmentEntity(
                    dateIso = todayIso,
                    filePath = path,
                    mimeType = "image/jpeg",
                    extractedText = "",
                    source = MediaAttachmentEntity.SOURCE_CHAT,
                    chatMessageId = userMsgId
                )
            )
        }
        val workoutsText = formatWorkoutNotesForWindow(context?.windowDays ?: settings.contextDays)
        val systemContent = CoachPromptBuilder.buildChatSystemPrompt(
            context = context,
            profile = settings.toUserProfile(),
            checkInTags = settings.dailyCheckInTags,
            workoutsText = workoutsText,
            latestBriefing = recentBriefingContext()
        )
        val encodedImages = imageFilePaths.mapNotNull(imageEncoder)
        val history = chatDao.observeChatMessages().first().takeLast(12)
        val messages = buildList {
            add(ChatMessage("system", systemContent))
            history.forEach { msg ->
                val imgs = if (msg.id == userMsgId) encodedImages else emptyList()
                add(ChatMessage(msg.role, msg.content, imgs))
            }
        }
        return aiClient.chatCompletion(
            apiKey = settings.apiKey,
            model = settings.selectedModel,
            messages = messages,
            baseUrl = settings.baseUrl
        ).onSuccess { reply ->
            chatDao.insert(ChatMessageEntity(role = "assistant", content = reply))
        }
    }

    suspend fun sendChatMessageStream(
        text: String,
        context: HealthContextPayload?,
        settings: UserSettings,
        imageFilePaths: List<String> = emptyList(),
        onPartial: (String) -> Unit
    ): Result<String> {
        val userMsgId = chatDao.insert(ChatMessageEntity(role = "user", content = text))
        val todayIso = LocalDate.now().toString()
        imageFilePaths.forEach { path ->
            mediaDao.insert(
                MediaAttachmentEntity(
                    dateIso = todayIso,
                    filePath = path,
                    mimeType = "image/jpeg",
                    extractedText = "",
                    source = MediaAttachmentEntity.SOURCE_CHAT,
                    chatMessageId = userMsgId
                )
            )
        }
        val workoutsText = formatWorkoutNotesForWindow(context?.windowDays ?: settings.contextDays)
        val systemContent = CoachPromptBuilder.buildChatSystemPrompt(
            context = context,
            profile = settings.toUserProfile(),
            checkInTags = settings.dailyCheckInTags,
            workoutsText = workoutsText,
            latestBriefing = recentBriefingContext()
        )
        val encodedImages = imageFilePaths.mapNotNull(imageEncoder)
        val history = chatDao.observeChatMessages().first().takeLast(12)
        val messages = buildList {
            add(ChatMessage("system", systemContent))
            history.forEach { msg ->
                val imgs = if (msg.id == userMsgId) encodedImages else emptyList()
                add(ChatMessage(msg.role, msg.content, imgs))
            }
        }
        return aiClient.chatCompletionStream(
            apiKey = settings.apiKey,
            model = settings.selectedModel,
            messages = messages,
            baseUrl = settings.baseUrl,
            onPartial = onPartial
        ).onSuccess { reply ->
            chatDao.insert(ChatMessageEntity(role = "assistant", content = reply))
        }
    }

    private suspend fun recentBriefingContext(): String? {
        val latest = chatDao.observeLatestEvaluation().first() ?: return null
        val ageMs = System.currentTimeMillis() - latest.timestampMs
        return if (ageMs <= 24L * 60L * 60L * 1000L) latest.content else null
    }

    suspend fun clearChat(deleteFile: (String) -> Unit = { MediaStorage.deleteFile(it) }) {
        mediaDao.getAllChatMedia().forEach { if (it.filePath.isNotBlank()) deleteFile(it.filePath) }
        mediaDao.deleteAllChatMedia()
        chatDao.clearChat()
    }

    suspend fun deleteAllMessages(deleteFile: (String) -> Unit = { MediaStorage.deleteFile(it) }) {
        mediaDao.getAll().forEach { if (it.filePath.isNotBlank()) deleteFile(it.filePath) }
        mediaDao.deleteAll()
        chatDao.deleteAll()
    }

    private suspend fun formatWorkoutNotesForWindow(windowDays: Int): String? {
        val fromDate = LocalDate.now().minusDays((windowDays - 1).coerceAtLeast(0).toLong()).toString()
        val items = mediaDao.getBriefingMediaFromDate(fromDate)
            .filter { it.extractedText.isNotBlank() }
        if (items.isEmpty()) return null
        return items.groupBy { it.dateIso }
            .entries
            .joinToString("\n\n") { (date, list) ->
                "[$date]\n${list.joinToString("\n---\n") { it.extractedText.trim() }}"
            }
    }
}
