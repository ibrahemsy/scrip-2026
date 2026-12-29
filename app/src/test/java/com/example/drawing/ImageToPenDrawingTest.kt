package com.example.drawing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ImageToPenDrawingTest {

    @Test
    fun tracesAHighContrastImageIntoNormalizedPenPaths() {
        val bitmap = Bitmap.createBitmap(180, 120, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 5f
            }
            canvas.drawCircle(58f, 60f, 34f, paint)
            canvas.drawRect(112f, 24f, 158f, 96f, paint)

            val strokes = ImageToPenDrawing.traceBitmap(bitmap)

            assertTrue("A clear drawing should produce several pen paths.", strokes.size >= 2)
            assertTrue(strokes.size <= ImageToPenDrawing.MAX_STROKES)
            assertTrue(strokes.all { !it.isUserDrawn && it.points.size >= 2 })
            assertTrue(strokes.flatMap { it.points }.all {
                it.x in 0f..100f && it.y in 0f..100f
            })
            assertTrue(strokes.sumOf { it.points.size } <= ImageToPenDrawing.MAX_TOTAL_POINTS)
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun returnsNoPenPathsForAnEmptyWhiteImage() {
        val bitmap = Bitmap.createBitmap(96, 64, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(Color.WHITE)
            assertTrue(ImageToPenDrawing.traceBitmap(bitmap).isEmpty())
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun detectsTransparentArtworkAgainstAWhiteVirtualBackground() {
        val bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(Color.TRANSPARENT)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                style = Paint.Style.FILL
            }
            canvas.drawCircle(50f, 50f, 30f, paint)
            val strokes = ImageToPenDrawing.traceBitmap(bitmap)
            assertFalse("Transparent images with visible content should be traced.", strokes.isEmpty())
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun respectsStrokeAndPointCapsForDetailedImages() {
        val bitmap = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                strokeWidth = 1f
                style = Paint.Style.STROKE
            }
            for (index in 0 until 40) {
                val offset = index * 6f
                canvas.drawCircle(128f, 128f, 12f + offset, paint)
            }
            val strokes = ImageToPenDrawing.traceBitmap(bitmap)
            assertTrue(strokes.size <= ImageToPenDrawing.MAX_STROKES)
            assertTrue(strokes.sumOf { it.points.size } <= ImageToPenDrawing.MAX_TOTAL_POINTS)
        } finally {
            bitmap.recycle()
        }
    }
}
