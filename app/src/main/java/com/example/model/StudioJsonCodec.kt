package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object StudioJsonCodec {

    fun encodeProject(project: StudioProject): String {
        return JSONObject().apply {
            put("schemaVersion", project.schemaVersion)
            put("id", project.id)
            put("title", project.title)
            put("description", project.description)
            put("domain", project.domain.id)
            put("language", project.language.code)
            put("aspectRatio", project.aspectRatio.id)
            put("boardTheme", project.boardTheme.id)
            put("fontStyle", project.fontStyle.id)
            put("handStyle", project.handStyle.id)
            put("enableVoice", project.enableVoice)
            put("geminiVoiceName", project.geminiVoiceName)
            put("musicPath", project.musicPath)
            put("musicVolume", project.musicVolume.toDouble())
            put("musicDuckingEnabled", project.musicDuckingEnabled)
            put("musicDuckingLevel", project.musicDuckingLevel.toDouble())
            put("musicDuckingAttackMs", project.musicDuckingAttackMs)
            put("musicDuckingReleaseMs", project.musicDuckingReleaseMs)
            put("updatedAtMillis", project.updatedAtMillis)
            put("scenes", encodeScenesArray(project.scenes))
            put("references", encodeReferencesArray(project.references))
            put("quizQuestions", encodeQuizArray(project.quizQuestions))
            put("contentProfile", encodeContentProfileObject(project.contentProfile))
        }.toString(2)
    }

    fun decodeProject(json: String): StudioProject {
        val obj = JSONObject(json)
        return StudioProject(
            id = obj.optString("id", UUID.randomUUID().toString()),
            schemaVersion = obj.optInt("schemaVersion", 3),
            title = obj.optString("title", "مشروع مستورد"),
            description = obj.optString("description", ""),
            domain = StudioDomain.fromId(obj.optString("domain", "general")),
            language = AppLanguage.fromCode(obj.optString("language", "ar")),
            aspectRatio = AspectRatioPreset.fromId(obj.optString("aspectRatio", "16_9")),
            boardTheme = BoardTheme.fromId(obj.optString("boardTheme", "whiteboard")),
            fontStyle = BoardFontStyle.fromId(obj.optString("fontStyle", "cairo")),
            handStyle = HandStyle.fromId(obj.optString("handStyle", "marker")),
            enableVoice = obj.optBoolean("enableVoice", true),
            geminiVoiceName = obj.optString("geminiVoiceName", "Kore"),
            musicPath = obj.optString("musicPath", ""),
            musicVolume = obj.optDouble("musicVolume", 0.25).toFloat().coerceIn(0f, 1f),
            musicDuckingEnabled = obj.optBoolean("musicDuckingEnabled", true),
            musicDuckingLevel = obj.optDouble("musicDuckingLevel", 0.45).toFloat().coerceIn(0f, 1f),
            musicDuckingAttackMs = obj.optInt("musicDuckingAttackMs", 140).coerceIn(20, 2000),
            musicDuckingReleaseMs = obj.optInt("musicDuckingReleaseMs", 420).coerceIn(20, 4000),
            scenes = decodeScenesArray(obj.optJSONArray("scenes") ?: JSONArray()),
            references = decodeReferencesArray(obj.optJSONArray("references") ?: JSONArray()),
            quizQuestions = decodeQuizArray(obj.optJSONArray("quizQuestions") ?: JSONArray()),
            contentProfile = decodeContentProfileObject(obj.optJSONObject("contentProfile")),
            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
        )
    }

    private fun encodeContentProfileObject(profile: ContentWorkflowProfile): JSONObject =
        JSONObject().apply {
            put("purpose", profile.purpose.id)
            put("aiAssistanceMode", profile.aiAssistanceMode.id)
            put("audience", profile.audience)
            put("platform", profile.platform.id)
            put("tone", profile.tone.id)
            put("callToAction", profile.callToAction)
            put("brandName", profile.brandName)
            put("brandGuidelines", profile.brandGuidelines)
        }

    private fun decodeContentProfileObject(obj: JSONObject?): ContentWorkflowProfile {
        if (obj == null) return ContentWorkflowProfile()
        return ContentWorkflowProfile(
            purpose = ContentPurpose.fromId(obj.optString("purpose", "education")),
            aiAssistanceMode = AiAssistanceMode.fromId(obj.optString("aiAssistanceMode", "on_demand")),
            audience = obj.optString("audience", ""),
            platform = PublishingPlatform.fromId(obj.optString("platform", "universal")),
            tone = CreativeTone.fromId(obj.optString("tone", "clear")),
            callToAction = obj.optString("callToAction", ""),
            brandName = obj.optString("brandName", ""),
            brandGuidelines = obj.optString("brandGuidelines", ""),
        )
    }

    fun encodeContentProfile(profile: ContentWorkflowProfile): String =
        encodeContentProfileObject(profile).toString()

    fun decodeContentProfile(json: String): ContentWorkflowProfile = try {
        decodeContentProfileObject(JSONObject(json))
    } catch (_: Exception) {
        ContentWorkflowProfile()
    }

    fun encodeScenes(scenes: List<StudioScene>): String = encodeScenesArray(scenes).toString()

    fun decodeScenes(json: String): List<StudioScene> {
        return try {
            decodeScenesArray(JSONArray(json))
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeScenesArray(scenes: List<StudioScene>): JSONArray {
        val arr = JSONArray()
        for (scene in scenes) {
            arr.put(
                JSONObject().apply {
                    put("id", scene.id)
                    put("title", scene.title)
                    put("narration", scene.narration)
                    put("visualPrompt", scene.visualPrompt)
                    put("videoGenerationPrompt", scene.videoGenerationPrompt)
                    put("audioDirection", scene.audioDirection)
                    put("subtitleText", scene.subtitleText)
                    put("showSubtitle", scene.showSubtitle)
                    put("backgroundImageUri", scene.backgroundImageUri)
                    put("durationSec", scene.durationSec.toDouble())
                    put("transition", scene.transition.id)
                    put("visualFilter", scene.visualFilter.id)
                    put("cameraStart", encodeCamera(scene.cameraStart))
                    put("cameraEnd", encodeCamera(scene.cameraEnd))
                    put("elements", encodeElements(scene.elements))
                    put("audioClips", encodeAudioClips(scene.audioClips))
                    put("videoClips", encodeVideoClips(scene.videoClips))
                }
            )
        }
        return arr
    }

    private fun decodeScenesArray(arr: JSONArray): List<StudioScene> {
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            StudioScene(
                id = obj.optString("id", UUID.randomUUID().toString()),
                title = obj.optString("title", "مشهد ${i + 1}"),
                narration = obj.optString("narration", ""),
                visualPrompt = obj.optString("visualPrompt", ""),
                videoGenerationPrompt = obj.optString("videoGenerationPrompt", ""),
                audioDirection = obj.optString("audioDirection", ""),
                subtitleText = obj.optString("subtitleText", ""),
                showSubtitle = obj.optBoolean("showSubtitle", false),
                backgroundImageUri = obj.optString("backgroundImageUri", ""),
                durationSec = obj.optDouble("durationSec", 8.0).toFloat().coerceIn(2f, 60f),
                transition = TransitionType.fromId(obj.optString("transition", "fade")),
                visualFilter = SceneVisualFilter.fromId(obj.optString("visualFilter", "original")),
                cameraStart = decodeCamera(obj.optJSONObject("cameraStart")),
                cameraEnd = decodeCamera(obj.optJSONObject("cameraEnd")),
                elements = decodeElements(obj.optJSONArray("elements") ?: JSONArray()),
                audioClips = decodeAudioClips(obj.optJSONArray("audioClips") ?: JSONArray()),
                videoClips = decodeVideoClips(obj.optJSONArray("videoClips") ?: JSONArray()),
            )
        }
    }

    private fun encodeVideoClips(clips: List<VideoClip>): JSONArray {
        val arr = JSONArray()
        clips.forEach { clip ->
            arr.put(
                JSONObject().apply {
                    put("id", clip.id)
                    put("label", clip.label)
                    put("filePath", clip.filePath)
                    put("startTimeSec", clip.startTimeSec.toDouble())
                    put("durationSec", clip.durationSec.toDouble())
                    put("sourceStartSec", clip.sourceStartSec.toDouble())
                    put("sourceDurationSec", clip.sourceDurationSec.toDouble())
                    put("audioVolume", clip.audioVolume.toDouble())
                    put("isAudioMuted", clip.isAudioMuted)
                    put("trackIndex", clip.trackIndex)
                    put("centerX", clip.centerX.toDouble())
                    put("centerY", clip.centerY.toDouble())
                    put("widthNorm", clip.widthNorm.toDouble())
                    put("heightNorm", clip.heightNorm.toDouble())
                    put("opacity", clip.opacity.toDouble())
                    put("fadeInSec", clip.fadeInSec.toDouble())
                    put("fadeOutSec", clip.fadeOutSec.toDouble())
                    put("rotationDeg", clip.rotationDeg.toDouble())
                    put("fitMode", clip.fitMode.id)
                    put("cropFocusX", clip.cropFocusX.toDouble())
                    put("cropFocusY", clip.cropFocusY.toDouble())
                }
            )
        }
        return arr
    }

    private fun decodeVideoClips(arr: JSONArray): List<VideoClip> =
        (0 until arr.length()).mapNotNull { index ->
            val obj = arr.optJSONObject(index) ?: return@mapNotNull null
            val sourceDuration = obj.optDouble("sourceDurationSec", 5.0)
                .toFloat().coerceIn(0.5f, 3600f)
            val sourceStart = obj.optDouble("sourceStartSec", 0.0)
                .toFloat().coerceIn(0f, (sourceDuration - 0.5f).coerceAtLeast(0f))
            val duration = obj.optDouble("durationSec", 5.0).toFloat()
                .coerceIn(0.5f, minOf(60f, sourceDuration - sourceStart))
            val filePath = obj.optString("filePath", "")
            if (filePath.isBlank()) return@mapNotNull null
            VideoClip(
                id = obj.optString("id", UUID.randomUUID().toString()),
                label = obj.optString("label", "مقطع فيديو"),
                filePath = filePath,
                startTimeSec = obj.optDouble("startTimeSec", 0.0).toFloat().coerceIn(0f, 60f),
                durationSec = duration,
                sourceStartSec = sourceStart,
                sourceDurationSec = sourceDuration,
                audioVolume = obj.optDouble("audioVolume", 1.0).toFloat().coerceIn(0f, 1f),
                isAudioMuted = obj.optBoolean("isAudioMuted", false),
                trackIndex = obj.optInt("trackIndex", 0).coerceIn(0, 3),
                centerX = obj.optDouble("centerX", 0.5).toFloat().coerceIn(0f, 1f),
                centerY = obj.optDouble("centerY", 0.5).toFloat().coerceIn(0f, 1f),
                widthNorm = obj.optDouble("widthNorm", 1.0).toFloat().coerceIn(0.1f, 1f),
                heightNorm = obj.optDouble("heightNorm", 1.0).toFloat().coerceIn(0.1f, 1f),
                opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
                fadeInSec = obj.optDouble("fadeInSec", 0.0).toFloat().coerceAtLeast(0f),
                fadeOutSec = obj.optDouble("fadeOutSec", 0.0).toFloat().coerceAtLeast(0f),
                rotationDeg = obj.optDouble("rotationDeg", 0.0).toFloat().coerceIn(-180f, 180f),
                fitMode = VideoLayerFitMode.fromId(obj.optString("fitMode", "cover")),
                cropFocusX = obj.optDouble("cropFocusX", 0.5).toFloat().coerceIn(0f, 1f),
                cropFocusY = obj.optDouble("cropFocusY", 0.5).toFloat().coerceIn(0f, 1f),
            )
        }

    private fun encodeCamera(cam: CameraKeyframe): JSONObject = JSONObject().apply {
        put("zoom", cam.zoom.toDouble())
        put("panX", cam.panX.toDouble())
        put("panY", cam.panY.toDouble())
    }

    private fun decodeCamera(obj: JSONObject?): CameraKeyframe {
        if (obj == null) return CameraKeyframe()
        return CameraKeyframe(
            zoom = obj.optDouble("zoom", 1.0).toFloat().coerceIn(0.6f, 2.4f),
            panX = obj.optDouble("panX", 0.0).toFloat().coerceIn(-0.45f, 0.45f),
            panY = obj.optDouble("panY", 0.0).toFloat().coerceIn(-0.45f, 0.45f),
        )
    }

    private fun encodeElements(elements: List<CanvasElement>): JSONArray {
        val arr = JSONArray()
        for (el in elements) {
            arr.put(
                JSONObject().apply {
                    put("id", el.id)
                    put("type", el.type.id)
                    put("x", el.x.toDouble())
                    put("y", el.y.toDouble())
                    put("scale", el.scale.toDouble())
                    put("rotationDeg", el.rotationDeg.toDouble())
                    put("opacity", el.opacity.toDouble())
                    put("startTimeSec", el.startTimeSec.toDouble())
                    put("durationSec", el.durationSec.toDouble())
                    put("animationSpeed", el.animationSpeed.toDouble())
                    put("animation", el.animation.id)
                    put("colorHex", el.colorHex)
                    put("text", el.text)
                    put("fontSizeSp", el.fontSizeSp.toDouble())
                    put("isBold", el.isBold)
                    put("widthNorm", el.widthNorm.toDouble())
                    put("sketchId", el.sketchId)
                    put("imageUri", el.imageUri)
                    put("imageCropLeft", el.imageCropLeft.toDouble())
                    put("imageCropTop", el.imageCropTop.toDouble())
                    put("imageCropRight", el.imageCropRight.toDouble())
                    put("imageCropBottom", el.imageCropBottom.toDouble())
                    put("shapeKind", el.shapeKind.id)
                    put("zIndex", el.zIndex)
                    put("isVisible", el.isVisible)
                    put("isLocked", el.isLocked)
                    val sArr = JSONArray()
                    for (stroke in el.customStrokes) {
                        sArr.put(
                            JSONObject().apply {
                                put("colorHex", stroke.colorHex)
                                put("isUserDrawn", stroke.isUserDrawn)
                                val pts = JSONArray()
                                stroke.points.forEach { p -> pts.put(JSONArray().put(p.x.toDouble()).put(p.y.toDouble())) }
                                put("points", pts)
                            }
                        )
                    }
                    put("customStrokes", sArr)
                }
            )
        }
        return arr
    }

    private fun decodeElements(arr: JSONArray): List<CanvasElement> {
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val sArr = obj.optJSONArray("customStrokes") ?: JSONArray()
            val strokes = (0 until sArr.length()).mapNotNull { si ->
                val sObj = sArr.optJSONObject(si) ?: return@mapNotNull null
                val ptsArr = sObj.optJSONArray("points") ?: return@mapNotNull null
                val pts = (0 until ptsArr.length()).mapNotNull { pi ->
                    val pair = ptsArr.optJSONArray(pi) ?: return@mapNotNull null
                    if (pair.length() < 2) null else StrokePoint(
                        pair.optDouble(0).toFloat().coerceIn(0f, 100f),
                        pair.optDouble(1).toFloat().coerceIn(0f, 100f),
                    )
                }
                if (pts.size < 2) null else CustomStroke(
                    points = pts,
                    colorHex = sObj.optLong("colorHex", 0xFF14213D),
                    isUserDrawn = sObj.optBoolean("isUserDrawn", false),
                )
            }
            CanvasElement(
                id = obj.optString("id", UUID.randomUUID().toString()),
                type = ElementType.fromId(obj.optString("type", "text")),
                x = obj.optDouble("x", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                y = obj.optDouble("y", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                scale = obj.optDouble("scale", 1.0).toFloat().coerceIn(0.25f, 3.0f),
                rotationDeg = obj.optDouble("rotationDeg", 0.0).toFloat().coerceIn(-180f, 180f),
                opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
                startTimeSec = obj.optDouble("startTimeSec", 0.0).toFloat().coerceAtLeast(0f),
                durationSec = obj.optDouble("durationSec", 2.0).toFloat().coerceIn(0.3f, 30f),
                animationSpeed = obj.optDouble("animationSpeed", 1.0).toFloat().coerceIn(0.5f, 2.5f),
                animation = ElementAnimation.fromId(obj.optString("animation", "draw_hand")),
                colorHex = obj.optLong("colorHex", 0xFF14213D),
                text = obj.optString("text", ""),
                fontSizeSp = obj.optDouble("fontSizeSp", 32.0).toFloat().coerceIn(12f, 96f),
                isBold = obj.optBoolean("isBold", true),
                widthNorm = obj.optDouble("widthNorm", 0.52).toFloat().coerceIn(0.18f, 0.92f),
                sketchId = obj.optString("sketchId", "lightbulb"),
                imageUri = obj.optString("imageUri", ""),
                imageCropLeft = obj.optDouble("imageCropLeft", 0.0).toFloat().coerceIn(0f, 0.4f),
                imageCropTop = obj.optDouble("imageCropTop", 0.0).toFloat().coerceIn(0f, 0.4f),
                imageCropRight = obj.optDouble("imageCropRight", 0.0).toFloat().coerceIn(0f, 0.4f),
                imageCropBottom = obj.optDouble("imageCropBottom", 0.0).toFloat().coerceIn(0f, 0.4f),
                shapeKind = ShapeKind.fromId(obj.optString("shapeKind", "round_rect")),
                customStrokes = strokes,
                zIndex = obj.optInt("zIndex", i),
                isVisible = obj.optBoolean("isVisible", true),
                isLocked = obj.optBoolean("isLocked", false),
            )
        }
    }

    private fun encodeAudioClips(clips: List<AudioClip>): JSONArray {
        val arr = JSONArray()
        for (c in clips) {
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("label", c.label)
                    put("kind", c.kind.id)
                    put("filePath", c.filePath)
                    put("startTimeSec", c.startTimeSec.toDouble())
                    put("durationSec", c.durationSec.toDouble())
                    put("volume", c.volume.toDouble())
                    put("isMuted", c.isMuted)
                    put("sourceStartSec", c.sourceStartSec.toDouble())
                    put("sourceDurationSec", c.sourceDurationSec.toDouble())
                    put("fadeInSec", c.fadeInSec.toDouble())
                    put("fadeOutSec", c.fadeOutSec.toDouble())
                    put("volumeAutomation", JSONArray(c.volumeAutomation.map { it.toDouble() }))
                }
            )
        }
        return arr
    }

    private fun decodeAudioClips(arr: JSONArray): List<AudioClip> {
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val storedDuration = obj.optDouble("durationSec", 4.0).toFloat().coerceAtLeast(0.5f)
            val sourceDuration = obj.optDouble("sourceDurationSec", storedDuration.toDouble())
                .toFloat().coerceAtLeast(storedDuration)
            val sourceStart = obj.optDouble("sourceStartSec", 0.0).toFloat()
                .coerceIn(0f, (sourceDuration - 0.5f).coerceAtLeast(0f))
            val requestedFadeIn = obj.optDouble("fadeInSec", 0.0).toFloat().coerceAtLeast(0f)
            val requestedFadeOut = obj.optDouble("fadeOutSec", 0.0).toFloat().coerceAtLeast(0f)
            val totalFade = requestedFadeIn + requestedFadeOut
            val fadeScale = if (totalFade > storedDuration && totalFade > 0f) storedDuration / totalFade else 1f
            val fadeIn = requestedFadeIn * fadeScale
            val fadeOut = requestedFadeOut * fadeScale
            val automationArr = obj.optJSONArray("volumeAutomation") ?: JSONArray()
            val automationValues = (0 until automationArr.length()).map { automationArr.optDouble(it, 1.0).toFloat().coerceIn(0f, 1f) }.take(25)
            val volumeAutomation = if (automationValues.size >= 2) List(5) { point ->
                val position = point * (automationValues.lastIndex.toFloat() / 4f)
                val left = kotlin.math.floor(position).toInt().coerceIn(0, automationValues.lastIndex)
                val right = (left + 1).coerceAtMost(automationValues.lastIndex)
                val fraction = position - left
                automationValues[left] * (1f - fraction) + automationValues[right] * fraction
            } else emptyList()
            AudioClip(
                id = obj.optString("id", UUID.randomUUID().toString()),
                label = obj.optString("label", "تسجيل صوتي"),
                kind = AudioKind.fromId(obj.optString("kind", "voiceover")),
                filePath = obj.optString("filePath", ""),
                startTimeSec = obj.optDouble("startTimeSec", 0.0).toFloat().coerceAtLeast(0f),
                durationSec = storedDuration.coerceAtMost((sourceDuration - sourceStart).coerceAtLeast(0.5f)),
                volume = obj.optDouble("volume", 1.0).toFloat().coerceIn(0f, 1f),
                isMuted = obj.optBoolean("isMuted", false),
                sourceStartSec = sourceStart,
                sourceDurationSec = sourceDuration,
                fadeInSec = fadeIn,
                fadeOutSec = fadeOut,
                volumeAutomation = volumeAutomation,
            )
        }
    }

    fun encodeReferences(refs: List<ScientificReference>): String = encodeReferencesArray(refs).toString()

    fun decodeReferences(json: String): List<ScientificReference> {
        return try {
            decodeReferencesArray(JSONArray(json))
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeReferencesArray(refs: List<ScientificReference>): JSONArray {
        val arr = JSONArray()
        for (r in refs) {
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("title", r.title)
                    put("authorOrSource", r.authorOrSource)
                    put("url", r.url)
                    put("accuracyTag", r.accuracyTag.id)
                    put("licenseNote", r.licenseNote)
                }
            )
        }
        return arr
    }

    private fun decodeReferencesArray(arr: JSONArray): List<ScientificReference> {
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = obj.optString("title", "").trim()
            if (title.isBlank()) return@mapNotNull null
            ScientificReference(
                id = obj.optString("id", UUID.randomUUID().toString()),
                title = title,
                authorOrSource = obj.optString("authorOrSource", ""),
                url = obj.optString("url", ""),
                accuracyTag = SimulationAccuracyTag.fromId(obj.optString("accuracyTag", "illustrative")),
                licenseNote = obj.optString("licenseNote", ""),
            )
        }
    }

    fun encodeQuiz(questions: List<QuizQuestion>): String = encodeQuizArray(questions).toString()

    fun decodeQuiz(json: String): List<QuizQuestion> {
        return try {
            decodeQuizArray(JSONArray(json))
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeQuizArray(questions: List<QuizQuestion>): JSONArray {
        val arr = JSONArray()
        for (q in questions) {
            arr.put(
                JSONObject().apply {
                    put("id", q.id)
                    put("question", q.question)
                    put("options", JSONArray(q.options))
                    put("correctIndex", q.correctIndex)
                    put("explanation", q.explanation)
                }
            )
        }
        return arr
    }

    private fun decodeQuizArray(arr: JSONArray): List<QuizQuestion> {
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val qText = obj.optString("question", "").trim()
            val optsArr = obj.optJSONArray("options") ?: return@mapNotNull null
            val opts = (0 until optsArr.length()).map { optsArr.optString(it).trim() }.filter { it.isNotEmpty() }
            if (qText.isBlank() || opts.size < 2) return@mapNotNull null
            QuizQuestion(
                id = obj.optString("id", UUID.randomUUID().toString()),
                question = qText,
                options = opts,
                correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex),
                explanation = obj.optString("explanation", ""),
            )
        }
    }
}
