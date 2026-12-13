package com.myhealth.app.data.health

import com.myhealth.app.data.local.ProfileOptions
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class HealthReportFormatterTest {
    @Test
    fun `formatMarkdownReport produces PT-BR and EN summaries`() {
        val payload = HealthContextPayload(
            generatedAtIso = "2026-12-13T08:00:00-03:00",
            windowDays = 7,
            today = DailyHealthSnapshot(
                date = "2026-12-13",
                steps = 6500,
                sleep = SleepSummary(date = "2026-12-13", totalMinutes = 430, deepMinutes = 80, remMinutes = 95),
                vitals = VitalsSummary(restingHr = 56, hrvRmssdMs = 52.0, avgSpo2Pct = 98.0)
            ),
            avgDailySteps = 7200,
            avgSleepMinutes = 420,
            recentWorkouts = emptyList(),
            latestBody = BodySummary(weightKg = 78.0, bodyFatPct = 16.0, leanBodyMassKg = 65.5),
            dailyHistory = listOf(DailyHealthSnapshot(date = "2026-12-13", steps = 6500))
        )
        val insights = HealthInsights.compute(payload)
        val profile = UserProfile(age = 35, heightCm = 178.0, goal = ProfileOptions.GOAL_GENERAL_HEALTH)

        val pt = HealthReportFormatter.formatMarkdownReport(payload, insights, profile, "Ótimo dia.", Locale("pt", "BR"))
        assertTrue(pt.contains("# Relatório MyHealth (7d)"))
        assertTrue(pt.contains("Prontidão:"))
        assertTrue(pt.contains("IMC:"))
        assertTrue(pt.contains("Ótimo dia."))

        val en = HealthReportFormatter.formatMarkdownReport(payload, insights, profile, null, Locale.US)
        assertTrue(en.contains("# MyHealth Report (7d)"))
        assertTrue(en.contains("Readiness:"))
        assertTrue(en.contains("BMI:"))
    }
}
