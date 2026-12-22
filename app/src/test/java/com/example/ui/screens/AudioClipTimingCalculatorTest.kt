package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioClipTimingCalculatorTest {

    @Test
    fun move_preservesDurationAndSnapsStart() {
        val start = AudioClipTimingCalculator.move(1.1f, 2f, 0.63f, 8f, 0.5f)
        assertEquals(1.5f, start, 0.0001f)
    }

    @Test
    fun move_clampsBeforeSceneEnd() {
        val start = AudioClipTimingCalculator.move(1f, 2f, 20f, 6f)
        assertEquals(4f, start, 0.0001f)
    }

    @Test
    fun move_clampsToZero() {
        val start = AudioClipTimingCalculator.move(1f, 2f, -20f, 6f)
        assertEquals(0f, start, 0.0001f)
    }

    @Test
    fun resizeEnd_preservesStartAndClampsToSceneBoundary() {
        val duration = AudioClipTimingCalculator.resizeEnd(4f, 1f, 10f, 6f)
        assertEquals(2f, duration, 0.0001f)
    }

    @Test
    fun resizeEnd_enforcesMinimumDuration() {
        val duration = AudioClipTimingCalculator.resizeEnd(1f, 2f, -10f, 6f)
        assertEquals(AudioClipTimingCalculator.MIN_DURATION_SEC, duration, 0.0001f)
    }

    @Test
    fun resizeEnd_supportsFreePrecisionWhenGridIsDisabled() {
        val duration = AudioClipTimingCalculator.resizeEnd(1f, 1f, 0.23f, 6f)
        assertEquals(2.23f, duration, 0.0001f)
    }
}
