package com.example

import com.example.audio.GeminiVoicePreset
import com.example.audio.WavEncoder
import com.example.model.AspectRatioPreset
import com.example.model.ElementType
import com.example.model.SketchAccent
import com.example.model.StudioLayoutReflow
import com.example.model.StudioProject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class GeminiVoiceAndLayoutTest {

    @Test
    fun wavEncoder_parsesSampleRateAndFallsBackSafely() {
        assertEquals(24_000, WavEncoder.parseSampleRate("audio/L16;codec=pcm;rate=24000"))
        assertEquals(16_000, WavEncoder.parseSampleRate("audio/pcm;rate=16000"))
        assertEquals(24_000, WavEncoder.parseSampleRate("audio/pcm", defaultRate = 24_000))
        assertEquals(24_000, WavEncoder.parseSampleRate("audio/pcm;rate=123", defaultRate = 24_000))
    }

    @Test
    fun wavEncoder_wrapsRawPcmWithValidRiffHeader() {
        val pcm = ByteArray(4800) { (it % 127).toByte() }
        assertFalse(WavEncoder.isAlreadyWav(pcm))

        val wav = WavEncoder.pcm16ToWav(pcm, sampleRateHz = 24_000, channels = 1)
        assertTrue(WavEncoder.isAlreadyWav(wav))
        assertEquals(44 + pcm.size, wav.size)

        val header = ByteBuffer.wrap(wav, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
        assertEquals("fmt ", String(wav, 12, 4, Charsets.US_ASCII))
        assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))
        assertEquals(36 + pcm.size, header.getInt(4))
        assertEquals(16, header.getInt(16))
        assertEquals(1.toShort(), header.getShort(20)) // PCM format
        assertEquals(1.toShort(), header.getShort(22)) // mono
        assertEquals(24_000, header.getInt(24)) // sample rate
        assertEquals(48_000, header.getInt(28)) // byte rate = 24000 * 1 * 2
        assertEquals(16.toShort(), header.getShort(34)) // bits per sample
        assertEquals(pcm.size, header.getInt(40)) // data chunk size

        // Wrapping an already-WAV byte array is a no-op
        val doubleWrapped = WavEncoder.pcm16ToWav(wav, sampleRateHz = 24_000, channels = 1)
        assertEquals(wav.size, doubleWrapped.size)
    }

    @Test
    fun wavEncoder_estimatesPcmDurationAccurately() {
        // 24000 Hz * 2 bytes/sample * 1 channel = 48000 bytes/sec
        assertEquals(2.5f, WavEncoder.estimatePcmDurationSec(120_000, 24_000, 1), 0.01f)
        // Minimum clamp of 0.6s for very short buffers
        assertEquals(0.6f, WavEncoder.estimatePcmDurationSec(100, 24_000, 1), 0.01f)
    }

    @Test
    fun geminiVoicePreset_resolvesIdsCaseInsensitively() {
        assertEquals(GeminiVoicePreset.ZEPHYR, GeminiVoicePreset.fromId("zephyr"))
        assertEquals(GeminiVoicePreset.CHARON, GeminiVoicePreset.fromId("CHARON"))
        assertEquals(GeminiVoicePreset.KORE, GeminiVoicePreset.fromId("unknown_voice"))
    }

    @Test
    fun buildEducationalScene_supportsPortraitVerticalStack() {
        val scene = StudioProject.buildEducationalScene(
            title = "قانون أوم",
            explanation = "العلاقة بين الجهد والتيار والمقاومة",
            narration = "قانون أوم يشرح العلاقة بين الجهد والتيار والمقاومة.",
            sketchId = "circuit",
            keyPoints = listOf("V = I × R", "زيادة المقاومة تقلل التيار"),
            accent = SketchAccent.NAVY,
            durationSec = 8f,
            zoomEffect = true,
            aspectRatio = AspectRatioPreset.PORTRAIT_9_16,
        )

        val visual = scene.elements.first { it.type != ElementType.TEXT }
        val texts = scene.elements.filter { it.type == ElementType.TEXT }.sortedBy { it.zIndex }

        // In 9:16 portrait, visual sits centered on top and texts stack underneath
        assertEquals(0.50f, visual.x, 0.01f)
        assertTrue("Visual should sit in upper half in portrait", visual.y < 0.40f)
        texts.forEach { text ->
            assertEquals(0.50f, text.x, 0.01f)
            assertTrue("Text width should expand cleanly in portrait", text.widthNorm >= 0.80f)
            assertTrue("Text should sit below visual in portrait", text.y > visual.y)
        }
    }

    @Test
    fun layoutReflow_switchesBetweenLandscapeAndPortraitCleanly() {
        val landscapeScene = StudioProject.buildEducationalScene(
            title = "دورة الماء",
            explanation = "التبخر ثم التكاثف ثم الهطول",
            narration = "دورة الماء في الطبيعة.",
            sketchId = "water",
            keyPoints = listOf("تبخر", "تكاثف", "هطول"),
            accent = SketchAccent.TEAL,
            durationSec = 7f,
            zoomEffect = false,
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
        )

        val portraitScene = StudioLayoutReflow.reflowSceneForAspect(landscapeScene, AspectRatioPreset.PORTRAIT_9_16)
        val pVisual = portraitScene.elements.first { it.type != ElementType.TEXT }
        val pTitle = portraitScene.elements.first { it.type == ElementType.TEXT }
        assertEquals(0.50f, pVisual.x, 0.01f)
        assertEquals(0.50f, pTitle.x, 0.01f)
        assertTrue(pTitle.y > pVisual.y)

        val backToLandscape = StudioLayoutReflow.reflowSceneForAspect(portraitScene, AspectRatioPreset.LANDSCAPE_16_9)
        val lVisual = backToLandscape.elements.first { it.type != ElementType.TEXT }
        val lTitle = backToLandscape.elements.first { it.type == ElementType.TEXT }
        assertTrue("Visual should sit on left side in landscape", lVisual.x < 0.40f)
        assertTrue("Title should sit on right side in landscape", lTitle.x > 0.55f)
    }
}
