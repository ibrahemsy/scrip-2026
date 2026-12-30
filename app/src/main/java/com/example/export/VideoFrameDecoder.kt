package com.example.export

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build

/**
 * Decodes a source video frame close to the output size to bound memory use when
 * several visual tracks are active at the same time.
 */
object VideoFrameDecoder {

    fun decodeFrame(
        retriever: MediaMetadataRetriever,
        sourceTimeUs: Long,
        maxWidth: Int,
        maxHeight: Int,
    ): Bitmap? {
        require(maxWidth > 0 && maxHeight > 0) { "Video frame bounds must be positive." }

        val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            retriever.getScaledFrameAtTime(
                sourceTimeUs,
                MediaMetadataRetriever.OPTION_CLOSEST,
                maxWidth,
                maxHeight,
            )
        } else {
            retriever.getFrameAtTime(sourceTimeUs, MediaMetadataRetriever.OPTION_CLOSEST)
        } ?: return null

        if (decoded.width <= maxWidth && decoded.height <= maxHeight) return decoded

        val scale = minOf(
            maxWidth.toFloat() / decoded.width,
            maxHeight.toFloat() / decoded.height,
        )
        val scaled = Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).toInt().coerceAtLeast(1),
            (decoded.height * scale).toInt().coerceAtLeast(1),
            true,
        )
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }
}
