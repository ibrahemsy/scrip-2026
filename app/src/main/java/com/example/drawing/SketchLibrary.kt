package com.example.drawing

import android.graphics.Path
import android.graphics.RectF

data class SketchStroke(
    val path: Path,
    val useAccent: Boolean = false,
    val strokeWidthScale: Float = 1f,
)

data class SketchAsset(
    val id: String,
    val labelAr: String,
    val categoryAr: String,
    val keywords: List<String>,
    val builder: () -> List<SketchStroke>,
)

internal fun pathOf(block: Path.() -> Unit): Path = Path().apply(block)
internal fun stroke(useAccent: Boolean = false, width: Float = 1f, block: Path.() -> Unit): SketchStroke =
    SketchStroke(path = pathOf(block), useAccent = useAccent, strokeWidthScale = width)

object SketchLibrary {
    val assets: List<SketchAsset> by lazy {
        coreAssets() + extendedAssets() + specializedAssets() + professionalAssets()
    }

    private val byId: Map<String, SketchAsset> by lazy {
        assets.associateBy { it.id }
    }

    fun allSketchIds(): List<String> = assets.map { it.id }

    fun contains(id: String): Boolean = byId.containsKey(id)

    fun get(id: String): SketchAsset = byId[id] ?: assets.first()

    fun buildStrokes(id: String): List<SketchStroke> = get(id).builder()

    fun suggestSketchForText(text: String, fallbackIndex: Int): String {
        val lower = text.lowercase()
        val matched = assets.firstOrNull { asset ->
            asset.keywords.any { kw -> lower.contains(kw) }
        }
        return matched?.id ?: assets[fallbackIndex % assets.size].id
    }

    private fun coreAssets(): List<SketchAsset> = listOf(
        SketchAsset("lightbulb", "فكرة", "إبداع", listOf("فكرة", "ابتكار", "ذكاء", "مصباح", "idea", "light")) {
            listOf(
                stroke(width = 1.15f) {
                    addArc(RectF(28f, 18f, 72f, 62f), 132f, 276f)
                    lineTo(62f, 69f)
                    lineTo(38f, 69f)
                    close()
                },
                stroke(useAccent = true) {
                    moveTo(41f, 76f); lineTo(59f, 76f)
                    moveTo(43f, 83f); lineTo(57f, 83f)
                    moveTo(46f, 89f); lineTo(54f, 89f)
                },
                stroke(useAccent = true, width = 0.85f) {
                    moveTo(50f, 67f); lineTo(50f, 47f)
                    moveTo(43f, 45f); quadTo(47f, 38f, 50f, 47f)
                    quadTo(53f, 38f, 57f, 45f)
                },
                stroke(useAccent = true, width = 0.8f) {
                    moveTo(50f, 6f); lineTo(50f, 13f)
                    moveTo(22f, 15f); lineTo(27f, 20f)
                    moveTo(78f, 15f); lineTo(73f, 20f)
                    moveTo(10f, 40f); lineTo(18f, 40f)
                    moveTo(82f, 40f); lineTo(90f, 40f)
                },
            )
        },
        SketchAsset("atom", "ذرة وعلوم", "علوم", listOf("ذرة", "علوم", "كيمياء", "فيزياء", "إلكترون", "atom", "science")) {
            listOf(
                stroke(useAccent = true, width = 1.1f) { addCircle(50f, 50f, 7f, Path.Direction.CW) },
                stroke { addOval(RectF(14f, 34f, 86f, 66f), Path.Direction.CW) },
                stroke {
                    val p = pathOf { addOval(RectF(14f, 34f, 86f, 66f), Path.Direction.CW) }
                    val m = android.graphics.Matrix().apply { setRotate(60f, 50f, 50f) }
                    p.transform(m)
                    addPath(p)
                },
                stroke {
                    val p = pathOf { addOval(RectF(14f, 34f, 86f, 66f), Path.Direction.CW) }
                    val m = android.graphics.Matrix().apply { setRotate(120f, 50f, 50f) }
                    p.transform(m)
                    addPath(p)
                },
                stroke(useAccent = true) {
                    addCircle(82f, 50f, 3.2f, Path.Direction.CW)
                    addCircle(32f, 22f, 3.2f, Path.Direction.CW)
                    addCircle(32f, 78f, 3.2f, Path.Direction.CW)
                },
            )
        },
        SketchAsset("water_cycle", "دورة الماء", "طبيعة", listOf("ماء", "تبخر", "سحب", "مطر", "بحر", "water", "rain")) {
            listOf(
                stroke(useAccent = true) {
                    addCircle(24f, 24f, 9f, Path.Direction.CW)
                    moveTo(24f, 9f); lineTo(24f, 12f)
                    moveTo(10f, 24f); lineTo(13f, 24f)
                    moveTo(14f, 14f); lineTo(16f, 16f)
                },
                stroke(width = 1.1f) {
                    moveTo(46f, 32f)
                    quadTo(44f, 20f, 56f, 20f)
                    quadTo(62f, 10f, 74f, 16f)
                    quadTo(88f, 16f, 86f, 30f)
                    quadTo(88f, 36f, 76f, 36f)
                    lineTo(52f, 36f)
                    quadTo(44f, 36f, 46f, 32f)
                },
                stroke(useAccent = true, width = 0.85f) {
                    moveTo(54f, 43f); lineTo(51f, 51f)
                    moveTo(64f, 43f); lineTo(61f, 52f)
                    moveTo(74f, 43f); lineTo(71f, 51f)
                },
                stroke(width = 1.05f) {
                    moveTo(12f, 76f)
                    quadTo(22f, 68f, 32f, 76f)
                    quadTo(42f, 84f, 52f, 76f)
                    quadTo(62f, 68f, 72f, 76f)
                    quadTo(82f, 84f, 90f, 76f)
                    moveTo(12f, 86f)
                    quadTo(22f, 78f, 32f, 86f)
                    quadTo(42f, 94f, 52f, 86f)
                    quadTo(62f, 78f, 72f, 86f)
                    quadTo(82f, 94f, 90f, 86f)
                },
                stroke(useAccent = true, width = 0.9f) {
                    moveTo(28f, 64f); quadTo(22f, 52f, 34f, 42f)
                    lineTo(30f, 42f); moveTo(34f, 42f); lineTo(34f, 47f)
                },
            )
        },
        SketchAsset("plant", "نبات ونمو", "طبيعة", listOf("نبات", "شجر", "ضوئي", "ورقة", "بذرة", "زهرة", "plant", "leaf")) {
            listOf(
                stroke(width = 1.15f) {
                    moveTo(50f, 86f); quadTo(49f, 56f, 50f, 24f)
                },
                stroke(useAccent = true, width = 1.05f) {
                    moveTo(50f, 62f)
                    quadTo(22f, 60f, 20f, 38f)
                    quadTo(42f, 36f, 50f, 62f)
                },
                stroke(useAccent = true, width = 1.05f) {
                    moveTo(50f, 48f)
                    quadTo(78f, 46f, 80f, 24f)
                    quadTo(58f, 22f, 50f, 48f)
                },
                stroke {
                    moveTo(30f, 86f); lineTo(70f, 86f)
                    moveTo(34f, 86f); lineTo(38f, 74f); lineTo(62f, 74f); lineTo(66f, 86f)
                },
            )
        },
        SketchAsset("sun", "شمس وطاقة", "طبيعة", listOf("شمس", "ضوء", "نهار", "حرارة", "طاقة", "sun")) {
            listOf(
                stroke(useAccent = true, width = 1.2f) { addCircle(50f, 50f, 18f, Path.Direction.CW) },
                stroke(useAccent = true, width = 0.9f) {
                    moveTo(50f, 14f); lineTo(50f, 25f)
                    moveTo(50f, 75f); lineTo(50f, 86f)
                    moveTo(14f, 50f); lineTo(25f, 50f)
                    moveTo(75f, 50f); lineTo(86f, 50f)
                },
                stroke(width = 0.9f) {
                    moveTo(25f, 25f); lineTo(32f, 32f)
                    moveTo(68f, 68f); lineTo(75f, 75f)
                    moveTo(75f, 25f); lineTo(68f, 32f)
                    moveTo(32f, 68f); lineTo(25f, 75f)
                },
            )
        },
        SketchAsset("cloud_rain", "غيمة ومطر", "طبيعة", listOf("غيم", "سحاب", "طقس", "مطر", "ثلج", "cloud")) {
            listOf(
                stroke(width = 1.15f) {
                    moveTo(24f, 56f)
                    quadTo(12f, 56f, 14f, 42f)
                    quadTo(16f, 30f, 30f, 32f)
                    quadTo(38f, 16f, 56f, 20f)
                    quadTo(72f, 20f, 74f, 34f)
                    quadTo(88f, 34f, 86f, 48f)
                    quadTo(86f, 56f, 74f, 56f)
                    close()
                },
                stroke(useAccent = true, width = 1f) {
                    moveTo(32f, 65f); lineTo(27f, 78f)
                    moveTo(46f, 65f); lineTo(41f, 80f)
                    moveTo(60f, 65f); lineTo(55f, 78f)
                    moveTo(72f, 65f); lineTo(67f, 76f)
                },
            )
        },
        SketchAsset("globe", "الكرة الأرضية", "جغرافيا", listOf("أرض", "عالم", "كوكب", "جغرافيا", "جاذبية", "globe", "earth")) {
            listOf(
                stroke(width = 1.15f) { addCircle(50f, 50f, 34f, Path.Direction.CW) },
                stroke(useAccent = true) {
                    addOval(RectF(33f, 16f, 67f, 84f), Path.Direction.CW)
                },
                stroke(width = 0.85f) {
                    moveTo(16f, 50f); lineTo(84f, 50f)
                    moveTo(21f, 34f); quadTo(50f, 40f, 79f, 34f)
                    moveTo(21f, 66f); quadTo(50f, 60f, 79f, 66f)
                },
            )
        },
        SketchAsset("book", "كتاب وتعلّم", "تعليم", listOf("كتاب", "قراءة", "درس", "تعليم", "مدرسة", "book", "learn")) {
            listOf(
                stroke(width = 1.15f) {
                    moveTo(50f, 30f)
                    quadTo(32f, 20f, 14f, 28f)
                    lineTo(14f, 76f)
                    quadTo(32f, 68f, 50f, 78f)
                    quadTo(68f, 68f, 86f, 76f)
                    lineTo(86f, 28f)
                    quadTo(68f, 20f, 50f, 30f)
                },
                stroke { moveTo(50f, 30f); lineTo(50f, 78f) },
                stroke(useAccent = true, width = 0.85f) {
                    moveTo(22f, 40f); lineTo(42f, 40f)
                    moveTo(22f, 50f); lineTo(42f, 50f)
                    moveTo(22f, 60f); lineTo(38f, 60f)
                    moveTo(58f, 40f); lineTo(78f, 40f)
                    moveTo(58f, 50f); lineTo(78f, 50f)
                    moveTo(58f, 60f); lineTo(74f, 60f)
                },
            )
        },
        SketchAsset("brain", "الدماغ والتفكير", "علوم", listOf("دماغ", "عقل", "تفكير", "ذاكرة", "تعلم", "brain", "mind")) {
            listOf(
                stroke(width = 1.1f) {
                    moveTo(49f, 24f)
                    quadTo(32f, 16f, 24f, 32f)
                    quadTo(12f, 38f, 18f, 54f)
                    quadTo(18f, 70f, 34f, 72f)
                    quadTo(40f, 82f, 49f, 76f)
                    lineTo(49f, 24f)
                },
                stroke(width = 1.1f) {
                    moveTo(51f, 24f)
                    quadTo(68f, 16f, 76f, 32f)
                    quadTo(88f, 38f, 82f, 54f)
                    quadTo(82f, 70f, 66f, 72f)
                    quadTo(60f, 82f, 51f, 76f)
                    lineTo(51f, 24f)
                },
                stroke(useAccent = true, width = 0.85f) {
                    moveTo(28f, 44f); quadTo(36f, 38f, 42f, 46f)
                    moveTo(26f, 58f); quadTo(34f, 62f, 42f, 56f)
                    moveTo(72f, 44f); quadTo(64f, 38f, 58f, 46f)
                    moveTo(74f, 58f); quadTo(66f, 62f, 58f, 56f)
                },
            )
        },
        SketchAsset("robot", "ذكاء اصطناعي", "تقنية", listOf("روبوت", "اصطناعي", "آلة", "برمجة", "تقنية", "ai", "robot")) {
            listOf(
                stroke(width = 1.15f) { addRoundRect(RectF(22f, 30f, 78f, 76f), 10f, 10f, Path.Direction.CW) },
                stroke(useAccent = true) {
                    moveTo(50f, 30f); lineTo(50f, 18f)
                    addCircle(50f, 14f, 4f, Path.Direction.CW)
                },
                stroke(useAccent = true, width = 1.1f) {
                    addCircle(38f, 48f, 5.5f, Path.Direction.CW)
                    addCircle(62f, 48f, 5.5f, Path.Direction.CW)
                },
                stroke {
                    moveTo(36f, 64f); lineTo(64f, 64f)
                    moveTo(14f, 48f); lineTo(22f, 48f)
                    moveTo(78f, 48f); lineTo(86f, 48f)
                    moveTo(34f, 84f); lineTo(66f, 84f)
                },
            )
        },
        SketchAsset("gear", "آلية وعمل", "تقنية", listOf("ترس", "نظام", "آلية", "تشغيل", "صناعة", "gear")) {
            listOf(
                stroke(width = 1.1f) {
                    val cx = 50f; val cy = 50f
                    val outer = 34f; val inner = 25f
                    val teeth = 8
                    for (i in 0 until teeth) {
                        val a0 = (i * 2 * Math.PI / teeth) - 0.16
                        val a1 = (i * 2 * Math.PI / teeth) + 0.16
                        val a2 = ((i + 0.5) * 2 * Math.PI / teeth) - 0.16
                        val a3 = ((i + 0.5) * 2 * Math.PI / teeth) + 0.16
                        val x0 = cx + (outer * Math.cos(a0)).toFloat()
                        val y0 = cy + (outer * Math.sin(a0)).toFloat()
                        if (i == 0) moveTo(x0, y0) else lineTo(x0, y0)
                        lineTo(cx + (outer * Math.cos(a1)).toFloat(), cy + (outer * Math.sin(a1)).toFloat())
                        lineTo(cx + (inner * Math.cos(a2)).toFloat(), cy + (inner * Math.sin(a2)).toFloat())
                        lineTo(cx + (inner * Math.cos(a3)).toFloat(), cy + (inner * Math.sin(a3)).toFloat())
                    }
                    close()
                },
                stroke(useAccent = true, width = 1.15f) { addCircle(50f, 50f, 12f, Path.Direction.CW) },
            )
        },
        SketchAsset("chart_up", "نمو وإحصاء", "أعمال", listOf("رسم", "إحصاء", "نمو", "بيانات", "نجاح", "chart", "growth")) {
            listOf(
                stroke(width = 1.15f) {
                    moveTo(16f, 18f); lineTo(16f, 82f); lineTo(86f, 82f)
                },
                stroke {
                    addRect(RectF(26f, 60f, 38f, 82f), Path.Direction.CW)
                    addRect(RectF(45f, 46f, 57f, 82f), Path.Direction.CW)
                    addRect(RectF(64f, 30f, 76f, 82f), Path.Direction.CW)
                },
                stroke(useAccent = true, width = 1.1f) {
                    moveTo(24f, 52f); lineTo(46f, 38f); lineTo(56f, 42f); lineTo(80f, 18f)
                    moveTo(70f, 18f); lineTo(80f, 18f); lineTo(80f, 28f)
                },
            )
        },
        SketchAsset("rocket", "انطلاق وفضاء", "علوم", listOf("صاروخ", "فضاء", "انطلاق", "مستقبل", "هدف", "rocket", "space")) {
            listOf(
                stroke(width = 1.15f) {
                    moveTo(50f, 12f)
                    quadTo(68f, 30f, 64f, 66f)
                    lineTo(36f, 66f)
                    quadTo(32f, 30f, 50f, 12f)
                },
                stroke(useAccent = true) { addCircle(50f, 40f, 7.5f, Path.Direction.CW) },
                stroke {
                    moveTo(36f, 50f); lineTo(22f, 68f); lineTo(36f, 64f)
                    moveTo(64f, 50f); lineTo(78f, 68f); lineTo(64f, 64f)
                },
                stroke(useAccent = true, width = 1f) {
                    moveTo(42f, 70f); quadTo(50f, 92f, 58f, 70f)
                    moveTo(47f, 70f); quadTo(50f, 82f, 53f, 70f)
                },
            )
        },
        SketchAsset("heart", "صحة وقلب", "صحة", listOf("قلب", "صحة", "دم", "نبض", "حياة", "heart", "health")) {
            listOf(
                stroke(useAccent = true, width = 1.2f) {
                    moveTo(50f, 80f)
                    cubicTo(14f, 56f, 12f, 24f, 34f, 24f)
                    cubicTo(43f, 24f, 48f, 30f, 50f, 36f)
                    cubicTo(52f, 30f, 57f, 24f, 66f, 24f)
                    cubicTo(88f, 24f, 86f, 56f, 50f, 80f)
                },
                stroke(width = 0.9f) {
                    moveTo(22f, 50f); lineTo(36f, 50f); lineTo(42f, 38f)
                    lineTo(50f, 62f); lineTo(57f, 44f); lineTo(62f, 50f); lineTo(78f, 50f)
                },
            )
        },
    )
}
