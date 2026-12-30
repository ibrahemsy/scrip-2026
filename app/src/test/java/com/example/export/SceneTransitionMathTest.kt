package com.example.export

import com.example.model.TransitionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneTransitionMathTest {

    @Test
    fun firstSceneDoesNotTryToBlendWithAPreviousScene() {
        val state = SceneTransitionMath.calculate(
            transition = TransitionType.FADE,
            sceneIndex = 0,
            elapsedSeconds = 0f,
            sceneDurationSeconds = 5f,
        )
        assertFalse(state.isActive)
        assertEquals(1f, state.incomingAlpha, 0.0001f)
    }

    @Test
    fun noneTransitionCutsDirectlyToIncomingScene() {
        val state = SceneTransitionMath.calculate(
            transition = TransitionType.NONE,
            sceneIndex = 1,
            elapsedSeconds = 0f,
            sceneDurationSeconds = 5f,
        )
        assertFalse(state.isActive)
        assertEquals(0f, state.previousAlpha, 0.0001f)
    }

    @Test
    fun fadeTransitionCrossesFromPreviousToIncomingFrame() {
        val start = SceneTransitionMath.calculate(TransitionType.FADE, 1, 0f, 5f)
        val middle = SceneTransitionMath.calculate(TransitionType.FADE, 1, 0.275f, 5f)
        val end = SceneTransitionMath.calculate(TransitionType.FADE, 1, 0.55f, 5f)

        assertEquals(1f, start.previousAlpha, 0.0001f)
        assertEquals(0.5f, middle.previousAlpha, 0.0001f)
        assertEquals(0f, end.previousAlpha, 0.0001f)
        assertFalse(end.isActive)
    }

    @Test
    fun slideTransitionMovesIncomingFrameFromRightToLeft() {
        val start = SceneTransitionMath.calculate(TransitionType.SLIDE_RTL, 1, 0f, 5f)
        val middle = SceneTransitionMath.calculate(TransitionType.SLIDE_RTL, 1, 0.275f, 5f)
        val end = SceneTransitionMath.calculate(TransitionType.SLIDE_RTL, 1, 0.55f, 5f)

        assertEquals(1f, start.incomingTranslationFractionX, 0.0001f)
        assertEquals(0.5f, middle.incomingTranslationFractionX, 0.0001f)
        assertEquals(0f, end.incomingTranslationFractionX, 0.0001f)
    }

    @Test
    fun zoomTransitionGrowsAndFadesIncomingFrame() {
        val start = SceneTransitionMath.calculate(TransitionType.ZOOM, 1, 0f, 5f)
        val middle = SceneTransitionMath.calculate(TransitionType.ZOOM, 1, 0.275f, 5f)
        val end = SceneTransitionMath.calculate(TransitionType.ZOOM, 1, 0.55f, 5f)

        assertEquals(0.82f, start.incomingScale, 0.0001f)
        assertEquals(0.91f, middle.incomingScale, 0.0001f)
        assertEquals(1f, end.incomingScale, 0.0001f)
        assertEquals(1f, end.incomingAlpha, 0.0001f)
    }

    @Test
    fun shortSceneUsesTransitionDurationNoLongerThanScene() {
        val state = SceneTransitionMath.calculate(
            transition = TransitionType.FADE,
            sceneIndex = 1,
            elapsedSeconds = 0.05f,
            sceneDurationSeconds = 0.1f,
        )
        assertTrue(state.isActive)
        assertEquals(0.5f, state.previousAlpha, 0.0001f)
    }
}
