package com.example.ai

import android.util.Log
import com.example.drawing.SketchLibrary
import com.example.model.BoardFontStyle
import com.example.model.BoardTheme
import com.example.model.CustomStroke
import com.example.model.SketchAccent
import com.example.model.StrokePoint
import com.example.model.WhiteboardProject
import com.example.model.WhiteboardScene
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "StoryboardAiGenerator"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class StoryboardAiGenerator {

    private val availableSketchIds: List<String> = SketchLibrary.allSketchIds()

    private val accentIds: List<String> = SketchAccent.entries.map { it.id }

    private val systemPrompt = content {
        text(
            """
            You are an expert educational whiteboard animation director (like VideoScribe).
            Turn the user's educational text or topic into a vivid, crystal-clear multi-scene whiteboard storyboard in the SAME language as the user's input (Arabic by default if Arabic text is provided).
            Rules:
            - Keep each scene title punchy and short (2 to 5 words) so it fits cleanly beside a hand-drawn illustration.
            - Keep each scene explanation crisp, educational, and easy to read on a whiteboard (1 to 2 clear sentences, max ~130 chars).
            - Write a natural, warm teacher narration script (2 short sentences) suitable for voiceover reading aloud.
            - Provide 2 to 3 very short bullet keyPoints (each 2 to 5 words).
            - Pick the best matching sketchId from the allowed enumeration for each scene. Vary sketchIds across scenes so every scene looks visually distinct.
            - Pick a harmonious accent color from the allowed enumeration.
            - Set durationSeconds between 6 and 10 depending on text density.
            - Optionally include 1 to 2 extra simple geometric decorative strokes in customStrokes (e.g. a small curved underline or highlight arrow) with normalized x,y points from 0 to 100 ONLY if it enhances clarity; otherwise leave customStrokes empty.
            """.trimIndent()
        )
    }

    private val storyboardSchema = Schema.obj(
        properties = mapOf(
            "projectTitle" to Schema.string(description = "Short compelling title for the educational video"),
            "summary" to Schema.string(description = "One-sentence summary of what the video teaches"),
            "scenes" to Schema.array(
                description = "Ordered list of animated whiteboard scenes",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short punchy whiteboard heading (2-5 words)"),
                        "explanation" to Schema.string(description = "Concise clear explanation written by hand on the whiteboard"),
                        "narration" to Schema.string(description = "Natural teacher voiceover script for this scene"),
                        "sketchId" to Schema.enumeration(
                            values = availableSketchIds,
                            description = "Best matching hand-drawn vector illustration id"
                        ),
                        "accent" to Schema.enumeration(
                            values = accentIds,
                            description = "Marker accent color for this scene"
                        ),
                        "keyPoints" to Schema.array(
                            items = Schema.string(),
                            description = "2 to 3 short bullet takeaways"
                        ),
                        "durationSeconds" to Schema.integer(description = "Scene playback duration in seconds (6-10)"),
                        "customStrokes" to Schema.array(
                            description = "Optional extra simple polyline strokes in 0..100 coordinates",
                            items = Schema.obj(
                                properties = mapOf(
                                    "points" to Schema.array(
                                        items = Schema.obj(
                                            properties = mapOf(
                                                "x" to Schema.double(description = "X coordinate 0..100"),
                                                "y" to Schema.double(description = "Y coordinate 0..100"),
                                            )
                                        )
                                    )
                                )
                            )
                        )
                    ),
                    optionalProperties = listOf("customStrokes")
                )
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = storyboardSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateStoryboard(
        sourceText: String,
        targetScenes: Int,
        boardTheme: BoardTheme,
        fontStyle: BoardFontStyle,
        showHand: Boolean,
        enableVoice: Boolean,
        onStatusUpdate: (String, String) -> Unit,
    ): WhiteboardProject {
        val clampedScenes = targetScenes.coerceIn(2, 8)
        val prompt = buildString {
            appendLine("Create exactly $clampedScenes educational whiteboard animation scenes from the following text/topic.")
            appendLine("User input:")
            appendLine(sourceText.trim())
        }

        val jsonText = runWithFallback { model ->
            val isFallback = model === fallbackModel
            onStatusUpdate(
                if (isFallback) "جاري المحاولة بالنموذج السريع..." else "جاري تحليل النص ورسم المشاهد...",
                ""
            )
            val buffer = StringBuilder()
            var lastChunkEmit = 0L
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    val now = System.currentTimeMillis()
                    if (now - lastChunkEmit > 160L) {
                        lastChunkEmit = now
                        onStatusUpdate("جاري صياغة المشاهد والرسومات بالذكاء الاصطناعي...", "${buffer.length} حرف تم إنشاؤها")
                    }
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("لم يرجع النموذج أي محتوى، يرجى المحاولة مرة أخرى.")
        }

        val root = JSONObject(jsonText)
        val projectTitle = root.optString("projectTitle").ifBlank {
            sourceText.trim().take(36)
        }
        val summary = root.optString("summary", "")
        val scenesArr = root.getJSONArray("scenes")

        val scenes = (0 until scenesArr.length()).map { idx ->
            val obj = scenesArr.getJSONObject(idx)
            val kpArr = obj.optJSONArray("keyPoints")
            val keyPoints = buildList {
                if (kpArr != null) {
                    for (k in 0 until kpArr.length()) {
                        val item = kpArr.optString(k).trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }.take(3)

            val accent = SketchAccent.fromId(obj.optString("accent", "navy"))
            val strokesArr = obj.optJSONArray("customStrokes")
            val customStrokes = buildList {
                if (strokesArr != null) {
                    for (s in 0 until strokesArr.length()) {
                        val sObj = strokesArr.optJSONObject(s) ?: continue
                        val ptsArr = sObj.optJSONArray("points") ?: continue
                        val pts = buildList {
                            for (p in 0 until ptsArr.length()) {
                                val ptObj = ptsArr.optJSONObject(p) ?: continue
                                val x = ptObj.optDouble("x", Double.NaN)
                                val y = ptObj.optDouble("y", Double.NaN)
                                if (!x.isNaN() && !y.isNaN()) {
                                    add(StrokePoint(x.toFloat().coerceIn(2f, 98f), y.toFloat().coerceIn(2f, 98f)))
                                }
                            }
                        }
                        if (pts.size >= 2) {
                            add(CustomStroke(points = pts, colorHex = accent.colorHex, isUserDrawn = false))
                        }
                    }
                }
            }

            val sketchIdRaw = obj.optString("sketchId", "lightbulb")
            val sketchId = if (SketchLibrary.contains(sketchIdRaw)) sketchIdRaw else "lightbulb"

            val title = obj.optString("title", "مشهد ${idx + 1}").trim()
            val explanation = obj.optString("explanation", "").trim()
            val narration = obj.optString("narration", explanation).trim().ifBlank { "$title. $explanation" }

            WhiteboardScene(
                title = title,
                explanation = explanation,
                narration = narration,
                sketchId = sketchId,
                keyPoints = keyPoints,
                durationSeconds = obj.optInt("durationSeconds", 7).coerceIn(5, 12),
                accent = accent,
                customStrokes = customStrokes,
            )
        }

        if (scenes.isEmpty()) {
            throw IllegalStateException("تعذر إنشاء المشاهد من النص المدخل.")
        }

        return WhiteboardProject(
            title = projectTitle,
            sourceText = sourceText.trim(),
            summary = summary,
            boardTheme = boardTheme,
            fontStyle = fontStyle,
            showHand = showHand,
            enableVoice = enableVoice,
            scenes = scenes,
        )
    }

    companion object {
        /**
         * Deterministic non-AI splitter so users can turn their own verbatim script
         * directly into animated hand-drawn whiteboard scenes immediately.
         */
        fun splitTextLocally(
            sourceText: String,
            boardTheme: BoardTheme,
            fontStyle: BoardFontStyle,
            showHand: Boolean,
            enableVoice: Boolean,
        ): WhiteboardProject {
            val cleaned = sourceText.trim()
            val rawParts = cleaned
                .split(Regex("[\n؟!؛.]+"))
                .map { it.trim() }
                .filter { it.length >= 4 }

            val chunks = if (rawParts.size <= 1) {
                val words = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
                if (words.size <= 10) listOf(cleaned)
                else words.chunked(12).map { it.joinToString(" ") }
            } else {
                rawParts
            }.take(8)

            val accents = SketchAccent.entries
            val scenes = chunks.mapIndexed { idx, chunk ->
                val words = chunk.split(Regex("\\s+")).filter { it.isNotBlank() }
                val title = words.take(4).joinToString(" ").ifBlank { "المشهد ${idx + 1}" }
                val sketchId = SketchLibrary.suggestSketchForText(chunk, fallbackIndex = idx)
                val accent = accents[idx % accents.size]
                val duration = (chunk.length / 18 + 5).coerceIn(5, 11)
                WhiteboardScene(
                    title = title,
                    explanation = chunk,
                    narration = chunk,
                    sketchId = sketchId,
                    keyPoints = emptyList(),
                    durationSeconds = duration,
                    accent = accent,
                )
            }

            val projectTitle = chunks.firstOrNull()?.split(Regex("\\s+"))?.take(5)?.joinToString(" ")
                ?: "مشروع سبورة جديد"

            return WhiteboardProject(
                title = projectTitle,
                sourceText = cleaned,
                summary = "تم تقسيم النص مباشرة إلى ${scenes.size} مشاهد متسلسلة.",
                boardTheme = boardTheme,
                fontStyle = fontStyle,
                showHand = showHand,
                enableVoice = enableVoice,
                scenes = scenes,
            )
        }
    }
}
