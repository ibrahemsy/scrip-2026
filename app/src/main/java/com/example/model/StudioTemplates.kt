package com.example.model

data class StudioTemplate(
    val id: String,
    val title: String,
    val category: String,
    val domain: StudioDomain,
    val sketchId: String,
    val description: String,
    val builder: () -> StudioProject,
)

object StudioTemplates {
    val all: List<StudioTemplate> by lazy {
        listOf(
            StudioTemplate(
                id = "physics_projectile",
                title = "الفيزياء: حركة المقذوفات",
                category = "فيزياء",
                domain = StudioDomain.PHYSICS,
                sketchId = "rocket",
                description = "معادلات المدى وأقصى ارتفاع مع توصيل لمختبر الفيزياء.",
            ) {
                StudioProject(
                    title = "فيزياء الحركة: المقذوفات",
                    description = "شرح تحليلي لحركة الجسم المقذوف بزاوية تحت تأثير الجاذبية",
                    domain = StudioDomain.PHYSICS,
                    boardTheme = BoardTheme.BLUEPRINT,
                    fontStyle = BoardFontStyle.CAIRO,
                    scenes = listOf(
                        StudioProject.buildEducationalScene(
                            title = "تحليل السرعة الابتدائية",
                            explanation = "تُحلّل السرعة v₀ إلى مركّبة أفقية ثابتة vₓ وعمودية متغيرة vᵧ.",
                            narration = "عند إطلاق جسم بزاوية، نُحلّل سرعته إلى مركّبة أفقية ثابتة ومركّبة عمودية تخضع للجاذبية.",
                            sketchId = "rocket",
                            keyPoints = listOf("vₓ = v₀ cos(θ)", "vᵧ = v₀ sin(θ) - gt", "أقصى مدى عند 45°"),
                            accent = SketchAccent.AMBER,
                            durationSec = 8.5f,
                            zoomEffect = true,
                        ),
                    ),
                    references = listOf(
                        ScientificReference(
                            title = "Classical Kinematics — Projectile Motion",
                            authorOrSource = "معادلات نيوتن التحليلية (بإهمال مقاومة الهواء)",
                            accuracyTag = SimulationAccuracyTag.ANALYTICAL,
                        )
                    ),
                    quizQuestions = listOf(
                        QuizQuestion(
                            question = "عند أي زاوية إطلاق يُحقّق المقذوف أقصى مدى أفقي (من نفس الارتفاع)؟",
                            options = listOf("15°", "30°", "45°", "75°"),
                            correctIndex = 2,
                            explanation = "لأن sin(2θ) يصل إلى قيمته العظمى 1 عندما تكون θ = 45°.",
                        )
                    ),
                )
            },
            StudioTemplate(
                id = "medical_heart",
                title = "الطب: تشريح القلب والدورة",
                category = "طب وتشريح",
                domain = StudioDomain.MEDICAL,
                sketchId = "heart",
                description = "حجرات القلب الأربع ومسار الدم مع تحذير تعليمي ومرجع.",
            ) {
                StudioProject(
                    title = "كيف يضخ القلب الدم؟",
                    description = "درس تشريحي تعليمي مبسّط للدورة الدموية داخل القلب",
                    domain = StudioDomain.MEDICAL,
                    boardTheme = BoardTheme.WHITEBOARD,
                    scenes = listOf(
                        StudioProject.buildEducationalScene(
                            title = "الجانب الأيمن والأيسر",
                            explanation = "يستقبل الأذين الأيمن الدم غير المؤكسج، ويضخ البطين الأيسر الدم المؤكسج للأبهر.",
                            narration = "يعمل القلب كمضخة مزدوجة تدفع الدم عبر الرئتين ثم إلى كافة أنحاء الجسم.",
                            sketchId = "heart",
                            keyPoints = listOf("الأذينان للاستقبال", "البطينان للضخ", "للشرح التعليمي فقط"),
                            accent = SketchAccent.CORAL,
                            durationSec = 8.5f,
                            zoomEffect = true,
                        )
                    ),
                    references = listOf(
                        ScientificReference(
                            title = "Human Heart Anatomy Overview",
                            authorOrSource = "مرجع تشريحي تعليمي مبسّط",
                            accuracyTag = SimulationAccuracyTag.ILLUSTRATIVE,
                            licenseNote = "محتوى تعليمي فقط — لا يمثل تشخيصاً طبياً.",
                        )
                    ),
                )
            },
            StudioTemplate(
                id = "repair_phone",
                title = "صيانة الهاتف: البطارية",
                category = "صيانة",
                domain = StudioDomain.REPAIR,
                sketchId = "wrench",
                description = "دليل فك البطارية خطوة بخطوة مع إجراءات السلامة ESD.",
            ) {
                StudioProject(
                    title = "صيانة الهاتف: استبدال البطارية",
                    description = "خطوات آمنة لتشخيص وفحص واستبدال بطارية الهاتف الذكي",
                    domain = StudioDomain.REPAIR,
                    boardTheme = BoardTheme.CHALKBOARD,
                    handStyle = HandStyle.CHALK,
                    scenes = listOf(
                        StudioProject.buildEducationalScene(
                            title = "السلامة وفصل البطارية",
                            explanation = "أطفئ الجهاز أولاً وافصل موصل البطارية بأداة بلاستيكية قبل لمس اللوحة الأم.",
                            narration = "في صيانة الهواتف، القاعدة الذهبية الأولى هي فصل البطارية بأداة غير موصلة لمنع القصر.",
                            sketchId = "wrench",
                            keyPoints = listOf("لا تثقب بطارية الليثيوم", "استخدم سوار ESD", "قِس الجهد DC 3.7–4.35V"),
                            accent = SketchAccent.AMBER,
                            durationSec = 8.5f,
                        )
                    ),
                )
            },
            StudioTemplate(
                id = "electronics_ohm",
                title = "الإلكترونيات: قانون أوم وLED",
                category = "إلكترونيات",
                domain = StudioDomain.ELECTRONICS,
                sketchId = "cpu",
                description = "حساب التيار وحماية الدايود الضوئي LED مع راسم الإشارة.",
            ) {
                StudioProject(
                    title = "قانون أوم وحماية LED",
                    description = "كيف نختار المقاومة المناسبة لدارة LED دون حرقها؟",
                    domain = StudioDomain.ELECTRONICS,
                    boardTheme = BoardTheme.BLUEPRINT,
                    scenes = listOf(
                        StudioProject.buildEducationalScene(
                            title = "V = I × R",
                            explanation = "لمصدر 9V وLED بجهد 2V وتيار آمن 20mA نحتاج مقاومة لا تقل عن 350Ω.",
                            narration = "باستخدام قانون أوم نحسب المقاومة التي تحمي الدايود الضوئي من التيار الزائد.",
                            sketchId = "cpu",
                            keyPoints = listOf("R = (Vs - Vf) / I", "حد LED الآمن 10–20 mA", "جرّبها في مختبر الإلكترونيات"),
                            accent = SketchAccent.TEAL,
                            durationSec = 8f,
                        )
                    ),
                )
            },
            StudioTemplate(
                id = "chemistry_water",
                title = "الكيمياء: جزيء الماء والمعادلات",
                category = "كيمياء",
                domain = StudioDomain.CHEMISTRY,
                sketchId = "flask",
                description = "الهندسة المنحنية للماء H₂O والكتلة المولية والتفاعلات.",
            ) {
                StudioProject(
                    title = "تركيب جزيء الماء H₂O",
                    description = "فهم الرابطة التساهمية القطبية وزاوية 104.5°",
                    domain = StudioDomain.CHEMISTRY,
                    boardTheme = BoardTheme.WHITEBOARD,
                    scenes = listOf(
                        StudioProject.buildEducationalScene(
                            title = "هندسة جزيء الماء",
                            explanation = "ذرة أكسجين واحدة مرتبطة بذرتي هيدروجين بزاوية 104.5°، مما يجعله قطبياً.",
                            narration = "بفضل شكله المنحني، يُعد الماء مذيباً قطبياً ممتازاً وضرورياً للحياة.",
                            sketchId = "flask",
                            keyPoints = listOf("الكتلة المولية ≈ 18.015 g/mol", "شكل منحنٍ Bent", "جزيء قطبي"),
                            accent = SketchAccent.TEAL,
                            durationSec = 8f,
                        )
                    ),
                )
            },
            StudioTemplate(
                id = "weather_layers",
                title = "الأرصاد: طبقات الغلاف الجوي",
                category = "أرصاد ومناخ",
                domain = StudioDomain.WEATHER,
                sketchId = "water_cycle",
                description = "الضغط والحرارة ونقطة الندى وارتفاع قاعدة السحب.",
            ) {
                StudioProject(
                    title = "الغلاف الجوي وتشكّل السحب",
                    description = "رحلة من التروبوسفير إلى الستراتوسفير وحساب قاعدة السحب",
                    domain = StudioDomain.WEATHER,
                    boardTheme = BoardTheme.BLUEPRINT,
                    scenes = listOf(
                        StudioProject.buildEducationalScene(
                            title = "طبقة التروبوسفير",
                            explanation = "تحدث فيها معظم الظواهر الجوية وتنخفض الحرارة 6.5°C لكل كيلومتر تقريباً.",
                            narration = "كلما ارتفعنا داخل التروبوسفير انخفض الضغط ودرجة الحرارة فتتكثف السحب.",
                            sketchId = "water_cycle",
                            keyPoints = listOf("LCL ≈ 125 × (T - Td) م", "نموذج ISA التعليمي"),
                            accent = SketchAccent.TEAL,
                            durationSec = 8f,
                        )
                    ),
                )
            },
            StudioTemplate(
                id = "chalk_math",
                title = "البرمجة: الخوارزميات والفرز",
                category = "برمجة",
                domain = StudioDomain.PROGRAMMING,
                sketchId = "code",
                description = "شرح الفرز والبحث الثنائي خطوة بخطوة على السبورة الخضراء.",
            ) {
                StudioProject(
                    title = "أساسيات التفكير البرمجي",
                    description = "مدخل سريع للخوارزميات والشروط المنطقية",
                    domain = StudioDomain.PROGRAMMING,
                    boardTheme = BoardTheme.CHALKBOARD,
                    fontStyle = BoardFontStyle.READEX,
                    handStyle = HandStyle.CHALK,
                    scenes = listOf(
                        StudioProject.buildEducationalScene(
                            title = "ما هي الخوارزمية؟",
                            explanation = "مجموعة خطوات مرتبة وواضحة لحل مشكلة محددة خطوة تلو الأخرى.",
                            narration = "الخوارزمية ببساطة هي خطة عمل دقيقة يتبعها الحاسوب لحل المسألة.",
                            sketchId = "arrow_flow",
                            keyPoints = listOf("مدخلات ← معالجة ← مخرجات", "افتح استوديو البرمجة للتتبع"),
                            accent = SketchAccent.AMBER,
                            durationSec = 8f,
                            zoomEffect = true,
                        ),
                    ),
                )
            },
            StudioTemplate(
                id = "language_lesson",
                title = "درس لغة تركية / عربية",
                category = "لغات",
                domain = StudioDomain.GENERAL,
                sketchId = "book",
                description = "قالب جاهز لمفردات ومحادثة قصيرة مع نطق صوتي.",
            ) {
                StudioProject(
                    title = "درس لغة تركية: التحية اليومية",
                    description = "قالب تعليمي جاهز لمفردات اللغة التركية",
                    domain = StudioDomain.GENERAL,
                    boardTheme = BoardTheme.WHITEBOARD,
                    scenes = listOf(
                        StudioProject.buildEducationalScene(
                            title = "Merhaba — مرحباً",
                            explanation = "تُستخدم كلمة Merhaba للتحية اليومية مع الأصدقاء وفي العمل.",
                            narration = "أهلاً بكم في درس اللغة التركية. الكلمة الأولى هي مرحباً وتنطق ميرهبا.",
                            sketchId = "people",
                            keyPoints = listOf("Günaydın = صباح الخير", "İyi akşamlar = مساء الخير"),
                            accent = SketchAccent.TEAL,
                            durationSec = 8f,
                            zoomEffect = true,
                        ),
                    ),
                )
            },
        )
    }
}
