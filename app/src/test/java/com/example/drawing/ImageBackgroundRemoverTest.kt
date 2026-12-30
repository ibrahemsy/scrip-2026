package com.example.drawing

import android.graphics.Bitmap
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ImageBackgroundRemoverTest {

    @Test
    fun removesBorderConnectedUniformBackdropAndPreservesSubject() {
        val source = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val backdrop = Color.rgb(24, 150, 48)
        val subject = Color.rgb(220, 40, 35)
        val sourcePixels = IntArray(64 * 64) { backdrop }
        for (y in 20 until 44) {
            for (x in 20 until 44) {
                sourcePixels[y * 64 + x] = subject
            }
        }
        source.setPixels(sourcePixels, 0, 64, 0, 0, 64, 64)

        val result = ImageBackgroundRemover.removeSolidBackground(source, tolerance = 45f)

        assertEquals(0, Color.alpha(result.getPixel(2, 2)))
        assertTrue(Color.alpha(result.getPixel(32, 32)) > 240)
        val subjectColor = result.getPixel(32, 32)
        assertTrue(Color.red(subjectColor) > 150)
        assertTrue(Color.green(subjectColor) < 120)
        assertTrue(Color.blue(subjectColor) < 120)
        source.recycle()
        result.recycle()
    }

    @Test
    fun rejectsPictureWithoutAUniformBorderColor() {
        val source = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(64 * 64) { index ->
            val x = index % 64
            val y = index / 64
            Color.rgb((x * 4) % 255, (y * 4) % 255, ((x + y) * 2) % 255)
        }
        source.setPixels(pixels, 0, 64, 0, 0, 64, 64)

        var failed = false
        try {
            ImageBackgroundRemover.removeSolidBackground(source, tolerance = 12f)
        } catch (_: IllegalArgumentException) {
            failed = true
        }
        assertTrue(failed)
        source.recycle()
    }
}
