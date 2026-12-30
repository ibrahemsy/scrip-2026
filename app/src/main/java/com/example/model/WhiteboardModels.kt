package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class BoardTheme(val id: String, val labelAr: String) {
    WHITEBOARD("whiteboard", "سبورة بيضاء"),
    CHALKBOARD("chalkboard", "سبورة خضراء"),
    NOTEBOOK("notebook", "دفتر مسطّر"),
    BLUEPRINT("blueprint", "مخطط أزرق");

    companion object {
        fun fromId(id: String): BoardTheme = entries.firstOrNull { it.id == id } ?: WHITEBOARD
    }
}

enum class BoardFontStyle(val id: String, val labelAr: String) {
    CAIRO("cairo", "خط القاهرة"),
    READEX("readex", "خط ريديكس"),
    AMIRI("amiri", "خط أميري");

    companion object {
        fun fromId(id: String): BoardFontStyle = entries.firstOrNull { it.id == id } ?: CAIRO
    }
}

enum class SketchAccent(val id: String, val labelAr: String, val colorHex: Long) {
    NAVY("navy", "كحلي", 0xFF14213D),
    TEAL("teal", "تركوازي", 0xFF0F766E),
    AMBER("amber", "كهرماني", 0xFFD97706),
    CORAL("coral", "مرجاني", 0xFFDC4C3E),
    INDIGO("indigo", "نيلي", 0xFF4338CA),
    EMERALD("emerald", "زمردي", 0xFF047857);

    companion object {
        fun fromId(id: String): SketchAccent = entries.firstOrNull { it.id == id } ?: NAVY
    }
}

data class StrokePoint(val x: Float, val y: Float)

/** A polyline stroke normalized to a 0f..100f square coordinate box. */
data class CustomStroke(
    val points: List<StrokePoint>,
    val colorHex: Long = 0xFF14213D,
    val isUserDrawn: Boolean = false,
)

data class WhiteboardScene(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val explanation: String,
    val narration: String,
    val sketchId: String = "lightbulb",
    val keyPoints: List<String> = emptyList(),
    val durationSeconds: Int = 7,
    val accent: SketchAccent = SketchAccent.NAVY,
    val customStrokes: List<CustomStroke> = emptyList(),
)

data class WhiteboardProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val sourceText: String,
    val summary: String = "",
    val boardTheme: BoardTheme = BoardTheme.WHITEBOARD,
    val fontStyle: BoardFontStyle = BoardFontStyle.CAIRO,
    val showHand: Boolean = true,
    val enableVoice: Boolean = true,
    val scenes: List<WhiteboardScene> = emptyList(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val totalDurationSeconds: Int
        get() = scenes.sumOf { it.durationSeconds.coerceAtLeast(3) }
}

sealed interface GenerationState {
    data object Idle : GenerationState
    data class Generating(val statusText: String, val streamedPreview: String = "") : GenerationState
    data class Error(val message: String) : GenerationState
}

sealed interface ExportState {
    data object Idle : ExportState
    data class Exporting(
        val progress: Float,
        val sceneIndex: Int,
        val totalScenes: Int,
        val statusLabel: String = "",
    ) : ExportState
    data class Success(
        val uriString: String,
        val displayName: String,
        val hasAudio: Boolean = false,
        val fileSizeBytes: Long = 0L,
        val durationMs: Long = 0L,
        val codecLabel: String = "H.264",
    ) : ExportState
    data class Error(val message: String) : ExportState
}

enum class AppDestination(val route: String, val labelAr: String) {
    CREATE("create", "إنشاء"),
    STUDIO("studio", "الاستوديو"),
    LABS("labs", "المختبرات"),
    SKETCHES("sketches", "الرسومات"),
    PRESENTATIONS("presentations", "العروض"),
    MEDIA_LIBRARY("media_library", "مكتبة الوسائط"),
    CREATIVE_LIBRARY("creative_library", "المكتبة الإبداعية"),
    PROJECTS("projects", "مشاريعي"),
}

object ProjectJsonCodec {
    fun encodeScenes(scenes: List<WhiteboardScene>): String {
        val arr = JSONArray()
        for (scene in scenes) {
            val obj = JSONObject().apply {
                put("id", scene.id)
                put("title", scene.title)
                put("explanation", scene.explanation)
                put("narration", scene.narration)
                put("sketchId", scene.sketchId)
                put("durationSeconds", scene.durationSeconds)
                put("accent", scene.accent.id)
                put("keyPoints", JSONArray(scene.keyPoints))
                val strokesArr = JSONArray()
                for (stroke in scene.customStrokes) {
                    val sObj = JSONObject().apply {
                        put("colorHex", stroke.colorHex)
                        put("isUserDrawn", stroke.isUserDrawn)
                        val pts = JSONArray()
                        for (p in stroke.points) {
                            pts.put(JSONArray().put(p.x.toDouble()).put(p.y.toDouble()))
                        }
                        put("points", pts)
                    }
                    strokesArr.put(sObj)
                }
                put("customStrokes", strokesArr)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeScenes(json: String): List<WhiteboardScene> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val kpArr = obj.optJSONArray("keyPoints") ?: JSONArray()
                val keyPoints = (0 until kpArr.length()).map { kpArr.optString(it) }.filter { it.isNotBlank() }
                val strokesArr = obj.optJSONArray("customStrokes") ?: JSONArray()
                val strokes = (0 until strokesArr.length()).mapNotNull { si ->
                    val sObj = strokesArr.optJSONObject(si) ?: return@mapNotNull null
                    val ptsArr = sObj.optJSONArray("points") ?: return@mapNotNull null
                    val points = (0 until ptsArr.length()).mapNotNull { pi ->
                        val pair = ptsArr.optJSONArray(pi) ?: return@mapNotNull null
                        if (pair.length() < 2) null else StrokePoint(
                            pair.optDouble(0).toFloat().coerceIn(0f, 100f),
                            pair.optDouble(1).toFloat().coerceIn(0f, 100f),
                        )
                    }
                    if (points.size < 2) null else CustomStroke(
                        points = points,
                        colorHex = sObj.optLong("colorHex", 0xFF14213D),
                        isUserDrawn = sObj.optBoolean("isUserDrawn", false),
                    )
                }
                WhiteboardScene(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", "مشهد جديد"),
                    explanation = obj.optString("explanation", ""),
                    narration = obj.optString("narration", ""),
                    sketchId = obj.optString("sketchId", "lightbulb"),
                    keyPoints = keyPoints,
                    durationSeconds = obj.optInt("durationSeconds", 7).coerceIn(3, 18),
                    accent = SketchAccent.fromId(obj.optString("accent", "navy")),
                    customStrokes = strokes,
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
