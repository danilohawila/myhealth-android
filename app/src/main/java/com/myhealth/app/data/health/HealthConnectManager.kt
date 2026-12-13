package com.myhealth.app.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.BodyWaterMassRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.LeanBodyMassRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.Vo2MaxRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

class HealthConnectManager(private val context: Context) {

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(RestingHeartRateRecord::class),
        HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
        HealthPermission.getReadPermission(OxygenSaturationRecord::class),
        HealthPermission.getReadPermission(RespiratoryRateRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getReadPermission(BodyFatRecord::class),
        HealthPermission.getReadPermission(LeanBodyMassRecord::class),
        HealthPermission.getReadPermission(BodyWaterMassRecord::class),
        HealthPermission.getReadPermission(BasalMetabolicRateRecord::class),
        HealthPermission.getReadPermission(Vo2MaxRecord::class),
        HealthPermission.getReadPermission(HydrationRecord::class),
        HealthPermission.getReadPermission(NutritionRecord::class),
        HealthPermission.getReadPermission(BloodPressureRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class)
    )

    fun isAvailable(): Boolean {
        return HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }

    private fun client(): HealthConnectClient = HealthConnectClient.getOrCreate(context)

    suspend fun grantedPermissions(): Set<String> {
        if (!isAvailable()) return emptySet()
        return client().permissionController.getGrantedPermissions().intersect(requiredPermissions)
    }

    suspend fun hasAnyPermission(): Boolean = grantedPermissions().isNotEmpty()

    suspend fun hasAllPermissions(): Boolean {
        if (!isAvailable()) return false
        val granted = client().permissionController.getGrantedPermissions()
        return granted.containsAll(requiredPermissions)
    }

    suspend fun hasBackgroundReadPermission(): Boolean {
        if (!isAvailable()) return false
        return runCatching {
            BACKGROUND_READ_PERMISSION in client().permissionController.getGrantedPermissions()
        }.getOrDefault(false)
    }

    private fun hasPerm(
        perms: Set<String>,
        recordClass: kotlin.reflect.KClass<out androidx.health.connect.client.records.Record>
    ): Boolean = HealthPermission.getReadPermission(recordClass) in perms

    suspend fun fetchHealthContext(days: Int = 7, granted: Set<String>? = null): HealthContextPayload = coroutineScope {
        val perms = granted ?: grantedPermissions()
        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val todayDate = LocalDate.now(zone)
        val startDate = todayDate.minusDays((days - 1).coerceAtLeast(0).toLong())
        val startInstant = startDate.atStartOfDay(zone).toInstant()
        val filter = TimeRangeFilter.between(startInstant, now)
        val localFilter = TimeRangeFilter.between(startDate.atStartOfDay(), LocalDateTime.now(zone))
        val hc = client()

        val aggDeferred = async {
            val stepsByDay = mutableMapOf<LocalDate, Long>()
            val distanceKmByDay = mutableMapOf<LocalDate, Double>()
            val activeCaloriesByDay = mutableMapOf<LocalDate, Double>()
            val caloriesByDay = mutableMapOf<LocalDate, Double>()
            val hydrationByDay = mutableMapOf<LocalDate, Double>()
            val nutritionByDay = mutableMapOf<LocalDate, Double>()
            val dailyMetrics = dailyAggregateMetrics(perms)
            if (dailyMetrics.isNotEmpty()) {
                runCatching {
                    val buckets = hc.aggregateGroupByPeriod(
                        AggregateGroupByPeriodRequest(
                            metrics = dailyMetrics,
                            timeRangeFilter = localFilter,
                            timeRangeSlicer = Period.ofDays(1)
                        )
                    )
                    buckets.forEach { bucket ->
                        val date = bucket.startTime.toLocalDate()
                        bucket.result[StepsRecord.COUNT_TOTAL]?.let { stepsByDay[date] = it }
                        bucket.result[DistanceRecord.DISTANCE_TOTAL]?.inKilometers?.let {
                            distanceKmByDay[date] = (it * 100).roundToLong() / 100.0
                        }
                        bucket.result[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories?.let {
                            activeCaloriesByDay[date] = it.roundToLong().toDouble()
                        }
                        bucket.result[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories?.let {
                            caloriesByDay[date] = it
                        }
                        bucket.result[HydrationRecord.VOLUME_TOTAL]?.inLiters?.let {
                            hydrationByDay[date] = (it * 100).roundToLong() / 100.0
                        }
                        bucket.result[NutritionRecord.ENERGY_TOTAL]?.inKilocalories?.let {
                            nutritionByDay[date] = it.roundToLong().toDouble()
                        }
                    }
                }
            }
            listOf(stepsByDay, distanceKmByDay, activeCaloriesByDay, caloriesByDay, hydrationByDay, nutritionByDay)
        }

        val sleepDeferred = async {
            if (!hasPerm(perms, SleepSessionRecord::class)) return@async emptyMap()
            runCatching {
                hc.readRecords(ReadRecordsRequest(SleepSessionRecord::class, filter, ascendingOrder = false)).records
                    .groupBy { it.endTime.atZone(zone).toLocalDate() }
                    .mapValues { (date, sessions) ->
                        val uniqueSessions = deduplicateSessions(sessions)
                        var total = 0L
                        var deep = 0L
                        var rem = 0L
                        var light = 0L
                        var awake = 0L
                        uniqueSessions.forEach { session ->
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
                        val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
                        val bedtimeIso = uniqueSessions.minOfOrNull { it.startTime }
                            ?.atZone(zone)?.let { timeFormatter.format(it) }
                        val wakeTimeIso = uniqueSessions.maxOfOrNull { it.endTime }
                            ?.atZone(zone)?.let { timeFormatter.format(it) }
                        SleepSummary(
                            date = date.toString(),
                            totalMinutes = total,
                            deepMinutes = deep,
                            remMinutes = rem,
                            lightMinutes = light,
                            awakeMinutes = awake,
                            bedtimeIso = bedtimeIso,
                            wakeTimeIso = wakeTimeIso
                        )
                    }
            }.getOrDefault(emptyMap())
        }

        val hrDeferred = async {
            if (!hasPerm(perms, HeartRateRecord::class)) return@async emptyMap()
            runCatching {
                hc.readRecords(ReadRecordsRequest(HeartRateRecord::class, filter, ascendingOrder = false)).records
                    .groupBy { it.startTime.atZone(zone).toLocalDate() }
                    .mapValues { (_, records) ->
                        val bpms = records.flatMap { it.samples }.map { it.beatsPerMinute }
                        if (bpms.isEmpty()) null else Triple(bpms.average(), bpms.min(), bpms.max())
                    }
            }.getOrDefault(emptyMap())
        }

        val hrvDeferred = async {
            if (!hasPerm(perms, HeartRateVariabilityRmssdRecord::class)) return@async emptyMap()
            runCatching {
                hc.readRecords(ReadRecordsRequest(HeartRateVariabilityRmssdRecord::class, filter, ascendingOrder = false)).records
                    .groupBy { it.time.atZone(zone).toLocalDate() }
                    .mapValues { (_, list) -> list.map { it.heartRateVariabilityMillis }.average() }
            }.getOrDefault(emptyMap())
        }

        val spo2Deferred = async {
            if (!hasPerm(perms, OxygenSaturationRecord::class)) return@async emptyMap()
            runCatching {
                hc.readRecords(ReadRecordsRequest(OxygenSaturationRecord::class, filter, ascendingOrder = false)).records
                    .groupBy { it.time.atZone(zone).toLocalDate() }
                    .mapValues { (_, list) -> list.map { it.percentage.value }.average() }
            }.getOrDefault(emptyMap())
        }

        val restingHrDeferred = async {
            if (!hasPerm(perms, RestingHeartRateRecord::class)) return@async emptyMap()
            runCatching {
                hc.readRecords(ReadRecordsRequest(RestingHeartRateRecord::class, filter, ascendingOrder = false)).records
                    .groupBy { it.time.atZone(zone).toLocalDate() }
                    .mapValues { (_, list) -> list.maxByOrNull { it.time }?.beatsPerMinute }
            }.getOrDefault(emptyMap())
        }

        val respRateDeferred = async {
            if (!hasPerm(perms, RespiratoryRateRecord::class)) return@async emptyMap()
            runCatching {
                hc.readRecords(ReadRecordsRequest(RespiratoryRateRecord::class, filter, ascendingOrder = false)).records
                    .groupBy { it.time.atZone(zone).toLocalDate() }
                    .mapValues { (_, list) -> list.map { it.rate }.average() }
            }.getOrDefault(emptyMap())
        }

        val vo2MaxDeferred = async {
            if (!hasPerm(perms, Vo2MaxRecord::class)) return@async emptyMap()
            runCatching {
                hc.readRecords(ReadRecordsRequest(Vo2MaxRecord::class, filter, ascendingOrder = false)).records
                    .groupBy { it.time.atZone(zone).toLocalDate() }
                    .mapValues { (_, list) -> list.maxByOrNull { it.time }?.vo2MillilitersPerMinuteKilogram }
            }.getOrDefault(emptyMap())
        }

        val bpDeferred = async {
            if (!hasPerm(perms, BloodPressureRecord::class)) return@async emptyMap()
            runCatching {
                hc.readRecords(ReadRecordsRequest(BloodPressureRecord::class, filter, ascendingOrder = false)).records
                    .groupBy { it.time.atZone(zone).toLocalDate() }
                    .mapValues { (_, list) ->
                        val latest = list.maxByOrNull { it.time }
                        if (latest != null) latest.systolic.inMillimetersOfMercury to latest.diastolic.inMillimetersOfMercury else null
                    }
            }.getOrDefault(emptyMap())
        }

        val workoutsDeferred = async {
            if (!hasPerm(perms, ExerciseSessionRecord::class)) return@async emptyList()
            runCatching {
                val workoutMetrics = workoutAggregateMetrics(perms)
                val canReadHr = hasPerm(perms, HeartRateRecord::class)
                hc.readRecords(ReadRecordsRequest(ExerciseSessionRecord::class, filter, ascendingOrder = false)).records
                    .sortedByDescending { it.startTime }
                    .take(10)
                    .map { ex ->
                        async {
                            val exFilter = TimeRangeFilter.between(ex.startTime, ex.endTime)
                            val aggDeferredEx = async {
                                if (workoutMetrics.isEmpty()) null else runCatching {
                                    hc.aggregate(
                                        AggregateRequest(
                                            metrics = workoutMetrics,
                                            timeRangeFilter = exFilter
                                        )
                                    )
                                }.getOrNull()
                            }
                            val bpmsDeferredEx = async {
                                if (!canReadHr) emptyList() else runCatching {
                                    hc.readRecords(ReadRecordsRequest(HeartRateRecord::class, exFilter)).records
                                        .flatMap { it.samples }.map { it.beatsPerMinute }
                                }.getOrDefault(emptyList())
                            }
                            val aggResult = aggDeferredEx.await()
                            val bpms = bpmsDeferredEx.await()
                            val caloriesKcal = (aggResult?.get(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)?.inKilocalories
                                ?: aggResult?.get(TotalCaloriesBurnedRecord.ENERGY_TOTAL)?.inKilocalories)
                                ?.roundToLong()?.toDouble()
                            val distanceKm = aggResult?.get(DistanceRecord.DISTANCE_TOTAL)?.inKilometers
                                ?.let { (it * 100).roundToLong() / 100.0 }
                            WorkoutSummary(
                                type = exerciseTypeName(ex.exerciseType),
                                title = ex.title,
                                durationMinutes = Duration.between(ex.startTime, ex.endTime).toMinutes(),
                                startIso = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(ex.startTime.atZone(zone)),
                                caloriesKcal = caloriesKcal,
                                distanceKm = distanceKm,
                                avgHr = if (bpms.isNotEmpty()) (bpms.average() * 10).roundToLong() / 10.0 else null,
                                maxHr = bpms.maxOrNull()
                            )
                        }
                    }
                    .awaitAll()
            }.getOrDefault(emptyList())
        }

        val weightDeferred = async {
            if (!hasPerm(perms, WeightRecord::class)) return@async emptyList()
            runCatching {
                hc.readRecords(ReadRecordsRequest(WeightRecord::class, filter, ascendingOrder = true)).records
                    .sortedBy { it.time }
            }.getOrDefault(emptyList())
        }

        val bodyFatDeferred = async {
            if (!hasPerm(perms, BodyFatRecord::class)) return@async emptyList()
            runCatching {
                hc.readRecords(ReadRecordsRequest(BodyFatRecord::class, filter, ascendingOrder = true)).records
                    .sortedBy { it.time }
            }.getOrDefault(emptyList())
        }

        val leanMassDeferred = async {
            if (!hasPerm(perms, LeanBodyMassRecord::class)) return@async emptyList()
            runCatching {
                hc.readRecords(ReadRecordsRequest(LeanBodyMassRecord::class, filter, ascendingOrder = true)).records
                    .sortedBy { it.time }
            }.getOrDefault(emptyList())
        }

        val bodyWaterDeferred = async {
            if (!hasPerm(perms, BodyWaterMassRecord::class)) return@async null
            runCatching {
                hc.readRecords(ReadRecordsRequest(BodyWaterMassRecord::class, filter, ascendingOrder = false)).records
                    .maxByOrNull { it.time }?.mass?.inKilograms
            }.getOrNull()
        }

        val bmrDeferred = async {
            if (!hasPerm(perms, BasalMetabolicRateRecord::class)) return@async null
            runCatching {
                hc.readRecords(ReadRecordsRequest(BasalMetabolicRateRecord::class, filter, ascendingOrder = false)).records
                    .maxByOrNull { it.time }?.basalMetabolicRate?.inKilocaloriesPerDay
            }.getOrNull()
        }

        @Suppress("UNCHECKED_CAST")
        val aggMaps = aggDeferred.await()
        @Suppress("UNCHECKED_CAST")
        val stepsByDay = aggMaps[0] as Map<LocalDate, Long>
        @Suppress("UNCHECKED_CAST")
        val distanceKmByDay = aggMaps[1] as Map<LocalDate, Double>
        @Suppress("UNCHECKED_CAST")
        val activeCaloriesByDay = aggMaps[2] as Map<LocalDate, Double>
        @Suppress("UNCHECKED_CAST")
        val caloriesByDay = aggMaps[3] as Map<LocalDate, Double>
        @Suppress("UNCHECKED_CAST")
        val hydrationByDay = aggMaps[4] as Map<LocalDate, Double>
        @Suppress("UNCHECKED_CAST")
        val nutritionByDay = aggMaps[5] as Map<LocalDate, Double>

        val sleepByDay = sleepDeferred.await()
        val hrByDay = hrDeferred.await()
        val hrvByDay = hrvDeferred.await()
        val spo2ByDay = spo2Deferred.await()
        val restingHrByDay = restingHrDeferred.await()
        val respRateByDay = respRateDeferred.await()
        val vo2MaxByDay = vo2MaxDeferred.await()
        val bpByDay = bpDeferred.await()
        val workouts = workoutsDeferred.await()
        val weightRecords = weightDeferred.await()
        val bodyFatRecords = bodyFatDeferred.await()
        val leanMassRecords = leanMassDeferred.await()
        val latestBodyWater = bodyWaterDeferred.await()
        val latestBmr = bmrDeferred.await()
        val latestWeight = weightRecords.lastOrNull()?.weight?.inKilograms
        val deltaWeight = computeSmoothedDelta(weightRecords.map { it.weight.inKilograms })

        val latestBodyFat = bodyFatRecords.lastOrNull()?.percentage?.value
        val deltaBodyFat = computeSmoothedDelta(bodyFatRecords.map { it.percentage.value })

        val latestLeanMass = leanMassRecords.lastOrNull()?.mass?.inKilograms
        val deltaLeanMass = computeSmoothedDelta(leanMassRecords.map { it.mass.inKilograms })

        val dailyHistory = (0 until days).map { offset ->
            val date = todayDate.minusDays(offset.toLong())
            val hrTriple = hrByDay[date]
            val hrv = hrvByDay[date]
            val spo2 = spo2ByDay[date]
            val restingHr = restingHrByDay[date]
            val respRate = respRateByDay[date]
            val vo2Max = vo2MaxByDay[date]
            val bp = bpByDay[date]
            val vitals = if (hrTriple != null || hrv != null || spo2 != null || restingHr != null || respRate != null || vo2Max != null || bp != null) {
                VitalsSummary(
                    avgHr = hrTriple?.first?.let { (it * 10).roundToLong() / 10.0 },
                    minHr = hrTriple?.second,
                    maxHr = hrTriple?.third,
                    restingHr = restingHr,
                    hrvRmssdMs = hrv?.let { (it * 10).roundToLong() / 10.0 },
                    avgSpo2Pct = spo2?.let { (it * 10).roundToLong() / 10.0 },
                    respiratoryRateRpm = respRate?.let { (it * 10).roundToLong() / 10.0 },
                    vo2Max = vo2Max?.let { (it * 10).roundToLong() / 10.0 },
                    bloodPressureSys = bp?.first?.let { (it * 10).roundToLong() / 10.0 },
                    bloodPressureDia = bp?.second?.let { (it * 10).roundToLong() / 10.0 }
                )
            } else null

            DailyHealthSnapshot(
                date = date.toString(),
                steps = stepsByDay[date] ?: 0L,
                distanceKm = distanceKmByDay[date],
                activeCaloriesKcal = activeCaloriesByDay[date],
                caloriesBurnedKcal = caloriesByDay[date]?.roundToLong()?.toDouble(),
                hydrationLiters = hydrationByDay[date],
                nutritionKcal = nutritionByDay[date],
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

        val effectiveLeanMass = latestLeanMass ?: if (latestWeight != null && latestBodyFat != null) {
            latestWeight * (1.0 - latestBodyFat / 100.0)
        } else null

        val latestBody = if (latestWeight != null || latestBodyFat != null || effectiveLeanMass != null || latestBodyWater != null || latestBmr != null) {
            BodySummary(
                weightKg = latestWeight?.let { (it * 10).roundToLong() / 10.0 },
                bodyFatPct = latestBodyFat?.let { (it * 10).roundToLong() / 10.0 },
                leanBodyMassKg = effectiveLeanMass?.let { (it * 10).roundToLong() / 10.0 },
                bodyWaterKg = latestBodyWater?.let { (it * 10).roundToLong() / 10.0 },
                bmrKcal = latestBmr?.roundToLong()?.toDouble()
            )
        } else null

        val bodyTrend = if (deltaWeight != null || deltaBodyFat != null || deltaLeanMass != null) {
            BodyTrend(
                periodDays = days,
                deltaWeightKg = deltaWeight,
                deltaBodyFatPct = deltaBodyFat,
                deltaLeanMassKg = deltaLeanMass
            )
        } else null

        HealthContextPayload(
            generatedAtIso = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(now.atZone(zone)),
            windowDays = days,
            today = todaySnapshot,
            avgDailySteps = avgSteps,
            avgSleepMinutes = avgSleep,
            recentWorkouts = workouts,
            latestBody = latestBody,
            bodyTrend = bodyTrend,
            dailyHistory = dailyHistory
        )
    }

    private fun deduplicateSessions(sessions: List<SleepSessionRecord>): List<SleepSessionRecord> {
        val sorted = sessions.sortedByDescending { Duration.between(it.startTime, it.endTime).toMinutes() }
        val kept = mutableListOf<SleepSessionRecord>()
        for (candidate in sorted) {
            val overlaps = kept.any { existing ->
                candidate.startTime.isBefore(existing.endTime) && candidate.endTime.isAfter(existing.startTime)
            }
            if (!overlaps) kept.add(candidate)
        }
        return kept
    }

    private fun exerciseTypeName(type: Int): String {
        val ptBr = com.myhealth.app.data.ai.CoachPromptBuilder.isPtBr()
        return when (type) {
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> if (ptBr) "Corrida" else "Running"
            ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> if (ptBr) "Caminhada" else "Walking"
            ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> if (ptBr) "Ciclismo" else "Cycling"
            ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
            ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> if (ptBr) "Natação" else "Swimming"
            ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> if (ptBr) "Musculação" else "Weightlifting"
            ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "HIIT"
            ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga"
            ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT -> if (ptBr) "Treino / Funcional" else "Workout / Functional"
            else -> if (ptBr) "Treino ($type)" else "Workout ($type)"
        }
    }

    companion object {
        const val BACKGROUND_READ_PERMISSION = "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND"

        fun computeSmoothedDelta(values: List<Double>): Double? {
            if (values.size < 2) return null
            val rawDelta = if (values.size >= 4) {
                val mid = values.size / 2
                values.subList(mid, values.size).average() - values.subList(0, mid).average()
            } else {
                values.last() - values.first()
            }
            return (rawDelta * 10.0).roundToLong() / 10.0
        }

        fun dailyAggregateMetrics(granted: Set<String>): Set<AggregateMetric<*>> = buildSet {
            if (HealthPermission.getReadPermission(StepsRecord::class) in granted) add(StepsRecord.COUNT_TOTAL)
            if (HealthPermission.getReadPermission(DistanceRecord::class) in granted) add(DistanceRecord.DISTANCE_TOTAL)
            if (HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted) add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
            if (HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class) in granted) add(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
            if (HealthPermission.getReadPermission(HydrationRecord::class) in granted) add(HydrationRecord.VOLUME_TOTAL)
            if (HealthPermission.getReadPermission(NutritionRecord::class) in granted) add(NutritionRecord.ENERGY_TOTAL)
        }

        fun workoutAggregateMetrics(granted: Set<String>): Set<AggregateMetric<*>> = buildSet {
            if (HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted) add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
            if (HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class) in granted) add(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
            if (HealthPermission.getReadPermission(DistanceRecord::class) in granted) add(DistanceRecord.DISTANCE_TOTAL)
        }
    }
}
