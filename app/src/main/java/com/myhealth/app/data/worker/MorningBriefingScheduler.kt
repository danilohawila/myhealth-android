package com.myhealth.app.data.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object MorningBriefingScheduler {
    const val WORK_NAME = "morning_briefing"

    fun computeInitialDelayMinutes(
        now: LocalDateTime,
        targetHour: Int,
        targetMinute: Int
    ): Long {
        var next = now
            .withHour(targetHour.coerceIn(0, 23))
            .withMinute(targetMinute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        if (!next.isAfter(now)) {
            next = next.plusDays(1)
        }
        return Duration.between(now, next).toMinutes().coerceAtLeast(1L)
    }

    fun schedule(context: Context, hour: Int, minute: Int) {
        val delayMin = computeInitialDelayMinutes(LocalDateTime.now(), hour, minute)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<MorningBriefingWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMin, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}
