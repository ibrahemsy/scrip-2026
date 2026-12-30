package com.example.export

import com.example.model.VideoClip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoTrackMathTest {

    @Test
    fun keepsOneActiveClipPerTrackAndOrdersLayersFromBottomToTop() {
        val clips = listOf(
            VideoClip(id = "bottom", label = "الخلفية", filePath = "/bottom.mp4", trackIndex = 0),
            VideoClip(id = "top", label = "التراكب", filePath = "/top.mp4", trackIndex = 2, opacity = 0.45f),
            VideoClip(id = "middle", label = "الوسط", filePath = "/middle.mp4", trackIndex = 1),
        )

        val active = VideoTrackMath.activeClipsAtTime(clips, 1f)

        assertEquals(listOf(0, 1, 2), active.map { it.trackIndex })
        assertEquals(listOf("bottom", "middle", "top"), active.map { it.id })
        assertEquals(0.45f, active.last().opacity, 0.0001f)
    }

    @Test
    fun lastAddedOverlappingClipWinsOnlyWithinItsOwnTrack() {
        val clips = listOf(
            VideoClip(id = "background", label = "الخلفية", filePath = "/a.mp4", trackIndex = 0),
            VideoClip(id = "old-overlay", label = "طبقة قديمة", filePath = "/b.mp4", trackIndex = 1),
            VideoClip(id = "new-overlay", label = "طبقة أحدث", filePath = "/c.mp4", trackIndex = 1),
        )

        val active = VideoTrackMath.activeClipsAtTime(clips, 0.5f)

        assertEquals(listOf("background", "new-overlay"), active.map { it.id })
    }

    @Test
    fun ignoresClipsOutsideTheirTimeRangeAndInvalidTrackIndices() {
        val clips = listOf(
            VideoClip(id = "not-started", label = "لاحق", filePath = "/a.mp4", startTimeSec = 2f, durationSec = 1f),
            VideoClip(id = "ended", label = "منتهٍ", filePath = "/b.mp4", startTimeSec = 0f, durationSec = 0.5f),
            VideoClip(id = "invalid", label = "غير صالح", filePath = "/c.mp4", trackIndex = 9),
        )

        assertTrue(VideoTrackMath.activeClipsAtTime(clips, 1f).isEmpty())
    }

    @Test
    fun legacyVideoClipsUseTheFirstTrackAndRemainOpaque() {
        val clip = VideoClip(label = "قديم", filePath = "/legacy.mp4")

        assertEquals(0, clip.trackIndex)
        assertEquals(1f, clip.opacity, 0.0001f)
        assertEquals(listOf(clip), VideoTrackMath.activeClipsAtTime(listOf(clip), 0.1f))
    }
}
