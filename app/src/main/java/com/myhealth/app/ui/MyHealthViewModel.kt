package com.myhealth.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.myhealth.app.R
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
                        it.copy(
                            isLoadingMetrics = false,
                            errorMessage = getApplication<Application>().getString(R.string.err_hc_read_fmt, err.message ?: "")
                        )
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
                        errorMessage = getApplication<Application>().getString(R.string.err_workout_ocr_fmt, err.message ?: "")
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
                _uiState.update { it.copy(errorMessage = getApplication<Application>().getString(R.string.err_configure_api_key)) }
                return@launch
            }
            val context = _uiState.value.healthContext ?: run {
                _uiState.update { it.copy(errorMessage = getApplication<Application>().getString(R.string.err_sync_hc_first)) }
                return@launch
            }

            _uiState.update { it.copy(isEvaluating = true, errorMessage = null) }
            val ptBr = OpenCodeGoClient.isPtBr()
            val basePrompt = if (ptBr) {
                if (context.windowDays == 1) {
                    "Como meu coach especialista, faça um briefing apenas do meu dia de hoje: 1) leitura rápida do meu estado atual, 2) ponto forte do dia, 3) principal ponto de atenção e 4) plano de ação prático para hoje (treino/movimento, recuperação e sono)."
                } else {
                    "Como meu coach especialista, faça um briefing do meu dia de hoje comparado à minha média recente: 1) leitura rápida do meu estado atual, 2) ponto forte do dia, 3) principal ponto de atenção e 4) plano de ação prático para hoje (treino/movimento, recuperação e sono)."
                }
            } else {
                if (context.windowDays == 1) {
                    "As my expert coach, give me a briefing for today only: 1) quick read of my current state, 2) key strength of the day, 3) main area of attention, and 4) practical action plan for today (training/movement, recovery, and sleep)."
                } else {
                    "As my expert coach, give me a briefing comparing today against my recent average: 1) quick read of my current state, 2) key strength of the day, 3) main area of attention, and 4) practical action plan for today (training/movement, recovery, and sleep)."
                }
            }
            val trimmedNote = checkInNote?.trim()
            val workoutsText = formatWorkoutNotesForWindow(context.windowDays)
            val userPrompt = buildString {
                append(basePrompt)
                if (!trimmedNote.isNullOrEmpty()) {
                    val label = if (ptBr) "Check-in subjetivo de hoje" else "Today's subjective check-in"
                    append("\n\n$label: $trimmedNote")
                }
                if (workoutsText != null) {
                    val label = if (ptBr) "Treinos registrados (via foto do quadro)" else "Logged workouts (via whiteboard photo)"
                    append("\n\n$label:\n$workoutsText")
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
                    it.copy(
                        isEvaluating = false,
                        errorMessage = getApplication<Application>().getString(R.string.err_opencode_fmt, err.message ?: "")
                    )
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

            val ptBr = OpenCodeGoClient.isPtBr()
            val baseSystemContent = if (context != null) {
                aiClient.buildSystemPrompt(context, currentSettings.toUserProfile())
            } else {
                if (ptBr) {
                    "Você é o assistente de saúde MyHealth. Responda em português do Brasil. (Dados do Health Connect ainda não concedidos.)"
                } else {
                    "You are the MyHealth health assistant. Respond in English. (Health Connect permissions not yet granted.)"
                }
            }
            val withCheckIn = if (currentSettings.dailyCheckInTags.isNotEmpty()) {
                val label = if (ptBr) "Check-in subjetivo de hoje do usuário" else "User's subjective check-in today"
                "$baseSystemContent\n\n$label: ${currentSettings.dailyCheckInTags.joinToString(", ")}."
            } else {
                baseSystemContent
            }
            val workoutsText = formatWorkoutNotesForWindow(context?.windowDays ?: currentSettings.contextDays)
            val systemContent = if (workoutsText != null) {
                val label = if (ptBr) "Treinos recentes registrados pelo usuário (via foto do quadro)" else "Recent workouts logged by the user (via whiteboard photo)"
                "$withCheckIn\n\n$label:\n$workoutsText"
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
                    it.copy(
                        isSendingChat = false,
                        errorMessage = getApplication<Application>().getString(R.string.err_opencode_fmt, err.message ?: "")
                    )
                }
            }
        }
    }

    fun loadModels(apiKey: String, baseUrl: String) {
        viewModelScope.launch {
            if (apiKey.isBlank()) {
                _uiState.update { it.copy(errorMessage = getApplication<Application>().getString(R.string.err_enter_api_key_first)) }
                return@launch
            }
            _uiState.update { it.copy(isLoadingModels = true, errorMessage = null, statusMessage = null) }
            aiClient.listModels(apiKey, baseUrl)
                .onSuccess { models ->
                    _uiState.update {
                        it.copy(
                            isLoadingModels = false,
                            availableModels = models,
                            statusMessage = getApplication<Application>().getString(R.string.status_models_loaded_fmt, models.size)
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingModels = false,
                            errorMessage = getApplication<Application>().getString(R.string.err_connect_opencode_fmt, err.message ?: "")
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
        goal: String = ""
    ) {
        viewModelScope.launch {
            settingsRepo.saveApiKey(apiKey)
            settingsRepo.saveModel(model)
            settingsRepo.saveBaseUrl(baseUrl)
            settingsRepo.saveContextDays(contextDays)
            settingsRepo.saveProfile(stepGoal, age, heightCm, biologicalSex, goal)
            _uiState.update { it.copy(statusMessage = getApplication<Application>().getString(R.string.status_settings_saved)) }
            refreshHealthData()
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingUpdate = true,
                    availableRelease = null,
                    updateStatusMessage = null
                )
            }
            val current = _uiState.value.currentVersion.ifBlank { "0.0.0" }
            updateClient.checkLatestRelease(current)
                .onSuccess { result ->
                    when (result) {
                        is UpdateCheckResult.UpToDate -> _uiState.update {
                            it.copy(
                                isCheckingUpdate = false,
                                updateStatusMessage = getApplication<Application>().getString(R.string.status_up_to_date_fmt, result.currentVersion)
                            )
                        }
                        is UpdateCheckResult.UpdateAvailable -> _uiState.update {
                            it.copy(
                                isCheckingUpdate = false,
                                availableRelease = result.release,
                                updateStatusMessage = getApplication<Application>().getString(R.string.status_update_available_fmt, result.release.tagName)
                            )
                        }
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            updateStatusMessage = err.message ?: getApplication<Application>().getString(R.string.err_check_updates)
                        )
                    }
                }
        }
    }

    fun downloadAndInstallUpdate() {
        val release = _uiState.value.availableRelease ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingUpdate = true,
                    updateStatusMessage = getApplication<Application>().getString(R.string.status_downloading_fmt, release.tagName)
                )
            }
            updateClient.downloadApk(getApplication(), release)
                .onSuccess { apkFile ->
                    val installResult = updateClient.installApk(getApplication(), apkFile)
                    _uiState.update {
                        it.copy(
                            isDownloadingUpdate = false,
                            updateStatusMessage = when (installResult) {
                                InstallResult.Launched -> getApplication<Application>().getString(R.string.status_installer_launched_fmt, release.tagName)
                                InstallResult.PermissionRequired -> getApplication<Application>().getString(R.string.status_install_permission_required)
                            }
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isDownloadingUpdate = false,
                            updateStatusMessage = err.message ?: getApplication<Application>().getString(R.string.err_download_update)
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
            _uiState.update { it.copy(statusMessage = getApplication<Application>().getString(R.string.status_chat_cleared)) }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }
}
