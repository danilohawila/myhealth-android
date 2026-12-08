package com.myhealth.app.data.ai

import com.myhealth.app.data.health.HealthContextPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
data class ChatMessage(
    val role: String,
    val content: String
)

@Serializable
private data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val temperature: Double = 0.4
)

@Serializable
private data class ChatCompletionResponse(
    val choices: List<Choice> = emptyList()
) {
    @Serializable
    data class Choice(
        val message: ChatMessage? = null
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

    suspend fun listModels(
        apiKey: String,
        baseUrl: String = DEFAULT_BASE_URL,
        sessionId: String = UUID.randomUUID().toString()
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = baseUrl.trimEnd('/')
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
            val cleanBase = baseUrl.trimEnd('/')
            val payload = json.encodeToString(
                ChatCompletionRequest(
                    model = model.trim(),
                    messages = messages
                )
            )
            val request = Request.Builder()
                .url("$cleanBase/chat/completions")
                .addHeader("Authorization", "Bearer ${apiKey.trim()}")
                .addHeader("x-opencode-session", sessionId)
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}: ${body.take(250)}")
                }
                val parsed = json.decodeFromString<ChatCompletionResponse>(body)
                parsed.choices.firstOrNull()?.message?.content?.trim()
                    ?: error("Resposta vazia do modelo.")
            }
        }
    }

    fun buildSystemPrompt(context: HealthContextPayload): String {
        val windowLabel = if (context.windowDays == 1) "hoje (últimas 24h)" else "últimos ${context.windowDays} dias"
        val comparisonGuideline = if (context.windowDays == 1) {
            "- Analise os dados de hoje de forma isolada (sem comparação com médias anteriores)."
        } else {
            "- Compare o dia de hoje com a média da janela (${context.windowDays}d)."
        }
        return """
            Você é o analista pessoal de saúde e performance do usuário no app MyHealth.
            Responda sempre em português do Brasil, de forma objetiva, prática e empática.
            Não faça diagnósticos médicos; quando notar sinais persistentes de alerta (ex: SpO2 baixa, FC de repouso muito elevada, privação severa de sono), sugira acompanhamento profissional.

            Abaixo estão as métricas reais coletadas do Health Connect ($windowLabel):
            ${context.toPromptJson()}

            Diretrizes de análise:
            $comparisonGuideline
            - Avalie sono (duração e estágios Deep/REM quando disponíveis), atividade (passos e treinos recentes) e recuperação (FC/HRV/SpO2 quando disponíveis).
            - Dê recomendações práticas para hoje (ex: intensidade de treino, hidratação, horário de dormir).
        """.trimIndent()
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://opencode.ai/zen/go/v1"
        const val DEFAULT_MODEL = "glm-4.5"
    }
}
