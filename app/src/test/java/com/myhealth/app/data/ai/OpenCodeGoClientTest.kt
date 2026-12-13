package com.myhealth.app.data.ai

import com.myhealth.app.data.ai.OpenCodeGoClient
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OpenCodeGoClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: OpenCodeGoClient

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        client = OpenCodeGoClient()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `listModels sends bearer auth and parses sorted model ids`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"data":[{"id":"qwen-3"},{"id":"glm-4.5"}]}""")
        )

        val result = client.listModels("test-key", server.url("/").toString())
        assertTrue(result.isSuccess)
        assertEquals(listOf("glm-4.5", "qwen-3"), result.getOrNull())

        val recorded = server.takeRequest()
        assertEquals("Bearer test-key", recorded.getHeader("Authorization"))
        assertFalse(recorded.getHeader("x-opencode-session").isNullOrBlank())
        assertEquals("/models", recorded.path)
    }

    @Test
    fun `chatCompletion posts messages and returns assistant content`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"choices":[{"message":{"role":"assistant","content":"Sono ótimo hoje!"}}]}""")
        )

        val result = client.chatCompletion(
            apiKey = "test-key",
            model = "glm-4.5",
            messages = listOf(ChatMessage("user", "Como foi meu sono?")),
            baseUrl = server.url("/").toString()
        )
        assertTrue(result.isSuccess)
        assertEquals("Sono ótimo hoje!", result.getOrNull())

        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertEquals("/chat/completions", recorded.path)
        assertEquals("Bearer test-key", recorded.getHeader("Authorization"))
        assertFalse(recorded.getHeader("x-opencode-session").isNullOrBlank())
    }

    @Test
    fun `chatCompletionStream parses SSE chunks and emits partial updates`() = runTest {
        val sseBody = """
            data: {"choices":[{"delta":{"content":"Olá "}}]}

            data: {"choices":[{"delta":{"content":"mundo"}}]}

            data: [DONE]
        """.trimIndent() + "\n"

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(sseBody)
        )

        val partials = mutableListOf<String>()
        val result = client.chatCompletionStream(
            apiKey = "test-key",
            model = "glm-4.5",
            messages = listOf(ChatMessage("user", "Oi")),
            baseUrl = server.url("/").toString(),
            onPartial = { partials.add(it) }
        )

        assertTrue(result.isSuccess)
        assertEquals("Olá mundo", result.getOrNull())
        assertEquals(listOf("Olá ", "Olá mundo"), partials)
    }

    @Test
    fun `isValidBaseUrl enforces https except localhost`() {
        assertTrue(OpenCodeGoClient.isValidBaseUrl("https://opencode.ai/zen/go/v1"))
        assertTrue(OpenCodeGoClient.isValidBaseUrl("http://localhost:8080/v1"))
        assertTrue(OpenCodeGoClient.isValidBaseUrl("http://127.0.0.1:8080"))
        assertFalse(OpenCodeGoClient.isValidBaseUrl("http://example.com/v1"))
        assertFalse(OpenCodeGoClient.isValidBaseUrl(""))
        assertFalse(OpenCodeGoClient.isValidBaseUrl("not-a-url"))
    }

    @Test
    fun `isPtBr detects pt-BR and defaults others to false`() {
        assertTrue(OpenCodeGoClient.isPtBr(java.util.Locale("pt", "BR")))
        assertFalse(OpenCodeGoClient.isPtBr(java.util.Locale.US))
        assertFalse(OpenCodeGoClient.isPtBr(java.util.Locale("pt", "PT")))
    }

    @Test
    fun `listModels rejects non-https remote baseUrl`() = runTest {
        val result = client.listModels("test-key", "http://example.com/v1")
        assertTrue(result.isFailure)
    }

    @Test
    fun `chatCompletion rejects non-https remote baseUrl`() = runTest {
        val result = client.chatCompletion(
            apiKey = "test-key",
            model = "glm-4.5",
            messages = listOf(ChatMessage("user", "Oi")),
            baseUrl = "http://example.com/v1"
        )
        assertTrue(result.isFailure)
    }

    @Test
    fun `chatCompletionStream rejects non-https remote baseUrl`() = runTest {
        val result = client.chatCompletionStream(
            apiKey = "test-key",
            model = "glm-4.5",
            messages = listOf(ChatMessage("user", "Oi")),
            baseUrl = "http://example.com/v1",
            onPartial = {}
        )
        assertTrue(result.isFailure)
    }

    @Test
    fun `chatCompletion serializes multimodal image_url content array`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"choices":[{"message":{"role":"assistant","content":"Treino registrado!"}}]}""")
        )

        val result = client.chatCompletion(
            apiKey = "test-key",
            model = "glm-4.5",
            messages = listOf(
                ChatMessage("system", "Você é um coach."),
                ChatMessage("user", "Analise esta foto", imageDataUris = listOf("data:image/jpeg;base64,AAA"))
            ),
            baseUrl = server.url("/").toString()
        )
        assertTrue(result.isSuccess)
        val body = server.takeRequest().body.readUtf8()
        assertTrue(body.contains("\"type\":\"text\""))
        assertTrue(body.contains("\"type\":\"image_url\""))
        assertTrue(body.contains("data:image/jpeg;base64,AAA"))
    }
}
