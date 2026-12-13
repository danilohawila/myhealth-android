package com.myhealth.app.data.ai

import com.myhealth.app.data.health.DailyHealthSnapshot
import com.myhealth.app.data.health.HealthContextPayload
import com.myhealth.app.data.local.ChatDao
import com.myhealth.app.data.local.ChatMessageEntity
import com.myhealth.app.data.local.MediaAttachmentDao
import com.myhealth.app.data.local.MediaAttachmentEntity
import com.myhealth.app.data.local.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeChatDao : ChatDao {
    private val items = MutableStateFlow<List<ChatMessageEntity>>(emptyList())
    private var nextId = 1L

    override fun observeChatMessages(): Flow<List<ChatMessageEntity>> =
        items.map { list -> list.filter { !it.isDailyEvaluation }.sortedBy { it.timestampMs } }

    override fun observeLatestEvaluation(): Flow<ChatMessageEntity?> =
        items.map { list -> list.filter { it.isDailyEvaluation }.maxByOrNull { it.timestampMs } }

    override fun observeRecentEvaluations(limit: Int): Flow<List<ChatMessageEntity>> =
        items.map { list -> list.filter { it.isDailyEvaluation }.sortedByDescending { it.timestampMs }.take(limit) }

    override suspend fun insert(message: ChatMessageEntity): Long {
        val id = if (message.id == 0L) nextId++ else message.id
        items.value = items.value + message.copy(id = id)
        return id
    }

    override suspend fun clearChat() {
        items.value = items.value.filter { it.isDailyEvaluation }
    }

    override suspend fun deleteAll() {
        items.value = emptyList()
    }
}

private class FakeMediaAttachmentDao : MediaAttachmentDao {
    private val items = MutableStateFlow<List<MediaAttachmentEntity>>(emptyList())
    private var nextId = 1L

    override fun observeBriefingMedia(): Flow<List<MediaAttachmentEntity>> =
        items.map { list -> list.filter { it.source == MediaAttachmentEntity.SOURCE_BRIEFING } }

    override fun observeChatMedia(): Flow<List<MediaAttachmentEntity>> =
        items.map { list -> list.filter { it.source == MediaAttachmentEntity.SOURCE_CHAT } }

    override suspend fun getBriefingMediaFromDate(fromDateIso: String): List<MediaAttachmentEntity> =
        items.value.filter { it.source == MediaAttachmentEntity.SOURCE_BRIEFING && it.dateIso >= fromDateIso }

    override suspend fun getByChatMessageId(messageId: Long): List<MediaAttachmentEntity> =
        items.value.filter { it.chatMessageId == messageId }

    override suspend fun getOlderThan(cutoffMillis: Long): List<MediaAttachmentEntity> =
        items.value.filter { it.createdAtMillis < cutoffMillis }

    override suspend fun getById(id: Long): MediaAttachmentEntity? =
        items.value.firstOrNull { it.id == id }

    override suspend fun insert(attachment: MediaAttachmentEntity): Long {
        val id = if (attachment.id == 0L) nextId++ else attachment.id
        items.value = items.value + attachment.copy(id = id)
        return id
    }

    override suspend fun updateExtractedText(id: Long, text: String) {
        items.value = items.value.map { if (it.id == id) it.copy(extractedText = text) else it }
    }

    override suspend fun deleteById(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun deleteOlderThan(cutoffMillis: Long) {
        items.value = items.value.filterNot { it.createdAtMillis < cutoffMillis }
    }

    override suspend fun getAllChatMedia(): List<MediaAttachmentEntity> =
        items.value.filter { it.source == MediaAttachmentEntity.SOURCE_CHAT }

    override suspend fun deleteAllChatMedia() {
        items.value = items.value.filterNot { it.source == MediaAttachmentEntity.SOURCE_CHAT }
    }

    override suspend fun getAll(): List<MediaAttachmentEntity> = items.value

    override suspend fun deleteAll() {
        items.value = emptyList()
    }
}

class CoachRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var chatDao: FakeChatDao
    private lateinit var mediaDao: FakeMediaAttachmentDao
    private lateinit var repo: CoachRepository

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        chatDao = FakeChatDao()
        mediaDao = FakeMediaAttachmentDao()
        repo = CoachRepository(OpenCodeGoClient(), chatDao, mediaDao) { path ->
            "data:image/jpeg;base64,MOCK_$path"
        }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun sampleSettings() = UserSettings(
        apiKey = "test-key",
        selectedModel = "glm-4.5",
        baseUrl = server.url("/").toString(),
        aiDataConsentAccepted = true
    )

    private fun samplePayload() = HealthContextPayload(
        generatedAtIso = "2026-12-13T08:00:00-03:00",
        windowDays = 7,
        today = DailyHealthSnapshot(date = "2026-12-13", steps = 3200),
        avgDailySteps = 7500,
        avgSleepMinutes = 420,
        recentWorkouts = emptyList(),
        latestBody = null,
        dailyHistory = listOf(DailyHealthSnapshot(date = "2026-12-13", steps = 3200))
    )

    @Test
    fun `generateDailyBriefingStream streams chunks and saves evaluation in ChatDao`() = runTest {
        val sse = """
            data: {"choices":[{"delta":{"content":"Bom "}}]}

            data: {"choices":[{"delta":{"content":"dia!"}}]}

            data: [DONE]
        """.trimIndent() + "\n"
        server.enqueue(MockResponse().setResponseCode(200).setHeader("Content-Type", "text/event-stream").setBody(sse))

        val partials = mutableListOf<String>()
        val result = repo.generateDailyBriefingStream(samplePayload(), sampleSettings()) {
            partials.add(it)
        }

        assertTrue(result.isSuccess)
        assertEquals("Bom dia!", result.getOrNull())
        assertEquals(listOf("Bom ", "Bom dia!"), partials)

        val latest = chatDao.observeLatestEvaluation().first()
        assertNotNull(latest)
        assertEquals("Bom dia!", latest?.content)
        assertTrue(latest?.isDailyEvaluation == true)
    }

    @Test
    fun `sendChatMessageStream injects recent briefing into system prompt and persists conversation`() = runTest {
        chatDao.insert(
            ChatMessageEntity(
                role = "assistant",
                content = "Briefing de hoje: foco em recuperação.",
                isDailyEvaluation = true,
                windowDays = 7
            )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"choices":[{"message":{"role":"assistant","content":"Pode caminhar leve hoje."}}]}""")
        )

        val result = repo.sendChatMessageStream("Posso correr hoje?", samplePayload(), sampleSettings()) {}
        assertTrue(result.isSuccess)
        assertEquals("Pode caminhar leve hoje.", result.getOrNull())

        val recordedBody = server.takeRequest().body.readUtf8()
        assertTrue(recordedBody.contains("foco em recupera"))

        val messages = chatDao.observeChatMessages().first()
        assertEquals(2, messages.size)
        assertEquals("user", messages[0].role)
        assertEquals("assistant", messages[1].role)
    }

    @Test
    fun `clearChat clears chat messages but keeps daily evaluations`() = runTest {
        chatDao.insert(ChatMessageEntity(role = "assistant", content = "Briefing", isDailyEvaluation = true))
        chatDao.insert(ChatMessageEntity(role = "user", content = "Pergunta", isDailyEvaluation = false))

        repo.clearChat()

        assertTrue(chatDao.observeChatMessages().first().isEmpty())
        assertNotNull(chatDao.observeLatestEvaluation().first())
    }

    @Test
    fun `deleteAllMessages clears both chat and evaluations`() = runTest {
        chatDao.insert(ChatMessageEntity(role = "assistant", content = "Briefing", isDailyEvaluation = true))
        chatDao.insert(ChatMessageEntity(role = "user", content = "Pergunta", isDailyEvaluation = false))

        repo.deleteAllMessages()

        assertTrue(chatDao.observeChatMessages().first().isEmpty())
        assertTrue(chatDao.observeRecentEvaluations().first().isEmpty())
    }

    @Test
    fun `analyzeAndSaveBriefingMedia sends image_url and persists briefing attachment`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"choices":[{"message":{"role":"assistant","content":"Agachamento 4x8"}}]}""")
        )

        val res = repo.analyzeAndSaveBriefingMedia("2026-12-13", "photo1.jpg", sampleSettings()) {}
        assertTrue(res.isSuccess)
        assertEquals("Agachamento 4x8", res.getOrNull()?.extractedText)

        val body = server.takeRequest().body.readUtf8()
        assertTrue(body.contains("data:image/jpeg;base64,MOCK_photo1.jpg"))
        assertEquals(1, mediaDao.observeBriefingMedia().first().size)
    }

    @Test
    fun `sendChatMessageStream with images links media to user message and sends image_url`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"choices":[{"message":{"role":"assistant","content":"Ótimo prato!"}}]}""")
        )

        val res = repo.sendChatMessageStream(
            text = "Como está essa refeição?",
            context = samplePayload(),
            settings = sampleSettings(),
            imageFilePaths = listOf("meal.jpg")
        ) {}
        assertTrue(res.isSuccess)
        val body = server.takeRequest().body.readUtf8()
        assertTrue(body.contains("data:image/jpeg;base64,MOCK_meal.jpg"))
        val chatMedia = mediaDao.observeChatMedia().first()
        assertEquals(1, chatMedia.size)
        assertNotNull(chatMedia[0].chatMessageId)
    }

    @Test
    fun `pruneExpiredMedia removes old items and deletes files while keeping recent ones`() = runTest {
        val now = 1_000_000_000_000L
        val oldMs = now - 40L * 24L * 60L * 60L * 1000L
        val recentMs = now - 5L * 24L * 60L * 60L * 1000L
        mediaDao.insert(MediaAttachmentEntity(dateIso = "2026-11-01", filePath = "old.jpg", createdAtMillis = oldMs))
        mediaDao.insert(MediaAttachmentEntity(dateIso = "2026-12-10", filePath = "new.jpg", createdAtMillis = recentMs))

        val deletedFiles = mutableListOf<String>()
        val pruned = repo.pruneExpiredMedia(retentionDays = 30, nowMillis = now) { deletedFiles.add(it) }
        assertEquals(1, pruned)
        assertEquals(listOf("old.jpg"), deletedFiles)
        assertEquals(1, mediaDao.getAll().size)
        assertEquals("new.jpg", mediaDao.getAll().first().filePath)
    }
}
