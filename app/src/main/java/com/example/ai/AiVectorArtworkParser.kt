package com.example.ai

import com.example.model.CustomStroke
import com.example.model.StrokePoint
import org.json.JSONObject

private const val MAX_AI_VECTOR_STROKES = 24
private const val MAX_AI_VECTOR_POINTS = 800
private const val MAX_AI_POINTS_PER_STROKE = 80
private const val DEFAULT_AI_VECTOR_COLOR = 0xFF14213D

internal fun parseAiVectorArtwork(rawJson: String, kind: AiVisualKind): AiVectorArtwork {
    val start = rawJson.indexOf('{')
    val end = rawJson.lastIndexOf('}')
    require(start >= 0 && end > start) { "لم يرجع الذكاء الاصطناعي بنية رسم قابلة للتحرير." }
    val root = JSONObject(rawJson.substring(start, end + 1))
    val title = root.optString("title", kind.labelAr).trim().take(100).ifBlank { kind.labelAr }
    val strokesJson = root.optJSONArray("strokes")
        ?: throw IllegalArgumentException("ملف الرسم لا يحتوي على مسارات.")
    require(strokesJson.length() in 1..MAX_AI_VECTOR_STROKES) { "عدد مسارات الرسم خارج الحدود." }

    var totalPoints = 0
    val strokes = ArrayList<CustomStroke>(strokesJson.length())
    for (strokeIndex in 0 until strokesJson.length()) {
        val strokeJson = strokesJson.optJSONObject(strokeIndex) ?: continue
        val pointsJson = strokeJson.optJSONArray("points") ?: continue
        if (pointsJson.length() !in 2..MAX_AI_POINTS_PER_STROKE) continue
        totalPoints += pointsJson.length()
        require(totalPoints <= MAX_AI_VECTOR_POINTS) { "الرسم الناتج كبير جداً." }

        val points = ArrayList<StrokePoint>(pointsJson.length())
        for (pointIndex in 0 until pointsJson.length()) {
            val point = pointsJson.optJSONObject(pointIndex) ?: continue
            val x = point.optDouble("x", Double.NaN)
            val y = point.optDouble("y", Double.NaN)
            if (x.isFinite() && y.isFinite()) {
                points += StrokePoint(x.toFloat().coerceIn(0f, 100f), y.toFloat().coerceIn(0f, 100f))
            }
        }
        if (points.size < 2) continue
        val color = strokeJson.optLong("colorHex", DEFAULT_AI_VECTOR_COLOR.toLong())
            .let { value ->
                val argb = if (value in 0..0xFFFFFF) value or 0xFF000000L else value
                // Store ARGB as a sign-extended 32-bit value, matching Android Color Int semantics.
                argb.toInt().toLong()
            }
        strokes += CustomStroke(points = points, colorHex = color, isUserDrawn = false)
    }
    require(strokes.isNotEmpty()) { "تعذر استخراج مسارات صالحة من الرسم الناتج." }
    return AiVectorArtwork(title = title, strokes = strokes)
}
