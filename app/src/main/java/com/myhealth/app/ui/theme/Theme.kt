package com.myhealth.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object HealthColors {
    val Background = Color(0xFF0A0D12)
    val BackgroundTop = Color(0xFF131C2E)
    val CardBg = Color(0xFF171A21)
    val CardBorder = Color(0xFF232833)
    val PillBg = Color(0xFF1B1F27)
    val CapsuleTrack = Color(0xFF262A34)
    val VitalsCapsule = Color(0xFF1C2638)

    val Green = Color(0xFF52D64D)
    val Blue = Color(0xFF3B9EFF)
    val Orange = Color(0xFFF97316)
    val Yellow = Color(0xFFFACC15)
    val Purple = Color(0xFF8B5CF6)
    val TextPrimary = Color(0xFFF3F4F6)
    val TextSecondary = Color(0xFF9CA3AF)
}

private val HealthDarkScheme = darkColorScheme(
    primary = HealthColors.Blue,
    onPrimary = Color(0xFF041324),
    primaryContainer = Color(0xFF1C2D47),
    onPrimaryContainer = Color(0xFFD6E8FF),
    secondary = HealthColors.Green,
    onSecondary = Color(0xFF072106),
    secondaryContainer = Color(0xFF182436),
    onSecondaryContainer = HealthColors.TextPrimary,
    tertiary = HealthColors.Orange,
    tertiaryContainer = Color(0xFF2B1C12),
    onTertiaryContainer = Color(0xFFFFD8BD),
    background = HealthColors.Background,
    onBackground = HealthColors.TextPrimary,
    surface = HealthColors.CardBg,
    onSurface = HealthColors.TextPrimary,
    surfaceVariant = HealthColors.CardBg,
    onSurfaceVariant = HealthColors.TextSecondary,
    outline = HealthColors.CardBorder
)

@Composable
fun MyHealthTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HealthDarkScheme,
        content = content
    )
}
