package com.example.model

import java.util.UUID

/**
 * Approved multi-disciplinary workspaces supported by Academiyat Video Studio.
 * One unified studio, specialized workspaces & simulation engines inside it.
 */
enum class StudioDomain(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val labelTr: String,
    val taglineAr: String,
    val defaultTheme: BoardTheme,
    val accentHex: Long,
    val defaultSketchId: String,
    val safetyDisclaimerAr: String = "",
    val suggestedLabId: String = "studio3d",
) {
    GENERAL(
        id = "general",
        labelAr = "عام وتعليمي",
        labelEn = "General",
        labelTr = "Genel",
        taglineAr = "سبورة بيضاء، نصوص، رسومات، صوت، ومحرر مشاهد متكامل.",
        defaultTheme = BoardTheme.WHITEBOARD,
        accentHex = 0xFFD97706,
        defaultSketchId = "lightbulb",
        suggestedLabId = "studio3d",
    ),
    PHYSICS(
        id = "physics",
        labelAr = "الفيزياء",
        labelEn = "Physics",
        labelTr = "Fizik",
        taglineAr = "معادلات، حركة، مقذوفات، بندول، طاقة، ومحاكاة فيزيائية.",
        defaultTheme = BoardTheme.BLUEPRINT,
        accentHex = 0xFF0EA5E9,
        defaultSketchId = "atom",
        suggestedLabId = "physics",
    ),
    CHEMISTRY(
        id = "chemistry",
        labelAr = "الكيمياء",
        labelEn = "Chemistry",
        labelTr = "Kimya",
        taglineAr = "جزيئات ثلاثية الأبعاد، كتلة مولية، روابط، ومعادلات موزونة.",
        defaultTheme = BoardTheme.WHITEBOARD,
        accentHex = 0xFF0F766E,
        defaultSketchId = "flask",
        suggestedLabId = "chemistry",
    ),
    BIOLOGY(
        id = "biology",
        labelAr = "العلوم الحيوية",
        labelEn = "Biology",
        labelTr = "Biyoloji",
        taglineAr = "الخلايا، الأنسجة، الحمض النووي DNA، والأعضاء ثلاثية الأبعاد.",
        defaultTheme = BoardTheme.NOTEBOOK,
        accentHex = 0xFF047857,
        defaultSketchId = "dna",
        suggestedLabId = "studio3d",
    ),
    MEDICAL(
        id = "medical",
        labelAr = "العلوم الطبية",
        labelEn = "Medical",
        labelTr = "Tıp",
        taglineAr = "تشريح ثلاثي الأبعاد، قلب، أوعية دموية، وتدريب سريري.",
        defaultTheme = BoardTheme.WHITEBOARD,
        accentHex = 0xFFDC4C3E,
        defaultSketchId = "heart",
        safetyDisclaimerAr = "محتوى تعليمي مرجعي فقط — لا يمثل تشخيصاً طبياً أو توجيهاً علاجياً فردياً. راجع طبيباً مختصاً أو مرجعاً طبياً معتمداً.",
        suggestedLabId = "studio3d",
    ),
    ENGINEERING(
        id = "engineering",
        labelAr = "الهندسة",
        labelEn = "Engineering",
        labelTr = "Mühendislik",
        taglineAr = "المحرك الكهربائي، الآلات، المخططات الزرقاء، وتفكيك المجسمات.",
        defaultTheme = BoardTheme.BLUEPRINT,
        accentHex = 0xFF4338CA,
        defaultSketchId = "gear",
        suggestedLabId = "studio3d",
    ),
    ELECTRONICS(
        id = "electronics",
        labelAr = "الإلكترونيات والدارات",
        labelEn = "Electronics",
        labelTr = "Elektronik",
        taglineAr = "دارات تفاعلية، قانون أوم، مكثفات، LED، وراسم إشارة Oscilloscope.",
        defaultTheme = BoardTheme.BLUEPRINT,
        accentHex = 0xFF0284C7,
        defaultSketchId = "cpu",
        safetyDisclaimerAr = "تحذير: المحاكاة تعليمية مبسطة للتيار والجهد. تحقق من القيم والقدرة الفعلية قبل تجربة أي دارة حقيقية.",
        suggestedLabId = "electronics",
    ),
    REPAIR(
        id = "repair",
        labelAr = "صيانة الهواتف والحاسوب",
        labelEn = "Device Repair",
        labelTr = "Cihaz Tamiri",
        taglineAr = "توأم رقمي قابل للتفكيك، خطوات الفحص الـ 10، وإجراءات السلامة.",
        defaultTheme = BoardTheme.CHALKBOARD,
        accentHex = 0xFFF59E0B,
        defaultSketchId = "wrench",
        safetyDisclaimerAr = "تحذير سلامة: افصل مصدر الطاقة والبطارية دائماً قبل الفك، وتجنب ثقب أو ثني بطاريات الليثيوم، واستخدم حماية التفريغ الكهروستاتيكي (ESD).",
        suggestedLabId = "repair",
    ),
    WEATHER(
        id = "weather",
        labelAr = "الأرصاد والمناخ",
        labelEn = "Meteorology",
        labelTr = "Meteoroloji",
        taglineAr = "طبقات الغلاف الجوي، الضغط والحرارة، قاعدة السحب، والمنخفضات.",
        defaultTheme = BoardTheme.BLUEPRINT,
        accentHex = 0xFF06B6D4,
        defaultSketchId = "water_cycle",
        safetyDisclaimerAr = "الحسابات مبنية على نموذج الجو القياسي ISA ومعادلة ماغنوس التعليمية؛ لا تُستخدم للإنذار الجوي التشغيلي أو الملاحة الفعلية.",
        suggestedLabId = "weather",
    ),
    GEOGRAPHY(
        id = "geography",
        labelAr = "السفر والجغرافيا",
        labelEn = "Geography",
        labelTr = "Coğrafya",
        taglineAr = "الخرائط، المسارات، الطقس المحلي، والرحلات التعليمية.",
        defaultTheme = BoardTheme.NOTEBOOK,
        accentHex = 0xFF0D9488,
        defaultSketchId = "globe",
        suggestedLabId = "weather",
    ),
    PROGRAMMING(
        id = "programming",
        labelAr = "البرمجة والخوارزميات",
        labelEn = "Programming",
        labelTr = "Programlama",
        taglineAr = "تصور الخوارزميات خطوة بخطوة، تتبع المتغيرات، وآلة الزمن (Time Machine).",
        defaultTheme = BoardTheme.CHALKBOARD,
        accentHex = 0xFF10B981,
        defaultSketchId = "code",
        suggestedLabId = "code",
    ),
    MATH(
        id = "math",
        labelAr = "الرياضيات",
        labelEn = "Mathematics",
        labelTr = "Matematik",
        taglineAr = "معادلات، دوال، هندسة فراغية، وسبورة خضراء واضحة.",
        defaultTheme = BoardTheme.CHALKBOARD,
        accentHex = 0xFFEAB308,
        defaultSketchId = "chart",
        suggestedLabId = "physics",
    );

    fun labelFor(language: AppLanguage): String = when (language) {
        AppLanguage.AR -> labelAr
        AppLanguage.EN -> labelEn
        AppLanguage.TR -> labelTr
    }

    companion object {
        fun fromId(id: String): StudioDomain = entries.firstOrNull { it.id == id } ?: GENERAL
    }
}

enum class SimulationAccuracyTag(val id: String, val labelAr: String) {
    ANALYTICAL("analytical", "نموذج تحليلي دقيق"),
    NUMERICAL_SIM("numerical", "محاكاة عددية تعليمية"),
    ILLUSTRATIVE("illustrative", "تمثيل بصري توضيحي");

    companion object {
        fun fromId(id: String): SimulationAccuracyTag = entries.firstOrNull { it.id == id } ?: ILLUSTRATIVE
    }
}

data class ScientificReference(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val authorOrSource: String,
    val url: String = "",
    val accuracyTag: SimulationAccuracyTag = SimulationAccuracyTag.ANALYTICAL,
    val licenseNote: String = "",
)

data class QuizQuestion(
    val id: String = UUID.randomUUID().toString(),
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String = "",
)

/**
 * Extensible plugin descriptor — allows future domain engines/labs
 * to register uniformly inside Academiyat Studio Platform.
 */
data class StudioModuleSpec(
    val id: String,
    val domain: StudioDomain,
    val titleAr: String,
    val subtitleAr: String,
    val engineType: String,
    val accuracyTag: SimulationAccuracyTag,
    val version: String = "1.0.0",
)

object StudioEngineRegistry {
    val modules: List<StudioModuleSpec> = listOf(
        StudioModuleSpec(
            id = "studio3d",
            domain = StudioDomain.MEDICAL,
            titleAr = "استوديو 3D والتوأم الرقمي",
            subtitleAr = "قلب، هاتف، محرك، DNA + استيراد OBJ",
            engineType = "3D Software Perspective + Exploded View",
            accuracyTag = SimulationAccuracyTag.ILLUSTRATIVE,
        ),
        StudioModuleSpec(
            id = "physics",
            domain = StudioDomain.PHYSICS,
            titleAr = "مختبر الفيزياء",
            subtitleAr = "المقذوفات، البندول، حفظ الطاقة، وحسابات الحركة",
            engineType = "Analytical & RK4 Kinematics Engine",
            accuracyTag = SimulationAccuracyTag.ANALYTICAL,
        ),
        StudioModuleSpec(
            id = "electronics",
            domain = StudioDomain.ELECTRONICS,
            titleAr = "مختبر الإلكترونيات والدارة",
            subtitleAr = "قانون أوم، RC، LED، وراسم إشارة Oscilloscope",
            engineType = "DC/RC Circuit & Waveform Solver",
            accuracyTag = SimulationAccuracyTag.NUMERICAL_SIM,
        ),
        StudioModuleSpec(
            id = "chemistry",
            domain = StudioDomain.CHEMISTRY,
            titleAr = "مختبر الكيمياء والجزيئات",
            subtitleAr = "نماذج جزيئية 3D، كتلة مولية، ومعادلات موزونة",
            engineType = "CPK 3D Molecule & Stoichiometry Engine",
            accuracyTag = SimulationAccuracyTag.ANALYTICAL,
        ),
        StudioModuleSpec(
            id = "repair",
            domain = StudioDomain.REPAIR,
            titleAr = "استوديو الصيانة التقنية",
            subtitleAr = "إجراءات فك وإصلاح من 10 خطوات + تحذيرات سلامة",
            engineType = "Interactive Repair Workflow Engine",
            accuracyTag = SimulationAccuracyTag.ILLUSTRATIVE,
        ),
        StudioModuleSpec(
            id = "weather",
            domain = StudioDomain.WEATHER,
            titleAr = "استوديو الأرصاد والمناخ",
            subtitleAr = "نموذج ISA، نقطة الندى، قاعدة السحب، والإعصار",
            engineType = "ISA Atmosphere & Magnus-Tetens Engine",
            accuracyTag = SimulationAccuracyTag.NUMERICAL_SIM,
        ),
        StudioModuleSpec(
            id = "code",
            domain = StudioDomain.PROGRAMMING,
            titleAr = "استوديو البرمجة والخوارزميات",
            subtitleAr = "تتبع الفرز والبحث خطوة بخطوة مع آلة الزمن",
            engineType = "Step-Trace Algorithm Visualizer Engine",
            accuracyTag = SimulationAccuracyTag.ANALYTICAL,
        ),
    )

    fun byId(id: String): StudioModuleSpec? = modules.firstOrNull { it.id == id }
}
