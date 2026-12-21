package com.example.drawing

import android.graphics.Path
import android.graphics.RectF

internal fun extendedAssets(): List<SketchAsset> = listOf(
    SketchAsset("microscope", "مجهر وبحث", "علوم", listOf("مجهر", "مختبر", "خلية", "بحث", "تحليل", "microscope")) {
        listOf(
            stroke(width = 1.15f) {
                moveTo(30f, 84f); lineTo(72f, 84f)
                moveTo(50f, 84f); lineTo(50f, 68f)
                moveTo(34f, 66f); lineTo(64f, 66f)
            },
            stroke(useAccent = true, width = 1.1f) {
                moveTo(42f, 16f); lineTo(54f, 16f); lineTo(64f, 50f); lineTo(52f, 54f); close()
            },
            stroke {
                moveTo(58f, 34f)
                quadTo(78f, 42f, 70f, 68f)
                lineTo(62f, 84f)
            },
            stroke(useAccent = true) { moveTo(42f, 58f); lineTo(56f, 58f) },
        )
    },
    SketchAsset("dna", "حمض نووي", "علوم", listOf("وراثة", "جين", "حيوي", "خلية", "dna")) {
        listOf(
            stroke(width = 1.1f) {
                moveTo(32f, 14f)
                cubicTo(72f, 30f, 28f, 52f, 68f, 86f)
            },
            stroke(useAccent = true, width = 1.1f) {
                moveTo(68f, 14f)
                cubicTo(28f, 30f, 72f, 52f, 32f, 86f)
            },
            stroke(width = 0.8f) {
                moveTo(38f, 24f); lineTo(62f, 24f)
                moveTo(40f, 40f); lineTo(60f, 40f)
                moveTo(40f, 60f); lineTo(60f, 60f)
                moveTo(38f, 76f); lineTo(62f, 76f)
            },
        )
    },
    SketchAsset("compass", "بوصلة وتوجيه", "جغرافيا", listOf("بوصلة", "اتجاه", "رحلة", "خريطة", "استكشاف", "compass")) {
        listOf(
            stroke(width = 1.15f) { addCircle(50f, 50f, 34f, Path.Direction.CW) },
            stroke(useAccent = true, width = 1.05f) {
                moveTo(50f, 24f); lineTo(60f, 50f); lineTo(50f, 76f); lineTo(40f, 50f); close()
            },
            stroke {
                moveTo(40f, 50f); lineTo(60f, 50f)
                moveTo(50f, 16f); lineTo(50f, 21f)
                moveTo(50f, 79f); lineTo(50f, 84f)
                moveTo(16f, 50f); lineTo(21f, 50f)
                moveTo(79f, 50f); lineTo(84f, 50f)
            },
        )
    },
    SketchAsset("scale", "ميزان وعدل", "مفاهيم", listOf("ميزان", "توازن", "قانون", "مقارنة", "وزن", "scale")) {
        listOf(
            stroke(width = 1.15f) {
                moveTo(50f, 18f); lineTo(50f, 82f)
                moveTo(30f, 82f); lineTo(70f, 82f)
                moveTo(18f, 30f); lineTo(82f, 30f)
            },
            stroke(useAccent = true) {
                moveTo(22f, 30f); lineTo(14f, 56f); lineTo(30f, 56f); close()
                moveTo(12f, 56f); quadTo(22f, 66f, 32f, 56f)
            },
            stroke(useAccent = true) {
                moveTo(78f, 30f); lineTo(70f, 56f); lineTo(86f, 56f); close()
                moveTo(68f, 56f); quadTo(78f, 66f, 88f, 56f)
            },
        )
    },
    SketchAsset("clock", "وقت وتنظيم", "تنظيم", listOf("وقت", "ساعة", "تاريخ", "زمن", "تنظيم", "clock", "time")) {
        listOf(
            stroke(width = 1.15f) { addCircle(50f, 52f, 32f, Path.Direction.CW) },
            stroke(useAccent = true, width = 1.1f) {
                moveTo(50f, 52f); lineTo(50f, 32f)
                moveTo(50f, 52f); lineTo(66f, 60f)
            },
            stroke {
                moveTo(42f, 12f); lineTo(58f, 12f)
                moveTo(50f, 12f); lineTo(50f, 20f)
                moveTo(50f, 25f); lineTo(50f, 29f)
                moveTo(50f, 75f); lineTo(50f, 79f)
                moveTo(23f, 52f); lineTo(27f, 52f)
                moveTo(73f, 52f); lineTo(77f, 52f)
            },
        )
    },
    SketchAsset("magnet", "مغناطيس وجذب", "علوم", listOf("مغناطيس", "جذب", "فيزياء", "قطب", "قوة", "magnet")) {
        listOf(
            stroke(width = 1.2f) {
                moveTo(24f, 24f); lineTo(24f, 56f)
                arcTo(RectF(24f, 30f, 76f, 82f), 180f, -180f)
                lineTo(76f, 24f)
                lineTo(60f, 24f); lineTo(60f, 56f)
                arcTo(RectF(40f, 46f, 60f, 66f), 0f, 180f)
                lineTo(40f, 24f); close()
            },
            stroke(useAccent = true, width = 1.05f) {
                moveTo(24f, 36f); lineTo(40f, 36f)
                moveTo(60f, 36f); lineTo(76f, 36f)
                moveTo(32f, 16f); lineTo(32f, 10f)
                moveTo(68f, 16f); lineTo(68f, 10f)
            },
        )
    },
    SketchAsset("pyramid", "هرم ومراحل", "مفاهيم", listOf("هرم", "تاريخ", "مراحل", "مصر", "طبقات", "pyramid")) {
        listOf(
            stroke(width = 1.15f) {
                moveTo(50f, 16f); lineTo(14f, 82f); lineTo(86f, 82f); close()
            },
            stroke(useAccent = true, width = 0.95f) {
                moveTo(38f, 38f); lineTo(62f, 38f)
                moveTo(27f, 58f); lineTo(73f, 58f)
                moveTo(50f, 16f); lineTo(58f, 82f)
            },
        )
    },
    SketchAsset("graduation", "تخرج ونجاح", "تعليم", listOf("تخرج", "شهادة", "جامعة", "طالب", "نجاح", "graduation")) {
        listOf(
            stroke(width = 1.15f) {
                moveTo(50f, 22f); lineTo(88f, 40f); lineTo(50f, 58f); lineTo(12f, 40f); close()
            },
            stroke {
                moveTo(28f, 48f); lineTo(28f, 68f)
                quadTo(50f, 80f, 72f, 68f)
                lineTo(72f, 48f)
            },
            stroke(useAccent = true, width = 1.05f) {
                moveTo(82f, 43f); lineTo(82f, 68f)
                addCircle(82f, 72f, 3.5f, Path.Direction.CW)
            },
        )
    },
    SketchAsset("code", "برمجة وتطوير", "تقنية", listOf("برمجة", "كود", "تطبيق", "حاسوب", "تطوير", "code", "software")) {
        listOf(
            stroke(width = 1.15f) { addRoundRect(RectF(14f, 22f, 86f, 78f), 8f, 8f, Path.Direction.CW) },
            stroke { moveTo(14f, 34f); lineTo(86f, 34f) },
            stroke(useAccent = true, width = 1.1f) {
                moveTo(38f, 46f); lineTo(26f, 56f); lineTo(38f, 66f)
                moveTo(62f, 46f); lineTo(74f, 56f); lineTo(62f, 66f)
                moveTo(54f, 44f); lineTo(46f, 68f)
            },
        )
    },
    SketchAsset("energy", "كهرباء وطاقة", "علوم", listOf("كهرباء", "برق", "بطارية", "تيار", "شحنة", "energy", "power")) {
        listOf(
            stroke(useAccent = true, width = 1.25f) {
                moveTo(56f, 12f); lineTo(24f, 54f); lineTo(48f, 54f)
                lineTo(42f, 88f); lineTo(76f, 44f); lineTo(52f, 44f); close()
            },
        )
    },
    SketchAsset("music", "صوت وموسيقى", "فنون", listOf("صوت", "موسيقى", "إيقاع", "لغة", "استماع", "music", "audio")) {
        listOf(
            stroke(width = 1.15f) {
                moveTo(38f, 70f); lineTo(38f, 24f); lineTo(76f, 16f); lineTo(76f, 62f)
                moveTo(38f, 36f); lineTo(76f, 28f)
            },
            stroke(useAccent = true, width = 1.1f) {
                addOval(RectF(20f, 62f, 40f, 78f), Path.Direction.CW)
                addOval(RectF(58f, 54f, 78f, 70f), Path.Direction.CW)
            },
        )
    },
    SketchAsset("money", "اقتصاد ومال", "أعمال", listOf("مال", "اقتصاد", "تجارة", "ربح", "استثمار", "money", "finance")) {
        listOf(
            stroke(width = 1.15f) { addCircle(50f, 50f, 32f, Path.Direction.CW) },
            stroke(useAccent = true, width = 1.1f) {
                moveTo(50f, 24f); lineTo(50f, 76f)
                moveTo(62f, 36f)
                quadTo(50f, 28f, 38f, 38f)
                quadTo(38f, 48f, 50f, 50f)
                quadTo(62f, 52f, 62f, 62f)
                quadTo(50f, 72f, 36f, 64f)
            },
        )
    },
    SketchAsset("people", "تعاون ومجتمع", "مفاهيم", listOf("تعاون", "فريق", "مجتمع", "ناس", "تواصل", "team", "people")) {
        listOf(
            stroke(useAccent = true, width = 1.1f) {
                addCircle(50f, 32f, 10f, Path.Direction.CW)
                moveTo(30f, 78f); quadTo(30f, 50f, 50f, 50f); quadTo(70f, 50f, 70f, 78f)
            },
            stroke {
                addCircle(24f, 40f, 7.5f, Path.Direction.CW)
                moveTo(10f, 78f); quadTo(10f, 56f, 24f, 56f)
            },
            stroke {
                addCircle(76f, 40f, 7.5f, Path.Direction.CW)
                moveTo(90f, 78f); quadTo(90f, 56f, 76f, 56f)
            },
        )
    },
    SketchAsset("arrow_flow", "تسلسل وخطوات", "مفاهيم", listOf("خطوة", "عملية", "نتيجة", "مراحل", "تسلسل", "flow")) {
        listOf(
            stroke { addCircle(22f, 50f, 12f, Path.Direction.CW) },
            stroke(useAccent = true) {
                moveTo(34f, 50f); lineTo(58f, 50f)
                moveTo(50f, 42f); lineTo(58f, 50f); lineTo(50f, 58f)
            },
            stroke(useAccent = true, width = 1.15f) {
                addRoundRect(RectF(62f, 34f, 88f, 66f), 6f, 6f, Path.Direction.CW)
                moveTo(69f, 50f); lineTo(74f, 56f); lineTo(82f, 44f)
            },
        )
    },
)
