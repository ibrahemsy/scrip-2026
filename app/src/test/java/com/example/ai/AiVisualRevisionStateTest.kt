package com.example.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiVisualRevisionStateTest {
    @Test
    fun previousVersionsAreKeptWhenCreatingARevision() {
        val original = AiVisualPreview("1", AiVisualKind.DRAWING, "Original", "first")
        val revised = AiVisualPreview("2", AiVisualKind.DRAWING, "Revised", "second")
        val state = AiVisualGenerationState(preview = revised, previousPreviews = listOf(original))
        assertEquals("Revised", state.preview?.title)
        assertEquals("Original", state.previousPreviews.last().title)
    }

    @Test
    fun imageSamplingKeepsBothDimensionsWithinRequestedBounds() {
        assertEquals(2, calculateAiVisualInSampleSize(4096, 2160, 2048, 2048))
        assertEquals(2, calculateAiVisualInSampleSize(4000, 1000, 2048, 2048))
        assertEquals(1, calculateAiVisualInSampleSize(1920, 1080, 2048, 2048))
        assertEquals(4, calculateAiVisualInSampleSize(8000, 8000, 2048, 2048))
    }

    @Test(expected = IllegalArgumentException::class)
    fun imageSamplingRejectsInvalidDimensions() {
        calculateAiVisualInSampleSize(0, 1080, 2048, 2048)
    }

    @Test
    fun multipleImageVersionsKeepTheirFileReferencesUntilAccepted() {
        val first = AiVisualPreview("1", AiVisualKind.IMAGE, "First", "first", imagePath = "/tmp/one.jpg")
        val second = AiVisualPreview("2", AiVisualKind.IMAGE, "Second", "second", imagePath = "/tmp/two.jpg")
        val third = AiVisualPreview("3", AiVisualKind.IMAGE, "Third", "third", imagePath = "/tmp/three.jpg")
        val state = AiVisualGenerationState(preview = third, previousPreviews = listOf(first, second))
        assertEquals(listOf(first, second), state.previousPreviews)
        assertTrue(state.previousPreviews.last().imagePath!!.endsWith("two.jpg"))
    }
}
