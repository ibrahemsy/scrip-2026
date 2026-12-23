package com.example.study

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Dedicated mathematics, physics and chemistry practice stations.
 * These are deterministic educational calculators, not accredited lab equipment.
 */
object CoreScienceLabCatalog {
    private fun field(key: String, label: String, hint: String, value: String = "", multiline: Boolean = false) =
        StudyLabField(key, label, hint, value, numeric = false, multiline = multiline)

    private fun numberField(key: String, label: String, hint: String, value: String = "") =
        StudyLabField(key, label, hint, value, numeric = true)

    private fun lab(
        id: String,
        title: String,
        summary: String,
        topics: List<String>,
        exercise: String,
        fields: List<StudyLabField>,
        calculator: String,
        caution: String = "",
    ) = StudyLabDefinition(id, title, summary, topics, exercise, fields, calculator, caution)

    val definitions: List<StudyLabDefinition> = listOf(
        // MATHEMATICS — core school, university and applied mathematics.
        lab("math-algebra", "مختبر الجبر", "المتغيرات والمعادلات الخطية والتعابير الجبرية.", listOf("تبسيط التعابير", "حل المعادلات الخطية", "التحقق بالتعويض", "تمييز المعامل والثابت"), "حل المعادلة ax + b = 0 وتحقق من الحل.", listOf(numberField("a", "المعامل a", "مثال: 3", "3"), numberField("b", "الثابت b", "مثال: -12", "-12")), "math-linear"),
        lab("math-systems", "مختبر أنظمة المعادلات", "حل نظام معادلتين خطيتين بمجهولين باستخدام المحددات.", listOf("طريقة الحذف", "طريقة التعويض", "قاعدة كرامر", "تمييز النظام المحدد وغير المحدد"), "أدخل معاملات نظام المعادلتين a₁x+b₁y=c₁ و a₂x+b₂y=c₂.", listOf(numberField("a1", "a₁", "معامل x في المعادلة الأولى", "2"), numberField("b1", "b₁", "معامل y في الأولى", "1"), numberField("c1", "c₁", "الطرف الأيمن للأولى", "5"), numberField("a2", "a₂", "معامل x في الثانية", "1"), numberField("b2", "b₂", "معامل y في الثانية", "-1"), numberField("c2", "c₂", "الطرف الأيمن للثانية", "1")), "math-system"),
        lab("math-inequalities", "مختبر المتباينات", "المتباينات الخطية واتجاه الحل وتمثيل الفترة.", listOf("المتباينات الخطية", "قلب الإشارة عند الضرب بسالب", "الفترات العددية", "اختبار نقاط الحل"), "حل المتباينة ax + b > 0. أدخل المعامل والثابت.", listOf(numberField("a", "المعامل a", "لا يساوي صفراً", "2"), numberField("b", "الثابت b", "مثال: -6", "-6")), "math-inequality"),
        lab("math-functions", "مختبر الدوال والتمثيل", "تقييم الدالة الخطية والميل والجزء المقطوع.", listOf("الدالة y=mx+b", "الميل", "المقطع الصادي", "جدول قيم"), "احسب y عندما x قيمة محددة في الدالة y=mx+b.", listOf(numberField("m", "الميل m", "مثال: 2", "2"), numberField("b", "المقطع b", "مثال: 1", "1"), numberField("x", "قيمة x", "مثال: 4", "4")), "math-function"),
        lab("math-polynomials", "مختبر كثيرات الحدود", "تقييم كثيرات الحدود وتحليل حدودها والجذور التربيعية.", listOf("التعويض في كثيرة الحدود", "معاملات الحدود", "المميز", "عدد الجذور الحقيقية"), "احسب قيمة ax²+bx+c عند x، واعرض المميز.", listOf(numberField("a", "المعامل a", "مثال: 1", "1"), numberField("b", "المعامل b", "مثال: -3", "-3"), numberField("c", "الثابت c", "مثال: 2", "2"), numberField("x", "قيمة x", "مثال: 4", "4")), "math-polynomial"),
        lab("math-exponents", "مختبر الأسس والجذور", "قوانين الأسس والجذور والقوى ذات الأس الصحيح.", listOf("ضرب وقسمة القوى", "القوة الصفرية", "الأس السالب", "الجذر التربيعي"), "احسب b مرفوعاً للأس n مع التحقق من المجال العددي.", listOf(numberField("base", "الأساس", "مثال: 2", "2"), numberField("exponent", "الأس", "مثال: 8", "8")), "math-power"),
        lab("math-logarithms", "مختبر اللوغاريتمات", "اللوغاريتم العشري والطبيعي وتغيير الأساس.", listOf("log₁₀", "ln", "تغيير الأساس", "التحقق من المجال"), "احسب log للأساس b للعدد x.", listOf(numberField("value", "العدد x", "يجب أن يكون أكبر من صفر", "100"), numberField("base", "الأساس b", "موجب ولا يساوي 1", "10")), "math-log"),
        lab("math-sequences", "مختبر المتتاليات والمتسلسلات", "المتتالية الحسابية والحد النوني ومجموع الحدود.", listOf("الحد الأول", "الفرق المشترك", "الحد النوني", "مجموع أول n حدود"), "احسب الحد النوني ومجموع المتتالية الحسابية.", listOf(numberField("first", "الحد الأول a₁", "مثال: 3", "3"), numberField("difference", "الفرق d", "مثال: 2", "2"), numberField("n", "عدد الحدود n", "عدد صحيح موجب", "10")), "math-sequence"),
        lab("math-trigonometry", "مختبر المثلثات", "النسب المثلثية للمثلث القائم والدرجات والراديان.", listOf("جيب الزاوية", "جيب التمام", "الظل", "حساب الأضلاع"), "أدخل زاوية والوتر لحساب الضلع المقابل والمجاور.", listOf(numberField("angle", "الزاوية بالدرجات", "بين 0 و90", "30"), numberField("hypotenuse", "طول الوتر", "مثال: 10", "10")), "math-trig"),
        lab("math-geometry", "مختبر الهندسة والقياس", "مساحات الأشكال ومحيط الدائرة وحجم الأسطوانة.", listOf("مساحة الدائرة", "محيط الدائرة", "مساحة المثلث", "حجم الأسطوانة"), "أدخل نصف قطر وارتفاعاً وقاعدة المثلث لحساب كميات هندسية.", listOf(numberField("radius", "نصف القطر r", "مثال: 3", "3"), numberField("base", "قاعدة المثلث", "مثال: 8", "8"), numberField("height", "الارتفاع", "مثال: 5", "5")), "math-geometry"),
        lab("math-analytic-geometry", "مختبر الهندسة التحليلية", "الميل والمسافة ومنتصف القطعة بين نقطتين.", listOf("الميل", "المسافة الإقليدية", "منتصف القطعة", "خط مستقيم"), "أدخل إحداثيات نقطتين لتحليل القطعة المستقيمة.", listOf(numberField("x1", "x₁", "الإحداثي السيني للنقطة الأولى", "1"), numberField("y1", "y₁", "الإحداثي الصادي للأولى", "2"), numberField("x2", "x₂", "الإحداثي السيني للثانية", "4"), numberField("y2", "y₂", "الإحداثي الصادي للثانية", "6")), "math-coordinate"),
        lab("math-vectors", "مختبر المتجهات", "المقدار والضرب القياسي والزاوية بين متجهين في المستوى.", listOf("مركبات المتجه", "المقدار", "الضرب القياسي", "الزاوية"), "أدخل مركبات المتجهين A وB.", listOf(numberField("ax", "Aₓ", "مركبة x للمتجه A", "3"), numberField("ay", "Aᵧ", "مركبة y للمتجه A", "4"), numberField("bx", "Bₓ", "مركبة x للمتجه B", "1"), numberField("by", "Bᵧ", "مركبة y للمتجه B", "2")), "math-vectors"),
        lab("math-matrices", "مختبر المصفوفات", "محدد المصفوفة 2×2 والمعكوس عند وجوده.", listOf("محدد المصفوفة", "المصفوفة المنفردة", "المعكوس", "حل الأنظمة الخطية"), "أدخل عناصر مصفوفة 2×2.", listOf(numberField("a", "a", "الصف الأول، العمود الأول", "2"), numberField("b", "b", "الصف الأول، العمود الثاني", "1"), numberField("c", "c", "الصف الثاني، العمود الأول", "1"), numberField("d", "d", "الصف الثاني، العمود الثاني", "3")), "math-matrix"),
        lab("math-derivatives", "مختبر التفاضل والمشتقات", "قاعدة القوة واشتقاق كثيرات الحدود وتقييم المشتقة عند نقطة.", listOf("قاعدة القوة", "مشتقة كثيرة الحدود", "ميل المماس", "قيمة المشتقة"), "اشتق f(x)=c·xⁿ ثم احسب f'(x) عند قيمة x.", listOf(numberField("coefficient", "المعامل c", "مثال: 3", "3"), numberField("power", "الأس n", "مثال: 4", "4"), numberField("x", "نقطة التقييم x", "مثال: 2", "2")), "math-derivative"),
        lab("math-integrals", "مختبر التكامل", "التكامل المحدد لكثيرة حدود باستخدام قاعدة القوة.", listOf("مضاد المشتقة", "التكامل المحدد", "حدود التكامل", "المساحة الجبرية"), "احسب تكامل c·xⁿ بين حدين باستخدام قاعدة القوة.", listOf(numberField("coefficient", "المعامل c", "مثال: 2", "2"), numberField("power", "الأس n", "لا يساوي -1 في هذه الأداة", "2"), numberField("lower", "الحد السفلي", "مثال: 0", "0"), numberField("upper", "الحد العلوي", "مثال: 3", "3")), "math-integral"),
        lab("math-probability", "مختبر الاحتمالات", "الاحتمال البسيط والمتمم وتمثيل الأحداث.", listOf("فضاء العينة", "الأحداث", "الاحتمال", "الاحتمال المتمم"), "أدخل عدد النواتج الملائمة وإجمالي النواتج.", listOf(numberField("favorable", "النواتج الملائمة", "عدد بين صفر والإجمالي", "2"), numberField("total", "إجمالي النواتج", "أكبر من صفر", "6")), "math-probability"),
        lab("math-number-theory", "مختبر نظرية الأعداد", "القاسم المشترك الأكبر والمضاعف المشترك الأصغر.", listOf("التحليل إلى عوامل", "القاسم المشترك الأكبر", "المضاعف المشترك الأصغر", "الأعداد الأولية"), "أدخل عددين صحيحين موجبين.", listOf(numberField("a", "العدد الأول", "عدد صحيح موجب", "24"), numberField("b", "العدد الثاني", "عدد صحيح موجب", "36")), "math-gcd"),

        // PHYSICS — core classical, thermal, wave, optical and field topics.
        lab("physics-kinematics", "مختبر الحركة الخطية", "الحركة بتسارع ثابت والإزاحة والسرعة النهائية.", listOf("الموضع والإزاحة", "السرعة المتوسطة", "التسارع الثابت", "معادلات الحركة"), "احسب السرعة النهائية والإزاحة من u وa وt.", listOf(numberField("u", "السرعة الابتدائية m/s", "مثال: 5", "5"), numberField("a", "التسارع m/s²", "مثال: 2", "2"), numberField("t", "الزمن s", "مثال: 4", "4")), "physics-kinematics"),
        lab("physics-newton", "مختبر قوانين نيوتن", "القوة والكتلة والتسارع ومحصلة القوى.", listOf("قانون نيوتن الأول", "القانون الثاني F=ma", "الكتلة والوزن", "اتزان القوى"), "احسب القوة المحصلة من الكتلة والتسارع.", listOf(numberField("mass", "الكتلة kg", "مثال: 10", "10"), numberField("acceleration", "التسارع m/s²", "مثال: 2", "2")), "physics-newton"),
        lab("physics-work-energy", "مختبر الشغل والطاقة", "الشغل وطاقة الحركة وطاقة الوضع الميكانيكية.", listOf("الشغل W=Fd", "طاقة الحركة", "طاقة الوضع", "حفظ الطاقة"), "أدخل القوة والمسافة والكتلة والسرعة والارتفاع.", listOf(numberField("force", "القوة N", "مثال: 20", "20"), numberField("distance", "الإزاحة m", "مثال: 3", "3"), numberField("mass", "الكتلة kg", "مثال: 2", "2"), numberField("speed", "السرعة m/s", "مثال: 4", "4"), numberField("height", "الارتفاع m", "مثال: 5", "5")), "physics-energy"),
        lab("physics-momentum", "مختبر الزخم والتصادم", "الزخم الخطي والدفع وحفظ الزخم في النماذج المثالية.", listOf("الزخم p=mv", "التصادم المرن وغير المرن", "الدفع", "حفظ الزخم"), "احسب الزخم لجسم كتلته m وسرعته v.", listOf(numberField("mass", "الكتلة kg", "مثال: 3", "3"), numberField("velocity", "السرعة m/s", "مثال: 6", "6")), "physics-momentum"),
        lab("physics-impulse", "مختبر الدفع والتغير في الزخم", "الدفع الناتج عن قوة خلال فترة زمنية.", listOf("الدفع J=FΔt", "القوة المتوسطة", "التغير في الزخم", "وحدات نيوتن ثانية"), "احسب الدفع من القوة المتوسطة والزمن.", listOf(numberField("force", "القوة N", "مثال: 50", "50"), numberField("time", "الزمن s", "مثال: 0.2", "0.2")), "physics-impulse"),
        lab("physics-circular", "مختبر الحركة الدائرية", "التسارع المركزي والقوة المركزية والسرعة الزاوية.", listOf("التسارع المركزي", "القوة المركزية", "نصف القطر", "السرعة الزاوية"), "احسب التسارع والقوة المركزية لجسم يتحرك على مسار دائري.", listOf(numberField("mass", "الكتلة kg", "مثال: 2", "2"), numberField("speed", "السرعة m/s", "مثال: 5", "5"), numberField("radius", "نصف القطر m", "مثال: 1.5", "1.5")), "physics-circular"),
        lab("physics-gravitation", "مختبر الجاذبية العامة", "قانون نيوتن للجذب بين كتلتين والمسافة بين مركزيهما.", listOf("قانون الجذب العام", "ثابت الجاذبية", "تأثير المسافة", "الوزن والمجال"), "احسب قوة التجاذب بين كتلتين نقطيتين تقريبياً.", listOf(numberField("m1", "الكتلة الأولى kg", "مثال: 1000", "1000"), numberField("m2", "الكتلة الثانية kg", "مثال: 2000", "2000"), numberField("distance", "المسافة m", "مثال: 2", "2")), "physics-gravity"),
        lab("physics-density", "مختبر الكثافة والطفو", "الكثافة والكتلة والحجم ومقارنة كثافة الجسم بالسائل.", listOf("الكثافة ρ=m/V", "الكتلة والحجم", "الطفو والغوص", "الوحدات"), "احسب الكثافة من الكتلة والحجم.", listOf(numberField("mass", "الكتلة kg", "مثال: 2", "2"), numberField("volume", "الحجم m³", "مثال: 0.001", "0.001")), "physics-density"),
        lab("physics-fluids", "مختبر الموائع والضغط", "ضغط السائل الهيدروستاتيكي وتأثير العمق والكثافة.", listOf("الضغط P=ρgh", "العمق", "كثافة السائل", "الضغط المطلق والقياسي"), "احسب الضغط القياسي الناتج من عمود سائل.", listOf(numberField("density", "الكثافة kg/m³", "مثال: 1000", "1000"), numberField("depth", "العمق m", "مثال: 2", "2"), numberField("gravity", "g m/s²", "مثال: 9.81", "9.81")), "physics-fluid"),
        lab("physics-heat", "مختبر الحرارة والسعة الحرارية", "الحرارة المكتسبة أو المفقودة من تغير درجة الحرارة.", listOf("Q=mcΔT", "السعة الحرارية النوعية", "الاتزان الحراري", "تحويل الوحدات"), "احسب الحرارة من الكتلة والسعة الحرارية وتغير الحرارة.", listOf(numberField("mass", "الكتلة kg", "مثال: 2", "2"), numberField("specificHeat", "السعة J/(kg·K)", "مثال: 4186 للماء", "4186"), numberField("deltaT", "فرق الحرارة K أو °C", "مثال: 10", "10")), "physics-heat"),
        lab("physics-ideal-gas", "مختبر الغاز المثالي", "العلاقة بين الضغط والحجم ودرجة الحرارة وكمية المادة.", listOf("قانون PV=nRT", "درجة الحرارة المطلقة", "الثابت العام للغازات", "تحليل المتغيرات"), "احسب الحجم من الضغط والحرارة وكمية المادة؛ الضغط بالباسكال.", listOf(numberField("pressure", "الضغط Pa", "مثال: 101325", "101325"), numberField("moles", "كمية المادة mol", "مثال: 1", "1"), numberField("temperature", "درجة الحرارة K", "مثال: 273.15", "273.15")), "physics-gas"),
        lab("physics-waves", "مختبر الموجات", "العلاقة بين السرعة والتردد والطول الموجي والدور.", listOf("v=fλ", "التردد", "الطول الموجي", "الدور"), "احسب سرعة الموجة ودورها من التردد والطول الموجي.", listOf(numberField("frequency", "التردد Hz", "مثال: 50", "50"), numberField("wavelength", "الطول الموجي m", "مثال: 2", "2")), "physics-waves"),
        lab("physics-sound", "مختبر الصوت", "سرعة الصوت التقريبية والطول الموجي والدور في الهواء.", listOf("انتشار الصوت", "سرعة الصوت ودرجة الحرارة", "الطول الموجي", "التردد والدور"), "قدّر سرعة الصوت في الهواء عند درجة حرارة محددة.", listOf(numberField("temperature", "درجة الحرارة °C", "مثال: 20", "20"), numberField("frequency", "التردد Hz", "مثال: 440", "440")), "physics-sound"),
        lab("physics-optics", "مختبر البصريات والعدسات", "معادلة العدسة الرقيقة والتكبير والمسافات البؤرية.", listOf("الانعكاس والانكسار", "معادلة العدسة", "الصورة الحقيقية والافتراضية", "التكبير"), "أدخل البعد البؤري وبعد الجسم لحساب بعد الصورة.", listOf(numberField("focal", "البعد البؤري m", "مثال: 0.1", "0.1"), numberField("object", "بعد الجسم m", "يجب ألا يساوي البعد البؤري", "0.3")), "physics-optics"),
        lab("physics-electrostatics", "مختبر الكهرباء الساكنة", "قانون كولوم والقوة بين شحنتين نقطيتين.", listOf("الشحنة الكهربائية", "قانون كولوم", "المسافة بين الشحنتين", "التجاذب والتنافر"), "احسب مقدار القوة الكهربائية بين شحنتين.", listOf(numberField("q1", "الشحنة الأولى C", "مثال: 0.000001", "0.000001"), numberField("q2", "الشحنة الثانية C", "مثال: -0.000002", "-0.000002"), numberField("distance", "المسافة m", "مثال: 0.1", "0.1")), "physics-coulomb"),
        lab("physics-magnetism", "مختبر المغناطيسية", "قوة لورنتز على شحنة متحركة في مجال مغناطيسي منتظم.", listOf("المجال المغناطيسي", "قوة لورنتز", "الشحنة والسرعة", "اتجاه القوة"), "احسب مقدار القوة عندما تكون السرعة عمودية على المجال.", listOf(numberField("charge", "الشحنة C", "مثال: 0.000001", "0.000001"), numberField("velocity", "السرعة m/s", "مثال: 1000", "1000"), numberField("field", "المجال T", "مثال: 0.2", "0.2")), "physics-magnetism"),
        lab("physics-modern", "مختبر الفيزياء الحديثة والكم", "طاقة الفوتون وتكافؤ الكتلة والطاقة والمفاهيم الأساسية.", listOf("طاقة الفوتون E=hf", "تكافؤ الكتلة والطاقة E=mc²", "ثوابت بلانك وسرعة الضوء", "تمييز الوحدات"), "احسب طاقة فوتون من تردده وطاقة السكون من كتلة.", listOf(numberField("frequency", "التردد Hz", "مثال: 5×10¹⁴", "500000000000000"), numberField("mass", "الكتلة kg", "مثال: 0.001", "0.001")), "physics-modern"),
        lab("physics-pendulum", "مختبر البندول البسيط", "دور البندول لزوايا صغيرة وتأثير طول الخيط والجاذبية.", listOf("الدور T=2π√(L/g)", "التردد", "طول الخيط", "تأثير الجاذبية"), "احسب الدور النظري للبندول في تقريب الزاوية الصغيرة.", listOf(numberField("length", "طول الخيط m", "مثال: 1", "1"), numberField("gravity", "g m/s²", "مثال: 9.81", "9.81")), "physics-pendulum"),
        // CHEMISTRY — general, physical, analytical and organic chemistry.
        lab("chem-atomic", "مختبر بنية الذرة", "العدد الذري والعدد الكتلي وعدد البروتونات والنيوترونات والإلكترونات.", listOf("العدد الذري Z", "العدد الكتلي A", "الأيونات", "النظائر"), "أدخل Z وA وشحنة الأيون لحساب الجسيمات.", listOf(numberField("atomic", "العدد الذري Z", "مثال: 11", "11"), numberField("mass", "العدد الكتلي A", "مثال: 23", "23"), numberField("charge", "شحنة الأيون", "ذرة متعادلة = 0", "0")), "chem-atomic"),
        lab("chem-isotopes", "مختبر النظائر والكتلة الذرية", "حساب الكتلة الذرية المتوسطة من كتل النظائر ونسب وفرتها.", listOf("النظائر", "الوفرة النسبية", "المتوسط الوزني", "الكتلة الذرية"), "أدخل كتلتي نظيرين ونسبتي وفرتهما.", listOf(numberField("mass1", "كتلة النظير الأول", "u", "10"), numberField("abundance1", "وفرة الأول %", "مثال: 20", "20"), numberField("mass2", "كتلة النظير الثاني", "u", "11"), numberField("abundance2", "وفرة الثاني %", "مثال: 80", "80")), "chem-isotopes"),
        lab("chem-molar-mass", "مختبر الكتلة المولية", "حساب الكتلة المولية من الصيغة الكيميائية والعناصر والأقواس.", listOf("قراءة الرموز الكيميائية", "الأرقام السفلية", "المجموعات بين قوسين", "g/mol"), "أدخل صيغة بسيطة مثل H2O أو Ca(OH)2 بحروف وأرقام لاتينية.", listOf(field("formula", "الصيغة الكيميائية", "مثال: Ca(OH)2 أو C6H12O6", "H2O")), "chem-molar-mass"),
        lab("chem-stoichiometry", "مختبر الحسابات الستوكيومترية", "تحويل الكتلة إلى مولات واستخدام النسب المولية في المعادلة.", listOf("المول والكتلة", "النسبة المولية", "المتفاعل والناتج", "المردود النظري"), "احسب كتلة الناتج النظري من كتلة متفاعل ومعاملات المعادلة.", listOf(numberField("mass", "كتلة المتفاعل g", "مثال: 10", "10"), numberField("molarMass", "الكتلة المولية للمتفاعل g/mol", "مثال: 18", "18"), numberField("reactantCoeff", "معامل المتفاعل", "عدد صحيح موجب", "2"), numberField("productCoeff", "معامل الناتج", "عدد صحيح موجب", "1"), numberField("productMolarMass", "الكتلة المولية للناتج g/mol", "مثال: 44", "44")), "chem-stoich"),
        lab("chem-limiting", "مختبر المتفاعل المحدِّد", "تحديد المتفاعل المحدد من كميات المواد والنسب الستوكيومترية.", listOf("المولات المتاحة", "المعاملات الموزونة", "المتفاعل المحدد", "الناتج النظري"), "قارن المولات مقسومة على المعامل لكل من المتفاعلين.", listOf(numberField("massA", "كتلة A g", "مثال: 10", "10"), numberField("mmA", "الكتلة المولية A g/mol", "مثال: 20", "20"), numberField("coeffA", "معامل A", "عدد موجب", "1"), numberField("massB", "كتلة B g", "مثال: 20", "20"), numberField("mmB", "الكتلة المولية B g/mol", "مثال: 40", "40"), numberField("coeffB", "معامل B", "عدد موجب", "1")), "chem-limiting"),
        lab("chem-gases", "مختبر قوانين الغازات", "قانون الغاز المثالي وتغير الضغط والحجم والحرارة.", listOf("PV=nRT", "قانون بويل", "قانون شارل", "درجة الحرارة المطلقة"), "احسب حجم الغاز المثالي من n وT وP.", listOf(numberField("pressure", "الضغط Pa", "مثال: 101325", "101325"), numberField("moles", "المولات mol", "مثال: 1", "1"), numberField("temperature", "الحرارة K", "مثال: 273.15", "273.15")), "chem-gas"),
        lab("chem-molarity", "مختبر المحاليل والمولارية", "تركيز المحلول بالمول لكل لتر والتحويل بين كمية المادة والحجم.", listOf("المولارية M", "المولات", "حجم المحلول", "وحدات التركيز"), "احسب المولارية من عدد المولات والحجم باللتر.", listOf(numberField("moles", "كمية المادة mol", "مثال: 0.5", "0.5"), numberField("volume", "الحجم L", "مثال: 1", "1")), "chem-molarity"),
        lab("chem-ph", "مختبر الأحماض والأس الهيدروجيني", "حساب pH لمحلول حمض قوي أحادي البروتون في تقريب تعليمي.", listOf("مقياس pH", "تركيز أيون الهيدروجين", "الحموضة والقاعدية", "اللوغاريتم العشري"), "أدخل تركيز H+ بالمول/لتر لحساب pH.", listOf(numberField("concentration", "تركيز H+ mol/L", "مثال: 0.001", "0.001")), "chem-ph", "يفترض هذا التمرين تفككاً كاملاً وحمضاً قوياً أحادي البروتون؛ المحاليل الحقيقية قد تتطلب نماذج نشاط واتزان."),
        lab("chem-neutralization", "مختبر التعادل والمعايرة", "العلاقة الستوكيومترية في تعادل حمض وقاعدة أحادية التكافؤ.", listOf("نقطة التكافؤ", "المولارية", "الحجم", "المعايرة"), "استخدم MₐVₐ=MᵦVᵦ لمعادلة حمض وقاعدة 1:1.", listOf(numberField("acidM", "مولارية الحمض M", "مثال: 0.1", "0.1"), numberField("acidV", "حجم الحمض mL", "مثال: 25", "25"), numberField("baseM", "مولارية القاعدة M", "مثال: 0.1", "0.1")), "chem-neutralization"),
        lab("chem-yield", "مختبر المردود ونسبة الإنتاج", "المردود الفعلي والنظري ونسبة كفاءة التفاعل.", listOf("المردود النظري", "المردود الفعلي", "النسبة المئوية", "مصادر الفقد"), "احسب نسبة المردود من الكمية الفعلية والنظرية.", listOf(numberField("actual", "المردود الفعلي", "مثال: 8", "8"), numberField("theoretical", "المردود النظري", "مثال: 10", "10")), "chem-yield"),
        lab("chem-thermochemistry", "مختبر الكيمياء الحرارية", "الحرارة الممتصة أو المنطلقة وتغير درجة الحرارة.", listOf("Q=mcΔT", "التفاعل الطارد والماص", "السعة الحرارية", "إشارة الحرارة"), "احسب كمية الحرارة من الكتلة والسعة وتغير الحرارة.", listOf(numberField("mass", "الكتلة g", "مثال: 100", "100"), numberField("specificHeat", "السعة J/(g·°C)", "مثال: 4.18", "4.18"), numberField("deltaT", "تغير الحرارة °C", "مثال: 5", "5")), "chem-heat"),
        lab("chem-equilibrium", "مختبر الاتزان الكيميائي", "حساب ثابت الاتزان لتفاعل عام من التراكيز والأسس.", listOf("قانون فعل الكتلة", "Kc", "التراكيز المولارية", "تأثير المعاملات"), "احسب Kc للتفاعل aA+bB ⇌ cC+dD من التراكيز.", listOf(numberField("a", "معامل A", "مثال: 1", "1"), numberField("b", "معامل B", "مثال: 1", "1"), numberField("c", "معامل C", "مثال: 1", "1"), numberField("d", "معامل D", "مثال: 1", "1"), numberField("A", "تركيز A", "mol/L", "1"), numberField("B", "تركيز B", "mol/L", "1"), numberField("C", "تركيز C", "mol/L", "1"), numberField("D", "تركيز D", "mol/L", "1")), "chem-equilibrium"),
        lab("chem-kinetics", "مختبر حركية التفاعلات", "قانون السرعة العام وتأثير التركيز والرتبة وثابت السرعة.", listOf("سرعة التفاعل", "رتبة التفاعل", "ثابت السرعة", "تأثير التركيز"), "احسب السرعة وفق rate=k[A]^n.", listOf(numberField("k", "ثابت السرعة k", "قيمة موجبة", "0.5"), numberField("concentration", "التركيز [A]", "mol/L", "2"), numberField("order", "رتبة التفاعل n", "عدد صحيح غير سالب", "2")), "chem-kinetics"),
        lab("chem-redox", "مختبر الأكسدة والاختزال", "حساب عدد التأكسد لعنصر من مجموع أعداد تأكسد بقية الذرات.", listOf("عدد التأكسد", "الأيونات", "انتقال الإلكترونات", "موازنة تفاعلات الأكسدة والاختزال"), "احسب عدد تأكسد عنصر مكرر بعد معرفة مجموع بقية الذرات والشحنة الكلية.", listOf(numberField("charge", "الشحنة الكلية للمركب", "مثال: 0", "0"), numberField("knownSum", "مجموع أعداد تأكسد الذرات الأخرى", "مثال: -2", "-2"), numberField("count", "عدد ذرات العنصر المطلوب", "عدد صحيح موجب", "1")), "chem-redox"),
        lab("chem-electrochemistry", "مختبر الكيمياء الكهربائية", "فرق جهد الخلية والتغير في طاقة غيبس من جهود الاختزال.", listOf("المصعد والمهبط", "جهد الخلية", "معادلة نرنست كامتداد", "طاقة غيبس"), "احسب جهد الخلية القياسي من جهدي المهبط والمصعد.", listOf(numberField("cathode", "جهد اختزال المهبط V", "مثال: 0.34", "0.34"), numberField("anode", "جهد اختزال المصعد V", "مثال: -0.76", "-0.76"), numberField("electrons", "عدد الإلكترونات n", "عدد صحيح موجب", "2")), "chem-electro"),
        lab("chem-organic", "مختبر الكيمياء العضوية", "الصيغ العامة للألكانات والكتلة المولية التقريبية.", listOf("سلاسل الكربون", "الألكانات", "الصيغة CnH2n+2", "الكتلة المولية"), "أدخل عدد ذرات الكربون لتكوين الصيغة العامة لألكان مستقيم.", listOf(numberField("carbon", "عدد ذرات الكربون n", "عدد صحيح موجب", "4")), "chem-organic"),
        lab("chem-mass-percent", "مختبر التركيب والنسب المئوية", "حساب النسبة المئوية الكتلية لمذاب في محلول أو خليط.", listOf("كتلة المذاب", "كتلة العينة الكلية", "النسبة المئوية الكتلية", "تركيب الخليط"), "احسب النسبة المئوية الكتلية من كتلة المذاب والكتلة الكلية.", listOf(numberField("solute", "كتلة المذاب g", "مثال: 5", "5"), numberField("total", "كتلة العينة الكلية g", "مثال: 100", "100")), "chem-percent"),
        lab("chem-electron-shells", "مختبر التوزيع الإلكتروني", "توزيع إلكترونات الذرة المتعادلة على الأغلفة بسعات 2n² بصورة مبسطة.", listOf("العدد الذري", "الإلكترونات", "سعات الأغلفة", "مقارنة عناصر الجدول الدوري"), "أدخل العدد الذري لتوزيع الإلكترونات على الأغلفة الرئيسية.", listOf(numberField("atomic", "العدد الذري Z", "من 1 إلى 118", "17")), "chem-shells"),
    )

    private val byId = definitions.associateBy { it.id }
    fun get(id: String): StudyLabDefinition? = byId[id]
    fun contains(id: String): Boolean = id in byId

    private val atomicMass = mapOf(
        "H" to 1.008, "He" to 4.0026, "Li" to 6.94, "Be" to 9.0122, "B" to 10.81,
        "C" to 12.011, "N" to 14.007, "O" to 15.999, "F" to 18.998, "Ne" to 20.180,
        "Na" to 22.990, "Mg" to 24.305, "Al" to 26.982, "Si" to 28.085, "P" to 30.974,
        "S" to 32.06, "Cl" to 35.45, "Ar" to 39.948, "K" to 39.098, "Ca" to 40.078,
        "Fe" to 55.845, "Cu" to 63.546, "Zn" to 65.38, "Br" to 79.904, "Ag" to 107.868,
        "I" to 126.904, "Ba" to 137.327, "Au" to 196.967, "Hg" to 200.592, "Pb" to 207.2,
    )

    private class FormulaParser(private val formula: String) {
        private var index = 0
        fun parse(): Map<String, Int> {
            require(formula.isNotBlank() && formula.all { it.isLetterOrDigit() || it == '(' || it == ')' }) { "اكتب صيغة بحروف العناصر اللاتينية وأرقام وأقواس فقط." }
            val counts = group(false)
            require(index == formula.length) { "تعذر قراءة الصيغة كاملة." }
            return counts
        }
        private fun group(nested: Boolean): MutableMap<String, Int> {
            val result = mutableMapOf<String, Int>()
            while (index < formula.length) {
                val ch = formula[index]
                if (ch == ')') {
                    require(nested) { "يوجد قوس إغلاق غير متوقع." }
                    index++
                    return result
                }
                val section: Map<String, Int>
                if (ch == '(') {
                    index++
                    section = group(true)
                    require(section.isNotEmpty()) { "المجموعة بين القوسين فارغة." }
                } else {
                    require(ch.isUpperCase()) { "يجب أن يبدأ رمز العنصر بحرف كبير." }
                    val start = index++
                    if (index < formula.length && formula[index].isLowerCase()) index++
                    val symbol = formula.substring(start, index)
                    require(atomicMass.containsKey(symbol)) { "لا توجد كتلة ذرية مضمنة للعنصر " + symbol + "." }
                    section = mapOf(symbol to 1)
                }
                val multiplier = readNumber()
                section.forEach { (symbol, count) -> result[symbol] = (result[symbol] ?: 0) + count * multiplier }
            }
            require(!nested) { "قوس المجموعة غير مغلق." }
            return result
        }
        private fun readNumber(): Int {
            val start = index
            while (index < formula.length && formula[index].isDigit()) index++
            if (start == index) return 1
            return formula.substring(start, index).toIntOrNull()?.also { require(it in 1..999) { "الرقم السفلي خارج النطاق." } } ?: throw IllegalArgumentException("رقم سفلي غير صالح.")
        }
    }

    fun calculate(id: String, values: Map<String, String>): StudyLabOutcome {
        require(byId.containsKey(id)) { "المختبر التخصصي غير معروف." }
        fun n(key: String): Double {
            val value = values[key]?.trim()?.replace(',', '.')?.toDoubleOrNull()
            require(value != null && value.isFinite()) { "أدخل قيمة رقمية صحيحة في الحقل " + key + "." }
            return value
        }
        fun p(key: String): Double = n(key).also { require(it > 0.0) { "يجب أن تكون القيمة أكبر من صفر: " + key } }
        fun f(value: Double, digits: Int = 3): String = String.format(Locale.US, "%." + digits + "f", value)
        fun integer(key: String): Int {
            val value = n(key)
            require(value % 1.0 == 0.0 && value in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()) { "أدخل عدداً صحيحاً في الحقل " + key + "." }
            return value.toInt()
        }
        fun gcd(a: Long, b: Long): Long {
            var x = kotlin.math.abs(a); var y = kotlin.math.abs(b)
            while (y != 0L) { val t = x % y; x = y; y = t }
            return x
        }

        return when (id) {
            "math-algebra" -> {
                val a = n("a"); val b = n("b")
                require(a != 0.0) { "المعامل a يجب ألا يساوي صفراً." }
                StudyLabOutcome("حل المعادلة الخطية", listOf("المعادلة: " + f(a) + "x + " + f(b) + " = 0", "الحل x = " + f(-b / a), "تحقق: الطرف الأيسر = " + f(a * (-b / a) + b)))
            }
            "math-systems" -> {
                val a1=n("a1"); val b1=n("b1"); val c1=n("c1"); val a2=n("a2"); val b2=n("b2"); val c2=n("c2")
                val det=a1*b2-a2*b1
                require(abs(det)>1e-12) { "المحدد يساوي صفراً؛ النظام لا يملك حلاً وحيداً." }
                val x=(c1*b2-c2*b1)/det; val y=(a1*c2-a2*c1)/det
                StudyLabOutcome("حل نظام المعادلتين", listOf("المحدد Δ = " + f(det), "x = " + f(x), "y = " + f(y), "تحقق المعادلة الأولى = " + f(a1*x+b1*y), "تحقق المعادلة الثانية = " + f(a2*x+b2*y)))
            }
            "math-inequalities" -> {
                val a=n("a"); val b=n("b")
                require(a!=0.0) { "المعامل a يجب ألا يساوي صفراً." }
                val boundary=-b/a
                StudyLabOutcome("حل المتباينة ax+b>0", listOf("نقطة الحد x = " + f(boundary), if(a>0) "مجموعة الحل: x > " + f(boundary) else "مجموعة الحل: x < " + f(boundary), "تم عكس اتجاه المتباينة لأن المعامل سالب عند القسمة عليه: " + (a<0)))
            }
            "math-functions" -> {
                val m=n("m"); val b=n("b"); val x=n("x")
                StudyLabOutcome("قيمة الدالة الخطية", listOf("f(x) = mx+b", "f(" + f(x) + ") = " + f(m*x+b), "الميل = " + f(m), "المقطع الصادي = " + f(b)))
            }
            "math-polynomials" -> {
                val a=n("a"); val b=n("b"); val c=n("c"); val x=n("x")
                StudyLabOutcome("تقييم كثيرة الحدود", listOf("P(x) = " + f(a*x*x+b*x+c), "المميز Δ = " + f(b*b-4*a*c), "الدرجة = " + (if(a!=0.0) "2" else if(b!=0.0) "1" else "0")))
            }
            "math-exponents" -> {
                val base=n("base"); val exponent=n("exponent")
                require(exponent in -100.0..100.0 && (base!=0.0 || exponent>=0.0)) { "لا يمكن رفع الصفر إلى أس سالب." }
                val result=Math.pow(base,exponent)
                require(result.isFinite()) { "النتيجة خارج المجال العددي." }
                StudyLabOutcome("قوانين الأسس", listOf("القيمة = " + f(result,6), "الأساس = " + f(base) + "، الأس = " + f(exponent), "تحقق من قاعدة الأس السالب والصفر عند تفسير النتيجة."))
            }
            "math-logarithms" -> {
                val x=p("value"); val base=p("base")
                require(base!=1.0) { "أساس اللوغاريتم يجب ألا يساوي 1." }
                StudyLabOutcome("حساب اللوغاريتم", listOf("log للأساس " + f(base) + " للعدد " + f(x) + " = " + f(ln(x)/ln(base)), "ln(x) = " + f(ln(x)), "log₁₀(x) = " + f(log10(x))))
            }
            "math-sequences" -> {
                val first=n("first"); val diff=n("difference"); val count=integer("n")
                require(count in 1..100000) { "عدد الحدود يجب أن يكون بين 1 و100000." }
                val last=first+(count-1)*diff
                StudyLabOutcome("المتتالية الحسابية", listOf("الحد النوني = " + f(last), "مجموع أول " + count + " حدود = " + f(count*(first+last)/2.0), "الفرق المشترك = " + f(diff)))
            }
            "math-trigonometry" -> {
                val degrees=n("angle"); val hyp=p("hypotenuse")
                require(degrees>0.0 && degrees<90.0) { "الزاوية يجب أن تكون بين 0 و90 درجة." }
                val rad=degrees*PI/180.0
                StudyLabOutcome("النسب المثلثية", listOf("sin θ = " + f(sin(rad)), "cos θ = " + f(cos(rad)), "tan θ = " + f(kotlin.math.tan(rad)), "الضلع المقابل = " + f(hyp*sin(rad)), "الضلع المجاور = " + f(hyp*cos(rad))))
            }
            "math-geometry" -> {
                val r=p("radius"); val base=p("base"); val h=p("height")
                StudyLabOutcome("مساحات وحجوم", listOf("مساحة الدائرة = " + f(PI*r*r), "محيط الدائرة = " + f(2*PI*r), "مساحة المثلث = " + f(base*h/2), "حجم الأسطوانة = " + f(PI*r*r*h)))
            }
            "math-analytic-geometry" -> {
                val x1=n("x1"); val y1=n("y1"); val x2=n("x2"); val y2=n("y2")
                val dx=x2-x1; val dy=y2-y1
                StudyLabOutcome("تحليل القطعة المستقيمة", listOf("المسافة = " + f(sqrt(dx*dx+dy*dy)), "منتصف القطعة = (" + f((x1+x2)/2) + ", " + f((y1+y2)/2) + ")", "الميل = " + if(dx==0.0) "غير معرّف (مستقيم رأسي)" else f(dy/dx)))
            }
            "math-vectors" -> {
                val ax=n("ax"); val ay=n("ay"); val bx=n("bx"); val by=n("by")
                val ma=sqrt(ax*ax+ay*ay); val mb=sqrt(bx*bx+by*by); val dot=ax*bx+ay*by
                require(ma>0.0 && mb>0.0) { "لا يمكن حساب الزاوية لمتجه صفري." }
                StudyLabOutcome("تحليل المتجهات", listOf("|A| = " + f(ma), "|B| = " + f(mb), "A·B = " + f(dot), "الزاوية بينهما = " + f(Math.toDegrees(kotlin.math.acos((dot/(ma*mb)).coerceIn(-1.0,1.0)))) + "°"))
            }
            "math-matrices" -> {
                val a=n("a"); val b=n("b"); val c=n("c"); val d=n("d"); val det=a*d-b*c
                val details=mutableListOf("المحدد det(A) = " + f(det))
                if(abs(det)>1e-12) details += "A⁻¹ = [[" + f(d/det) + ", " + f(-b/det) + "], [" + f(-c/det) + ", " + f(a/det) + "]]" else details += "المصفوفة منفردة ولا تملك معكوساً."
                StudyLabOutcome("تحليل المصفوفة 2×2",details)
            }
            "math-derivatives" -> {
                val coeff=n("coefficient"); val power=n("power"); val x=n("x")
                val value=if(power==0.0) 0.0 else coeff*power*Math.pow(x,power-1)
                StudyLabOutcome("مشتقة دالة القوة",listOf("f(x) = c·xⁿ", "f'(x) = " + f(coeff*power) + "·x^(" + f(power-1) + ")", "f'(" + f(x) + ") = " + f(value)))
            }
            "math-integrals" -> {
                val coeff=n("coefficient"); val power=n("power"); val lo=n("lower"); val hi=n("upper")
                require(power!=-1.0) { "هذه الأداة تستخدم قاعدة القوة؛ حالة الأس -1 تحتاج اللوغاريتم الطبيعي." }
                val antiderivative = { x: Double -> coeff/(power+1.0)*Math.pow(x,power+1.0) }
                val result=antiderivative(hi)-antiderivative(lo)
                require(result.isFinite()) { "النتيجة غير معرفة ضمن المجال المدخل." }
                StudyLabOutcome("التكامل المحدد",listOf("F(x) = " + f(coeff/(power+1.0)) + "·x^(" + f(power+1.0) + ")", "التكامل من " + f(lo) + " إلى " + f(hi) + " = " + f(result)))
            }
            "math-probability" -> {
                val favorable=n("favorable"); val total=p("total")
                require(favorable in 0.0..total) { "النواتج الملائمة يجب أن تكون بين صفر وإجمالي النواتج." }
                val prob=favorable/total
                StudyLabOutcome("الاحتمال البسيط",listOf("P(A) = " + f(prob), "النسبة المئوية = " + f(prob*100) + "%", "الاحتمال المتمم = " + f(1-prob)))
            }
            "math-number-theory" -> {
                val a=integer("a"); val b=integer("b")
                require(a>0 && b>0) { "استخدم عددين صحيحين موجبين." }
                val g=gcd(a.toLong(),b.toLong())
                StudyLabOutcome("القاسم والمضاعف",listOf("القاسم المشترك الأكبر = " + g, "المضاعف المشترك الأصغر = " + (a.toLong()/g*b.toLong())))
            }
            "physics-kinematics" -> {
                val u=n("u"); val a=n("a"); val t=n("t")
                require(t>=0.0) { "الزمن لا يمكن أن يكون سالباً." }
                StudyLabOutcome("الحركة بتسارع ثابت",listOf("السرعة النهائية v = u+at = " + f(u+a*t) + " m/s", "الإزاحة Δx = ut+½at² = " + f(u*t+0.5*a*t*t) + " m"))
            }
            "physics-newton" -> StudyLabOutcome("قانون نيوتن الثاني",listOf("القوة المحصلة F = ma = " + f(n("mass")*n("acceleration")) + " N"))
            "physics-work-energy" -> {
                val work=n("force")*n("distance"); val m=p("mass"); val v=n("speed"); val h=n("height")
                StudyLabOutcome("الشغل والطاقة الميكانيكية",listOf("الشغل W = " + f(work) + " J", "طاقة الحركة KE = " + f(0.5*m*v*v) + " J", "طاقة الوضع PE (g=9.81) = " + f(m*9.81*h) + " J"))
            }
            "physics-momentum" -> StudyLabOutcome("الزخم الخطي",listOf("p = mv = " + f(n("mass")*n("velocity")) + " kg·m/s"))
            "physics-impulse" -> StudyLabOutcome("الدفع",listOf("J = FΔt = " + f(n("force")*n("time")) + " N·s", "في نموذج قوة ثابتة يساوي الدفع مقدار التغير في الزخم."))
            "physics-circular" -> {
                val m=p("mass"); val v=n("speed"); val r=p("radius"); val ac=v*v/r
                StudyLabOutcome("الحركة الدائرية",listOf("التسارع المركزي ac = " + f(ac) + " m/s²", "القوة المركزية Fc = " + f(m*ac) + " N", "السرعة الزاوية ω = " + f(v/r) + " rad/s"))
            }
            "physics-gravitation" -> {
                val g=6.67430e-11; val force=g*p("m1")*p("m2")/Math.pow(p("distance"),2.0)
                StudyLabOutcome("قانون الجذب العام",listOf("F = Gm₁m₂/r² = " + f(force,9) + " N", "G = 6.67430×10⁻¹¹ N·m²/kg²"))
            }
            "physics-density" -> {
                val density=p("mass")/p("volume")
                StudyLabOutcome("الكثافة",listOf("ρ = m/V = " + f(density) + " kg/m³", "الكثافة النسبية للماء تقريباً = " + f(density/1000.0)))
            }
            "physics-fluids" -> {
                val pressure=p("density")*p("gravity")*n("depth")
                require(n("depth")>=0.0) { "العمق لا يمكن أن يكون سالباً." }
                StudyLabOutcome("الضغط الهيدروستاتيكي",listOf("P = ρgh = " + f(pressure) + " Pa", "يعرض الحساب الضغط القياسي الناتج عن عمود السائل فقط."))
            }
            "physics-heat" -> StudyLabOutcome("الحرارة المحسوبة",listOf("Q = mcΔT = " + f(n("mass")*n("specificHeat")*n("deltaT")) + " J", "الإشارة الموجبة تعني اكتساب طاقة حرارية وفق اصطلاح النظام."))
            "physics-ideal-gas", "chem-gases" -> {
                val volume=8.314462618*p("moles")*p("temperature")/p("pressure")
                StudyLabOutcome("قانون الغاز المثالي",listOf("V = nRT/P = " + f(volume) + " m³", "استخدم الضغط Pa ودرجة الحرارة K، مع R=8.314462618 J/(mol·K)."))
            }
            "physics-waves" -> {
                val freq=p("frequency"); val lambda=p("wavelength")
                StudyLabOutcome("خصائص الموجة",listOf("سرعة الموجة v=fλ = " + f(freq*lambda) + " m/s", "الدور T=1/f = " + f(1/freq) + " s", "التردد الزاوي ω=2πf = " + f(2*PI*freq) + " rad/s"))
            }
            "physics-sound" -> {
                val temp=n("temperature"); val freq=p("frequency")
                val speed=331.3+0.606*temp
                require(speed>0.0) { "درجة الحرارة خارج مجال هذا النموذج التقريبي." }
                StudyLabOutcome("انتشار الصوت في الهواء",listOf("سرعة الصوت التقريبية = " + f(speed) + " m/s", "الطول الموجي = " + f(speed/freq) + " m", "الدور = " + f(1/freq) + " s"),"تقريب لسرعة الصوت في هواء جاف قرب الضغط الجوي القياسي.")
            }
            "physics-optics" -> {
                val focal=n("focal"); val obj=p("object")
                require(focal!=0.0 && abs(1/focal-1/obj)>1e-12) { "المعطيات تجعل الصورة عند اللانهاية أو البعد البؤري صفراً." }
                val image=1.0/(1/focal-1/obj)
                StudyLabOutcome("معادلة العدسة الرقيقة",listOf("بعد الصورة v = " + f(image) + " m", "التكبير m = -v/u = " + f(-image/obj), "الإشارة تحدد طبيعة الصورة وفق اصطلاح الإشارات المستخدم."))
            }
            "physics-electrostatics" -> {
                val k=8.9875517923e9
                val q1=n("q1"); val q2=n("q2"); val r=p("distance")
                StudyLabOutcome("قانون كولوم",listOf("مقدار القوة = " + f(k*abs(q1*q2)/(r*r),6) + " N", if(q1*q2<0) "نوع التفاعل: تجاذب" else "نوع التفاعل: تنافر أو انعدام القوة إذا كانت إحدى الشحنتين صفراً"))
            }
            "physics-magnetism" -> {
                val force=abs(n("charge"))*p("velocity")*abs(n("field"))
                StudyLabOutcome("قوة لورنتز المغناطيسية",listOf("F = |q|vB = " + f(force) + " N", "يفترض أن اتجاه السرعة عمودي على المجال المغناطيسي."))
            }
            "physics-modern" -> {
                val photon=6.62607015e-34*p("frequency")
                val rest=p("mass")*299792458.0*299792458.0
                StudyLabOutcome("الفيزياء الحديثة",listOf("طاقة الفوتون E=hf = " + String.format(Locale.US, "%.6e", photon) + " J", "طاقة السكون E=mc² = " + f(rest,6) + " J", "h = 6.62607015×10⁻³⁴ J·s و c = 299792458 m/s"))
            }
            "physics-pendulum" -> {
                val length=p("length"); val gravity=p("gravity")
                StudyLabOutcome("دور البندول للزاوية الصغيرة",listOf("T = 2π√(L/g) = " + f(2*PI*sqrt(length/gravity)) + " s", "التردد = " + f(1/(2*PI*sqrt(length/gravity))) + " Hz"))
            }
            "chem-atomic" -> {
                val z=integer("atomic"); val a=integer("mass"); val charge=integer("charge")
                require(z in 1..118 && a>=z) { "تحقق من Z وA؛ العدد الكتلي لا يقل عن العدد الذري." }
                StudyLabOutcome("مكونات الذرة",listOf("البروتونات = " + z, "النيوترونات = " + (a-z), "الإلكترونات = " + (z-charge), "الشحنة = " + charge))
            }
            "chem-isotopes" -> {
                val m1=p("mass1"); val a1=p("abundance1"); val m2=p("mass2"); val a2=p("abundance2")
                require(abs(a1+a2-100.0)<0.5) { "مجموع الوفرتين يجب أن يساوي 100% تقريباً." }
                StudyLabOutcome("الكتلة الذرية المتوسطة",listOf("الكتلة المتوسطة = " + f((m1*a1+m2*a2)/(a1+a2)) + " u", "مجموع الوفرة = " + f(a1+a2) + "%"))
            }
            "chem-molar-mass" -> {
                val formula=values["formula"].orEmpty().trim()
                val counts=FormulaParser(formula).parse()
                val mass=counts.entries.sumOf { (symbol,count) -> (atomicMass[symbol] ?: 0.0)*count }
                StudyLabOutcome("الكتلة المولية للصيغة " + formula,listOf("تفصيل الذرات: " + counts.entries.joinToString("، ") { it.key + " × " + it.value }, "الكتلة المولية = " + f(mass) + " g/mol"))
            }
            "chem-stoichiometry" -> {
                val moles=p("mass")/p("molarMass")
                val productMoles=moles*p("productCoeff")/p("reactantCoeff")
                StudyLabOutcome("الحساب الستوكيومتري",listOf("مولات المتفاعل = " + f(moles) + " mol", "مولات الناتج النظرية = " + f(productMoles) + " mol", "كتلة الناتج النظرية = " + f(productMoles*p("productMolarMass")) + " g"))
            }
            "chem-limiting" -> {
                val extentA=p("massA")/p("mmA")/p("coeffA")
                val extentB=p("massB")/p("mmB")/p("coeffB")
                StudyLabOutcome("المتفاعل المحدِّد",listOf("مقدار التفاعل الممكن من A = " + f(extentA), "مقدار التفاعل الممكن من B = " + f(extentB), "المتفاعل المحدد: " + if(extentA<extentB) "A" else if(extentB<extentA) "B" else "الكميتان متكافئتان"))
            }
            "chem-molarity" -> StudyLabOutcome("المولارية",listOf("M = n/V = " + f(n("moles")/p("volume")) + " mol/L"))
            "chem-ph" -> {
                val c=p("concentration")
                StudyLabOutcome("الأس الهيدروجيني",listOf("pH = -log₁₀[H⁺] = " + f(-log10(c)), "التركيز المدخل = " + f(c) + " mol/L"),"تقريب حمض قوي أحادي البروتون مع افتراض التفكك الكامل.")
            }
            "chem-neutralization" -> {
                val baseV=p("acidM")*p("acidV")/p("baseM")
                StudyLabOutcome("حساب نقطة التعادل",listOf("حجم القاعدة اللازم = " + f(baseV) + " mL", "يفترض تفاعلاً بنسبة مولية 1:1."))
            }
            "chem-yield" -> {
                val actual=n("actual"); val theoretical=p("theoretical")
                require(actual>=0.0) { "المردود الفعلي لا يمكن أن يكون سالباً." }
                StudyLabOutcome("نسبة المردود",listOf("المردود المئوي = " + f(actual/theoretical*100) + "%", "الفرق عن المردود النظري = " + f(theoretical-actual)))
            }
            "chem-thermochemistry" -> StudyLabOutcome("الحرارة في التفاعل",listOf("q = mcΔT = " + f(n("mass")*n("specificHeat")*n("deltaT")) + " J", "تعتمد إشارة q على اتجاه تغير الحرارة ونظام الإشارة."))
            "chem-equilibrium" -> {
                val numerator=Math.pow(p("C"),p("c"))*Math.pow(p("D"),p("d"))
                val denominator=Math.pow(p("A"),p("a"))*Math.pow(p("B"),p("b"))
                StudyLabOutcome("ثابت الاتزان Kc",listOf("Kc = [C]^c[D]^d / [A]^a[B]^b", "Kc = " + f(numerator/denominator,6)))
            }
            "chem-kinetics" -> {
                val order=integer("order")
                require(order in 0..6) { "رتبة التفاعل في هذا التمرين بين 0 و6." }
                StudyLabOutcome("قانون سرعة التفاعل",listOf("rate = k[A]^n", "السرعة = " + f(n("k")*Math.pow(p("concentration"),order.toDouble())) + " بوحدات يحددها ثابت السرعة."))
            }
            "chem-redox" -> {
                val count=integer("count")
                require(count>0) { "عدد الذرات يجب أن يكون صحيحاً موجباً." }
                StudyLabOutcome("عدد التأكسد",listOf("عدد التأكسد للذرة = (الشحنة الكلية - مجموع بقية الأعداد) / عدد الذرات", "النتيجة = " + f((n("charge")-n("knownSum"))/count)))
            }
            "chem-electrochemistry" -> {
                val e=n("cathode")-n("anode"); val electrons=integer("electrons")
                require(electrons>0) { "عدد الإلكترونات يجب أن يكون موجباً." }
                val deltaG=-electrons*96485.33212*e
                StudyLabOutcome("الخلية الكهروكيميائية",listOf("E°cell = E°cathode - E°anode = " + f(e) + " V", "ΔG° = -nFE° = " + f(deltaG/1000) + " kJ/mol"))
            }
            "chem-organic" -> {
                val c=integer("carbon")
                require(c in 1..50) { "عدد ذرات الكربون يجب أن يكون بين 1 و50." }
                val h=2*c+2
                StudyLabOutcome("الصيغة العامة للألكان",listOf("الصيغة الجزيئية = C" + c + "H" + h, "الكتلة المولية التقريبية = " + f(c*12.011+h*1.008) + " g/mol", "هذه الصيغة تخص الألكانات غير الحلقية المشبعة فقط."))
            }
            "chem-mass-percent" -> {
                val solute=n("solute"); val total=p("total")
                require(solute>=0.0 && solute<=total) { "كتلة المذاب يجب أن تكون بين صفر والكتلة الكلية." }
                StudyLabOutcome("النسبة المئوية الكتلية",listOf("% كتلية = " + f(solute/total*100) + "%", "كتلة المذيب أو بقية الخليط = " + f(total-solute) + " g"))
            }
            "chem-electron-shells" -> {
                val z=integer("atomic")
                require(z in 1..118) { "العدد الذري يجب أن يكون بين 1 و118." }
                var remaining=z
                val shells=mutableListOf<Int>()
                var shell=1
                while(remaining>0 && shell<=7) {
                    val capacity=2*shell*shell
                    val placed=minOf(remaining,capacity)
                    shells+=placed
                    remaining-=placed
                    shell++
                }
                StudyLabOutcome("توزيع إلكتروني مبسط",listOf("التوزيع على الأغلفة = " + shells.joinToString("، "), "مجموع الإلكترونات = " + shells.sum()),"هذا توزيع سعوي تعليمي للأغلفة وليس الترتيب المداري التفصيلي للحالات الأرضية لجميع العناصر الانتقالية.")
            }
            else -> throw IllegalArgumentException("لا توجد أداة حساب مهيأة لهذا المختبر.")
        }
    }
}
