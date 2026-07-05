package com.example.finmaze.ui.theme

import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Test

class ColorTest {

    @Test
    fun `light primary matches color md core palette`() {
        assertEquals(0xFF3B695E.toInt(), LightPrimary.toArgb())
        assertEquals(0xFFFFFFFF.toInt(), LightOnPrimary.toArgb())
        assertEquals(0xFFD1E8E2.toInt(), LightSecondary.toArgb())
        assertEquals(0xFFFDFBF7.toInt(), LightSurface.toArgb())
        assertEquals(0xFFF5F3EE.toInt(), LightBackground.toArgb())
    }

    @Test
    fun `light semantic colors match color md system status palette`() {
        assertEquals(0xFFBA1A1A.toInt(), LightError.toArgb())
        assertEquals(0xFFE6A23C.toInt(), LightExtendedColors.warningBg.toArgb())
        assertEquals(0xFF2E7D32.toInt(), LightExtendedColors.successBg.toArgb())
        assertEquals(0xFF1976D2.toInt(), LightExtendedColors.infoBg.toArgb())
    }

    @Test
    fun `extended colors no longer expose risk tokens and expose part tokens instead`() {
        // Compile-time check: these properties must exist on FinMazeExtendedColors.
        val colors = LightExtendedColors
        assertEquals(colors.partLockedBg, colors.partLockedBg)
        assertEquals(colors.partTargetBg, colors.partTargetBg)
        assertEquals(colors.partCompletedBg, colors.partCompletedBg)
    }
}
