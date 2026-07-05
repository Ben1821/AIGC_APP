package com.example.finmaze.ui.arnav

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArrivalDetectorTest {

    @Test
    fun `does not arrive until required consecutive readings are all within radius`() {
        val detector = ArrivalDetector(radiusMeters = 5f, requiredConsecutive = 3)
        assertFalse(detector.onDistanceReading(4f))
        assertFalse(detector.onDistanceReading(3f))
        assertTrue(detector.onDistanceReading(2f))
    }

    @Test
    fun `a reading outside the radius resets the consecutive count`() {
        val detector = ArrivalDetector(radiusMeters = 5f, requiredConsecutive = 3)
        detector.onDistanceReading(4f)
        detector.onDistanceReading(4f)
        assertFalse(detector.onDistanceReading(50f))
        assertFalse(detector.onDistanceReading(4f))
        assertFalse(detector.onDistanceReading(4f))
        assertTrue(detector.onDistanceReading(4f))
    }

    @Test
    fun `forceArrive immediately marks arrival for the developer simulate-arrival button`() {
        val detector = ArrivalDetector(radiusMeters = 5f, requiredConsecutive = 3)
        detector.forceArrive()
        assertTrue(detector.hasArrived)
        assertTrue(detector.onDistanceReading(999f))
    }

    @Test
    fun `reset clears both the arrival flag and the consecutive count`() {
        val detector = ArrivalDetector(radiusMeters = 5f, requiredConsecutive = 3)
        detector.forceArrive()
        detector.reset()
        assertFalse(detector.hasArrived)
        assertFalse(detector.onDistanceReading(4f))
    }
}
