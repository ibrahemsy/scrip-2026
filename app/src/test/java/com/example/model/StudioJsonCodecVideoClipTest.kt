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
            trackIndex = 2,
            centerX = 0.72f,
            centerY = 0.28f,
            widthNorm = 0.42f,
            heightNorm = 0.38f,
            opacity = 0.64f,
            fadeInSec = 1.1f,
            fadeOutSec = 1.4f,
            rotationDeg = -37.5f,
            fitMode = VideoLayerFitMode.CONTAIN,
            cropFocusX = 0.2f,
            cropFocusY = 0.8f,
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
        assertEquals(originalClip.trackIndex, restoredClip.trackIndex)
        assertEquals(originalClip.centerX, restoredClip.centerX, 0.0001f)
        assertEquals(originalClip.centerY, restoredClip.centerY, 0.0001f)
        assertEquals(originalClip.widthNorm, restoredClip.widthNorm, 0.0001f)
        assertEquals(originalClip.heightNorm, restoredClip.heightNorm, 0.0001f)
        assertEquals(originalClip.opacity, restoredClip.opacity, 0.0001f)
        assertEquals(originalClip.fadeInSec, restoredClip.fadeInSec, 0.0001f)
        assertEquals(originalClip.fadeOutSec, restoredClip.fadeOutSec, 0.0001f)
        assertEquals(originalClip.rotationDeg, restoredClip.rotationDeg, 0.0001f)
        assertEquals(originalClip.fitMode, restoredClip.fitMode)
        assertEquals(originalClip.cropFocusX, restoredClip.cropFocusX, 0.0001f)
        assertEquals(originalClip.cropFocusY, restoredClip.cropFocusY, 0.0001f)
    }

    @Test
    fun legacyVideoClipsDefaultToFullFrameTrackZero() {
        val legacyProject = """
            {
              "title": "مشروع فيديو قديم",
              "scenes": [
                {
                  "title": "مشهد الفيديو",
                  "durationSec": 8,
                  "elements": [],
                  "audioClips": [],
                  "videoClips": [
                    {
                      "id": "legacy-video",
                      "label": "خلفية",
                      "filePath": "/local/legacy.mp4",
                      "startTimeSec": 0,
                      "durationSec": 5,
                      "sourceStartSec": 0,
                      "sourceDurationSec": 5
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val restored = StudioJsonCodec.decodeProject(legacyProject)
        val clip = restored.scenes.single().videoClips.single()

        assertEquals(0, clip.trackIndex)
        assertEquals(0.5f, clip.centerX, 0.0001f)
        assertEquals(0.5f, clip.centerY, 0.0001f)
        assertEquals(1f, clip.widthNorm, 0.0001f)
        assertEquals(1f, clip.heightNorm, 0.0001f)
        assertEquals(1f, clip.opacity, 0.0001f)
        assertEquals(0f, clip.fadeInSec, 0.0001f)
        assertEquals(0f, clip.fadeOutSec, 0.0001f)
        assertEquals(0f, clip.rotationDeg, 0.0001f)
        assertEquals(VideoLayerFitMode.COVER, clip.fitMode)
        assertEquals(0.5f, clip.cropFocusX, 0.0001f)
        assertEquals(0.5f, clip.cropFocusY, 0.0001f)
    }

    @Test
    fun rotationIsClampedToSupportedHalfTurn() {
        val projectJson = """
            {
              "title": "اختبار تدوير",
              "scenes": [
                {
                  "title": "المشهد",
                  "durationSec": 8,
                  "elements": [],
                  "audioClips": [],
                  "videoClips": [
                    {
                      "id": "rotated",
                      "label": "طبقة",
                      "filePath": "/local/rotated.mp4",
                      "durationSec": 5,
                      "sourceDurationSec": 5,
                      "rotationDeg": 245
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val clip = StudioJsonCodec.decodeProject(projectJson).scenes.single().videoClips.single()
        assertEquals(180f, clip.rotationDeg, 0.0001f)
    }

    @Test
    fun unknownVideoFitModeFallsBackToCover() {
        val projectJson = """
            {
              "title": "اختبار طريقة العرض",
              "scenes": [
                {
                  "title": "المشهد",
                  "durationSec": 8,
                  "elements": [],
                  "audioClips": [],
                  "videoClips": [
                    {
                      "id": "fit-mode",
                      "label": "طبقة",
                      "filePath": "/local/fit.mp4",
                      "durationSec": 5,
                      "sourceDurationSec": 5,
                      "fitMode": "future-mode"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val clip = StudioJsonCodec.decodeProject(projectJson).scenes.single().videoClips.single()
        assertEquals(VideoLayerFitMode.COVER, clip.fitMode)
    }

    @Test
    fun cropFocusValuesAreClampedToNormalizedBounds() {
        val projectJson = """
            {
              "title": "اختبار تركيز القص",
              "scenes": [
                {
                  "title": "المشهد",
                  "durationSec": 8,
                  "elements": [],
                  "audioClips": [],
                  "videoClips": [
                    {
                      "id": "crop-focus",
                      "label": "طبقة",
                      "filePath": "/local/crop.mp4",
                      "durationSec": 5,
                      "sourceDurationSec": 5,
                      "cropFocusX": 1.6,
                      "cropFocusY": -0.4
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val clip = StudioJsonCodec.decodeProject(projectJson).scenes.single().videoClips.single()
        assertEquals(1f, clip.cropFocusX, 0.0001f)
        assertEquals(0f, clip.cropFocusY, 0.0001f)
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
