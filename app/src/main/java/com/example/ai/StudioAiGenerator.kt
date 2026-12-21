package com.example.ai

import android.util.Log
import com.example.drawing.SketchLibrary
import com.example.model.AppLanguage
import com.example.model.AspectRatioPreset
import com.example.model.BoardFontStyle
import com.example.model.BoardTheme
import com.example.model.CustomStroke
import com.example.model.HandStyle
import com.example.model.SketchAccent
import com.example.model.StrokePoint
import com.example.model.StudioProject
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

private const val TAG = "StudioAiGenerator"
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

class StudioAiGenerator {

    private val availableSketchIds: List<String> = SketchLibrary.allSketchIds()
    private val accentIds: List<String> = SketchAccent.entries.map { it.id }

    private val systemPrompt = content {
        text(
            """
            You are an expert educational whiteboard animation director for Academiyat Video Studio.
            Convert the user's lesson, script, or topic into a structured, editable multi-scene Whiteboard Animation project.
            Match the language requested (Arabic, English, or Turkish).
            For each scene:
            - Keep title short and punchy (2 to 5 words).
            - Keep explanation concise (1 to 2 crisp sentences).
            - Provide natural teacher narration voiceover text.
            - Provide 2 to 3 concise keyPoints bullets.
            - Choose a fitting, varied sketchId from the enum.
            - Choose a harmonious accent color.
            - Set durationSeconds between 6 and 11.
            - Set zoomEffect=true on alternating key scenes for subtle dynamic camera zoom.
            """.trimIndent()
        )
    }

    private val projectSchema = Schema.obj(
        properties = mapOf(
            "projectTitle" to Schema.string(description = "Short compelling video title"),
            "summary" to Schema.string(description = "One-sentence lesson summary"),
            "scenes" to Schema.array(
                description = "Ordered whiteboard animation scenes",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short punchy headline (2-5 words)"),
                        "explanation" to Schema.string(description = "Clear whiteboard explanation"),
                        "narration" to Schema.string(description = "Teacher voiceover narration"),
                        "sketchId" to Schema.enumeration(values = availableSketchIds),
                        "accent" to Schema.enumeration(values = accentIds),
                        "keyPoints" to Schema.array(items = Schema.string()),
                        "durationSeconds" to Schema.integer(description = "6 to 11 seconds"),
                        "zoomEffect" to Schema.boolean(description = "Whether camera gently zooms in"),
                        "customStrokes" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "points" to Schema.array(
                                        items = Schema.obj(
                                            properties = mapOf(
                                                "x" to Schema.double(),
                                                "y" to Schema.double(),
                                            )
                                        )
                                    )
                                )
                            )
                        )
                    ),
                    optionalProperties = listOf("customStrokes", "zoomEffect"),
                )
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = projectSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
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

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) || TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateStudioProject(
        sourceText: String,
        targetScenes: Int,
        language: AppLanguage,
        aspectRatio: AspectRatioPreset,
        boardTheme: BoardTheme,
        fontStyle: BoardFontStyle,
        handStyle: HandStyle,
        enableVoice: Boolean,
        onStatus: (String, String) -> Unit,
    ): StudioProject {
        val count = targetScenes.coerceIn(2, 8)
        val prompt = buildString {
            appendLine("Language: ${language.label} (${language.code})")
            appendLine("Generate exactly $count educational whiteboard scenes for this topic/script:")
            appendLine(sourceText.trim())
        }

        val jsonText = runWithFallback { model ->
            onStatus(
                if (model === fallbackModel) "جاري المحاولة بالنموذج السريع..." else "جاري كتابة السيناريو وتوزيع المشاهد...",
                ""
            )
            val sb = StringBuilder()
            var lastEmit = 0L
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    val now = System.currentTimeMillis()
                    if (now - lastEmit > 160L) {
                        lastEmit = now
                        onStatus("جاري بناء الطبقات والرسومات والخط الزمني...", "${sb.length} حرف")
                    }
                }
            }
            sb.toString()
        }

        if (jsonText.isBlank()) throw IllegalStateException("لم يرجع النموذج أي محتوى.")

        val root = JSONObject(jsonText)
        val title = root.optString("projectTitle").ifBlank { sourceText.trim().take(36) }
        val summary = root.optString("summary", "")
        val scenesArr = root.getJSONArray("scenes")

        val scenes = (0 until scenesArr.length()).map { idx ->
            val obj = scenesArr.getJSONObject(idx)
            val kpArr = obj.optJSONArray("keyPoints")
            val keyPoints = buildList {
                if (kpArr != null) {
                    for (k in 0 until kpArr.length()) {
                        val s = kpArr.optString(k).trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }.take(3)
            val accent = SketchAccent.fromId(obj.optString("accent", "navy"))
            val sketchRaw = obj.optString("sketchId", "lightbulb")
            val sketchId = if (SketchLibrary.contains(sketchRaw)) sketchRaw else "lightbulb"

            val customArr = obj.optJSONArray("customStrokes")
            val customStrokes = buildList {
                if (customArr != null) {
                    for (si in 0 until customArr.length()) {
                        val sObj = customArr.optJSONObject(si) ?: continue
                        val ptsArr = sObj.optJSONArray("points") ?: continue
                        val pts = buildList {
                            for (pi in 0 until ptsArr.length()) {
                                val pObj = ptsArr.optJSONObject(pi) ?: continue
                                val x = pObj.optDouble("x", Double.NaN)
                                val y = pObj.optDouble("y", Double.NaN)
                                if (!x.isNaN() && !y.isNaN()) {
                                    add(StrokePoint(x.toFloat().coerceIn(2f, 98f), y.toFloat().coerceIn(2f, 98f)))
                                }
                            }
                        }
                        if (pts.size >= 2) add(CustomStroke(pts, accent.colorHex, isUserDrawn = false))
                    }
                }
            }

            StudioProject.buildEducationalScene(
                title = obj.optString("title", "مشهد ${idx + 1}").trim(),
                explanation = obj.optString("explanation", "").trim(),
                narration = obj.optString("narration", "").trim(),
                sketchId = sketchId,
                keyPoints = keyPoints,
                accent = accent,
                durationSec = obj.optInt("durationSeconds", 8).coerceIn(5, 14).toFloat(),
                customStrokes = customStrokes,
                zoomEffect = obj.optBoolean("zoomEffect", idx % 2 == 0),
            )
        }

        return StudioProject(
            title = title,
            description = summary,
            language = language,
            aspectRatio = aspectRatio,
            boardTheme = boardTheme,
            fontStyle = fontStyle,
            handStyle = handStyle,
            enableVoice = enableVoice,
            scenes = scenes,
        )
    }

    companion object {
        fun splitLocally(
            sourceText: String,
            language: AppLanguage,
            aspectRatio: AspectRatioPreset,
            boardTheme: BoardTheme,
            fontStyle: BoardFontStyle,
            handStyle: HandStyle,
            enableVoice: Boolean,
        ): StudioProject {
            val cleaned = sourceText.trim()
            val parts = cleaned.split(Regex("[\n؟!؛.]+")).map { it.trim() }.filter { it.length >= 3 }
            val chunks = if (parts.size <= 1) {
                val words = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
                if (words.size <= 12) listOf(cleaned) else words.chunked(12).map { it.joinToString(" ") }
            } else parts
            val accents = SketchAccent.entries
            val scenes = chunks.take(10).mapIndexed { idx, chunk ->
                val title = chunk.split(Regex("\\s+")).take(4).joinToString(" ").ifBlank { "مشهد ${idx + 1}" }
                StudioProject.buildEducationalScene(
                    title = title,
                    explanation = chunk,
                    narration = chunk,
                    sketchId = SketchLibrary.suggestSketchForText(chunk, idx),
                    keyPoints = emptyList(),
                    accent = accents[idx % accents.size],
                    durationSec = (chunk.length / 16f + 5f).coerceIn(5f, 12f),
                    zoomEffect = idx % 2 == 0,
                )
            }
            return StudioProject(
                title = chunks.firstOrNull()?.split(Regex("\\s+"))?.take(5)?.joinToString(" ") ?: "مشروع جديد",
                description = "مشروع مقسّم مباشرة من النص المدخل",
                language = language,
                aspectRatio = aspectRatio,
                boardTheme = boardTheme,
                fontStyle = fontStyle,
                handStyle = handStyle,
                enableVoice = enableVoice,
                scenes = scenes,
            )
        }
    }
}
