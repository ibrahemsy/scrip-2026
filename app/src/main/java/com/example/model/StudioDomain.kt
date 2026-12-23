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
        suggestedLabId = "research",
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
        suggestedLabId = "biology",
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
        suggestedLabId = "medical",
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
        suggestedLabId = "civil-engineering",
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
        suggestedLabId = "geography",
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
        StudioModuleSpec("studio3d", StudioDomain.MEDICAL, "استوديو 3D والتوأم الرقمي", "القلب والهاتف والمحرك وDNA واستيراد OBJ.", "3D Model Explorer", SimulationAccuracyTag.ILLUSTRATIVE),
        StudioModuleSpec("physics", StudioDomain.PHYSICS, "مختبر الفيزياء", "الحركة والمقذوفات والبندول والطاقة.", "Analytical & RK4 Physics", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("electronics", StudioDomain.ELECTRONICS, "مختبر الإلكترونيات والدوائر", "قانون أوم ودوائر RC وLED وراسم الإشارة.", "Circuit & Waveform Solver", SimulationAccuracyTag.NUMERICAL_SIM),
        StudioModuleSpec("chemistry", StudioDomain.CHEMISTRY, "مختبر الكيمياء والجزيئات", "الجزيئات والكتلة المولية والمعادلات الموزونة.", "Molecule & Stoichiometry Engine", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("repair", StudioDomain.REPAIR, "استوديو الصيانة التقنية", "تشخيص تعليمي وخطوات الفك والإصلاح والسلامة.", "Interactive Repair Workflow", SimulationAccuracyTag.ILLUSTRATIVE),
        StudioModuleSpec("weather", StudioDomain.WEATHER, "استوديو الأرصاد والمناخ", "الغلاف الجوي والرطوبة ونقطة الندى والسحب.", "Atmosphere & Dew Point Engine", SimulationAccuracyTag.NUMERICAL_SIM),
        StudioModuleSpec("code", StudioDomain.PROGRAMMING, "استوديو البرمجة والخوارزميات", "الخوارزميات وتتبع التنفيذ وحل المشكلات.", "Algorithm Trace Visualizer", SimulationAccuracyTag.ANALYTICAL),

        StudioModuleSpec("math", StudioDomain.MATH, "مختبر الرياضيات", "الجبر والمعادلات والدوال والهندسة والتفاضل.", "Equation & Mathematics Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("statistics", StudioDomain.MATH, "مختبر الإحصاء وتحليل البيانات", "الوصف الإحصائي والتشتت والعينات والاستبيانات.", "Descriptive Statistics Engine", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("biology", StudioDomain.BIOLOGY, "مختبر الأحياء والوراثة", "الخلية والأنسجة والوراثة وتسلسلات DNA.", "Biology & Genetics Workbench", SimulationAccuracyTag.ILLUSTRATIVE),
        StudioModuleSpec("medical", StudioDomain.MEDICAL, "مختبر العلوم الطبية", "التشريح والفسيولوجيا والمصطلحات والمؤشرات التعليمية.", "Medical Learning Workbench", SimulationAccuracyTag.ILLUSTRATIVE),
        StudioModuleSpec("dentistry", StudioDomain.MEDICAL, "مختبر طب الأسنان", "تشريح الأسنان والترقيم FDI ومكونات الفم.", "Dental Anatomy Learning", SimulationAccuracyTag.ILLUSTRATIVE),
        StudioModuleSpec("nursing", StudioDomain.MEDICAL, "مختبر التمريض والمهارات السريرية", "التقييم والملاحظة والتوثيق والمحاكاة.", "Clinical Skills Learning", SimulationAccuracyTag.ILLUSTRATIVE),
        StudioModuleSpec("pharmacy", StudioDomain.CHEMISTRY, "مختبر الصيدلة والكيمياء الدوائية", "التركيزات والمحاليل والوحدات والصيغ.", "Concentration & Dilution Learning", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("first-aid", StudioDomain.MEDICAL, "مختبر الإسعاف الأولي", "سيناريوهات تدريبية ومراجعة المخاطر وطلب المساعدة.", "First Aid Scenario Review", SimulationAccuracyTag.ILLUSTRATIVE),
        StudioModuleSpec("geography", StudioDomain.GEOGRAPHY, "مختبر الجغرافيا والخرائط", "مقاييس الرسم والخرائط والإحداثيات والتضاريس.", "Map Scale & Spatial Learning", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("astronomy", StudioDomain.GENERAL, "مختبر الفلك والفضاء", "الأجرام والمدارات والوحدات والمسافات الفلكية.", "Astronomy Scale Calculator", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("civil-engineering", StudioDomain.ENGINEERING, "مختبر الهندسة المدنية والإنشاء", "الأبعاد والمساحات والحجوم والرسومات الهندسية.", "Geometric Quantity Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("mechanical-engineering", StudioDomain.ENGINEERING, "مختبر الهندسة الميكانيكية", "القوة والعزم والحركة والآلات ونقل القدرة.", "Mechanics Calculator", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("architecture", StudioDomain.ENGINEERING, "مختبر العمارة والتصميم المعماري", "المخططات والمقاييس والتناسب والفراغات.", "Architectural Scale Workbench", SimulationAccuracyTag.ILLUSTRATIVE),
        StudioModuleSpec("automotive", StudioDomain.REPAIR, "مختبر هندسة السيارات", "نقل الحركة ونسب التروس وأنظمة المركبات.", "Automotive Systems Learning", SimulationAccuracyTag.ILLUSTRATIVE),
        StudioModuleSpec("aviation", StudioDomain.WEATHER, "مختبر علوم الطيران", "الجو القياسي والوحدات والارتفاع ومفاهيم الطيران.", "Standard Atmosphere Learning", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("cybersecurity", StudioDomain.PROGRAMMING, "مختبر الأمن السيبراني", "أمن دفاعي وعناوين IP ومبادئ الحماية.", "Defensive Network Analysis", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("networks", StudioDomain.PROGRAMMING, "مختبر شبكات الحاسوب", "عنونة الشبكات ونقل البيانات والسعة والأداء.", "Network Transfer Calculator", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("languages", StudioDomain.GENERAL, "مختبر اللغات والترجمة", "المفردات والتراكيب والبطاقات والأمثلة السياقية.", "Vocabulary & Translation Cards", SimulationAccuracyTag.ILLUSTRATIVE),
        StudioModuleSpec("writing", StudioDomain.GENERAL, "مختبر الكتابة الأكاديمية", "الفقرات والحجج والمراجع والتوثيق والاقتباس.", "Academic Writing Workbench", SimulationAccuracyTag.ILLUSTRATIVE),
        StudioModuleSpec("research", StudioDomain.GENERAL, "مختبر البحث العلمي والمنهجية", "السؤال والفرضية والمتغيرات والعينة والمنهج.", "Research Methods Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("history", StudioDomain.GENERAL, "مختبر التاريخ وتحليل المصادر", "المصادر الأولية والسياق والخط الزمني والأدلة.", "Historical Source Analysis", SimulationAccuracyTag.ILLUSTRATIVE),
        StudioModuleSpec("law", StudioDomain.GENERAL, "مختبر الدراسات القانونية", "منهج IRAC وتحليل الوقائع والقواعد والحجج.", "IRAC Case Analysis", SimulationAccuracyTag.ILLUSTRATIVE),
        StudioModuleSpec("accounting", StudioDomain.GENERAL, "مختبر المحاسبة والضرائب", "الحسابات والمجاميع والضرائب والتقارير المالية.", "Accounting Calculator", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("business", StudioDomain.GENERAL, "مختبر الأعمال والاقتصاد والتمويل", "الإيرادات والتكاليف والربحية والنمو.", "Business & Finance Calculator", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("agriculture", StudioDomain.BIOLOGY, "مختبر الزراعة والعلوم النباتية", "النبات والتربة والري وكثافة الزراعة.", "Agriculture Planning Workbench", SimulationAccuracyTag.ILLUSTRATIVE),
        StudioModuleSpec("environment", StudioDomain.WEATHER, "مختبر البيئة والاستدامة", "المياه والموارد والنفايات والمؤشرات البيئية.", "Environmental Metrics Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("design", StudioDomain.GENERAL, "مختبر الفنون والتصميم البصري", "التكوين والتناسب واللون والتسلسل البصري.", "Visual Design Workbench", SimulationAccuracyTag.ILLUSTRATIVE),
        StudioModuleSpec("music", StudioDomain.GENERAL, "مختبر الموسيقى والصوت", "النغمات والترددات والإيقاع ومبادئ الصوت.", "Musical Frequency Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("social-sciences", StudioDomain.GENERAL, "مختبر العلوم الاجتماعية", "الاستبيانات والمقاييس وتحليل الاستجابات.", "Survey & Likert Analysis", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("logistics", StudioDomain.GENERAL, "مختبر اللوجستيات وسلاسل الإمداد", "المخزون والطلب ومهلة التوريد ونقطة إعادة الطلب.", "Inventory Reorder Calculator", SimulationAccuracyTag.ANALYTICAL),
    )

    fun byId(id: String): StudioModuleSpec? = modules.firstOrNull { it.id == id }
}
