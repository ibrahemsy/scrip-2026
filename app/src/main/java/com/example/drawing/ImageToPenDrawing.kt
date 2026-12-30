package com.example.drawing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.example.model.CustomStroke
import com.example.model.StrokePoint
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Converts raster artwork into ordered contour paths that the studio can replay as pen strokes.
 *
 * This is deterministic image tracing (luminance contour extraction), not semantic object
 * recognition. It works offline and uses only Android's bitmap APIs.
 */
object ImageToPenDrawing {
    const val MAX_TRACE_EDGE = 256
    const val MAX_STROKES = 850
    const val MAX_TOTAL_POINTS = 14_000

    private val contourThresholds = intArrayOf(58, 122, 186)

    private data class PointF2(val x: Float, val y: Float)
    private data class Segment(val a: PointF2, val b: PointF2)

    /**
     * Opens any Android-decodable image URI, downsamples it and extracts vector pen paths.
     * The caller should execute this method on a background dispatcher.
     */
    fun extract(context: Context, uri: Uri): List<CustomStroke> {
        val resolver = context.applicationContext.contentResolver

        // ImageDecoder handles modern gallery formats (including HEIF/AVIF where supported)
        // and applies the image orientation metadata on API 28+. Use a software bitmap because
        // the tracing algorithm reads pixels on the CPU.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val source = ImageDecoder.createSource(resolver, uri)
                val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val sourceWidth = info.size.width
                    val sourceHeight = info.size.height
                    require(sourceWidth > 1 && sourceHeight > 1) {
                        "أبعاد الصورة غير صالحة."
                    }
                    val scale = minOf(
                        1f,
                        MAX_TRACE_EDGE.toFloat() / sourceWidth,
                        MAX_TRACE_EDGE.toFloat() / sourceHeight,
                    )
                    if (scale < 1f) {
                        decoder.setTargetSize(
                            (sourceWidth * scale).roundToInt().coerceAtLeast(2),
                            (sourceHeight * scale).roundToInt().coerceAtLeast(2),
                        )
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                }
                return try {
                    traceBitmap(decoded)
                } finally {
                    decoded.recycle()
                }
            } catch (_: Exception) {
                // Fall through to BitmapFactory for providers/codecs that ImageDecoder cannot open.
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            ?: throw IllegalArgumentException("تعذر فتح الصورة لتحليلها.")

        require(bounds.outWidth > 1 && bounds.outHeight > 1) {
            "صيغة الصورة غير مدعومة أو أن الملف تالف."
        }

        var sampleSize = 1
        while (
            bounds.outWidth / sampleSize > MAX_TRACE_EDGE ||
            bounds.outHeight / sampleSize > MAX_TRACE_EDGE
        ) {
            sampleSize *= 2
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IllegalArgumentException("تعذر فك ترميز الصورة.")

        return try {
            traceBitmap(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    /** Testable bitmap entry point. Returned points are normalized to a 0..100 square. */
    fun traceBitmap(source: Bitmap): List<CustomStroke> {
        require(!source.isRecycled && source.width > 1 && source.height > 1) {
            "أبعاد الصورة غير صالحة للتحليل."
        }
        val scale = minOf(
            1f,
            MAX_TRACE_EDGE.toFloat() / source.width,
            MAX_TRACE_EDGE.toFloat() / source.height,
        )
        val bitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width * scale).roundToInt().coerceAtLeast(2),
                (source.height * scale).roundToInt().coerceAtLeast(2),
                true,
            )
        } else {
            source
        }

        try {
            val width = bitmap.width
            val height = bitmap.height
            val gray = toGrayscale(bitmap)
            val normalized = normalizeContrast(gray)
            val allStrokes = ArrayList<CustomStroke>()
            var totalPoints = 0

            fun appendThreshold(threshold: Int) {
                if (allStrokes.size >= MAX_STROKES || totalPoints >= MAX_TOTAL_POINTS) return
                val segments = marchingSquares(normalized, width, height, threshold)
                if (segments.isEmpty()) return
                val paths = stitchSegments(segments)
                for (rawPath in paths) {
                    if (allStrokes.size >= MAX_STROKES || totalPoints >= MAX_TOTAL_POINTS) return
                    if (rawPath.size < 3 || pathLength(rawPath) < 5f) continue
                    val simplified = simplify(rawPath, 1.05f)
                    if (simplified.size < 2) continue
                    val remaining = MAX_TOTAL_POINTS - totalPoints
                    val bounded = if (simplified.size > remaining) simplified.take(remaining) else simplified
                    if (bounded.size < 2) continue

                    val points = bounded.map { point ->
                        StrokePoint(
                            x = (point.x / (width - 1).toFloat() * 100f).coerceIn(0f, 100f),
                            y = (point.y / (height - 1).toFloat() * 100f).coerceIn(0f, 100f),
                        )
                    }
                    allStrokes += CustomStroke(
                        points = points,
                        colorHex = 0xFF14213D,
                        isUserDrawn = false,
                    )
                    totalPoints += points.size
                }
            }

            // First pass: luminance contours. These preserve clean, closed outlines.
            contourThresholds.forEach(::appendThreshold)
            if (allStrokes.isEmpty()) {
                thresholdsFor(normalized)
                    .filterNot { it in contourThresholds }
                    .forEach(::appendThreshold)
            }

            // Second pass: gradient edges. Contour tracing can produce no usable polyline for
            // photographs, colored artwork, thin details, and highly textured inputs. Sobel
            // detects local intensity changes independently of the selected contour levels.
            if (allStrokes.size < 4) {
                appendSobelEdgeStrokes(normalized, width, height, allStrokes)
            }

            // Grayscale can erase boundaries between different colors with similar luminance
            // (for example red and green). A multichannel Sobel pass recovers those details
            // without requiring an online model or semantic segmentation service.
            appendColorEdgeStrokes(bitmap, gray, width, height, allStrokes)

            // Final offline fallback: scanline silhouette engraving relative to the border
            // tone. This turns a visible foreground object into pen hatching even when contours
            // are broken or the Sobel map contains only isolated pixels.
            if (allStrokes.isEmpty()) {
                appendContrastScanlines(normalized, width, height, allStrokes)
            }
            return allStrokes
        } finally {
            if (bitmap !== source) bitmap.recycle()
        }
    }

    /**
     * Extracts horizontal runs from a Sobel gradient map. Short gaps are joined so JPEG artifacts
     * and anti-aliased edges do not fragment every outline into single-pixel marks.
     */
    private fun appendSobelEdgeStrokes(
        values: IntArray,
        width: Int,
        height: Int,
        output: MutableList<CustomStroke>,
    ) {
        if (width < 3 || height < 3 || output.size >= MAX_STROKES) return
        val magnitudes = IntArray((width - 2) * (height - 2))
        var count = 0
        var maxMagnitude = 0f

        for (y in 1 until height - 1) {
            for (x in 1 until width - 1) {
                val i = y * width + x
                val gx = -values[i - width - 1] + values[i - width + 1] -
                    2 * values[i - 1] + 2 * values[i + 1] -
                    values[i + width - 1] + values[i + width + 1]
                val gy = -values[i - width - 1] - 2 * values[i - width] - values[i - width + 1] +
                    values[i + width - 1] + 2 * values[i + width] + values[i + width + 1]
                val magnitude = hypot(gx.toFloat(), gy.toFloat())
                if (magnitude > 0f) {
                    magnitudes[count++] = magnitude.roundToInt()
                    if (magnitude > maxMagnitude) maxMagnitude = magnitude
                }
            }
        }
        if (count == 0 || maxMagnitude < 18f) return

        val nonZero = magnitudes.copyOf(count)
        nonZero.sort()
        val adaptive = nonZero[(nonZero.size * 0.35f).toInt().coerceIn(0, nonZero.lastIndex)]
        val threshold = maxOf(18, (adaptive * 0.72f).roundToInt())
        val edgeMask = BooleanArray(width * height)

        for (y in 1 until height - 1) {
            for (x in 1 until width - 1) {
                val i = y * width + x
                val gx = -values[i - width - 1] + values[i - width + 1] -
                    2 * values[i - 1] + 2 * values[i + 1] -
                    values[i + width - 1] + values[i + width + 1]
                val gy = -values[i - width - 1] - 2 * values[i - width] - values[i - width + 1] +
                    values[i + width - 1] + 2 * values[i + width] + values[i + width + 1]
                edgeMask[i] = hypot(gx.toFloat(), gy.toFloat()) >= threshold
            }
        }

        var totalPoints = output.sumOf { it.points.size }
        for (y in 1 until height - 1) {
            if (output.size >= MAX_STROKES || totalPoints + 2 > MAX_TOTAL_POINTS) break
            var x = 1
            while (x < width - 1 && output.size < MAX_STROKES && totalPoints + 2 <= MAX_TOTAL_POINTS) {
                while (x < width - 1 && !edgeMask[y * width + x]) x++
                if (x >= width - 1) break
                val start = x
                var lastEdge = x
                var gap = 0
                x++
                while (x < width - 1) {
                    if (edgeMask[y * width + x]) {
                        lastEdge = x
                        gap = 0
                    } else {
                        gap++
                        if (gap > 1) break
                    }
                    x++
                }
                if (lastEdge - start >= 1) {
                    output += CustomStroke(
                        points = listOf(
                            StrokePoint(
                                x = start / (width - 1f) * 100f,
                                y = y / (height - 1f) * 100f,
                            ),
                            StrokePoint(
                                x = lastEdge / (width - 1f) * 100f,
                                y = y / (height - 1f) * 100f,
                            ),
                        ),
                        colorHex = 0xFF14213D,
                        isUserDrawn = false,
                    )
                    totalPoints += 2
                }
            }
        }
    }

    /**
     * Traces color boundaries using independent RGB Sobel gradients.
     *
     * This pass is especially useful when two adjacent colors have almost identical grayscale
     * luminance. Grayscale-explained edge energy is subtracted first, so monochrome outlines are
     * not duplicated. It converts the remaining color gradient into contour paths.
     */
    private fun appendColorEdgeStrokes(
        bitmap: Bitmap,
        grayscale: IntArray,
        width: Int,
        height: Int,
        output: MutableList<CustomStroke>,
    ) {
        if (width < 3 || height < 3 || output.size >= MAX_STROKES) return
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val gradients = IntArray(width * height)
        var nonZeroCount = 0
        val channelShifts = intArrayOf(16, 8, 0)

        fun channel(color: Int, shift: Int): Int {
            val alpha = (color ushr 24) and 0xFF
            val component = (color ushr shift) and 0xFF
            // Match the grayscale pass: transparent pixels are composited over white.
            return (component * alpha + 255 * (255 - alpha)) / 255
        }

        for (y in 1 until height - 1) {
            for (x in 1 until width - 1) {
                val i = y * width + x
                val nw = pixels[i - width - 1]
                val n = pixels[i - width]
                val ne = pixels[i - width + 1]
                val w = pixels[i - 1]
                val e = pixels[i + 1]
                val sw = pixels[i + width - 1]
                val s = pixels[i + width]
                val se = pixels[i + width + 1]

                var colorMagnitudeSquared = 0.0
                for (shift in channelShifts) {
                    val nwC = channel(nw, shift)
                    val nC = channel(n, shift)
                    val neC = channel(ne, shift)
                    val wC = channel(w, shift)
                    val eC = channel(e, shift)
                    val swC = channel(sw, shift)
                    val sC = channel(s, shift)
                    val seC = channel(se, shift)
                    val gx = -nwC + neC - 2 * wC + 2 * eC - swC + seC
                    val gy = -nwC - 2 * nC - neC + swC + 2 * sC + seC
                    colorMagnitudeSquared += gx.toDouble() * gx + gy.toDouble() * gy
                }

                // Remove the portion already explained by grayscale gradients. A neutral gray
                // edge has nearly zero residual, while a chromatic boundary with matching
                // luminance (such as red next to green) remains strong.
                fun grayValue(x: Int, y: Int) = grayscale[y * width + x]
                val nwGray = grayValue(x - 1, y - 1)
                val nGray = grayValue(x, y - 1)
                val neGray = grayValue(x + 1, y - 1)
                val wGray = grayValue(x - 1, y)
                val eGray = grayValue(x + 1, y)
                val swGray = grayValue(x - 1, y + 1)
                val sGray = grayValue(x, y + 1)
                val seGray = grayValue(x + 1, y + 1)
                val grayGx = -nwGray + neGray - 2 * wGray + 2 * eGray - swGray + seGray
                val grayGy = -nwGray - 2 * nGray - neGray + swGray + 2 * sGray + seGray
                val grayMagnitude = kotlin.math.sqrt(
                    grayGx.toDouble() * grayGx + grayGy.toDouble() * grayGy,
                )
                val chromaticResidual = (
                    kotlin.math.sqrt(colorMagnitudeSquared) - grayMagnitude * kotlin.math.sqrt(3.0)
                ).coerceAtLeast(0.0)
                val magnitude = chromaticResidual.roundToInt()
                gradients[i] = magnitude
                if (magnitude > 0) nonZeroCount++
            }
        }
        if (nonZeroCount < 4) return

        val nonZero = gradients.filter { it > 0 }.sorted()
        val percentile = nonZero[(nonZero.size * 0.62f).toInt().coerceIn(0, nonZero.lastIndex)]
        val threshold = maxOf(42, (percentile * 0.55f).roundToInt())
        val segments = marchingSquares(gradients, width, height, threshold)
        if (segments.isEmpty()) return

        val existingPoints = output.sumOf { it.points.size }
        var totalPoints = existingPoints
        for (rawPath in stitchSegments(segments)) {
            if (output.size >= MAX_STROKES || totalPoints >= MAX_TOTAL_POINTS) break
            if (rawPath.size < 3 || pathLength(rawPath) < 3.0f) continue
            val simplified = simplify(rawPath, 0.85f)
            if (simplified.size < 2) continue
            val remaining = MAX_TOTAL_POINTS - totalPoints
            val bounded = if (simplified.size > remaining) simplified.take(remaining) else simplified
            if (bounded.size < 2) continue
            val points = bounded.map { point ->
                StrokePoint(
                    x = (point.x / (width - 1).toFloat() * 100f).coerceIn(0f, 100f),
                    y = (point.y / (height - 1).toFloat() * 100f).coerceIn(0f, 100f),
                )
            }
            output += CustomStroke(
                points = points,
                colorHex = 0xFF14213D,
                isUserDrawn = false,
            )
            totalPoints += points.size
        }
    }

    /**
     * Last-resort silhouette tracing for foregrounds that have no continuous edge chain.
     * The median border luminance approximates the background; each row becomes one or more
     * short horizontal pen strokes wherever pixels differ visibly from that background.
     */
    private fun appendContrastScanlines(
        values: IntArray,
        width: Int,
        height: Int,
        output: MutableList<CustomStroke>,
    ) {
        if (width < 3 || height < 3 || output.size >= MAX_STROKES) return
        val border = ArrayList<Int>((width + height) * 2)
        for (x in 0 until width) {
            border += values[x]
            border += values[(height - 1) * width + x]
        }
        for (y in 1 until height - 1) {
            border += values[y * width]
            border += values[y * width + width - 1]
        }
        border.sort()
        val background = border[border.size / 2]

        val differences = IntArray(values.size) { abs(values[it] - background) }
        val sortedDifferences = differences.clone()
        sortedDifferences.sort()
        val upperContrast = sortedDifferences[(sortedDifferences.size * 0.90f)
            .toInt().coerceIn(0, sortedDifferences.lastIndex)]
        if (upperContrast < 7) return
        val threshold = maxOf(6, (upperContrast * 0.18f).roundToInt())

        var totalPoints = output.sumOf { it.points.size }
        val rowStep = if (height > 190) 2 else 1
        for (y in 1 until height - 1 step rowStep) {
            if (output.size >= MAX_STROKES || totalPoints + 2 > MAX_TOTAL_POINTS) break
            var x = 1
            while (x < width - 1 && output.size < MAX_STROKES && totalPoints + 2 <= MAX_TOTAL_POINTS) {
                while (x < width - 1 && differences[y * width + x] < threshold) x++
                if (x >= width - 1) break
                val start = x
                while (x < width - 1 && differences[y * width + x] >= threshold) x++
                val end = x - 1
                if (end - start >= 1) {
                    output += CustomStroke(
                        points = listOf(
                            StrokePoint(
                                x = start / (width - 1f) * 100f,
                                y = y / (height - 1f) * 100f,
                            ),
                            StrokePoint(
                                x = end / (width - 1f) * 100f,
                                y = y / (height - 1f) * 100f,
                            ),
                        ),
                        colorHex = 0xFF14213D,
                        isUserDrawn = false,
                    )
                    totalPoints += 2
                }
            }
        }
    }

    private fun toGrayscale(bitmap: Bitmap): IntArray {
        val width = bitmap.width
        val height = bitmap.height
        val values = IntArray(width * height)
        var index = 0
        for (y in 0 until height) {
            for (x in 0 until width) {
                val color = bitmap.getPixel(x, y)
                val alpha = Color.alpha(color) / 255f
                // Composite transparency on white so transparent PNG artwork keeps its shape.
                val red = (Color.red(color) * alpha + 255f * (1f - alpha)).toInt()
                val green = (Color.green(color) * alpha + 255f * (1f - alpha)).toInt()
                val blue = (Color.blue(color) * alpha + 255f * (1f - alpha)).toInt()
                values[index++] = (0.299f * red + 0.587f * green + 0.114f * blue).toInt()
            }
        }
        return values
    }

    private fun normalizeContrast(values: IntArray): IntArray {
        val sorted = values.clone()
        sorted.sort()
        if (sorted.isEmpty()) return values.clone()

        // Prefer robust percentiles to avoid letting a few compression/noise pixels dominate.
        val percentileLow = sorted[(sorted.size * 0.01f).toInt().coerceIn(0, sorted.lastIndex)]
        val percentileHigh = sorted[(sorted.size * 0.99f).toInt().coerceIn(0, sorted.lastIndex)]

        // Small drawings can occupy less than 1% of a photograph. In that case the percentiles
        // may both land on the background, so fall back to the true range rather than dropping
        // the faint foreground completely.
        val usePercentiles = percentileHigh - percentileLow >= 8
        val low = if (usePercentiles) percentileLow else sorted.first()
        val high = if (usePercentiles) percentileHigh else sorted.last()
        if (high - low < 4) return values.clone()

        val range = (high - low).toFloat()
        return IntArray(values.size) { index ->
            (((values[index] - low) * 255f) / range).toInt().coerceIn(0, 255)
        }
    }

    /**
     * Combines standard grayscale levels with image-relative levels. The latter are essential
     * for faint pencil scans and photos whose visible details occupy only a narrow luminance band.
     */
    private fun thresholdsFor(values: IntArray): IntArray {
        if (values.isEmpty()) return contourThresholds
        var minValue = 255
        var maxValue = 0
        for (value in values) {
            if (value < minValue) minValue = value
            if (value > maxValue) maxValue = value
        }
        val range = maxValue - minValue
        if (range < 8) return contourThresholds

        val adaptive = floatArrayOf(0.2f, 0.4f, 0.6f, 0.8f).map { fraction ->
            (minValue + range * fraction).roundToInt().coerceIn(1, 254)
        }
        return (contourThresholds.toList() + adaptive)
            .distinct()
            .toIntArray()
    }

    /**
     * Marching-squares isolines retain outer boundaries and useful internal details.
     * Each cell yields zero, one or two short line segments.
     */
    private fun marchingSquares(
        values: IntArray,
        width: Int,
        height: Int,
        threshold: Int,
    ): List<Segment> {
        val segments = ArrayList<Segment>()
        fun value(x: Int, y: Int) = values[y * width + x]
        fun crossing(a: Int, b: Int, ax: Float, ay: Float, bx: Float, by: Float): PointF2 {
            val denominator = (b - a).toFloat()
            val t = if (abs(denominator) < 0.001f) 0.5f
            else ((threshold - a) / denominator).coerceIn(0f, 1f)
            return PointF2(ax + (bx - ax) * t, ay + (by - ay) * t)
        }

        for (y in 0 until height - 1) {
            for (x in 0 until width - 1) {
                val nw = value(x, y)
                val ne = value(x + 1, y)
                val se = value(x + 1, y + 1)
                val sw = value(x, y + 1)
                val top = if ((nw < threshold) != (ne < threshold)) {
                    crossing(nw, ne, x.toFloat(), y.toFloat(), x + 1f, y.toFloat())
                } else null
                val right = if ((ne < threshold) != (se < threshold)) {
                    crossing(ne, se, x + 1f, y.toFloat(), x + 1f, y + 1f)
                } else null
                val bottom = if ((sw < threshold) != (se < threshold)) {
                    crossing(sw, se, x.toFloat(), y + 1f, x + 1f, y + 1f)
                } else null
                val left = if ((nw < threshold) != (sw < threshold)) {
                    crossing(nw, sw, x.toFloat(), y.toFloat(), x.toFloat(), y + 1f)
                } else null

                val crossings = listOfNotNull(top, right, bottom, left)
                when (crossings.size) {
                    2 -> segments += Segment(crossings[0], crossings[1])
                    4 -> {
                        // Resolve saddle cells consistently to avoid random contour breaks.
                        val centerHigh = (nw + ne + se + sw) / 4f >= threshold
                        if ((nw >= threshold) == centerHigh) {
                            segments += Segment(top!!, left!!)
                            segments += Segment(right!!, bottom!!)
                        } else {
                            segments += Segment(top!!, right!!)
                            segments += Segment(bottom!!, left!!)
                        }
                    }
                }
            }
        }
        return segments
    }

    private fun stitchSegments(segments: List<Segment>): List<List<PointF2>> {
        if (segments.isEmpty()) return emptyList()
        val adjacency = HashMap<Long, MutableList<Int>>(segments.size * 2)
        val points = HashMap<Long, PointF2>(segments.size * 2)
        fun addNode(point: PointF2, segmentIndex: Int) {
            val key = pointKey(point)
            points.putIfAbsent(key, point)
            adjacency.getOrPut(key) { ArrayList(2) }.add(segmentIndex)
        }
        segments.forEachIndexed { index, segment ->
            addNode(segment.a, index)
            addNode(segment.b, index)
        }

        val used = BooleanArray(segments.size)
        val output = ArrayList<List<PointF2>>()

        fun walk(startKey: Long, firstSegment: Int): List<PointF2> {
            val path = ArrayList<PointF2>()
            var currentKey = startKey
            var segmentIndex = firstSegment
            var guard = 0
            while (!used[segmentIndex] && guard++ <= segments.size) {
                used[segmentIndex] = true
                val segment = segments[segmentIndex]
                val aKey = pointKey(segment.a)
                val from = if (aKey == currentKey) segment.a else segment.b
                val to = if (aKey == currentKey) segment.b else segment.a
                if (path.isEmpty()) path += from
                path += to
                currentKey = pointKey(to)

                val connected = adjacency[currentKey].orEmpty()
                val candidates = connected.filter { !used[it] }
                // Stop at branch points; each branch is then traced as its own pen movement.
                if (candidates.size != 1 || connected.size != 2) break
                segmentIndex = candidates.first()
            }
            return path
        }

        // Start open paths at endpoints and junctions first, so no branch is swallowed.
        for ((key, connected) in adjacency) {
            if (connected.size == 2) continue
            for (segmentIndex in connected) {
                if (!used[segmentIndex]) {
                    val path = walk(key, segmentIndex)
                    if (path.size >= 2) output += path
                }
            }
        }
        // Remaining components are closed contours.
        for (index in segments.indices) {
            if (used[index]) continue
            val path = walk(pointKey(segments[index].a), index)
            if (path.size >= 2) output += path
        }
        return output
    }

    private fun pointKey(point: PointF2): Long {
        val x = (point.x * 1000f).roundToInt().toLong() and 0xFFFFFFFFL
        val y = (point.y * 1000f).roundToInt().toLong() and 0xFFFFFFFFL
        return (x shl 32) or y
    }

    private fun pathLength(points: List<PointF2>): Float {
        var length = 0f
        for (index in 1 until points.size) {
            length += hypot(
                points[index].x - points[index - 1].x,
                points[index].y - points[index - 1].y,
            )
        }
        return length
    }

    private fun simplify(points: List<PointF2>, tolerance: Float): List<PointF2> {
        if (points.size <= 2) return points
        val keep = BooleanArray(points.size)
        keep[0] = true
        keep[points.lastIndex] = true
        val stack = ArrayDeque<Pair<Int, Int>>()
        stack.addLast(0 to points.lastIndex)
        val squaredTolerance = tolerance * tolerance

        while (stack.isNotEmpty()) {
            val (first, last) = stack.removeLast()
            if (last - first <= 1) continue
            val a = points[first]
            val b = points[last]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val lengthSquared = dx * dx + dy * dy
            var bestDistance = -1f
            var bestIndex = -1
            for (index in first + 1 until last) {
                val p = points[index]
                val t = if (lengthSquared < 0.0001f) 0f
                else (((p.x - a.x) * dx + (p.y - a.y) * dy) / lengthSquared).coerceIn(0f, 1f)
                val px = a.x + t * dx
                val py = a.y + t * dy
                val ex = p.x - px
                val ey = p.y - py
                val distance = ex * ex + ey * ey
                if (distance > bestDistance) {
                    bestDistance = distance
                    bestIndex = index
                }
            }
            if (bestDistance > squaredTolerance && bestIndex > first) {
                keep[bestIndex] = true
                stack.addLast(first to bestIndex)
                stack.addLast(bestIndex to last)
            }
        }
        return points.filterIndexed { index, _ -> keep[index] }
    }
}
