package com.myhealth.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.myhealth.app.data.ai.OpenCodeGoClient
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
    val githubToken: String = ""
)

class SettingsRepository(private val context: Context) {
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
    private val keyGithubToken = stringPreferencesKey("github_token")

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            apiKey = prefs[keyApiKey].orEmpty(),
            selectedModel = prefs[keyModel] ?: OpenCodeGoClient.DEFAULT_MODEL,
            baseUrl = prefs[keyBaseUrl] ?: OpenCodeGoClient.DEFAULT_BASE_URL,
            contextDays = prefs[keyContextDays] ?: 7,
            stepGoal = prefs[keyStepGoal] ?: 8000L,
            age = prefs[keyAge],
            heightCm = prefs[keyHeightCm],
            biologicalSex = prefs[keyBiologicalSex].orEmpty(),
            goal = prefs[keyGoal].orEmpty(),
            dailyCheckInTags = if (prefs[keyCheckInDate] == LocalDate.now().toString()) {
                prefs[keyCheckInTags].orEmpty().split("|").filter { it.isNotBlank() }.toSet()
            } else {
                emptySet()
            },
            dailyWorkoutNote = if (prefs[keyWorkoutNoteDate] == LocalDate.now().toString()) {
                prefs[keyWorkoutNote].orEmpty()
            } else {
                ""
            },
            githubToken = prefs[keyGithubToken].orEmpty()
        )
    }

    suspend fun saveApiKey(apiKey: String) {
        context.dataStore.edit { it[keyApiKey] = apiKey.trim() }
    }

    suspend fun saveModel(model: String) {
        context.dataStore.edit { it[keyModel] = model.trim() }
    }

    suspend fun saveBaseUrl(baseUrl: String) {
        context.dataStore.edit { it[keyBaseUrl] = baseUrl.trim() }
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
            prefs[keyGoal] = goal.trim()
        }
    }

    suspend fun saveDailyCheckIn(tags: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[keyCheckInTags] = tags.joinToString("|")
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

    suspend fun saveGithubToken(token: String) {
        val trimmed = token.trim()
        context.dataStore.edit { prefs ->
            if (trimmed.isEmpty()) {
                prefs.remove(keyGithubToken)
            } else {
                prefs[keyGithubToken] = trimmed
            }
        }
    }
}
