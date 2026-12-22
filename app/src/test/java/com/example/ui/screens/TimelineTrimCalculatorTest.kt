package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineTrimCalculatorTest {

    @Test
    fun trimStart_movesBeginningAndPreservesEnd() {
        val timing = TimelineTrimCalculator.trimStart(
            startTimeSec = 1f,
            durationSec = 3f,
            deltaSec = 0.5f,
            sceneDurationSec = 8f,
            snapIntervalSec = 0.5f,
        )

        assertEquals(1.5f, timing.startTimeSec, 0.0001f)
        assertEquals(2.5f, timing.durationSec, 0.0001f)
        assertEquals(4f, timing.startTimeSec + timing.durationSec, 0.0001f)
    }

    @Test
    fun trimStart_doesNotCrossEndOrBreakMinimumDuration() {
        val timing = TimelineTrimCalculator.trimStart(
            startTimeSec = 1f,
            durationSec = 3f,
            deltaSec = 20f,
            sceneDurationSec = 8f,
        )

        assertEquals(3.6f, timing.startTimeSec, 0.0001f)
        assertEquals(TimelineTrimCalculator.MIN_DURATION_SEC, timing.durationSec, 0.0001f)
    }

    @Test
    fun trimEnd_clampsAtSceneBoundary() {
        val timing = TimelineTrimCalculator.trimEnd(
            startTimeSec = 5f,
            durationSec = 1f,
            deltaSec = 5f,
            sceneDurationSec = 6f,
        )

        assertEquals(5f, timing.startTimeSec, 0.0001f)
        assertEquals(1f, timing.durationSec, 0.0001f)
        assertEquals(6f, timing.startTimeSec + timing.durationSec, 0.0001f)
    }

    @Test
    fun trimEnd_respectsGridAndMinimumDuration() {
        val timing = TimelineTrimCalculator.trimEnd(
            startTimeSec = 1.1f,
            durationSec = 1f,
            deltaSec = -5f,
            sceneDurationSec = 6f,
            snapIntervalSec = 0.5f,
        )

        assertEquals(1.1f, timing.startTimeSec, 0.0001f)
        assertEquals(TimelineTrimCalculator.MIN_DURATION_SEC, timing.durationSec, 0.0001f)
    }

    @Test
    fun trimEnd_allowsFreePrecisionWhenGridIsDisabled() {
        val timing = TimelineTrimCalculator.trimEnd(
            startTimeSec = 1f,
            durationSec = 1f,
            deltaSec = 0.23f,
            sceneDurationSec = 6f,
            snapIntervalSec = null,
        )

        assertEquals(2.23f, timing.startTimeSec + timing.durationSec, 0.0001f)
    }
}
