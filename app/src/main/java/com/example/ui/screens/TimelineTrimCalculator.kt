package com.example.ui.screens

import kotlin.math.roundToInt

/**
 * Pure timing math shared by timeline trim handles and their unit tests.
 * The original opposite edge is kept fixed while one side is being trimmed.
 */
internal object TimelineTrimCalculator {
    const val MIN_DURATION_SEC = 0.4f

    data class Timing(
        val startTimeSec: Float,
        val durationSec: Float,
    )

    fun trimStart(
        startTimeSec: Float,
        durationSec: Float,
        deltaSec: Float,
        sceneDurationSec: Float,
        snapIntervalSec: Float? = null,
    ): Timing {
        val sceneEnd = sceneDurationSec.coerceAtLeast(MIN_DURATION_SEC)
        val safeStart = startTimeSec.coerceIn(0f, (sceneEnd - MIN_DURATION_SEC).coerceAtLeast(0f))
        val originalEnd = (startTimeSec + durationSec.coerceAtLeast(MIN_DURATION_SEC))
            .coerceIn(safeStart + MIN_DURATION_SEC, sceneEnd)
        val requestedStart = snap(startTimeSec + deltaSec, snapIntervalSec)
        val newStart = requestedStart.coerceIn(0f, (originalEnd - MIN_DURATION_SEC).coerceAtLeast(0f))
        return Timing(
            startTimeSec = newStart,
            durationSec = (originalEnd - newStart).coerceAtLeast(MIN_DURATION_SEC),
        )
    }

    fun trimEnd(
        startTimeSec: Float,
        durationSec: Float,
        deltaSec: Float,
        sceneDurationSec: Float,
        snapIntervalSec: Float? = null,
    ): Timing {
        val sceneEnd = sceneDurationSec.coerceAtLeast(MIN_DURATION_SEC)
        val safeStart = startTimeSec.coerceIn(0f, (sceneEnd - MIN_DURATION_SEC).coerceAtLeast(0f))
        val maxDuration = (sceneEnd - safeStart).coerceAtLeast(MIN_DURATION_SEC)
        val safeDuration = durationSec.coerceIn(MIN_DURATION_SEC, maxDuration)
        val originalEnd = safeStart + safeDuration
        val requestedEnd = snap(originalEnd + deltaSec, snapIntervalSec)
        val newEnd = requestedEnd.coerceIn(safeStart + MIN_DURATION_SEC, sceneEnd)
        return Timing(
            startTimeSec = safeStart,
            durationSec = (newEnd - safeStart).coerceAtLeast(MIN_DURATION_SEC),
        )
    }

    private fun snap(timeSec: Float, intervalSec: Float?): Float {
        if (intervalSec == null || intervalSec <= 0f) return timeSec
        return (timeSec / intervalSec).roundToInt() * intervalSec
    }
}
