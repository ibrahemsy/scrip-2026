package com.example.drawing

import android.graphics.Bitmap
import android.graphics.Color
import java.io.ByteArrayOutputStream

internal data class PngImageInfo(
    val width: Int,
    val height: Int,
    val byteCount: Int,
)

/** PNG encoding and validation shared by education media import and editor storage. */
internal object EducationDrawingRasterizer {
    const val MAX_PNG_BYTES = 12 * 1024 * 1024
    const val MAX_EDGE_PIXELS = 4096
    const val MAX_TOTAL_PIXELS = 12_000_000L

    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
    )

    fun validatePng(bytes: ByteArray): PngImageInfo {
        require(bytes.size in 33..MAX_PNG_BYTES) {
            "ملف PNG فارغ أو يتجاوز حد الحجم المسموح."
        }
        require(PNG_SIGNATURE.indices.all { bytes[it] == PNG_SIGNATURE[it] }) {
            "الملف الناتج ليس صورة PNG صالحة."
        }
        require(readUInt32(bytes, 8) == 13L &&
            bytes.copyOfRange(12, 16).contentEquals(byteArrayOf(0x49, 0x48, 0x44, 0x52))
        ) {
            "ترويسة PNG غير صالحة."
        }

        val width = readUInt32(bytes, 16)
        val height = readUInt32(bytes, 20)
        require(width in 1..MAX_EDGE_PIXELS.toLong() && height in 1..MAX_EDGE_PIXELS.toLong()) {
            "أبعاد صورة PNG غير صالحة أو تتجاوز الحد المسموح."
        }
        require(width * height <= MAX_TOTAL_PIXELS) {
            "دقة صورة PNG تتجاوز الحد المسموح."
        }
        return PngImageInfo(width.toInt(), height.toInt(), bytes.size)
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

    private fun readUInt32(bytes: ByteArray, offset: Int): Long =
        ((bytes[offset].toLong() and 0xFF) shl 24) or
            ((bytes[offset + 1].toLong() and 0xFF) shl 16) or
            ((bytes[offset + 2].toLong() and 0xFF) shl 8) or
            (bytes[offset + 3].toLong() and 0xFF)

    private fun hasVisibleContent(bitmap: Bitmap, backgroundColor: Int): Boolean {
        val stepX = (bitmap.width / 256).coerceAtLeast(1)
        val stepY = (bitmap.height / 256).coerceAtLeast(1)
        var differentPixels = 0
        var sampledPixels = 0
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
                if (distance > 14) differentPixels++
                x += stepX
            }
            y += stepY
        }
        return differentPixels >= 3 && differentPixels.toLong() * 1000L >= sampledPixels.toLong()
    }
}
