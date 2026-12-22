package com.example.ui.screens

import kotlin.math.roundToInt

/** Pure timing math for moving and trimming audio clips on the scene timeline. */
internal object AudioClipTimingCalculator {
    const val MIN_DURATION_SEC = 0.5f

    fun move(
        startTimeSec: Float,
        durationSec: Float,
        deltaSec: Float,
        sceneDurationSec: Float,
        snapIntervalSec: Float? = null,
    ): Float {
        val sceneEnd = sceneDurationSec.coerceAtLeast(MIN_DURATION_SEC)
        val safeDuration = durationSec.coerceIn(MIN_DURATION_SEC, sceneEnd)
        return snap(startTimeSec + deltaSec, snapIntervalSec)
            .coerceIn(0f, (sceneEnd - safeDuration).coerceAtLeast(0f))
    }

    fun resizeEnd(
        startTimeSec: Float,
        durationSec: Float,
        deltaSec: Float,
        sceneDurationSec: Float,
        snapIntervalSec: Float? = null,
    ): Float {
        val sceneEnd = sceneDurationSec.coerceAtLeast(MIN_DURATION_SEC)
        val safeStart = startTimeSec.coerceIn(0f, (sceneEnd - MIN_DURATION_SEC).coerceAtLeast(0f))
        val maxDuration = (sceneEnd - safeStart).coerceAtLeast(MIN_DURATION_SEC)
        val safeDuration = durationSec.coerceIn(MIN_DURATION_SEC, maxDuration)
        val end = snap(safeStart + safeDuration + deltaSec, snapIntervalSec)
            .coerceIn(safeStart + MIN_DURATION_SEC, sceneEnd)
        return (end - safeStart).coerceAtLeast(MIN_DURATION_SEC)
    }

    private fun snap(value: Float, interval: Float?): Float {
        if (interval == null || interval <= 0f) return value
        return (value / interval).roundToInt() * interval
    }
}
