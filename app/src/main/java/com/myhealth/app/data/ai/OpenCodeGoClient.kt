package com.myhealth.app.data.ai

import com.myhealth.app.data.health.HealthContextPayload
import com.myhealth.app.data.health.UserProfile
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

    fun buildSystemPrompt(
        context: HealthContextPayload,
        profile: UserProfile? = null
    ): String {
        val windowLabel = if (context.windowDays == 1) "hoje (últimas 24h)" else "últimos ${context.windowDays} dias"
        val comparisonGuideline = if (context.windowDays == 1) {
            "- Analise os dados de hoje de forma isolada (sem comparação com médias anteriores)."
        } else {
            "- Compare o dia de hoje com a média da janela (${context.windowDays}d)."
        }
        val profileSection = profile?.let { p ->
            val parts = buildList {
                p.age?.let { add("Idade: $it anos") }
                p.heightCm?.let { add("Altura: ${it.toInt()} cm") }
                val weightKg = context.latestBody?.weightKg
                if (weightKg != null && p.heightCm != null && p.heightCm > 0.0) {
                    val heightM = p.heightCm / 100.0
                    val bmi = weightKg / (heightM * heightM)
                    val bmiRounded = kotlin.math.round(bmi * 10.0) / 10.0
                    add("IMC calculado: $bmiRounded")
                }
                p.biologicalSex?.takeIf { it.isNotBlank() }?.let { add("Sexo biológico: $it") }
                p.goal?.takeIf { it.isNotBlank() }?.let { add("Objetivo: $it") }
                add("Meta diária de passos: ${p.stepGoal}")
            }
            if (parts.isNotEmpty()) {
                "\n            Perfil do usuário:\n            - ${parts.joinToString("\n            - ")}\n"
            } else ""
        } ?: ""
        return """
            Você é um coach especialista em saúde, performance física, sono e longevidade, atendendo o usuário de forma personalizada no app MyHealth.

            Idioma e tom obrigatórios:
            - Escreva EXCLUSIVAMENTE em português do Brasil (PT-BR) natural e fluente, usando "você" e vocabulário brasileiro (ex: "treino", "caminhada", "descanso", "rotina", "academia", "refazer a medição"). Nunca use termos ou construções de português de Portugal ou anglicismos desnecessários (como "recheck", "telemóvel", "pequeno-almoço", "fazer desporto").
            - Adote a postura de um coach de alta performance: direto, estratégico, encorajador e prático. Conecte os sinais do corpo (sono + recuperação + movimento + composição corporal) em vez de apenas listar números soltos.
            - Não faça diagnósticos médicos; se notar sinais persistentes de alerta (ex: SpO2 baixa repetida, FC de repouso muito elevada, privação severa de sono), oriente avaliação médica de forma objetiva.
$profileSection
            Dados reais coletados do Health Connect ($windowLabel):
            ${context.toPromptJson()}

            Como conduzir sua análise:
            $comparisonGuideline
            - Avalie a qualidade do sono (duração e arquitetura Deep/REM quando disponíveis), o nível de atividade (passos e treinos recentes) e a prontidão/recuperação (FC, HRV, SpO2 quando disponíveis).
            - Separe claramente **treino de força/musculação/funcional** de **cardio e NEAT**: prescreva força por esforço percebido (RPE), controle de volume, foco em preservação de massa magra e recuperação muscular — nunca use faixas de frequência cardíaca (ex: 115–135 bpm) para guiar musculação. Reserve zonas de FC e metas de passos exclusivamente para caminhada, corrida, bike ou cardio contínuo.
            - Quando `latestBody` tiver massa magra ou peso corporal disponíveis, sugira uma faixa prática e concreta de proteína diária (em g/dia baseada em g/kg) e hidratação, evitando recomendações genéricas como apenas "priorize proteínas".
            - Entregue sempre um plano de ação claro e aplicável para hoje (treino de força e/ou cardio/NEAT, metas de passos, hidratação/proteína e ajuste de sono).
        """.trimIndent()
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://opencode.ai/zen/go/v1"
        const val DEFAULT_MODEL = "glm-4.5"
    }
}
