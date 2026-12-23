package com.example.study

import java.util.Locale
import kotlin.math.ln
import kotlin.math.sqrt

data class StudyLabField(
    val key: String,
    val label: String,
    val hint: String,
    val defaultValue: String = "",
    val numeric: Boolean = false,
    val multiline: Boolean = false,
)

data class StudyLabDefinition(
    val id: String,
    val titleAr: String,
    val summaryAr: String,
    val tools: List<String>,
    val exerciseAr: String,
    val fields: List<StudyLabField>,
    val calculator: String,
    val scopeNoteAr: String = "",
)

data class StudyLabOutcome(
    val titleAr: String,
    val details: List<String>,
    val cautionAr: String = "",
)

object StudyLabCatalog {
    val definitions: List<StudyLabDefinition> = listOf(
        StudyLabDefinition("math", "مختبر الرياضيات", "حل المعادلات، الدوال، الهندسة، النسب، والتفاضل خطوة بخطوة.", listOf("حل المعادلة التربيعية", "فحص المميز والجذور", "تدريب على ترتيب خطوات الحل", "تدوين القوانين والوحدات"), "جرّب تغيير معاملات المعادلة ولاحظ كيف يتغير عدد الجذور.", listOf(StudyLabField("a", "المعامل a", "مثال: 1", "1", true), StudyLabField("b", "المعامل b", "مثال: -5", "-5", true), StudyLabField("c", "المعامل c", "مثال: 6", "6", true)), "quadratic"),
        StudyLabDefinition("statistics", "مختبر الإحصاء وتحليل البيانات", "تنظيف مجموعة بيانات صغيرة واستخراج المتوسط والوسيط والمنوال والمدى والانحراف المعياري.", listOf("إدخال بيانات مفصولة بفواصل", "حساب مقاييس النزعة المركزية", "حساب التشتت", "مقارنة أثر القيم المتطرفة"), "أدخل عينة من درجات الطلاب ثم قارن المتوسط بالوسيط.", listOf(StudyLabField("values", "مجموعة القيم", "مثال: 12, 15, 15, 18, 20", "12, 15, 15, 18, 20")), "statistics"),
        StudyLabDefinition("biology", "مختبر الأحياء والوراثة", "استكشاف الخلية والوراثة وتسلسل DNA ومبادئ التصنيف الحيوي.", listOf("إيجاد الشريط المكمل لـ DNA", "مراجعة أزواج القواعد A-T و C-G", "توثيق العينة والمشاهدة", "بناء مفردات علمية"), "أدخل تسلسلاً قصيراً من A وT وC وG واستخرج الشريط المكمل.", listOf(StudyLabField("sequence", "تسلسل DNA", "مثال: ATGCCG", "ATGCCG")), "dna"),
        StudyLabDefinition("medical", "مختبر العلوم الطبية", "مساحة دراسة للمصطلحات والتشريح والفسيولوجيا وقراءة المؤشرات بصورة تعليمية.", listOf("حساب مؤشر كتلة الجسم للبالغين لأغراض تعليمية", "تمييز القياس عن التشخيص", "تسجيل الملاحظات السريرية الوصفية", "ربط العضو بوظيفته"), "استخدم أداة المؤشر لفهم طريقة الحساب، لا لاتخاذ قرار علاجي.", listOf(StudyLabField("weight", "الوزن بالكيلوغرام", "مثال: 70", "70", true), StudyLabField("height", "الطول بالمتر", "مثال: 1.75", "1.75", true)), "bmi", "محتوى تعليمي فقط. مؤشر كتلة الجسم لا يشخّص الأمراض ولا يناسب جميع الأعمار أو الحالات."),
        StudyLabDefinition("dentistry", "مختبر طب الأسنان", "دراسة تشريح الأسنان والترقيم السني ومكونات الفم ومبادئ الوقاية.", listOf("قراءة ترميز FDI للأسنان الدائمة", "تمييز الربع والموضع", "مخطط فحص وصفي", "مصطلحات الأسنان والأنسجة"), "أدخل رمزاً سنياً من رقمين مثل 11 أو 36 لقراءة موضعه وفق نظام FDI.", listOf(StudyLabField("tooth", "رمز السن FDI", "مثال: 11 أو 36", "11", true)), "dentistry", "الترميز أداة تعليمية ولا يحل محل فحص طبيب الأسنان أو مخطط المريض السريري."),
        StudyLabDefinition("nursing", "مختبر التمريض والمهارات السريرية", "تنظيم الدراسة حول التقييم والملاحظة والتوثيق والتواصل ومهارات المحاكاة.", listOf("تحويل درجة الحرارة بين Celsius وFahrenheit", "ترتيب عناصر الملاحظة", "توثيق الوقت والوحدة والمصدر", "مراجعة سلامة الإجراء"), "حوّل درجة حرارة تدريبية إلى Fahrenheit وتدرّب على كتابة الوحدة.", listOf(StudyLabField("temperature", "درجة الحرارة المئوية °C", "مثال: 37", "37", true)), "temperature"),
        StudyLabDefinition("pharmacy", "مختبر الصيدلة والكيمياء الدوائية", "دراسة التركيزات والمحاليل والوحدات والصيغ الصيدلانية ومبادئ الحساب.", listOf("معادلة التخفيف C1V1=C2V2", "تحويل الوحدات", "تمييز التركيز عن الكمية", "التحقق من الوحدات قبل الحساب"), "استخدم مثالاً تعليمياً على التخفيف مع توحيد وحدات التركيز والحجم.", listOf(StudyLabField("c1", "التركيز الابتدائي C1", "مثال: 10", "10", true), StudyLabField("v1", "الحجم الابتدائي V1", "مثال: 5 mL", "5", true), StudyLabField("c2", "التركيز النهائي C2", "مثال: 2", "2", true)), "dilution", "مثال دراسي فقط، وليس أداة لتحضير دواء لمريض أو تحديد جرعة علاجية."),
        StudyLabDefinition("first-aid", "مختبر الإسعاف الأولي", "تدريب نظري منظم على تقييم الموقف وطلب المساعدة والتواصل ومراجعة السيناريوهات.", listOf("تحليل السيناريو وتحديد المخاطر", "تحديد ما يحتاج إلى مدرب معتمد", "تسجيل الملاحظات بعد المحاكاة", "مراجعة حقيبة ومعدات التدريب"), "اكتب سيناريو تدريبياً غير طارئ وحدد ما يحتاج إلى مراجعة المدرب.", listOf(StudyLabField("scenario", "السيناريو التدريبي", "اكتب وصف الحالة في بيئة تدريبية", "", false, true), StudyLabField("observations", "الملاحظات", "ما الذي لاحظته؟", "", false, true)), "worksheet", "في الطوارئ الحقيقية اتصل بخدمات الطوارئ المحلية فوراً. لا تعتمد على هذا المختبر بديلاً عن التدريب المعتمد."),
        StudyLabDefinition("geography", "مختبر الجغرافيا والخرائط", "قراءة مقياس الرسم والإحداثيات والتضاريس والبيانات المكانية.", listOf("تحويل المسافة على الخريطة إلى مسافة حقيقية", "قراءة مقياس 1:n", "توثيق مصدر الخريطة وتاريخها", "مقارنة الرموز والطبقات"), "اختر مقياس رسم ومسافة على الخريطة لحساب المسافة الأرضية.", listOf(StudyLabField("mapCm", "المسافة على الخريطة بالسنتيمتر", "مثال: 4", "4", true), StudyLabField("scale", "مقام مقياس الرسم 1:n", "مثال: 50000", "50000", true)), "map-scale"),
        StudyLabDefinition("astronomy", "مختبر الفلك والفضاء", "استكشاف الوحدات الفلكية والمدارات ومقاييس المسافة والزمن الضوئي.", listOf("تحويل الوحدة الفلكية إلى دقائق ضوئية", "تمييز السنة الضوئية عن وحدة الزمن", "مقارنة أحجام ومسافات الأجرام", "تسجيل افتراضات النموذج"), "حوّل مسافة بوحدة AU إلى زمن انتقال الضوء التقريبي.", listOf(StudyLabField("au", "المسافة بالوحدة الفلكية AU", "مثال: 1", "1", true)), "astronomy"),
        StudyLabDefinition("civil-engineering", "مختبر الهندسة المدنية والإنشاء", "الحسابات الهندسية الأولية للأبعاد والمساحات والحجوم والرسومات.", listOf("حساب حجم منشور مستطيل", "تحويل الوحدات", "إظهار الافتراضات والفاقد", "مراجعة المخططات قبل أي تطبيق"), "احسب حجماً هندسياً افتراضياً من الطول والعرض والارتفاع بالمتر.", listOf(StudyLabField("length", "الطول بالمتر", "مثال: 5", "5", true), StudyLabField("width", "العرض بالمتر", "مثال: 3", "3", true), StudyLabField("height", "الارتفاع بالمتر", "مثال: 0.2", "0.2", true)), "volume", "الحساب هندسي تعليمي ولا يمثل تصميماً إنشائياً أو اعتماداً للأحمال أو السلامة."),
        StudyLabDefinition("mechanical-engineering", "مختبر الهندسة الميكانيكية", "دراسة العزم والقوة والحركة ونسب النقل ومكونات الآلات.", listOf("حساب عزم القوة", "فهم ذراع العزم", "تسجيل الوحدات SI", "مقارنة الحالات"), "احسب العزم من القوة العمودية وذراعها بالمتر.", listOf(StudyLabField("force", "القوة بالنيوتن", "مثال: 50", "50", true), StudyLabField("arm", "ذراع القوة بالمتر", "مثال: 0.25", "0.25", true)), "torque", "المخرجات تعليمية ولا تكفي لتحديد أمان آلة أو تصميم ميكانيكي."),
        StudyLabDefinition("architecture", "مختبر العمارة والتصميم المعماري", "مقياس المخططات والفراغات والنسب والتكوين والتوثيق المعماري.", listOf("تحويل طول المخطط إلى طول واقعي", "قراءة مقياس 1:n", "مراجعة الأبعاد والوحدات", "تسجيل قيود التصميم"), "أدخل طولاً على المخطط ومقياس الرسم للحصول على الطول الحقيقي.", listOf(StudyLabField("drawingCm", "الطول على المخطط بالسنتيمتر", "مثال: 6", "6", true), StudyLabField("scale", "مقام المقياس 1:n", "مثال: 100", "100", true)), "architecture", "أداة قياس تعليمية وليست بديلاً عن المخططات الهندسية المعتمدة أو مراجعة الكود المحلي."),
        StudyLabDefinition("automotive", "مختبر هندسة السيارات", "فهم نسب التروس ومبادئ الحركة ومجموعات نقل القدرة والتشخيص التعليمي.", listOf("حساب نسبة التروس", "تقدير سرعة الخرج النظرية", "تفسير أثر نسبة النقل", "توثيق حالة النظام"), "قارن سرعة الدخل والخرج النظرية لمجموعة تروس بسيطة.", listOf(StudyLabField("driver", "عدد أسنان ترس القيادة", "مثال: 20", "20", true), StudyLabField("driven", "عدد أسنان ترس الخرج", "مثال: 40", "40", true), StudyLabField("rpm", "سرعة الدخل RPM", "مثال: 2000", "2000", true)), "gears", "الحساب مبسط ولا يمثل تشخيصاً أو إجراء إصلاح فعلياً لمركبة."),
        StudyLabDefinition("aviation", "مختبر علوم الطيران", "مبادئ الجو القياسي والوحدات والارتفاع والمفاهيم الأساسية للطيران.", listOf("حساب درجة الحرارة القياسية التقريبية بالارتفاع", "فهم نموذج ISA", "مراجعة وحدات الضغط والارتفاع", "تمييز التدريب عن التشغيل"), "احسب درجة الحرارة القياسية التقريبية في طبقة التروبوسفير.", listOf(StudyLabField("altitude", "الارتفاع بالمتر", "مثال: 1500", "1500", true)), "isa", "نموذج دراسي مبسط وليس بيانات طيران تشغيلية أو أداة ملاحة أو قرار سلامة."),
        StudyLabDefinition("cybersecurity", "مختبر الأمن السيبراني", "التعلم الدفاعي حول عناوين IP والشبكات والتهديدات وإجراءات الحماية.", listOf("حساب Network وBroadcast من IPv4/CIDR", "معرفة عدد العناوين المتاحة", "فهم التقسيم الشبكي", "تدريب على مبدأ أقل صلاحية"), "أدخل عنوان IP وبادئة CIDR لتحليل شبكة مختبرية.", listOf(StudyLabField("ip", "عنوان IPv4", "مثال: 192.168.1.10", "192.168.1.10"), StudyLabField("prefix", "بادئة الشبكة CIDR", "مثال: 24", "24", true)), "subnet", "استخدم الأدوات على شبكات تملكها أو لديك تصريح صريح لاختبارها فقط."),
        StudyLabDefinition("networks", "مختبر شبكات الحاسوب", "دراسة عنونة الشبكات ونقل البيانات والسعة وزمن النقل.", listOf("تقدير زمن نقل ملف", "التمييز بين MB وMb", "مقارنة السرعة النظرية والواقعية", "توثيق ظروف القياس"), "قدّر الزمن النظري لنقل ملف بحسب حجمه وسرعة الاتصال.", listOf(StudyLabField("size", "حجم الملف بالجيجابايت GB", "مثال: 1", "1", true), StudyLabField("speed", "السرعة بالميغابت/ثانية Mbps", "مثال: 100", "100", true)), "transfer"),
        StudyLabDefinition("languages", "مختبر اللغات والترجمة", "بطاقات مفردات وتراكيب وأمثلة ومقارنة بين اللغات وتدريب على الاسترجاع.", listOf("إنشاء بطاقة كلمة وترجمة", "إضافة جملة سياقية", "تمييز المعنى عن الترجمة الحرفية", "مراجعة المفردات دورياً"), "أنشئ بطاقة مفردة مع ترجمتها وجملة توضّح استخدامها.", listOf(StudyLabField("term", "الكلمة أو التعبير", "مثال: öğrenmek", ""), StudyLabField("translation", "المعنى أو الترجمة", "مثال: يتعلّم", ""), StudyLabField("example", "جملة سياقية", "اكتب مثالاً صحيحاً", "", false, true)), "language"),
        StudyLabDefinition("writing", "مختبر الكتابة الأكاديمية", "تنظيم الفقرات والحجج والمراجع والتوثيق والاقتباس وإعادة الصياغة.", listOf("إنشاء مسودة مرجع APA 7", "تمييز الاقتباس المباشر", "بناء فقرة ذات فكرة ودليل", "مراجعة الاتساق اللغوي"), "أدخل بيانات مصدر لإنشاء مسودة مرجع APA قابلة للمراجعة.", listOf(StudyLabField("author", "المؤلف أو الجهة", "مثال: اسم العائلة، أ.", ""), StudyLabField("year", "سنة النشر", "مثال: 2024", ""), StudyLabField("title", "عنوان المصدر", "عنوان الكتاب أو المقال", ""), StudyLabField("publisher", "الناشر أو اسم المجلة", "اسم الجهة الناشرة", "")), "citation", "راجع دليل المؤسسة ونوع المصدر قبل اعتماد المرجع النهائي."),
        StudyLabDefinition("research", "مختبر البحث العلمي والمنهجية", "صياغة السؤال والفرضية والمتغيرات والعينة وأدوات جمع البيانات.", listOf("تقدير أولي لحجم العينة عند مستوى ثقة 95%", "تحديد المتغيرات", "بناء خطة جمع بيانات", "تسجيل القيود والتحيزات"), "احسب تقديراً أولياً لحجم عينة لنسبة مجهولة بهامش خطأ محدد.", listOf(StudyLabField("margin", "هامش الخطأ بالمئة", "مثال: 5", "5", true)), "sample"),
        StudyLabDefinition("history", "مختبر التاريخ وتحليل المصادر", "تحليل الوثائق والشهادات والخط الزمني والسياق والمقارنة بين المصادر.", listOf("تحديد المؤلف والتاريخ والجمهور", "فحص المصدر الأولي والثانوي", "كشف الانحياز والسياق", "مقارنة الروايات والأدلة"), "سجّل بيانات مصدر تاريخي ثم قيّم أصالته وسياقه وانحيازاته.", listOf(StudyLabField("source", "عنوان المصدر", "اسم الوثيقة أو الشهادة", ""), StudyLabField("author", "المؤلف أو الجهة", "من أنشأ المصدر؟", ""), StudyLabField("date", "التاريخ والسياق", "متى وأين؟", ""), StudyLabField("evidence", "الدليل والقيود", "ما الذي يثبته وما الذي لا يثبته؟", "", false, true)), "history"),
        StudyLabDefinition("law", "مختبر الدراسات القانونية", "التفكير القانوني المنظم وتحليل الوقائع والقواعد وتطبيقها والاستنتاج.", listOf("منهج IRAC: المسألة والقاعدة والتطبيق والنتيجة", "فصل الوقائع عن الرأي", "توثيق الاختصاص والمصدر", "عرض الحجج المقابلة"), "املأ عناصر IRAC لمسألة افتراضية ضمن نظام قانوني محدد.", listOf(StudyLabField("issue", "المسألة القانونية", "ما السؤال القانوني؟", "", false, true), StudyLabField("rule", "القاعدة أو النص", "اذكر المصدر والاختصاص", "", false, true), StudyLabField("facts", "الوقائع والتطبيق", "كيف تنطبق القاعدة؟", "", false, true), StudyLabField("conclusion", "النتيجة الأولية", "ما الاستنتاج وحدوده؟", "", false, true)), "law", "تمرين أكاديمي عام وليس استشارة قانونية أو رأياً في قضية حقيقية."),
        StudyLabDefinition("accounting", "مختبر المحاسبة والضرائب", "دراسة القيود والمجاميع والضرائب وهوامش الربح ومبادئ التقارير المالية.", listOf("حساب ضريبة كنسبة افتراضية", "استخراج الإجمالي بعد الضريبة", "مراجعة أساس الحساب", "تسجيل العملية والقيد"), "أدخل مبلغاً ونسبة تدريبية لحساب الضريبة والإجمالي.", listOf(StudyLabField("amount", "المبلغ قبل الضريبة", "مثال: 1000", "1000", true), StudyLabField("rate", "النسبة المئوية", "مثال: 10", "10", true)), "vat", "لا تفترض أن النسبة الافتراضية هي النسبة القانونية في بلدك أو لفترة ضريبية معينة."),
        StudyLabDefinition("business", "مختبر الأعمال والاقتصاد والتمويل", "مبادئ الإيرادات والتكاليف والربحية والنمو والفائدة المركبة.", listOf("حساب نمو رأس المال بالفائدة المركبة", "فهم أثر الزمن والنسبة", "مقارنة الإيرادات والتكاليف", "تسجيل الافتراضات"), "احسب قيمة مستقبلية افتراضية بفائدة سنوية مركبة.", listOf(StudyLabField("principal", "المبلغ الابتدائي", "مثال: 1000", "1000", true), StudyLabField("rate", "النسبة السنوية بالمئة", "مثال: 5", "5", true), StudyLabField("years", "عدد السنوات", "مثال: 3", "3", true)), "compound", "محاكاة تعليمية وليست توقعاً للعوائد أو توصية استثمارية."),
        StudyLabDefinition("agriculture", "مختبر الزراعة والعلوم النباتية", "دراسة كثافة الزراعة والمسافات والري والتربة ومراحل نمو النبات.", listOf("تقدير عدد النباتات في مساحة", "حساب أثر مسافة الصفوف والنباتات", "تسجيل خصائص التربة", "مقارنة طرق الري"), "قدّر عدد مواقع الزراعة وفق مساحة ومسافات منتظمة.", listOf(StudyLabField("area", "المساحة بالمتر المربع", "مثال: 100", "100", true), StudyLabField("row", "المسافة بين الصفوف بالسنتيمتر", "مثال: 50", "50", true), StudyLabField("plant", "المسافة بين النباتات بالسنتيمتر", "مثال: 30", "30", true)), "plants"),
        StudyLabDefinition("environment", "مختبر البيئة والاستدامة", "تحليل استهلاك المياه والموارد والنفايات والمؤشرات البيئية.", listOf("تقدير استهلاك المياه لفترة", "تحويل اللتر إلى متر مكعب", "تحديد حدود القياس", "اقتراح مؤشرات استدامة"), "احسب إجمالي استهلاك مياه افتراضي خلال عدد من الأيام.", listOf(StudyLabField("daily", "الاستهلاك اليومي باللتر", "مثال: 120", "120", true), StudyLabField("days", "عدد الأيام", "مثال: 30", "30", true)), "water"),
        StudyLabDefinition("design", "مختبر الفنون والتصميم البصري", "ممارسة التكوين والتناسب واللون والتسلسل البصري وإعداد لوحات الأفكار.", listOf("حساب تقسيم ذهبي تقريبي", "اختبار التوازن البصري", "توثيق لوحة الألوان", "تجهيز موجز تصميم"), "أدخل طولاً أساسياً للحصول على تقسيم ذهبي تقريبي.", listOf(StudyLabField("length", "الطول الأساسي", "مثال: 100", "100", true)), "golden"),
        StudyLabDefinition("music", "مختبر الموسيقى والصوت", "دراسة الترددات والنغمات والإيقاع والعلاقات الصوتية ومبادئ التسجيل.", listOf("تحويل التردد إلى أقرب نغمة موسيقية", "قراءة رقم MIDI", "فهم مرجع A4=440Hz", "مقارنة التوافقيات"), "أدخل تردداً بوحدة Hz لمعرفة أقرب نغمة وفق الضبط القياسي.", listOf(StudyLabField("frequency", "التردد بالهرتز Hz", "مثال: 440", "440", true)), "music"),
        StudyLabDefinition("social-sciences", "مختبر العلوم الاجتماعية", "تنظيم الاستبيانات والمقاييس وتحليل الإجابات والمقارنة بين المجموعات.", listOf("حساب متوسط مقياس ليكرت", "توضيح أن المتوسط لا يثبت السببية", "مراجعة صياغة السؤال", "تسجيل حجم العينة"), "أدخل درجات استجابات على مقياس من 1 إلى 5 واحسب المتوسط.", listOf(StudyLabField("responses", "الاستجابات", "مثال: 4, 3, 5, 2, 4", "4, 3, 5, 2, 4")), "likert"),
        StudyLabDefinition("logistics", "مختبر اللوجستيات وسلاسل الإمداد", "مبادئ المخزون والطلب ومهلة التوريد ونقطة إعادة الطلب.", listOf("حساب نقطة إعادة الطلب", "إضافة مخزون الأمان", "توثيق مهلة التوريد", "مقارنة سيناريوهات الطلب"), "احسب نقطة إعادة الطلب من الاستهلاك اليومي والمهلة ومخزون الأمان.", listOf(StudyLabField("demand", "الطلب اليومي بالوحدات", "مثال: 25", "25", true), StudyLabField("lead", "مهلة التوريد بالأيام", "مثال: 8", "8", true), StudyLabField("safety", "مخزون الأمان بالوحدات", "مثال: 40", "40", true)), "reorder"),
    )

    private val byId = definitions.associateBy { it.id }
    fun get(id: String): StudyLabDefinition? = byId[id]
    fun contains(id: String): Boolean = id in byId

    fun calculate(labId: String, values: Map<String, String>): StudyLabOutcome {
        val definition = byId[labId] ?: throw IllegalArgumentException("لم يتم العثور على المختبر المطلوب.")
        fun number(key: String): Double {
            val raw = values[key]?.trim().orEmpty().replace(',', '.')
            val value = raw.toDoubleOrNull()
            require(value != null && value.isFinite()) { "أدخل قيمة رقمية صحيحة في حقل «${definition.fields.firstOrNull { it.key == key }?.label ?: key}»." }
            return value
        }
        fun positive(key: String): Double = number(key).also { require(it > 0.0) { "يجب أن تكون القيمة أكبر من صفر." } }
        fun fmt(value: Double, digits: Int = 2): String = String.format(Locale.US, "%.${digits}f", value)
        fun listNumbers(key: String): List<Double> {
            val raw = values[key].orEmpty().trim()
            val parts = raw.split(Regex("[;،,\\s]+")).filter { it.isNotBlank() }
            require(parts.isNotEmpty()) { "أدخل قيمة واحدة على الأقل، وافصل القيم بفواصل." }
            val parsed = parts.map { it.toDoubleOrNull() }
            require(parsed.all { it != null && it.isFinite() }) { "توجد قيمة غير رقمية في مجموعة البيانات." }
            return parsed.filterNotNull()
        }
        fun worksheet(title: String, entries: List<Pair<String, String>>) =
            StudyLabOutcome(title, entries.map { "${it.first}: ${it.second.ifBlank { "—" }}" })

        return when (definition.calculator) {
            "quadratic" -> {
                val a = number("a"); val b = number("b"); val c = number("c")
                require(a != 0.0) { "المعامل a يجب ألا يساوي صفراً." }
                val d = b * b - 4.0 * a * c
                val details = mutableListOf("المميز Δ = ${fmt(d)}")
                when {
                    d > 0 -> {
                        val r1 = (-b + sqrt(d)) / (2.0 * a)
                        val r2 = (-b - sqrt(d)) / (2.0 * a)
                        details += "الجذر الأول x₁ = ${fmt(r1)}"
                        details += "الجذر الثاني x₂ = ${fmt(r2)}"
                    }
                    d == 0.0 -> details += "جذر حقيقي مكرر x = ${fmt(-b / (2.0 * a))}"
                    else -> details += "لا توجد جذور حقيقية؛ الجزء الحقيقي = ${fmt(-b / (2.0 * a))}"
                }
                StudyLabOutcome("نتيجة حل المعادلة التربيعية", details)
            }
            "statistics", "likert" -> {
                val data = listNumbers(if (definition.calculator == "statistics") "values" else "responses")
                if (definition.calculator == "likert") require(data.all { it in 1.0..5.0 }) { "درجات هذا التمرين يجب أن تكون بين 1 و5." }
                val sorted = data.sorted()
                val mean = data.average()
                val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2] else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
                val counts = data.groupingBy { it }.eachCount()
                val maxCount = counts.values.maxOrNull() ?: 0
                val modes = if (maxCount <= 1) emptyList() else counts.filterValues { it == maxCount }.keys.sorted()
                val variance = data.sumOf { (it - mean) * (it - mean) } / data.size
                StudyLabOutcome("ملخص البيانات", listOf("عدد القيم = ${data.size}", "المتوسط الحسابي = ${fmt(mean)}", "الوسيط = ${fmt(median)}", "المنوال = ${if (modes.isEmpty()) "لا يوجد منوال متكرر" else modes.joinToString(", ") { fmt(it) }}", "المدى = ${fmt(sorted.last() - sorted.first())}", "الانحراف المعياري للمجتمع = ${fmt(sqrt(variance))}"), if (definition.calculator == "likert") "المتوسط وصف إجمالي ولا يكشف وحده عن جودة المقياس أو السببية." else "")
            }
            "dna" -> {
                val sequence = values["sequence"].orEmpty().uppercase().filterNot { it.isWhitespace() }
                require(sequence.isNotBlank() && sequence.all { it in "ATCG" }) { "استخدم أحرف DNA فقط: A وT وC وG." }
                val complement = sequence.map { when (it) { 'A' -> 'T'; 'T' -> 'A'; 'C' -> 'G'; else -> 'C' } }.joinToString("")
                StudyLabOutcome("الشريط المكمل لتسلسل DNA", listOf("الشريط المدخل: $sequence", "الشريط المكمل: $complement", "عدد القواعد: ${sequence.length}", "نسبة GC: ${fmt(sequence.count { it == 'G' || it == 'C' } * 100.0 / sequence.length, 1)}%"))
            }
            "bmi" -> {
                val weight = positive("weight"); val height = positive("height")
                val bmi = weight / (height * height)
                val label = when { bmi < 18.5 -> "أقل من النطاق المرجعي للبالغين"; bmi < 25 -> "ضمن النطاق المرجعي للبالغين"; bmi < 30 -> "أعلى من النطاق المرجعي للبالغين"; else -> "ضمن فئة السمنة حسب تصنيف البالغين" }
                StudyLabOutcome("حساب مؤشر كتلة الجسم", listOf("BMI = ${fmt(bmi)} kg/m²", "التصنيف المرجعي للبالغين: $label"), "هذا المؤشر أداة فرز عامة ولا يشخّص حالة صحية، ولا يفسر بنية الجسم أو العمر أو الحمل أو الحالات الطبية.")
            }
            "dentistry" -> {
                val code = values["tooth"].orEmpty().trim().toIntOrNull()
                require(code != null && code in 11..48 && code / 10 in 1..4 && code % 10 in 1..8) { "أدخل رمز سن دائم صحيحاً مثل 11 أو 24 أو 36 أو 48." }
                val quadrant = when (code / 10) { 1 -> "الفك العلوي الأيمن"; 2 -> "الفك العلوي الأيسر"; 3 -> "الفك السفلي الأيسر"; else -> "الفك السفلي الأيمن" }
                val tooth = when (code % 10) { 1 -> "قاطع مركزي"; 2 -> "قاطع جانبي"; 3 -> "ناب"; 4 -> "ضاحك أول"; 5 -> "ضاحك ثانٍ"; 6 -> "ضرس أول"; 7 -> "ضرس ثانٍ"; else -> "ضرس ثالث" }
                StudyLabOutcome("قراءة ترميز FDI", listOf("الربع: $quadrant", "الموضع: ${code % 10}", "نوع السن: $tooth", "الترميز: $code"))
            }
            "temperature" -> {
                val c = number("temperature")
                StudyLabOutcome("تحويل درجة الحرارة", listOf("${fmt(c)} °C = ${fmt(c * 9.0 / 5.0 + 32.0)} °F", "المعادلة: °F = (°C × 9/5) + 32"))
            }
            "dilution" -> {
                val c1 = positive("c1"); val v1 = positive("v1"); val c2 = positive("c2")
                require(c2 <= c1) { "في تمرين التخفيف يجب ألا يتجاوز التركيز النهائي التركيز الابتدائي." }
                StudyLabOutcome("معادلة التخفيف", listOf("C₁ × V₁ = C₂ × V₂", "الحجم النهائي النظري V₂ = ${fmt(c1 * v1 / c2)} بوحدة الحجم المدخلة", "حجم المذيب المضاف نظرياً = ${fmt(c1 * v1 / c2 - v1)}"), "هذا مثال رياضي للتعلم فقط. لا تستخدمه لتحضير دواء أو محلول سريري.")
            }
            "map-scale" -> {
                val cm = positive("mapCm"); val scale = positive("scale")
                val km = cm * scale / 100000.0
                StudyLabOutcome("المسافة وفق مقياس الرسم", listOf("المسافة الحقيقية = ${fmt(km)} كم", "المسافة بالمتر = ${fmt(km * 1000)} م", "الافتراض: المقياس خطي 1:${fmt(scale, 0)}"))
            }
            "astronomy" -> {
                val au = number("au")
                require(au >= 0.0) { "المسافة لا يمكن أن تكون سالبة." }
                StudyLabOutcome("زمن انتقال الضوء", listOf("${fmt(au)} AU ≈ ${fmt(au * 8.316746)} دقيقة ضوئية", "زمن الضوء التقريبي لكل AU ≈ 8.317 دقيقة"))
            }
            "volume" -> {
                val v = positive("length") * positive("width") * positive("height")
                StudyLabOutcome("الحجم الهندسي", listOf("الحجم = ${fmt(v)} م³", "الحجم = ${fmt(v * 1000)} لتر"))
            }
            "torque" -> {
                val torque = number("force") * positive("arm")
                StudyLabOutcome("عزم القوة", listOf("τ = F × r = ${fmt(torque)} N·m", "العزم يفترض أن القوة عمودية على ذراعها."))
            }
            "architecture" -> {
                val cm = positive("drawingCm"); val scale = positive("scale")
                StudyLabOutcome("تحويل مقياس المخطط", listOf("الطول الحقيقي = ${fmt(cm * scale / 100.0)} متر", "المقياس المستخدم 1:${fmt(scale, 0)}"))
            }
            "gears" -> {
                val driver = positive("driver"); val driven = positive("driven"); val rpm = positive("rpm")
                val ratio = driven / driver
                StudyLabOutcome("نسبة نقل الحركة", listOf("نسبة التخفيض = ${fmt(ratio)} : 1", "سرعة الخرج النظرية = ${fmt(rpm / ratio)} RPM", "يفترض عدم وجود انزلاق أو فقد ميكانيكي."))
            }
            "isa" -> {
                val altitude = number("altitude")
                require(altitude in 0.0..11000.0) { "هذا النموذج مبسط للارتفاع بين 0 و11000 متر." }
                StudyLabOutcome("درجة حرارة الجو القياسي ISA", listOf("T = 15 - 0.0065 × h", "درجة الحرارة عند ${fmt(altitude, 0)} م ≈ ${fmt(15.0 - 0.0065 * altitude)} °C"), "تقريب تعليمي للغلاف القياسي، وليس رصداً جوياً أو بيانات تشغيل طيران.")
            }
            "subnet" -> {
                val octets = values["ip"].orEmpty().trim().split(".").mapNotNull { it.toIntOrNull() }
                val prefix = values["prefix"]?.trim()?.toIntOrNull()
                require(octets.size == 4 && octets.all { it in 0..255 }) { "أدخل عنوان IPv4 صحيحاً بأربعة مقاطع." }
                require(prefix != null && prefix in 0..32) { "بادئة CIDR يجب أن تكون بين 0 و32." }
                val address = octets.fold(0L) { acc, octet -> (acc shl 8) or octet.toLong() }
                val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
                val network = address and mask
                val broadcast = network or (mask xor 0xFFFFFFFFL)
                fun ipString(value: Long) = (3 downTo 0).joinToString(".") { shift -> ((value shr (shift * 8)) and 255L).toString() }
                val hosts = when { prefix == 32 -> 1L; prefix == 31 -> 2L; else -> (1L shl (32 - prefix)) - 2L }
                StudyLabOutcome("تحليل شبكة IPv4", listOf("عنوان الشبكة: ${ipString(network)}", "قناع الشبكة: ${ipString(mask)}", "عنوان البث: ${ipString(broadcast)}", "عدد العناوين القابلة للاستخدام تقليدياً: $hosts", "البادئة: /$prefix"))
            }
            "transfer" -> {
                val size = positive("size"); val speed = positive("speed")
                val seconds = size * 8_000.0 / speed
                StudyLabOutcome("تقدير زمن نقل البيانات", listOf("الزمن النظري ≈ ${fmt(seconds / 60.0)} دقيقة", "الزمن بالثواني ≈ ${fmt(seconds)}", "لا يشمل هذا التقدير البروتوكولات أو التذبذب أو ازدحام الشبكة."))
            }
            "language" -> worksheet("بطاقة مفردة", listOf("الكلمة" to values["term"].orEmpty(), "المعنى" to values["translation"].orEmpty(), "مثال سياقي" to values["example"].orEmpty(), "سؤال استرجاع" to "ما معنى الكلمة؟ استخدمها في جملة جديدة."))
            "citation" -> {
                val author = values["author"].orEmpty().trim()
                val year = values["year"].orEmpty().trim()
                val title = values["title"].orEmpty().trim()
                val publisher = values["publisher"].orEmpty().trim()
                require(author.isNotBlank() && year.isNotBlank() && title.isNotBlank()) { "أدخل المؤلف والسنة والعنوان على الأقل." }
                val formattedAuthor = if (author.endsWith(".")) author else "$author."
                StudyLabOutcome("مسودة مرجع بأسلوب APA", listOf("$formattedAuthor ($year). $title. ${publisher.takeIf { it.isNotBlank() } ?: "[اسم الناشر أو المجلة]"}", "أضف DOI أو الرابط عند انطباقه، وتحقق من نوع المصدر ودليل مؤسستك."), "هذه مسودة تحتاج مطابقة مع نوع المصدر وقواعد APA 7.")
            }
            "sample" -> {
                val margin = positive("margin")
                require(margin < 100.0) { "هامش الخطأ يجب أن يكون أقل من 100%." }
                val e = margin / 100.0
                val n = (1.96 * 1.96 * 0.25) / (e * e)
                StudyLabOutcome("تقدير أولي لحجم العينة", listOf("n ≈ ${fmt(n, 0)} مشاركاً", "الافتراضات: مستوى ثقة 95%، p=0.5، عينة عشوائية، مجتمع كبير."), "التقدير لا يشمل تصحيح المجتمع المحدود أو عدم الاستجابة أو تصميم العينة المعقد. راجع مختصاً إحصائياً.")
            }
            "history" -> worksheet("بطاقة تحليل مصدر تاريخي", listOf("عنوان المصدر" to values["source"].orEmpty(), "المؤلف/الجهة" to values["author"].orEmpty(), "التاريخ والسياق" to values["date"].orEmpty(), "الدليل والقيود" to values["evidence"].orEmpty(), "أسئلة المراجعة" to "هل المصدر أصلي؟ من جمهوره؟ ما غرضه؟ وما الأدلة المستقلة التي تؤيده؟"))
            "law" -> worksheet("ورقة تحليل قانوني IRAC", listOf("المسألة (Issue)" to values["issue"].orEmpty(), "القاعدة (Rule)" to values["rule"].orEmpty(), "التطبيق (Application)" to values["facts"].orEmpty(), "النتيجة (Conclusion)" to values["conclusion"].orEmpty()))
            "worksheet" -> worksheet("ورقة مراجعة السيناريو", listOf("السيناريو" to values["scenario"].orEmpty(), "الملاحظات" to values["observations"].orEmpty(), "مراجعة المدرب" to "سجّل نقاط القوة والفجوات والأسئلة التي تحتاج إلى تحقق."))
            "vat" -> {
                val amount = number("amount"); val rate = number("rate")
                require(amount >= 0 && rate >= 0) { "لا يمكن أن يكون المبلغ أو النسبة سالباً." }
                val tax = amount * rate / 100.0
                StudyLabOutcome("حساب الضريبة الافتراضية", listOf("قيمة الضريبة = ${fmt(tax)}", "الإجمالي = ${fmt(amount + tax)}", "النسبة المدخلة = ${fmt(rate)}%"))
            }
            "compound" -> {
                val principal = positive("principal"); val rate = number("rate"); val years = positive("years")
                require(rate >= 0 && years <= 100) { "أدخل نسبة غير سالبة ومدة لا تتجاوز 100 سنة." }
                val future = principal * Math.pow(1.0 + rate / 100.0, years)
                StudyLabOutcome("الفائدة المركبة السنوية", listOf("القيمة المستقبلية النظرية = ${fmt(future)}", "الزيادة الحسابية = ${fmt(future - principal)}", "يفترض ثبات النسبة وإعادة الاستثمار سنوياً وعدم وجود رسوم أو ضرائب."))
            }
            "plants" -> {
                val area = positive("area"); val row = positive("row") / 100.0; val plant = positive("plant") / 100.0
                StudyLabOutcome("كثافة مواقع الزراعة", listOf("عدد المواقع النظري ≈ ${fmt(area / (row * plant), 0)} نباتاً", "المسافة بين الصفوف = ${fmt(row)} م؛ وبين النباتات = ${fmt(plant)} م"))
            }
            "water" -> {
                val daily = positive("daily"); val days = positive("days")
                val total = daily * days
                StudyLabOutcome("استهلاك المياه للفترة", listOf("الإجمالي = ${fmt(total)} لتر", "الإجمالي = ${fmt(total / 1000.0)} م³"))
            }
            "golden" -> {
                val length = positive("length")
                StudyLabOutcome("النسبة الذهبية التقريبية", listOf("الجزء الأكبر ≈ ${fmt(length / 1.618)}", "الجزء الأصغر ≈ ${fmt(length - length / 1.618)}", "النسبة المستخدمة φ ≈ 1.618"))
            }
            "music" -> {
                val frequency = positive("frequency")
                val midi = (69.0 + 12.0 * (ln(frequency / 440.0) / ln(2.0))).toInt()
                val names = listOf("دو", "دو دييز", "ري", "ري دييز", "مي", "فا", "فا دييز", "صول", "صول دييز", "لا", "لا دييز", "سي")
                val note = names[((midi % 12) + 12) % 12]
                val octave = Math.floorDiv(midi, 12) - 1
                val exact = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
                StudyLabOutcome("تحليل التردد الموسيقي", listOf("أقرب نغمة: $note$octave", "رقم MIDI: $midi", "تردد النغمة الأقرب: ${fmt(exact)} Hz", "الفرق عن النغمة: ${fmt(frequency - exact)} Hz"))
            }
            "reorder" -> {
                val demand = positive("demand"); val lead = positive("lead"); val safety = number("safety")
                require(safety >= 0) { "مخزون الأمان لا يمكن أن يكون سالباً." }
                StudyLabOutcome("نقطة إعادة الطلب", listOf("ROP = الطلب اليومي × مهلة التوريد + مخزون الأمان", "ROP = ${fmt(demand * lead + safety, 0)} وحدة"))
            }
            else -> throw IllegalStateException("لا توجد أداة حساب مهيأة لهذا المختبر.")
        }
    }
}
