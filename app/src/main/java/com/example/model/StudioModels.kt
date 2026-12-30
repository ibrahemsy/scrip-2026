package com.example.model

import java.util.UUID

enum class AppLanguage(val code: String, val label: String, val isRtl: Boolean) {
    AR("ar", "العربية", true),
    EN("en", "English", false),
    TR("tr", "Türkçe", false);

    companion object {
        fun fromCode(code: String): AppLanguage = entries.firstOrNull { it.code == code } ?: AR
    }
}

enum class AspectRatioPreset(
    val id: String,
    val label: String,
    val orientationLabelAr: String,
    val ratio: Float,
    val width720: Int,
    val height720: Int,
    val width1080: Int,
    val height1080: Int,
) {
    LANDSCAPE_16_9("16_9", "16:9", "بالعرض 16:9", 16f / 9f, 1280, 720, 1920, 1080),
    PORTRAIT_9_16("9_16", "9:16", "بالطول 9:16", 9f / 16f, 720, 1280, 1080, 1920),
    SQUARE_1_1("1_1", "1:1", "مربع 1:1", 1f, 720, 720, 1080, 1080);

    companion object {
        fun fromId(id: String): AspectRatioPreset = entries.firstOrNull { it.id == id } ?: LANDSCAPE_16_9
    }
}

enum class ExportResolution(val id: String, val label: String) {
    HD_720P("720p", "720p HD"),
    FHD_1080P("1080p", "1080p Full HD");

    companion object {
        fun fromId(id: String): ExportResolution = entries.firstOrNull { it.id == id } ?: HD_720P
    }
}

enum class HandStyle(val id: String, val labelAr: String) {
    MARKER("marker", "يد + قلم تحديد"),
    PENCIL("pencil", "يد + قلم رصاص"),
    CHALK("chalk", "يد + طباشير"),
    NONE("none", "بدون يد");

    companion object {
        fun fromId(id: String): HandStyle = entries.firstOrNull { it.id == id } ?: MARKER
    }
}

enum class ElementType(val id: String, val labelAr: String) {
    SKETCH("sketch", "رسمة"),
    TEXT("text", "نص"),
    IMAGE("image", "صورة"),
    SHAPE("shape", "شكل"),
    FREEHAND("freehand", "رسم حر");

    companion object {
        fun fromId(id: String): ElementType = entries.firstOrNull { it.id == id } ?: TEXT
    }
}

enum class ShapeKind(val id: String, val labelAr: String) {
    ROUND_RECT("round_rect", "مستطيل مستدير"),
    CIRCLE("circle", "دائرة"),
    ARROW_RIGHT("arrow_right", "سهم يمين"),
    STAR("star", "نجمة"),
    CALLOUT("callout", "فقاعة شرح"),
    TRIANGLE("triangle", "مثلث"),
    DIAMOND("diamond", "معيّن"),
    PENTAGON("pentagon", "خماسي"),
    HEXAGON("hexagon", "سداسي"),
    OCTAGON("octagon", "ثماني"),
    ELLIPSE("ellipse", "شكل بيضاوي"),
    PARALLELOGRAM("parallelogram", "متوازي أضلاع"),
    TRAPEZOID("trapezoid", "شبه منحرف"),
    DOUBLE_ARROW("double_arrow", "سهم مزدوج"),
    LINE("line", "خط"),
    CYLINDER("cylinder", "أسطوانة"),
    CLOUD("cloud", "سحابة"),
    HEART("heart", "قلب"),
    CROSS("cross", "علامة زائد");

    companion object {
        fun fromId(id: String): ShapeKind = entries.firstOrNull { it.id == id } ?: ROUND_RECT
    }
}

enum class ElementAnimation(val id: String, val labelAr: String) {
    DRAW_HAND("draw_hand", "رسم باليد"),
    REVEAL_IMAGE("reveal_image", "مطابقة الصورة الأصلية بالألوان"),
    TYPEWRITER("typewriter", "كتابة تدريجية"),
    FADE_IN("fade_in", "تلاشي"),
    ZOOM_IN("zoom_in", "تكبير"),
    SLIDE_RIGHT("slide_right", "انزلاق"),
    SLIDE_UP("slide_up", "صعود"),
    BOUNCE("bounce", "ارتداد");

    companion object {
        fun fromId(id: String): ElementAnimation = entries.firstOrNull { it.id == id } ?: DRAW_HAND
    }
}

enum class SceneVisualFilter(val id: String, val labelAr: String) {
    ORIGINAL("original", "طبيعي"),
    MONOCHROME("monochrome", "أبيض وأسود"),
    SEPIA("sepia", "سيبيا"),
    WARM("warm", "دافئ"),
    COOL("cool", "بارد"),
    VIVID("vivid", "زاهي"),
    HIGH_CONTRAST("high_contrast", "تباين مرتفع");

    companion object {
        fun fromId(id: String): SceneVisualFilter =
            entries.firstOrNull { it.id == id } ?: ORIGINAL
    }
}

enum class TransitionType(val id: String, val labelAr: String) {
    NONE("none", "مباشر"),
    FADE("fade", "تلاشي متقاطع"),
    SLIDE_RTL("slide_rtl", "انزلاق من اليمين"),
    SLIDE_LTR("slide_ltr", "انزلاق من اليسار"),
    SLIDE_UP("slide_up", "انزلاق لأعلى"),
    SLIDE_DOWN("slide_down", "انزلاق لأسفل"),
    ZOOM("zoom", "تقريب"),
    WIPE_LTR("wipe_ltr", "كشف من اليسار"),
    WIPE_RTL("wipe_rtl", "كشف من اليمين"),
    WIPE_TTB("wipe_ttb", "كشف من الأعلى"),
    WIPE_BTT("wipe_btt", "كشف من الأسفل"),
    DIAGONAL_WIPE("diagonal_wipe", "كشف قطري"),
    CIRCLE_REVEAL("circle_reveal", "كشف دائري"),
    FLASH_WHITE("flash_white", "وميض أبيض");

    companion object {
        fun fromId(id: String): TransitionType = entries.firstOrNull { it.id == id } ?: FADE
    }
}

enum class VideoLayerFitMode(val id: String, val labelAr: String) {
    COVER("cover", "ملء مع قص"),
    CONTAIN("contain", "احتواء كامل"),
    STRETCH("stretch", "تمديد");

    companion object {
        fun fromId(id: String): VideoLayerFitMode =
            entries.firstOrNull { it.id == id } ?: COVER
    }
}

enum class AudioKind(val id: String, val labelAr: String) {
    VOICEOVER("voiceover", "تعليق صوتي"),
    MUSIC("music", "موسيقى خلفية"),
    SFX("sfx", "مؤثر صوتي");

    companion object {
        fun fromId(id: String): AudioKind = entries.firstOrNull { it.id == id } ?: VOICEOVER
    }
}

data class CameraKeyframe(
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
)

data class CanvasElement(
    val id: String = UUID.randomUUID().toString(),
    val type: ElementType,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val startTimeSec: Float = 0f,
    val durationSec: Float = 2.5f,
    val animationSpeed: Float = 1f,
    val animation: ElementAnimation = ElementAnimation.DRAW_HAND,
    val colorHex: Long = 0xFF14213D,
    val text: String = "",
    val fontSizeSp: Float = 36f,
    val isBold: Boolean = true,
    val widthNorm: Float = 0.52f,
    val sketchId: String = "lightbulb",
    val imageUri: String = "",
    val imageCropLeft: Float = 0f,
    val imageCropTop: Float = 0f,
    val imageCropRight: Float = 0f,
    val imageCropBottom: Float = 0f,
    val shapeKind: ShapeKind = ShapeKind.ROUND_RECT,
    val customStrokes: List<CustomStroke> = emptyList(),
    val zIndex: Int = 0,
    val isVisible: Boolean = true,
    val isLocked: Boolean = false,
)

data class AudioClip(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val kind: AudioKind = AudioKind.VOICEOVER,
    val filePath: String,
    val startTimeSec: Float = 0f,
    val durationSec: Float = 5f,
    val volume: Float = 1f,
    val isMuted: Boolean = false,
    /** Offset inside the original media file from which this clip begins. */
    val sourceStartSec: Float = 0f,
    /** Original source duration, retained when the visible clip is trimmed. */
    val sourceDurationSec: Float = durationSec,
    val fadeInSec: Float = 0f,
    val fadeOutSec: Float = 0f,
    /** Five evenly spaced volume controls: 0%, 25%, 50%, 75%, and 100%. */
    val volumeAutomation: List<Float> = emptyList(),
)

/**
 * A video-source clip placed on one of the scene's composited visual tracks.
 * The visible trim is expressed by start/duration; sourceStart/sourceDuration
 * retain the relationship to the original local media file.
 */
data class VideoClip(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val filePath: String,
    val startTimeSec: Float = 0f,
    val durationSec: Float = 5f,
    val sourceStartSec: Float = 0f,
    val sourceDurationSec: Float = durationSec,
    val audioVolume: Float = 1f,
    val isAudioMuted: Boolean = false,
    /** Visual lane index; higher tracks are composited above lower tracks. */
    val trackIndex: Int = 0,
    /** Normalized centre position of the video layer inside the scene frame. */
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    /** Normalized frame width and height occupied by this layer. */
    val widthNorm: Float = 1f,
    val heightNorm: Float = 1f,
    val opacity: Float = 1f,
    /** Visual fade duration at the beginning and end of the clip. */
    val fadeInSec: Float = 0f,
    val fadeOutSec: Float = 0f,
    /** Rotation in degrees around the centre of the video layer. */
    val rotationDeg: Float = 0f,
    /** How the source frame is mapped into the normalized layer bounds. */
    val fitMode: VideoLayerFitMode = VideoLayerFitMode.COVER,
    /** Normalized 0..1 focal point for source cropping in COVER mode. */
    val cropFocusX: Float = 0.5f,
    val cropFocusY: Float = 0.5f,
)

data class StudioScene(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val narration: String = "",
    /** Human-readable visual direction for image/video generation providers. */
    val visualPrompt: String = "",
    /** Provider-ready text-to-video prompt; generation itself is an optional external step. */
    val videoGenerationPrompt: String = "",
    val audioDirection: String = "",
    val subtitleText: String = "",
    val showSubtitle: Boolean = false,
    val backgroundImageUri: String = "",
    val durationSec: Float = 8f,
    val transition: TransitionType = TransitionType.FADE,
    val visualFilter: SceneVisualFilter = SceneVisualFilter.ORIGINAL,
    val cameraStart: CameraKeyframe = CameraKeyframe(1f, 0f, 0f),
    val cameraEnd: CameraKeyframe = CameraKeyframe(1f, 0f, 0f),
    val elements: List<CanvasElement> = emptyList(),
    val audioClips: List<AudioClip> = emptyList(),
    val videoClips: List<VideoClip> = emptyList(),
)

enum class ContentPurpose(val id: String, val labelAr: String, val labelEn: String) {
    EDUCATION("education", "تعليمي", "Education"),
    MARKETING("marketing", "تسويقي", "Marketing"),
    BRAND_STORY("brand_story", "قصة علامة تجارية", "Brand story"),
    PRODUCT_DEMO("product_demo", "عرض منتج", "Product demo"),
    SOCIAL_MEDIA("social_media", "محتوى اجتماعي", "Social media"),
    GENERAL("general", "عام", "General");

    companion object {
        fun fromId(id: String): ContentPurpose = entries.firstOrNull { it.id == id } ?: EDUCATION
    }
}

enum class AiAssistanceMode(val id: String, val labelAr: String) {
    OFF("off", "بدون ذكاء اصطناعي"),
    ON_DEMAND("on_demand", "مساعدة عند الطلب"),
    GUIDED("guided", "إرشاد في كل خطوة");

    companion object {
        fun fromId(id: String): AiAssistanceMode = entries.firstOrNull { it.id == id } ?: ON_DEMAND
    }
}

enum class PublishingPlatform(val id: String, val labelAr: String) {
    UNIVERSAL("universal", "متعدد المنصات"),
    YOUTUBE("youtube", "YouTube"),
    YOUTUBE_SHORTS("youtube_shorts", "Shorts"),
    INSTAGRAM_REELS("instagram_reels", "Reels"),
    TIKTOK("tiktok", "TikTok"),
    FACEBOOK("facebook", "Facebook"),
    LINKEDIN("linkedin", "LinkedIn"),
    WEBSITE("website", "موقع / دورة");

    companion object {
        fun fromId(id: String): PublishingPlatform = entries.firstOrNull { it.id == id } ?: UNIVERSAL
    }
}

enum class CreativeTone(val id: String, val labelAr: String) {
    CLEAR("clear", "واضح ومباشر"),
    ACADEMIC("academic", "أكاديمي"),
    FRIENDLY("friendly", "ودي"),
    ENERGETIC("energetic", "حماسي"),
    CINEMATIC("cinematic", "سينمائي"),
    PREMIUM("premium", "فاخر واحترافي"),
    PERSUASIVE("persuasive", "إقناعي");

    companion object {
        fun fromId(id: String): CreativeTone = entries.firstOrNull { it.id == id } ?: CLEAR
    }
}

data class ContentWorkflowProfile(
    val purpose: ContentPurpose = ContentPurpose.EDUCATION,
    val aiAssistanceMode: AiAssistanceMode = AiAssistanceMode.ON_DEMAND,
    val audience: String = "",
    val platform: PublishingPlatform = PublishingPlatform.UNIVERSAL,
    val tone: CreativeTone = CreativeTone.CLEAR,
    val callToAction: String = "",
    val brandName: String = "",
    val brandGuidelines: String = "",
)

data class StudioProject(
    val id: String = UUID.randomUUID().toString(),
    val schemaVersion: Int = 3,
    val title: String,
    val description: String = "",
    val domain: StudioDomain = StudioDomain.GENERAL,
    val language: AppLanguage = AppLanguage.AR,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.LANDSCAPE_16_9,
    val boardTheme: BoardTheme = BoardTheme.WHITEBOARD,
    val fontStyle: BoardFontStyle = BoardFontStyle.CAIRO,
    val handStyle: HandStyle = HandStyle.MARKER,
    val enableVoice: Boolean = true,
    val geminiVoiceName: String = "Kore",
    val musicPath: String = "",
    val musicVolume: Float = 0.25f,
    /** Automatically lower background music while spoken narration is active. */
    val musicDuckingEnabled: Boolean = true,
    /** Music gain while narration is active (0 = silent, 1 = no reduction). */
    val musicDuckingLevel: Float = 0.45f,
    val musicDuckingAttackMs: Int = 140,
    val musicDuckingReleaseMs: Int = 420,
    val scenes: List<StudioScene> = emptyList(),
    val references: List<ScientificReference> = emptyList(),
    val quizQuestions: List<QuizQuestion> = emptyList(),
    val contentProfile: ContentWorkflowProfile = ContentWorkflowProfile(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val totalDurationSeconds: Float
        get() = scenes.sumOf { it.durationSec.toDouble() }.toFloat()

    companion object {
        /**
         * Builds a rich layered StudioScene from concise educational content
         * (used by AI Storyboard generator and verbatim text splitter).
         */
        fun buildEducationalScene(
            title: String,
            explanation: String,
            narration: String,
            sketchId: String,
            keyPoints: List<String>,
            accent: SketchAccent,
            durationSec: Float,
            customStrokes: List<CustomStroke> = emptyList(),
            zoomEffect: Boolean = false,
            aspectRatio: AspectRatioPreset = AspectRatioPreset.LANDSCAPE_16_9,
        ): StudioScene {
            val elements = mutableListOf<CanvasElement>()
            val drawDur = (durationSec * 0.34f).coerceIn(1.8f, 3.6f)
            val titleStart = (drawDur * 0.65f).coerceAtLeast(1.0f)
            val titleDur = (durationSec * 0.22f).coerceIn(1.2f, 2.2f)
            val bodyStart = (titleStart + titleDur * 0.65f)
            val bodyDur = (durationSec * 0.24f).coerceIn(1.4f, 2.8f)
            val isPortrait = aspectRatio == AspectRatioPreset.PORTRAIT_9_16
            val isSquare = aspectRatio == AspectRatioPreset.SQUARE_1_1

            // Main hand-drawn illustration
            elements.add(
                CanvasElement(
                    type = ElementType.SKETCH,
                    x = if (isPortrait || isSquare) 0.50f else 0.24f,
                    y = when {
                        isPortrait -> 0.24f
                        isSquare -> 0.27f
                        else -> 0.52f
                    },
                    scale = when {
                        isPortrait -> 0.92f
                        isSquare -> 0.86f
                        else -> 1.05f
                    },
                    startTimeSec = 0.1f,
                    durationSec = drawDur,
                    animation = ElementAnimation.DRAW_HAND,
                    colorHex = accent.colorHex,
                    sketchId = sketchId,
                    customStrokes = customStrokes,
                    zIndex = 1,
                )
            )

            // Headline text
            elements.add(
                CanvasElement(
                    type = ElementType.TEXT,
                    x = if (isPortrait || isSquare) 0.50f else 0.68f,
                    y = when {
                        isPortrait -> 0.49f
                        isSquare -> 0.54f
                        else -> 0.28f
                    },
                    scale = 1f,
                    startTimeSec = titleStart,
                    durationSec = titleDur,
                    animation = ElementAnimation.TYPEWRITER,
                    colorHex = accent.colorHex,
                    text = title,
                    fontSizeSp = if (isPortrait) 40f else 44f,
                    isBold = true,
                    widthNorm = if (isPortrait || isSquare) 0.84f else 0.52f,
                    zIndex = 2,
                )
            )

            // Explanation paragraph beneath title
            if (explanation.isNotBlank()) {
                elements.add(
                    CanvasElement(
                        type = ElementType.TEXT,
                        x = if (isPortrait || isSquare) 0.50f else 0.68f,
                        y = when {
                            isPortrait -> 0.63f
                            isSquare -> 0.69f
                            else -> 0.51f
                        },
                        scale = 1f,
                        startTimeSec = bodyStart,
                        durationSec = bodyDur,
                        animation = ElementAnimation.TYPEWRITER,
                        colorHex = 0xFF14213D,
                        text = explanation,
                        fontSizeSp = if (isPortrait) 26f else 25f,
                        isBold = false,
                        widthNorm = if (isPortrait || isSquare) 0.84f else 0.52f,
                        zIndex = 3,
                    )
                )
            }

            // Key point pills / bullets
            val bulletStartBase = (bodyStart + bodyDur * 0.65f).coerceAtMost(durationSec - 1.2f)
            keyPoints.take(3).forEachIndexed { idx, point ->
                elements.add(
                    CanvasElement(
                        type = ElementType.TEXT,
                        x = if (isPortrait || isSquare) 0.50f else 0.68f,
                        y = when {
                            isPortrait -> 0.77f + idx * 0.068f
                            isSquare -> 0.82f + idx * 0.065f
                            else -> 0.71f + idx * 0.085f
                        },
                        scale = 1f,
                        startTimeSec = (bulletStartBase + idx * 0.45f).coerceAtMost(durationSec - 0.6f),
                        durationSec = 1.0f,
                        animation = if (isPortrait) ElementAnimation.SLIDE_UP else ElementAnimation.SLIDE_RIGHT,
                        colorHex = accent.colorHex,
                        text = "• $point",
                        fontSizeSp = if (isPortrait) 23f else 22f,
                        isBold = true,
                        widthNorm = if (isPortrait || isSquare) 0.82f else 0.50f,
                        zIndex = 4 + idx,
                    )
                )
            }

            return StudioScene(
                title = title,
                narration = narration.ifBlank { "$title. $explanation" },
                durationSec = durationSec.coerceIn(4f, 20f),
                transition = TransitionType.FADE,
                cameraStart = CameraKeyframe(zoom = if (zoomEffect) 1.08f else 1f, panX = if (zoomEffect && !isPortrait) -0.04f else 0f, panY = if (zoomEffect && isPortrait) -0.03f else 0f),
                cameraEnd = CameraKeyframe(zoom = 1f, panX = 0f, panY = 0f),
                elements = elements,
            )
        }
    }
}

/**
 * Smartly reflows scene elements when the user switches orientation
 * between Landscape (16:9), Portrait (9:16), and Square (1:1).
 */
object StudioLayoutReflow {
    fun reflowSceneForAspect(scene: StudioScene, target: AspectRatioPreset): StudioScene {
        val visuals = scene.elements.filter { it.type != ElementType.TEXT }.sortedBy { it.zIndex }
        val texts = scene.elements.filter { it.type == ElementType.TEXT }.sortedBy { it.zIndex }
        if (scene.elements.isEmpty()) return scene

        val updatedMap = mutableMapOf<String, CanvasElement>()
        when (target) {
            AspectRatioPreset.PORTRAIT_9_16 -> {
                visuals.forEachIndexed { idx, el ->
                    val yPos = if (visuals.size == 1) 0.24f else (0.19f + idx * 0.14f).coerceAtMost(0.42f)
                    updatedMap[el.id] = el.copy(x = 0.50f, y = yPos, scale = el.scale.coerceAtMost(1.0f))
                }
                texts.forEachIndexed { idx, el ->
                    val yPos = when (idx) {
                        0 -> 0.49f
                        1 -> 0.63f
                        else -> (0.76f + (idx - 2) * 0.068f).coerceAtMost(0.92f)
                    }
                    updatedMap[el.id] = el.copy(
                        x = 0.50f,
                        y = yPos,
                        widthNorm = 0.84f,
                        fontSizeSp = if (idx == 0) el.fontSizeSp.coerceAtMost(42f) else el.fontSizeSp.coerceAtMost(28f),
                    )
                }
            }
            AspectRatioPreset.SQUARE_1_1 -> {
                visuals.forEachIndexed { idx, el ->
                    val yPos = if (visuals.size == 1) 0.27f else (0.22f + idx * 0.12f).coerceAtMost(0.44f)
                    updatedMap[el.id] = el.copy(x = 0.50f, y = yPos, scale = el.scale.coerceAtMost(0.92f))
                }
                texts.forEachIndexed { idx, el ->
                    val yPos = when (idx) {
                        0 -> 0.53f
                        1 -> 0.68f
                        else -> (0.81f + (idx - 2) * 0.065f).coerceAtMost(0.93f)
                    }
                    updatedMap[el.id] = el.copy(x = 0.50f, y = yPos, widthNorm = 0.84f)
                }
            }
            AspectRatioPreset.LANDSCAPE_16_9 -> {
                visuals.forEachIndexed { idx, el ->
                    val yPos = if (visuals.size == 1) 0.52f else (0.34f + idx * 0.30f).coerceAtMost(0.78f)
                    updatedMap[el.id] = el.copy(x = 0.24f, y = yPos, scale = el.scale.coerceIn(0.85f, 1.15f))
                }
                texts.forEachIndexed { idx, el ->
                    val yPos = when (idx) {
                        0 -> 0.28f
                        1 -> 0.51f
                        else -> (0.71f + (idx - 2) * 0.085f).coerceAtMost(0.90f)
                    }
                    updatedMap[el.id] = el.copy(x = 0.68f, y = yPos, widthNorm = 0.52f)
                }
            }
        }
        return scene.copy(elements = scene.elements.map { updatedMap[it.id] ?: it })
    }
}
