package com.myhealth.app.data.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.myhealth.app.MainActivity
import com.myhealth.app.R
import com.myhealth.app.data.ai.CoachRepository
import com.myhealth.app.data.ai.OpenCodeGoClient
import com.myhealth.app.data.health.HealthConnectManager
import com.myhealth.app.data.health.HealthRepository
import com.myhealth.app.data.local.AppDatabase
import com.myhealth.app.data.local.SettingsRepository
import kotlinx.coroutines.flow.first
import java.io.IOException

class MorningBriefingWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settingsRepo = SettingsRepository(applicationContext)
        val settings = settingsRepo.settingsFlow.first()
        if (!settings.morningBriefingEnabled || settings.apiKey.isBlank() || !settings.aiDataConsentAccepted) {
            return Result.success()
        }

        val healthManager = HealthConnectManager(applicationContext)
        val payload = runCatching {
            val granted = healthManager.grantedPermissions()
            if (granted.isEmpty()) null else healthManager.fetchHealthContext(settings.contextDays, granted)
        }.getOrNull()

        if (payload == null) {
            settingsRepo.saveMorningBriefingRunStatus("no_health_data")
            postNotification(applicationContext.getString(R.string.morning_briefing_notif_fallback))
            return Result.success()
        }
        HealthRepository(applicationContext, healthManager).saveCachedSnapshot(payload)

        val db = AppDatabase.getInstance(applicationContext)
        val coachRepo = CoachRepository(
            aiClient = OpenCodeGoClient(),
            chatDao = db.chatDao(),
            mediaDao = db.mediaAttachmentDao()
        )
        val result = coachRepo.generateDailyBriefing(payload, settings, checkInNote = null)
        return result.fold(
            onSuccess = { reply ->
                settingsRepo.saveMorningBriefingRunStatus("ok")
                val clean = reply
                    .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
                    .replace("**", "")
                    .replace("__", "")
                    .replace("`", "")
                    .trim()
                    .take(220)
                postNotification(clean)
                Result.success()
            },
            onFailure = { err ->
                settingsRepo.saveMorningBriefingRunStatus("error: ${err.message?.take(120) ?: "unknown"}")
                if (err is IOException && runAttemptCount < 2) {
                    Result.retry()
                } else {
                    Result.success()
                }
            }
        )
    }

    private fun postNotification(body: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            applicationContext.getString(R.string.morning_briefing_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(channel)

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_tab", "chat")
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(applicationContext.getString(R.string.morning_briefing_notif_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(NOTIF_ID, notification)
    }

    companion object {
        private const val CHANNEL_ID = "morning_briefing"
        private const val NOTIF_ID = 2001
    }
}
