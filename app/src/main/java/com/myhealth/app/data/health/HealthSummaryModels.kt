package com.myhealth.app.data.health

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SleepSummary(
    val date: String,
    val totalMinutes: Long,
    val deepMinutes: Long = 0,
    val remMinutes: Long = 0,
    val lightMinutes: Long = 0,
    val awakeMinutes: Long = 0,
    val bedtimeIso: String? = null,
    val wakeTimeIso: String? = null
)

@Serializable
data class WorkoutSummary(
    val type: String,
    val title: String? = null,
    val durationMinutes: Long,
    val startIso: String,
    val caloriesKcal: Double? = null,
    val distanceKm: Double? = null,
    val avgHr: Double? = null,
    val maxHr: Long? = null
)

@Serializable
data class VitalsSummary(
    val avgHr: Double? = null,
    val minHr: Long? = null,
    val maxHr: Long? = null,
    val restingHr: Long? = null,
    val hrvRmssdMs: Double? = null,
    val avgSpo2Pct: Double? = null,
    val respiratoryRateRpm: Double? = null,
    val vo2Max: Double? = null,
    val bloodPressureSys: Double? = null,
    val bloodPressureDia: Double? = null
)

@Serializable
data class BodySummary(
    val weightKg: Double? = null,
    val bodyFatPct: Double? = null,
    val leanBodyMassKg: Double? = null,
    val bodyWaterKg: Double? = null,
    val bmrKcal: Double? = null
)

@Serializable
data class BodyTrend(
    val periodDays: Int,
    val deltaWeightKg: Double? = null,
    val deltaBodyFatPct: Double? = null,
    val deltaLeanMassKg: Double? = null
)

@Serializable
data class UserProfile(
    val age: Int? = null,
    val heightCm: Double? = null,
    val biologicalSex: String? = null,
    val goal: String? = null,
    val stepGoal: Long = 8000L
)

@Serializable
data class DailyHealthSnapshot(
    val date: String,
    val steps: Long = 0,
    val distanceKm: Double? = null,
    val activeCaloriesKcal: Double? = null,
    val caloriesBurnedKcal: Double? = null,
    val hydrationLiters: Double? = null,
    val nutritionKcal: Double? = null,
    val sleep: SleepSummary? = null,
    val vitals: VitalsSummary? = null
)

@Serializable
data class PromptPayload(
    val generatedAtIso: String,
    val windowDays: Int,
    val today: DailyHealthSnapshot,
    val insights: DerivedInsights,
    val recentWorkouts: List<WorkoutSummary>,
    val latestBody: BodySummary? = null,
    val bodyTrend: BodyTrend? = null,
    val history: List<CompactDay>
)

@Serializable
data class HealthContextPayload(
    val generatedAtIso: String,
    val windowDays: Int,
    val today: DailyHealthSnapshot,
    val avgDailySteps: Long,
    val avgSleepMinutes: Long?,
    val recentWorkouts: List<WorkoutSummary>,
    val latestBody: BodySummary?,
    val bodyTrend: BodyTrend? = null,
    val dailyHistory: List<DailyHealthSnapshot>
) {
    fun toPromptJson(): String {
        val promptPayload = PromptPayload(
            generatedAtIso = generatedAtIso,
            windowDays = windowDays,
            today = today,
            insights = HealthInsights.compute(this),
            recentWorkouts = recentWorkouts.take(5),
            latestBody = latestBody,
            bodyTrend = bodyTrend,
            history = dailyHistory
                .filter { it.date != today.date }
                .sortedByDescending { it.date }
                .map {
                    CompactDay(
                        date = it.date,
                        steps = it.steps,
                        sleepMin = it.sleep?.totalMinutes,
                        restingHr = it.vitals?.restingHr,
                        hrvMs = it.vitals?.hrvRmssdMs,
                        activeKcal = it.activeCaloriesKcal
                    )
                }
        )
        return compactJson.encodeToString(promptPayload)
    }

    companion object {
        private val compactJson = Json {
            prettyPrint = false
            encodeDefaults = true
            explicitNulls = false
        }
    }
}
