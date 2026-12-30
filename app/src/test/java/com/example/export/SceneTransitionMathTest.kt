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
    fun slidesCoverAllFourDirections() {
        val fromRight = SceneTransitionMath.calculate(TransitionType.SLIDE_RTL, 1, 0f, 5f)
        val fromLeft = SceneTransitionMath.calculate(TransitionType.SLIDE_LTR, 1, 0f, 5f)
        val fromBottom = SceneTransitionMath.calculate(TransitionType.SLIDE_UP, 1, 0f, 5f)
        val fromTop = SceneTransitionMath.calculate(TransitionType.SLIDE_DOWN, 1, 0f, 5f)

        assertEquals(1f, fromRight.incomingTranslationFractionX, 0.0001f)
        assertEquals(-1f, fromLeft.incomingTranslationFractionX, 0.0001f)
        assertEquals(1f, fromBottom.incomingTranslationFractionY, 0.0001f)
        assertEquals(-1f, fromTop.incomingTranslationFractionY, 0.0001f)
    }

    @Test
    fun wipeAndRevealTransitionsUseNormalizedProgressAndFinishCleanly() {
        val revealTransitions = listOf(
            TransitionType.WIPE_LTR,
            TransitionType.WIPE_RTL,
            TransitionType.WIPE_TTB,
            TransitionType.WIPE_BTT,
            TransitionType.DIAGONAL_WIPE,
            TransitionType.CIRCLE_REVEAL,
            TransitionType.FLASH_WHITE,
        )
        revealTransitions.forEach { transition ->
            val start = SceneTransitionMath.calculate(transition, 1, 0f, 5f)
            val middle = SceneTransitionMath.calculate(transition, 1, 0.275f, 5f)
            val end = SceneTransitionMath.calculate(transition, 1, 0.55f, 5f)

            assertTrue("${transition.id} should be active at the beginning", start.isActive)
            assertEquals(0f, start.progress, 0.0001f)
            assertEquals(0.5f, middle.progress, 0.0001f)
            assertEquals(1f, end.progress, 0.0001f)
            assertFalse("${transition.id} should finish at the incoming frame", end.isActive)
        }
    }

    @Test
    fun allTransitionIdsRemainRoundTrippableForSavedProjects() {
        TransitionType.entries.forEach { transition ->
            assertEquals(transition, TransitionType.fromId(transition.id))
        }
        assertEquals(TransitionType.FADE, TransitionType.fromId("unknown_transition"))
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
