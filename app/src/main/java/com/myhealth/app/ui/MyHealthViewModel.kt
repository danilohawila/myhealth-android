package com.myhealth.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.myhealth.app.R
import com.myhealth.app.data.ai.CoachRepository
import com.myhealth.app.data.ai.OpenCodeGoClient
import com.myhealth.app.data.health.HealthConnectManager
import com.myhealth.app.data.health.HealthContextPayload
import com.myhealth.app.data.health.HealthInsights
import com.myhealth.app.data.health.HealthReportFormatter
import com.myhealth.app.data.health.HealthRepository
import com.myhealth.app.data.local.AppDatabase
import com.myhealth.app.data.local.ChatMessageEntity
import com.myhealth.app.data.local.MediaAttachmentEntity
import com.myhealth.app.data.local.MediaStorage
import com.myhealth.app.data.local.ProfileOptions
import com.myhealth.app.data.local.SettingsRepository
import com.myhealth.app.data.local.UserSettings
import com.myhealth.app.data.local.toUserProfile
import com.myhealth.app.data.update.GitHubUpdateClient
import com.myhealth.app.data.update.InstallResult
import com.myhealth.app.data.update.ReleaseInfo
import com.myhealth.app.data.update.UpdateCheckResult
import com.myhealth.app.data.worker.MorningBriefingScheduler
import com.myhealth.app.widget.MyHealthWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DashboardUiState(
    val isHealthConnectAvailable: Boolean = false,
    val hasPermissions: Boolean = false,
    val missingPermissionsCount: Int = 0,
    val hasBackgroundHealthPermission: Boolean = false,
    val isLoadingMetrics: Boolean = false,
    val isEvaluating: Boolean = false,
    val isExtractingWorkout: Boolean = false,
    val isSendingChat: Boolean = false,
    val streamingBriefingText: String? = null,
    val streamingChatText: String? = null,
    val isLoadingModels: Boolean = false,
    val availableModels: List<String> = emptyList(),
    val healthContext: HealthContextPayload? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val showAiConsentDialog: Boolean = false,
    val currentVersion: String = "",
    val isCheckingUpdate: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val availableRelease: ReleaseInfo? = null,
    val updateStatusMessage: String? = null
)

class MyHealthViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val settingsRepo = SettingsRepository(application)
    private val healthRepo = HealthRepository(
        context = application,
        healthManager = HealthConnectManager(application)
    )
    private val coachRepo = CoachRepository(
        aiClient = OpenCodeGoClient(),
        chatDao = db.chatDao(),
        mediaDao = db.mediaAttachmentDao()
    )
    private val updateClient = GitHubUpdateClient()

    val healthManager: HealthConnectManager
        get() = healthRepo.healthManager

    private sealed interface PendingAiAction {
        data class Evaluate(val checkInNote: String?) : PendingAiAction
        data class Chat(val text: String, val imageUris: List<Uri>) : PendingAiAction
        data class AttachMedia(val uris: List<Uri>, val dateIso: String) : PendingAiAction
    }

    private var pendingAiAction: PendingAiAction? = null
    private var briefingJob: Job? = null
    private var chatJob: Job? = null

    private val _uiState = MutableStateFlow(
        DashboardUiState(
            isHealthConnectAvailable = healthRepo.isAvailable(),
            currentVersion = runCatching {
                application.packageManager.getPackageInfo(application.packageName, 0).versionName ?: "0.0.0"
            }.getOrDefault("0.0.0")
        )
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = coachRepo.chatMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestEvaluation: StateFlow<ChatMessageEntity?> = coachRepo.latestEvaluation
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val recentEvaluations: StateFlow<List<ChatMessageEntity>> = coachRepo.recentEvaluations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val briefingMedia: StateFlow<List<MediaAttachmentEntity>> = coachRepo.briefingMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMedia: StateFlow<List<MediaAttachmentEntity>> = coachRepo.chatMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            settingsRepo.migratePlaintextApiKeyIfNeeded()
            val current = settingsRepo.settingsFlow.first()
            coachRepo.pruneExpiredMedia(current.mediaRetentionDays)
            val cached = healthRepo.loadCachedSnapshot()
            if (cached != null && _uiState.value.healthContext == null) {
                _uiState.update { it.copy(healthContext = cached) }
            }
        }
        refreshHealthData()
    }

    fun refreshHealthData() {
        viewModelScope.launch {
            if (!healthRepo.isAvailable()) {
                _uiState.update { it.copy(isHealthConnectAvailable = false, hasPermissions = false) }
                return@launch
            }
            val granted = healthRepo.grantedPermissions()
            val missing = healthRepo.requiredPermissions.size - granted.size
            val hasBgPerm = healthRepo.hasBackgroundReadPermission()
            _uiState.update {
                it.copy(
                    isHealthConnectAvailable = true,
                    hasPermissions = granted.isNotEmpty(),
                    missingPermissionsCount = missing,
                    hasBackgroundHealthPermission = hasBgPerm
                )
            }
            if (granted.isEmpty()) return@launch

            _uiState.update { it.copy(isLoadingMetrics = true, errorMessage = null) }
            val days = settingsRepo.settingsFlow.first().contextDays
            runCatching { healthRepo.fetchHealthContext(days, granted) }
                .onSuccess { payload ->
                    healthRepo.saveCachedSnapshot(payload)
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

    fun refreshPermissionsStatus() {
        viewModelScope.launch {
            if (!healthRepo.isAvailable()) return@launch
            val granted = healthRepo.grantedPermissions()
            val missing = healthRepo.requiredPermissions.size - granted.size
            val hasBgPerm = healthRepo.hasBackgroundReadPermission()
            _uiState.update {
                it.copy(
                    hasPermissions = granted.isNotEmpty(),
                    missingPermissionsCount = missing,
                    hasBackgroundHealthPermission = hasBgPerm
                )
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

    fun attachBriefingMedia(uris: List<Uri>, dateIso: String = LocalDate.now().toString()) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val currentSettings = settingsRepo.settingsFlow.first()
            if (currentSettings.apiKey.isBlank()) {
                _uiState.update { it.copy(errorMessage = getApplication<Application>().getString(R.string.err_configure_api_key)) }
                return@launch
            }
            if (!currentSettings.aiDataConsentAccepted) {
                pendingAiAction = PendingAiAction.AttachMedia(uris, dateIso)
                _uiState.update { it.copy(showAiConsentDialog = true) }
                return@launch
            }

            _uiState.update { it.copy(isExtractingWorkout = true, errorMessage = null) }
            var lastError: Throwable? = null
            uris.forEach { uri ->
                val savedPath = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    MediaStorage.saveCompressedImage(getApplication(), uri)
                }
                savedPath.fold(
                    onSuccess = { path ->
                        coachRepo.analyzeAndSaveBriefingMedia(dateIso, path, currentSettings)
                            .onFailure { lastError = it }
                    },
                    onFailure = { lastError = it }
                )
            }
            coachRepo.pruneExpiredMedia(currentSettings.mediaRetentionDays)
            _uiState.update {
                it.copy(
                    isExtractingWorkout = false,
                    errorMessage = lastError?.let { err ->
                        if (isVisionUnsupportedError(err)) {
                            getApplication<Application>().getString(R.string.err_model_no_vision)
                        } else {
                            getApplication<Application>().getString(R.string.err_workout_ocr_fmt, err.message ?: "")
                        }
                    }
                )
            }
        }
    }

    fun addManualMediaNote(dateIso: String) {
        viewModelScope.launch {
            coachRepo.addManualBriefingNote(dateIso)
        }
    }

    fun updateMediaText(id: Long, content: String) {
        viewModelScope.launch {
            coachRepo.updateMediaText(id, content)
        }
    }

    fun deleteMedia(id: Long) {
        viewModelScope.launch {
            coachRepo.deleteMedia(id)
        }
    }

    fun evaluateToday(checkInNote: String? = null) {
        briefingJob?.cancel()
        briefingJob = viewModelScope.launch {
            val currentSettings = settingsRepo.settingsFlow.first()
            if (currentSettings.apiKey.isBlank()) {
                _uiState.update { it.copy(errorMessage = getApplication<Application>().getString(R.string.err_configure_api_key)) }
                return@launch
            }
            val context = _uiState.value.healthContext ?: run {
                _uiState.update { it.copy(errorMessage = getApplication<Application>().getString(R.string.err_sync_hc_first)) }
                return@launch
            }
            if (!currentSettings.aiDataConsentAccepted) {
                pendingAiAction = PendingAiAction.Evaluate(checkInNote)
                _uiState.update { it.copy(showAiConsentDialog = true) }
                return@launch
            }

            val formattedCheckIn = checkInNote?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.joinToString(", ") { ProfileOptions.formatCheckInForPrompt(it, OpenCodeGoClient.isPtBr()) }

            _uiState.update { it.copy(isEvaluating = true, streamingBriefingText = "", errorMessage = null) }
            try {
                coachRepo.generateDailyBriefingStream(context, currentSettings, formattedCheckIn) { partial ->
                    _uiState.update { it.copy(streamingBriefingText = partial) }
                }
                    .onSuccess {
                        _uiState.update { it.copy(isEvaluating = false, streamingBriefingText = null) }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isEvaluating = false,
                                streamingBriefingText = null,
                                errorMessage = getApplication<Application>().getString(R.string.err_opencode_fmt, err.message ?: "")
                            )
                        }
                    }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(isEvaluating = false, streamingBriefingText = null) }
            }
        }
    }

    fun cancelBriefingStream() {
        briefingJob?.cancel()
        briefingJob = null
        _uiState.update { it.copy(isEvaluating = false, streamingBriefingText = null) }
    }

    fun sendChatMessage(text: String, imageUris: List<Uri> = emptyList()) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() && imageUris.isEmpty()) return

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            val currentSettings = settingsRepo.settingsFlow.first()
            if (currentSettings.apiKey.isBlank()) {
                _uiState.update { it.copy(errorMessage = getApplication<Application>().getString(R.string.err_configure_api_key)) }
                return@launch
            }
            if (!currentSettings.aiDataConsentAccepted) {
                pendingAiAction = PendingAiAction.Chat(trimmed, imageUris)
                _uiState.update { it.copy(showAiConsentDialog = true) }
                return@launch
            }

            _uiState.update { it.copy(isSendingChat = true, streamingChatText = "", errorMessage = null) }
            val savedPaths = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                imageUris.mapNotNull { uri ->
                    MediaStorage.saveCompressedImage(getApplication(), uri).getOrNull()
                }
            }
            val effectiveText = trimmed.ifEmpty {
                getApplication<Application>().getString(R.string.chat_image_only_prompt)
            }
            val context = _uiState.value.healthContext
                ?: if (healthRepo.hasAnyPermission()) healthRepo.fetchHealthContext(currentSettings.contextDays) else null

            try {
                coachRepo.sendChatMessageStream(effectiveText, context, currentSettings, savedPaths) { partial ->
                    _uiState.update { it.copy(streamingChatText = partial) }
                }
                    .onSuccess {
                        coachRepo.pruneExpiredMedia(currentSettings.mediaRetentionDays)
                        _uiState.update { it.copy(isSendingChat = false, streamingChatText = null) }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isSendingChat = false,
                                streamingChatText = null,
                                errorMessage = if (savedPaths.isNotEmpty() && isVisionUnsupportedError(err)) {
                                    getApplication<Application>().getString(R.string.err_model_no_vision)
                                } else {
                                    getApplication<Application>().getString(R.string.err_opencode_fmt, err.message ?: "")
                                }
                            )
                        }
                    }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(isSendingChat = false, streamingChatText = null) }
            }
        }
    }

    fun cancelChatStream() {
        chatJob?.cancel()
        chatJob = null
        _uiState.update { it.copy(isSendingChat = false, streamingChatText = null) }
    }

    fun confirmAiConsent() {
        viewModelScope.launch {
            settingsRepo.saveAiDataConsent(true)
            val action = pendingAiAction
            pendingAiAction = null
            _uiState.update { it.copy(showAiConsentDialog = false) }
            when (action) {
                is PendingAiAction.Evaluate -> evaluateToday(action.checkInNote)
                is PendingAiAction.Chat -> sendChatMessage(action.text, action.imageUris)
                is PendingAiAction.AttachMedia -> attachBriefingMedia(action.uris, action.dateIso)
                null -> Unit
            }
        }
    }

    fun dismissAiConsent() {
        pendingAiAction = null
        _uiState.update { it.copy(showAiConsentDialog = false) }
    }

    fun revokeAiConsent() {
        viewModelScope.launch {
            settingsRepo.saveAiDataConsent(false)
            val current = settingsRepo.settingsFlow.first()
            if (current.morningBriefingEnabled) {
                settingsRepo.saveMorningBriefing(false, current.morningBriefingHour, current.morningBriefingMinute)
                MorningBriefingScheduler.cancel(getApplication())
            }
        }
    }

    fun updateMorningBriefing(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepo.saveMorningBriefing(enabled, hour, minute)
            if (enabled) {
                MorningBriefingScheduler.schedule(getApplication(), hour, minute)
            } else {
                MorningBriefingScheduler.cancel(getApplication())
            }
        }
    }

    fun loadModels(apiKey: String, baseUrl: String) {
        viewModelScope.launch {
            if (apiKey.isBlank()) {
                _uiState.update { it.copy(errorMessage = getApplication<Application>().getString(R.string.err_enter_api_key_first)) }
                return@launch
            }
            if (!OpenCodeGoClient.isValidBaseUrl(baseUrl)) {
                _uiState.update { it.copy(errorMessage = getApplication<Application>().getString(R.string.err_invalid_base_url)) }
                return@launch
            }
            _uiState.update { it.copy(isLoadingModels = true, errorMessage = null, statusMessage = null) }
            coachRepo.listModels(apiKey, baseUrl)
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
            if (!OpenCodeGoClient.isValidBaseUrl(baseUrl)) {
                _uiState.update { it.copy(errorMessage = getApplication<Application>().getString(R.string.err_invalid_base_url)) }
                return@launch
            }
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

    fun updateBiometricLock(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.saveBiometricLock(enabled)
        }
    }

    fun updateMediaRetention(days: Int) {
        viewModelScope.launch {
            settingsRepo.saveMediaRetentionDays(days)
            coachRepo.pruneExpiredMedia(days)
        }
    }

    fun buildMarkdownReport(): String? {
        val payload = _uiState.value.healthContext ?: return null
        val insights = HealthInsights.compute(payload)
        return HealthReportFormatter.formatMarkdownReport(
            payload = payload,
            insights = insights,
            profile = settings.value.toUserProfile(),
            latestEvaluation = latestEvaluation.value?.content
        )
    }

    private fun isVisionUnsupportedError(err: Throwable): Boolean {
        val msg = err.message?.lowercase().orEmpty()
        return ("http 400" in msg || "http 422" in msg) &&
            ("image" in msg || "vision" in msg || "multimodal" in msg || "unsupported" in msg || "content" in msg)
    }

    fun resetAllData() {
        viewModelScope.launch {
            MorningBriefingScheduler.cancel(getApplication())
            coachRepo.deleteAllMessages()
            MediaStorage.deleteAllMediaFiles(getApplication())
            updateClient.clearCachedUpdates(getApplication())
            healthRepo.clearAllLocalData()
            settingsRepo.clearAll()
            MyHealthWidgetProvider.requestUpdate(getApplication())
            pendingAiAction = null
            _uiState.update {
                it.copy(
                    healthContext = null,
                    availableModels = emptyList(),
                    showAiConsentDialog = false,
                    errorMessage = null,
                    statusMessage = getApplication<Application>().getString(R.string.status_all_data_erased)
                )
            }
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            coachRepo.clearChat()
            _uiState.update { it.copy(statusMessage = getApplication<Application>().getString(R.string.status_chat_cleared)) }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }
}
