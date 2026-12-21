package com.example.drawing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EducationDrawingRasterizerTest {
    private val background = Color.rgb(242, 246, 251)

    @Test
    fun encodesVisibleDrawingAndReportsItsDimensions() {
        val bitmap = Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(background)
            Canvas(bitmap).apply {
                drawRect(35f, 30f, 140f, 125f, android.graphics.Paint().apply {
                    color = Color.BLUE
                })
                drawLine(160f, 45f, 285f, 140f, android.graphics.Paint().apply {
                    color = Color.RED
                    strokeWidth = 7f
                })
            }

            val png = EducationDrawingRasterizer.encodeVisiblePng(bitmap, background)
            val info = EducationDrawingRasterizer.validatePng(png)

            assertEquals(320, info.width)
            assertEquals(180, info.height)
            assertEquals(png.size, info.byteCount)
            assertTrue(png.size > 100)
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun rejectsAnEmptyCaptureInsteadOfSavingABlankImage() {
        val bitmap = Bitmap.createBitmap(120, 90, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(background)
            assertThrows(IllegalArgumentException::class.java) {
                EducationDrawingRasterizer.encodeVisiblePng(bitmap, background)
            }
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun rejectsNonPngImageData() {
        val bitmap = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        val output = ByteArrayOutputStream()
        try {
            bitmap.eraseColor(Color.BLACK)
            assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output))
            assertThrows(IllegalArgumentException::class.java) {
                EducationDrawingRasterizer.validatePng(output.toByteArray())
            }
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun rejectsImageDimensionsOutsideEditorLimits() {
        val bitmap = Bitmap.createBitmap(EducationDrawingRasterizer.MAX_EDGE_PIXELS + 1, 1, Bitmap.Config.ARGB_8888)
        val output = ByteArrayOutputStream()
        try {
            bitmap.eraseColor(Color.BLACK)
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
            assertThrows(IllegalArgumentException::class.java) {
                EducationDrawingRasterizer.validatePng(output.toByteArray())
            }
        } finally {
            bitmap.recycle()
        }
    }
}
