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
    fun multipleImageVersionsKeepTheirFileReferencesUntilAccepted() {
        val first = AiVisualPreview("1", AiVisualKind.IMAGE, "First", "first", imagePath = "/tmp/one.jpg")
        val second = AiVisualPreview("2", AiVisualKind.IMAGE, "Second", "second", imagePath = "/tmp/two.jpg")
        val third = AiVisualPreview("3", AiVisualKind.IMAGE, "Third", "third", imagePath = "/tmp/three.jpg")
        val state = AiVisualGenerationState(preview = third, previousPreviews = listOf(first, second))
        assertEquals(listOf(first, second), state.previousPreviews)
        assertTrue(state.previousPreviews.last().imagePath!!.endsWith("two.jpg"))
    }
}
