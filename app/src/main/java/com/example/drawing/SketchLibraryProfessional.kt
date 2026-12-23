package com.example.drawing

import android.graphics.Path
import android.graphics.RectF

/**
 * Additional specialty sketches, normalized to a 100 x 100 drawing space.
 * These are simplified teaching diagrams and not professional technical plates.
 */
internal fun professionalAssets(): List<SketchAsset> = listOf(
    // Mathematics (5)
    SketchAsset("math_derivative_tangent", "المشتقة والمماس", "الرياضيات", listOf("مشتقة", "مماس", "ميل", "تفاضل", "derivative", "tangent")) {
        listOf(
            stroke { moveTo(12f, 84f); lineTo(12f, 14f); moveTo(12f, 84f); lineTo(90f, 84f) },
            stroke(useAccent = true, width = 1.15f) { moveTo(20f, 70f); cubicTo(38f, 74f, 42f, 18f, 82f, 20f) },
            stroke { moveTo(25f, 76f); lineTo(77f, 22f) },
            stroke(useAccent = true) { addCircle(50f, 49f, 3.5f, Path.Direction.CW) },
        )
    },
    SketchAsset("math_complex_plane", "المستوى المركب", "الرياضيات", listOf("عدد مركب", "محور حقيقي", "محور تخيلي", "complex plane", "imaginary")) {
        listOf(
            stroke { moveTo(12f, 50f); lineTo(88f, 50f); moveTo(50f, 88f); lineTo(50f, 12f) },
            stroke(width = 0.85f) { addOval(RectF(28f, 28f, 72f, 72f), Path.Direction.CW) },
            stroke(useAccent = true, width = 1.2f) { moveTo(50f, 50f); lineTo(76f, 24f); lineTo(66f, 26f); moveTo(76f, 24f); lineTo(74f, 34f); addCircle(76f, 24f, 3.5f, Path.Direction.CW) },
        )
    },
    SketchAsset("math_histogram", "المدرج التكراري", "الرياضيات", listOf("مدرج تكراري", "توزيع", "تكرار", "إحصاء", "histogram", "frequency")) {
        listOf(
            stroke { moveTo(12f, 84f); lineTo(12f, 14f); moveTo(12f, 84f); lineTo(90f, 84f) },
            stroke(useAccent = true) {
                addRect(RectF(18f, 62f, 31f, 84f), Path.Direction.CW)
                addRect(RectF(31f, 42f, 46f, 84f), Path.Direction.CW)
                addRect(RectF(46f, 22f, 62f, 84f), Path.Direction.CW)
                addRect(RectF(62f, 38f, 77f, 84f), Path.Direction.CW)
                addRect(RectF(77f, 60f, 88f, 84f), Path.Direction.CW)
            },
        )
    },
    SketchAsset("math_logarithm_curve", "منحنى الدالة اللوغاريتمية", "الرياضيات", listOf("لوغاريتم", "دالة أسية", "منحنى", "logarithm", "exponential")) {
        listOf(
            stroke { moveTo(12f, 84f); lineTo(12f, 14f); moveTo(12f, 84f); lineTo(90f, 84f) },
            stroke(useAccent = true, width = 1.2f) { moveTo(18f, 78f); cubicTo(23f, 45f, 44f, 33f, 84f, 23f) },
            stroke(width = 0.8f) { moveTo(24f, 84f); lineTo(24f, 74f); moveTo(50f, 84f); lineTo(50f, 50f); moveTo(76f, 84f); lineTo(76f, 30f) },
        )
    },
    SketchAsset("math_box_plot", "مخطط الصندوق والشوارب", "الرياضيات", listOf("صندوق وشوارب", "وسيط", "ربيعات", "إحصاء", "box plot", "quartile")) {
        listOf(
            stroke { moveTo(12f, 50f); lineTo(88f, 50f); moveTo(18f, 40f); lineTo(18f, 60f); moveTo(82f, 40f); lineTo(82f, 60f); moveTo(18f, 50f); lineTo(30f, 50f); moveTo(70f, 50f); lineTo(82f, 50f) },
            stroke(useAccent = true, width = 1.15f) { addRect(RectF(30f, 32f, 70f, 68f), Path.Direction.CW); moveTo(52f, 32f); lineTo(52f, 68f) },
        )
    },

    // Physics (5)
    SketchAsset("physics_magnetic_field", "خطوط المجال المغناطيسي", "الفيزياء", listOf("مجال مغناطيسي", "قطب", "مغناطيس", "magnetic field", "magnetism")) {
        listOf(
            stroke(width = 1.1f) { addRoundRect(RectF(36f, 39f, 64f, 61f), 4f, 4f, Path.Direction.CW); moveTo(36f, 39f); lineTo(36f, 61f); moveTo(64f, 39f); lineTo(64f, 61f) },
            stroke(useAccent = true, width = 0.9f) {
                addOval(RectF(10f, 18f, 90f, 82f), Path.Direction.CW)
                addOval(RectF(20f, 26f, 80f, 74f), Path.Direction.CW)
                moveTo(18f, 50f); lineTo(36f, 50f); moveTo(64f, 50f); lineTo(82f, 50f)
            },
        )
    },
    SketchAsset("physics_mirror_ray", "انعكاس الأشعة عن المرآة", "الفيزياء", listOf("مرآة", "انعكاس", "شعاع ساقط", "بصريات", "mirror", "reflection")) {
        listOf(
            stroke(width = 1.15f) { moveTo(70f, 12f); lineTo(70f, 88f) },
            stroke(useAccent = true, width = 1.1f) {
                moveTo(15f, 78f); lineTo(70f, 48f); lineTo(15f, 18f)
                moveTo(60f, 45f); lineTo(70f, 48f); lineTo(61f, 53f)
                moveTo(24f, 22f); lineTo(15f, 18f); lineTo(24f, 14f)
            },
            stroke(width = 0.8f) { moveTo(70f, 48f); lineTo(70f, 88f) },
        )
    },
    SketchAsset("physics_pressure", "الضغط على سطح ومكبس", "الفيزياء", listOf("ضغط", "قوة", "مساحة", "مكبس", "pressure", "piston")) {
        listOf(
            stroke(width = 1.1f) { addRect(RectF(28f, 42f, 72f, 82f), Path.Direction.CW); moveTo(28f, 42f); lineTo(72f, 42f); moveTo(40f, 42f); lineTo(40f, 22f); moveTo(60f, 42f); lineTo(60f, 22f); moveTo(32f, 22f); lineTo(68f, 22f) },
            stroke(useAccent = true, width = 1.15f) { moveTo(50f, 8f); lineTo(50f, 36f); moveTo(42f, 27f); lineTo(50f, 36f); lineTo(58f, 27f; ) },
        )
    },
    SketchAsset("physics_transformer", "المحول الكهربائي", "الفيزياء", listOf("محول", "ملف ابتدائي", "ملف ثانوي", "كهرومغناطيسية", "transformer")) {
        listOf(
            stroke(width = 1.1f) { moveTo(44f, 18f); lineTo(44f, 82f); moveTo(56f, 18f); lineTo(56f, 82f); moveTo(44f, 18f); lineTo(56f, 18f); moveTo(44f, 82f); lineTo(56f, 82f) },
            stroke(useAccent = true) {
                for (y in 25..73 step 12) { addOval(RectF(18f, (y - 6).toFloat(), 42f, (y + 6).toFloat()), Path.Direction.CW); addOval(RectF(58f, (y - 6).toFloat(), 82f, (y + 6).toFloat()), Path.Direction.CW) }
            },
        )
    },
    SketchAsset("physics_thermometer", "مقياس درجة الحرارة", "الفيزياء", listOf("حرارة", "مقياس", "ترمومتر", "درجة مئوية", "thermometer", "temperature")) {
        listOf(
            stroke(width = 1.15f) { addRoundRect(RectF(42f, 12f, 58f, 76f), 8f, 8f, Path.Direction.CW); addCircle(50f, 79f, 11f, Path.Direction.CW) },
            stroke(useAccent = true, width = 1.2f) { moveTo(50f, 32f); lineTo(50f, 80f); addCircle(50f, 79f, 6f, Path.Direction.CW) },
            stroke(width = 0.8f) { for (y in 24..64 step 10) { moveTo(60f, y.toFloat()); lineTo(70f, y.toFloat()) } },
        )
    },

    // Chemistry (4)
    SketchAsset("chem_bohr_model", "نموذج بور للذرة", "الكيمياء", listOf("نموذج بور", "إلكترونات", "نواة", "مدار", "bohr model")) {
        listOf(
            stroke(width = 1.0f) { addCircle(50f, 50f, 16f, Path.Direction.CW); addCircle(50f, 50f, 31f, Path.Direction.CW); addCircle(50f, 50f, 43f, Path.Direction.CW) },
            stroke(useAccent = true) { addCircle(50f, 50f, 7f, Path.Direction.CW); addCircle(81f, 50f, 3.5f, Path.Direction.CW); addCircle(50f, 7f, 3.5f, Path.Direction.CW); addCircle(28f, 28f, 3.5f, Path.Direction.CW) },
        )
    },
    SketchAsset("chem_electrolysis", "خلية التحليل الكهربائي", "الكيمياء", listOf("تحليل كهربائي", "أقطاب", "مصعد", "مهبط", "electrolysis", "electrode")) {
        listOf(
            stroke(width = 1.1f) { moveTo(20f, 25f); lineTo(20f, 80f); quadTo(50f, 92f, 80f, 80f); lineTo(80f, 25f); moveTo(20f, 25f); lineTo(80f, 25f) },
            stroke(useAccent = true) { moveTo(38f, 16f); lineTo(38f, 62f); moveTo(62f, 16f); lineTo(62f, 62f); moveTo(28f, 65f); quadTo(50f, 59f, 72f, 65f); addCircle(48f, 72f, 3f, Path.Direction.CW); addCircle(55f, 76f, 2.5f, Path.Direction.CW) },
        )
    },
    SketchAsset("chem_ph_scale", "مقياس الأس الهيدروجيني", "الكيمياء", listOf("pH", "حموضة", "قلوية", "متعادل", "ph scale", "acidity")) {
        listOf(
            stroke(width = 1.15f) { moveTo(12f, 48f); lineTo(88f, 48f); moveTo(12f, 40f); lineTo(12f, 56f); moveTo(88f, 40f); lineTo(88f, 56f) },
            stroke(useAccent = true, width = 1.0f) { for (x in 18..82 step 8) { moveTo(x.toFloat(), 42f); lineTo(x.toFloat(), 54f) }; moveTo(50f, 28f); lineTo(50f, 68f); addCircle(50f, 48f, 5f, Path.Direction.CW) },
        )
    },
    SketchAsset("chem_gas_syringe", "محقنة الغاز المخبرية", "الكيمياء", listOf("محقنة", "غاز", "حجم", "ضغط", "gas syringe", "gas volume")) {
        listOf(
            stroke(width = 1.1f) { addRoundRect(RectF(22f, 34f, 78f, 66f), 5f, 5f, Path.Direction.CW); moveTo(10f, 50f); lineTo(22f, 50f); moveTo(10f, 40f); lineTo(10f, 60f); moveTo(78f, 50f); lineTo(90f, 50f) },
            stroke(useAccent = true) { moveTo(42f, 34f); lineTo(42f, 66f); moveTo(52f, 42f); lineTo(52f, 58f); moveTo(62f, 42f); lineTo(62f, 58f) },
        )
    },

    // Biology (6)
    SketchAsset("bio_heart", "القلب والدورة الدموية", "الأحياء", listOf("قلب", "دورة دموية", "شريان", "وريد", "heart anatomy", "circulation")) {
        listOf(
            stroke(width = 1.15f) { moveTo(50f, 82f); cubicTo(12f, 56f, 20f, 23f, 38f, 26f); cubicTo(46f, 27f, 49f, 34f, 50f, 39f); cubicTo(54f, 28f, 65f, 21f, 76f, 30f); cubicTo(92f, 45f, 78f, 65f, 50f, 82f) },
            stroke(useAccent = true) { moveTo(45f, 28f); lineTo(40f, 12f); moveTo(58f, 29f); lineTo(66f, 12f); moveTo(50f, 38f); lineTo(50f, 66f); moveTo(50f, 50f); lineTo(34f, 62f); moveTo(50f, 50f); lineTo(67f, 62f) },
        )
    },
    SketchAsset("bio_neuron", "الخلية العصبية", "الأحياء", listOf("عصبون", "خلية عصبية", "محور", "تشابك", "neuron", "axon")) {
        listOf(
            stroke(width = 1.1f) { addCircle(35f, 50f, 13f, Path.Direction.CW); moveTo(48f, 50f); cubicTo(60f, 44f, 68f, 54f, 90f, 50f); moveTo(90f, 50f); lineTo(82f, 44f); moveTo(90f, 50f); lineTo(82f, 56f) },
            stroke(useAccent = true, width = 0.95f) {
                moveTo(27f, 40f); lineTo(16f, 25f); lineTo(8f, 20f)
                moveTo(23f, 47f); lineTo(10f, 43f)
                moveTo(27f, 60f); lineTo(16f, 75f); lineTo(8f, 80f)
                moveTo(40f, 38f); lineTo(48f, 26f); lineTo(58f, 20f)
                moveTo(40f, 62f); lineTo(50f, 74f); lineTo(59f, 80f)
            },
        )
    },
    SketchAsset("bio_eye", "مقطع مبسط للعين", "الأحياء", listOf("عين", "شبكية", "عدسة", "قرنية", "eye anatomy", "retina")) {
        listOf(
            stroke(width = 1.15f) { moveTo(10f, 50f); cubicTo(28f, 20f, 72f, 20f, 90f, 50f); cubicTo(72f, 80f, 28f, 80f, 10f, 50f) },
            stroke(useAccent = true) { addCircle(50f, 50f, 16f, Path.Direction.CW); addCircle(50f, 50f, 7f, Path.Direction.CW); moveTo(68f, 42f); lineTo(82f, 35f) },
        )
    },
    SketchAsset("bio_ear", "تركيب الأذن والسمع", "الأحياء", listOf("أذن", "سمع", "قوقعة", "طبلة", "ear anatomy", "hearing")) {
        listOf(
            stroke(width = 1.1f) { moveTo(58f, 76f); cubicTo(80f, 65f, 84f, 38f, 68f, 22f); cubicTo(50f, 7f, 24f, 22f, 24f, 47f); cubicTo(24f, 60f, 38f, 68f, 42f, 54f); cubicTo(45f, 39f, 58f, 36f, 60f, 48f); cubicTo(62f, 58f, 50f, 62f, 50f, 72f) },
            stroke(useAccent = true) { addOval(RectF(42f, 36f, 61f, 60f), Path.Direction.CW); addCircle(68f, 52f, 6f, Path.Direction.CW) },
        )
    },
    SketchAsset("bio_blood_cells", "مكونات الدم", "الأحياء", listOf("دم", "كريات حمراء", "كريات بيضاء", "صفائح", "blood cells", "erythrocyte")) {
        listOf(
            stroke(width = 1.0f) { addOval(RectF(12f, 25f, 42f, 48f), Path.Direction.CW); addOval(RectF(35f, 50f, 65f, 73f), Path.Direction.CW); addOval(RectF(62f, 22f, 90f, 44f), Path.Direction.CW) },
            stroke(useAccent = true) { addOval(RectF(18f, 29f, 36f, 44f), Path.Direction.CW); addOval(RectF(41f, 54f, 59f, 69f), Path.Direction.CW); addCircle(73f, 67f, 5f, Path.Direction.CW); addCircle(83f, 59f, 3f, Path.Direction.CW) },
        )
    },
    SketchAsset("bio_dna_replication", "تضاعف الحمض النووي", "الأحياء", listOf("تضاعف DNA", "نسخ", "وراثة", "شريط مزدوج", "DNA replication", "replication")) {
        listOf(
            stroke(width = 1.1f) { moveTo(50f, 12f); cubicTo(20f, 25f, 20f, 42f, 50f, 50f); moveTo(50f, 50f); cubicTo(80f, 58f, 80f, 75f, 50f, 88f); moveTo(50f, 12f); cubicTo(80f, 25f, 80f, 42f, 50f, 50f); moveTo(50f, 50f); cubicTo(20f, 58f, 20f, 75f, 50f, 88f) },
            stroke(useAccent = true) { moveTo(36f, 27f); lineTo(64f, 27f); moveTo(31f, 43f); lineTo(69f, 43f); moveTo(31f, 57f); lineTo(69f, 57f); moveTo(36f, 73f); lineTo(64f, 73f); moveTo(50f, 50f); lineTo(85f, 18f); moveTo(50f, 50f); lineTo(15f, 18f) },
        )
    },

    // Medical learning (3)
    SketchAsset("medical_skeleton", "الهيكل العظمي المبسط", "العلوم الطبية", listOf("هيكل عظمي", "عظام", "تشريح", "skeleton", "bones")) {
        listOf(
            stroke(width = 1.05f) { addCircle(50f, 15f, 9f, Path.Direction.CW); moveTo(50f, 24f); lineTo(50f, 58f); moveTo(36f, 35f); lineTo(64f, 35f); moveTo(40f, 58f); lineTo(60f, 58f); moveTo(50f, 58f); lineTo(34f, 88f); moveTo(50f, 58f); lineTo(66f, 88f); moveTo(36f, 35f); lineTo(20f, 62f); moveTo(64f, 35f); lineTo(80f, 62f) },
            stroke(useAccent = true, width = 0.9f) { for (y in 32..52 step 7) { moveTo(40f, y.toFloat()); quadTo(50f, (y + 4).toFloat(), 60f, y.toFloat()) }; moveTo(40f, 58f); lineTo(60f, 58f) },
        )
    },
    SketchAsset("medical_kidney", "الكليتان والجهاز البولي", "العلوم الطبية", listOf("كلية", "كليتان", "جهاز بولي", "حالب", "kidney", "urinary system")) {
        listOf(
            stroke(width = 1.15f) { moveTo(38f, 20f); cubicTo(12f, 18f, 12f, 70f, 38f, 76f); cubicTo(54f, 78f, 55f, 54f, 44f, 48f); cubicTo(31f, 42f, 34f, 32f, 38f, 20f); moveTo(62f, 20f); cubicTo(88f, 18f, 88f, 70f, 62f, 76f); cubicTo(46f, 78f, 45f, 54f, 56f, 48f); cubicTo(69f, 42f, 66f, 32f, 62f, 20f) },
            stroke(useAccent = true) { moveTo(42f, 54f); lineTo(46f, 86f); moveTo(58f, 54f); lineTo(54f, 86f); moveTo(46f, 86f); quadTo(50f, 92f, 54f, 86f) },
        )
    },
    SketchAsset("medical_pulse", "مخطط النبض ومؤشر الأكسجة", "العلوم الطبية", listOf("نبض", "أكسجة", "مؤشر حيوي", "مراقبة", "pulse oximeter", "vital signs")) {
        listOf(
            stroke(width = 1.15f) { moveTo(10f, 54f); lineTo(28f, 54f); lineTo(37f, 38f); lineTo(47f, 68f); lineTo(58f, 20f); lineTo(68f, 54f); lineTo(90f, 54f) },
            stroke(useAccent = true) { addRoundRect(RectF(68f, 8f, 91f, 28f), 5f, 5f, Path.Direction.CW); moveTo(79f, 28f); lineTo(79f, 42f) },
        )
    },

    // Computing and information technology (3)
    SketchAsset("computer_network_topology", "طوبولوجيا شبكة الحاسوب", "الحوسبة", listOf("شبكة", "طوبولوجيا", "خادم", "مبدل", "network topology", "computer network")) {
        listOf(
            stroke(width = 1.1f) { addRoundRect(RectF(39f, 38f, 61f, 62f), 4f, 4f, Path.Direction.CW); moveTo(50f, 38f); lineTo(50f, 22f); moveTo(50f, 62f); lineTo(50f, 78f); moveTo(39f, 50f); lineTo(20f, 50f); moveTo(61f, 50f); lineTo(80f, 50f) },
            stroke(useAccent = true) { addCircle(50f, 16f, 6f, Path.Direction.CW); addCircle(50f, 84f, 6f, Path.Direction.CW); addCircle(14f, 50f, 6f, Path.Direction.CW); addCircle(86f, 50f, 6f, Path.Direction.CW) },
        )
    },
    SketchAsset("computer_binary_tree", "الشجرة الثنائية", "الحوسبة", listOf("شجرة ثنائية", "خوارزمية", "عقدة", "بنية بيانات", "binary tree", "data structure")) {
        listOf(
            stroke(width = 1.0f) { moveTo(50f, 23f); lineTo(28f, 52f); moveTo(50f, 23f); lineTo(72f, 52f); moveTo(28f, 52f); lineTo(16f, 80f); moveTo(28f, 52f); lineTo(40f, 80f); moveTo(72f, 52f); lineTo(60f, 80f); moveTo(72f, 52f); lineTo(84f, 80f) },
            stroke(useAccent = true) { addCircle(50f, 18f, 9f, Path.Direction.CW); addCircle(28f, 52f, 8f, Path.Direction.CW); addCircle(72f, 52f, 8f, Path.Direction.CW); addCircle(16f, 82f, 6f, Path.Direction.CW); addCircle(40f, 82f, 6f, Path.Direction.CW); addCircle(60f, 82f, 6f, Path.Direction.CW); addCircle(84f, 82f, 6f, Path.Direction.CW) },
        )
    },
    SketchAsset("computer_database_schema", "مخطط علاقات قاعدة البيانات", "الحوسبة", listOf("قاعدة بيانات", "كيان", "علاقة", "جدول", "database schema", "entity relationship")) {
        listOf(
            stroke(width = 1.0f) { addRoundRect(RectF(8f, 30f, 34f, 68f), 4f, 4f, Path.Direction.CW); addRoundRect(RectF(66f, 30f, 92f, 68f), 4f, 4f, Path.Direction.CW); moveTo(34f, 49f); lineTo(66f, 49f) },
            stroke(useAccent = true) { addOval(RectF(38f, 38f, 62f, 60f), Path.Direction.CW); moveTo(19f, 38f); lineTo(19f, 60f); moveTo(81f, 38f); lineTo(81f, 60f) },
        )
    },

    // Geography (2)
    SketchAsset("geography_contour_map", "خريطة خطوط الكنتور", "الجغرافيا", listOf("كنتور", "ارتفاع", "تضاريس", "خريطة طبوغرافية", "contour map", "topography")) {
        listOf(
            stroke(width = 1.0f) { addOval(RectF(12f, 24f, 88f, 78f), Path.Direction.CW); addOval(RectF(22f, 31f, 78f, 70f), Path.Direction.CW); addOval(RectF(32f, 38f, 68f, 62f), Path.Direction.CW) },
            stroke(useAccent = true) { addCircle(50f, 50f, 4f, Path.Direction.CW); moveTo(14f, 50f); lineTo(5f, 50f) },
        )
    },
    SketchAsset("geography_volcano", "مقطع البركان", "الجغرافيا", listOf("بركان", "حمم", "فوهة", "جيولوجيا", "volcano", "lava")) {
        listOf(
            stroke(width = 1.15f) { moveTo(8f, 82f); lineTo(30f, 55f); lineTo(40f, 28f); lineTo(60f, 28f); lineTo(70f, 55f); lineTo(92f, 82f); close(); moveTo(40f, 28f); lineTo(35f, 18f); moveTo(60f, 28f); lineTo(65f, 18f) },
            stroke(useAccent = true) { moveTo(50f, 29f); lineTo(50f, 70f); moveTo(50f, 52f); lineTo(32f, 72f); moveTo(50f, 52f); lineTo(68f, 72f); moveTo(38f, 18f); lineTo(32f, 8f); moveTo(62f, 18f); lineTo(68f, 8f) },
        )
    },

    // Engineering (3)
    SketchAsset("engineering_gearbox", "مجموعة التروس ونقل الحركة", "الهندسة", listOf("علبة تروس", "تروس", "نقل حركة", "ميكانيكا", "gearbox", "gears")) {
        listOf(
            stroke(width = 1.1f) { addCircle(34f, 50f, 21f, Path.Direction.CW); addCircle(69f, 50f, 14f, Path.Direction.CW); addCircle(34f, 50f, 7f, Path.Direction.CW); addCircle(69f, 50f, 5f, Path.Direction.CW) },
            stroke(useAccent = true) { for (a in 0..315 step 45) { val r = Math.toRadians(a.toDouble()); moveTo(34f + 21f * kotlin.math.cos(r).toFloat(), 50f + 21f * kotlin.math.sin(r).toFloat()); lineTo(34f + 27f * kotlin.math.cos(r).toFloat(), 50f + 27f * kotlin.math.sin(r).toFloat()) }; for (a in 0..300 step 60) { val r = Math.toRadians(a.toDouble()); moveTo(69f + 14f * kotlin.math.cos(r).toFloat(), 50f + 14f * kotlin.math.sin(r).toFloat()); lineTo(69f + 19f * kotlin.math.cos(r).toFloat(), 50f + 19f * kotlin.math.sin(r).toFloat()) } },
        )
    },
    SketchAsset("engineering_robot_arm", "الذراع الروبوتية", "الهندسة", listOf("روبوت", "ذراع آلية", "مفصل", "تحكم", "robot arm", "robotics")) {
        listOf(
            stroke(width = 1.15f) { addRect(RectF(24f, 82f, 76f, 92f), Path.Direction.CW); moveTo(50f, 82f); lineTo(50f, 70f); moveTo(50f, 70f); lineTo(30f, 45f); lineTo(56f, 24f); lineTo(76f, 16f) },
            stroke(useAccent = true, width = 1.1f) { addCircle(50f, 70f, 7f, Path.Direction.CW); addCircle(30f, 45f, 6f, Path.Direction.CW); addCircle(56f, 24f, 6f, Path.Direction.CW); moveTo(76f, 16f); lineTo(88f, 8f); moveTo(76f, 16f); lineTo(90f, 22f) },
        )
    },
    SketchAsset("engineering_beam_loads", "العارضة والتحميل الإنشائي", "الهندسة", listOf("عارضة", "كمرة", "حمل", "دعم", "beam loads", "structural")) {
        listOf(
            stroke(width = 1.15f) { moveTo(14f, 56f); lineTo(86f, 56f); moveTo(14f, 56f); lineTo(6f, 72f); lineTo(22f, 72f); close(); moveTo(86f, 56f); lineTo(78f, 72f); lineTo(94f, 72f); close() },
            stroke(useAccent = true, width = 1.1f) { for (x in 25..75 step 25) { moveTo(x.toFloat(), 12f); lineTo(x.toFloat(), 48f); lineTo((x - 5).toFloat(), 40f); moveTo(x.toFloat(), 48f); lineTo((x + 5).toFloat(), 40f) } },
        )
    },

    // Architecture (1)
    SketchAsset("architecture_floor_plan", "مخطط طابق معماري مبسط", "العمارة", listOf("مخطط طابق", "غرف", "أبواب", "عمارة", "floor plan", "architecture")) {
        listOf(
            stroke(width = 1.15f) {
                addRect(RectF(12f, 14f, 88f, 86f), Path.Direction.CW)
                moveTo(50f, 14f); lineTo(50f, 42f); moveTo(12f, 48f); lineTo(50f, 48f)
                moveTo(50f, 62f); lineTo(88f, 62f); moveTo(68f, 62f); lineTo(68f, 86f)
            },
            stroke(useAccent = true, width = 0.9f) {
                moveTo(50f, 42f); lineTo(62f, 42f)
                moveTo(50f, 62f); lineTo(62f, 62f)
                moveTo(68f, 62f); lineTo(68f, 74f)
                moveTo(12f, 48f); lineTo(24f, 48f)
            },
        )
    },
)
