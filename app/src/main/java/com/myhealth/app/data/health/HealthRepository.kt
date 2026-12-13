package com.myhealth.app.data.health

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class HealthRepository(
    private val context: Context,
    val healthManager: HealthConnectManager
) {
    private val cacheJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val cacheFile = File(context.filesDir, "last_health_snapshot.json")

    val requiredPermissions: Set<String>
        get() = healthManager.requiredPermissions

    fun isAvailable(): Boolean = healthManager.isAvailable()

    suspend fun grantedPermissions(): Set<String> = healthManager.grantedPermissions()

    suspend fun hasAnyPermission(): Boolean = healthManager.hasAnyPermission()

    suspend fun hasBackgroundReadPermission(): Boolean = healthManager.hasBackgroundReadPermission()

    suspend fun fetchHealthContext(days: Int, granted: Set<String>? = null): HealthContextPayload =
        healthManager.fetchHealthContext(days, granted)

    suspend fun loadCachedSnapshot(): HealthContextPayload? = withContext(Dispatchers.IO) {
        runCatching {
            if (!cacheFile.exists()) null
            else cacheJson.decodeFromString<HealthContextPayload>(cacheFile.readText())
        }.getOrNull()
    }

    suspend fun saveCachedSnapshot(payload: HealthContextPayload) = withContext(Dispatchers.IO) {
        runCatching {
            cacheFile.writeText(cacheJson.encodeToString(payload))
            com.myhealth.app.widget.MyHealthWidgetProvider.requestUpdate(context)
        }
    }

    suspend fun clearAllLocalData() {
        withContext(Dispatchers.IO) {
            runCatching { if (cacheFile.exists()) cacheFile.delete() }
        }
    }
}
