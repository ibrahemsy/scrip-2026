package com.example.ai

import android.util.Log
import android.graphics.Bitmap
import com.example.drawing.SketchLibrary
import com.example.model.AppLanguage
import com.example.model.AspectRatioPreset
import com.example.model.BoardFontStyle
import com.example.model.BoardTheme
import com.example.model.CustomStroke
import com.example.model.ContentWorkflowProfile
import com.example.model.ContentPurpose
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
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ResponseModality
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
import org.json.JSONArray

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

    private val vectorArtworkSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short Arabic or requested-language asset title"),
            "strokes" to Schema.array(
                description = "Editable vector strokes on a normalized 0..100 canvas",
                items = Schema.obj(
                    properties = mapOf(
                        "colorHex" to Schema.integer(description = "ARGB color as a signed 32-bit integer"),
                        "points" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "x" to Schema.double(),
                                    "y" to Schema.double(),
                                )
                            )
                        ),
                    )
                )
            ),
        )
    )

    private val vectorArtworkModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = vectorArtworkSchema
                maxOutputTokens = 4096
            },
        )
    }

    private val imageArtworkModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-3",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            },
        )
    }


    private val systemPrompt = content {
        text(
            """
            You are an expert educational whiteboard animation director for Academiyat Video Studio.
            Convert the user's brief into a structured, editable multi-scene content-production project. The purpose may be educational, marketing, brand storytelling, product demo, social media, or general.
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
            - For every scene, write a practical visualPrompt, a provider-ready videoGenerationPrompt, and an audioDirection. These are production instructions, not claims that media has already been generated.
            """.trimIndent()
        )
    }

    private val projectSchema = Schema.obj(
        properties = mapOf(
            "projectTitle" to Schema.string(description = "Short compelling video title"),
            "summary" to Schema.string(description = "One-sentence lesson summary"),
            "references" to Schema.array(
                description = "Authoritative scientific/educational references",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "authorOrSource" to Schema.string(),
                    )
                )
            ),
            "quiz" to Schema.array(
                description = "2 to 3 multiple-choice questions to verify understanding",
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(),
                        "options" to Schema.array(items = Schema.string()),
                        "correctIndex" to Schema.integer(description = "0-based index"),
                        "explanation" to Schema.string(),
                    )
                )
            ),
            "scenes" to Schema.array(
                description = "Ordered whiteboard animation scenes",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short punchy headline (2-5 words)"),
                        "explanation" to Schema.string(description = "Clear whiteboard explanation"),
                        "narration" to Schema.string(description = "Teacher voiceover narration"),
                        "visualPrompt" to Schema.string(description = "Detailed visual direction for a still image or b-roll shot"),
                        "videoGenerationPrompt" to Schema.string(description = "Provider-ready text-to-video prompt with subject, action, camera, lighting and composition"),
                        "audioDirection" to Schema.string(description = "Music, ambience and sound-effect direction for the scene"),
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
        ),
        optionalProperties = listOf("references", "quiz"),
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

    private val explainerPrimary: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 1200
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content {
                text("You are an expert multidisciplinary educator for Academiyat Studio. Explain clearly in the requested language with concrete steps, formulas if relevant, and safety caveats for medical/repair topics.")
            },
        )
    }

    private val explainerFallback: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 1200
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = content {
                text("You are an expert multidisciplinary educator for Academiyat Studio. Explain clearly in the requested language with concrete steps, formulas if relevant, and safety caveats for medical/repair topics.")
            },
        )
    }


    suspend fun generateVectorArtwork(
        userPrompt: String,
        kind: AiVisualKind,
    ): AiVectorArtwork {
        val prompt = buildString {
            appendLine("Create an original editable vector asset for a video editor.")
            appendLine("Output language for the title: Arabic unless the user asks otherwise.")
            appendLine("Asset type: ${kind.labelAr}.")
            appendLine("Use a normalized 100 by 100 coordinate space. Keep all x/y values between 0 and 100.")
            appendLine("Return JSON only, matching the response schema. Use 1 to 24 strokes, 2 to 80 points per stroke, and no more than 800 points overall.")
            appendLine("Use clear, balanced paths that remain recognizable when displayed small. Use a limited harmonious palette.")
            if (kind == AiVisualKind.SHAPE) {
                appendLine("Design a crisp geometric or decorative shape. Close the main outline by repeating its first point at the end.")
            } else {
                appendLine("Design a coherent illustration or diagram with separate meaningful strokes, suitable for educational or marketing video.")
            }
            appendLine("Do not include text as vector paths. Put a short name in the title field.")
            appendLine("User design brief: ${userPrompt.trim()}")
        }
        val response = withTimeout(75_000L) { vectorArtworkModel.generateContent(prompt) }
        return parseAiVectorArtwork(response.text.orEmpty(), kind)
    }


    suspend fun reviseVectorArtwork(existing: AiVectorArtwork, kind: AiVisualKind, instructions: String): AiVectorArtwork {
        val existingJson = JSONObject().apply {
            put("title", existing.title)
            put("strokes", JSONArray().apply {
                existing.strokes.forEach { stroke ->
                    put(JSONObject().apply {
                        put("colorHex", stroke.colorHex.toInt())
                        put("points", JSONArray().apply {
                            stroke.points.forEach { point ->
                                put(JSONObject().apply { put("x", point.x.toDouble()); put("y", point.y.toDouble()) })
                            }
                        })
                    })
                }
            })
        }
        val prompt = buildString {
            appendLine("Edit this existing vector illustration for a video editor and return the complete revised JSON matching the response schema.")
            appendLine("Preserve all visual details the user did not ask to change. Do not start over unless explicitly requested.")
            appendLine("Keep coordinates on the normalized 0..100 canvas. Original type: ${kind.labelAr}.")
            appendLine("Current vector data:")
            appendLine(existingJson.toString())
            appendLine("Requested changes:")
            appendLine(instructions.trim())
            appendLine("Return the full updated vector, not a delta.")
        }
        val response = withTimeout(90_000L) { vectorArtworkModel.generateContent(prompt) }
        return parseAiVectorArtwork(response.text.orEmpty(), kind)
    }

    suspend fun generateRasterImage(userPrompt: String): Bitmap {
        val prompt = """
            Generate one original, high-quality image asset for direct use inside a video timeline.
            Follow the user's brief precisely. Compose the subject clearly, with clean edges and a professional visual hierarchy.
            Do not create a poster mockup, app screenshot, frame, watermark, signature, or unrelated typography.
            Leave useful visual breathing room around the subject. Prefer a 16:9 composition suitable for video.
            User design brief:
            ${userPrompt.trim()}
        """.trimIndent()
        val response = withTimeout(150_000L) { imageArtworkModel.generateContent(prompt) }
        return response.candidates.firstOrNull()
            ?.content
            ?.parts
            ?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
            ?.image
            ?: throw IllegalStateException("لم يرجع نموذج الصور ملف صورة. أعد المحاولة أو عدّل الوصف.")
    }


    suspend fun editRasterImage(original: Bitmap, instructions: String): Bitmap {
        val prompt = content {
            image(original)
            text(
                """
                Edit the supplied image according to the user's requested changes. This is an iterative edit of the same artwork, not an unrelated new image.
                Preserve the original subject, composition, identity, camera angle and details not requested to change.
                Apply only the requested edits. Keep the result clean and professional for a video timeline.
                Do not add a watermark, signature, border, mockup or unrelated text.
                User's requested changes:
                ${instructions.trim()}
                """.trimIndent()
            )
        }
        val response = withTimeout(150_000L) { imageArtworkModel.generateContent(prompt) }
        return response.candidates.firstOrNull()?.content?.parts?.filterIsInstance<ImagePart>()?.firstOrNull()?.image
            ?: throw IllegalStateException("لم يُرجع نموذج الصور نسخة معدّلة. احتُفظ بالتصميم السابق.")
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

    suspend fun explainConcept(
        topic: String,
        domain: com.example.model.StudioDomain,
        levelAr: String,
        language: AppLanguage,
    ): String {
        val prompt = """
            Language: ${language.label}
            Domain: ${domain.labelEn} (${domain.labelAr})
            Depth Level: $levelAr
            Explain concisely: $topic
        """.trimIndent()
        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) { explainerPrimary.generateContent(prompt).text.orEmpty() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e !is TimeoutCancellationException && !isTransientFailure(e)) throw e
            withTimeout(FALLBACK_TIMEOUT_MS) { explainerFallback.generateContent(prompt).text.orEmpty() }
        }
    }

    suspend fun generateStudioProject(
        sourceText: String,
        targetScenes: Int,
        domain: com.example.model.StudioDomain = com.example.model.StudioDomain.GENERAL,
        language: AppLanguage,
        aspectRatio: AspectRatioPreset,
        boardTheme: BoardTheme,
        fontStyle: BoardFontStyle,
        handStyle: HandStyle,
        enableVoice: Boolean,
        contentProfile: ContentWorkflowProfile = ContentWorkflowProfile(),
        onStatus: (String, String) -> Unit,
    ): StudioProject {
        val count = targetScenes.coerceIn(2, 8)
        val prompt = buildString {
            appendLine("Output language: " + language.label + " (" + language.code + ")")
            appendLine("Domain / specialty: " + domain.labelEn + " (" + domain.labelAr + ")")
            appendLine("Content purpose: " + contentProfile.purpose.labelEn)
            appendLine("Publishing platform: " + contentProfile.platform.labelAr)
            appendLine("Creative tone: " + contentProfile.tone.labelAr)
            appendLine("Target audience: " + contentProfile.audience.ifBlank { "Choose the most relevant audience from the brief" })
            appendLine("Brand name: " + contentProfile.brandName.ifBlank { "not specified" })
            appendLine("Brand guidelines: " + contentProfile.brandGuidelines.ifBlank { "use a clean consistent visual identity" })
            appendLine("Call to action: " + contentProfile.callToAction.ifBlank { "suggest a suitable next step" })
            when (contentProfile.purpose) {
                ContentPurpose.EDUCATION -> appendLine("Create an accurate educational explainer: hook, learning objectives, clear explanation, examples or demonstration, recap, and optional knowledge check. Do not invent scientific facts or citations.")
                ContentPurpose.MARKETING -> appendLine("Create a truthful marketing video: strong opening hook, audience problem, product or service value, differentiators, proof only when supplied, and a clear call to action. Never invent testimonials, statistics, guarantees, prices, or product capabilities.")
                ContentPurpose.BRAND_STORY -> appendLine("Create a brand story: audience insight, origin or mission, human moment, brand values, visual identity, and a natural next step. Do not invent company history.")
                ContentPurpose.PRODUCT_DEMO -> appendLine("Create a product demonstration: show the real user problem, setup, step-by-step workflow, key benefits, limitations where relevant, and CTA. Do not claim features not provided in the brief.")
                ContentPurpose.SOCIAL_MEDIA -> appendLine("Create a concise social-first sequence with an immediate hook, one clear idea per scene, readable subtitles, fast visual variation, and a platform-appropriate CTA.")
                ContentPurpose.GENERAL -> appendLine("Create a coherent multi-scene video with a strong opening, clear sequence, memorable close, and visual variety.")
            }
            when (contentProfile.platform) {
                com.example.model.PublishingPlatform.YOUTUBE -> appendLine("Design for a 16:9 YouTube video with a clear intro and strong retention across scenes.")
                com.example.model.PublishingPlatform.YOUTUBE_SHORTS,
                com.example.model.PublishingPlatform.INSTAGRAM_REELS,
                com.example.model.PublishingPlatform.TIKTOK -> appendLine("Design for vertical 9:16 short-form video, a strong hook in the first seconds, safe subtitle margins, and mobile-first typography.")
                com.example.model.PublishingPlatform.LINKEDIN -> appendLine("Use a credible professional tone and business-relevant framing.")
                com.example.model.PublishingPlatform.FACEBOOK -> appendLine("Make the opening understandable without relying on audio and keep captions prominent.")
                com.example.model.PublishingPlatform.WEBSITE -> appendLine("Design for an embedded course or landing-page video with a concise opening and structured chapters.")
                com.example.model.PublishingPlatform.UNIVERSAL -> appendLine("Keep the composition adaptable to more than one aspect ratio.")
            }
            if (domain.safetyDisclaimerAr.isNotBlank()) {
                appendLine("Include domain safety wording where necessary: " + domain.safetyDisclaimerAr)
            }
            appendLine("Generate exactly " + count + " editable scenes. Each scene must include visualPrompt, videoGenerationPrompt, and audioDirection. Add quiz and citations only when educational and reliable references are known.")
            appendLine("User brief / source script:")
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
                        onStatus("جاري بناء الطبقات والرسومات والاختبار...", "${sb.length} حرف")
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
            val sketchRaw = obj.optString("sketchId", domain.defaultSketchId)
            val sketchId = if (SketchLibrary.contains(sketchRaw)) sketchRaw else domain.defaultSketchId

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
                aspectRatio = aspectRatio,
            ).copy(
                visualPrompt = obj.optString("visualPrompt", "").trim(),
                videoGenerationPrompt = obj.optString("videoGenerationPrompt", "").trim(),
                audioDirection = obj.optString("audioDirection", "").trim(),
            )
        }

        val refsArr = root.optJSONArray("references")
        val references = buildList {
            if (refsArr != null) {
                for (i in 0 until refsArr.length()) {
                    val r = refsArr.optJSONObject(i) ?: continue
                    val rt = r.optString("title").trim()
                    if (rt.isNotEmpty()) {
                        add(
                            com.example.model.ScientificReference(
                                title = rt,
                                authorOrSource = r.optString("authorOrSource", "مرجع تعليمي").trim(),
                                accuracyTag = com.example.model.SimulationAccuracyTag.ILLUSTRATIVE,
                            )
                        )
                    }
                }
            }
        }

        val quizArr = root.optJSONArray("quiz")
        val quizQuestions = buildList {
            if (quizArr != null) {
                for (i in 0 until quizArr.length()) {
                    val q = quizArr.optJSONObject(i) ?: continue
                    val qText = q.optString("question").trim()
                    val optsArr = q.optJSONArray("options") ?: continue
                    val opts = (0 until optsArr.length()).map { optsArr.optString(it).trim() }.filter { it.isNotEmpty() }
                    if (qText.isNotEmpty() && opts.size >= 2) {
                        add(
                            com.example.model.QuizQuestion(
                                question = qText,
                                options = opts,
                                correctIndex = q.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex),
                                explanation = q.optString("explanation", "").trim(),
                            )
                        )
                    }
                }
            }
        }

        return StudioProject(
            title = title,
            description = summary,
            domain = domain,
            language = language,
            aspectRatio = aspectRatio,
            boardTheme = boardTheme,
            fontStyle = fontStyle,
            handStyle = handStyle,
            enableVoice = enableVoice,
            scenes = scenes,
            references = references,
            quizQuestions = quizQuestions,
            contentProfile = contentProfile,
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
                    aspectRatio = aspectRatio,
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
