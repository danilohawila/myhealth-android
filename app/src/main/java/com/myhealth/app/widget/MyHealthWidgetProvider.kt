package com.myhealth.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.myhealth.app.MainActivity
import com.myhealth.app.R
import com.myhealth.app.data.health.HealthContextPayload
import com.myhealth.app.data.health.HealthInsights
import com.myhealth.app.data.health.ReadinessLevel
import kotlinx.serialization.json.Json
import java.io.File
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

class MyHealthWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(id, buildViews(context))
        }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, MyHealthWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val views = buildViews(context)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_myhealth)
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                3001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            val snapshotFile = File(context.filesDir, "last_health_snapshot.json")
            val payload = if (snapshotFile.exists()) {
                runCatching { json.decodeFromString<HealthContextPayload>(snapshotFile.readText()) }.getOrNull()
            } else null

            if (payload == null) {
                views.setTextViewText(R.id.widget_readiness, context.getString(R.string.status_no_data))
                views.setTextColor(R.id.widget_readiness, Color.parseColor("#94A3B8"))
                views.setTextViewText(R.id.widget_steps, context.getString(R.string.widget_open_to_sync))
                views.setTextViewText(R.id.widget_sleep, "")
                views.setTextViewText(R.id.widget_updated, "")
                return views
            }

            val insights = HealthInsights.compute(payload)
            val readiness = HealthInsights.readinessLevel(insights)
            val (readinessLabel, readinessColor) = when (readiness) {
                ReadinessLevel.READY -> context.getString(R.string.readiness_ready) to Color.parseColor("#34D399")
                ReadinessLevel.CAUTION -> context.getString(R.string.readiness_caution) to Color.parseColor("#FBBF24")
                ReadinessLevel.RECOVERY -> context.getString(R.string.readiness_recovery) to Color.parseColor("#FB923C")
            }
            views.setTextViewText(R.id.widget_readiness, readinessLabel)
            views.setTextColor(R.id.widget_readiness, readinessColor)

            val stepsFormatted = payload.today.steps.toString().reversed().chunked(3).joinToString(".").reversed()
            views.setTextViewText(R.id.widget_steps, context.getString(R.string.widget_steps_fmt, stepsFormatted))

            val sleepMin = payload.today.sleep?.totalMinutes
            val sleepText = if (sleepMin != null && sleepMin > 0) {
                val h = sleepMin / 60
                val m = (sleepMin % 60).toString().padStart(2, '0')
                context.getString(R.string.widget_sleep_fmt, "${h}h${m}m")
            } else {
                context.getString(R.string.widget_sleep_fmt, "—")
            }
            views.setTextViewText(R.id.widget_sleep, sleepText)

            val updated = runCatching {
                OffsetDateTime.parse(payload.generatedAtIso).format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))
            }.getOrDefault("")
            views.setTextViewText(
                R.id.widget_updated,
                if (updated.isNotEmpty()) context.getString(R.string.last_updated_fmt, updated) else ""
            )
            return views
        }
    }
}
