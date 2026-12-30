package com.example.export

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * Offline short-time spectral subtraction for approximately stationary background noise.
 *
 * The noise profile is estimated from the quietest 20% of frames. A soft spectral
 * floor and 50%-overlap square-root Hann synthesis reduce musical-noise artefacts.
 * This is an enhancement stage, not a substitute for speaker separation or an AI
 * speech-isolation model in highly non-stationary environments.
 */
internal object SpectralNoiseReducer {
    private const val FFT_SIZE = 1024
    private const val HOP_SIZE = FFT_SIZE / 2
    private const val QUIET_FRAME_FRACTION = 0.20f

    fun reduce(input: FloatArray, strength: Float, sampleRateHz: Int): FloatArray {
        if (input.size < FFT_SIZE || strength <= 0.001f || sampleRateHz <= 0) {
            return input.copyOf()
        }

        val amount = strength.coerceIn(0f, 1f)
        val frameCount = ((input.size + HOP_SIZE - 1) / HOP_SIZE) + 1
        val frameLevels = FloatArray(frameCount)
        val real = FloatArray(FFT_SIZE)
        val imaginary = FloatArray(FFT_SIZE)
        val window = FloatArray(FFT_SIZE) { index ->
            sqrt((0.5 - 0.5 * cos(2.0 * PI * index / FFT_SIZE)).toFloat())
        }
        val binCount = FFT_SIZE / 2 + 1

        fun frameStart(frame: Int) = frame * HOP_SIZE - FFT_SIZE / 2

        fun loadWindowedFrame(frame: Int) {
            real.fill(0f)
            imaginary.fill(0f)
            val start = frameStart(frame)
            for (index in 0 until FFT_SIZE) {
                val sourceIndex = start + index
                if (sourceIndex in input.indices) {
                    real[index] = input[sourceIndex].coerceIn(-1f, 1f) * window[index]
                }
            }
        }

        // Pass one: locate low-energy frames which are most likely to contain only room noise.
        for (frame in 0 until frameCount) {
            val start = frameStart(frame)
            var energy = 0.0
            var count = 0
            for (index in 0 until FFT_SIZE) {
                val sourceIndex = start + index
                if (sourceIndex in input.indices) {
                    val sample = input[sourceIndex].coerceIn(-1f, 1f)
                    energy += (sample * sample).toDouble()
                    count++
                }
            }
            frameLevels[frame] = sqrt((energy / count.coerceAtLeast(1)).toFloat())
        }
        val sortedLevels = frameLevels.clone().apply { sort() }
        val quietThreshold = sortedLevels[
            (sortedLevels.size * QUIET_FRAME_FRACTION).toInt().coerceIn(0, sortedLevels.lastIndex)
        ]

        // Pass two: average magnitude spectra from quieter frames to estimate the noise profile.
        val noiseProfile = FloatArray(binCount)
        var noiseFrameCount = 0
        for (frame in 0 until frameCount) {
            if (frameLevels[frame] > quietThreshold * 1.08f + 0.0001f) continue
            loadWindowedFrame(frame)
            fft(real, imaginary, inverse = false)
            for (bin in 0 until binCount) {
                noiseProfile[bin] += magnitude(real[bin], imaginary[bin])
            }
            noiseFrameCount++
        }
        if (noiseFrameCount == 0) return input.copyOf()
        val profileScale = 1f / noiseFrameCount
        for (bin in noiseProfile.indices) noiseProfile[bin] *= profileScale

        // Pass three: soft spectral subtraction and overlap-add synthesis.
        val output = FloatArray(input.size)
        val rawGains = FloatArray(binCount)
        val smoothGains = FloatArray(binCount)
        val minimumGain = 0.10f + (1f - amount) * 0.20f
        val subtraction = 0.95f + amount * 0.65f
        for (frame in 0 until frameCount) {
            loadWindowedFrame(frame)
            fft(real, imaginary, inverse = false)

            for (bin in 0 until binCount) {
                val currentMagnitude = magnitude(real[bin], imaginary[bin])
                val estimatedNoise = noiseProfile[bin] * subtraction
                val ratio = estimatedNoise / (currentMagnitude + 1.0e-5f)
                rawGains[bin] = (1f - amount * ratio).coerceIn(minimumGain, 1f)
            }

            // Smooth gains across adjacent frequency bins to avoid isolated tonal holes.
            for (bin in 0 until binCount) {
                val left = rawGains[(bin - 1).coerceAtLeast(0)]
                val center = rawGains[bin]
                val right = rawGains[(bin + 1).coerceAtMost(binCount - 1)]
                smoothGains[bin] = (left + 2f * center + right) * 0.25f
            }

            for (bin in 0 until binCount) {
                val gain = smoothGains[bin]
                real[bin] *= gain
                imaginary[bin] *= gain
                if (bin > 0 && bin < FFT_SIZE / 2) {
                    val mirrored = FFT_SIZE - bin
                    real[mirrored] *= gain
                    imaginary[mirrored] *= gain
                }
            }

            fft(real, imaginary, inverse = true)
            val start = frameStart(frame)
            for (index in 0 until FFT_SIZE) {
                val destination = start + index
                if (destination in output.indices) {
                    // Squared square-root-Hann windows sum to unity at 50% overlap.
                    output[destination] += real[index] * window[index]
                }
            }
        }
        return output
    }

    private fun magnitude(real: Float, imaginary: Float): Float =
        sqrt(real * real + imaginary * imaginary)

    /** In-place radix-2 Cooley-Tukey FFT. */
    private fun fft(real: FloatArray, imaginary: FloatArray, inverse: Boolean) {
        val size = real.size
        var j = 0
        for (i in 1 until size) {
            var bit = size shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val realTemp = real[i]
                real[i] = real[j]
                real[j] = realTemp
                val imagTemp = imaginary[i]
                imaginary[i] = imaginary[j]
                imaginary[j] = imagTemp
            }
        }

        var length = 2
        while (length <= size) {
            val angle = (2.0 * PI / length) * if (inverse) 1.0 else -1.0
            val stepReal = cos(angle).toFloat()
            val stepImaginary = kotlin.math.sin(angle).toFloat()
            val half = length / 2
            var start = 0
            while (start < size) {
                var twiddleReal = 1f
                var twiddleImaginary = 0f
                for (offset in 0 until half) {
                    val even = start + offset
                    val odd = even + half
                    val oddReal = real[odd] * twiddleReal - imaginary[odd] * twiddleImaginary
                    val oddImaginary = real[odd] * twiddleImaginary + imaginary[odd] * twiddleReal
                    val evenReal = real[even]
                    val evenImaginary = imaginary[even]
                    real[even] = evenReal + oddReal
                    imaginary[even] = evenImaginary + oddImaginary
                    real[odd] = evenReal - oddReal
                    imaginary[odd] = evenImaginary - oddImaginary

                    val nextTwiddleReal = twiddleReal * stepReal - twiddleImaginary * stepImaginary
                    twiddleImaginary = twiddleReal * stepImaginary + twiddleImaginary * stepReal
                    twiddleReal = nextTwiddleReal
                }
                start += length
            }
            length = length shl 1
        }

        if (inverse) {
            val scale = 1f / size
            for (index in 0 until size) {
                real[index] *= scale
                imaginary[index] *= scale
            }
        }
    }
}
