package com.myhealth.app.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

class HealthConnectManager(private val context: Context) {

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
        HealthPermission.getReadPermission(OxygenSaturationRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getReadPermission(BodyFatRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class)
    )

    fun isAvailable(): Boolean {
        return HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }

    private fun client(): HealthConnectClient = HealthConnectClient.getOrCreate(context)

    suspend fun hasAllPermissions(): Boolean {
        if (!isAvailable()) return false
        val granted = client().permissionController.getGrantedPermissions()
        return granted.containsAll(requiredPermissions)
    }

    suspend fun fetchHealthContext(days: Int = 7): HealthContextPayload {
        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val todayDate = LocalDate.now(zone)
        val startInstant = todayDate.minusDays((days - 1).coerceAtLeast(0).toLong())
            .atStartOfDay(zone)
            .toInstant()
        val filter = TimeRangeFilter.between(startInstant, now)
        val hc = client()

        val stepsByDay = runCatching {
            hc.readRecords(ReadRecordsRequest(StepsRecord::class, filter)).records
                .groupBy { it.startTime.atZone(zone).toLocalDate() }
                .mapValues { (_, list) -> list.sumOf { it.count } }
        }.getOrDefault(emptyMap())

        val caloriesByDay = runCatching {
            hc.readRecords(ReadRecordsRequest(TotalCaloriesBurnedRecord::class, filter)).records
                .groupBy { it.startTime.atZone(zone).toLocalDate() }
                .mapValues { (_, list) -> list.sumOf { it.energy.inKilocalories } }
        }.getOrDefault(emptyMap())

        val sleepByDay = runCatching {
            hc.readRecords(ReadRecordsRequest(SleepSessionRecord::class, filter)).records
                .groupBy { it.endTime.atZone(zone).toLocalDate() }
                .mapValues { (date, sessions) ->
                    var total = 0L
                    var deep = 0L
                    var rem = 0L
                    var light = 0L
                    var awake = 0L
                    sessions.forEach { session ->
                        total += Duration.between(session.startTime, session.endTime).toMinutes()
                        session.stages.forEach { stage ->
                            val mins = Duration.between(stage.startTime, stage.endTime).toMinutes()
                            when (stage.stage) {
                                SleepSessionRecord.STAGE_TYPE_DEEP -> deep += mins
                                SleepSessionRecord.STAGE_TYPE_REM -> rem += mins
                                SleepSessionRecord.STAGE_TYPE_LIGHT -> light += mins
                                SleepSessionRecord.STAGE_TYPE_AWAKE -> awake += mins
                            }
                        }
                    }
                    SleepSummary(
                        date = date.toString(),
                        totalMinutes = total,
                        deepMinutes = deep,
                        remMinutes = rem,
                        lightMinutes = light,
                        awakeMinutes = awake
                    )
                }
        }.getOrDefault(emptyMap())

        val hrByDay = runCatching {
            hc.readRecords(ReadRecordsRequest(HeartRateRecord::class, filter)).records
                .groupBy { it.startTime.atZone(zone).toLocalDate() }
                .mapValues { (_, records) ->
                    val bpms = records.flatMap { it.samples }.map { it.beatsPerMinute }
                    if (bpms.isEmpty()) null else Triple(bpms.average(), bpms.min(), bpms.max())
                }
        }.getOrDefault(emptyMap())

        val hrvByDay = runCatching {
            hc.readRecords(ReadRecordsRequest(HeartRateVariabilityRmssdRecord::class, filter)).records
                .groupBy { it.time.atZone(zone).toLocalDate() }
                .mapValues { (_, list) -> list.map { it.heartRateVariabilityMillis }.average() }
        }.getOrDefault(emptyMap())

        val spo2ByDay = runCatching {
            hc.readRecords(ReadRecordsRequest(OxygenSaturationRecord::class, filter)).records
                .groupBy { it.time.atZone(zone).toLocalDate() }
                .mapValues { (_, list) -> list.map { it.percentage.value }.average() }
        }.getOrDefault(emptyMap())

        val workouts = runCatching {
            hc.readRecords(ReadRecordsRequest(ExerciseSessionRecord::class, filter)).records
                .sortedByDescending { it.startTime }
                .take(10)
                .map { ex ->
                    WorkoutSummary(
                        type = exerciseTypeName(ex.exerciseType),
                        title = ex.title,
                        durationMinutes = Duration.between(ex.startTime, ex.endTime).toMinutes(),
                        startIso = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(ex.startTime.atZone(zone))
                    )
                }
        }.getOrDefault(emptyList())

        val latestWeight = runCatching {
            hc.readRecords(ReadRecordsRequest(WeightRecord::class, filter)).records
                .maxByOrNull { it.time }?.weight?.inKilograms
        }.getOrNull()

        val latestBodyFat = runCatching {
            hc.readRecords(ReadRecordsRequest(BodyFatRecord::class, filter)).records
                .maxByOrNull { it.time }?.percentage?.value
        }.getOrNull()

        val dailyHistory = (0 until days).map { offset ->
            val date = todayDate.minusDays(offset.toLong())
            val hrTriple = hrByDay[date]
            val hrv = hrvByDay[date]
            val spo2 = spo2ByDay[date]
            val vitals = if (hrTriple != null || hrv != null || spo2 != null) {
                VitalsSummary(
                    avgHr = hrTriple?.first?.let { (it * 10).roundToLong() / 10.0 },
                    minHr = hrTriple?.second,
                    maxHr = hrTriple?.third,
                    hrvRmssdMs = hrv?.let { (it * 10).roundToLong() / 10.0 },
                    avgSpo2Pct = spo2?.let { (it * 10).roundToLong() / 10.0 }
                )
            } else null

            DailyHealthSnapshot(
                date = date.toString(),
                steps = stepsByDay[date] ?: 0L,
                caloriesBurnedKcal = caloriesByDay[date]?.roundToLong()?.toDouble(),
                sleep = sleepByDay[date],
                vitals = vitals
            )
        }

        val todaySnapshot = dailyHistory.firstOrNull() ?: DailyHealthSnapshot(date = todayDate.toString())
        val avgSteps = if (dailyHistory.isNotEmpty()) {
            dailyHistory.map { it.steps }.average().roundToLong()
        } else 0L
        val sleepDurations = dailyHistory.mapNotNull { it.sleep?.totalMinutes }
        val avgSleep = if (sleepDurations.isNotEmpty()) {
            sleepDurations.average().roundToLong()
        } else null

        val latestBody = if (latestWeight != null || latestBodyFat != null) {
            BodySummary(
                weightKg = latestWeight?.let { (it * 10).roundToLong() / 10.0 },
                bodyFatPct = latestBodyFat?.let { (it * 10).roundToLong() / 10.0 }
            )
        } else null

        return HealthContextPayload(
            generatedAtIso = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(now.atZone(zone)),
            windowDays = days,
            today = todaySnapshot,
            avgDailySteps = avgSteps,
            avgSleepMinutes = avgSleep,
            recentWorkouts = workouts,
            latestBody = latestBody,
            dailyHistory = dailyHistory
        )
    }

    private fun exerciseTypeName(type: Int): String = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Corrida"
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Caminhada"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Ciclismo"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> "Natação"
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> "Musculação"
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "HIIT"
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga"
        else -> "Treino ($type)"
    }
}
