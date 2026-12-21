package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

private const val TAG = "ArabicTtsController"

class ArabicTtsController(context: Context) {

    private var tts: TextToSpeech? = null
    private var isReady: Boolean = false
    private var pendingText: String? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val arabicLocales = listOf(
                    Locale("ar", "SA"),
                    Locale("ar", "EG"),
                    Locale("ar"),
                )
                for (loc in arabicLocales) {
                    val res = engine.setLanguage(loc)
                    if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                        break
                    }
                }
                engine.setSpeechRate(0.95f)
                isReady = true
                pendingText?.let {
                    pendingText = null
                    speak(it)
                }
            } else {
                Log.w(TAG, "TextToSpeech init status=$status")
            }
        }
    }

    fun speak(text: String) {
        if (text.isBlank()) return
        if (!isReady) {
            pendingText = text
            return
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "qalam_scene_${System.nanoTime()}")
    }

    fun stop() {
        pendingText = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun release() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }
}
