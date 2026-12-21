package com.example.drawing

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import java.io.ByteArrayOutputStream

internal data class PngImageInfo(
    val width: Int,
    val height: Int,
    val byteCount: Int,
)

/**
 * Shared validation and PNG encoding for drawings imported from the education catalog.
 * Keeps the editor's image pipeline bitmap-only and rejects empty/invalid captures.
 */
internal object EducationDrawingRasterizer {
    const val MAX_PNG_BYTES = 12 * 1024 * 1024
    const val MAX_EDGE_PIXELS = 4096
    const val MAX_TOTAL_PIXELS = 12_000_000L

    fun validatePng(bytes: ByteArray): PngImageInfo {
        require(bytes.size in 8..MAX_PNG_BYTES) {
            "ملف PNG فارغ أو يتجاوز حد الحجم المسموح."
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outMimeType == "image/png") {
            "الملف الناتج ليس صورة PNG صالحة."
        }
        require(bounds.outWidth in 1..MAX_EDGE_PIXELS && bounds.outHeight in 1..MAX_EDGE_PIXELS) {
            "أبعاد صورة PNG غير صالحة أو تتجاوز الحد المسموح."
        }
        require(bounds.outWidth.toLong() * bounds.outHeight.toLong() <= MAX_TOTAL_PIXELS) {
            "دقة صورة PNG تتجاوز الحد المسموح."
        }
        return PngImageInfo(bounds.outWidth, bounds.outHeight, bytes.size)
    }

    fun encodeVisiblePng(bitmap: Bitmap, backgroundColor: Int): ByteArray {
        require(!bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0) {
            "صورة الرسم غير متاحة للتحويل."
        }
        require(bitmap.width <= MAX_EDGE_PIXELS && bitmap.height <= MAX_EDGE_PIXELS &&
            bitmap.width.toLong() * bitmap.height.toLong() <= MAX_TOTAL_PIXELS
        ) {
            "أبعاد صورة الرسم تتجاوز الحد المسموح."
        }
        require(hasVisibleContent(bitmap, backgroundColor)) {
            "لم يظهر محتوى الرسم داخل الصورة الناتجة. أعد تحميل المعاينة ثم حاول مجدداً."
        }

        val output = ByteArrayOutputStream()
        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
            "تعذر ترميز الرسم بصيغة PNG."
        }
        val png = output.toByteArray()
        validatePng(png)
        return png
    }

    private fun hasVisibleContent(bitmap: Bitmap, backgroundColor: Int): Boolean {
        val stepX = (bitmap.width / 256).coerceAtLeast(1)
        val stepY = (bitmap.height / 256).coerceAtLeast(1)
        var differentPixels = 0
        var sampledPixels = 0
        val tolerance = 14

        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                sampledPixels++
                val distance = maxOf(
                    kotlin.math.abs(Color.red(pixel) - Color.red(backgroundColor)),
                    kotlin.math.abs(Color.green(pixel) - Color.green(backgroundColor)),
                    kotlin.math.abs(Color.blue(pixel) - Color.blue(backgroundColor)),
                )
                if (distance > tolerance) differentPixels++
                x += stepX
            }
            y += stepY
        }
        return differentPixels >= 3 && differentPixels.toLong() * 1000L >= sampledPixels.toLong()
    }
}
