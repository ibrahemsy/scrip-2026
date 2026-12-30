package com.example.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

class AudioNoiseReducerTest {

    @Test
    fun reductionKeepsArrayLengthAndFiniteSamples() {
        val input = FloatArray(4_410) { index ->
            (0.12 * sin(2.0 * PI * 440.0 * index / 44_100.0)).toFloat() +
                if (index % 3 == 0) 0.012f else -0.008f
        }
        val output = AudioNoiseReducer.reduceNoise(input, strength = 0.75f)
        assertEquals(input.size, output.size)
        assertTrue(output.all { it.isFinite() && it in -1f..1f })
    }

    @Test
    fun quietNoiseOnlyRecordingIsAttenuated() {
        val input = FloatArray(8_820) { index ->
            if (index % 2 == 0) 0.006f else -0.006f
        }
        val output = AudioNoiseReducer.reduceNoise(input, strength = 0.9f)
        val inputRms = rms(input)
        val outputRms = rms(output)
        assertTrue("Expected low-level stationary noise to be reduced.", outputRms < inputRms * 0.65f)
    }

    @Test
    fun spectralReductionSuppressesStationaryNoiseAndPreservesVoiceTone() {
        val sampleRate = 44_100
        val sampleCount = sampleRate * 2
        val input = FloatArray(sampleCount)
        var randomState = 0x12345678
        for (index in input.indices) {
            randomState = randomState * 1_664_525 + 1_013_904_223
            val noise = (((randomState ushr 8) and 0x00FFFFFF) / 8_388_607.5f - 1f) * 0.028f
            val time = index.toFloat() / sampleRate
            val voice = if (time >= 0.5f) {
                (0.15 * sin(2.0 * PI * 440.0 * index / sampleRate)).toFloat()
            } else 0f
            input[index] = voice + noise
        }

        val output = AudioNoiseReducer.reduceNoise(input, sampleRate, strength = 0.82f)
        val quietStart = (sampleRate * 0.12f).toInt()
        val quietEnd = (sampleRate * 0.42f).toInt()
        val voiceStart = (sampleRate * 0.8f).toInt()
        val voiceEnd = (sampleRate * 1.8f).toInt()

        val quietInputRms = rms(input.copyOfRange(quietStart, quietEnd))
        val quietOutputRms = rms(output.copyOfRange(quietStart, quietEnd))
        val voiceOutputRms = rms(output.copyOfRange(voiceStart, voiceEnd))

        assertTrue("Expected stationary noise to be attenuated.", quietOutputRms < quietInputRms * 0.65f)
        assertTrue("Expected the voice tone to remain audible.", voiceOutputRms > 0.065f)
        assertEquals(input.size, output.size)
    }

    @Test
    fun writeMonoWavCreatesValidPcmWaveFile() {
        val file = File.createTempFile("voice-clean-", ".wav")
        try {
            val samples = FloatArray(441) { index ->
                (0.3 * sin(2.0 * PI * 440.0 * index / 44_100.0)).toFloat()
            }
            AudioNoiseReducer.writeMonoWav(file, samples)
            val bytes = file.readBytes()
            assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(bytes, 8, 4, Charsets.US_ASCII))
            assertEquals("data", String(bytes, 36, 4, Charsets.US_ASCII))
            assertEquals(samples.size * 2 + 44, bytes.size)
        } finally {
            file.delete()
        }
    }

    private fun rms(values: FloatArray): Float {
        if (values.isEmpty()) return 0f
        return kotlin.math.sqrt(values.sumOf { (it * it).toDouble() }.toFloat() / values.size)
    }
}
