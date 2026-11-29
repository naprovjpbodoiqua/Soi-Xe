package com.namanh.soxe.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object DrivvoColors {
    val BluePrimary = Color(0xFF1976D2)
    val BlueDark = Color(0xFF1565C0)
    val BlueLight = Color(0xFFE3F2FD)
    val ExpenseOrange = Color(0xFFF57C00)
    val ExpenseLight = Color(0xFFFFF3E0)
    val EfficiencyGreen = Color(0xFF2E7D32)
    val EfficiencyLight = Color(0xFFE8F5E9)
    val Background = Color(0xFFF4F6F9)
    val Surface = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFF1E293B)
    val TextSecondary = Color(0xFF64748B)
    val Divider = Color(0xFFE2E8F0)
}

private val DrivvoLightScheme = lightColorScheme(
    primary = DrivvoColors.BluePrimary,
    onPrimary = Color.White,
    primaryContainer = DrivvoColors.BlueLight,
    onPrimaryContainer = DrivvoColors.BlueDark,
    secondary = DrivvoColors.ExpenseOrange,
    onSecondary = Color.White,
    background = DrivvoColors.Background,
    surface = DrivvoColors.Surface,
    surfaceVariant = Color(0xFFEEF2F6),
    onBackground = DrivvoColors.TextPrimary,
    onSurface = DrivvoColors.TextPrimary,
    onSurfaceVariant = DrivvoColors.TextSecondary
)

@Composable
fun DrivvoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DrivvoLightScheme,
        content = content
    )
}
