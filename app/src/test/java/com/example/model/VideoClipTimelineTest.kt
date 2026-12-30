package com.example.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoClipTimelineTest {

    @Test
    fun activeClipsAreOrderedFromBackToFrontByTrack() {
        val backLane = VideoClip(
            id = "back",
            label = "خلفية",
            filePath = "/back.mp4",
            startTimeSec = 0f,
            durationSec = 8f,
            trackIndex = 0,
        )
        val upperLane = VideoClip(
            id = "upper",
            label = "نافذة",
            filePath = "/upper.mp4",
            startTimeSec = 1f,
            durationSec = 4f,
            trackIndex = 2,
        )
        val middleLane = VideoClip(
            id = "middle",
            label = "طبقة وسطى",
            filePath = "/middle.mp4",
            startTimeSec = 0f,
            durationSec = 8f,
            trackIndex = 1,
        )

        val active = VideoClipTimeline.activeAt(
            clips = listOf(upperLane, backLane, middleLane),
            timeSec = 2f,
        )

        assertEquals(listOf("back", "middle", "upper"), active.map { it.id })
    }

    @Test
    fun clipsAtSameTrackKeepTheirInsertionOrder() {
        val first = VideoClip(
            id = "first",
            label = "الأول",
            filePath = "/first.mp4",
            trackIndex = 1,
        )
        val second = VideoClip(
            id = "second",
            label = "الثاني",
            filePath = "/second.mp4",
            trackIndex = 1,
        )

        val active = VideoClipTimeline.activeAt(listOf(first, second), 0.1f)

        assertEquals(listOf("first", "second"), active.map { it.id })
    }

    @Test
    fun inactiveAndNonFiniteTimeClipsAreExcluded() {
        val clip = VideoClip(
            id = "clip",
            label = "مقطع",
            filePath = "/clip.mp4",
            startTimeSec = 2f,
            durationSec = 3f,
        )

        assertTrue(VideoClipTimeline.activeAt(listOf(clip), 1.99f).isEmpty())
        assertEquals(listOf(clip), VideoClipTimeline.activeAt(listOf(clip), 2f))
        assertTrue(VideoClipTimeline.activeAt(listOf(clip), 5f).isEmpty())
        assertTrue(VideoClipTimeline.activeAt(listOf(clip), Float.NaN).isEmpty())
    }
}
