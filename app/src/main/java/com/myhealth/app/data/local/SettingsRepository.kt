package com.myhealth.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.myhealth.app.data.ai.OpenCodeGoClient
import com.myhealth.app.data.health.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.dataStore by preferencesDataStore(name = "myhealth_settings")

data class UserSettings(
    val apiKey: String = "",
    val selectedModel: String = OpenCodeGoClient.DEFAULT_MODEL,
    val baseUrl: String = OpenCodeGoClient.DEFAULT_BASE_URL,
    val contextDays: Int = 7,
    val stepGoal: Long = 8000L,
    val age: Int? = null,
    val heightCm: Double? = null,
    val biologicalSex: String = "",
    val goal: String = "",
    val dailyCheckInTags: Set<String> = emptySet(),
    val dailyWorkoutNote: String = "",
    val aiDataConsentAccepted: Boolean = false,
    val morningBriefingEnabled: Boolean = false,
    val morningBriefingHour: Int = 7,
    val morningBriefingMinute: Int = 30,
    val biometricLockEnabled: Boolean = false,
    val mediaRetentionDays: Int = 30,
    val morningBriefingLastStatus: String = "",
    val morningBriefingLastRunMs: Long = 0L
)

fun UserSettings.toUserProfile(): UserProfile = UserProfile(
    stepGoal = stepGoal,
    age = age,
    heightCm = heightCm,
    biologicalSex = biologicalSex,
    goal = goal
)

class SettingsRepository(
    private val context: Context,
    private val cipher: SecretCipher = AndroidKeystoreCipher()
) {
    private val keyApiKey = stringPreferencesKey("opencode_api_key")
    private val keyModel = stringPreferencesKey("opencode_model")
    private val keyBaseUrl = stringPreferencesKey("opencode_base_url")
    private val keyContextDays = intPreferencesKey("context_days")
    private val keyStepGoal = longPreferencesKey("step_goal")
    private val keyAge = intPreferencesKey("user_age")
    private val keyHeightCm = doublePreferencesKey("user_height_cm")
    private val keyBiologicalSex = stringPreferencesKey("user_biological_sex")
    private val keyGoal = stringPreferencesKey("user_goal")
    private val keyCheckInTags = stringPreferencesKey("daily_checkin_tags")
    private val keyCheckInDate = stringPreferencesKey("daily_checkin_date")
    private val keyWorkoutNote = stringPreferencesKey("daily_workout_note")
    private val keyWorkoutNoteDate = stringPreferencesKey("daily_workout_note_date")
    private val keyAiDataConsent = booleanPreferencesKey("ai_data_consent_accepted")
    private val keyMorningBriefingEnabled = booleanPreferencesKey("morning_briefing_enabled")
    private val keyMorningBriefingHour = intPreferencesKey("morning_briefing_hour")
    private val keyMorningBriefingMinute = intPreferencesKey("morning_briefing_minute")
    private val keyBiometricLock = booleanPreferencesKey("biometric_lock_enabled")
    private val keyMediaRetentionDays = intPreferencesKey("media_retention_days")
    private val keyMorningBriefingLastStatus = stringPreferencesKey("morning_briefing_last_status")
    private val keyMorningBriefingLastRunMs = longPreferencesKey("morning_briefing_last_run_ms")

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            apiKey = cipher.decrypt(prefs[keyApiKey].orEmpty()),
            selectedModel = prefs[keyModel] ?: OpenCodeGoClient.DEFAULT_MODEL,
            baseUrl = prefs[keyBaseUrl] ?: OpenCodeGoClient.DEFAULT_BASE_URL,
            contextDays = prefs[keyContextDays] ?: 7,
            stepGoal = prefs[keyStepGoal] ?: 8000L,
            age = prefs[keyAge],
            heightCm = prefs[keyHeightCm],
            biologicalSex = prefs[keyBiologicalSex].orEmpty(),
            goal = ProfileOptions.normalizeGoal(prefs[keyGoal].orEmpty()),
            dailyCheckInTags = if (prefs[keyCheckInDate] == LocalDate.now().toString()) {
                prefs[keyCheckInTags].orEmpty()
                    .split("|")
                    .filter { it.isNotBlank() }
                    .map { ProfileOptions.normalizeCheckInTag(it) }
                    .toSet()
            } else {
                emptySet()
            },
            dailyWorkoutNote = if (prefs[keyWorkoutNoteDate] == LocalDate.now().toString()) {
                prefs[keyWorkoutNote].orEmpty()
            } else {
                ""
            },
            aiDataConsentAccepted = prefs[keyAiDataConsent] ?: false,
            morningBriefingEnabled = prefs[keyMorningBriefingEnabled] ?: false,
            morningBriefingHour = prefs[keyMorningBriefingHour] ?: 7,
            morningBriefingMinute = prefs[keyMorningBriefingMinute] ?: 30,
            biometricLockEnabled = prefs[keyBiometricLock] ?: false,
            mediaRetentionDays = prefs[keyMediaRetentionDays] ?: 30,
            morningBriefingLastStatus = prefs[keyMorningBriefingLastStatus].orEmpty(),
            morningBriefingLastRunMs = prefs[keyMorningBriefingLastRunMs] ?: 0L
        )
    }

    suspend fun saveApiKey(apiKey: String) {
        val trimmed = apiKey.trim()
        context.dataStore.edit {
            it[keyApiKey] = if (trimmed.isEmpty()) "" else cipher.encrypt(trimmed)
        }
    }

    suspend fun saveModel(model: String) {
        context.dataStore.edit { it[keyModel] = model.trim() }
    }

    suspend fun saveBaseUrl(baseUrl: String) {
        val trimmed = baseUrl.trim()
        context.dataStore.edit { prefs ->
            val previous = prefs[keyBaseUrl].orEmpty()
            if (previous.isNotEmpty() && previous != trimmed) {
                prefs[keyAiDataConsent] = false
            }
            prefs[keyBaseUrl] = trimmed
        }
    }

    suspend fun migratePlaintextApiKeyIfNeeded() {
        context.dataStore.edit { prefs ->
            val raw = prefs[keyApiKey].orEmpty()
            if (raw.isNotBlank() && !AesGcmCodec.isEncrypted(raw)) {
                prefs[keyApiKey] = cipher.encrypt(raw.trim())
            }
        }
    }

    suspend fun saveAiDataConsent(accepted: Boolean) {
        context.dataStore.edit { it[keyAiDataConsent] = accepted }
    }

    suspend fun saveMorningBriefing(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit { prefs ->
            prefs[keyMorningBriefingEnabled] = enabled
            prefs[keyMorningBriefingHour] = hour
            prefs[keyMorningBriefingMinute] = minute
        }
    }

    suspend fun saveBiometricLock(enabled: Boolean) {
        context.dataStore.edit { it[keyBiometricLock] = enabled }
    }

    suspend fun saveMediaRetentionDays(days: Int) {
        context.dataStore.edit { it[keyMediaRetentionDays] = days.coerceAtLeast(1) }
    }

    suspend fun saveMorningBriefingRunStatus(status: String, timestampMs: Long = System.currentTimeMillis()) {
        context.dataStore.edit { prefs ->
            prefs[keyMorningBriefingLastStatus] = status
            prefs[keyMorningBriefingLastRunMs] = timestampMs
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }

    suspend fun saveContextDays(days: Int) {
        context.dataStore.edit { it[keyContextDays] = days }
    }

    suspend fun saveProfile(
        stepGoal: Long,
        age: Int?,
        heightCm: Double?,
        biologicalSex: String,
        goal: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[keyStepGoal] = stepGoal
            if (age != null) prefs[keyAge] = age else prefs.remove(keyAge)
            if (heightCm != null) prefs[keyHeightCm] = heightCm else prefs.remove(keyHeightCm)
            prefs[keyBiologicalSex] = biologicalSex.trim()
            prefs[keyGoal] = ProfileOptions.normalizeGoal(goal)
        }
    }

    suspend fun saveDailyCheckIn(tags: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[keyCheckInTags] = tags.map { ProfileOptions.normalizeCheckInTag(it) }.joinToString("|")
            prefs[keyCheckInDate] = LocalDate.now().toString()
        }
    }

    suspend fun saveDailyWorkoutNote(note: String) {
        val trimmed = note.trim()
        context.dataStore.edit { prefs ->
            if (trimmed.isEmpty()) {
                prefs.remove(keyWorkoutNote)
                prefs.remove(keyWorkoutNoteDate)
            } else {
                prefs[keyWorkoutNote] = trimmed
                prefs[keyWorkoutNoteDate] = LocalDate.now().toString()
            }
        }
    }
}
