package com.example.drawing

import android.graphics.Path
import android.graphics.RectF

/**
 * 40 additional editable hand-drawn vector sketches for school and university subjects.
 * All coordinates use a normalized 100 x 100 drawing space.
 */
internal fun specializedAssets(): List<SketchAsset> = listOf(
    // Mathematics (10)
    SketchAsset("math_coordinate_plane", "المستوى الإحداثي", "الرياضيات", listOf("إحداثيات", "محاور", "نقطة", "رسم بياني", "coordinate", "axis")) {
        listOf(
            stroke { moveTo(14f, 84f); lineTo(14f, 14f); moveTo(14f, 84f); lineTo(88f, 84f); moveTo(14f, 14f); lineTo(9f, 22f); moveTo(14f, 14f); lineTo(19f, 22f); moveTo(88f, 84f); lineTo(80f, 79f); moveTo(88f, 84f); lineTo(80f, 89f) },
            stroke(useAccent = true) { moveTo(24f, 70f); lineTo(38f, 56f); lineTo(52f, 62f); lineTo(68f, 34f); lineTo(80f, 24f); addCircle(52f, 62f, 3f, Path.Direction.CW) },
        )
    },
    SketchAsset("math_triangle", "المثلث والارتفاع", "الرياضيات", listOf("مثلث", "هندسة", "ارتفاع", "زاوية", "triangle", "geometry")) {
        listOf(
            stroke(width = 1.15f) { moveTo(50f, 14f); lineTo(12f, 84f); lineTo(88f, 84f); close() },
            stroke(useAccent = true) { moveTo(50f, 14f); lineTo(50f, 84f); moveTo(45f, 84f); lineTo(45f, 79f); lineTo(50f, 79f) },
        )
    },
    SketchAsset("math_parabola", "منحنى القطع المكافئ", "الرياضيات", listOf("قطع مكافئ", "دالة تربيعية", "منحنى", "parabola", "quadratic")) {
        listOf(
            stroke { moveTo(12f, 82f); lineTo(12f, 16f); moveTo(12f, 82f); lineTo(88f, 82f) },
            stroke(useAccent = true, width = 1.2f) { moveTo(22f, 24f); cubicTo(34f, 24f, 38f, 70f, 50f, 70f); cubicTo(62f, 70f, 66f, 24f, 78f, 24f) },
        )
    },
    SketchAsset("math_sine_wave", "الموجة الجيبية", "الرياضيات", listOf("جيب", "جيب التمام", "دوال مثلثية", "موجة", "sine", "trigonometry")) {
        listOf(
            stroke { moveTo(10f, 50f); lineTo(90f, 50f); moveTo(50f, 12f); lineTo(50f, 88f) },
            stroke(useAccent = true, width = 1.2f) { moveTo(10f, 50f); cubicTo(20f, 8f, 30f, 8f, 40f, 50f); cubicTo(50f, 92f, 60f, 92f, 70f, 50f); cubicTo(80f, 8f, 86f, 12f, 90f, 50f) },
        )
    },
    SketchAsset("math_cube", "المكعب والمنظور", "الرياضيات", listOf("مكعب", "حجم", "مساحة", "مجسم", "cube", "geometry")) {
        listOf(
            stroke(width = 1.1f) { moveTo(24f, 34f); lineTo(58f, 16f); lineTo(86f, 32f); lineTo(52f, 50f); close(); moveTo(24f, 34f); lineTo(24f, 72f); lineTo(52f, 90f); lineTo(86f, 70f); lineTo(86f, 32f); moveTo(52f, 50f); lineTo(52f, 90f) },
            stroke(useAccent = true) { moveTo(24f, 72f); lineTo(58f, 54f); lineTo(86f, 70f) },
        )
    },
    SketchAsset("math_vector", "المتجهات والمركبات", "الرياضيات", listOf("متجه", "مركبات", "اتجاه", "قوة", "vector", "components")) {
        listOf(
            stroke { moveTo(14f, 82f); lineTo(14f, 16f); moveTo(14f, 82f); lineTo(88f, 82f) },
            stroke(useAccent = true, width = 1.25f) { moveTo(14f, 82f); lineTo(72f, 28f); lineTo(60f, 30f); moveTo(72f, 28f); lineTo(69f, 40f); moveTo(72f, 28f); lineTo(72f, 82f); moveTo(72f, 82f); lineTo(14f, 82f) },
        )
    },
    SketchAsset("math_venn_diagram", "مخطط فن للمجموعات", "الرياضيات", listOf("فن", "مجموعات", "تقاطع", "اتحاد", "venn", "sets")) {
        listOf(
            stroke(width = 1.15f) { addCircle(42f, 50f, 27f, Path.Direction.CW); addCircle(58f, 50f, 27f, Path.Direction.CW) },
            stroke(useAccent = true) { moveTo(50f, 25f); quadTo(38f, 50f, 50f, 75f) },
        )
    },
    SketchAsset("math_matrix", "المصفوفات", "الرياضيات", listOf("مصفوفة", "صفوف", "أعمدة", "جبر خطي", "matrix", "linear algebra")) {
        listOf(
            stroke(width = 1.2f) { moveTo(28f, 18f); lineTo(20f, 18f); lineTo(20f, 82f); lineTo(28f, 82f); moveTo(72f, 18f); lineTo(80f, 18f); lineTo(80f, 82f); lineTo(72f, 82f) },
            stroke(useAccent = true) { addCircle(38f, 34f, 3f, Path.Direction.CW); addCircle(62f, 34f, 3f, Path.Direction.CW); addCircle(38f, 66f, 3f, Path.Direction.CW); addCircle(62f, 66f, 3f, Path.Direction.CW); moveTo(38f, 50f); lineTo(62f, 50f) },
        )
    },
    SketchAsset("math_probability_tree", "شجرة الاحتمالات", "الرياضيات", listOf("احتمالات", "شجرة", "نتائج", "تفرع", "probability", "tree")) {
        listOf(
            stroke { moveTo(50f, 16f); lineTo(25f, 48f); lineTo(12f, 82f); moveTo(25f, 48f); lineTo(42f, 82f); moveTo(50f, 16f); lineTo(75f, 48f); lineTo(58f, 82f); moveTo(75f, 48f); lineTo(88f, 82f) },
            stroke(useAccent = true) { addCircle(50f, 16f, 6f, Path.Direction.CW); addCircle(25f, 48f, 5f, Path.Direction.CW); addCircle(75f, 48f, 5f, Path.Direction.CW); addCircle(12f, 82f, 4f, Path.Direction.CW); addCircle(42f, 82f, 4f, Path.Direction.CW); addCircle(58f, 82f, 4f, Path.Direction.CW); addCircle(88f, 82f, 4f, Path.Direction.CW) },
        )
    },
    SketchAsset("math_integral", "المساحة تحت المنحنى", "الرياضيات", listOf("تكامل", "مساحة", "منحنى", "تفاضل", "integral", "area")) {
        listOf(
            stroke { moveTo(14f, 82f); lineTo(14f, 16f); moveTo(14f, 82f); lineTo(88f, 82f) },
            stroke(useAccent = true, width = 1.1f) { moveTo(22f, 70f); cubicTo(38f, 70f, 42f, 20f, 80f, 22f) },
            stroke(width = 0.75f) { moveTo(28f, 82f); lineTo(28f, 64f); moveTo(74f, 82f); lineTo(74f, 25f) },
        )
    },

    // Physics (10)
    SketchAsset("physics_force_diagram", "مخطط القوى", "الفيزياء", listOf("قوى", "مخطط جسم حر", "احتكاك", "وزن", "force", "free body")) {
        listOf(
            stroke(width = 1.1f) { addRoundRect(RectF(38f, 38f, 62f, 62f), 3f, 3f, Path.Direction.CW) },
            stroke(useAccent = true, width = 1.15f) { moveTo(50f, 38f); lineTo(50f, 12f); lineTo(45f, 20f); moveTo(50f, 12f); lineTo(55f, 20f); moveTo(50f, 62f); lineTo(50f, 88f); lineTo(45f, 80f); moveTo(50f, 88f); lineTo(55f, 80f); moveTo(38f, 50f); lineTo(12f, 50f); moveTo(12f, 50f); lineTo(20f, 45f); moveTo(12f, 50f); lineTo(20f, 55f); moveTo(62f, 50f); lineTo(88f, 50f) },
        )
    },
    SketchAsset("physics_pendulum", "البندول البسيط", "الفيزياء", listOf("بندول", "اهتزاز", "دور", "زمن دوري", "pendulum", "oscillation")) {
        listOf(
            stroke { moveTo(18f, 16f); lineTo(82f, 16f); moveTo(50f, 16f); lineTo(70f, 68f) },
            stroke(useAccent = true, width = 1.15f) { addCircle(70f, 72f, 9f, Path.Direction.CW); moveTo(50f, 22f); lineTo(50f, 54f); moveTo(45f, 48f); lineTo(50f, 54f); lineTo(55f, 48f) },
        )
    },
    SketchAsset("physics_projectile", "مسار المقذوف", "الفيزياء", listOf("مقذوف", "قذف", "مدى", "مسار", "projectile", "trajectory")) {
        listOf(
            stroke { moveTo(10f, 82f); lineTo(90f, 82f) },
            stroke(useAccent = true, width = 1.2f) { moveTo(14f, 78f); cubicTo(38f, 4f, 66f, 4f, 86f, 78f); moveTo(78f, 68f); lineTo(86f, 78f); lineTo(88f, 66f) },
            stroke(width = 0.8f) { moveTo(14f, 78f); lineTo(14f, 60f) },
        )
    },
    SketchAsset("physics_wave", "الموجة والانتشار", "الفيزياء", listOf("موجة", "طول موجي", "سعة", "تردد", "wave", "wavelength")) {
        listOf(
            stroke { moveTo(10f, 50f); lineTo(90f, 50f) },
            stroke(useAccent = true, width = 1.2f) { moveTo(10f, 50f); cubicTo(18f, 20f, 26f, 20f, 34f, 50f); cubicTo(42f, 80f, 50f, 80f, 58f, 50f); cubicTo(66f, 20f, 74f, 20f, 82f, 50f); lineTo(90f, 50f) },
            stroke(width = 0.8f) { moveTo(34f, 34f); lineTo(34f, 66f); moveTo(58f, 34f); lineTo(58f, 66f) },
        )
    },
    SketchAsset("physics_circuit", "دائرة كهربائية", "الفيزياء", listOf("دائرة", "دارة", "بطارية", "مصباح", "تيار", "circuit", "electric")) {
        listOf(
            stroke(width = 1.15f) { moveTo(20f, 28f); lineTo(42f, 28f); moveTo(58f, 28f); lineTo(80f, 28f); lineTo(80f, 74f); lineTo(20f, 74f); close(); moveTo(20f, 28f); lineTo(20f, 42f); moveTo(20f, 58f); lineTo(20f, 74f) },
            stroke(useAccent = true, width = 1.2f) { moveTo(42f, 18f); lineTo(42f, 38f); moveTo(58f, 12f); lineTo(58f, 44f); addCircle(50f, 74f, 10f, Path.Direction.CW) },
        )
    },
    SketchAsset("physics_resistor", "المقاومة الكهربائية", "الفيزياء", listOf("مقاومة", "أوم", "قانون أوم", "resistor", "ohm")) {
        listOf(
            stroke(width = 1.15f) { moveTo(10f, 50f); lineTo(22f, 50f); lineTo(28f, 38f); lineTo(38f, 62f); lineTo(48f, 38f); lineTo(58f, 62f); lineTo(68f, 38f); lineTo(78f, 50f); lineTo(90f, 50f) },
            stroke(useAccent = true) { moveTo(10f, 24f); lineTo(90f, 24f); moveTo(10f, 20f); lineTo(10f, 28f); moveTo(90f, 20f); lineTo(90f, 28f) },
        )
    },
    SketchAsset("physics_capacitor", "المكثف الكهربائي", "الفيزياء", listOf("مكثف", "سعة", "شحنة", "capacitor", "capacitance")) {
        listOf(
            stroke(width = 1.2f) { moveTo(10f, 50f); lineTo(44f, 50f); moveTo(56f, 50f); lineTo(90f, 50f); moveTo(44f, 22f); lineTo(44f, 78f); moveTo(56f, 22f); lineTo(56f, 78f) },
            stroke(useAccent = true) { moveTo(36f, 16f); lineTo(64f, 16f); moveTo(36f, 84f); lineTo(64f, 84f) },
        )
    },
    SketchAsset("physics_lens", "العدسة المحدبة", "الفيزياء", listOf("عدسة", "بصريات", "بؤرة", "ضوء", "lens", "optics")) {
        listOf(
            stroke(width = 1.15f) { moveTo(48f, 14f); cubicTo(18f, 34f, 18f, 66f, 48f, 86f); moveTo(52f, 14f); cubicTo(82f, 34f, 82f, 66f, 52f, 86f) },
            stroke(useAccent = true) { moveTo(8f, 50f); lineTo(92f, 50f); moveTo(84f, 44f); lineTo(92f, 50f); lineTo(84f, 56f); addCircle(50f, 50f, 3f, Path.Direction.CW) },
        )
    },
    SketchAsset("physics_prism", "تحليل الضوء بالمنشور", "الفيزياء", listOf("منشور", "طيف", "انكسار", "ضوء", "prism", "spectrum")) {
        listOf(
            stroke(width = 1.15f) { moveTo(40f, 20f); lineTo(78f, 80f); lineTo(12f, 80f); close() },
            stroke(useAccent = true) { moveTo(6f, 50f); lineTo(34f, 50f); moveTo(66f, 42f); lineTo(92f, 24f); moveTo(66f, 50f); lineTo(92f, 42f); moveTo(66f, 58f); lineTo(92f, 62f) },
        )
    },
    SketchAsset("physics_spring", "النابض والاهتزاز", "الفيزياء", listOf("نابض", "مرونة", "هوك", "اهتزاز", "spring", "hooke")) {
        listOf(
            stroke(width = 1.15f) { moveTo(50f, 10f); lineTo(50f, 20f); lineTo(34f, 28f); lineTo(66f, 38f); lineTo(34f, 48f); lineTo(66f, 58f); lineTo(34f, 68f); lineTo(50f, 76f); lineTo(50f, 82f) },
            stroke(useAccent = true) { addRect(RectF(34f, 82f, 66f, 94f), Path.Direction.CW); moveTo(18f, 10f); lineTo(82f, 10f) },
        )
    },

    // Chemistry (12)
    SketchAsset("chem_beaker", "كأس مخبري", "الكيمياء", listOf("كأس", "مخبر", "محلول", "سائل", "beaker", "solution")) {
        listOf(
            stroke(width = 1.15f) { moveTo(28f, 16f); lineTo(34f, 78f); quadTo(50f, 90f, 66f, 78f); lineTo(72f, 16f); moveTo(24f, 16f); lineTo(76f, 16f) },
            stroke(useAccent = true) { moveTo(31f, 58f); quadTo(50f, 52f, 69f, 58f); moveTo(34f, 64f); lineTo(36f, 77f); quadTo(50f, 84f, 64f, 77f) },
        )
    },
    SketchAsset("chem_molecule", "نموذج جزيئي", "الكيمياء", listOf("جزيء", "ترابط", "ذرات", "كيمياء", "molecule", "atom")) {
        listOf(
            stroke(width = 1.2f) { moveTo(24f, 32f); lineTo(50f, 50f); lineTo(78f, 30f); moveTo(50f, 50f); lineTo(42f, 80f); moveTo(50f, 50f); lineTo(78f, 76f) },
            stroke(useAccent = true) { addCircle(24f, 32f, 9f, Path.Direction.CW); addCircle(50f, 50f, 11f, Path.Direction.CW); addCircle(78f, 30f, 8f, Path.Direction.CW); addCircle(42f, 80f, 7f, Path.Direction.CW); addCircle(78f, 76f, 8f, Path.Direction.CW) },
        )
    },
    SketchAsset("chem_erlenmeyer", "دورق إرلنماير", "الكيمياء", listOf("إرلنماير", "دورق", "معايرة", "مختبر", "erlenmeyer", "flask")) {
        listOf(
            stroke(width = 1.15f) { moveTo(42f, 12f); lineTo(58f, 12f); moveTo(44f, 12f); lineTo(44f, 40f); lineTo(20f, 82f); quadTo(50f, 94f, 80f, 82f); lineTo(56f, 40f); lineTo(56f, 12f) },
            stroke(useAccent = true) { moveTo(30f, 68f); quadTo(50f, 62f, 70f, 68f); moveTo(38f, 80f); quadTo(50f, 85f, 62f, 80f) },
        )
    },
    SketchAsset("chem_test_tube", "أنبوب اختبار", "الكيمياء", listOf("أنبوب", "اختبار", "عينة", "كيمياء", "test tube")) {
        listOf(
            stroke(width = 1.15f) { moveTo(36f, 14f); lineTo(36f, 74f); quadTo(50f, 94f, 64f, 74f); lineTo(64f, 14f); moveTo(30f, 14f); lineTo(70f, 14f) },
            stroke(useAccent = true) { moveTo(38f, 58f); quadTo(50f, 54f, 62f, 58f); lineTo(62f, 74f); quadTo(50f, 88f, 38f, 74f); close() },
        )
    },
    SketchAsset("chem_periodic_table", "الجدول الدوري", "الكيمياء", listOf("جدول دوري", "عناصر", "كيمياء", "ذرات", "periodic table", "elements")) {
        listOf(
            stroke(width = 0.95f) {
                for (row in 0..3) for (col in 0..5) {
                    val x = 12f + col * 13f
                    val y = 18f + row * 16f
                    addRect(RectF(x, y, x + 10f, y + 12f), Path.Direction.CW)
                }
            },
            stroke(useAccent = true) { addRect(RectF(12f, 18f, 22f, 30f), Path.Direction.CW); addRect(RectF(64f, 66f, 74f, 78f), Path.Direction.CW); addRect(RectF(77f, 66f, 87f, 78f), Path.Direction.CW) },
        )
    },
    SketchAsset("chem_bond", "الرابطة الكيميائية", "الكيمياء", listOf("رابطة", "تساهمية", "إلكترونات", "تكافؤ", "bond", "covalent")) {
        listOf(
            stroke(width = 1.1f) { addCircle(32f, 50f, 18f, Path.Direction.CW); addCircle(68f, 50f, 18f, Path.Direction.CW) },
            stroke(useAccent = true) { addCircle(44f, 42f, 3.5f, Path.Direction.CW); addCircle(56f, 42f, 3.5f, Path.Direction.CW); addCircle(44f, 58f, 3.5f, Path.Direction.CW); addCircle(56f, 58f, 3.5f, Path.Direction.CW) },
        )
    },
    SketchAsset("chem_balance", "ميزان الكتل الكيميائي", "الكيمياء", listOf("ميزان", "كتلة", "وزن", "حفظ الكتلة", "balance", "mass")) {
        listOf(
            stroke(width = 1.15f) { moveTo(50f, 16f); lineTo(50f, 82f); moveTo(24f, 82f); lineTo(76f, 82f); moveTo(18f, 32f); lineTo(82f, 32f) },
            stroke(useAccent = true) { moveTo(24f, 32f); lineTo(14f, 58f); lineTo(34f, 58f); close(); moveTo(76f, 32f); lineTo(66f, 58f); lineTo(86f, 58f); close(); moveTo(10f, 58f); quadTo(24f, 68f, 38f, 58f); moveTo(62f, 58f); quadTo(76f, 68f, 90f, 58f) },
        )
    },
    SketchAsset("chem_distillation", "جهاز التقطير", "الكيمياء", listOf("تقطير", "تكثيف", "تبخير", "فصل", "distillation", "condenser")) {
        listOf(
            stroke(width = 1.1f) { moveTo(30f, 74f); lineTo(30f, 48f); lineTo(40f, 32f); lineTo(40f, 14f); moveTo(40f, 32f); lineTo(64f, 32f); lineTo(78f, 48f); lineTo(78f, 74f); moveTo(64f, 32f); lineTo(64f, 14f); moveTo(40f, 14f); lineTo(64f, 14f) },
            stroke(useAccent = true) { moveTo(30f, 62f); quadTo(50f, 70f, 78f, 62f); moveTo(52f, 14f); lineTo(52f, 4f); addCircle(52f, 4f, 2f, Path.Direction.CW) },
        )
    },
    SketchAsset("chem_titration", "جهاز المعايرة", "الكيمياء", listOf("معايرة", "سحاحة", "نقطة التكافؤ", "حموضة", "titration", "burette")) {
        listOf(
            stroke(width = 1.1f) { moveTo(50f, 10f); lineTo(50f, 62f); moveTo(42f, 10f); lineTo(58f, 10f); moveTo(50f, 62f); lineTo(50f, 70f); moveTo(50f, 70f); lineTo(46f, 76f); moveTo(50f, 70f); lineTo(54f, 76f); moveTo(46f, 18f); lineTo(54f, 18f); moveTo(46f, 28f); lineTo(54f, 28f) },
            stroke(useAccent = true) { moveTo(28f, 76f); lineTo(72f, 76f); lineTo(66f, 92f); lineTo(34f, 92f); close(); moveTo(36f, 84f); quadTo(50f, 80f, 64f, 84f) },
        )
    },
    SketchAsset("chem_reaction", "مسار التفاعل الكيميائي", "الكيمياء", listOf("تفاعل", "متفاعلات", "نواتج", "معادلة", "reaction", "products")) {
        listOf(
            stroke { addCircle(20f, 50f, 9f, Path.Direction.CW); addCircle(38f, 50f, 9f, Path.Direction.CW); moveTo(50f, 50f); lineTo(74f, 50f); moveTo(66f, 42f); lineTo(74f, 50f); lineTo(66f, 58f) },
            stroke(useAccent = true) { addCircle(82f, 38f, 7f, Path.Direction.CW); addCircle(82f, 62f, 7f, Path.Direction.CW) },
        )
    },
    SketchAsset("chem_orbital", "الأفلاك الذرية", "الكيمياء", listOf("فلك", "مدار", "إلكترون", "ذرة", "orbital", "electron")) {
        listOf(
            stroke(width = 1.05f) { addOval(RectF(12f, 38f, 88f, 62f), Path.Direction.CW); addOval(RectF(38f, 12f, 62f, 88f), Path.Direction.CW) },
            stroke(useAccent = true) { addCircle(50f, 50f, 7f, Path.Direction.CW); addCircle(82f, 50f, 3.5f, Path.Direction.CW); addCircle(50f, 16f, 3.5f, Path.Direction.CW) },
        )
    },
    SketchAsset("chem_crystal", "الشبكة البلورية", "الكيمياء", listOf("بلورة", "شبكة", "تركيب", "صلب", "crystal", "lattice")) {
        listOf(
            stroke(width = 0.9f) { for (x in 20..80 step 20) for (y in 20..80 step 20) addCircle(x.toFloat(), y.toFloat(), 4f, Path.Direction.CW); for (v in 20..80 step 20) { moveTo(v.toFloat(), 20f); lineTo(v.toFloat(), 80f); moveTo(20f, v.toFloat()); lineTo(80f, v.toFloat()) } },
            stroke(useAccent = true) { addCircle(40f, 40f, 6f, Path.Direction.CW); addCircle(60f, 60f, 6f, Path.Direction.CW) },
        )
    },

    // Biology (6)
    SketchAsset("bio_animal_cell", "الخلية الحيوانية", "الأحياء", listOf("خلية", "حيوانية", "نواة", "غشاء", "animal cell", "cell")) {
        listOf(
            stroke(width = 1.1f) { addOval(RectF(12f, 22f, 88f, 78f), Path.Direction.CW) },
            stroke(useAccent = true) { addCircle(48f, 48f, 12f, Path.Direction.CW); addCircle(52f, 48f, 3f, Path.Direction.CW); addOval(RectF(22f, 38f, 34f, 46f), Path.Direction.CW); addOval(RectF(64f, 56f, 78f, 64f), Path.Direction.CW) },
        )
    },
    SketchAsset("bio_plant_cell", "الخلية النباتية", "الأحياء", listOf("خلية نباتية", "جدار خلوي", "بلاستيدة", "نواة", "plant cell")) {
        listOf(
            stroke(width = 1.15f) { addRoundRect(RectF(12f, 16f, 88f, 84f), 5f, 5f, Path.Direction.CW); addRoundRect(RectF(19f, 23f, 81f, 77f), 4f, 4f, Path.Direction.CW) },
            stroke(useAccent = true) { addCircle(38f, 42f, 9f, Path.Direction.CW); addOval(RectF(56f, 30f, 72f, 39f), Path.Direction.CW); addOval(RectF(56f, 58f, 72f, 67f), Path.Direction.CW); addOval(RectF(26f, 62f, 42f, 70f), Path.Direction.CW) },
        )
    },
    SketchAsset("bio_leaf", "تركيب الورقة النباتية", "الأحياء", listOf("ورقة", "نبات", "عروق", "تمثيل ضوئي", "leaf", "photosynthesis")) {
        listOf(
            stroke(width = 1.1f) { moveTo(18f, 78f); cubicTo(20f, 22f, 72f, 12f, 84f, 20f); cubicTo(88f, 76f, 40f, 90f, 18f, 78f); moveTo(18f, 78f); lineTo(82f, 22f) },
            stroke(useAccent = true) { moveTo(38f, 60f); lineTo(34f, 38f); moveTo(52f, 48f); lineTo(52f, 28f); moveTo(50f, 50f); lineTo(70f, 52f); moveTo(34f, 65f); lineTo(24f, 58f) },
        )
    },
    SketchAsset("bio_bacteria", "البكتيريا", "الأحياء", listOf("بكتيريا", "جرثومة", "أحياء دقيقة", "ميكروب", "bacteria", "microbe")) {
        listOf(
            stroke(width = 1.1f) { addRoundRect(RectF(24f, 34f, 76f, 66f), 16f, 16f, Path.Direction.CW); moveTo(18f, 40f); lineTo(8f, 30f); moveTo(18f, 58f); lineTo(6f, 66f); moveTo(82f, 40f); lineTo(94f, 30f); moveTo(82f, 58f); lineTo(94f, 68f) },
            stroke(useAccent = true) { addCircle(38f, 48f, 3f, Path.Direction.CW); addCircle(56f, 56f, 3f, Path.Direction.CW); addCircle(66f, 43f, 3f, Path.Direction.CW); moveTo(32f, 58f); lineTo(42f, 52f); moveTo(52f, 42f); lineTo(60f, 48f) },
        )
    },
    SketchAsset("bio_virus", "تركيب الفيروس", "الأحياء", listOf("فيروس", "غلاف", "كابسيد", "ممرض", "virus", "capsid")) {
        listOf(
            stroke(width = 1.1f) { addCircle(50f, 50f, 24f, Path.Direction.CW); for (angle in 0..330 step 30) { val rad = Math.toRadians(angle.toDouble()); val x1 = 50f + 24f * kotlin.math.cos(rad).toFloat(); val y1 = 50f + 24f * kotlin.math.sin(rad).toFloat(); val x2 = 50f + 34f * kotlin.math.cos(rad).toFloat(); val y2 = 50f + 34f * kotlin.math.sin(rad).toFloat(); moveTo(x1, y1); lineTo(x2, y2); addCircle(x2, y2, 2f, Path.Direction.CW) } },
            stroke(useAccent = true) { addCircle(42f, 44f, 3f, Path.Direction.CW); addCircle(58f, 56f, 3f, Path.Direction.CW); moveTo(42f, 60f); lineTo(58f, 40f) },
        )
    },
    SketchAsset("bio_lungs", "الرئتان والجهاز التنفسي", "الأحياء", listOf("رئتان", "رئة", "تنفس", "قصبة هوائية", "lungs", "respiratory")) {
        listOf(
            stroke(width = 1.15f) { moveTo(50f, 12f); lineTo(50f, 42f); moveTo(50f, 34f); lineTo(38f, 48f); moveTo(50f, 34f); lineTo(62f, 48f); addOval(RectF(14f, 40f, 46f, 84f), Path.Direction.CW); addOval(RectF(54f, 40f, 86f, 84f), Path.Direction.CW) },
            stroke(useAccent = true) { moveTo(38f, 48f); lineTo(32f, 64f); moveTo(62f, 48f); lineTo(68f, 64f); moveTo(32f, 64f); lineTo(26f, 74f); moveTo(68f, 64f); lineTo(74f, 74f) },
        )
    },

    // Engineering (2)
    SketchAsset("engineering_bridge", "الجسر الإنشائي", "الهندسة", listOf("جسر", "إنشاء", "هيكل", "هندسة مدنية", "bridge", "civil")) {
        listOf(
            stroke(width = 1.15f) { moveTo(10f, 76f); lineTo(90f, 76f); moveTo(18f, 76f); lineTo(18f, 34f); lineTo(82f, 34f); lineTo(82f, 76f); moveTo(10f, 34f); lineTo(90f, 34f) },
            stroke(useAccent = true) { for (x in 24..76 step 13) { moveTo(x.toFloat(), 34f); lineTo(x.toFloat(), 64f) }; moveTo(18f, 34f); quadTo(50f, 6f, 82f, 34f) },
        )
    },
    SketchAsset("engineering_turbine", "التوربين الدوار", "الهندسة", listOf("توربين", "رياح", "طاقة", "ريشة", "turbine", "wind")) {
        listOf(
            stroke(width = 1.15f) { moveTo(50f, 50f); lineTo(50f, 88f); addCircle(50f, 50f, 7f, Path.Direction.CW) },
            stroke(useAccent = true, width = 1.15f) { moveTo(50f, 43f); lineTo(43f, 12f); quadTo(50f, 6f, 57f, 12f); close(); moveTo(57f, 53f); lineTo(86f, 66f); quadTo(88f, 74f, 80f, 77f); lineTo(52f, 57f); moveTo(44f, 54f); lineTo(18f, 74f); quadTo(10f, 70f, 14f, 62f); lineTo(47f, 47f) },
        )
    },
)
