package com.example.export

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Offline voice cleanup for imported and recorded audio.
 *
 * Combines offline spectral subtraction, a rumble-rejecting high-pass filter and an
 * adaptive, smoothed noise gate. It reduces steady room hiss, fan/air-conditioner
 * noise and low-frequency handling rumble while retaining transient speech activity.
 * It is intentionally non-destructive: callers write the result to a new WAV file.
 */
object AudioNoiseReducer {
    const val DEFAULT_SAMPLE_RATE = 44_100

    fun reduceNoise(
        input: FloatArray,
        sampleRateHz: Int = DEFAULT_SAMPLE_RATE,
        strength: Float = 0.72f,
    ): FloatArray {
        if (input.isEmpty() || sampleRateHz <= 0) return input.copyOf()
        val amount = strength.coerceIn(0f, 1f)
        if (amount <= 0.001f) return input.copyOf()

        // Spectral stage runs first; the existing high-pass and gate then remove rumble
        // and residual low-level ambience. The returned array is our writable output.
        val processedSamples = SpectralNoiseReducer.reduce(input, amount, sampleRateHz)

        val frameSize = (sampleRateHz * 0.02f).toInt().coerceAtLeast(1)
        val frameCount = (input.size + frameSize - 1) / frameSize
        val levels = FloatArray(frameCount)
        for (frame in 0 until frameCount) {
            val start = frame * frameSize
            val end = min(input.size, start + frameSize)
            var energy = 0.0
            for (i in start until end) {
                val sample = processedSamples[i].coerceIn(-1f, 1f)
                energy += (sample * sample).toDouble()
            }
            levels[frame] = sqrt((energy / (end - start).coerceAtLeast(1)).toFloat())
        }

        // The lower activity percentile estimates the stationary room-noise floor. A
        // conservative cap prevents an all-speech recording from being treated as noise.
        val orderedLevels = levels.clone()
        orderedLevels.sort()
        val noiseFloor = orderedLevels[(orderedLevels.size * 0.18f).toInt()
            .coerceIn(0, orderedLevels.lastIndex)].coerceIn(0.0005f, 0.10f)
        val threshold = (noiseFloor * (1.45f + 1.3f * amount) + 0.0008f)
            .coerceIn(0.002f, 0.22f)
        val floorGain = 1f - 0.82f * amount

        val targetGains = FloatArray(frameCount) { index ->
            val level = levels[index]
            when {
                level <= threshold * 0.72f -> floorGain
                level >= threshold * 2.8f -> 1f
                else -> {
                    val t = ((level - threshold * 0.72f) / (threshold * 2.08f)).coerceIn(0f, 1f)
                    val smooth = t * t * (3f - 2f * t)
                    floorGain + (1f - floorGain) * smooth
                }
            }
        }

        // Hysteresis-like smoothing avoids chatter at the gate threshold.
        val attack = kotlin.math.exp(-1f / (sampleRateHz * 0.012f)).toFloat()
        val release = kotlin.math.exp(-1f / (sampleRateHz * 0.095f)).toFloat()
        val highPassCutoff = 78f
        val rc = 1f / (2f * Math.PI.toFloat() * highPassCutoff)
        val dt = 1f / sampleRateHz
        val hpAlpha = (rc / (rc + dt)).coerceIn(0f, 0.9999f)

        val output = processedSamples
        var gain = 1f
        var previousInput = 0f
        var previousHighPass = 0f
        for (i in input.indices) {
            val target = targetGains[(i / frameSize).coerceIn(0, frameCount - 1)]
            val coefficient = if (target < gain) attack else release
            gain = coefficient * gain + (1f - coefficient) * target

            val raw = processedSamples[i].coerceIn(-1f, 1f)
            val highPassed = hpAlpha * (previousHighPass + raw - previousInput)
            previousInput = raw
            previousHighPass = highPassed
            output[i] = (highPassed * gain).coerceIn(-1f, 1f)
        }
        return output
    }

    /** Writes mono PCM16 WAV at [sampleRateHz], suitable for Android MediaExtractor and editors. */
    fun writeMonoWav(file: File, samples: FloatArray, sampleRateHz: Int = DEFAULT_SAMPLE_RATE) {
        require(sampleRateHz in 8_000..96_000) { "Unsupported WAV sample rate." }
        val safeSamples = samples
        require(safeSamples.isNotEmpty()) { "Cannot write an empty audio file." }
        val dataBytes = safeSamples.size * 2
        val buffer = ByteBuffer.allocate(44 + dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(36 + dataBytes)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16)
        buffer.putShort(1)
        buffer.putShort(1)
        buffer.putInt(sampleRateHz)
        buffer.putInt(sampleRateHz * 2)
        buffer.putShort(2)
        buffer.putShort(16)
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(dataBytes)
        for (sample in safeSamples) {
            val value = (sample.coerceIn(-1f, 1f) * 32767f).toInt()
            buffer.putShort(value.coerceIn(-32767, 32767).toShort())
        }
        file.parentFile?.mkdirs()
        file.writeBytes(buffer.array())
    }

    fun peak(samples: FloatArray): Float = samples.maxOfOrNull { abs(it) } ?: 0f
}
