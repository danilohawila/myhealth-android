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
    fun `isPtBr detects pt-BR and defaults others to false`() {
        assertTrue(OpenCodeGoClient.isPtBr(java.util.Locale("pt", "BR")))
        assertFalse(OpenCodeGoClient.isPtBr(java.util.Locale.US))
        assertFalse(OpenCodeGoClient.isPtBr(java.util.Locale("pt", "PT")))
    }
}
