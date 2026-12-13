package com.myhealth.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import com.myhealth.app.data.local.WorkoutNoteEntity
import java.time.LocalDate
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myhealth.app.data.health.DailyHealthSnapshot
import com.myhealth.app.data.local.ChatMessageEntity
import com.myhealth.app.data.local.UserSettings
import com.myhealth.app.ui.theme.HealthColors
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    settings: UserSettings,
    latestEvaluation: ChatMessageEntity?,
    workoutNotes: List<WorkoutNoteEntity>,
    onRequestPermissions: () -> Unit,
    onRefresh: () -> Unit,
    onSelectContextDays: (Int) -> Unit,
    onToggleCheckIn: (String) -> Unit,
    onPickWorkoutPhoto: (Uri, String) -> Unit,
    onSaveWorkoutNote: (String, String) -> Unit,
    onEvaluateToday: (String?) -> Unit,
    onOpenSettings: () -> Unit
) {
    val selectedCheckIns = settings.dailyCheckInTags
    var selectedWorkoutDateIso by remember { mutableStateOf(LocalDate.now().toString()) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickWorkoutPhoto(uri, selectedWorkoutDateIso)
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(HealthColors.BackgroundTop, HealthColors.Background, HealthColors.Background)
                )
            )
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
                Text(
                    text = "MyHealth",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = HealthColors.TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = HealthColors.CardBg,
                        border = BorderStroke(1.dp, HealthColors.CardBorder)
                    ) {
                        IconButton(onClick = onRefresh, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Default.Refresh, contentDescription = "Atualizar", tint = HealthColors.TextPrimary)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = HealthColors.CardBg,
                        border = BorderStroke(1.dp, HealthColors.CardBorder)
                    ) {
                        IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Default.Settings, contentDescription = "Configurações", tint = HealthColors.TextPrimary)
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
                    title = "Health Connect indisponível",
                    body = "Instale ou atualize o app Health Connect na Play Store para sincronizar seu Galaxy Watch / Samsung Health."
                )
            } else if (!uiState.hasPermissions) {
                BannerCard(
                    title = "Permissões necessárias",
                    body = "Conceda acesso de leitura ao Health Connect para visualizar passos, sono, treinos e vitais.",
                    actionLabel = "Conceder permissões",
                    onAction = onRequestPermissions
                )
            }

            if (settings.apiKey.isBlank()) {
                BannerCard(
                    title = "OpenCode Go não configurado",
                    body = "Adicione sua API Key na aba Config para ativar o Coach IA.",
                    actionLabel = "Ir para Config",
                    onAction = onOpenSettings
                )
            }

            uiState.errorMessage?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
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

            if (uiState.isLoadingMetrics) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = HealthColors.Blue)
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

            val payload = uiState.healthContext
            if (payload != null) {
                val today = payload.today
                val stepGoal = settings.stepGoal.coerceAtLeast(1000L)

                // Card 1: Atividade & Tendência (7d)
                HealthCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Atividade e tendência",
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
                                today.steps >= stepGoal -> "Excelente" to HealthColors.Green
                                today.steps >= 5000 -> "Bom" to HealthColors.Blue
                                else -> "Abaixo da meta" to HealthColors.Yellow
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = statusColor
                            )
                            Text(
                                text = "Média ${payload.windowDays}d: ${formatNumber(payload.avgDailySteps)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = HealthColors.TextSecondary
                            )
                            val dist = today.distanceKm
                            val actCal = today.activeCaloriesKcal
                            if (dist != null || actCal != null) {
                                val extra = buildList {
                                    if (dist != null) add("${dist} km")
                                    if (actCal != null) add("${actCal.toInt()} kcal ativas")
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
                            text = "Sono",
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
                                    sleepMins >= 420 -> "Excelente"
                                    sleepMins >= 360 -> "Bom"
                                    sleepMins > 0 -> "Curto"
                                    else -> "Sem dados"
                                }
                                Text(
                                    text = sleepLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HealthColors.Blue
                                )
                            }
                        }
                        val sleepStages = buildList {
                            today.sleep?.deepMinutes?.let { add("Deep ${it}m") }
                            today.sleep?.remMinutes?.let { add("REM ${it}m") }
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
                            text = "Meta diária",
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
                            text = "Meta: ${formatNumber(stepGoal)} passos",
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
                            text = "${(pct * 100).toInt()}% concluído",
                            style = MaterialTheme.typography.labelSmall,
                            color = HealthColors.Green
                        )
                    }
                }

                // Card 3: Sinais Vitais
                HealthCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Sinais vitais",
                        style = MaterialTheme.typography.titleSmall,
                        color = HealthColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    val sortedHistory = ctx.dailyHistory.sortedByDescending { it.date }
                    val latestSpo2Entry = sortedHistory.firstOrNull { it.vitals?.avgSpo2Pct != null }
                    val (spo2Label, spo2Value) = when {
                        today.vitals?.avgSpo2Pct != null -> "SpO2" to "${today.vitals.avgSpo2Pct.toInt()}%"
                        latestSpo2Entry != null -> {
                            val parts = latestSpo2Entry.date.split("-")
                            val shortDate = if (parts.size == 3) "${parts[2]}/${parts[1]}" else latestSpo2Entry.date
                            "SpO2 ($shortDate)" to "${latestSpo2Entry.vitals!!.avgSpo2Pct!!.toInt()}%"
                        }
                        else -> "SpO2" to "—"
                    }
                    val hrvVal = today.vitals?.hrvRmssdMs
                        ?: sortedHistory.firstNotNullOfOrNull { it.vitals?.hrvRmssdMs }
                    val restingHrVal = today.vitals?.restingHr
                        ?: sortedHistory.firstNotNullOfOrNull { it.vitals?.restingHr }
                    val respRateVal = today.vitals?.respiratoryRateRpm
                        ?: sortedHistory.firstNotNullOfOrNull { it.vitals?.respiratoryRateRpm }
                    val (thirdVitalLabel, thirdVitalValue) = when {
                        hrvVal != null -> "HRV" to "${hrvVal.toInt()} ms"
                        restingHrVal != null -> "FC Rep." to "$restingHrVal bpm"
                        respRateVal != null -> "Resp." to "${respRateVal.toInt()} rpm"
                        today.vitals?.maxHr != null -> "FC Máx." to "${today.vitals.maxHr} bpm"
                        else -> "HRV" to "—"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        VitalCapsuleItem(
                            icon = Icons.Default.Favorite,
                            label = "FC",
                            value = today.vitals?.avgHr?.let { "${it.toInt()} bpm" } ?: "—"
                        )
                        VitalCapsuleItem(
                            icon = Icons.Default.Air,
                            label = spo2Label,
                            value = spo2Value
                        )
                        VitalCapsuleItem(
                            icon = Icons.Default.MonitorHeart,
                            label = thirdVitalLabel,
                            value = thirdVitalValue
                        )
                        VitalCapsuleItem(
                            icon = Icons.Default.LocalFireDepartment,
                            label = "Calorias",
                            value = today.caloriesBurnedKcal?.let { "${it.toInt()} kcal" } ?: "—"
                        )
                    }
                    val extraVitals = buildList {
                        today.vitals?.restingHr?.let { add("FC Repouso: $it bpm") }
                        today.vitals?.respiratoryRateRpm?.let { add("Resp: $it rpm") }
                        today.vitals?.vo2Max?.let { add("VO2 Max: $it") }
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

                // Card 4: Composição Corporal
                if (payload.latestBody != null) {
                    HealthCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Composição corporal",
                            style = MaterialTheme.typography.titleSmall,
                            color = HealthColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        payload.latestBody.weightKg?.let { weight ->
                            BodyMetricRow(
                                icon = Icons.Default.MonitorWeight,
                                label = "$weight kg",
                                progress = ((weight - 50.0) / 100.0).toFloat().coerceIn(0.15f, 0.95f)
                            )
                        }
                        payload.latestBody.bodyFatPct?.let { fat ->
                            Spacer(modifier = Modifier.height(10.dp))
                            BodyMetricRow(
                                icon = Icons.Default.Percent,
                                label = "$fat % gordura",
                                progress = (fat / 50.0).toFloat().coerceIn(0.15f, 0.95f)
                            )
                        }
                        payload.latestBody.leanBodyMassKg?.let { lean ->
                            Spacer(modifier = Modifier.height(10.dp))
                            BodyMetricRow(
                                icon = Icons.Default.FitnessCenter,
                                label = "$lean kg massa magra",
                                progress = (lean / (payload.latestBody.weightKg ?: 100.0)).toFloat().coerceIn(0.15f, 0.95f)
                            )
                        }
                        val extraBody = buildList {
                            payload.latestBody.bodyWaterKg?.let { add("Água: $it kg") }
                            payload.latestBody.bmrKcal?.let { add("TMB: ${it.toInt()} kcal") }
                        }
                        if (extraBody.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = extraBody.joinToString("  •  "),
                                style = MaterialTheme.typography.bodySmall,
                                color = HealthColors.TextSecondary
                            )
                        }
                        payload.bodyTrend?.let { trend ->
                            val deltas = buildList {
                                trend.deltaWeightKg?.let { d ->
                                    val sign = if (d >= 0) "+" else ""
                                    add("Δ peso: $sign${String.format("%.1f", d)} kg")
                                }
                                trend.deltaBodyFatPct?.let { d ->
                                    val sign = if (d >= 0) "+" else ""
                                    add("Δ gordura: $sign${String.format("%.1f", d)}%")
                                }
                            }
                            if (deltas.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = deltas.joinToString("  •  "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HealthColors.Blue
                                )
                            }
                        }
                    }
                }

                // Card 5: Treinos recentes
                if (payload.recentWorkouts.isNotEmpty()) {
                    HealthCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Treinos recentes",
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
                                    text = "${w.durationMinutes} min",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = HealthColors.Green
                                )
                            }
                        }
                    }
                }

                // Botão Coach IA
                val checkInOptions = listOf("Bem disposto", "Cansado", "Dor muscular", "Estressado")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    checkInOptions.forEach { tag ->
                        val isSelected = tag in selectedCheckIns
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onToggleCheckIn(tag)
                            },
                            label = {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = HealthColors.CardBg,
                                labelColor = HealthColors.TextSecondary,
                                selectedContainerColor = HealthColors.Blue.copy(alpha = 0.2f),
                                selectedLabelColor = HealthColors.Blue
                            )
                        )
                    }
                }

                val workoutDateOptions = remember {
                    val today = LocalDate.now()
                    listOf(
                        today.toString() to "Hoje",
                        today.minusDays(1).toString() to "Ontem",
                        today.minusDays(2).toString() to "Anteontem",
                        today.minusDays(3).toString() to "-3d"
                    )
                }
                val savedDates = remember(workoutNotes) { workoutNotes.map { it.dateIso }.toSet() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    workoutDateOptions.forEach { (dateIso, label) ->
                        val isSelected = selectedWorkoutDateIso == dateIso
                        val hasNote = dateIso in savedDates
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedWorkoutDateIso = dateIso },
                            label = {
                                Text(
                                    text = if (hasNote) "$label •" else label,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = HealthColors.CardBg,
                                labelColor = HealthColors.TextSecondary,
                                selectedContainerColor = HealthColors.Blue.copy(alpha = 0.2f),
                                selectedLabelColor = HealthColors.Blue
                            )
                        )
                    }
                }

                val selectedWorkoutNote = workoutNotes
                    .firstOrNull { it.dateIso == selectedWorkoutDateIso }
                    ?.content
                    .orEmpty()

                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !uiState.isExtractingWorkout,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, HealthColors.CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (uiState.isExtractingWorkout) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = HealthColors.Blue,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            Icons.Default.PhotoCamera,
                            contentDescription = null,
                            tint = HealthColors.Blue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            uiState.isExtractingWorkout -> "Lendo treino da foto..."
                            selectedWorkoutNote.isNotBlank() -> "Trocar foto do treino (OCR)"
                            else -> "Anexar foto do treino (OCR)"
                        },
                        color = HealthColors.TextPrimary
                    )
                }

                if (selectedWorkoutNote.isNotBlank()) {
                    OutlinedTextField(
                        value = selectedWorkoutNote,
                        onValueChange = { onSaveWorkoutNote(selectedWorkoutDateIso, it) },
                        label = { Text("Treino de $selectedWorkoutDateIso (editável)") },
                        maxLines = 6,
                        trailingIcon = {
                            IconButton(onClick = { onSaveWorkoutNote(selectedWorkoutDateIso, "") }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Limpar treino",
                                    tint = HealthColors.TextSecondary
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = {
                        val checkIn = selectedCheckIns.takeIf { it.isNotEmpty() }?.joinToString(", ")
                        onEvaluateToday(checkIn)
                    },
                    enabled = !uiState.isEvaluating,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HealthColors.Blue,
                        contentColor = Color(0xFF041324)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    if (uiState.isEvaluating) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = Color(0xFF041324),
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.isEvaluating) "Analisando com Coach IA..." else "Avaliar meu dia com Coach IA",
                        fontWeight = FontWeight.Bold
                    )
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

            if (latestEvaluation != null) {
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
                                text = "Briefing do Coach (${settings.selectedModel})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = HealthColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = cleanMarkdown(latestEvaluation.content),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HealthColors.TextPrimary,
                        lineHeight = 21.sp
                    )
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

            Spacer(modifier = Modifier.height(84.dp))
        }
    }
}

@Composable
private fun HealthCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = HealthColors.CardBg),
        border = BorderStroke(1.dp, HealthColors.CardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun SevenDayCapsuleChart(
    history: List<DailyHealthSnapshot>,
    goal: Long,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            if (history.isEmpty()) return@Canvas
            val count = history.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.42f).coerceAtMost(14.dp.toPx())
            val barHeight = size.height - 8.dp.toPx()

            history.forEachIndexed { idx, day ->
                val centerX = slotWidth * idx + slotWidth / 2f
                val left = centerX - barWidth / 2f
                drawRoundRect(
                    color = HealthColors.CapsuleTrack,
                    topLeft = Offset(left, 4.dp.toPx()),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
                val ratio = (day.steps.toFloat() / goal.toFloat()).coerceIn(0.08f, 1f)
                val dotY = 4.dp.toPx() + barHeight * (1f - ratio)
                val dotColor = when {
                    day.steps >= goal -> HealthColors.Green
                    day.steps >= 5000 -> HealthColors.Blue
                    else -> HealthColors.Yellow
                }
                drawCircle(
                    color = dotColor,
                    radius = barWidth * 0.55f,
                    center = Offset(centerX, dotY)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            history.forEach { day ->
                val dayNum = day.date.takeLast(2).trimStart('0').ifEmpty { day.date.takeLast(2) }
                Text(
                    text = dayNum,
                    style = MaterialTheme.typography.labelSmall,
                    color = HealthColors.TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SleepArcGauge(
    progress: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 10.dp.toPx()
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val startAngle = 150f
        val sweepMax = 240f

        drawArc(
            color = HealthColors.CapsuleTrack,
            startAngle = startAngle,
            sweepAngle = sweepMax,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        val activeSweep = sweepMax * progress.coerceIn(0f, 1f)
        if (activeSweep > 0f) {
            drawArc(
                color = HealthColors.Blue,
                startAngle = startAngle,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            val rad = Math.toRadians((startAngle + activeSweep).toDouble())
            val radius = arcSize.width / 2f
            val cx = size.width / 2f + (radius * cos(rad)).toFloat()
            val cy = size.height / 2f + (radius * sin(rad)).toFloat()
            drawCircle(
                color = Color.White,
                radius = strokeWidth * 0.45f,
                center = Offset(cx, cy)
            )
        }
    }
}

@Composable
private fun VitalCapsuleItem(
    icon: ImageVector,
    label: String,
    value: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(66.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(HealthColors.VitalsCapsule),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(HealthColors.Blue.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = HealthColors.Blue,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = HealthColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HealthColors.TextSecondary
        )
    }
}

@Composable
private fun BodyMetricRow(
    icon: ImageVector,
    label: String,
    progress: Float
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(HealthColors.Orange.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = HealthColors.Orange, modifier = Modifier.size(16.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = HealthColors.TextPrimary,
            modifier = Modifier.width(120.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(HealthColors.CapsuleTrack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        Brush.horizontalGradient(listOf(HealthColors.Green, HealthColors.Orange))
                    )
            )
        }
    }
}

@Composable
private fun BannerCard(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = HealthColors.VitalsCapsule),
        border = BorderStroke(1.dp, HealthColors.Blue.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = HealthColors.TextPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = body, style = MaterialTheme.typography.bodySmall, color = HealthColors.TextSecondary)
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

private fun formatMinutes(minutes: Long): String {
    val h = minutes / 60
    val m = minutes % 60
    return "${h}h${m.toString().padStart(2, '0')}m"
}

private fun formatNumber(value: Long): String {
    return value.toString().reversed().chunked(3).joinToString(".").reversed()
}

private fun cleanMarkdown(raw: String): String {
    return raw
        .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
        .replace("**", "")
        .trim()
}
