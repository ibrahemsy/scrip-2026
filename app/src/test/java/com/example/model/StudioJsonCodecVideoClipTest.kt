package com.example.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StudioJsonCodecVideoClipTest {

    @Test
    fun videoClipRoundTripsWithItsTimelineAndSourceTrim() {
        val originalClip = VideoClip(
            id = "video-clip-1",
            label = "شرح التجربة",
            filePath = "/local/media/experiment.mp4",
            startTimeSec = 1.25f,
            durationSec = 4.5f,
            sourceStartSec = 2.0f,
            sourceDurationSec = 12.0f,
            audioVolume = 0.35f,
            isAudioMuted = true,
        )
        val project = StudioProject(
            title = "مشروع اختبار",
            scenes = listOf(
                StudioScene(
                    title = "المشهد الأول",
                    durationSec = 8f,
                    videoClips = listOf(originalClip),
                ),
            ),
        )

        val restored = StudioJsonCodec.decodeProject(StudioJsonCodec.encodeProject(project))
        val restoredClip = restored.scenes.single().videoClips.single()

        assertEquals(originalClip.id, restoredClip.id)
        assertEquals(originalClip.label, restoredClip.label)
        assertEquals(originalClip.filePath, restoredClip.filePath)
        assertEquals(originalClip.startTimeSec, restoredClip.startTimeSec, 0.0001f)
        assertEquals(originalClip.durationSec, restoredClip.durationSec, 0.0001f)
        assertEquals(originalClip.sourceStartSec, restoredClip.sourceStartSec, 0.0001f)
        assertEquals(originalClip.sourceDurationSec, restoredClip.sourceDurationSec, 0.0001f)
        assertEquals(originalClip.audioVolume, restoredClip.audioVolume, 0.0001f)
        assertEquals(originalClip.isAudioMuted, restoredClip.isAudioMuted)
    }

    @Test
    fun legacyProjectsWithoutVideoClipsRemainReadable() {
        val legacyProject = """
            {
              "title": "مشروع قديم",
              "scenes": [
                {
                  "title": "مشهد قديم",
                  "durationSec": 8,
                  "elements": [],
                  "audioClips": []
                }
              ]
            }
        """.trimIndent()

        val restored = StudioJsonCodec.decodeProject(legacyProject)

        assertEquals("مشروع قديم", restored.title)
        assertTrue(restored.scenes.single().videoClips.isEmpty())
    }
}
