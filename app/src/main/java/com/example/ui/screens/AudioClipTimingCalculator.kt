package com.example.ui.screens

import kotlin.math.min
import kotlin.math.roundToInt

/** Safe timing math for moving and trimming audio clips on a scene timeline. */
internal object AudioClipTimingCalculator {
    const val MIN_DURATION_SEC = 0.5f

    data class Timing(
        val startTimeSec: Float,
        val durationSec: Float,
        val sourceStartSec: Float,
    )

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

    fun trimStart(
        startTimeSec: Float,
        durationSec: Float,
        sourceStartSec: Float,
        sourceDurationSec: Float,
        deltaSec: Float,
        sceneDurationSec: Float,
        snapIntervalSec: Float? = null,
    ): Timing {
        val sceneEnd = sceneDurationSec.coerceAtLeast(MIN_DURATION_SEC)
        val sourceEnd = sourceDurationSec.coerceAtLeast(MIN_DURATION_SEC)
        val safeSourceStart = sourceStartSec.coerceIn(0f, (sourceEnd - MIN_DURATION_SEC).coerceAtLeast(0f))
        val safeDuration = durationSec.coerceIn(
            MIN_DURATION_SEC,
            min(sceneEnd - startTimeSec.coerceAtLeast(0f), sourceEnd - safeSourceStart).coerceAtLeast(MIN_DURATION_SEC),
        )
        val originalEnd = (startTimeSec + safeDuration).coerceIn(MIN_DURATION_SEC, sceneEnd)
        val snappedStart = snap(startTimeSec + deltaSec, snapIntervalSec)
        val minDelta = -min(startTimeSec.coerceAtLeast(0f), safeSourceStart)
        val maxDelta = min(
            safeDuration - MIN_DURATION_SEC,
            sourceEnd - safeSourceStart - MIN_DURATION_SEC,
        ).coerceAtLeast(0f)
        val appliedDelta = (snappedStart - startTimeSec).coerceIn(minDelta, maxDelta)
        val newStart = (startTimeSec + appliedDelta).coerceIn(0f, (originalEnd - MIN_DURATION_SEC).coerceAtLeast(0f))
        val actualDelta = newStart - startTimeSec
        return Timing(
            startTimeSec = newStart,
            durationSec = (originalEnd - newStart).coerceAtLeast(MIN_DURATION_SEC),
            sourceStartSec = (safeSourceStart + actualDelta).coerceIn(0f, (sourceEnd - MIN_DURATION_SEC).coerceAtLeast(0f)),
        )
    }

    fun resizeEnd(
        startTimeSec: Float,
        durationSec: Float,
        sourceStartSec: Float,
        sourceDurationSec: Float,
        deltaSec: Float,
        sceneDurationSec: Float,
        snapIntervalSec: Float? = null,
    ): Float {
        val sceneEnd = sceneDurationSec.coerceAtLeast(MIN_DURATION_SEC)
        val safeStart = startTimeSec.coerceIn(0f, (sceneEnd - MIN_DURATION_SEC).coerceAtLeast(0f))
        val sourceRemaining = (sourceDurationSec - sourceStartSec).coerceAtLeast(MIN_DURATION_SEC)
        val maxDuration = min(sceneEnd - safeStart, sourceRemaining).coerceAtLeast(MIN_DURATION_SEC)
        val safeDuration = durationSec.coerceIn(MIN_DURATION_SEC, maxDuration)
        val end = snap(safeStart + safeDuration + deltaSec, snapIntervalSec)
            .coerceIn(safeStart + MIN_DURATION_SEC, safeStart + maxDuration)
        return (end - safeStart).coerceAtLeast(MIN_DURATION_SEC)
    }

    private fun snap(value: Float, interval: Float?): Float {
        if (interval == null || interval <= 0f) return value
        return (value / interval).roundToInt() * interval
    }
}
