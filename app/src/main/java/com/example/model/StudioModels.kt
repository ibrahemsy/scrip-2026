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
    val ratio: Float,
    val width720: Int,
    val height720: Int,
    val width1080: Int,
    val height1080: Int,
) {
    LANDSCAPE_16_9("16_9", "16:9", 16f / 9f, 1280, 720, 1920, 1080),
    PORTRAIT_9_16("9_16", "9:16", 9f / 16f, 720, 1280, 1080, 1920),
    SQUARE_1_1("1_1", "1:1", 1f, 720, 720, 1080, 1080);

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
    ROUND_RECT("round_rect", "مستطيل"),
    CIRCLE("circle", "دائرة"),
    ARROW_RIGHT("arrow_right", "سهم"),
    STAR("star", "نجمة"),
    CALLOUT("callout", "فقاعة شرح");

    companion object {
        fun fromId(id: String): ShapeKind = entries.firstOrNull { it.id == id } ?: ROUND_RECT
    }
}

enum class ElementAnimation(val id: String, val labelAr: String) {
    DRAW_HAND("draw_hand", "رسم باليد"),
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

enum class TransitionType(val id: String, val labelAr: String) {
    NONE("none", "مباشر"),
    FADE("fade", "تلاشي"),
    SLIDE_RTL("slide_rtl", "انزلاق جانبي"),
    ZOOM("zoom", "تقريب");

    companion object {
        fun fromId(id: String): TransitionType = entries.firstOrNull { it.id == id } ?: FADE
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
    val animation: ElementAnimation = ElementAnimation.DRAW_HAND,
    val colorHex: Long = 0xFF14213D,
    val text: String = "",
    val fontSizeSp: Float = 36f,
    val isBold: Boolean = true,
    val widthNorm: Float = 0.52f,
    val sketchId: String = "lightbulb",
    val imageUri: String = "",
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
)

data class StudioScene(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val narration: String = "",
    val durationSec: Float = 8f,
    val transition: TransitionType = TransitionType.FADE,
    val cameraStart: CameraKeyframe = CameraKeyframe(1f, 0f, 0f),
    val cameraEnd: CameraKeyframe = CameraKeyframe(1f, 0f, 0f),
    val elements: List<CanvasElement> = emptyList(),
    val audioClips: List<AudioClip> = emptyList(),
)

data class StudioProject(
    val id: String = UUID.randomUUID().toString(),
    val schemaVersion: Int = 2,
    val title: String,
    val description: String = "",
    val language: AppLanguage = AppLanguage.AR,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.LANDSCAPE_16_9,
    val boardTheme: BoardTheme = BoardTheme.WHITEBOARD,
    val fontStyle: BoardFontStyle = BoardFontStyle.CAIRO,
    val handStyle: HandStyle = HandStyle.MARKER,
    val enableVoice: Boolean = true,
    val musicPath: String = "",
    val musicVolume: Float = 0.25f,
    val scenes: List<StudioScene> = emptyList(),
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
        ): StudioScene {
            val elements = mutableListOf<CanvasElement>()
            val drawDur = (durationSec * 0.34f).coerceIn(1.8f, 3.6f)
            val titleStart = (drawDur * 0.65f).coerceAtLeast(1.0f)
            val titleDur = (durationSec * 0.22f).coerceIn(1.2f, 2.2f)
            val bodyStart = (titleStart + titleDur * 0.65f)
            val bodyDur = (durationSec * 0.24f).coerceIn(1.4f, 2.8f)

            // Main hand-drawn illustration on the left side
            elements.add(
                CanvasElement(
                    type = ElementType.SKETCH,
                    x = 0.24f,
                    y = 0.52f,
                    scale = 1.05f,
                    startTimeSec = 0.1f,
                    durationSec = drawDur,
                    animation = ElementAnimation.DRAW_HAND,
                    colorHex = accent.colorHex,
                    sketchId = sketchId,
                    customStrokes = customStrokes,
                    zIndex = 1,
                )
            )

            // Headline text on the right side
            elements.add(
                CanvasElement(
                    type = ElementType.TEXT,
                    x = 0.68f,
                    y = 0.28f,
                    scale = 1f,
                    startTimeSec = titleStart,
                    durationSec = titleDur,
                    animation = ElementAnimation.TYPEWRITER,
                    colorHex = accent.colorHex,
                    text = title,
                    fontSizeSp = 44f,
                    isBold = true,
                    widthNorm = 0.52f,
                    zIndex = 2,
                )
            )

            // Explanation paragraph beneath title
            if (explanation.isNotBlank()) {
                elements.add(
                    CanvasElement(
                        type = ElementType.TEXT,
                        x = 0.68f,
                        y = 0.51f,
                        scale = 1f,
                        startTimeSec = bodyStart,
                        durationSec = bodyDur,
                        animation = ElementAnimation.TYPEWRITER,
                        colorHex = 0xFF14213D,
                        text = explanation,
                        fontSizeSp = 25f,
                        isBold = false,
                        widthNorm = 0.52f,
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
                        x = 0.68f,
                        y = 0.71f + idx * 0.085f,
                        scale = 1f,
                        startTimeSec = (bulletStartBase + idx * 0.45f).coerceAtMost(durationSec - 0.6f),
                        durationSec = 1.0f,
                        animation = ElementAnimation.SLIDE_RIGHT,
                        colorHex = accent.colorHex,
                        text = "• $point",
                        fontSizeSp = 22f,
                        isBold = true,
                        widthNorm = 0.50f,
                        zIndex = 4 + idx,
                    )
                )
            }

            return StudioScene(
                title = title,
                narration = narration.ifBlank { "$title. $explanation" },
                durationSec = durationSec.coerceIn(4f, 20f),
                transition = TransitionType.FADE,
                cameraStart = CameraKeyframe(zoom = if (zoomEffect) 1.08f else 1f, panX = if (zoomEffect) -0.04f else 0f, panY = 0f),
                cameraEnd = CameraKeyframe(zoom = 1f, panX = 0f, panY = 0f),
                elements = elements,
            )
        }
    }
}
