package com.example.presentation

import java.util.UUID

enum class SlideObjectKind(val id: String, val labelAr: String) {
    TEXT("text", "مربع نص"),
    RECTANGLE("rectangle", "مستطيل"),
    ELLIPSE("ellipse", "دائرة أو شكل بيضوي"),
    LINE("line", "خط"),
    IMAGE("image", "صورة"),
    TABLE("table", "جدول"),
    CHART("chart", "رسم بياني");

    companion object {
        fun fromId(id: String): SlideObjectKind =
            entries.firstOrNull { it.id == id } ?: TEXT
    }
}

enum class SlideTemplate(val id: String, val labelAr: String) {
    BLANK("blank", "شريحة فارغة"),
    TITLE("title", "عنوان رئيسي"),
    TITLE_CONTENT("title_content", "عنوان ومحتوى"),
    TWO_COLUMNS("two_columns", "عمودان للمقارنة"),
    SECTION("section", "فاصل قسم"),
    IMAGE_CAPTION("image_caption", "صورة مع شرح");

    companion object {
        fun fromId(id: String): SlideTemplate = entries.firstOrNull { it.id == id } ?: BLANK
    }
}

object SlideTemplateFactory {
    fun create(template: SlideTemplate, slideNumber: Int): PresentationSlide {
        val title = "الشريحة $slideNumber"
        val objects = when (template) {
            SlideTemplate.BLANK -> emptyList()
            SlideTemplate.TITLE -> listOf(
                SlideObject(
                    x = 700, y = 1700, width = 8600, height = 1700,
                    text = "عنوان العرض التقديمي",
                    fontSizePt = 38f, bold = true, align = "center",
                    textColor = 0xFF14213DL,
                ),
                SlideObject(
                    x = 1300, y = 3900, width = 7400, height = 1000,
                    text = "العنوان الفرعي أو اسم مقدم العرض",
                    fontSizePt = 22f, align = "center",
                    textColor = 0xFF64748BL, zOrder = 1,
                ),
            )
            SlideTemplate.TITLE_CONTENT -> listOf(
                SlideObject(
                    x = 600, y = 450, width = 8800, height = 1100,
                    text = "عنوان الشريحة",
                    fontSizePt = 28f, bold = true,
                    textColor = 0xFF14213DL,
                ),
                SlideObject(
                    x = 900, y = 1900, width = 8200, height = 6900,
                    text = "اكتب المحتوى الرئيسي هنا\\n\\n• الفكرة الأولى\\n• الفكرة الثانية\\n• الفكرة الثالثة",
                    fontSizePt = 21f, align = "right",
                    textColor = 0xFF334155L, zOrder = 1,
                ),
            )
            SlideTemplate.TWO_COLUMNS -> listOf(
                SlideObject(x = 600, y = 400, width = 8800, height = 1000, text = "مقارنة بين موضوعين", fontSizePt = 28f, bold = true, align = "center"),
                SlideObject(x = 500, y = 1800, width = 4300, height = 6500, text = "العمود الأول\\n\\nاكتب النقاط هنا", fontSizePt = 20f, align = "center", fillColor = 0xFFEFF6FFL, lineColor = 0xFF2563EBL, zOrder = 1),
                SlideObject(x = 5200, y = 1800, width = 4300, height = 6500, text = "العمود الثاني\\n\\nاكتب النقاط هنا", fontSizePt = 20f, align = "center", fillColor = 0xFFECFDF5L, lineColor = 0xFF059669L, zOrder = 2),
            )
            SlideTemplate.SECTION -> listOf(
                SlideObject(x = 1200, y = 1600, width = 7600, height = 900, text = "القسم الأول", fontSizePt = 20f, bold = true, align = "center", textColor = 0xFF2563EBL),
                SlideObject(x = 800, y = 3000, width = 8400, height = 1900, text = "عنوان القسم", fontSizePt = 42f, bold = true, align = "center", textColor = 0xFF0F172AL, zOrder = 1),
                SlideObject(x = 2400, y = 5400, width = 5200, height = 700, text = "تمهيد مختصر للقسم", fontSizePt = 18f, align = "center", textColor = 0xFF64748BL, zOrder = 2),
            )
            SlideTemplate.IMAGE_CAPTION -> listOf(
                SlideObject(x = 500, y = 400, width = 9000, height = 800, text = "عنوان الصورة", fontSizePt = 26f, bold = true, align = "center"),
                SlideObject(kind = SlideObjectKind.RECTANGLE, x = 1200, y = 1450, width = 7600, height = 5800, fillColor = 0xFFF1F5F9L, lineColor = 0xFF94A3B8L, zOrder = 1, text = "أدرج صورة مكان هذا الإطار", fontSizePt = 18f, textColor = 0xFF64748BL, align = "center"),
                SlideObject(x = 1200, y = 7700, width = 7600, height = 1000, text = "شرح أو تعليق للصورة", fontSizePt = 17f, align = "center", textColor = 0xFF475569L, zOrder = 2),
            )
        }
        return PresentationSlide(title = title, objects = objects)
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
    val chartType: String = "column",
    val chartLabels: List<String> = emptyList(),
    val chartValues: List<Float> = emptyList(),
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
                                    put("chartType", item.chartType)
                                    put("chartLabels", org.json.JSONArray(item.chartLabels))
                                    put("chartValues", org.json.JSONArray().apply { item.chartValues.forEach { put(it.toDouble()) } })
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
                    chartType = obj.optString("chartType", "column").takeIf { it in setOf("column", "line") } ?: "column",
                    chartLabels = (obj.optJSONArray("chartLabels") ?: org.json.JSONArray()).let { labels ->
                        (0 until labels.length()).map { labels.optString(it, "") }.take(40)
                    },
                    chartValues = (obj.optJSONArray("chartValues") ?: org.json.JSONArray()).let { values ->
                        (0 until values.length()).map { values.optDouble(it, 0.0).toFloat().coerceIn(-1_000_000f, 1_000_000f) }.take(40)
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
