package com.example.audio

import android.content.Context
import android.util.Log
import com.example.model.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val TAG = "GeminiVoiceSynthesizer"
private const val TTS_MODEL = "gemini-3.1-flash-tts-preview"
private const val TTS_TIMEOUT_MS = 40_000L

enum class GeminiVoicePreset(val id: String, val labelAr: String, val toneAr: String) {
    KORE("Kore", "كوري", "صوت دافئ وواضح"),
    ZEPHYR("Zephyr", "زيفير", "هادئ ومثالي للشرح"),
    PUCK("Puck", "باك", "حيوي وسريع الإلقاء"),
    CHARON("Charon", "كارون", "عميق ووثائقي"),
    AOEDE("Aoede", "أويدي", "ناعم ومشرق");

    companion object {
        fun fromId(id: String): GeminiVoicePreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: KORE
    }
}

data class SynthesizedAudio(
    val filePath: String,
    val durationSec: Float,
    val sampleRateHz: Int,
    val voice: GeminiVoicePreset,
)

/**
 * Pure Kotlin helper for wrapping raw 16-bit mono PCM bytes from Gemini TTS into playable RIFF/WAVE.
 */
object WavEncoder {
    private val RATE_REGEX = Regex("rate=(\\d+)")

    fun parseSampleRate(mimeType: String?, defaultRate: Int = 24_000): Int {
        if (mimeType.isNullOrBlank()) return defaultRate
        val match = RATE_REGEX.find(mimeType)?.groupValues?.getOrNull(1)?.toIntOrNull()
        return if (match != null && match in 8_000..96_000) match else defaultRate
    }

    fun isAlreadyWav(bytes: ByteArray): Boolean {
        return bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
    }

    fun pcm16ToWav(pcmBytes: ByteArray, sampleRateHz: Int = 24_000, channels: Int = 1): ByteArray {
        if (isAlreadyWav(pcmBytes)) return pcmBytes
        val byteRate = sampleRateHz * channels * 2
        val blockAlign = channels * 2
        val dataSize = pcmBytes.size
        val out = ByteArray(44 + dataSize)
        val header = ByteBuffer.wrap(out, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + dataSize)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16) // PCM chunk size
        header.putShort(1) // AudioFormat = PCM
        header.putShort(channels.toShort())
        header.putInt(sampleRateHz)
        header.putInt(byteRate)
        header.putShort(blockAlign.toShort())
        header.putShort(16) // Bits per sample
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize)
        System.arraycopy(pcmBytes, 0, out, 44, dataSize)
        return out
    }

    fun estimatePcmDurationSec(pcmByteCount: Int, sampleRateHz: Int = 24_000, channels: Int = 1): Float {
        val bytesPerSec = (sampleRateHz * channels * 2).coerceAtLeast(1)
        return (pcmByteCount.toFloat() / bytesPerSec.toFloat()).coerceAtLeast(0.6f)
    }
}

/**
 * Generates crisp, studio-quality Arabic / English / Turkish speech using Firebase AI Logic
 * Gemini TTS (`gemini-3.1-flash-tts-preview`) without any client-side API key.
 */
class GeminiVoiceSynthesizer(private val context: Context) {

    @OptIn(PublicPreviewAPI::class)
    private fun buildModel(voice: GeminiVoicePreset) = Firebase.ai.generativeModel(
        modelName = TTS_MODEL,
        generationConfig = generationConfig {
            responseModalities = listOf(ResponseModality.AUDIO)
            speechConfig = SpeechConfig(voice = Voice(voice.id))
        },
    )

    suspend fun synthesizeToFile(
        text: String,
        voice: GeminiVoicePreset,
        language: AppLanguage,
    ): SynthesizedAudio {
        val cleanText = text.trim()
        if (cleanText.isBlank()) {
            throw IllegalArgumentException("لا يوجد نص تعليق صوتي لتحويله إلى صوت.")
        }

        val instruction = when (language) {
            AppLanguage.AR -> "اقرأ النص التالي بصوت تعليمي عربي واضح ونقي وهادئ وبدون أي مقدمات أو إضافات:\n$cleanText"
            AppLanguage.TR -> "Read the following Turkish text aloud clearly with warm educational pacing, no intro:\n$cleanText"
            AppLanguage.EN -> "Read the following text aloud clearly with warm educational pacing, no intro:\n$cleanText"
        }

        val response = try {
            withTimeout(TTS_TIMEOUT_MS) {
                buildModel(voice).generateContent(instruction)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini TTS failed for voice=${voice.id}", e)
            throw e
        }

        val audioPart = response.candidates
            .firstOrNull()
            ?.content
            ?.parts
            ?.filterIsInstance<InlineDataPart>()
            ?.firstOrNull { it.mimeType.startsWith("audio/", ignoreCase = true) }
            ?: throw IllegalStateException("لم يُرجِع نموذج جميني بيانات صوتية صالحة.")

        val rawBytes = audioPart.inlineData
        if (rawBytes.isEmpty()) {
            throw IllegalStateException("الملف الصوتي المُرجَع من جميني فارغ.")
        }

        val sampleRate = WavEncoder.parseSampleRate(audioPart.mimeType, defaultRate = 24_000)
        val wavBytes = WavEncoder.pcm16ToWav(rawBytes, sampleRateHz = sampleRate, channels = 1)
        val pcmCount = if (WavEncoder.isAlreadyWav(rawBytes)) (rawBytes.size - 44).coerceAtLeast(0) else rawBytes.size
        val durationSec = WavEncoder.estimatePcmDurationSec(pcmCount, sampleRateHz = sampleRate, channels = 1)

        val savedFile = withContext(Dispatchers.IO) {
            val audioDir = File(context.filesDir, "audio").apply { mkdirs() }
            val file = File(audioDir, "gemini_${voice.id.lowercase()}_${System.currentTimeMillis()}.wav")
            FileOutputStream(file).use { out -> out.write(wavBytes) }
            file
        }

        return SynthesizedAudio(
            filePath = savedFile.absolutePath,
            durationSec = durationSec,
            sampleRateHz = sampleRate,
            voice = voice,
        )
    }
}
