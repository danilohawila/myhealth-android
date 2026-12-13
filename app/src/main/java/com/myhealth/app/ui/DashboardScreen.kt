package com.myhealth.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myhealth.app.R
import com.myhealth.app.data.health.HealthInsights
import com.myhealth.app.data.health.ReadinessLevel
import com.myhealth.app.data.local.ChatMessageEntity
import com.myhealth.app.data.local.UserSettings
import com.myhealth.app.ui.theme.HealthColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    settings: UserSettings,
    latestEvaluation: ChatMessageEntity?,
    onRequestPermissions: () -> Unit,
    onRefresh: () -> Unit,
    onSelectContextDays: (Int) -> Unit,
    onOpenCoach: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissError: () -> Unit = {},
    onExportReport: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(HealthColors.BackgroundTop, HealthColors.Background, HealthColors.Background)
                )
            )
    ) {
        PullToRefreshBox(
            isRefreshing = uiState.isLoadingMetrics,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "MyHealth",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = HealthColors.TextPrimary
                        )
                        uiState.healthContext?.let { ctx ->
                            val formatted = formatUpdatedTime(ctx.generatedAtIso)
                            if (formatted.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.last_updated_fmt, formatted),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HealthColors.TextSecondary
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (uiState.healthContext != null) {
                            Surface(
                                shape = CircleShape,
                                color = HealthColors.CardBg,
                                border = BorderStroke(1.dp, HealthColors.CardBorder)
                            ) {
                                IconButton(onClick = onExportReport, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Default.Share, contentDescription = stringResource(R.string.cd_export_report), tint = HealthColors.TextPrimary)
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = HealthColors.CardBg,
                            border = BorderStroke(1.dp, HealthColors.CardBorder)
                        ) {
                            IconButton(onClick = onRefresh, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.cd_refresh), tint = HealthColors.TextPrimary)
                            }
                        }
                    }
                }

            // Inline window selector pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1, 7, 14, 30).forEach { days ->
                    val selected = settings.contextDays == days
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) HealthColors.Blue.copy(alpha = 0.2f) else HealthColors.CardBg,
                        border = BorderStroke(
                            1.dp,
                            if (selected) HealthColors.Blue else HealthColors.CardBorder
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectContextDays(days) }
                    ) {
                        Text(
                            text = "${days}d",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) HealthColors.Blue else HealthColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (!uiState.isHealthConnectAvailable) {
                BannerCard(
                    title = stringResource(R.string.hc_unavailable_title),
                    body = stringResource(R.string.hc_unavailable_body)
                )
            } else if (!uiState.hasPermissions) {
                BannerCard(
                    title = stringResource(R.string.permissions_required_title),
                    body = stringResource(R.string.permissions_required_body),
                    actionLabel = stringResource(R.string.grant_permissions),
                    onAction = onRequestPermissions
                )
            } else if (uiState.missingPermissionsCount > 0) {
                BannerCard(
                    title = stringResource(R.string.permissions_partial_title),
                    body = stringResource(R.string.permissions_partial_body_fmt, uiState.missingPermissionsCount),
                    actionLabel = stringResource(R.string.grant_permissions),
                    onAction = onRequestPermissions
                )
            }

            if (settings.apiKey.isBlank()) {
                BannerCard(
                    title = stringResource(R.string.opencode_unconfigured_title),
                    body = stringResource(R.string.opencode_unconfigured_body),
                    actionLabel = stringResource(R.string.go_to_config),
                    onAction = onOpenSettings
                )
            }

            uiState.errorMessage?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDismissError() }
                ) {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (uiState.isLoadingMetrics && uiState.healthContext == null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = HealthColors.Blue)
                }
            }

            val payload = uiState.healthContext
            if (payload != null) {
                val today = payload.today
                val stepGoal = settings.stepGoal.coerceAtLeast(1000L)
                val insights = remember(payload) { HealthInsights.compute(payload) }
                val readiness = remember(insights) { HealthInsights.readinessLevel(insights) }

                // Card 0: Prontidão & Alertas
                HealthCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.readiness_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = HealthColors.TextSecondary
                        )
                        val (badgeText, badgeColor) = when (readiness) {
                            ReadinessLevel.READY -> stringResource(R.string.readiness_ready) to HealthColors.Green
                            ReadinessLevel.CAUTION -> stringResource(R.string.readiness_caution) to HealthColors.Yellow
                            ReadinessLevel.RECOVERY -> stringResource(R.string.readiness_recovery) to HealthColors.Orange
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = badgeColor.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    val pills = buildList {
                        insights.restingHr?.deltaPct?.let {
                            add(stringResource(R.string.readiness_rhr_delta_fmt, formatSignedDelta(it, "%")))
                        }
                        insights.hrvRmssdMs?.deltaPct?.let {
                            add(stringResource(R.string.readiness_hrv_delta_fmt, formatSignedDelta(it, "%")))
                        }
                        val debt = insights.sleepDebt7dMinutes ?: 0L
                        if (debt > 0L) {
                            add(stringResource(R.string.readiness_sleep_debt_fmt, formatMinutes(debt)))
                        }
                    }
                    if (pills.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pills.forEach { pillText ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = HealthColors.VitalsCapsule
                                ) {
                                    Text(
                                        text = pillText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HealthColors.TextPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (insights.flags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            insights.flags.forEach { flag ->
                                val isMedical = flag == "LOW_SPO2" || flag == "HIGH_BLOOD_PRESSURE"
                                Text(
                                    text = "• ${flagLabel(flag)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isMedical) MaterialTheme.colorScheme.error else HealthColors.Yellow
                                )
                            }
                        }
                    }
                }

                // Card 1: Atividade & Tendência (7d)
                HealthCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.activity_trend),
                        style = MaterialTheme.typography.titleSmall,
                        color = HealthColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatNumber(today.steps),
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                color = HealthColors.TextPrimary
                            )
                            val (statusText, statusColor) = when {
                                today.steps >= stepGoal -> stringResource(R.string.status_excellent) to HealthColors.Green
                                today.steps >= 5000 -> stringResource(R.string.status_good) to HealthColors.Blue
                                else -> stringResource(R.string.status_below_goal) to HealthColors.Yellow
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = statusColor
                            )
                            Text(
                                text = stringResource(R.string.avg_steps_fmt, payload.windowDays, formatNumber(payload.avgDailySteps)),
                                style = MaterialTheme.typography.bodySmall,
                                color = HealthColors.TextSecondary
                            )
                            val dist = today.distanceKm
                            val actCal = today.activeCaloriesKcal
                            if (dist != null || actCal != null) {
                                val extra = buildList {
                                    if (dist != null) add(stringResource(R.string.distance_km_fmt, dist.toString()))
                                    if (actCal != null) add(stringResource(R.string.active_calories_fmt, actCal.toInt()))
                                }.joinToString(" • ")
                                Text(
                                    text = extra,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HealthColors.TextSecondary
                                )
                            }
                        }

                        val history = payload.dailyHistory.take(7).reversed()
                        SevenDayCapsuleChart(
                            history = history,
                            goal = stepGoal,
                            modifier = Modifier.width(168.dp)
                        )
                    }
                }

                // Row 2: Sono Gauge + Meta de Passos
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HealthCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.sleep_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = HealthColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val sleepMins = today.sleep?.totalMinutes ?: 0L
                        val sleepProgress = (sleepMins / 480f).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(112.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            SleepArcGauge(
                                progress = sleepProgress,
                                modifier = Modifier.size(104.dp)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (sleepMins > 0) formatMinutes(sleepMins) else "—",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HealthColors.TextPrimary
                                )
                                val sleepLabel = when {
                                    sleepMins >= 420 -> stringResource(R.string.status_excellent)
                                    sleepMins >= 360 -> stringResource(R.string.status_good)
                                    sleepMins > 0 -> stringResource(R.string.status_short)
                                    else -> stringResource(R.string.status_no_data)
                                }
                                Text(
                                    text = sleepLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HealthColors.Blue
                                )
                            }
                        }
                        val sleepStages = buildList {
                            today.sleep?.deepMinutes?.let { add(stringResource(R.string.sleep_deep_fmt, it)) }
                            today.sleep?.remMinutes?.let { add(stringResource(R.string.sleep_rem_fmt, it)) }
                        }
                        if (sleepStages.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = sleepStages.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = HealthColors.TextSecondary
                            )
                        }
                        val bedtime = today.sleep?.bedtimeIso
                        val wakeTime = today.sleep?.wakeTimeIso
                        if (bedtime != null && wakeTime != null) {
                            Text(
                                text = "$bedtime - $wakeTime",
                                style = MaterialTheme.typography.labelSmall,
                                color = HealthColors.TextSecondary
                            )
                        }
                    }

                    HealthCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.daily_goal_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = HealthColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = formatNumber(today.steps),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = HealthColors.TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.step_goal_fmt, formatNumber(stepGoal)),
                            style = MaterialTheme.typography.bodySmall,
                            color = HealthColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        val pct = (today.steps.toFloat() / stepGoal.toFloat()).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(HealthColors.CapsuleTrack)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(pct)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(HealthColors.Green)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.pct_completed_fmt, (pct * 100).toInt()),
                            style = MaterialTheme.typography.labelSmall,
                            color = HealthColors.Green
                        )
                    }
                }

                // Card 3: Sinais Vitais
                HealthCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.vitals_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = HealthColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    val sortedHistory = payload.dailyHistory.sortedByDescending { it.date }

                    val hrEntry = latestMetricWithDate(today, sortedHistory) { it.vitals?.avgHr }
                    val spo2Entry = latestMetricWithDate(today, sortedHistory) { it.vitals?.avgSpo2Pct }
                    val hrvEntry = latestMetricWithDate(today, sortedHistory) { it.vitals?.hrvRmssdMs }
                    val restingHrEntry = latestMetricWithDate(today, sortedHistory) { it.vitals?.restingHr }
                    val minHrEntry = latestMetricWithDate(today, sortedHistory) { it.vitals?.minHr }
                    val respRateEntry = latestMetricWithDate(today, sortedHistory) { it.vitals?.respiratoryRateRpm }
                    val vo2Entry = latestMetricWithDate(today, sortedHistory) { it.vitals?.vo2Max }

                    val hrLabel = hrEntry?.second?.let { stringResource(R.string.vital_with_date_fmt, stringResource(R.string.vital_hr), it) }
                        ?: stringResource(R.string.vital_hr)
                    val spo2Label = spo2Entry?.second?.let { stringResource(R.string.vital_with_date_fmt, stringResource(R.string.vital_spo2), it) }
                        ?: stringResource(R.string.vital_spo2)
                    val showingRhrInCapsule = hrvEntry == null && restingHrEntry != null
                    val (thirdLabel, thirdValue) = when {
                        hrvEntry != null -> {
                            val lbl = hrvEntry.second?.let { stringResource(R.string.vital_with_date_fmt, stringResource(R.string.vital_hrv), it) }
                                ?: stringResource(R.string.vital_hrv)
                            lbl to "${hrvEntry.first.toInt()} ms"
                        }
                        restingHrEntry != null -> {
                            val lbl = restingHrEntry.second?.let { stringResource(R.string.vital_with_date_fmt, stringResource(R.string.trends_rhr_label), it) }
                                ?: stringResource(R.string.trends_rhr_label)
                            lbl to "${restingHrEntry.first} bpm"
                        }
                        minHrEntry != null -> {
                            val lbl = minHrEntry.second?.let { stringResource(R.string.vital_with_date_fmt, stringResource(R.string.vital_min_hr), it) }
                                ?: stringResource(R.string.vital_min_hr)
                            lbl to "${minHrEntry.first} bpm"
                        }
                        else -> stringResource(R.string.vital_hrv) to "—"
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        VitalCapsuleItem(
                            icon = Icons.Default.Favorite,
                            label = hrLabel,
                            value = hrEntry?.first?.let { "${it.toInt()} bpm" } ?: "—"
                        )
                        VitalCapsuleItem(
                            icon = Icons.Default.Air,
                            label = spo2Label,
                            value = spo2Entry?.first?.let { "${it.toInt()}%" } ?: "—"
                        )
                        VitalCapsuleItem(
                            icon = Icons.Default.MonitorHeart,
                            label = thirdLabel,
                            value = thirdValue
                        )
                        VitalCapsuleItem(
                            icon = Icons.Default.LocalFireDepartment,
                            label = stringResource(R.string.vital_calories),
                            value = today.caloriesBurnedKcal?.let { "${it.toInt()} kcal" } ?: "—"
                        )
                    }
                    val extraVitals = buildList {
                        if (!showingRhrInCapsule) {
                            restingHrEntry?.let { (v, d) ->
                                val base = stringResource(R.string.vital_resting_hr_fmt, v)
                                add(if (d != null) "$base ($d)" else base)
                            }
                        }
                        respRateEntry?.let { (v, d) ->
                            val base = stringResource(R.string.vital_resp_fmt, v.toString())
                            add(if (d != null) "$base ($d)" else base)
                        }
                        vo2Entry?.let { (v, d) ->
                            val base = stringResource(R.string.vital_vo2_fmt, v.toString())
                            add(if (d != null) "$base ($d)" else base)
                        }
                    }
                    if (extraVitals.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = extraVitals.joinToString("  •  "),
                            style = MaterialTheme.typography.bodySmall,
                            color = HealthColors.TextSecondary
                        )
                    }
                }

                // Card 3b: Tendências 7d (Sono, FC Repouso, HRV)
                TrendSparklinesCard(history = payload.dailyHistory.sortedByDescending { it.date })

                // Card 4: Composição Corporal
                if (payload.latestBody != null) {
                    HealthCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.body_comp_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = HealthColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        val trend = payload.bodyTrend
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            payload.latestBody.weightKg?.let { weight ->
                                BodyStatTile(
                                    label = stringResource(R.string.body_weight_label),
                                    value = "$weight kg",
                                    delta = trend?.deltaWeightKg?.let { formatSignedDelta(it, " kg") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            payload.latestBody.bodyFatPct?.let { fat ->
                                BodyStatTile(
                                    label = stringResource(R.string.body_fat_label),
                                    value = "$fat%",
                                    delta = trend?.deltaBodyFatPct?.let { formatSignedDelta(it, "%") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            payload.latestBody.leanBodyMassKg?.let { lean ->
                                BodyStatTile(
                                    label = stringResource(R.string.body_lean_label),
                                    value = "$lean kg",
                                    delta = trend?.deltaLeanMassKg?.let { formatSignedDelta(it, " kg") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        val weight = payload.latestBody.weightKg
                        val lean = payload.latestBody.leanBodyMassKg
                        val fatPct = payload.latestBody.bodyFatPct
                            ?: if (weight != null && lean != null && weight > 0.0) ((weight - lean) / weight * 100.0) else null
                        if (fatPct != null && fatPct in 1.0..99.0) {
                            val fatFraction = (fatPct / 100.0).toFloat().coerceIn(0.05f, 0.95f)
                            val leanFraction = 1f - fatFraction
                            val leanPctInt = (leanFraction * 100f).toInt()
                            val fatPctInt = 100 - leanPctInt
                            val bodySplitCd = stringResource(R.string.cd_body_split_fmt, leanPctInt, fatPctInt)

                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .semantics { contentDescription = bodySplitCd }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(leanFraction)
                                        .fillMaxHeight()
                                        .background(HealthColors.Green)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(fatFraction)
                                        .fillMaxHeight()
                                        .background(HealthColors.Orange)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.body_split_legend_fmt, leanPctInt, fatPctInt),
                                style = MaterialTheme.typography.labelSmall,
                                color = HealthColors.TextSecondary
                            )
                        }

                        val extraBody = buildList {
                            payload.latestBody.bodyWaterKg?.let { add(stringResource(R.string.body_water_fmt, it.toString())) }
                            payload.latestBody.bmrKcal?.let { add(stringResource(R.string.body_bmr_fmt, it.toInt())) }
                        }
                        if (extraBody.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = extraBody.joinToString("  •  "),
                                style = MaterialTheme.typography.bodySmall,
                                color = HealthColors.TextSecondary
                            )
                        }
                    }
                }

                // Card 5: Treinos recentes
                if (payload.recentWorkouts.isNotEmpty()) {
                    HealthCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.recent_workouts_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = HealthColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        payload.recentWorkouts.take(3).forEach { w ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = w.title?.takeIf { it.isNotBlank() } ?: w.type,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HealthColors.TextPrimary
                                )
                                Text(
                                    text = stringResource(R.string.workout_duration_fmt, w.durationMinutes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = HealthColors.Green
                                )
                            }
                        }
                    }
                }

                // Botão Coach IA
                HealthCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = HealthColors.Purple,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.coach_card_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = HealthColors.TextPrimary
                            )
                        }
                        if (latestEvaluation != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val formattedTime = java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.getDefault())
                                    .format(java.util.Date(latestEvaluation.timestampMs))
                                Text(
                                    text = formattedTime,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HealthColors.TextSecondary
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = HealthColors.Purple.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "${latestEvaluation.windowDays}d",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HealthColors.Purple,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (latestEvaluation != null) {
                            cleanMarkdown(latestEvaluation.content)
                        } else {
                            stringResource(R.string.coach_card_empty)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = HealthColors.TextSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onOpenCoach,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HealthColors.Blue,
                            contentColor = Color(0xFF041324)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (latestEvaluation != null) {
                                stringResource(R.string.coach_read_full)
                            } else {
                                stringResource(R.string.coach_open_cta)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }
}
