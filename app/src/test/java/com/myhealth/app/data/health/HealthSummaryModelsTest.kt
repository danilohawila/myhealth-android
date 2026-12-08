package com.myhealth.app.data.health

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthSummaryModelsTest {

    @Test
    fun `toPromptJson omits null fields and serializes core metrics`() {
        val today = DailyHealthSnapshot(
            date = "2026-12-08",
            steps = 8420,
            sleep = SleepSummary(
                date = "2026-12-08",
                totalMinutes = 435,
                deepMinutes = 90,
                remMinutes = 105
            )
        )
        val payload = HealthContextPayload(
            generatedAtIso = "2026-12-08T18:50:00-03:00",
            windowDays = 7,
            today = today,
            avgDailySteps = 7900,
            avgSleepMinutes = 420,
            recentWorkouts = emptyList(),
            latestBody = null,
            dailyHistory = listOf(today)
        )

        val json = payload.toPromptJson()
        assertTrue(json.contains("\"steps\":8420"))
        assertTrue(json.contains("\"totalMinutes\":435"))
        assertFalse(json.contains("latestBody"))
    }
}
