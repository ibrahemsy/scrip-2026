package com.example.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudioImageTracePersistenceTest {

    @Test
    fun exactColorImageRevealModeSurvivesProjectSaveAndRestore() {
        val image = CanvasElement(
            type = ElementType.IMAGE,
            imageUri = "file:///private/images/original-photo.webp",
            animation = ElementAnimation.REVEAL_IMAGE,
            durationSec = 5f,
            customStrokes = emptyList(),
        )
        val project = StudioProject(
            title = "اختبار مطابقة ألوان الصورة",
            scenes = listOf(StudioScene(title = "الصورة الأصلية", elements = listOf(image))),
        )

        val restored = StudioJsonCodec.decodeProject(StudioJsonCodec.encodeProject(project))
        val restoredImage = restored.scenes.single().elements.single()

        assertEquals(ElementType.IMAGE, restoredImage.type)
        assertEquals(ElementAnimation.REVEAL_IMAGE, restoredImage.animation)
        assertEquals(image.imageUri, restoredImage.imageUri)
        assertTrue(restoredImage.customStrokes.isEmpty())
    }

    @Test
    fun imagePenPathsSurviveProjectSaveAndRestore() {
        val expectedStrokes = listOf(
            CustomStroke(
                points = listOf(
                    StrokePoint(12f, 18f),
                    StrokePoint(50f, 8f),
                    StrokePoint(88f, 42f),
                    StrokePoint(66f, 91f),
                ),
                colorHex = 0xFF14213D,
                isUserDrawn = false,
            ),
            CustomStroke(
                points = listOf(
                    StrokePoint(20f, 35f),
                    StrokePoint(45f, 60f),
                    StrokePoint(74f, 38f),
                ),
                colorHex = 0xFF14213D,
                isUserDrawn = false,
            ),
        )
        val image = CanvasElement(
            type = ElementType.IMAGE,
            imageUri = "file:///private/images/sample.png",
            animation = ElementAnimation.DRAW_HAND,
            durationSec = 4.5f,
            colorHex = 0xFF14213D,
            customStrokes = expectedStrokes,
        )
        val project = StudioProject(
            title = "اختبار رسم صورة",
            scenes = listOf(StudioScene(title = "صورة مرسومة", elements = listOf(image))),
        )

        val restored = StudioJsonCodec.decodeProject(StudioJsonCodec.encodeProject(project))
        val restoredImage = restored.scenes.single().elements.single()

        assertEquals(ElementType.IMAGE, restoredImage.type)
        assertEquals(ElementAnimation.DRAW_HAND, restoredImage.animation)
        assertEquals(image.imageUri, restoredImage.imageUri)
        assertEquals(expectedStrokes, restoredImage.customStrokes)
        assertFalse(restoredImage.customStrokes.first().isUserDrawn)
        assertTrue(restoredImage.durationSec > 4f)
    }
}
