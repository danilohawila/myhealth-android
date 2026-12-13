package com.myhealth.app.data.ai

import com.myhealth.app.data.health.HealthContextPayload
import com.myhealth.app.data.health.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
data class ChatMessage(
    val role: String,
    val content: String,
    val imageDataUris: List<String> = emptyList()
)

@Serializable
private data class WireChatMessage(
    val role: String,
    val content: JsonElement
)

private fun ChatMessage.toWireMessage(): WireChatMessage {
    if (imageDataUris.isEmpty()) {
        return WireChatMessage(role = role, content = JsonPrimitive(content))
    }
    val parts = buildJsonArray {
        if (content.isNotBlank()) {
            add(buildJsonObject {
                put("type", "text")
                put("text", content)
            })
        }
        imageDataUris.forEach { uri ->
            add(buildJsonObject {
                put("type", "image_url")
                putJsonObject("image_url") {
                    put("url", uri)
                }
            })
        }
    }
    return WireChatMessage(role = role, content = parts)
}

@Serializable
private data class ChatCompletionRequest(
    val model: String,
    val messages: List<WireChatMessage>,
    val temperature: Double = 0.4
)

@Serializable
private data class StreamChatCompletionRequest(
    val model: String,
    val messages: List<WireChatMessage>,
    val temperature: Double = 0.4,
    val stream: Boolean = true
)

@Serializable
private data class ResponseMessage(
    val role: String = "",
    val content: String? = null
)

@Serializable
private data class StreamChunkResponse(
    val choices: List<StreamChoice> = emptyList()
) {
    @Serializable
    data class StreamChoice(
        val delta: StreamDelta? = null,
        val message: ResponseMessage? = null
    )

    @Serializable
    data class StreamDelta(
        val content: String? = null
    )
}

@Serializable
private data class ChatCompletionResponse(
    val choices: List<Choice> = emptyList()
) {
    @Serializable
    data class Choice(
        val message: ResponseMessage? = null
    )
}

@Serializable
private data class ModelsResponse(
    val data: List<ModelItem> = emptyList()
) {
    @Serializable
    data class ModelItem(
        val id: String
    )
}

class OpenCodeGoClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun requireValidBaseUrl(baseUrl: String): String {
        require(isValidBaseUrl(baseUrl)) {
            "Invalid base URL: must use https:// (or http://localhost for local testing)."
        }
        return baseUrl.trimEnd('/')
    }

    suspend fun listModels(
        apiKey: String,
        baseUrl: String = DEFAULT_BASE_URL,
        sessionId: String = UUID.randomUUID().toString()
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = requireValidBaseUrl(baseUrl)
            val request = Request.Builder()
                .url("$cleanBase/models")
                .addHeader("Authorization", "Bearer ${apiKey.trim()}")
                .addHeader("x-opencode-session", sessionId)
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}: ${body.take(200)}")
                }
                val parsed = json.decodeFromString<ModelsResponse>(body)
                parsed.data.map { it.id }.sorted()
            }
        }
    }

    suspend fun chatCompletion(
        apiKey: String,
        model: String,
        messages: List<ChatMessage>,
        baseUrl: String = DEFAULT_BASE_URL,
        sessionId: String = UUID.randomUUID().toString()
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = requireValidBaseUrl(baseUrl)
            val payload = json.encodeToString(
                ChatCompletionRequest(
                    model = model.trim(),
                    messages = messages.map { it.toWireMessage() }
                )
            )
            val request = Request.Builder()
                .url("$cleanBase/chat/completions")
                .addHeader("Authorization", "Bearer ${apiKey.trim()}")
                .addHeader("x-opencode-session", sessionId)
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            val retryDelaysMs = listOf(500L, 1500L)
            var lastError: Throwable? = null
            for (attempt in 0..retryDelaysMs.size) {
                try {
                    httpClient.newCall(request).execute().use { response ->
                        val body = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            if (response.code in listOf(429, 502, 503, 504) && attempt < retryDelaysMs.size) {
                                lastError = IllegalStateException("HTTP ${response.code}: ${body.take(250)}")
                            } else {
                                error("HTTP ${response.code}: ${body.take(250)}")
                            }
                        } else {
                            val parsed = json.decodeFromString<ChatCompletionResponse>(body)
                            return@runCatching parsed.choices.firstOrNull()?.message?.content?.trim()
                                ?: error("Resposta vazia do modelo.")
                        }
                    }
                } catch (e: IOException) {
                    if (attempt < retryDelaysMs.size) {
                        lastError = e
                    } else {
                        throw e
                    }
                }
                delay(retryDelaysMs[attempt])
            }
            throw (lastError ?: IllegalStateException("Falha na requisição."))
        }
    }

    suspend fun chatCompletionStream(
        apiKey: String,
        model: String,
        messages: List<ChatMessage>,
        baseUrl: String = DEFAULT_BASE_URL,
        sessionId: String = UUID.randomUUID().toString(),
        onPartial: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isValidBaseUrl(baseUrl)) {
            return@withContext Result.failure(
                IllegalArgumentException("Invalid base URL: must use https:// (or http://localhost for local testing).")
            )
        }
        val cleanBase = baseUrl.trimEnd('/')
        val payload = json.encodeToString(
            StreamChatCompletionRequest(
                model = model.trim(),
                messages = messages.map { it.toWireMessage() },
                stream = true
            )
        )
        val request = Request.Builder()
            .url("$cleanBase/chat/completions")
            .addHeader("Authorization", "Bearer ${apiKey.trim()}")
            .addHeader("x-opencode-session", sessionId)
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "text/event-stream")
            .post(payload.toRequestBody(jsonMediaType))
            .build()

        val call = httpClient.newCall(request)
        val streamResult = try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    if (response.code in listOf(400, 404, 422)) {
                        return@withContext chatCompletion(apiKey, model, messages, baseUrl, sessionId)
                            .onSuccess { onPartial(it) }
                    }
                    val body = response.body?.string().orEmpty()
                    error("HTTP ${response.code}: ${body.take(250)}")
                }
                val contentType = response.header("Content-Type").orEmpty()
                if (contentType.contains("application/json", ignoreCase = true)) {
                    val body = response.body?.string().orEmpty()
                    val parsed = json.decodeFromString<ChatCompletionResponse>(body)
                    val text = parsed.choices.firstOrNull()?.message?.content?.trim()
                        ?: error("Resposta vazia do modelo.")
                    onPartial(text)
                    return@withContext Result.success(text)
                }
                val source = response.body?.source()
                    ?: return@withContext chatCompletion(apiKey, model, messages, baseUrl, sessionId)
                        .onSuccess { onPartial(it) }
                val acc = StringBuilder()
                while (!source.exhausted()) {
                    currentCoroutineContext().ensureActive()
                    val line = source.readUtf8Line() ?: break
                    if (line.startsWith("data:")) {
                        val data = line.removePrefix("data:").trim()
                        if (data == "[DONE]") break
                        val delta = extractSseDelta(data)
                        if (!delta.isNullOrEmpty()) {
                            acc.append(delta)
                            onPartial(acc.toString())
                        }
                    }
                }
                Result.success(acc.toString().trim())
            }
        } catch (ce: CancellationException) {
            call.cancel()
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }

        return@withContext streamResult.fold(
            onSuccess = { text ->
                if (text.isNotBlank()) {
                    Result.success(text)
                } else {
                    chatCompletion(apiKey, model, messages, baseUrl, sessionId)
                        .onSuccess { onPartial(it) }
                }
            },
            onFailure = { err -> Result.failure(err) }
        )
    }

    fun buildSystemPrompt(
        context: HealthContextPayload,
        profile: UserProfile? = null,
        locale: Locale = Locale.getDefault()
    ): String = CoachPromptBuilder.buildSystemPrompt(context, profile, locale)

    companion object {
        const val DEFAULT_BASE_URL = "https://opencode.ai/zen/go/v1"
        const val DEFAULT_MODEL = "glm-4.5"
        private val streamJson = Json { ignoreUnknownKeys = true }

        fun isPtBr(locale: Locale = Locale.getDefault()): Boolean =
            CoachPromptBuilder.isPtBr(locale)

        fun extractSseDelta(dataPayload: String): String? {
            val trimmed = dataPayload.trim()
            if (trimmed.isEmpty() || trimmed == "[DONE]") return null
            val chunk = runCatching { streamJson.decodeFromString<StreamChunkResponse>(trimmed) }.getOrNull()
                ?: return null
            val choice = chunk.choices.firstOrNull() ?: return null
            return choice.delta?.content ?: choice.message?.content
        }

        fun isValidBaseUrl(url: String): Boolean {
            val trimmed = url.trim()
            if (trimmed.isEmpty()) return false
            val uri = runCatching { java.net.URI(trimmed) }.getOrNull() ?: return false
            val scheme = uri.scheme?.lowercase() ?: return false
            val host = uri.host?.lowercase() ?: return false
            if (host.isBlank()) return false
            if (scheme == "https") return true
            return scheme == "http" && host in setOf("localhost", "127.0.0.1", "10.0.2.2", "::1", "[::1]")
        }
    }
}
