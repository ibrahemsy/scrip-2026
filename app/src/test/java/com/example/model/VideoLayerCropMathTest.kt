package com.example.model

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoLayerCropMathTest {

    @Test
    fun focusPointSelectsLeftCentreAndRightCropOffsets() {
        assertEquals(0, VideoLayerCropMath.offset(sourceSize = 1920, cropSize = 1080, focus = 0f))
        assertEquals(420, VideoLayerCropMath.offset(sourceSize = 1920, cropSize = 1080, focus = 0.5f))
        assertEquals(840, VideoLayerCropMath.offset(sourceSize = 1920, cropSize = 1080, focus = 1f))
    }

    @Test
    fun focusPointSelectsTopCentreAndBottomOffsets() {
        assertEquals(0, VideoLayerCropMath.offset(sourceSize = 1200, cropSize = 800, focus = 0f))
        assertEquals(200, VideoLayerCropMath.offset(sourceSize = 1200, cropSize = 800, focus = 0.5f))
        assertEquals(400, VideoLayerCropMath.offset(sourceSize = 1200, cropSize = 800, focus = 1f))
    }

    @Test
    fun cropLargerThanSourceAndOutOfRangeFocusAreSafelyClamped() {
        assertEquals(0, VideoLayerCropMath.offset(sourceSize = 800, cropSize = 1000, focus = 1f))
        assertEquals(0, VideoLayerCropMath.offset(sourceSize = 1920, cropSize = 1080, focus = -1f))
        assertEquals(840, VideoLayerCropMath.offset(sourceSize = 1920, cropSize = 1080, focus = 2f))
    }
}
