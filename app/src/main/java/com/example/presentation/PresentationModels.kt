package com.example.presentation

import java.util.UUID

enum class SlideObjectKind(val id: String, val labelAr: String) {
    TEXT("text", "مربع نص"),
    RECTANGLE("rectangle", "مستطيل"),
    ELLIPSE("ellipse", "دائرة أو شكل بيضوي"),
    LINE("line", "خط"),
    IMAGE("image", "صورة"),
    TABLE("table", "جدول");

    companion object {
        fun fromId(id: String): SlideObjectKind =
            entries.firstOrNull { it.id == id } ?: TEXT
    }
}

enum class SlideTransition(val id: String, val labelAr: String) {
    NONE("none", "بدون"),
    FADE("fade", "تلاشي"),
    PUSH("push", "دفع"),
    WIPE("wipe", "مسح"),
    ZOOM("zoom", "تكبير");

    companion object {
        fun fromId(id: String): SlideTransition =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

/**
 * A PowerPoint-like object positioned in normalized 0..10000 slide coordinates.
 * Local image files are copied into the presentation's private assets directory.
 */
data class SlideObject(
    val id: String = UUID.randomUUID().toString(),
    val kind: SlideObjectKind = SlideObjectKind.TEXT,
    val x: Int = 900,
    val y: Int = 900,
    val width: Int = 3600,
    val height: Int = 900,
    val text: String = "",
    val fillColor: Long = 0x00000000L,
    val lineColor: Long = 0xFF1F2937L,
    val textColor: Long = 0xFF111827L,
    val fontFamily: String = "Aptos",
    val fontSizePt: Float = 24f,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val align: String = "left",
    val imagePath: String = "",
    val lineWidthPt: Float = 1.5f,
    val cropLeft: Int = 0,
    val cropTop: Int = 0,
    val cropRight: Int = 0,
    val cropBottom: Int = 0,
    val tableCells: List<List<String>> = emptyList(),
    val zOrder: Int = 0,
)

data class PresentationSlide(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "شريحة جديدة",
    val backgroundColor: Long = 0xFFFFFFFFL,
    val backgroundImagePath: String = "",
    val notes: String = "",
    val transition: SlideTransition = SlideTransition.NONE,
    val objects: List<SlideObject> = emptyList(),
    val durationSeconds: Float = 5f,
)

data class PresentationDeck(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "عرض تقديمي جديد",
    val author: String = "Academiyat Studio",
    val widthEmu: Long = 12_192_000L,
    val heightEmu: Long = 6_858_000L,
    val themePrimary: Long = 0xFF2563EBL,
    val themeSecondary: Long = 0xFF0F766EL,
    val slides: List<PresentationSlide> = listOf(
        PresentationSlide(
            title = "الشريحة 1",
            objects = listOf(
                SlideObject(
                    kind = SlideObjectKind.TEXT,
                    x = 700, y = 1100, width = 8600, height = 1500,
                    text = "عنوان العرض التقديمي",
                    fontSizePt = 34f, bold = true,
                    textColor = 0xFF14213DL,
                ),
                SlideObject(
                    kind = SlideObjectKind.TEXT,
                    x = 850, y = 3300, width = 8000, height = 1300,
                    text = "ابدأ بإضافة الأفكار والنصوص والصور والأشكال إلى شرائحك.",
                    fontSizePt = 20f,
                    textColor = 0xFF475569L,
                ),
            ),
        ),
    ),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

object PresentationDeckCodec {
    fun encode(deck: PresentationDeck): String =
        org.json.JSONObject().apply {
            put("schemaVersion", 1)
            put("id", deck.id)
            put("title", deck.title)
            put("author", deck.author)
            put("widthEmu", deck.widthEmu)
            put("heightEmu", deck.heightEmu)
            put("themePrimary", deck.themePrimary)
            put("themeSecondary", deck.themeSecondary)
            put("updatedAtMillis", deck.updatedAtMillis)
            put("slides", org.json.JSONArray().apply {
                deck.slides.forEach { slide ->
                    put(org.json.JSONObject().apply {
                        put("id", slide.id)
                        put("title", slide.title)
                        put("backgroundColor", slide.backgroundColor)
                        put("backgroundImagePath", slide.backgroundImagePath)
                        put("notes", slide.notes)
                        put("transition", slide.transition.id)
                        put("durationSeconds", slide.durationSeconds.toDouble())
                        put("objects", org.json.JSONArray().apply {
                            slide.objects.forEach { item ->
                                put(org.json.JSONObject().apply {
                                    put("id", item.id)
                                    put("kind", item.kind.id)
                                    put("x", item.x)
                                    put("y", item.y)
                                    put("width", item.width)
                                    put("height", item.height)
                                    put("text", item.text)
                                    put("fillColor", item.fillColor)
                                    put("lineColor", item.lineColor)
                                    put("textColor", item.textColor)
                                    put("fontFamily", item.fontFamily)
                                    put("fontSizePt", item.fontSizePt.toDouble())
                                    put("bold", item.bold)
                                    put("italic", item.italic)
                                    put("underline", item.underline)
                                    put("align", item.align)
                                    put("imagePath", item.imagePath)
                                    put("lineWidthPt", item.lineWidthPt.toDouble())
                                    put("cropLeft", item.cropLeft)
                                    put("cropTop", item.cropTop)
                                    put("cropRight", item.cropRight)
                                    put("cropBottom", item.cropBottom)
                                    put("tableCells", org.json.JSONArray().apply { item.tableCells.forEach { row -> put(org.json.JSONArray(row)) } })
                                    put("zOrder", item.zOrder)
                                })
                            }
                        })
                    })
                }
            })
        }.toString()

    fun decode(json: String): PresentationDeck {
        val root = org.json.JSONObject(json)
        val slideArray = root.optJSONArray("slides") ?: org.json.JSONArray()
        val slides = (0 until slideArray.length()).mapNotNull { index ->
            val item = slideArray.optJSONObject(index) ?: return@mapNotNull null
            val objectsArray = item.optJSONArray("objects") ?: org.json.JSONArray()
            val objects = (0 until objectsArray.length()).mapNotNull { objectIndex ->
                val obj = objectsArray.optJSONObject(objectIndex) ?: return@mapNotNull null
                SlideObject(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    kind = SlideObjectKind.fromId(obj.optString("kind", "text")),
                    x = obj.optInt("x", 900).coerceIn(0, 10_000),
                    y = obj.optInt("y", 900).coerceIn(0, 10_000),
                    width = obj.optInt("width", 3600).coerceIn(100, 10_000),
                    height = obj.optInt("height", 900).coerceIn(100, 10_000),
                    text = obj.optString("text", ""),
                    fillColor = obj.optLong("fillColor", 0L),
                    lineColor = obj.optLong("lineColor", 0xFF1F2937L),
                    textColor = obj.optLong("textColor", 0xFF111827L),
                    fontFamily = obj.optString("fontFamily", "Aptos").take(80),
                    fontSizePt = obj.optDouble("fontSizePt", 24.0).toFloat().coerceIn(6f, 120f),
                    bold = obj.optBoolean("bold", false),
                    italic = obj.optBoolean("italic", false),
                    underline = obj.optBoolean("underline", false),
                    align = obj.optString("align", "left").takeIf {
                        it in setOf("left", "center", "right")
                    } ?: "left",
                    imagePath = obj.optString("imagePath", ""),
                    lineWidthPt = obj.optDouble("lineWidthPt", 1.5).toFloat().coerceIn(0f, 20f),
                    cropLeft = obj.optInt("cropLeft", 0).coerceIn(0, 90),
                    cropTop = obj.optInt("cropTop", 0).coerceIn(0, 90),
                    cropRight = obj.optInt("cropRight", 0).coerceIn(0, 90),
                    cropBottom = obj.optInt("cropBottom", 0).coerceIn(0, 90),
                    tableCells = (obj.optJSONArray("tableCells") ?: org.json.JSONArray()).let { rows ->
                        (0 until rows.length()).mapNotNull { rowIndex ->
                            val row = rows.optJSONArray(rowIndex) ?: return@mapNotNull null
                            (0 until row.length()).map { cellIndex -> row.optString(cellIndex, "") }
                        }
                    },
                    zOrder = obj.optInt("zOrder", objectIndex),
                )
            }
            PresentationSlide(
                id = item.optString("id", UUID.randomUUID().toString()),
                title = item.optString("title", "الشريحة ${index + 1}"),
                backgroundColor = item.optLong("backgroundColor", 0xFFFFFFFFL),
                backgroundImagePath = item.optString("backgroundImagePath", ""),
                notes = item.optString("notes", ""),
                transition = SlideTransition.fromId(item.optString("transition", "none")),
                objects = objects,
                durationSeconds = item.optDouble("durationSeconds", 5.0).toFloat().coerceIn(0.5f, 300f),
            )
        }
        return PresentationDeck(
            id = root.optString("id", UUID.randomUUID().toString()),
            title = root.optString("title", "عرض تقديمي"),
            author = root.optString("author", "Academiyat Studio"),
            widthEmu = root.optLong("widthEmu", 12_192_000L).coerceIn(1_000_000L, 30_000_000L),
            heightEmu = root.optLong("heightEmu", 6_858_000L).coerceIn(1_000_000L, 30_000_000L),
            themePrimary = root.optLong("themePrimary", 0xFF2563EBL),
            themeSecondary = root.optLong("themeSecondary", 0xFF0F766EL),
            slides = slides.ifEmpty { listOf(PresentationSlide(title = "الشريحة 1")) },
            updatedAtMillis = root.optLong("updatedAtMillis", System.currentTimeMillis()),
        )
    }
}
