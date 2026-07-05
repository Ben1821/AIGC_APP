package com.example.finmaze.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class FinMazeExtendedColors(
    val partLockedBg: Color,
    val partLockedFg: Color,
    val partTargetBg: Color,
    val partTargetFg: Color,
    val partCompletedBg: Color,
    val partCompletedFg: Color,
    val successBg: Color,
    val successFg: Color,
    val warningBg: Color,
    val warningFg: Color,
    val infoBg: Color,
    val infoFg: Color,
)

val LightExtendedColors = FinMazeExtendedColors(
    partLockedBg = Color(0xFFE7E4DC), partLockedFg = Color(0xFF5B6460),
    partTargetBg = Color(0xFFFCEFC9), partTargetFg = Color(0xFF5A3D02),
    partCompletedBg = Color(0xFFD1E8E2), partCompletedFg = Color(0xFF0B2E27),
    successBg = Color(0xFF2E7D32), successFg = Color(0xFFFFFFFF),
    warningBg = Color(0xFFE6A23C), warningFg = Color(0xFF2B1C00),
    infoBg = Color(0xFF1976D2), infoFg = Color(0xFFFFFFFF),
)

val DarkExtendedColors = FinMazeExtendedColors(
    partLockedBg = Color(0xFF2C3330), partLockedFg = Color(0xFF9FB0AC),
    partTargetBg = Color(0xFF402D06), partTargetFg = Color(0xFFFFE1A6),
    partCompletedBg = Color(0xFF23473D), partCompletedFg = Color(0xFFB9E4D6),
    successBg = Color(0xFF1B5E20), successFg = Color(0xFFCDF2DD),
    warningBg = Color(0xFF8A5B00), warningFg = Color(0xFFFFE1A6),
    infoBg = Color(0xFF0D47A1), infoFg = Color(0xFFD8E8FB),
)

val LocalFinMazeExtendedColors = staticCompositionLocalOf { LightExtendedColors }
