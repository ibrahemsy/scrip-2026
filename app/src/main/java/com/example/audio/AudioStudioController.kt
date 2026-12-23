package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.model.AppLanguage
import java.io.File
import java.util.Locale

private const val TAG = "AudioStudioController"

/**
 * Handles real microphone AAC recording, local audio clip playback (voiceover & music),
 * and multi-language TextToSpeech (Arabic, English, Turkish).
 */
class AudioStudioController(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var activeRecordingPath: String? = null
    private var recordingStartMs: Long = 0L

    private var voicePlayer: MediaPlayer? = null
    private val scheduledVoicePlayers = mutableMapOf<String, MediaPlayer>()
    private var musicPlayer: MediaPlayer? = null

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var currentLanguage: AppLanguage = AppLanguage.AR
    private var pendingTts: String? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                applyTtsLanguage(currentLanguage)
                ttsReady = true
                pendingTts?.let {
                    pendingTts = null
                    speak(it, currentLanguage)
                }
            } else {
                Log.w(TAG, "TTS init status=$status")
            }
        }
    }

    private fun applyTtsLanguage(language: AppLanguage) {
        val engine = tts ?: return
        val candidates = when (language) {
            AppLanguage.AR -> listOf(
                Locale.forLanguageTag("ar-SA"),
                Locale.forLanguageTag("ar-EG"),
                Locale.forLanguageTag("ar"),
            )
            AppLanguage.TR -> listOf(
                Locale.forLanguageTag("tr-TR"),
                Locale.forLanguageTag("tr"),
            )
            AppLanguage.EN -> listOf(
                Locale.US,
                Locale.UK,
                Locale.ENGLISH,
            )
        }
        for (loc in candidates) {
            val res = engine.setLanguage(loc)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                break
            }
        }
        engine.setSpeechRate(0.95f)
    }

    fun speak(text: String, language: AppLanguage) {
        if (text.isBlank()) return
        if (language != currentLanguage) {
            currentLanguage = language
            if (ttsReady) applyTtsLanguage(language)
        }
        if (!ttsReady) {
            pendingTts = text
            return
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "avs_${System.nanoTime()}")
    }

    fun startRecording(): String {
        stopRecording()
        val audioDir = File(context.filesDir, "audio").apply { mkdirs() }
        val file = File(audioDir, "voice_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.setAudioSource(MediaRecorder.AudioSource.MIC)
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mr.setAudioEncodingBitRate(128_000)
        mr.setAudioSamplingRate(44_100)
        mr.setOutputFile(file.absolutePath)
        mr.prepare()
        mr.start()

        recorder = mr
        activeRecordingPath = file.absolutePath
        recordingStartMs = System.currentTimeMillis()
        return file.absolutePath
    }

    /** Returns Pair(filePath, durationSec) or null if no active recording. */
    fun stopRecording(): Pair<String, Float>? {
        val mr = recorder ?: return null
        val path = activeRecordingPath
        val durSec = ((System.currentTimeMillis() - recordingStartMs) / 1000f).coerceAtLeast(0.6f)
        return try {
            mr.stop()
            mr.release()
            recorder = null
            activeRecordingPath = null
            if (path != null && File(path).exists()) path to durSec else null
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping recorder", e)
            try { mr.release() } catch (_: Exception) {}
            recorder = null
            activeRecordingPath = null
            null
        }
    }

    fun playVoiceFile(path: String, volume: Float = 1f, sourceStartSec: Float = 0f) {
        stopVoiceFile()
        if (path.isBlank() || !File(path).exists()) return
        try {
            voicePlayer = MediaPlayer().apply {
                setDataSource(path)
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                prepare()
                val startMs = (sourceStartSec.coerceAtLeast(0f) * 1000f).toInt()
                if (startMs > 0) seekTo(startMs)
                start()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed playing voice clip $path", e)
        }
    }

    /**
     * Plays one timeline clip without stopping other scheduled clips.
     * [sourceStartSec] is measured inside the original media file.
     */
    fun playScheduledVoiceClip(
        clipId: String,
        path: String,
        volume: Float,
        sourceStartSec: Float = 0f,
        playbackSpeed: Float = 1f,
    ) {
        stopScheduledVoiceClip(clipId)
        if (clipId.isBlank() || path.isBlank() || !File(path).exists()) return
        var player: MediaPlayer? = null
        try {
            player = MediaPlayer().apply {
                setDataSource(path)
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                setOnCompletionListener { completed ->
                    if (scheduledVoicePlayers[clipId] === completed) {
                        scheduledVoicePlayers.remove(clipId)
                    }
                    try { completed.release() } catch (_: Exception) {}
                }
                prepare()
                val startMs = (sourceStartSec.coerceAtLeast(0f) * 1000f).toInt()
                if (startMs > 0) seekTo(startMs)
                applyPlaybackSpeed(this, playbackSpeed)
            }
            scheduledVoicePlayers[clipId] = player
            player.start()
        } catch (e: Exception) {
            scheduledVoicePlayers.remove(clipId)
            try { player?.release() } catch (_: Exception) {}
            Log.e(TAG, "Failed playing scheduled voice clip $clipId", e)
        }
    }

    /** Update one scheduled player without restarting its media source. */
    fun setScheduledVoiceClipVolume(clipId: String, volume: Float) {
        val safeVolume = volume.coerceIn(0f, 1f)
        scheduledVoicePlayers[clipId]?.let { player ->
            try { player.setVolume(safeVolume, safeVolume) }
            catch (e: Exception) { Log.w(TAG, "Unable to update scheduled clip volume $clipId", e) }
        }
    }

    fun stopScheduledVoiceClip(clipId: String) {
        val player = scheduledVoicePlayers.remove(clipId) ?: return
        try { player.setOnCompletionListener(null) } catch (_: Exception) {}
        try { player.stop() } catch (_: Exception) {}
        try { player.release() } catch (_: Exception) {}
    }

    fun stopScheduledVoiceClips() {
        scheduledVoicePlayers.keys.toList().forEach(::stopScheduledVoiceClip)
    }

    fun setScheduledVoiceClipsPlaybackSpeed(speed: Float) {
        scheduledVoicePlayers.values.toList().forEach { player ->
            applyPlaybackSpeed(player, speed)
        }
    }

    fun playMusicFile(path: String, volume: Float = 0.25f, playbackSpeed: Float = 1f) {
        stopMusic()
        if (path.isBlank() || !File(path).exists()) return
        try {
            musicPlayer = MediaPlayer().apply {
                setDataSource(path)
                isLooping = true
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                prepare()
                applyPlaybackSpeed(this, playbackSpeed)
                start()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed playing background music $path", e)
        }
    }

    fun setMusicPlaybackSpeed(speed: Float) {
        musicPlayer?.let { applyPlaybackSpeed(it, speed) }
    }

    fun setMusicVolume(volume: Float) {
        val safeVolume = volume.coerceIn(0f, 1f)
        try {
            musicPlayer?.setVolume(safeVolume, safeVolume)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to update background music volume", e)
        }
    }

    private fun applyPlaybackSpeed(player: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        try {
            val safeSpeed = AudioPlaybackTiming.normalizeSpeed(speed)
            player.playbackParams = player.playbackParams.setSpeed(safeSpeed)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to apply playback speed $speed", e)
        }
    }

    fun stopVoiceFile() {
        try { voicePlayer?.stop() } catch (_: Exception) {}
        try { voicePlayer?.release() } catch (_: Exception) {}
        voicePlayer = null
    }

    fun stopMusic() {
        try { musicPlayer?.stop() } catch (_: Exception) {}
        try { musicPlayer?.release() } catch (_: Exception) {}
        musicPlayer = null
    }

    fun stopAllPlayback() {
        pendingTts = null
        try { tts?.stop() } catch (_: Exception) {}
        stopVoiceFile()
        stopScheduledVoiceClips()
        stopMusic()
    }

    fun release() {
        stopRecording()
        stopAllPlayback()
        try { tts?.shutdown() } catch (_: Exception) {}
        tts = null
    }
}
