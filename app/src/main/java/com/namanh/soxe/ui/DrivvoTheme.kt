package com.namanh.soxe.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object DrivvoColors {
    val BluePrimary = Color(0xFF1A6DFF)
    val BlueDark = Color(0xFF0F4CC2)
    val BlueLight = Color(0xFFEDF4FF)
    val ExpenseOrange = Color(0xFFEA6C0A)
    val ExpenseLight = Color(0xFFFFF4EA)
    val EfficiencyGreen = Color(0xFF168A4C)
    val EfficiencyLight = Color(0xFFEAF7EF)
    val Background = Color(0xFFF6F7FB)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceSubtle = Color(0xFFF1F4F9)
    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF64748B)
    val Divider = Color(0xFFE6EAF2)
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
    surfaceVariant = DrivvoColors.SurfaceSubtle,
    onBackground = DrivvoColors.TextPrimary,
    onSurface = DrivvoColors.TextPrimary,
    onSurfaceVariant = DrivvoColors.TextSecondary,
    outline = DrivvoColors.Divider
)

private val DrivvoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun DrivvoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DrivvoLightScheme,
        shapes = DrivvoShapes,
        content = content
    )
}
