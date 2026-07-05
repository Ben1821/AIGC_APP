package com.example.finmaze.ui.arnav

import org.junit.Assert.assertEquals
import org.junit.Test

class BearingCalculatorTest {

    @Test
    fun `rotation is the simple difference when target is ahead of device heading`() {
        assertEquals(90f, BearingCalculator.rotationForArrow(deviceAzimuthDeg = 0f, targetBearingDeg = 90f), 0.001f)
    }

    @Test
    fun `rotation wraps around the 0-360 boundary`() {
        assertEquals(20f, BearingCalculator.rotationForArrow(deviceAzimuthDeg = 350f, targetBearingDeg = 10f), 0.001f)
    }

    @Test
    fun `smooth moves fully to target when factor is 1`() {
        assertEquals(10f, BearingCalculator.smooth(previous = 350f, target = 10f, factor = 1f), 0.001f)
    }

    @Test
    fun `smooth takes the shortest path across the 0-360 boundary instead of the long way round`() {
        // previous=350, target=10 are only 20 degrees apart via the wrap, not 340 degrees the other way.
        val halfway = BearingCalculator.smooth(previous = 350f, target = 10f, factor = 0.5f)
        assertEquals(0f, halfway, 0.001f)
    }
}
