package com.example.engine3d

import com.example.simulation.MoleculeModel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length().coerceAtLeast(1e-6f)
        return Vec3(x / len, y / len, z / len)
    }
    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
}

data class Tri3D(
    val a: Vec3,
    val b: Vec3,
    val c: Vec3,
    val colorArgb: Int,
)

data class Part3D(
    val id: String,
    val labelAr: String,
    val descriptionAr: String,
    val colorArgb: Int,
    val triangles: List<Tri3D>,
    val explodeDir: Vec3 = Vec3(0f, 0f, 0f),
    val labelAnchor: Vec3 = Vec3(0f, 0f, 0f),
    val rotatesWithMotor: Boolean = false,
)

data class Scene3DModel(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val disclaimerAr: String = "",
    val parts: List<Part3D>,
) {
    val triangleCount: Int get() = parts.sumOf { it.triangles.size }
}

object MeshBuilder {

    fun box(cx: Float, cy: Float, cz: Float, wx: Float, hy: Float, dz: Float, color: Int): List<Tri3D> {
        val x0 = cx - wx / 2f; val x1 = cx + wx / 2f
        val y0 = cy - hy / 2f; val y1 = cy + hy / 2f
        val z0 = cz - dz / 2f; val z1 = cz + dz / 2f
        val v000 = Vec3(x0, y0, z0); val v100 = Vec3(x1, y0, z0)
        val v110 = Vec3(x1, y1, z0); val v010 = Vec3(x0, y1, z0)
        val v001 = Vec3(x0, y0, z1); val v101 = Vec3(x1, y0, z1)
        val v111 = Vec3(x1, y1, z1); val v011 = Vec3(x0, y1, z1)
        return listOf(
            // Front (+Z)
            Tri3D(v001, v101, v111, color), Tri3D(v001, v111, v011, color),
            // Back (-Z)
            Tri3D(v100, v000, v010, color), Tri3D(v100, v010, v110, color),
            // Top (+Y)
            Tri3D(v011, v111, v110, color), Tri3D(v011, v110, v010, color),
            // Bottom (-Y)
            Tri3D(v000, v100, v101, color), Tri3D(v000, v101, v001, color),
            // Right (+X)
            Tri3D(v101, v100, v110, color), Tri3D(v101, v110, v111, color),
            // Left (-X)
            Tri3D(v000, v001, v011, color), Tri3D(v000, v011, v010, color),
        )
    }

    fun sphere(cx: Float, cy: Float, cz: Float, rx: Float, ry: Float, rz: Float, color: Int, latSteps: Int = 8, lonSteps: Int = 12): List<Tri3D> {
        val tris = mutableListOf<Tri3D>()
        for (i in 0 until latSteps) {
            val lat0 = -PI / 2.0 + PI * i / latSteps
            val lat1 = -PI / 2.0 + PI * (i + 1) / latSteps
            val y0 = sin(lat0).toFloat(); val r0 = cos(lat0).toFloat()
            val y1 = sin(lat1).toFloat(); val r1 = cos(lat1).toFloat()
            for (j in 0 until lonSteps) {
                val lon0 = 2.0 * PI * j / lonSteps
                val lon1 = 2.0 * PI * (j + 1) / lonSteps
                val p00 = Vec3(cx + rx * r0 * cos(lon0).toFloat(), cy + ry * y0, cz + rz * r0 * sin(lon0).toFloat())
                val p01 = Vec3(cx + rx * r0 * cos(lon1).toFloat(), cy + ry * y0, cz + rz * r0 * sin(lon1).toFloat())
                val p10 = Vec3(cx + rx * r1 * cos(lon0).toFloat(), cy + ry * y1, cz + rz * r1 * sin(lon0).toFloat())
                val p11 = Vec3(cx + rx * r1 * cos(lon1).toFloat(), cy + ry * y1, cz + rz * r1 * sin(lon1).toFloat())
                tris += Tri3D(p00, p10, p11, color)
                tris += Tri3D(p00, p11, p01, color)
            }
        }
        return tris
    }

    fun cylinderY(cx: Float, cy: Float, cz: Float, radius: Float, height: Float, color: Int, segs: Int = 12): List<Tri3D> {
        val tris = mutableListOf<Tri3D>()
        val y0 = cy - height / 2f
        val y1 = cy + height / 2f
        val botCenter = Vec3(cx, y0, cz)
        val topCenter = Vec3(cx, y1, cz)
        for (i in 0 until segs) {
            val a0 = 2.0 * PI * i / segs
            val a1 = 2.0 * PI * (i + 1) / segs
            val b0 = Vec3(cx + radius * cos(a0).toFloat(), y0, cz + radius * sin(a0).toFloat())
            val b1 = Vec3(cx + radius * cos(a1).toFloat(), y0, cz + radius * sin(a1).toFloat())
            val t0 = Vec3(cx + radius * cos(a0).toFloat(), y1, cz + radius * sin(a0).toFloat())
            val t1 = Vec3(cx + radius * cos(a1).toFloat(), y1, cz + radius * sin(a1).toFloat())
            tris += Tri3D(b0, t0, t1, color)
            tris += Tri3D(b0, t1, b1, color)
            tris += Tri3D(topCenter, t1, t0, color)
            tris += Tri3D(botCenter, b0, b1, color)
        }
        return tris
    }

    fun beam(p1: Vec3, p2: Vec3, radius: Float, color: Int, segs: Int = 8): List<Tri3D> {
        val dir = p2 - p1
        val len = dir.length()
        if (len < 1e-5f) return emptyList()
        val axis = dir.normalized()
        val ref = if (abs(axis.y) < 0.9f) Vec3(0f, 1f, 0f) else Vec3(1f, 0f, 0f)
        val u = axis.cross(ref).normalized() * radius
        val v = axis.cross(u).normalized() * radius
        val tris = mutableListOf<Tri3D>()
        for (i in 0 until segs) {
            val a0 = 2.0 * PI * i / segs
            val a1 = 2.0 * PI * (i + 1) / segs
            val o0 = u * cos(a0).toFloat() + v * sin(a0).toFloat()
            val o1 = u * cos(a1).toFloat() + v * sin(a1).toFloat()
            val s0 = p1 + o0; val s1 = p1 + o1
            val e0 = p2 + o0; val e1 = p2 + o1
            tris += Tri3D(s0, e0, e1, color)
            tris += Tri3D(s0, e1, s1, color)
        }
        return tris
    }
}

/**
 * Built-in 3D Digital Twin models for Medical, Repair, Engineering, Biology & Chemistry.
 */
object BuiltIn3DModels {

    val catalogIds = listOf("heart", "phone", "motor", "dna")

    fun byId(id: String): Scene3DModel = when (id) {
        "heart" -> buildHeart()
        "phone" -> buildSmartphone()
        "motor" -> buildElectricMotor()
        "dna" -> buildDnaHelix()
        else -> buildHeart()
    }

    fun buildHeart(): Scene3DModel = Scene3DModel(
        id = "heart",
        titleAr = "القلب البشري ثلاثي الأبعاد",
        subtitleAr = "الحجرات الأربع، الشريان الأبهر، الوريد الأجوف، والشريان الرئوي",
        disclaimerAr = "نموذج تشريحي تعليمي مبسّط — لا يُستخدم للتشخيص الطبي.",
        parts = listOf(
            Part3D(
                id = "lv",
                labelAr = "البطين الأيسر",
                descriptionAr = "يضخ الدم المؤكسج (أحمر فاتح) إلى الشريان الأبهر لكافة الجسم.",
                colorArgb = 0xFFDC2626.toInt(),
                triangles = MeshBuilder.sphere(0.32f, -0.35f, 0.05f, 0.56f, 0.72f, 0.52f, 0xFFDC2626.toInt()),
                explodeDir = Vec3(0.75f, -0.45f, 0.15f),
                labelAnchor = Vec3(0.55f, -0.5f, 0.25f),
            ),
            Part3D(
                id = "rv",
                labelAr = "البطين الأيمن",
                descriptionAr = "يضخ الدم غير المؤكسج نحو الرئتين عبر الشريان الرئوي.",
                colorArgb = 0xFF991B1B.toInt(),
                triangles = MeshBuilder.sphere(-0.36f, -0.30f, 0.16f, 0.48f, 0.62f, 0.46f, 0xFF991B1B.toInt()),
                explodeDir = Vec3(-0.75f, -0.35f, 0.35f),
                labelAnchor = Vec3(-0.6f, -0.45f, 0.3f),
            ),
            Part3D(
                id = "la",
                labelAr = "الأذين الأيسر",
                descriptionAr = "يستقبل الدم المؤكسج القادم من الرئتين.",
                colorArgb = 0xFFEF4444.toInt(),
                triangles = MeshBuilder.sphere(0.42f, 0.38f, -0.05f, 0.36f, 0.34f, 0.34f, 0xFFEF4444.toInt()),
                explodeDir = Vec3(0.75f, 0.45f, -0.1f),
                labelAnchor = Vec3(0.65f, 0.48f, 0.1f),
            ),
            Part3D(
                id = "ra",
                labelAr = "الأذين الأيمن",
                descriptionAr = "يستقبل الدم العائد من الجسم عبر الوريد الأجوف.",
                colorArgb = 0xFF2563EB.toInt(),
                triangles = MeshBuilder.sphere(-0.44f, 0.34f, 0.08f, 0.38f, 0.36f, 0.34f, 0xFF2563EB.toInt()),
                explodeDir = Vec3(-0.8f, 0.4f, 0.2f),
                labelAnchor = Vec3(-0.7f, 0.45f, 0.1f),
            ),
            Part3D(
                id = "aorta",
                labelAr = "الشريان الأبهر (Aorta)",
                descriptionAr = "أكبر شريان في الجسم ينقل الدم المؤكسج من البطين الأيسر.",
                colorArgb = 0xFFF97316.toInt(),
                triangles = MeshBuilder.beam(Vec3(0.08f, 0.28f, -0.05f), Vec3(0.18f, 0.92f, -0.12f), 0.18f, 0xFFF97316.toInt()) +
                    MeshBuilder.beam(Vec3(0.18f, 0.92f, -0.12f), Vec3(0.55f, 0.72f, -0.2f), 0.15f, 0xFFF97316.toInt()),
                explodeDir = Vec3(0.3f, 0.85f, -0.2f),
                labelAnchor = Vec3(0.35f, 1.0f, -0.1f),
            ),
            Part3D(
                id = "vena_cava",
                labelAr = "الوريد الأجوف العلوي",
                descriptionAr = "يعيد الدم غير المؤكسج من الجزء العلوي للجسم للأذين الأيمن.",
                colorArgb = 0xFF1D4ED8.toInt(),
                triangles = MeshBuilder.cylinderY(-0.56f, 0.78f, -0.05f, 0.15f, 0.75f, 0xFF1D4ED8.toInt()),
                explodeDir = Vec3(-0.7f, 0.75f, -0.1f),
                labelAnchor = Vec3(-0.6f, 1.05f, 0f),
            ),
        ),
    )

    fun buildSmartphone(): Scene3DModel = Scene3DModel(
        id = "phone",
        titleAr = "التوأم الرقمي للهاتف الذكي",
        subtitleAr = "اسحب شريط التفكيك (Exploded View) لمعاينة البطارية واللوحة الأم والشاشة",
        disclaimerAr = "تحذير صيانة: افصل البطارية دائماً قبل لمس اللوحة الأم.",
        parts = listOf(
            Part3D(
                id = "chassis",
                labelAr = "الهيكل المعدني",
                descriptionAr = "إطار الألمنيوم الخلفي الذي يحمل المكونات ويبدّد الحرارة.",
                colorArgb = 0xFF475569.toInt(),
                triangles = MeshBuilder.box(0f, 0f, -0.35f, 1.15f, 2.0f, 0.10f, 0xFF475569.toInt()),
                explodeDir = Vec3(0f, 0f, -1.25f),
                labelAnchor = Vec3(0f, -0.85f, -0.45f),
            ),
            Part3D(
                id = "camera",
                labelAr = "وحدة الكاميرا الخلفية",
                descriptionAr = "حساسات العدسات المتعددة المثبتة أعلى الهيكل.",
                colorArgb = 0xFF0F172A.toInt(),
                triangles = MeshBuilder.box(-0.28f, 0.62f, -0.22f, 0.44f, 0.48f, 0.14f, 0xFF0F172A.toInt()) +
                    MeshBuilder.cylinderY(-0.34f, 0.70f, -0.12f, 0.10f, 0.08f, 0xFF38BDF8.toInt()),
                explodeDir = Vec3(-0.65f, 0.35f, -0.75f),
                labelAnchor = Vec3(-0.35f, 0.9f, -0.2f),
            ),
            Part3D(
                id = "battery",
                labelAr = "بطارية ليثيوم أيون",
                descriptionAr = "تحذير: لا تثقب البطارية أثناء الفك — افصل الكابل أولاً!",
                colorArgb = 0xFFF59E0B.toInt(),
                triangles = MeshBuilder.box(0f, -0.24f, -0.12f, 0.88f, 1.15f, 0.14f, 0xFFF59E0B.toInt()),
                explodeDir = Vec3(0f, -0.15f, -0.25f),
                labelAnchor = Vec3(0.45f, -0.25f, -0.1f),
            ),
            Part3D(
                id = "pcb",
                labelAr = "اللوحة الأم PCB",
                descriptionAr = "تحمل دوائر الطاقة والشحن والمعالج SoC والذاكرة.",
                colorArgb = 0xFF0F766E.toInt(),
                triangles = MeshBuilder.box(0.06f, 0.56f, -0.05f, 0.96f, 0.62f, 0.09f, 0xFF0F766E.toInt()),
                explodeDir = Vec3(0.55f, 0.30f, 0.15f),
                labelAnchor = Vec3(0.45f, 0.65f, 0.05f),
            ),
            Part3D(
                id = "soc",
                labelAr = "المعالج SoC + PMIC",
                descriptionAr = "عقل الهاتف ووحدة إدارة الطاقة والشحن.",
                colorArgb = 0xFF1E293B.toInt(),
                triangles = MeshBuilder.box(0.16f, 0.58f, 0.05f, 0.36f, 0.36f, 0.09f, 0xFF1E293B.toInt()),
                explodeDir = Vec3(0.85f, 0.48f, 0.55f),
                labelAnchor = Vec3(0.32f, 0.8f, 0.15f),
            ),
            Part3D(
                id = "oled",
                labelAr = "شاشة OLED",
                descriptionAr = "لوحة العرض المرنة متصلة باللوحة الأم عبر كابل Flex.",
                colorArgb = 0xFF1D4ED8.toInt(),
                triangles = MeshBuilder.box(0f, 0f, 0.16f, 1.08f, 1.92f, 0.08f, 0xFF1D4ED8.toInt()),
                explodeDir = Vec3(0f, 0f, 0.85f),
                labelAnchor = Vec3(0f, 0.1f, 0.25f),
            ),
            Part3D(
                id = "glass",
                labelAr = "زجاج اللمس الخارجي",
                descriptionAr = "الطبقة الواقية الخارجية مع حساس اللمس.",
                colorArgb = 0xFF93C5FD.toInt(),
                triangles = MeshBuilder.box(0f, 0f, 0.32f, 1.12f, 1.96f, 0.05f, 0xFF93C5FD.toInt()),
                explodeDir = Vec3(0f, 0f, 1.45f),
                labelAnchor = Vec3(0f, 0.95f, 0.35f),
            ),
        ),
    )

    fun buildElectricMotor(): Scene3DModel = Scene3DModel(
        id = "motor",
        titleAr = "المحرك الكهربائي DC",
        subtitleAr = "المغناطيس الثابت (شمال/جنوب)، الملف الدوّار، والمبدّل الكهربائي",
        parts = listOf(
            Part3D(
                id = "magnet_n",
                labelAr = "القطب الشمالي (N)",
                descriptionAr = "يولّد المجال المغناطيسي الثابت نحو القطب الجنوبي.",
                colorArgb = 0xFFDC2626.toInt(),
                triangles = MeshBuilder.box(-0.92f, 0f, 0f, 0.36f, 1.25f, 0.95f, 0xFFDC2626.toInt()),
                explodeDir = Vec3(-0.95f, 0f, 0f),
                labelAnchor = Vec3(-0.92f, 0.72f, 0f),
            ),
            Part3D(
                id = "magnet_s",
                labelAr = "القطب الجنوبي (S)",
                descriptionAr = "يستقبل خطوط المجال المغناطيسي الثابت.",
                colorArgb = 0xFF2563EB.toInt(),
                triangles = MeshBuilder.box(0.92f, 0f, 0f, 0.36f, 1.25f, 0.95f, 0xFF2563EB.toInt()),
                explodeDir = Vec3(0.95f, 0f, 0f),
                labelAnchor = Vec3(0.92f, 0.72f, 0f),
            ),
            Part3D(
                id = "rotor",
                labelAr = "الملف الدوّار (Armature)",
                descriptionAr = "يمر فيه التيار فيتعرض لقوة لورنتز وتدور العلبة حول المحور.",
                colorArgb = 0xFFD97706.toInt(),
                triangles = MeshBuilder.beam(Vec3(-0.46f, -0.35f, -0.25f), Vec3(-0.46f, 0.35f, -0.25f), 0.10f, 0xFFD97706.toInt()) +
                    MeshBuilder.beam(Vec3(0.46f, -0.35f, -0.25f), Vec3(0.46f, 0.35f, -0.25f), 0.10f, 0xFFD97706.toInt()) +
                    MeshBuilder.beam(Vec3(-0.46f, 0.35f, -0.25f), Vec3(0.46f, 0.35f, -0.25f), 0.10f, 0xFFD97706.toInt()) +
                    MeshBuilder.beam(Vec3(-0.46f, -0.35f, -0.25f), Vec3(0.46f, -0.35f, -0.25f), 0.10f, 0xFFD97706.toInt()) +
                    MeshBuilder.cylinderY(0f, 0f, 0f, 0.14f, 1.7f, 0xFF64748B.toInt()),
                explodeDir = Vec3(0f, 0.65f, 0.45f),
                labelAnchor = Vec3(0f, 0.6f, 0f),
                rotatesWithMotor = true,
            ),
            Part3D(
                id = "commutator",
                labelAr = "المبدّل (Commutator)",
                descriptionAr = "يعكس اتجاه التيار كل نصف دورة لضمان استمرار الدوران.",
                colorArgb = 0xFFF59E0B.toInt(),
                triangles = MeshBuilder.cylinderY(0f, -0.68f, 0f, 0.28f, 0.26f, 0xFFF59E0B.toInt()),
                explodeDir = Vec3(0f, -0.75f, 0.35f),
                labelAnchor = Vec3(0f, -0.82f, 0.25f),
                rotatesWithMotor = true,
            ),
            Part3D(
                id = "brushes",
                labelAr = "الفرش الكربونية",
                descriptionAr = "تنقل التيار الكهربائي المستمر للمبدّل الدوّار.",
                colorArgb = 0xFF1E293B.toInt(),
                triangles = MeshBuilder.box(-0.38f, -0.68f, 0f, 0.22f, 0.22f, 0.22f, 0xFF1E293B.toInt()) +
                    MeshBuilder.box(0.38f, -0.68f, 0f, 0.22f, 0.22f, 0.22f, 0xFF1E293B.toInt()),
                explodeDir = Vec3(0f, -1.0f, -0.25f),
                labelAnchor = Vec3(0.55f, -0.75f, 0f),
            ),
        ),
    )

    fun buildDnaHelix(): Scene3DModel {
        val strandA = mutableListOf<Tri3D>()
        val strandB = mutableListOf<Tri3D>()
        val rungsAT = mutableListOf<Tri3D>()
        val rungsCG = mutableListOf<Tri3D>()
        val count = 16
        val height = 2.4f
        val r = 0.58f
        for (i in 0 until count) {
            val t = i.toFloat() / (count - 1)
            val y = -height / 2f + t * height
            val angle = t * (2.6 * PI).toFloat()
            val pA = Vec3(r * cos(angle), y, r * sin(angle))
            val pB = Vec3(r * cos(angle + PI.toFloat()), y, r * sin(angle + PI.toFloat()))
            strandA += MeshBuilder.sphere(pA.x, pA.y, pA.z, 0.11f, 0.11f, 0.11f, 0xFF0EA5E9.toInt(), 5, 8)
            strandB += MeshBuilder.sphere(pB.x, pB.y, pB.z, 0.11f, 0.11f, 0.11f, 0xFF8B5CF6.toInt(), 5, 8)
            if (i % 2 == 0) {
                rungsAT += MeshBuilder.beam(pA, pB, 0.045f, 0xFF22C55E.toInt(), 6)
            } else {
                rungsCG += MeshBuilder.beam(pA, pB, 0.045f, 0xFFF59E0B.toInt(), 6)
            }
        }
        return Scene3DModel(
            id = "dna",
            titleAr = "الحمض النووي (DNA Double Helix)",
            subtitleAr = "شريطا السكر-الفوسفات والأزواج القاعدية (A–T و C–G)",
            parts = listOf(
                Part3D("strand_a", "الشريط الأول (5' → 3')", "الهيكل الخارجي من السكر والفوسفات.", 0xFF0EA5E9.toInt(), strandA, Vec3(-0.7f, 0f, 0f), Vec3(-0.6f, 0.9f, 0f)),
                Part3D("strand_b", "الشريط الثاني (3' → 5')", "الشريط المقابل الملتف لولبياً.", 0xFF8B5CF6.toInt(), strandB, Vec3(0.7f, 0f, 0f), Vec3(0.6f, -0.9f, 0f)),
                Part3D("at", "أزواج A–T", "الأدينين يرتبط دائماً بالثايمين برابطتين هيدروجينيتين.", 0xFF22C55E.toInt(), rungsAT, Vec3(0f, 0.35f, 0.6f), Vec3(0f, 0.3f, 0f)),
                Part3D("cg", "أزواج C–G", "السايتوسين يرتبط بالجوانين بثلاث روابط هيدروجينية.", 0xFFF59E0B.toInt(), rungsCG, Vec3(0f, -0.35f, -0.6f), Vec3(0f, -0.3f, 0f)),
            ),
        )
    }

    fun fromMolecule(mol: MoleculeModel): Scene3DModel {
        val atomParts = mol.atoms.mapIndexed { idx, atom ->
            Part3D(
                id = "atom_$idx",
                labelAr = "${atom.symbol} (${atom.nameAr})",
                descriptionAr = "الكتلة الذرية: ${atom.atomicMass} u",
                colorArgb = atom.colorArgb,
                triangles = MeshBuilder.sphere(atom.x, atom.y, atom.z, atom.radius * 0.72f, atom.radius * 0.72f, atom.radius * 0.72f, atom.colorArgb, 8, 12),
                explodeDir = Vec3(atom.x * 0.6f, atom.y * 0.6f, atom.z * 0.6f),
                labelAnchor = Vec3(atom.x, atom.y + atom.radius * 0.6f, atom.z),
            )
        }
        val bondTris = mutableListOf<Tri3D>()
        mol.bonds.forEach { b ->
            val a = mol.atoms.getOrNull(b.fromIndex) ?: return@forEach
            val c = mol.atoms.getOrNull(b.toIndex) ?: return@forEach
            val p1 = Vec3(a.x, a.y, a.z)
            val p2 = Vec3(c.x, c.y, c.z)
            if (b.order >= 2) {
                bondTris += MeshBuilder.beam(p1 + Vec3(0f, 0.08f, 0f), p2 + Vec3(0f, 0.08f, 0f), 0.06f, 0xFF94A3B8.toInt(), 6)
                bondTris += MeshBuilder.beam(p1 + Vec3(0f, -0.08f, 0f), p2 + Vec3(0f, -0.08f, 0f), 0.06f, 0xFF94A3B8.toInt(), 6)
            } else {
                bondTris += MeshBuilder.beam(p1, p2, 0.08f, 0xFF94A3B8.toInt(), 7)
            }
        }
        val parts = if (bondTris.isNotEmpty()) {
            atomParts + Part3D("bonds", "الروابط الكيميائية", "هندسة: ${mol.geometryAr}", 0xFF94A3B8.toInt(), bondTris)
        } else atomParts
        return Scene3DModel(
            id = "mol_${mol.id}",
            titleAr = "${mol.nameAr} (${mol.formula})",
            subtitleAr = "${mol.geometryAr} • الزاوية: ${mol.bondAngleDeg} • ${mol.polarityAr}",
            parts = parts,
        )
    }
}

/**
 * Pure Kotlin Wavefront .OBJ file parser & auto-normalizer (supports triangles & quads).
 */
object ObjImporter {
    fun parseObj(objText: String, titleAr: String = "نموذج OBJ مستورد"): Scene3DModel {
        val rawVerts = mutableListOf<Vec3>()
        val tris = mutableListOf<Tri3D>()
        val maxTris = 2_400 // Guard mobile software renderer smoothness

        for (rawLine in objText.lineSequence()) {
            val line = rawLine.trim()
            if (line.startsWith("v ")) {
                val p = line.split(Regex("\\s+"))
                if (p.size >= 4) {
                    val x = p[1].toFloatOrNull() ?: continue
                    val y = p[2].toFloatOrNull() ?: continue
                    val z = p[3].toFloatOrNull() ?: continue
                    rawVerts += Vec3(x, y, z)
                }
            } else if (line.startsWith("f ") && tris.size < maxTris) {
                val tokens = line.split(Regex("\\s+")).drop(1)
                val indices = tokens.mapNotNull { tok ->
                    val rawIdx = tok.substringBefore('/').toIntOrNull() ?: return@mapNotNull null
                    val resolved = if (rawIdx < 0) rawVerts.size + rawIdx else rawIdx - 1
                    if (resolved in rawVerts.indices) resolved else null
                }
                if (indices.size >= 3) {
                    for (k in 1 until indices.lastIndex) {
                        if (tris.size >= maxTris) break
                        tris += Tri3D(rawVerts[indices[0]], rawVerts[indices[k]], rawVerts[indices[k + 1]], 0xFF38BDF8.toInt())
                    }
                }
            }
        }

        if (rawVerts.isEmpty() || tris.isEmpty()) {
            throw IllegalArgumentException("ملف OBJ لا يحتوي على أوجه ثلاثية صالحة (v / f).")
        }

        // Normalize bounding box to radius ~1.1f centered at origin
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        for (v in rawVerts) {
            if (v.x < minX) minX = v.x; if (v.x > maxX) maxX = v.x
            if (v.y < minY) minY = v.y; if (v.y > maxY) maxY = v.y
            if (v.z < minZ) minZ = v.z; if (v.z > maxZ) maxZ = v.z
        }
        val center = Vec3((minX + maxX) / 2f, (minY + maxY) / 2f, (minZ + maxZ) / 2f)
        val extent = max(max(maxX - minX, maxY - minY), maxZ - minZ).coerceAtLeast(1e-4f)
        val scale = 2.0f / extent

        val normalized = tris.map { t ->
            Tri3D((t.a - center) * scale, (t.b - center) * scale, (t.c - center) * scale, t.colorArgb)
        }
        return Scene3DModel(
            id = "obj_custom",
            titleAr = titleAr,
            subtitleAr = "تم استيراد ${normalized.size} مثلث من ملف .OBJ",
            parts = listOf(
                Part3D(
                    id = "obj_mesh",
                    labelAr = "الشبكة المستوردة",
                    descriptionAr = "مجسم OBJ مُعاد توسيطه ومُضاء تلقائياً.",
                    colorArgb = 0xFF38BDF8.toInt(),
                    triangles = normalized,
                )
            ),
        )
    }
}
