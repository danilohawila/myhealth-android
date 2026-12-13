package com.myhealth.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myhealth.app.R
import com.myhealth.app.data.health.DailyHealthSnapshot
import com.myhealth.app.ui.theme.HealthColors
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun TrendSparklinesCard(history: List<DailyHealthSnapshot>) {
    val recent = history.take(7).reversed()
    val sleepValues = recent.mapNotNull { it.sleep?.totalMinutes?.toDouble()?.div(60.0) }
    val rhrValues = recent.mapNotNull { it.vitals?.restingHr?.toDouble() }
    val hrvValues = recent.mapNotNull { it.vitals?.hrvRmssdMs }
    val minHrValues = recent.mapNotNull { it.vitals?.minHr?.toDouble() }
    if (sleepValues.size < 2 && rhrValues.size < 2 && hrvValues.size < 2 && minHrValues.size < 2) return

    HealthCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.trends_7d_title),
            style = MaterialTheme.typography.titleSmall,
            color = HealthColors.TextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (sleepValues.size >= 2) {
                SparklineTile(
                    label = stringResource(R.string.trends_sleep_label),
                    values = sleepValues,
                    latestText = String.format(java.util.Locale.getDefault(), "%.1fh", sleepValues.last()),
                    color = HealthColors.Blue,
                    modifier = Modifier.weight(1f)
                )
            }
            if (rhrValues.size >= 2) {
                SparklineTile(
                    label = stringResource(R.string.trends_rhr_label),
                    values = rhrValues,
                    latestText = "${rhrValues.last().toInt()} bpm",
                    color = HealthColors.Orange,
                    modifier = Modifier.weight(1f)
                )
            }
            if (hrvValues.size >= 2) {
                SparklineTile(
                    label = stringResource(R.string.vital_hrv),
                    values = hrvValues,
                    latestText = "${hrvValues.last().toInt()} ms",
                    color = HealthColors.Green,
                    modifier = Modifier.weight(1f)
                )
            } else if (minHrValues.size >= 2) {
                SparklineTile(
                    label = stringResource(R.string.vital_min_hr),
                    values = minHrValues,
                    latestText = "${minHrValues.last().toInt()} bpm",
                    color = HealthColors.Purple,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SparklineTile(
    label: String,
    values: List<Double>,
    latestText: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(HealthColors.VitalsCapsule)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HealthColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = latestText,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = HealthColors.TextPrimary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        ) {
            val min = values.minOrNull() ?: return@Canvas
            val max = values.maxOrNull() ?: return@Canvas
            val range = (max - min).takeIf { it > 0.001 } ?: 1.0
            val stepX = if (values.size > 1) size.width / (values.size - 1) else size.width
            val path = Path()
            values.forEachIndexed { idx, v ->
                val x = idx * stepX
                val norm = ((v - min) / range).toFloat().coerceIn(0f, 1f)
                val y = size.height - 4.dp.toPx() - norm * (size.height - 8.dp.toPx())
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
internal fun flagLabel(flag: String): String = when (flag) {
    "RESTING_HR_ELEVATED" -> stringResource(R.string.flag_resting_hr_elevated)
    "HRV_SUPPRESSED" -> stringResource(R.string.flag_hrv_suppressed)
    "SHORT_SLEEP" -> stringResource(R.string.flag_short_sleep)
    "SLEEP_DEBT" -> stringResource(R.string.flag_sleep_debt)
    "LOW_SPO2" -> stringResource(R.string.flag_low_spo2)
    "HIGH_BLOOD_PRESSURE" -> stringResource(R.string.flag_high_bp)
    else -> flag
}

internal fun formatUpdatedTime(iso: String): String = runCatching {
    val dt = java.time.OffsetDateTime.parse(iso)
    dt.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM HH:mm"))
}.getOrDefault("")

@Composable
internal fun HealthCard(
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
internal fun SevenDayCapsuleChart(
    history: List<DailyHealthSnapshot>,
    goal: Long,
    modifier: Modifier = Modifier
) {
    val chartDesc = stringResource(R.string.cd_steps_chart_fmt, formatNumber(goal))
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .semantics { contentDescription = chartDesc }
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
internal fun SleepArcGauge(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val gaugeDesc = stringResource(R.string.cd_sleep_gauge_fmt, (progress * 100f).toInt())
    Canvas(modifier = modifier.semantics { contentDescription = gaugeDesc }) {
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
internal fun VitalCapsuleItem(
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
internal fun BodyStatTile(
    label: String,
    value: String,
    delta: String?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(HealthColors.VitalsCapsule)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HealthColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = HealthColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (delta != null) {
            Text(
                text = delta,
                style = MaterialTheme.typography.labelSmall,
                color = HealthColors.Blue
            )
        }
    }
}

internal fun formatShortDate(isoDate: String): String {
    val parts = isoDate.split("-")
    return if (parts.size == 3) "${parts[2]}/${parts[1]}" else isoDate
}

internal fun <T> latestMetricWithDate(
    today: DailyHealthSnapshot,
    sortedHistory: List<DailyHealthSnapshot>,
    extractor: (DailyHealthSnapshot) -> T?
): Pair<T, String?>? {
    extractor(today)?.let { return it to null }
    val entry = sortedHistory.firstOrNull { extractor(it) != null } ?: return null
    val value = extractor(entry) ?: return null
    return value to formatShortDate(entry.date)
}

internal fun formatSignedDelta(value: Double, suffix: String): String {
    val sign = if (value >= 0) "+" else ""
    return "$sign${String.format(java.util.Locale.getDefault(), "%.1f", value)}$suffix"
}

@Composable
internal fun BannerCard(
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

internal fun formatMinutes(minutes: Long): String {
    val h = minutes / 60
    val m = minutes % 60
    return "${h}h${m.toString().padStart(2, '0')}m"
}

internal fun formatNumber(value: Long): String {
    return value.toString().reversed().chunked(3).joinToString(".").reversed()
}

internal fun cleanMarkdown(raw: String): String {
    return raw
        .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
        .replace("**", "")
        .trim()
}
