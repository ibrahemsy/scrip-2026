package com.example.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioPlaybackTimingTest {

    @Test
    fun sourcePosition_advancesAtDoubleSpeed() {
        val sourceTime = AudioPlaybackTiming.sourcePosition(
            sourceStartSec = 1f,
            elapsedTimelineSec = 0.75f,
            sourceDurationSec = 8f,
            playbackSpeed = 2f,
        )
        assertEquals(2.5f, sourceTime, 0.0001f)
    }

    @Test
    fun sourcePosition_advancesAtThreeQuarterSpeed() {
        val sourceTime = AudioPlaybackTiming.sourcePosition(
            sourceStartSec = 1f,
            elapsedTimelineSec = 2f,
            sourceDurationSec = 8f,
            playbackSpeed = 0.75f,
        )
        assertEquals(2.5f, sourceTime, 0.0001f)
    }

    @Test
    fun sourcePosition_clampsAtOriginalSourceEnd() {
        val sourceTime = AudioPlaybackTiming.sourcePosition(
            sourceStartSec = 3f,
            elapsedTimelineSec = 10f,
            sourceDurationSec = 5f,
            playbackSpeed = 2f,
        )
        assertEquals(5f, sourceTime, 0.0001f)
    }

    @Test
    fun normalizeSpeed_clampsUnsafeRate() {
        assertEquals(2f, AudioPlaybackTiming.normalizeSpeed(8f), 0.0001f)
        assertEquals(0.5f, AudioPlaybackTiming.normalizeSpeed(0.1f), 0.0001f)
    }

    @Test
    fun volumeAt_appliesLinearFadeIn() {
        assertEquals(0.5f, AudioPlaybackTiming.volumeAt(1f, 1f, 4f, 2f, 0f), 0.0001f)
    }

    @Test
    fun volumeAt_appliesLinearFadeOut() {
        assertEquals(0.5f, AudioPlaybackTiming.volumeAt(1f, 3f, 4f, 0f, 2f), 0.0001f)
    }

    @Test
    fun normalizeFades_scalesWhenTogetherTheyExceedClipLength() {
        val result = AudioPlaybackTiming.normalizeFades(4f, 3f, 3f)
        assertEquals(2f, result.fadeInSec, 0.0001f)
        assertEquals(2f, result.fadeOutSec, 0.0001f)
    }

    @Test
    fun automationGainAt_interpolatesBetweenControlPoints() {
        assertEquals(0.375f, AudioPlaybackTiming.automationGainAt(0.375f, listOf(0f, 0.25f, 0.5f, 0.75f, 1f)), 0.0001f)
    }

    @Test
    fun volumeAt_combinesMasterVolumeAndAutomation() {
        val gain = AudioPlaybackTiming.volumeAt(0.8f, 2f, 4f, 0f, 0f, listOf(0f, 0.5f, 1f, 0.5f, 0f))
        assertEquals(0.8f, gain, 0.0001f)
    }
}
