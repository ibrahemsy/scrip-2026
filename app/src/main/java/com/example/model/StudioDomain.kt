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
        suggestedLabId = "math",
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
        StudioModuleSpec("math-algebra", StudioDomain.MATH, "مختبر الجبر", "المعادلات الخطية والتعابير والمتغيرات.", "Linear Algebra Practice", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-systems", StudioDomain.MATH, "مختبر أنظمة المعادلات", "حل نظام معادلتين بمجهولين والمحددات.", "Linear Systems Solver", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-inequalities", StudioDomain.MATH, "مختبر المتباينات", "المتباينات الخطية والفترات واتجاه الحل.", "Inequality Solver", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-functions", StudioDomain.MATH, "مختبر الدوال", "الدوال الخطية والميل والمقطع وجداول القيم.", "Function Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-polynomials", StudioDomain.MATH, "مختبر كثيرات الحدود", "تقييم كثيرات الحدود والمميز والجذور.", "Polynomial Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-exponents", StudioDomain.MATH, "مختبر الأسس والجذور", "قوانين الأسس والقوى والجذور.", "Exponents & Roots", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-logarithms", StudioDomain.MATH, "مختبر اللوغاريتمات", "اللوغاريتم الطبيعي والعشري وتغيير الأساس.", "Logarithm Calculator", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-sequences", StudioDomain.MATH, "مختبر المتتاليات والمتسلسلات", "المتتاليات الحسابية والحد النوني والمجموع.", "Sequences Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-trigonometry", StudioDomain.MATH, "مختبر المثلثات", "الجيب وجيب التمام والظل وحساب الأضلاع.", "Trigonometry Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-geometry", StudioDomain.MATH, "مختبر الهندسة والقياس", "المساحات والمحيطات والحجوم والأشكال.", "Geometry Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-analytic-geometry", StudioDomain.MATH, "مختبر الهندسة التحليلية", "الميل والمسافة ومنتصف القطعة والإحداثيات.", "Analytic Geometry", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-vectors", StudioDomain.MATH, "مختبر المتجهات", "المقادير والمركبات والضرب القياسي والزوايا.", "Vector Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-matrices", StudioDomain.MATH, "مختبر المصفوفات", "المحدد ومعكوس المصفوفة 2×2.", "Matrix Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-derivatives", StudioDomain.MATH, "مختبر التفاضل والمشتقات", "اشتقاق كثيرات الحدود وقيمة المشتقة.", "Differentiation Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-integrals", StudioDomain.MATH, "مختبر التكامل", "التكامل المحدد وقاعدة القوة.", "Integration Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-probability", StudioDomain.MATH, "مختبر الاحتمالات", "الاحتمال البسيط والمتمم وفضاء العينة.", "Probability Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("math-number-theory", StudioDomain.MATH, "مختبر نظرية الأعداد", "القاسم الأكبر والمضاعف الأصغر.", "Number Theory", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-kinematics", StudioDomain.PHYSICS, "مختبر الحركة الخطية", "الحركة بتسارع ثابت والإزاحة والسرعة.", "Kinematics Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-newton", StudioDomain.PHYSICS, "مختبر قوانين نيوتن", "القوة والكتلة والتسارع والاتزان.", "Newton Laws Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-work-energy", StudioDomain.PHYSICS, "مختبر الشغل والطاقة", "الشغل وطاقة الحركة وطاقة الوضع.", "Work & Energy", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-momentum", StudioDomain.PHYSICS, "مختبر الزخم والتصادم", "الزخم الخطي والدفع وحفظ الزخم.", "Momentum Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-impulse", StudioDomain.PHYSICS, "مختبر الدفع", "القوة والزمن والتغير في الزخم.", "Impulse Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-circular", StudioDomain.PHYSICS, "مختبر الحركة الدائرية", "التسارع المركزي والقوة والسرعة الزاوية.", "Circular Motion", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-gravitation", StudioDomain.PHYSICS, "مختبر الجاذبية العامة", "قانون نيوتن للجذب بين الكتل.", "Universal Gravitation", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-density", StudioDomain.PHYSICS, "مختبر الكثافة والطفو", "الكثافة والكتلة والحجم ومبادئ الطفو.", "Density Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-fluids", StudioDomain.PHYSICS, "مختبر الموائع والضغط", "ضغط السوائل والعمق والكثافة.", "Fluid Pressure", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-heat", StudioDomain.PHYSICS, "مختبر الحرارة والسعة الحرارية", "الحرارة النوعية والاتزان الحراري.", "Heat & Calorimetry", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-ideal-gas", StudioDomain.PHYSICS, "مختبر الغاز المثالي", "قانون PV=nRT ومتغيرات الحالة.", "Ideal Gas Law", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-waves", StudioDomain.PHYSICS, "مختبر الموجات", "السرعة والتردد والطول الموجي والدور.", "Wave Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-sound", StudioDomain.PHYSICS, "مختبر الصوت", "سرعة الصوت والطول الموجي والتردد.", "Sound Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-optics", StudioDomain.PHYSICS, "مختبر البصريات والعدسات", "معادلة العدسات والتكبير والصورة.", "Optics Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-electrostatics", StudioDomain.PHYSICS, "مختبر الكهرباء الساكنة", "قانون كولوم والقوى الكهربائية.", "Electrostatics", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-magnetism", StudioDomain.PHYSICS, "مختبر المغناطيسية", "قوة لورنتز وتأثير المجال المغناطيسي.", "Magnetism Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-modern", StudioDomain.PHYSICS, "مختبر الفيزياء الحديثة والكم", "طاقة الفوتون وتكافؤ الكتلة والطاقة.", "Modern Physics Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("physics-pendulum", StudioDomain.PHYSICS, "مختبر البندول البسيط", "الدور والتردد وتأثير طول الخيط والجاذبية.", "Pendulum Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-atomic", StudioDomain.CHEMISTRY, "مختبر بنية الذرة", "العدد الذري والكتلي والبروتونات والنيوترونات.", "Atomic Structure", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-isotopes", StudioDomain.CHEMISTRY, "مختبر النظائر والكتلة الذرية", "الوفرة النسبية والكتلة الذرية المتوسطة.", "Isotope Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-molar-mass", StudioDomain.CHEMISTRY, "مختبر الكتلة المولية", "تحليل الصيغ الكيميائية وحساب g/mol.", "Molar Mass Parser", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-stoichiometry", StudioDomain.CHEMISTRY, "مختبر الحسابات الستوكيومترية", "المولات والنسب المولية والمردود النظري.", "Stoichiometry Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-limiting", StudioDomain.CHEMISTRY, "مختبر المتفاعل المحدد", "تحديد المتفاعل المحدد من كميات المواد.", "Limiting Reagent", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-gases", StudioDomain.CHEMISTRY, "مختبر قوانين الغازات", "قانون الغاز المثالي والعلاقات الحجمية.", "Gas Laws", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-molarity", StudioDomain.CHEMISTRY, "مختبر المحاليل والمولارية", "المولارية والكمية والحجم والتركيز.", "Molarity Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-ph", StudioDomain.CHEMISTRY, "مختبر الأحماض والأس الهيدروجيني", "حساب pH وفق نموذج حمض قوي مبسط.", "Acid Base & pH", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-neutralization", StudioDomain.CHEMISTRY, "مختبر التعادل والمعايرة", "معادلة التعادل ونقطة التكافؤ.", "Titration Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-yield", StudioDomain.CHEMISTRY, "مختبر المردود ونسبة الإنتاج", "المردود الفعلي والنظري والنسبة المئوية.", "Reaction Yield", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-thermochemistry", StudioDomain.CHEMISTRY, "مختبر الكيمياء الحرارية", "الحرارة الممتصة والمنطلقة وحساب q.", "Thermochemistry", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-equilibrium", StudioDomain.CHEMISTRY, "مختبر الاتزان الكيميائي", "قانون فعل الكتلة وحساب Kc.", "Equilibrium Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-kinetics", StudioDomain.CHEMISTRY, "مختبر حركية التفاعلات", "قانون السرعة والرتبة وثابت السرعة.", "Chemical Kinetics", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-redox", StudioDomain.CHEMISTRY, "مختبر الأكسدة والاختزال", "أعداد التأكسد وانتقال الإلكترونات.", "Redox Workbench", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-electrochemistry", StudioDomain.CHEMISTRY, "مختبر الكيمياء الكهربائية", "جهد الخلية وطاقة غيبس.", "Electrochemistry", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-organic", StudioDomain.CHEMISTRY, "مختبر الكيمياء العضوية", "الألكانات والصيغ الجزيئية والكتلة المولية.", "Organic Chemistry", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-mass-percent", StudioDomain.CHEMISTRY, "مختبر التركيب والنسب المئوية", "النسبة المئوية الكتلية في المخاليط.", "Mass Percent", SimulationAccuracyTag.ANALYTICAL),
        StudioModuleSpec("chem-electron-shells", StudioDomain.CHEMISTRY, "مختبر التوزيع الإلكتروني", "توزيع الإلكترونات على الأغلفة بصورة مبسطة.", "Electron Shells", SimulationAccuracyTag.ANALYTICAL),
    )

    fun byId(id: String): StudioModuleSpec? = modules.firstOrNull { it.id == id }
}
