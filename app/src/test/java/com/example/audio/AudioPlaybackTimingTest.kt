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
}
