package com.example.model

import kotlin.math.roundToInt

/**
 * Maps a normalized focal point to the integer source offset used by a centre/anchored crop.
 */
object VideoLayerCropMath {

    fun offset(sourceSize: Int, cropSize: Int, focus: Float): Int {
        require(sourceSize > 0 && cropSize > 0) {
            "Source and crop dimensions must be positive."
        }
        val maxOffset = (sourceSize - cropSize).coerceAtLeast(0)
        return (maxOffset * focus.coerceIn(0f, 1f))
            .roundToInt()
            .coerceIn(0, maxOffset)
    }
}
