package com.example.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ElementAnimationCatalogTest {

    @Test
    fun containsFourteenUniqueAnimationPresetsWithStableIds() {
        assertEquals(14, ElementAnimation.entries.size)
        assertEquals(
            ElementAnimation.entries.size,
            ElementAnimation.entries.map { it.id }.toSet().size,
        )
        assertTrue(ElementAnimation.entries.all { it.id.isNotBlank() && it.labelAr.isNotBlank() })
    }

    @Test
    fun everyAnimationIdCanBeRestoredFromSavedProjectData() {
        ElementAnimation.entries.forEach { animation ->
            assertEquals(animation, ElementAnimation.fromId(animation.id))
        }
    }

    @Test
    fun previouslySavedAnimationIdsKeepTheirOriginalMeaning() {
        assertEquals(ElementAnimation.DRAW_HAND, ElementAnimation.fromId("draw_hand"))
        assertEquals(ElementAnimation.REVEAL_IMAGE, ElementAnimation.fromId("reveal_image"))
        assertEquals(ElementAnimation.TYPEWRITER, ElementAnimation.fromId("typewriter"))
        assertEquals(ElementAnimation.FADE_IN, ElementAnimation.fromId("fade_in"))
        assertEquals(ElementAnimation.ZOOM_IN, ElementAnimation.fromId("zoom_in"))
        assertEquals(ElementAnimation.SLIDE_RIGHT, ElementAnimation.fromId("slide_right"))
        assertEquals(ElementAnimation.SLIDE_UP, ElementAnimation.fromId("slide_up"))
        assertEquals(ElementAnimation.BOUNCE, ElementAnimation.fromId("bounce"))
    }

    @Test
    fun unknownAnimationIdFallsBackWithoutCrashingProjectImport() {
        assertEquals(ElementAnimation.DRAW_HAND, ElementAnimation.fromId("future_animation"))
    }
}
