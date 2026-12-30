package com.example.export

import com.example.model.TransitionType

/**
 * Frame-level state for the outgoing/incoming scene blend during MP4 export.
 * All values are normalized and independent of Android Canvas for easy testing.
 */
data class SceneTransitionFrameState(
    val isActive: Boolean,
    val progress: Float,
    val previousAlpha: Float,
    val incomingAlpha: Float,
    val incomingTranslationFractionX: Float,
    val incomingScale: Float,
)

object SceneTransitionMath {
    const val DEFAULT_DURATION_SECONDS = 0.55f

    fun calculate(
        transition: TransitionType,
        sceneIndex: Int,
        elapsedSeconds: Float,
        sceneDurationSeconds: Float,
    ): SceneTransitionFrameState {
        if (sceneIndex <= 0 || transition == TransitionType.NONE) {
            return SceneTransitionFrameState(
                isActive = false,
                progress = 1f,
                previousAlpha = 0f,
                incomingAlpha = 1f,
                incomingTranslationFractionX = 0f,
                incomingScale = 1f,
            )
        }

        val duration = minOf(
            DEFAULT_DURATION_SECONDS,
            sceneDurationSeconds.coerceAtLeast(0.1f),
        )
        val progress = (elapsedSeconds.coerceAtLeast(0f) / duration).coerceIn(0f, 1f)
        val active = progress < 1f

        return when (transition) {
            TransitionType.NONE -> SceneTransitionFrameState(
                isActive = false,
                progress = 1f,
                previousAlpha = 0f,
                incomingAlpha = 1f,
                incomingTranslationFractionX = 0f,
                incomingScale = 1f,
            )
            TransitionType.FADE -> SceneTransitionFrameState(
                isActive = active,
                progress = progress,
                previousAlpha = 1f - progress,
                incomingAlpha = 1f,
                incomingTranslationFractionX = 0f,
                incomingScale = 1f,
            )
            TransitionType.SLIDE_RTL -> SceneTransitionFrameState(
                isActive = active,
                progress = progress,
                previousAlpha = 1f,
                incomingAlpha = 1f,
                incomingTranslationFractionX = 1f - progress,
                incomingScale = 1f,
            )
            TransitionType.ZOOM -> SceneTransitionFrameState(
                isActive = active,
                progress = progress,
                previousAlpha = 1f,
                incomingAlpha = progress,
                incomingTranslationFractionX = 0f,
                incomingScale = 0.82f + 0.18f * progress,
            )
        }
    }
}
