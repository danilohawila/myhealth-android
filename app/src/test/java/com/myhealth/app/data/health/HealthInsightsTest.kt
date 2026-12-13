package com.myhealth.app.data.health

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthInsightsTest {

    @Test
    fun `compute calculates dayProgressPct and isPartialDay from generatedAtIso`() {
        val today = DailyHealthSnapshot(date = "2026-12-08", steps = 2000)
        val payload = HealthContextPayload(
            generatedAtIso = "2026-12-08T18:00:00-03:00",
            windowDays = 7,
            today = today,
            avgDailySteps = 2000,
            avgSleepMinutes = null,
            recentWorkouts = emptyList(),
            latestBody = null,
            dailyHistory = listOf(today)
        )

        val insights = HealthInsights.compute(payload)
        assertEquals(75, insights.dayProgressPct)
        assertTrue(insights.isPartialDay)
    }

    @Test
    fun `compute averages only completed prior days with positive steps`() {
        val today = DailyHealthSnapshot(date = "2026-12-08", steps = 2000)
        val d1 = DailyHealthSnapshot(date = "2026-12-07", steps = 8000)
        val d2 = DailyHealthSnapshot(date = "2026-12-06", steps = 10000)
        val d3 = DailyHealthSnapshot(date = "2026-12-05", steps = 0)
        val payload = HealthContextPayload(
            generatedAtIso = "2026-12-08T12:00:00-03:00",
            windowDays = 7,
            today = today,
            avgDailySteps = 5000,
            avgSleepMinutes = null,
            recentWorkouts = emptyList(),
            latestBody = null,
            dailyHistory = listOf(today, d1, d2, d3)
        )

        val insights = HealthInsights.compute(payload)
        assertEquals(9000L, insights.avgStepsCompletedDays)
        assertEquals(2, insights.completedDaysWithSteps)
    }

    @Test
    fun `compute flags RESTING_HR_ELEVATED when zScore at least 1_5`() {
        val today = DailyHealthSnapshot(date = "2026-12-08", steps = 5000, vitals = VitalsSummary(restingHr = 70))
        val d1 = DailyHealthSnapshot(date = "2026-12-07", steps = 5000, vitals = VitalsSummary(restingHr = 60))
        val d2 = DailyHealthSnapshot(date = "2026-12-06", steps = 5000, vitals = VitalsSummary(restingHr = 61))
        val d3 = DailyHealthSnapshot(date = "2026-12-05", steps = 5000, vitals = VitalsSummary(restingHr = 59))
        val d4 = DailyHealthSnapshot(date = "2026-12-04", steps = 5000, vitals = VitalsSummary(restingHr = 60))
        val payload = HealthContextPayload(
            generatedAtIso = "2026-12-08T12:00:00-03:00",
            windowDays = 7,
            today = today,
            avgDailySteps = 5000,
            avgSleepMinutes = null,
            recentWorkouts = emptyList(),
            latestBody = null,
            dailyHistory = listOf(today, d1, d2, d3, d4)
        )

        val insights = HealthInsights.compute(payload)
        assertNotNull(insights.restingHr?.zScore)
        assertTrue((insights.restingHr?.zScore ?: 0.0) >= 1.5)
        assertTrue("RESTING_HR_ELEVATED" in insights.flags)
    }

    @Test
    fun `compute flags LOW_SPO2 and tracks missingData`() {
        val today = DailyHealthSnapshot(date = "2026-12-08", steps = 4000, vitals = VitalsSummary(avgSpo2Pct = 90.0))
        val payload = HealthContextPayload(
            generatedAtIso = "2026-12-08T12:00:00-03:00",
            windowDays = 7,
            today = today,
            avgDailySteps = 4000,
            avgSleepMinutes = null,
            recentWorkouts = emptyList(),
            latestBody = null,
            dailyHistory = listOf(today)
        )

        val insights = HealthInsights.compute(payload)
        assertTrue("LOW_SPO2" in insights.flags)
        assertTrue("sleep" in insights.missingData)
        assertTrue("bodyComposition" in insights.missingData)
    }

    @Test
    fun `toPromptJson emits insights and history without dailyHistory`() {
        val today = DailyHealthSnapshot(date = "2026-12-08", steps = 4000)
        val yesterday = DailyHealthSnapshot(date = "2026-12-07", steps = 8000)
        val payload = HealthContextPayload(
            generatedAtIso = "2026-12-08T12:00:00-03:00",
            windowDays = 7,
            today = today,
            avgDailySteps = 6000,
            avgSleepMinutes = null,
            recentWorkouts = emptyList(),
            latestBody = null,
            dailyHistory = listOf(today, yesterday)
        )

        val json = payload.toPromptJson()
        assertTrue(json.contains("\"insights\""))
        assertTrue(json.contains("\"history\""))
        assertFalse(json.contains("\"dailyHistory\""))
    }

    @Test
    fun `readinessLevel maps flags to READY CAUTION and RECOVERY`() {
        val ready = DerivedInsights(dayProgressPct = 50, isPartialDay = true, flags = emptyList())
        val caution = DerivedInsights(dayProgressPct = 50, isPartialDay = true, flags = listOf("SLEEP_DEBT"))
        val recoveryMulti = DerivedInsights(dayProgressPct = 50, isPartialDay = true, flags = listOf("SLEEP_DEBT", "HRV_SUPPRESSED"))
        val recoverySevere = DerivedInsights(dayProgressPct = 50, isPartialDay = true, flags = listOf("LOW_SPO2"))

        assertEquals(ReadinessLevel.READY, HealthInsights.readinessLevel(ready))
        assertEquals(ReadinessLevel.CAUTION, HealthInsights.readinessLevel(caution))
        assertEquals(ReadinessLevel.RECOVERY, HealthInsights.readinessLevel(recoveryMulti))
        assertEquals(ReadinessLevel.RECOVERY, HealthInsights.readinessLevel(recoverySevere))
    }
}
