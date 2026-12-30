package com.example.export

import com.example.model.StudioProject
import com.example.model.StudioScene
import com.example.model.VideoClip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class StudioAudioMixerVideoClipTest {

    @Test
    fun videoSourceAudioIsMixedAtItsTrimmedTimelinePosition() {
        val source = createPcmWav(sampleRate = 44_100, durationSeconds = 2, sample = 12_000.toShort())
        try {
            val project = projectWithVideoClip(
                source = source,
                clip = VideoClip(
                    label = "اختبار صوت الفيديو",
                    filePath = source.absolutePath,
                    startTimeSec = 1f,
                    durationSec = 0.5f,
                    sourceStartSec = 0.75f,
                    sourceDurationSec = 2f,
                    audioVolume = 0.5f,
                ),
            )

            assertTrue(StudioAudioMixer.hasExportableAudio(project))
            val mixed = StudioAudioMixer.mixProjectAudioToPcm(project)
            assertNotNull(mixed)
            val pcm = requireNotNull(mixed)
            val sampleRate = EXPORT_AUDIO_SAMPLE_RATE

            assertEquals(0, pcm[(0.9f * sampleRate).toInt()].toInt())
            assertTrue(
                "Expected the video soundtrack to be mixed at the clip's timeline position.",
                kotlin.math.abs(pcm[(1.1f * sampleRate).toInt()].toInt()) > 1_000,
            )
            assertEquals(0, pcm[(1.7f * sampleRate).toInt()].toInt())
        } finally {
            source.delete()
        }
    }

    @Test
    fun mutedVideoClipDoesNotCreateAnExportAudioTrack() {
        val source = createPcmWav(sampleRate = 44_100, durationSeconds = 1, sample = 8_000.toShort())
        try {
            val project = projectWithVideoClip(
                source = source,
                clip = VideoClip(
                    label = "فيديو مكتوم",
                    filePath = source.absolutePath,
                    startTimeSec = 0f,
                    durationSec = 0.8f,
                    sourceDurationSec = 1f,
                    audioVolume = 1f,
                    isAudioMuted = true,
                ),
            )

            assertTrue(!StudioAudioMixer.hasExportableAudio(project))
            assertNull(StudioAudioMixer.mixProjectAudioToPcm(project))
        } finally {
            source.delete()
        }
    }

    @Test
    fun zeroVideoAudioVolumeIsTreatedAsMutedForExport() {
        val source = createPcmWav(sampleRate = 44_100, durationSeconds = 1, sample = 8_000.toShort())
        try {
            val project = projectWithVideoClip(
                source = source,
                clip = VideoClip(
                    label = "فيديو بلا صوت",
                    filePath = source.absolutePath,
                    startTimeSec = 0f,
                    durationSec = 0.8f,
                    sourceDurationSec = 1f,
                    audioVolume = 0f,
                ),
            )

            assertTrue(!StudioAudioMixer.hasExportableAudio(project))
            assertNull(StudioAudioMixer.mixProjectAudioToPcm(project))
        } finally {
            source.delete()
        }
    }

    private fun projectWithVideoClip(source: File, clip: VideoClip): StudioProject =
        StudioProject(
            title = "اختبار مزج صوت الفيديو",
            scenes = listOf(
                StudioScene(
                    title = "المشهد الأول",
                    durationSec = 3f,
                    videoClips = listOf(clip.copy(filePath = source.absolutePath)),
                ),
            ),
        )

    private fun createPcmWav(sampleRate: Int, durationSeconds: Int, sample: Short): File {
        val channels = 1
        val bitsPerSample = 16
        val sampleCount = sampleRate * durationSeconds
        val dataBytes = sampleCount * channels * (bitsPerSample / 8)
        val bytes = ByteBuffer.allocate(44 + dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        bytes.put("RIFF".toByteArray(Charsets.US_ASCII))
        bytes.putInt(36 + dataBytes)
        bytes.put("WAVE".toByteArray(Charsets.US_ASCII))
        bytes.put("fmt ".toByteArray(Charsets.US_ASCII))
        bytes.putInt(16)
        bytes.putShort(1.toShort())
        bytes.putShort(channels.toShort())
        bytes.putInt(sampleRate)
        bytes.putInt(sampleRate * channels * bitsPerSample / 8)
        bytes.putShort((channels * bitsPerSample / 8).toShort())
        bytes.putShort(bitsPerSample.toShort())
        bytes.put("data".toByteArray(Charsets.US_ASCII))
        bytes.putInt(dataBytes)
        repeat(sampleCount) { bytes.putShort(sample) }

        return File.createTempFile("video-source-audio-", ".wav").apply {
            writeBytes(bytes.array())
        }
    }
}
