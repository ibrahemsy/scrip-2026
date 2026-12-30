package com.example.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CanvasShapeCatalogTest {

    @Test
    fun shapeCatalogContainsNineteenUniqueSelectableShapes() {
        val shapes = ShapeKind.entries

        assertEquals(19, shapes.size)
        assertEquals(shapes.size, shapes.map { it.id }.distinct().size)
        assertTrue(shapes.all { it.labelAr.isNotBlank() })
    }

    @Test
    fun everyShapeRoundTripsThroughProjectJson() {
        val originalShapes = ShapeKind.entries
        val project = StudioProject(
            title = "اختبار مكتبة الأشكال",
            scenes = listOf(
                StudioScene(
                    title = "الأشكال",
                    elements = originalShapes.mapIndexed { index, shape ->
                        CanvasElement(
                            type = ElementType.SHAPE,
                            x = 0.1f + (index % 5) * 0.18f,
                            y = 0.2f + (index / 5) * 0.2f,
                            shapeKind = shape,
                            zIndex = index,
                        )
                    },
                ),
            ),
        )

        val restored = StudioJsonCodec.decodeProject(StudioJsonCodec.encodeProject(project))
        val restoredShapes = restored.scenes.single().elements.map { it.shapeKind }

        assertEquals(originalShapes, restoredShapes)
    }

    @Test
    fun olderShapeIdsRemainCompatibleAndUnknownIdsHaveSafeFallback() {
        assertEquals(ShapeKind.ROUND_RECT, ShapeKind.fromId("round_rect"))
        assertEquals(ShapeKind.CIRCLE, ShapeKind.fromId("circle"))
        assertEquals(ShapeKind.ARROW_RIGHT, ShapeKind.fromId("arrow_right"))
        assertEquals(ShapeKind.STAR, ShapeKind.fromId("star"))
        assertEquals(ShapeKind.CALLOUT, ShapeKind.fromId("callout"))
        assertEquals(ShapeKind.ROUND_RECT, ShapeKind.fromId("missing_shape"))
    }
}
