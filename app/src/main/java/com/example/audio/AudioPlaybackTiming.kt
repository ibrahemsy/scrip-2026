package com.example.audio

/** Playback-rate helpers shared by the preview scheduler and unit tests. */
internal object AudioPlaybackTiming {
    const val MIN_SPEED = 0.5f
    const val MAX_SPEED = 2f

    fun normalizeSpeed(speed: Float): Float =
        speed.coerceIn(MIN_SPEED, MAX_SPEED)

    fun sourcePosition(
        sourceStartSec: Float,
        elapsedTimelineSec: Float,
        sourceDurationSec: Float,
        playbackSpeed: Float,
    ): Float {
        val sourceEnd = sourceDurationSec.coerceAtLeast(0f)
        val safeStart = sourceStartSec.coerceIn(0f, sourceEnd)
        val elapsed = elapsedTimelineSec.coerceAtLeast(0f)
        val sourceTime = safeStart + elapsed * normalizeSpeed(playbackSpeed)
        return sourceTime.coerceIn(0f, sourceEnd)
    }
}
