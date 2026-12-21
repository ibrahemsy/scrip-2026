package com.example.simulation

import com.example.model.QuizQuestion
import com.example.model.ScientificReference
import com.example.model.SimulationAccuracyTag

data class RepairStep(
    val number: Int,
    val titleAr: String,
    val instructionAr: String,
    val safetyNoteAr: String = "",
    val toolNeededAr: String = "",
    val explodedHint: Float = 0f,
)

data class RepairModule(
    val id: String,
    val deviceTitleAr: String,
    val faultSymptomAr: String,
    val model3DId: String,
    val safetyBannerAr: String,
    val tools: List<String>,
    val steps: List<RepairStep>,
    val quiz: List<QuizQuestion>,
    val references: List<ScientificReference>,
)

/**
 * Structured 10-step technical repair training workflows & mandatory safety notices.
 */
object MedicalRepairKnowledge {

    val repairModules: List<RepairModule> = listOf(
        RepairModule(
            id = "phone_battery",
            deviceTitleAr = "صيانة الهاتف: تشخيص واستبدال البطارية",
            faultSymptomAr = "نفاد سريع، انتفاخ خفيف، أو عدم إقلاع الجهاز إلا على الشاحن.",
            model3DId = "phone",
            safetyBannerAr = "تحذير سلامة حرج: أطفئ الهاتف تماماً قبل البدء. لا تثقب أو تثنِ بطارية الليثيوم مطلقاً لأنها قد تشتعل أو تتفاعل بعنف. استخدم أدوات بلاستيكية غير موصلة وسوار ESD.",
            tools = listOf(
                "مفك دقيق (Pentalobe / Phillips)",
                "أدوات فتح بلاستيكية (Spudger)",
                "ملقط مضاد للكهرباء الساكنة",
                "مقياس متعدد (Multimeter)",
                "سوار تأريض ESD",
            ),
            steps = listOf(
                RepairStep(1, "عرض الجهاز كاملاً", "افحص الهيكل والشاشة خارجياً للتأكد من عدم وجود تشققات أو انتفاخ بالغطاء.", toolNeededAr = "فحص بصري", explodedHint = 0f),
                RepairStep(2, "التعرف على المكونات", "حدّد موقع الشاشة، اللوحة الأم PCB، البطارية، ومنفذ الشحن والكاميرا.", toolNeededAr = "مخطط توضيحي", explodedHint = 0.25f),
                RepairStep(3, "تجهيز الأدوات", "رتّب المفكات والأدوات البلاستيكية وعلبة البراغي المغناطيسية، واربط سوار ESD.", toolNeededAr = "سوار ESD + علبة براغي", explodedHint = 0.1f),
                RepairStep(4, "التفكيك الافتراضي للغطاء", "قم بإزالة المسامير السفلية وتسخين الحواف بدرجة آمنة لفصل الغطاء/الشاشة تدريجياً.", safetyNoteAr = "تجنب الضغط الزائد على كابلات Flex.", toolNeededAr = "Spudger بلاستيكي", explodedHint = 0.55f),
                RepairStep(5, "فصل موصل البطارية وتحديد العطل", "افصل كابل البطارية أولاً قبل لمس أي مكون آخر، ثم افحص جهد البطارية والانتفاخ.", safetyNoteAr = "خطوة إجبارية لمنع قصر الدائرة!", toolNeededAr = "Spudger بلاستيكي", explodedHint = 0.78f),
                RepairStep(6, "شرح طريقة الفحص", "اضبط الملتيميتر على DC Volts؛ البطارية السليمة عادةً تقرأ بين 3.7V و4.35V حسب الشحن.", toolNeededAr = "Multimeter DC", explodedHint = 0.85f),
                RepairStep(7, "استبدال البطارية التالفة", "ارفع البطارية القديمة بلطف دون ثني، نظّف السطح وثبّت البطارية المعتمدة بلاصق مخصص.", safetyNoteAr = "تخلّص من البطارية القديمة في نقطة إعادة تدوير آمنة.", toolNeededAr = "لاصق بطارية + ملقط", explodedHint = 1.0f),
                RepairStep(8, "إعادة التجميع", "أعد توصيل كابلات الشاشة والكاميرا أولاً، ثم أوصل البطارية أخيراً وأغلق الغطاء بإحكام.", toolNeededAr = "مفك دقيق", explodedHint = 0.2f),
                RepairStep(9, "اختبار التشغيل والشحن", "شغّل الهاتف وتحقق من استجابة اللمس ونسبة البطارية وتيار الشحن الطبيعي.", toolNeededAr = "شاحن أصلي + USB Tester", explodedHint = 0f),
                RepairStep(10, "اختبار معرفي للمتعلم", "تحقق من استيعابك لإجراءات الأمان والفحص عبر الأسئلة التفاعلية في الأسفل.", toolNeededAr = "تقييم ذاتي", explodedHint = 0f),
            ),
            quiz = listOf(
                QuizQuestion(
                    question = "ما أول خطوة كهربائية إجبارية بعد فتح الهاتف وقبل لمس اللوحة الأم؟",
                    options = listOf("نزع الكاميرا الخلفية", "فصل موصل البطارية", "توصيل الشاحن", "إزالة المعالج"),
                    correctIndex = 1,
                    explanation = "فصل البطارية أولاً يمنع حدوث قصر كهربائي (Short Circuit) وحرق مكونات اللوحة الأم.",
                ),
                QuizQuestion(
                    question = "لماذا يُمنع استخدام أدوات معدنية حادة عند رفع بطارية الليثيوم؟",
                    options = listOf("لأنها ثقيلة", "لخطر ثقب البطارية واشتعالها", "لإبطاء العمل", "لا يوجد فرق"),
                    correctIndex = 1,
                    explanation = "ثقب غلاف بطارية الليثيوم قد يؤدي إلى تفاعل حراري عنيف وحريق.",
                ),
            ),
            references = listOf(
                ScientificReference(
                    title = "IPC/ESD Standard Handling Guidelines",
                    authorOrSource = "مرجع تدريبي تعليمي للصيانة الإلكترونية",
                    accuracyTag = SimulationAccuracyTag.ILLUSTRATIVE,
                    licenseNote = "دليل تدريبي عام — اتبع دليل الشركة المصنّعة للجهاز المحدد.",
                )
            ),
        ),
        RepairModule(
            id = "laptop_power",
            deviceTitleAr = "صيانة الحاسوب المحمول: تشخيص عدم التشغيل",
            faultSymptomAr = "الضغط على زر الطاقة لا يعطي إشارة، أو المروحة تدور ثم تتوقف.",
            model3DId = "motor",
            safetyBannerAr = "تحذير: افصل محول الكهرباء الخارجي والبطارية الداخلية قبل فتح اللابتوب أو تنظيف المروحة.",
            tools = listOf("مفك دقيق Phillips", "فرشاة ESD ناعمة", "معجون حراري", "ملتيميتر رقمي"),
            steps = listOf(
                RepairStep(1, "الفحص الخارجي", "تأكد من سلامة كابل الشاحن ومنفذ الطاقة LED.", toolNeededAr = "فحص بصري", explodedHint = 0f),
                RepairStep(2, "تحديد الأجزاء الرئيسية", "البطارية، الرام RAM، وحدة التخزين SSD، المشتت الحراري والمروحة.", toolNeededAr = "مخطط اللوحة", explodedHint = 0.25f),
                RepairStep(3, "تجهيز الأدوات", "سوار ESD ومفك دقيق ومناديل كحول إيزوبروبيل.", toolNeededAr = "كحول 99% + ESD", explodedHint = 0.1f),
                RepairStep(4, "فتح الغطاء السفلي", "أزل المسامير بالتساوي وافصل الغطاء البلاستيكي دون كسر المشابك.", toolNeededAr = "Spudger", explodedHint = 0.55f),
                RepairStep(5, "فحص الطاقة والبطارية", "قِس خرج الشاحن على أطراف الدخل (عادةً 19V–20V) وتأكد من عدم وجود قصر.", toolNeededAr = "Multimeter DC", explodedHint = 0.7f),
                RepairStep(6, "تنظيف الحرارة والمروحة", "فك نظام التبريد ونظّف الغبار وأعد وضع معجون حراري جديد على المعالج.", toolNeededAr = "معجون حراري", explodedHint = 0.9f),
                RepairStep(7, "اختبار الرام RAM", "أعد تركيب شرائح الرام وتأكد من نظافة الملامسات.", toolNeededAr = "ممحاة نظيفة / ESD", explodedHint = 0.6f),
                RepairStep(8, "إعادة التجميع", "أعد وصل البطارية والمروحة وأحكم الغطاء السفلي.", toolNeededAr = "مفك", explodedHint = 0.2f),
                RepairStep(9, "اختبار الإقلاع BIOS", "شغّل الجهاز وتأكد من ظهور الشاشة ودرجة حرارة مستقرة.", toolNeededAr = "شاشة BIOS", explodedHint = 0f),
                RepairStep(10, "تقييم المتدرب", "أجب عن سؤال التحقق لضمان استيعاب خطوات التشخيص.", toolNeededAr = "اختبار", explodedHint = 0f),
            ),
            quiz = listOf(
                QuizQuestion(
                    question = "عند قياس دخل محول اللابتوب القياسي بالملتيميتر، ماذا تتوقع عادةً؟",
                    options = listOf("1.5V", "3.3V", "19V إلى 20V تقريباً", "110V مباشرة"),
                    correctIndex = 2,
                    explanation = "معظم محولات الحواسيب المحمولة تخرج جهداً مستمراً بين 19V و20V (تحقق من ملصق الشاحن).",
                ),
            ),
            references = listOf(
                ScientificReference(
                    title = "Laptop Thermal & Power Diagnostics Basics",
                    authorOrSource = "دليل Academiyat للتدريب التقني",
                    accuracyTag = SimulationAccuracyTag.ILLUSTRATIVE,
                )
            ),
        ),
    )

    val medicalHeartReferences: List<ScientificReference> = listOf(
        ScientificReference(
            title = "Human Heart Anatomy — Chambers, Valves & Blood Flow",
            authorOrSource = "موسوعة التشريح التعليمي القياسي (مبسّط للعرض ثلاثي الأبعاد)",
            accuracyTag = SimulationAccuracyTag.ILLUSTRATIVE,
            licenseNote = "هذا النموذج التعليمي لا يمثل تشخيصاً طبياً أو بديلاً عن المراجع السريرية المعتمدة.",
        )
    )
}
