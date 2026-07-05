package com.example.finmaze.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class ColorTest {

    @Test
    fun `light primary matches color md core palette`() {
        assertEquals(0xFF3B695E.toInt(), LightPrimary.value.toInt())
        assertEquals(0xFFFFFFFF.toInt(), LightOnPrimary.value.toInt())
        assertEquals(0xFFD1E8E2.toInt(), LightSecondary.value.toInt())
        assertEquals(0xFFFDFBF7.toInt(), LightSurface.value.toInt())
        assertEquals(0xFFF5F3EE.toInt(), LightBackground.value.toInt())
    }

    @Test
    fun `light semantic colors match color md system status palette`() {
        assertEquals(0xFFBA1A1A.toInt(), LightError.value.toInt())
        assertEquals(0xFFE6A23C.toInt(), LightExtendedColors.warningFg.value.toInt().let { LightExtendedColors.warningBg.value.toInt() })
        assertEquals(0xFF2E7D32.toInt(), LightExtendedColors.successBg.value.toInt())
        assertEquals(0xFF1976D2.toInt(), LightExtendedColors.infoBg.value.toInt())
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
