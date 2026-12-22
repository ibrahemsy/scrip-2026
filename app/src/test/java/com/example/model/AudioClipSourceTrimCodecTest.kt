package com.example.model

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AudioClipSourceTrimCodecTest {

    @Test
    fun encodeDecode_preservesTrimmedSourceRange() {
        val clip = AudioClip(
            label = "Voice segment",
            filePath = "/private/audio/voice.wav",
            startTimeSec = 2f,
            durationSec = 3f,
            sourceStartSec = 1.5f,
            sourceDurationSec = 8f,
            volume = 0.7f,
        )
        val project = StudioProject(
            title = "Trim round trip",
            scenes = listOf(
                StudioScene(
                    title = "Scene",
                    durationSec = 8f,
                    audioClips = listOf(clip),
                )
            ),
        )

        val restored = StudioJsonCodec.decodeProject(StudioJsonCodec.encodeProject(project))
        val restoredClip = restored.scenes.single().audioClips.single()

        assertEquals(1.5f, restoredClip.sourceStartSec, 0.0001f)
        assertEquals(8f, restoredClip.sourceDurationSec, 0.0001f)
        assertEquals(3f, restoredClip.durationSec, 0.0001f)
        assertEquals(2f, restoredClip.startTimeSec, 0.0001f)
    }

    @Test
    fun decodeLegacyProject_defaultsSourceRangeWithoutBreakingAudioClip() {
        val legacyJson = """
            {
              "title": "Legacy project",
              "scenes": [
                {
                  "title": "Legacy scene",
                  "durationSec": 8,
                  "audioClips": [
                    {
                      "label": "Old recording",
                      "filePath": "/private/audio/old.m4a",
                      "startTimeSec": 1.25,
                      "durationSec": 2.5
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val clip = StudioJsonCodec.decodeProject(legacyJson).scenes.single().audioClips.single()

        assertEquals(0f, clip.sourceStartSec, 0.0001f)
        assertEquals(2.5f, clip.sourceDurationSec, 0.0001f)
        assertEquals(2.5f, clip.durationSec, 0.0001f)
        assertEquals(1.25f, clip.startTimeSec, 0.0001f)
    }
}
