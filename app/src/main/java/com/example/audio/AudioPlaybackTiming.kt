package com.example.audio

import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.min

/** Playback-rate and audio-envelope helpers shared by preview, export, and tests. */
internal object AudioPlaybackTiming {
    const val MIN_SPEED = 0.5f
    const val MAX_SPEED = 2f
    const val AUTOMATION_POINT_COUNT = 5
    data class FadeDurations(val fadeInSec: Float, val fadeOutSec: Float)

    fun normalizeSpeed(speed: Float): Float = speed.coerceIn(MIN_SPEED, MAX_SPEED)

    fun sourcePosition(sourceStartSec: Float, elapsedTimelineSec: Float, sourceDurationSec: Float, playbackSpeed: Float): Float {
        val sourceEnd = sourceDurationSec.coerceAtLeast(0f)
        val safeStart = sourceStartSec.coerceIn(0f, sourceEnd)
        return (safeStart + elapsedTimelineSec.coerceAtLeast(0f) * normalizeSpeed(playbackSpeed)).coerceIn(0f, sourceEnd)
    }

    fun normalizeFades(durationSec: Float, fadeInSec: Float, fadeOutSec: Float): FadeDurations {
        val duration = durationSec.coerceAtLeast(0f)
        var fadeIn = fadeInSec.coerceIn(0f, duration)
        var fadeOut = fadeOutSec.coerceIn(0f, duration)
        val total = fadeIn + fadeOut
        if (total > duration && total > 0f) {
            val scale = duration / total
            fadeIn *= scale
            fadeOut *= scale
        }
        return FadeDurations(fadeIn, fadeOut)
    }

    fun normalizeVolumeAutomation(levels: List<Float>): List<Float> {
        if (levels.size < 2) return emptyList()
        val safe = levels.take(25).map { it.coerceIn(0f, 1f) }
        if (safe.size == AUTOMATION_POINT_COUNT) return safe
        return List(AUTOMATION_POINT_COUNT) { index ->
            val position = index * (safe.lastIndex.toFloat() / (AUTOMATION_POINT_COUNT - 1))
            val left = floor(position).toInt().coerceIn(0, safe.lastIndex)
            val right = (left + 1).coerceAtMost(safe.lastIndex)
            val fraction = position - left
            safe[left] * (1f - fraction) + safe[right] * fraction
        }
    }

    fun automationGainAt(progress: Float, levels: List<Float>): Float {
        if (levels.size < 2) return 1f
        val position = progress.coerceIn(0f, 1f) * levels.lastIndex
        val left = floor(position).toInt().coerceIn(0, levels.lastIndex)
        val right = (left + 1).coerceAtMost(levels.lastIndex)
        val fraction = position - left
        val a = levels[left].coerceIn(0f, 1f)
        val b = levels[right].coerceIn(0f, 1f)
        return a * (1f - fraction) + b * fraction
    }

    fun fadeGainAt(elapsedSec: Float, durationSec: Float, fades: FadeDurations): Float {
        val duration = durationSec.coerceAtLeast(0f)
        if (duration <= 0f) return 0f
        val elapsed = elapsedSec.coerceIn(0f, duration)
        val fadeInGain = if (fades.fadeInSec > 0f) (elapsed / fades.fadeInSec).coerceIn(0f, 1f) else 1f
        val remaining = (duration - elapsed).coerceAtLeast(0f)
        val fadeOutGain = if (fades.fadeOutSec > 0f) (remaining / fades.fadeOutSec).coerceIn(0f, 1f) else 1f
        return min(fadeInGain, fadeOutGain)
    }

    /** Smooth side-chain music ducking with independent attack and release time constants. */
    fun nextDuckingGain(
        currentGain: Float,
        voiceActive: Boolean,
        duckingLevel: Float,
        deltaSec: Float,
        attackMs: Int,
        releaseMs: Int,
    ): Float {
        val current = currentGain.coerceIn(0f, 1f)
        val target = if (voiceActive) duckingLevel.coerceIn(0f, 1f) else 1f
        val timeConstantSec = (if (voiceActive) attackMs else releaseMs).coerceIn(20, 4000) / 1000f
        val elapsed = deltaSec.coerceAtLeast(0f)
        val coefficient = exp(-elapsed.toDouble() / timeConstantSec.toDouble()).toFloat()
        return (target + (current - target) * coefficient).coerceIn(0f, 1f)
    }

    fun volumeAt(
        baseVolume: Float, elapsedSec: Float, durationSec: Float,
        fadeInSec: Float, fadeOutSec: Float, automation: List<Float> = emptyList(),
    ): Float {
        val duration = durationSec.coerceAtLeast(0f)
        if (duration <= 0f) return 0f
        val elapsed = elapsedSec.coerceIn(0f, duration)
        val fades = normalizeFades(duration, fadeInSec, fadeOutSec)
        val fade = fadeGainAt(elapsed, duration, fades)
        val progress = (elapsed / duration).coerceIn(0f, 1f)
        return baseVolume.coerceIn(0f, 1f) * fade * automationGainAt(progress, automation)
    }
}
