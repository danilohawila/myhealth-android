package com.myhealth.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.myhealth.app.data.ai.ChatMessage
import com.myhealth.app.data.ai.OpenCodeGoClient
import com.myhealth.app.data.health.HealthConnectManager
import com.myhealth.app.data.health.HealthContextPayload
import com.myhealth.app.data.health.UserProfile
import com.myhealth.app.data.health.WorkoutPhotoOcr
import com.myhealth.app.data.local.AppDatabase
import com.myhealth.app.data.local.ChatMessageEntity
import com.myhealth.app.data.local.SettingsRepository
import com.myhealth.app.data.local.UserSettings
import com.myhealth.app.data.local.WorkoutNoteEntity
import com.myhealth.app.data.update.GitHubUpdateClient
import com.myhealth.app.data.update.InstallResult
import com.myhealth.app.data.update.ReleaseInfo
import com.myhealth.app.data.update.UpdateCheckResult
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DashboardUiState(
    val isHealthConnectAvailable: Boolean = false,
    val hasPermissions: Boolean = false,
    val isLoadingMetrics: Boolean = false,
    val isEvaluating: Boolean = false,
    val isExtractingWorkout: Boolean = false,
    val isSendingChat: Boolean = false,
    val isLoadingModels: Boolean = false,
    val availableModels: List<String> = emptyList(),
    val healthContext: HealthContextPayload? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val currentVersion: String = "",
    val isCheckingUpdate: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val availableRelease: ReleaseInfo? = null,
    val updateStatusMessage: String? = null
)

class MyHealthViewModel(application: Application) : AndroidViewModel(application) {
    val healthManager = HealthConnectManager(application)
    private val aiClient = OpenCodeGoClient()
    private val updateClient = GitHubUpdateClient()
    private val settingsRepo = SettingsRepository(application)
    private val chatDao = AppDatabase.getInstance(application).chatDao()
    private val workoutNoteDao = AppDatabase.getInstance(application).workoutNoteDao()

    private val _uiState = MutableStateFlow(
        DashboardUiState(
            isHealthConnectAvailable = healthManager.isAvailable(),
            currentVersion = runCatching {
                application.packageManager.getPackageInfo(application.packageName, 0).versionName ?: "0.0.0"
            }.getOrDefault("0.0.0")
        )
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = chatDao.observeChatMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestEvaluation: StateFlow<ChatMessageEntity?> = chatDao.observeLatestEvaluation()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val workoutNotes: StateFlow<List<WorkoutNoteEntity>> = workoutNoteDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refreshHealthData()
    }

    fun refreshHealthData() {
        viewModelScope.launch {
            val available = healthManager.isAvailable()
            if (!available) {
                _uiState.update { it.copy(isHealthConnectAvailable = false, hasPermissions = false) }
                return@launch
            }
            val granted = healthManager.hasAllPermissions()
            _uiState.update { it.copy(isHealthConnectAvailable = true, hasPermissions = granted) }
            if (!granted) return@launch

            _uiState.update { it.copy(isLoadingMetrics = true, errorMessage = null) }
            val days = settingsRepo.settingsFlow.first().contextDays
            runCatching { healthManager.fetchHealthContext(days) }
                .onSuccess { payload ->
                    _uiState.update { it.copy(isLoadingMetrics = false, healthContext = payload) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isLoadingMetrics = false, errorMessage = "Erro ao ler Health Connect: ${err.message}")
                    }
                }
        }
    }

    fun setContextDays(days: Int) {
        viewModelScope.launch {
            settingsRepo.saveContextDays(days)
            refreshHealthData()
        }
    }

    fun toggleCheckInTag(tag: String) {
        viewModelScope.launch {
            val current = settings.value.dailyCheckInTags
            val updated = if (tag in current) current - tag else current + tag
            settingsRepo.saveDailyCheckIn(updated)
        }
    }

    fun extractWorkoutFromPhoto(uri: Uri, dateIso: String = LocalDate.now().toString()) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExtractingWorkout = true, errorMessage = null) }
            val result = withContext(Dispatchers.IO) {
                WorkoutPhotoOcr.extractText(getApplication(), uri)
            }
            result.onSuccess { text ->
                workoutNoteDao.upsert(WorkoutNoteEntity(dateIso = dateIso, content = text))
                _uiState.update { it.copy(isExtractingWorkout = false) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isExtractingWorkout = false,
                        errorMessage = "Erro ao ler foto do treino: ${err.message}"
                    )
                }
            }
        }
    }

    fun saveWorkoutNote(dateIso: String, content: String) {
        viewModelScope.launch {
            val trimmed = content.trim()
            if (trimmed.isEmpty()) {
                workoutNoteDao.deleteByDate(dateIso)
            } else {
                workoutNoteDao.upsert(WorkoutNoteEntity(dateIso = dateIso, content = trimmed))
            }
        }
    }

    private suspend fun formatWorkoutNotesForWindow(windowDays: Int): String? {
        val fromDate = LocalDate.now().minusDays((windowDays - 1).coerceAtLeast(0).toLong()).toString()
        val notes = workoutNoteDao.getFromDate(fromDate)
        if (notes.isEmpty()) return null
        return notes.joinToString("\n\n") { "[${it.dateIso}]\n${it.content}" }
    }

    fun evaluateToday(checkInNote: String? = null) {
        viewModelScope.launch {
            val currentSettings = settingsRepo.settingsFlow.first()
            if (currentSettings.apiKey.isBlank()) {
                _uiState.update { it.copy(errorMessage = "Configure sua API Key do OpenCode Go na aba Config.") }
                return@launch
            }
            val context = _uiState.value.healthContext ?: run {
                _uiState.update { it.copy(errorMessage = "Sincronize os dados do Health Connect primeiro.") }
                return@launch
            }

            _uiState.update { it.copy(isEvaluating = true, errorMessage = null) }
            val basePrompt = if (context.windowDays == 1) {
                "Como meu coach especialista, faça um briefing apenas do meu dia de hoje: 1) leitura rápida do meu estado atual, 2) ponto forte do dia, 3) principal ponto de atenção e 4) plano de ação prático para hoje (treino/movimento, recuperação e sono)."
            } else {
                "Como meu coach especialista, faça um briefing do meu dia de hoje comparado à minha média recente: 1) leitura rápida do meu estado atual, 2) ponto forte do dia, 3) principal ponto de atenção e 4) plano de ação prático para hoje (treino/movimento, recuperação e sono)."
            }
            val trimmedNote = checkInNote?.trim()
            val workoutsText = formatWorkoutNotesForWindow(context.windowDays)
            val userPrompt = buildString {
                append(basePrompt)
                if (!trimmedNote.isNullOrEmpty()) {
                    append("\n\nCheck-in subjetivo de hoje: $trimmedNote")
                }
                if (workoutsText != null) {
                    append("\n\nTreinos registrados (via foto do quadro):\n$workoutsText")
                }
            }
            val profile = currentSettings.toUserProfile()
            val messages = listOf(
                ChatMessage("system", aiClient.buildSystemPrompt(context, profile)),
                ChatMessage("user", userPrompt)
            )
            aiClient.chatCompletion(
                apiKey = currentSettings.apiKey,
                model = currentSettings.selectedModel,
                messages = messages,
                baseUrl = currentSettings.baseUrl
            ).onSuccess { reply ->
                chatDao.insert(
                    ChatMessageEntity(
                        role = "assistant",
                        content = reply,
                        isDailyEvaluation = true,
                        windowDays = context.windowDays
                    )
                )
                _uiState.update { it.copy(isEvaluating = false) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isEvaluating = false, errorMessage = "Erro OpenCode Go: ${err.message}")
                }
            }
        }
    }

    fun sendChatMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            val currentSettings = settingsRepo.settingsFlow.first()
            if (currentSettings.apiKey.isBlank()) {
                _uiState.update { it.copy(errorMessage = "Configure sua API Key do OpenCode Go na aba Config.") }
                return@launch
            }

            chatDao.insert(ChatMessageEntity(role = "user", content = trimmed))
            _uiState.update { it.copy(isSendingChat = true, errorMessage = null) }

            val context = _uiState.value.healthContext
                ?: if (healthManager.hasAllPermissions()) healthManager.fetchHealthContext(currentSettings.contextDays) else null

            val baseSystemContent = if (context != null) {
                aiClient.buildSystemPrompt(context, currentSettings.toUserProfile())
            } else {
                "Você é o assistente de saúde MyHealth. Responda em português do Brasil. (Dados do Health Connect ainda não concedidos.)"
            }
            val withCheckIn = if (currentSettings.dailyCheckInTags.isNotEmpty()) {
                "$baseSystemContent\n\nCheck-in subjetivo de hoje do usuário: ${currentSettings.dailyCheckInTags.joinToString(", ")}."
            } else {
                baseSystemContent
            }
            val workoutsText = formatWorkoutNotesForWindow(context?.windowDays ?: currentSettings.contextDays)
            val systemContent = if (workoutsText != null) {
                "$withCheckIn\n\nTreinos recentes registrados pelo usuário (via foto do quadro):\n$workoutsText"
            } else {
                withCheckIn
            }

            val history = chatDao.observeChatMessages().first().takeLast(12)
            val messages = buildList {
                add(ChatMessage("system", systemContent))
                history.forEach { add(ChatMessage(it.role, it.content)) }
            }

            aiClient.chatCompletion(
                apiKey = currentSettings.apiKey,
                model = currentSettings.selectedModel,
                messages = messages,
                baseUrl = currentSettings.baseUrl
            ).onSuccess { reply ->
                chatDao.insert(ChatMessageEntity(role = "assistant", content = reply))
                _uiState.update { it.copy(isSendingChat = false) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isSendingChat = false, errorMessage = "Erro OpenCode Go: ${err.message}")
                }
            }
        }
    }

    fun loadModels(apiKey: String, baseUrl: String) {
        viewModelScope.launch {
            if (apiKey.isBlank()) {
                _uiState.update { it.copy(errorMessage = "Informe a API Key antes de testar.") }
                return@launch
            }
            _uiState.update { it.copy(isLoadingModels = true, errorMessage = null, statusMessage = null) }
            aiClient.listModels(apiKey, baseUrl)
                .onSuccess { models ->
                    _uiState.update {
                        it.copy(
                            isLoadingModels = false,
                            availableModels = models,
                            statusMessage = "${models.size} modelos carregados com sucesso!"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingModels = false,
                            errorMessage = "Falha ao conectar no OpenCode Go: ${err.message}"
                        )
                    }
                }
        }
    }

    fun saveSettings(
        apiKey: String,
        model: String,
        baseUrl: String,
        contextDays: Int,
        stepGoal: Long = 8000L,
        age: Int? = null,
        heightCm: Double? = null,
        biologicalSex: String = "",
        goal: String = "",
        githubToken: String = ""
    ) {
        viewModelScope.launch {
            settingsRepo.saveApiKey(apiKey)
            settingsRepo.saveModel(model)
            settingsRepo.saveBaseUrl(baseUrl)
            settingsRepo.saveContextDays(contextDays)
            settingsRepo.saveProfile(stepGoal, age, heightCm, biologicalSex, goal)
            settingsRepo.saveGithubToken(githubToken)
            _uiState.update { it.copy(statusMessage = "Configurações salvas.") }
            refreshHealthData()
        }
    }

    fun checkForUpdates(tokenOverride: String? = null) {
        viewModelScope.launch {
            val token = tokenOverride ?: settingsRepo.settingsFlow.first().githubToken
            if (tokenOverride != null) {
                settingsRepo.saveGithubToken(tokenOverride)
            }
            _uiState.update {
                it.copy(
                    isCheckingUpdate = true,
                    availableRelease = null,
                    updateStatusMessage = null
                )
            }
            val current = _uiState.value.currentVersion.ifBlank { "0.0.0" }
            updateClient.checkLatestRelease(current, token)
                .onSuccess { result ->
                    when (result) {
                        is UpdateCheckResult.UpToDate -> _uiState.update {
                            it.copy(
                                isCheckingUpdate = false,
                                updateStatusMessage = "Você já está na versão mais recente (v${result.currentVersion})."
                            )
                        }
                        is UpdateCheckResult.UpdateAvailable -> _uiState.update {
                            it.copy(
                                isCheckingUpdate = false,
                                availableRelease = result.release,
                                updateStatusMessage = "Nova versão disponível: ${result.release.tagName}"
                            )
                        }
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            updateStatusMessage = err.message ?: "Erro ao verificar atualizações."
                        )
                    }
                }
        }
    }

    fun downloadAndInstallUpdate(tokenOverride: String? = null) {
        val release = _uiState.value.availableRelease ?: return
        viewModelScope.launch {
            val token = tokenOverride ?: settingsRepo.settingsFlow.first().githubToken
            _uiState.update {
                it.copy(
                    isDownloadingUpdate = true,
                    updateStatusMessage = "Baixando ${release.tagName}..."
                )
            }
            updateClient.downloadApk(getApplication(), release, token)
                .onSuccess { apkFile ->
                    val installResult = updateClient.installApk(getApplication(), apkFile)
                    _uiState.update {
                        it.copy(
                            isDownloadingUpdate = false,
                            updateStatusMessage = when (installResult) {
                                InstallResult.Launched -> "Instalador aberto para ${release.tagName}."
                                InstallResult.PermissionRequired -> "Autorize 'Instalar apps desconhecidos' nas configurações e toque em Baixar e instalar novamente."
                            }
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isDownloadingUpdate = false,
                            updateStatusMessage = err.message ?: "Erro ao baixar atualização."
                        )
                    }
                }
        }
    }

    private fun UserSettings.toUserProfile(): UserProfile = UserProfile(
        stepGoal = stepGoal,
        age = age,
        heightCm = heightCm,
        biologicalSex = biologicalSex,
        goal = goal
    )

    fun clearChat() {
        viewModelScope.launch {
            chatDao.clearChat()
            _uiState.update { it.copy(statusMessage = "Histórico de chat limpo.") }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }
}
