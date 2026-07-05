package com.example.finmaze.ui.arnav

/**
 * SPEC §4.5:距離 ≤ 觸發半徑且連續數次讀數皆在半徑內才觸發抵達(去抖動,避免 GPS 抖動誤觸)。
 */
class ArrivalDetector(
    private val radiusMeters: Float = 5f,
    private val requiredConsecutive: Int = 3,
) {
    private var consecutiveCount = 0

    var hasArrived: Boolean = false
        private set

    fun onDistanceReading(distanceMeters: Float): Boolean {
        if (hasArrived) return true
        if (distanceMeters <= radiusMeters) {
            consecutiveCount++
        } else {
            consecutiveCount = 0
        }
        if (consecutiveCount >= requiredConsecutive) {
            hasArrived = true
        }
        return hasArrived
    }

    fun forceArrive() {
        hasArrived = true
    }

    fun reset() {
        consecutiveCount = 0
        hasArrived = false
    }
}
