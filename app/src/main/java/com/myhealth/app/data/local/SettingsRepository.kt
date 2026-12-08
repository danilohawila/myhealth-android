package com.myhealth.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.myhealth.app.data.ai.OpenCodeGoClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "myhealth_settings")

data class UserSettings(
    val apiKey: String = "",
    val selectedModel: String = OpenCodeGoClient.DEFAULT_MODEL,
    val baseUrl: String = OpenCodeGoClient.DEFAULT_BASE_URL,
    val contextDays: Int = 7
)

class SettingsRepository(private val context: Context) {
    private val keyApiKey = stringPreferencesKey("opencode_api_key")
    private val keyModel = stringPreferencesKey("opencode_model")
    private val keyBaseUrl = stringPreferencesKey("opencode_base_url")
    private val keyContextDays = intPreferencesKey("context_days")

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            apiKey = prefs[keyApiKey].orEmpty(),
            selectedModel = prefs[keyModel] ?: OpenCodeGoClient.DEFAULT_MODEL,
            baseUrl = prefs[keyBaseUrl] ?: OpenCodeGoClient.DEFAULT_BASE_URL,
            contextDays = prefs[keyContextDays] ?: 7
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
}
