package com.example.drawing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import kotlin.math.roundToInt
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
    fun tracesFaintPencilArtworkWithANarrowLuminanceRange() {
        val bitmap = Bitmap.createBitmap(180, 120, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(Color.rgb(246, 246, 246))
            // Paint a broad, faint foreground silhouette directly into the bitmap so the
            // test exercises luminance normalization, not Canvas anti-alias implementation.
            for (y in 0 until bitmap.height) {
                for (x in 0 until bitmap.width) {
                    val dx = x - 90
                    val dy = y - 60
                    if (dx * dx + dy * dy <= 42 * 42) {
                        bitmap.setPixel(x, y, Color.rgb(231, 231, 231))
                    }
                }
            }

            val strokes = ImageToPenDrawing.traceBitmap(bitmap)

            assertFalse(
                "Low-contrast pencil artwork should still produce pen paths.",
                strokes.isEmpty(),
            )
            assertTrue(strokes.flatMap { it.points }.all {
                it.x in 0f..100f && it.y in 0f..100f
            })
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun tracesThinHighContrastDetailsThatNeedGradientDetection() {
        val bitmap = Bitmap.createBitmap(220, 160, Bitmap.Config.ARGB_8888)
        try {
            val background = Color.rgb(238, 238, 238)
            bitmap.eraseColor(background)
            // Write the curve directly so Robolectric's Canvas rasterizer cannot affect the
            // test. The centre is a dark one-pixel line with two faint anti-aliased neighbours.
            for (x in 14..204) {
                val t = (x - 14) / 190f
                val oneMinusT = 1f - t
                val curveY = 138f * oneMinusT * oneMinusT * oneMinusT +
                    72f * t * oneMinusT * oneMinusT +
                    72f * t * t * oneMinusT +
                    138f * t * t * t
                val y = curveY.roundToInt()
                if (y in 2 until bitmap.height - 2) {
                    bitmap.setPixel(x, y, Color.rgb(92, 92, 92))
                    bitmap.setPixel(x, y - 1, Color.rgb(170, 170, 170))
                    bitmap.setPixel(x, y + 1, Color.rgb(170, 170, 170))
                }
            }

            val strokes = ImageToPenDrawing.traceBitmap(bitmap)

            assertFalse(
                "Thin anti-aliased details should be recovered by the gradient fallback.",
                strokes.isEmpty(),
            )
            assertTrue(strokes.size <= ImageToPenDrawing.MAX_STROKES)
            assertTrue(strokes.sumOf { it.points.size } <= ImageToPenDrawing.MAX_TOTAL_POINTS)
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun tracesAColoredSubjectAgainstADarkBackground() {
        val bitmap = Bitmap.createBitmap(180, 120, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(Color.rgb(18, 24, 32))
            // Paint an opaque ellipse using deterministic pixel writes.
            for (y in 18..102) {
                for (x in 48..132) {
                    val dx = (x - 90f) / 42f
                    val dy = (y - 60f) / 42f
                    if (dx * dx + dy * dy <= 1f) {
                        bitmap.setPixel(x, y, Color.rgb(238, 184, 56))
                    }
                }
            }

            val strokes = ImageToPenDrawing.traceBitmap(bitmap)

            assertFalse(
                "Bright foregrounds must be traced even when the background is dark.",
                strokes.isEmpty(),
            )
            assertTrue(strokes.flatMap { it.points }.all {
                it.x in 0f..100f && it.y in 0f..100f
            })
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun detectsBoundaryBetweenColorsThatCollapseToSimilarGrayscaleLuminance() {
        val bitmap = Bitmap.createBitmap(180, 120, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(Color.WHITE)
            // Red (luminance ~76) and green (~76) become almost identical after grayscale
            // conversion, but their RGB channel boundaries are visually strong.
            for (y in 20 until 100) {
                for (x in 20 until 160) {
                    bitmap.setPixel(
                        x,
                        y,
                        if (x < 90) Color.rgb(255, 0, 0) else Color.rgb(0, 130, 0),
                    )
                }
            }

            val strokes = ImageToPenDrawing.traceBitmap(bitmap)
            val containsInternalColorBoundary = strokes.any { stroke ->
                stroke.points.any { point -> point.x in 48f..52f }
            }

            assertTrue(
                "The RGB tracing pass should recover the red/green boundary lost by grayscale.",
                containsInternalColorBoundary,
            )
            assertTrue(strokes.size <= ImageToPenDrawing.MAX_STROKES)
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
            // Set opaque artwork pixels directly over a transparent PNG-style background.
            // This avoids relying on hardware/Canvas blending differences in Robolectric.
            for (y in 0 until 100) {
                for (x in 0 until 100) {
                    val dx = x - 50
                    val dy = y - 50
                    if (dx * dx + dy * dy <= 30 * 30) bitmap.setPixel(x, y, Color.BLACK)
                }
            }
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
