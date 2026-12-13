package com.myhealth.app.data.health

import kotlinx.serialization.Serializable
import java.time.OffsetDateTime
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class ReadinessLevel { READY, CAUTION, RECOVERY }

@Serializable
data class MetricBaseline(
    val latest: Double? = null,
    val latestDate: String? = null,
    val baselineMean: Double? = null,
    val baselineSd: Double? = null,
    val deltaPct: Double? = null,
    val zScore: Double? = null,
    val sampleDays: Int = 0
)

@Serializable
data class DerivedInsights(
    val dayProgressPct: Int,
    val isPartialDay: Boolean,
    val avgStepsCompletedDays: Long? = null,
    val completedDaysWithSteps: Int = 0,
    val restingHr: MetricBaseline? = null,
    val hrvRmssdMs: MetricBaseline? = null,
    val sleepMinutes: MetricBaseline? = null,
    val sleepDebt7dMinutes: Long? = null,
    val nightsWithSleepData: Int = 0,
    val flags: List<String> = emptyList(),
    val missingData: List<String> = emptyList()
)

@Serializable
data class CompactDay(
    val date: String,
    val steps: Long,
    val sleepMin: Long? = null,
    val restingHr: Long? = null,
    val hrvMs: Double? = null,
    val activeKcal: Double? = null
)

object HealthInsights {
    const val SLEEP_TARGET_MIN = 420L

    fun compute(payload: HealthContextPayload): DerivedInsights {
        val history = payload.dailyHistory.sortedByDescending { it.date }
        val todayDate = payload.today.date
        val prior = history.filter { it.date != todayDate }

        val dayProgressPct = runCatching {
            val dt = OffsetDateTime.parse(payload.generatedAtIso)
            val minutes = dt.hour * 60 + dt.minute
            (minutes * 100.0 / 1440.0).roundToInt().coerceIn(0, 100)
        }.getOrDefault(100)
        val isPartialDay = dayProgressPct < 95

        val completed = prior.filter { it.steps > 0 }
        val avgStepsCompletedDays = if (completed.isNotEmpty()) {
            completed.map { it.steps }.average().roundToInt().toLong()
        } else {
            null
        }

        val restingHr = baseline(
            history.mapNotNull { d -> d.vitals?.restingHr?.let { d.date to it.toDouble() } }
        )
        val hrvRmssdMs = baseline(
            history.mapNotNull { d -> d.vitals?.hrvRmssdMs?.let { d.date to it } }
        )
        val sleepMinutes = baseline(
            history.mapNotNull { d -> d.sleep?.totalMinutes?.let { d.date to it.toDouble() } }
        )

        val recentSleepNights = history.mapNotNull { it.sleep }.take(7)
        val nightsWithSleepData = recentSleepNights.size
        val sleepDebt7dMinutes = if (nightsWithSleepData > 0) {
            recentSleepNights.sumOf { max(0L, SLEEP_TARGET_MIN - it.totalMinutes) }
        } else {
            null
        }

        val flags = buildList {
            if (restingHr != null) {
                val zElevated = (restingHr.zScore ?: Double.NEGATIVE_INFINITY) >= 1.5
                val absElevated = restingHr.sampleDays >= 3 &&
                    restingHr.latest != null &&
                    restingHr.baselineMean != null &&
                    (restingHr.latest - restingHr.baselineMean) >= 5.0
                if (zElevated || absElevated) add("RESTING_HR_ELEVATED")
            }
            if (hrvRmssdMs != null) {
                val zSuppressed = (hrvRmssdMs.zScore ?: Double.POSITIVE_INFINITY) <= -1.5
                val pctSuppressed = (hrvRmssdMs.deltaPct ?: Double.POSITIVE_INFINITY) <= -20.0
                if (zSuppressed || pctSuppressed) add("HRV_SUPPRESSED")
            }
            if ((sleepMinutes?.latest ?: Double.POSITIVE_INFINITY) < 360.0) {
                add("SHORT_SLEEP")
            }
            if ((sleepDebt7dMinutes ?: 0L) >= 300L) {
                add("SLEEP_DEBT")
            }
            val latestSpo2 = history.firstNotNullOfOrNull { it.vitals?.avgSpo2Pct }
            if (latestSpo2 != null && latestSpo2 < 92.0) {
                add("LOW_SPO2")
            }
            val latestBp = history.firstOrNull {
                it.vitals?.bloodPressureSys != null || it.vitals?.bloodPressureDia != null
            }?.vitals
            if (latestBp != null &&
                ((latestBp.bloodPressureSys ?: 0.0) >= 140.0 || (latestBp.bloodPressureDia ?: 0.0) >= 90.0)
            ) {
                add("HIGH_BLOOD_PRESSURE")
            }
        }

        val missingData = buildList {
            if (history.all { it.steps == 0L } && payload.today.steps == 0L) add("steps")
            if (history.none { it.sleep != null }) add("sleep")
            if (history.none { it.vitals?.restingHr != null }) add("restingHr")
            if (history.none { it.vitals?.hrvRmssdMs != null }) add("hrv")
            if (history.none { it.vitals?.avgSpo2Pct != null }) add("spo2")
            if (history.none { it.vitals?.bloodPressureSys != null || it.vitals?.bloodPressureDia != null }) {
                add("bloodPressure")
            }
            if (payload.latestBody == null) add("bodyComposition")
            if (payload.recentWorkouts.isEmpty()) add("workouts")
        }

        return DerivedInsights(
            dayProgressPct = dayProgressPct,
            isPartialDay = isPartialDay,
            avgStepsCompletedDays = avgStepsCompletedDays,
            completedDaysWithSteps = completed.size,
            restingHr = restingHr,
            hrvRmssdMs = hrvRmssdMs,
            sleepMinutes = sleepMinutes,
            sleepDebt7dMinutes = sleepDebt7dMinutes,
            nightsWithSleepData = nightsWithSleepData,
            flags = flags,
            missingData = missingData
        )
    }

    fun baseline(points: List<Pair<String, Double>>): MetricBaseline? {
        if (points.isEmpty()) return null
        val (latestDate, latest) = points.first()
        val rest = points.drop(1).map { it.second }
        if (rest.size < 3) {
            return MetricBaseline(
                latest = round1(latest),
                latestDate = latestDate,
                sampleDays = rest.size
            )
        }
        val mean = rest.average()
        val variance = rest.sumOf { (it - mean) * (it - mean) } / (rest.size - 1)
        val sd = sqrt(variance)
        val deltaPct = if (mean != 0.0) ((latest - mean) / mean) * 100.0 else null
        val zScore = if (sd > 0.0) (latest - mean) / sd else null

        return MetricBaseline(
            latest = round1(latest),
            latestDate = latestDate,
            baselineMean = round1(mean),
            baselineSd = round1(sd),
            deltaPct = deltaPct?.let { round1(it) },
            zScore = zScore?.let { round1(it) },
            sampleDays = rest.size
        )
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0

    fun readinessLevel(insights: DerivedInsights): ReadinessLevel {
        val severeFlags = setOf("LOW_SPO2", "HIGH_BLOOD_PRESSURE", "SHORT_SLEEP")
        return when {
            insights.flags.any { it in severeFlags } || insights.flags.size >= 2 -> ReadinessLevel.RECOVERY
            insights.flags.size == 1 -> ReadinessLevel.CAUTION
            else -> ReadinessLevel.READY
        }
    }
}
