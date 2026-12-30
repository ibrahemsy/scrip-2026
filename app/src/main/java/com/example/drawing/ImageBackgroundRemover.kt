package com.example.drawing

import android.graphics.Bitmap
import kotlin.math.sqrt

/**
 * Removes a nearly uniform background connected to the image borders.
 *
 * This is a lightweight offline cut-out for studio, paper, and chroma-style
 * backdrops. It is deliberately not described as semantic AI segmentation:
 * complex scenes with textured backgrounds require a segmentation model.
 */
object ImageBackgroundRemover {

    fun removeSolidBackground(source: Bitmap, tolerance: Float = 42f): Bitmap {
        require(source.width > 1 && source.height > 1) { "الصورة صغيرة جداً لمعالجة الخلفية." }
        val width = source.width
        val height = source.height
        val total = width * height
        val pixels = IntArray(total)
        source.getPixels(pixels, 0, width, 0, 0, width, height)

        val background = estimateCornerColor(pixels, width, height)
        val safeTolerance = tolerance.coerceIn(12f, 120f)
        val visited = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        fun distance(color: Int): Float {
            val dr = ((color shr 16) and 0xFF) - background[0]
            val dg = ((color shr 8) and 0xFF) - background[1]
            val db = (color and 0xFF) - background[2]
            return sqrt((dr * dr + dg * dg + db * db).toFloat())
        }

        fun enqueue(index: Int) {
            if (index !in 0 until total || visited[index]) return
            if (distance(pixels[index]) <= safeTolerance) {
                visited[index] = true
                queue[tail++] = index
            }
        }

        for (x in 0 until width) {
            enqueue(x)
            enqueue((height - 1) * width + x)
        }
        for (y in 0 until height) {
            enqueue(y * width)
            enqueue(y * width + width - 1)
        }

        while (head < tail) {
            val index = queue[head++]
            val x = index % width
            val y = index / width
            if (x > 0) enqueue(index - 1)
            if (x + 1 < width) enqueue(index + 1)
            if (y > 0) enqueue(index - width)
            if (y + 1 < height) enqueue(index + width)
        }

        if (tail < (total * 0.005f).toInt().coerceAtLeast(1)) {
            throw IllegalArgumentException("لم يتم العثور على خلفية متجانسة متصلة بحواف الصورة.")
        }

        var removedPixels = 0
        for (index in pixels.indices) {
            val original = pixels[index]
            val originalAlpha = (original ushr 24) and 0xFF
            if (visited[index]) {
                val normalized = (distance(original) / safeTolerance).coerceIn(0f, 1f)
                val feather = ((normalized - 0.42f) / 0.58f).coerceIn(0f, 1f)
                val smooth = feather * feather * (3f - 2f * feather)
                val alpha = (originalAlpha * smooth).toInt().coerceIn(0, 255)
                pixels[index] = (original and 0x00FFFFFF) or (alpha shl 24)
                if (alpha < originalAlpha) removedPixels++
            } else {
                // Feather a narrow one-pixel fringe next to the flood-filled region.
                val x = index % width
                val y = index / width
                val touchesBackground =
                    (x > 0 && visited[index - 1]) ||
                    (x + 1 < width && visited[index + 1]) ||
                    (y > 0 && visited[index - width]) ||
                    (y + 1 < height && visited[index + width])
                if (touchesBackground) {
                    val normalized = distance(original) / safeTolerance
                    if (normalized < 1.55f) {
                        val feather = ((normalized - 0.95f) / 0.60f).coerceIn(0f, 1f)
                        val smooth = feather * feather * (3f - 2f * feather)
                        val alpha = (originalAlpha * smooth).toInt().coerceIn(0, 255)
                        pixels[index] = (original and 0x00FFFFFF) or (alpha shl 24)
                        if (alpha < originalAlpha) removedPixels++
                    }
                }
            }
        }

        if (removedPixels == 0) {
            throw IllegalArgumentException("لم تنجح إزالة الخلفية؛ جرّب رفع مستوى الحساسية أو صورة بخلفية موحدة.")
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            it.setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    private fun estimateCornerColor(pixels: IntArray, width: Int, height: Int): IntArray {
        val patch = minOf(8, width, height)
        var red = 0L
        var green = 0L
        var blue = 0L
        var count = 0L
        for (y in 0 until patch) {
            for (x in 0 until patch) {
                val indices = intArrayOf(
                    y * width + x,
                    y * width + (width - 1 - x),
                    (height - 1 - y) * width + x,
                    (height - 1 - y) * width + (width - 1 - x),
                )
                for (index in indices) {
                    val color = pixels[index]
                    red += (color shr 16) and 0xFF
                    green += (color shr 8) and 0xFF
                    blue += color and 0xFF
                    count++
                }
            }
        }
        return intArrayOf(
            (red / count).toInt(),
            (green / count).toInt(),
            (blue / count).toInt(),
        )
    }
}
