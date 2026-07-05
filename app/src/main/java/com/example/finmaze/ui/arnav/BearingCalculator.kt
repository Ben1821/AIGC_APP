package com.example.finmaze.ui.arnav

/**
 * SPEC §4.6:箭頭旋轉角度 = 目標方位角 − 裝置方位角,轉為 0~360,並做平滑處理避免抖動。
 */
object BearingCalculator {

    fun rotationForArrow(deviceAzimuthDeg: Float, targetBearingDeg: Float): Float {
        return ((targetBearingDeg - deviceAzimuthDeg) % 360f + 360f) % 360f
    }

    fun smooth(previous: Float, target: Float, factor: Float = 0.2f): Float {
        val shortestDelta = ((target - previous + 540f) % 360f) - 180f
        return (previous + shortestDelta * factor + 360f) % 360f
    }
}
