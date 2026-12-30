package com.example.export

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import com.example.audio.AudioPlaybackTiming
import com.example.model.StudioProject
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.tanh

private const val TAG = "StudioAudioMixer"
const val EXPORT_AUDIO_SAMPLE_RATE = 44_100
const val EXPORT_AUDIO_BITRATE = 128_000

/**
 * Pure Kotlin audio sample helpers for mixing WAV/PCM tracks, ducking background music,
 * extracting waveform peaks for the timeline, and preventing clipping.
 */
object PcmAudioProcessor {

    data class DecodedPcm(
        val samples: ShortArray,
        val sampleRateHz: Int,
        val channels: Int,
    )

    /**
     * Parses a standard RIFF/WAVE PCM16 file directly without relying on MediaCodec.
     * Returns null if the file is not uncompressed 16-bit PCM WAV.
     */
    fun parseWavPcm16(bytes: ByteArray): DecodedPcm? {
        if (bytes.size < 44) return null
        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val wave = String(bytes, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || wave != "WAVE") return null

        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var offset = 12
        var audioFormat = 0
        var channels = 1
        var sampleRate = 24_000
        var bitsPerSample = 16
        var dataOffset = -1
        var dataSize = 0

        while (offset + 8 <= bytes.size) {
            val chunkId = String(bytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = buf.getInt(offset + 4)
            if (chunkSize < 0 || offset + 8 + chunkSize > bytes.size) break
            when (chunkId) {
                "fmt " -> if (chunkSize >= 16) {
                    audioFormat = buf.getShort(offset + 8).toInt() and 0xFFFF
                    channels = buf.getShort(offset + 10).toInt() and 0xFFFF
                    sampleRate = buf.getInt(offset + 12)
                    bitsPerSample = buf.getShort(offset + 22).toInt() and 0xFFFF
                }
                "data" -> {
                    dataOffset = offset + 8
                    dataSize = chunkSize
                    break
                }
            }
            offset += 8 + chunkSize + (chunkSize and 1) // word align
        }

        if (audioFormat != 1 || bitsPerSample != 16 || dataOffset < 0 || channels !in 1..8 || sampleRate !in 8_000..96_000) {
            return null
        }

        val totalShorts = dataSize / 2
        val out = ShortArray(totalShorts)
        for (i in 0 until totalShorts) {
            out[i] = buf.getShort(dataOffset + i * 2)
        }
        return DecodedPcm(out, sampleRate, channels)
    }

    /**
     * Converts interleaved PCM16 (any channel count) to mono FloatArray normalized to [-1, 1]
     * and linearly resamples to [targetRateHz].
     */
    fun toMonoResampled(
        samples: ShortArray,
        sourceRateHz: Int,
        channels: Int,
        targetRateHz: Int = EXPORT_AUDIO_SAMPLE_RATE,
    ): FloatArray {
        val safeChannels = channels.coerceAtLeast(1)
        val frameCount = samples.size / safeChannels
        if (frameCount <= 0) return FloatArray(0)

        val mono = FloatArray(frameCount)
        for (f in 0 until frameCount) {
            var sum = 0f
            val base = f * safeChannels
            for (c in 0 until safeChannels) {
                sum += samples[base + c] / 32768f
            }
            mono[f] = sum / safeChannels
        }

        if (sourceRateHz == targetRateHz || sourceRateHz <= 0) return mono

        val outLength = ((frameCount.toLong() * targetRateHz) / sourceRateHz).toInt().coerceAtLeast(1)
        val resampled = FloatArray(outLength)
        val ratio = (frameCount - 1).toDouble() / (outLength - 1).coerceAtLeast(1)
        for (i in 0 until outLength) {
            val pos = i * ratio
            val idx0 = pos.toInt().coerceIn(0, frameCount - 1)
            val idx1 = (idx0 + 1).coerceAtMost(frameCount - 1)
            val frac = (pos - idx0).toFloat()
            resampled[i] = mono[idx0] * (1f - frac) + mono[idx1] * frac
        }
        return resampled
    }

    /**
     * Mixes voice/SFX clips and optional looping background music into a single mono PCM16 timeline.
     * Applies gentle fade-in/out to clip edges and soft-ducks music whenever voiceover is active.
     */
    fun mixTimeline(
        totalDurationSec: Float,
        clips: List<PositionedTrack>,
        musicSamples: FloatArray? = null,
        musicVolume: Float = 0.25f,
        sampleRateHz: Int = EXPORT_AUDIO_SAMPLE_RATE,
        musicDuckingEnabled: Boolean = true,
        musicDuckingLevel: Float = 0.45f,
        musicDuckingAttackMs: Int = 140,
        musicDuckingReleaseMs: Int = 420,
    ): ShortArray {
        val totalSamples = (totalDurationSec.coerceAtLeast(0.5f) * sampleRateHz).roundToInt()
        val voiceBus = FloatArray(totalSamples)
        val sidechainBus = FloatArray(totalSamples)
        val fadeSamples = (sampleRateHz * 0.02f).roundToInt().coerceAtLeast(1) // 20ms anti-pop fade

        for (clip in clips) {
            if (clip.samples.isEmpty() || clip.volume <= 0f) continue
            val startIdx = (clip.startTimeSec.coerceAtLeast(0f) * sampleRateHz).roundToInt()
            if (startIdx >= totalSamples) continue
            val maxLen = if (clip.maxDurationSec != null) {
                min(clip.samples.size, (clip.maxDurationSec * sampleRateHz).roundToInt())
            } else {
                clip.samples.size
            }
            val sourceStartIdx = (clip.sourceStartSec.coerceAtLeast(0f) * sampleRateHz)
                .roundToInt().coerceIn(0, clip.samples.size)
            val availableSourceSamples = clip.samples.size - sourceStartIdx
            val boundedMaxLen = min(maxLen, availableSourceSamples)
            val len = min(boundedMaxLen, totalSamples - startIdx)
            val activeFade = min(fadeSamples, len / 4)
            val clipDurationSec = len.toFloat() / sampleRateHz
            val fades = AudioPlaybackTiming.normalizeFades(clipDurationSec, clip.fadeInSec, clip.fadeOutSec)
            for (i in 0 until len) {
                val elapsedSec = i.toFloat() / sampleRateHz
                val fadeGain = AudioPlaybackTiming.fadeGainAt(elapsedSec, clipDurationSec, fades)
                val progress = if (len <= 1) 0f else i.toFloat() / (len - 1)
                val automationGain = AudioPlaybackTiming.automationGainAt(progress, clip.volumeAutomation)
                var gain = clip.volume * fadeGain * automationGain
                if (activeFade > 0) {
                    if (i < activeFade) gain *= i.toFloat() / activeFade
                    else if (i >= len - activeFade) gain *= (len - 1 - i).toFloat() / activeFade
                }
                val mixedSample = clip.samples[sourceStartIdx + i] * gain
                voiceBus[startIdx + i] += mixedSample
                if (clip.triggersDucking) sidechainBus[startIdx + i] += mixedSample
            }
        }

        val out = ShortArray(totalSamples)
        val musicFadeOut = (sampleRateHz * 0.8f).roundToInt().coerceAtLeast(1)
        val hasMusic = musicSamples != null && musicSamples.isNotEmpty() && musicVolume > 0.005f
        var musicDuckGain = 1f

        for (i in 0 until totalSamples) {
            var sample = voiceBus[i]
            if (hasMusic && musicSamples != null) {
                val m = musicSamples[i % musicSamples.size]
                musicDuckGain = if (musicDuckingEnabled) {
                    AudioPlaybackTiming.nextDuckingGain(
                        currentGain = musicDuckGain,
                        voiceActive = abs(sidechainBus[i]) > 0.02f,
                        duckingLevel = musicDuckingLevel,
                        deltaSec = 1f / sampleRateHz,
                        attackMs = musicDuckingAttackMs,
                        releaseMs = musicDuckingReleaseMs,
                    )
                } else 1f
                val endFade = if (i >= totalSamples - musicFadeOut) {
                    ((totalSamples - 1 - i).toFloat() / musicFadeOut).coerceIn(0f, 1f)
                } else {
                    1f
                }
                sample += m * musicVolume * musicDuckGain * endFade
            }
            // Soft limiting to prevent harsh digital clipping
            val limited = if (abs(sample) > 0.92f) tanh(sample.toDouble()).toFloat() else sample
            out[i] = (limited.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
        }
        return out
    }

    /**
     * Computes normalized [0..1] waveform peaks for rendering inside timeline audio clips.
     */
    fun computeWaveformPeaks(samples: ShortArray, bucketCount: Int = 36): List<Float> {
        if (samples.isEmpty() || bucketCount <= 0) return emptyList()
        val count = bucketCount.coerceAtMost(samples.size)
        val bucketSize = (samples.size.toFloat() / count).coerceAtLeast(1f)
        val peaks = FloatArray(count)
        var maxPeak = 0.01f
        for (b in 0 until count) {
            val start = (b * bucketSize).toInt().coerceIn(0, samples.lastIndex)
            val end = ((b + 1) * bucketSize).toInt().coerceIn(start + 1, samples.size)
            var localMax = 0f
            val step = ((end - start) / 32).coerceAtLeast(1)
            var i = start
            while (i < end) {
                val v = abs(samples[i] / 32768f)
                if (v > localMax) localMax = v
                i += step
            }
            peaks[b] = localMax
            if (localMax > maxPeak) maxPeak = localMax
        }
        return peaks.map { (it / maxPeak).coerceIn(0.08f, 1f) }
    }

    data class PositionedTrack(
        val startTimeSec: Float,
        val samples: FloatArray,
        val volume: Float,
        val maxDurationSec: Float? = null,
        val sourceStartSec: Float = 0f,
        val fadeInSec: Float = 0f,
        val fadeOutSec: Float = 0f,
        val volumeAutomation: List<Float> = emptyList(),
        val triggersDucking: Boolean = false,
    )
}

/**
 * Decodes real project audio clips (WAV, M4A, AAC, MP3, OGG) via pure WAV parser or
 * Android MediaExtractor+MediaCodec, mixes them onto a single timeline, and encodes to AAC-LC.
 */
object StudioAudioMixer {

    fun hasExportableAudio(project: StudioProject): Boolean {
        val hasClip = project.scenes.any { scene ->
            scene.audioClips.any { !it.isMuted && it.filePath.isNotBlank() && File(it.filePath).exists() }
        }
        val hasVideoSourceAudio = project.scenes.any { scene ->
            scene.videoClips.any {
                !it.isAudioMuted && it.audioVolume > 0.01f &&
                    it.filePath.isNotBlank() && File(it.filePath).exists()
            }
        }
        val hasMusic = project.musicPath.isNotBlank() && project.musicVolume > 0.01f && File(project.musicPath).exists()
        return hasClip || hasVideoSourceAudio || hasMusic
    }

    fun mixProjectAudioToPcm(project: StudioProject): ShortArray? {
        if (!hasExportableAudio(project)) return null
        val tracks = mutableListOf<PcmAudioProcessor.PositionedTrack>()
        var sceneOffsetSec = 0f

        for (scene in project.scenes) {
            val sceneDur = scene.durationSec.coerceIn(2f, 60f)
            for (clip in scene.audioClips) {
                if (clip.isMuted || clip.filePath.isBlank()) continue
                val file = File(clip.filePath)
                if (!file.exists()) continue
                val decoded = decodeFileToMonoFloat(file) ?: continue
                tracks.add(
                    PcmAudioProcessor.PositionedTrack(
                        startTimeSec = sceneOffsetSec + clip.startTimeSec.coerceAtLeast(0f),
                        samples = decoded,
                        volume = clip.volume.coerceIn(0f, 1f),
                        maxDurationSec = clip.durationSec.coerceAtLeast(0.5f),
                        sourceStartSec = clip.sourceStartSec.coerceAtLeast(0f),
                        fadeInSec = clip.fadeInSec.coerceAtLeast(0f),
                        fadeOutSec = clip.fadeOutSec.coerceAtLeast(0f),
                        volumeAutomation = AudioPlaybackTiming.normalizeVolumeAutomation(clip.volumeAutomation),
                        triggersDucking = clip.kind == com.example.model.AudioKind.VOICEOVER,
                    )
                )
            }
            // Decode the video's embedded soundtrack and position it on the same scene timeline.
            for (clip in scene.videoClips) {
                if (clip.isAudioMuted || clip.audioVolume <= 0.01f || clip.filePath.isBlank()) continue
                val file = File(clip.filePath)
                if (!file.isFile) continue
                val decoded = decodeFileToMonoFloat(file) ?: continue
                tracks.add(
                    PcmAudioProcessor.PositionedTrack(
                        startTimeSec = sceneOffsetSec + clip.startTimeSec.coerceAtLeast(0f),
                        samples = decoded,
                        volume = clip.audioVolume.coerceIn(0f, 1f),
                        maxDurationSec = clip.durationSec.coerceAtLeast(0.5f),
                        sourceStartSec = clip.sourceStartSec.coerceAtLeast(0f),
                        triggersDucking = false,
                    )
                )
            }
            sceneOffsetSec += sceneDur
        }

        val musicFloat = if (project.musicPath.isNotBlank() && project.musicVolume > 0.01f) {
            val mf = File(project.musicPath)
            if (mf.exists()) decodeFileToMonoFloat(mf) else null
        } else {
            null
        }

        if (tracks.isEmpty() && musicFloat == null) return null
        return PcmAudioProcessor.mixTimeline(
            totalDurationSec = sceneOffsetSec.coerceAtLeast(1f),
            clips = tracks,
            musicSamples = musicFloat,
            musicVolume = project.musicVolume.coerceIn(0f, 1f),
            sampleRateHz = EXPORT_AUDIO_SAMPLE_RATE,
            musicDuckingEnabled = project.musicDuckingEnabled,
            musicDuckingLevel = project.musicDuckingLevel.coerceIn(0f, 1f),
            musicDuckingAttackMs = project.musicDuckingAttackMs.coerceIn(20, 2000),
            musicDuckingReleaseMs = project.musicDuckingReleaseMs.coerceIn(20, 4000),
        )
    }

    /**
     * Reads normalized waveform peaks from a local audio file for timeline preview.
     * Supports WAV immediately without spinning up MediaCodec.
     */
    fun readWaveformPeaks(
        filePath: String,
        bucketCount: Int = 36,
        sourceStartSec: Float = 0f,
        durationSec: Float? = null,
    ): List<Float> {
        return try {
            val file = File(filePath)
            if (!file.exists() || file.length() > 15_000_000L) return emptyList()
            val wav = PcmAudioProcessor.parseWavPcm16(file.readBytes()) ?: return emptyList()
            val channels = wav.channels.coerceAtLeast(1)
            val totalFrames = wav.samples.size / channels
            val startFrame = (sourceStartSec.coerceAtLeast(0f) * wav.sampleRateHz)
                .roundToInt().coerceIn(0, totalFrames)
            val endFrame = durationSec?.let {
                (startFrame + (it.coerceAtLeast(0f) * wav.sampleRateHz).roundToInt())
                    .coerceIn(startFrame, totalFrames)
            } ?: totalFrames
            val startSample = startFrame * channels
            val endSample = endFrame * channels
            if (endSample <= startSample) return emptyList()
            PcmAudioProcessor.computeWaveformPeaks(wav.samples.copyOfRange(startSample, endSample), bucketCount)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun decodeFileToMonoFloat(file: File): FloatArray? {
        // Fast path for PCM16 WAV (Gemini HD Voice output)
        if (file.extension.equals("wav", ignoreCase = true) && file.length() < 40_000_000L) {
            try {
                val parsed = PcmAudioProcessor.parseWavPcm16(file.readBytes())
                if (parsed != null) {
                    return PcmAudioProcessor.toMonoResampled(
                        parsed.samples,
                        parsed.sampleRateHz,
                        parsed.channels,
                        EXPORT_AUDIO_SAMPLE_RATE,
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "Direct WAV parse failed for ${file.name}, falling back to MediaCodec", e)
            }
        }
        return decodeWithMediaCodec(file)
    }

    private fun decodeWithMediaCodec(file: File): FloatArray? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(file.absolutePath)
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    format = fmt
                    break
                }
            }
            if (audioTrack < 0 || format == null) return null
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val srcRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val srcChannels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 1

            extractor.selectTrack(audioTrack)
            val decoder = MediaCodec.createDecoderByType(mime)
            codec = decoder
            decoder.configure(format, null, null, 0)
            decoder.start()

            val info = MediaCodec.BufferInfo()
            val outChunks = ArrayList<ShortArray>()
            var totalShorts = 0
            var inputDone = false
            var outputDone = false
            val maxShorts = EXPORT_AUDIO_SAMPLE_RATE * srcChannels * 180 // cap at 3 min safety

            while (!outputDone && totalShorts < maxShorts) {
                if (!inputDone) {
                    val inIdx = decoder.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                decoder.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }
                val outIdx = decoder.dequeueOutputBuffer(info, 10_000L)
                if (outIdx >= 0) {
                    val outBuf = decoder.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        val chunk = ShortArray(shortBuf.remaining())
                        shortBuf.get(chunk)
                        outChunks.add(chunk)
                        totalShorts += chunk.size
                    }
                    decoder.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }

            if (totalShorts == 0) return null
            val merged = ShortArray(totalShorts)
            var pos = 0
            for (c in outChunks) {
                System.arraycopy(c, 0, merged, pos, c.size)
                pos += c.size
            }
            PcmAudioProcessor.toMonoResampled(merged, srcRate, srcChannels, EXPORT_AUDIO_SAMPLE_RATE)
        } catch (e: Exception) {
            Log.e(TAG, "MediaCodec decode failed for ${file.name}", e)
            null
        } finally {
            try { codec?.stop() } catch (_: Exception) {}
            try { codec?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
        }
    }

    /**
     * Remuxes a video-only MP4 file with mixed PCM16 audio encoded as AAC-LC into [outputMp4].
     * Returns true if audio muxing succeeded; false if skipped or failed (caller keeps original video).
     */
    fun muxVideoWithPcmAudio(
        videoOnlyMp4: File,
        pcmSamples: ShortArray,
        outputMp4: File,
        sampleRateHz: Int = EXPORT_AUDIO_SAMPLE_RATE,
    ): Boolean {
        val extractor = MediaExtractor()
        var audioEncoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        return try {
            extractor.setDataSource(videoOnlyMp4.absolutePath)
            var videoTrackIndex = -1
            var videoFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/")) {
                    videoTrackIndex = i
                    videoFormat = fmt
                    break
                }
            }
            if (videoTrackIndex < 0 || videoFormat == null) return false

            val audioFormat = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                sampleRateHz,
                1,
            ).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, EXPORT_AUDIO_BITRATE)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
            }

            val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            audioEncoder = enc
            enc.configure(audioFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            enc.start()

            val activeMuxer = MediaMuxer(outputMp4.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = activeMuxer
            val muxVideoTrack = activeMuxer.addTrack(videoFormat)
            var muxAudioTrack = -1

            // Wait for audio encoder output format so we can add both tracks before muxer.start()
            val aacInfo = MediaCodec.BufferInfo()
            val pcmByteLen = pcmSamples.size * 2
            val pcmBytes = ByteArray(pcmByteLen)
            ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(pcmSamples)

            val tempAacSamples = ArrayList<Pair<ByteArray, MediaCodec.BufferInfo>>()
            var byteOffset = 0
            var inputDone = false
            var outputDone = false
            var samplesEncoded = 0L

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = enc.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = enc.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            if (byteOffset >= pcmBytes.size) {
                                val ptsUs = (samplesEncoded * 1_000_000L) / sampleRateHz
                                enc.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val toCopy = min(inBuf.remaining(), pcmBytes.size - byteOffset)
                                inBuf.put(pcmBytes, byteOffset, toCopy)
                                val ptsUs = (samplesEncoded * 1_000_000L) / sampleRateHz
                                samplesEncoded += (toCopy / 2)
                                byteOffset += toCopy
                                enc.queueInputBuffer(inIdx, 0, toCopy, ptsUs, 0)
                            }
                        }
                    }
                }
                val outIdx = enc.dequeueOutputBuffer(aacInfo, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (muxAudioTrack < 0) {
                            muxAudioTrack = activeMuxer.addTrack(enc.outputFormat)
                            activeMuxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = enc.getOutputBuffer(outIdx)
                        if (outBuf != null && aacInfo.size > 0 && (aacInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            outBuf.position(aacInfo.offset)
                            outBuf.limit(aacInfo.offset + aacInfo.size)
                            if (muxerStarted) {
                                val copy = ByteArray(aacInfo.size)
                                outBuf.get(copy)
                                val meta = MediaCodec.BufferInfo().apply {
                                    set(0, copy.size, aacInfo.presentationTimeUs, aacInfo.flags)
                                }
                                tempAacSamples.add(copy to meta)
                            }
                        }
                        enc.releaseOutputBuffer(outIdx, false)
                        if ((aacInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            if (!muxerStarted || muxAudioTrack < 0) return false

            // Write video track samples first
            extractor.selectTrack(videoTrackIndex)
            val vBuf = ByteBuffer.allocate(2 * 1024 * 1024)
            val vInfo = MediaCodec.BufferInfo()
            while (true) {
                vBuf.clear()
                val size = extractor.readSampleData(vBuf, 0)
                if (size < 0) break
                vInfo.offset = 0
                vInfo.size = size
                vInfo.presentationTimeUs = extractor.sampleTime
                vInfo.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else 0
                activeMuxer.writeSampleData(muxVideoTrack, vBuf, vInfo)
                extractor.advance()
            }

            // Write encoded AAC audio samples
            for ((data, meta) in tempAacSamples) {
                activeMuxer.writeSampleData(muxAudioTrack, ByteBuffer.wrap(data), meta)
            }

            activeMuxer.stop()
            muxerStarted = false
            outputMp4.exists() && outputMp4.length() > videoOnlyMp4.length() / 2
        } catch (e: Exception) {
            Log.e(TAG, "Audio muxing failed, falling back to video-only MP4", e)
            outputMp4.delete()
            false
        } finally {
            try { audioEncoder?.stop() } catch (_: Exception) {}
            try { audioEncoder?.release() } catch (_: Exception) {}
            try { if (muxerStarted) muxer?.stop() } catch (_: Exception) {}
            try { muxer?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
        }
    }
}
