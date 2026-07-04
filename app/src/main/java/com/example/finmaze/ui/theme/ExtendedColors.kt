package com.example.finmaze.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class FinMazeExtendedColors(
    val riskHighBg: Color,
    val riskHighFg: Color,
    val riskMediumBg: Color,
    val riskMediumFg: Color,
    val riskSafeBg: Color,
    val riskSafeFg: Color,
    val nodeLockedBg: Color,
    val nodeLockedFg: Color,
    val nodeUnlockedBg: Color,
    val nodeUnlockedFg: Color,
    val nodeCompletedBg: Color,
    val nodeCompletedFg: Color,
    val successBg: Color,
    val successFg: Color,
    val warningBg: Color,
    val warningFg: Color,
    val infoBg: Color,
    val infoFg: Color,
)

val LightExtendedColors = FinMazeExtendedColors(
    riskHighBg = Color(0xFFFDE7E7), riskHighFg = Color(0xFF7A1315),
    riskMediumBg = Color(0xFFFCEFC9), riskMediumFg = Color(0xFF5A3D02),
    riskSafeBg = Color(0xFFDCF3E7), riskSafeFg = Color(0xFF0B5A3B),
    nodeLockedBg = Color(0xFFE4E7E6), nodeLockedFg = Color(0xFF5B6B67),
    nodeUnlockedBg = Color(0xFFFFF3D6), nodeUnlockedFg = Color(0xFF8A5B00),
    nodeCompletedBg = Color(0xFFD9F0EA), nodeCompletedFg = Color(0xFF0B6B57),
    successBg = Color(0xFFCDF2DD), successFg = Color(0xFF04371F),
    warningBg = Color(0xFFFFE9BE), warningFg = Color(0xFF2B1C00),
    infoBg = Color(0xFFD8E8FB), infoFg = Color(0xFF062B4C),
)

val DarkExtendedColors = FinMazeExtendedColors(
    riskHighBg = Color(0xFF4A1113), riskHighFg = Color(0xFFFFDAD9),
    riskMediumBg = Color(0xFF402D06), riskMediumFg = Color(0xFFFFE1A6),
    riskSafeBg = Color(0xFF0B3D28), riskSafeFg = Color(0xFFB7F0D6),
    nodeLockedBg = Color(0xFF2A3532), nodeLockedFg = Color(0xFF9FB0AC),
    nodeUnlockedBg = Color(0xFF3D2E08), nodeUnlockedFg = Color(0xFFFFD37A),
    nodeCompletedBg = Color(0xFF0E332B), nodeCompletedFg = Color(0xFF7BE0C4),
    successBg = Color(0xFF0B3D26), successFg = Color(0xFF9BE7B9),
    warningBg = Color(0xFF402D06), warningFg = Color(0xFFFFCE7A),
    infoBg = Color(0xFF06355E), infoFg = Color(0xFFA8CFFF),
)

val LocalFinMazeExtendedColors = staticCompositionLocalOf { LightExtendedColors }
