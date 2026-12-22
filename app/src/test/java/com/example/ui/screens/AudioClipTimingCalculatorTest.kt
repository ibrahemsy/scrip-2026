package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioClipTimingCalculatorTest {

    @Test
    fun move_preservesDurationAndSourceOffsetWhileSnappingStart() {
        val start = AudioClipTimingCalculator.move(1.1f, 2f, 0.63f, 8f, 0.5f)
        assertEquals(1.5f, start, 0.0001f)
    }

    @Test
    fun move_clampsBeforeSceneEnd() {
        val start = AudioClipTimingCalculator.move(1f, 2f, 20f, 6f)
        assertEquals(4f, start, 0.0001f)
    }

    @Test
    fun trimStart_movesTimelineStartAndSourceStartTogetherAndPreservesEnd() {
        val timing = AudioClipTimingCalculator.trimStart(
            startTimeSec = 1f,
            durationSec = 3f,
            sourceStartSec = 0.5f,
            sourceDurationSec = 6f,
            deltaSec = 0.75f,
            sceneDurationSec = 8f,
        )
        assertEquals(1.75f, timing.startTimeSec, 0.0001f)
        assertEquals(2.25f, timing.durationSec, 0.0001f)
        assertEquals(1.25f, timing.sourceStartSec, 0.0001f)
        assertEquals(4f, timing.startTimeSec + timing.durationSec, 0.0001f)
    }

    @Test
    fun trimStart_cannotMoveBeforeAvailableSourceStart() {
        val timing = AudioClipTimingCalculator.trimStart(
            startTimeSec = 1f,
            durationSec = 2f,
            sourceStartSec = 0.2f,
            sourceDurationSec = 5f,
            deltaSec = -2f,
            sceneDurationSec = 8f,
        )
        assertEquals(0.8f, timing.startTimeSec, 0.0001f)
        assertEquals(2.2f, timing.durationSec, 0.0001f)
        assertEquals(0f, timing.sourceStartSec, 0.0001f)
    }

    @Test
    fun trimStart_respectsMinimumDurationAndOriginalSourceEnd() {
        val timing = AudioClipTimingCalculator.trimStart(
            startTimeSec = 1f,
            durationSec = 3f,
            sourceStartSec = 1f,
            sourceDurationSec = 4.2f,
            deltaSec = 10f,
            sceneDurationSec = 8f,
        )
        assertEquals(3.5f, timing.startTimeSec, 0.0001f)
        assertEquals(0.5f, timing.durationSec, 0.0001f)
        assertEquals(3.5f, timing.sourceStartSec, 0.0001f)
    }

    @Test
    fun resizeEnd_preservesStartAndClampsToSourceEnd() {
        val duration = AudioClipTimingCalculator.resizeEnd(
            startTimeSec = 2f,
            durationSec = 1f,
            sourceStartSec = 1f,
            sourceDurationSec = 4f,
            deltaSec = 10f,
            sceneDurationSec = 8f,
        )
        assertEquals(3f, duration, 0.0001f)
    }

    @Test
    fun resizeEnd_enforcesMinimumDuration() {
        val duration = AudioClipTimingCalculator.resizeEnd(
            startTimeSec = 1f,
            durationSec = 2f,
            sourceStartSec = 0f,
            sourceDurationSec = 6f,
            deltaSec = -10f,
            sceneDurationSec = 6f,
        )
        assertEquals(AudioClipTimingCalculator.MIN_DURATION_SEC, duration, 0.0001f)
    }

    @Test
    fun resizeEnd_supportsFreePrecisionWhenGridIsDisabled() {
        val duration = AudioClipTimingCalculator.resizeEnd(
            startTimeSec = 1f,
            durationSec = 1f,
            sourceStartSec = 0f,
            sourceDurationSec = 6f,
            deltaSec = 0.23f,
            sceneDurationSec = 6f,
        )
        assertEquals(1.23f, duration, 0.0001f)
    }
}
