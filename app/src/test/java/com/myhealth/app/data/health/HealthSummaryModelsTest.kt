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
        assertFalse(json.contains("bodyTrend"))
    }

    @Test
    fun `toPromptJson serializes sleep times, workout metrics, and bodyTrend`() {
        val today = DailyHealthSnapshot(
            date = "2026-12-08",
            steps = 9200,
            sleep = SleepSummary(
                date = "2026-12-08",
                totalMinutes = 450,
                bedtimeIso = "23:15",
                wakeTimeIso = "06:45"
            )
        )
        val workout = WorkoutSummary(
            type = "Corrida",
            durationMinutes = 40,
            startIso = "2026-12-08T07:00:00-03:00",
            caloriesKcal = 380.0,
            distanceKm = 6.2,
            avgHr = 152.4,
            maxHr = 174
        )
        val trend = BodyTrend(
            periodDays = 7,
            deltaWeightKg = -0.6,
            deltaBodyFatPct = -0.3,
            deltaLeanMassKg = 0.2
        )
        val payload = HealthContextPayload(
            generatedAtIso = "2026-12-08T18:50:00-03:00",
            windowDays = 7,
            today = today,
            avgDailySteps = 8500,
            avgSleepMinutes = 430,
            recentWorkouts = listOf(workout),
            latestBody = BodySummary(weightKg = 74.5),
            bodyTrend = trend,
            dailyHistory = listOf(today)
        )

        val json = payload.toPromptJson()
        assertTrue(json.contains("\"bedtimeIso\":\"23:15\""))
        assertTrue(json.contains("\"wakeTimeIso\":\"06:45\""))
        assertTrue(json.contains("\"caloriesKcal\":380.0"))
        assertTrue(json.contains("\"deltaWeightKg\":-0.6"))
    }
}
