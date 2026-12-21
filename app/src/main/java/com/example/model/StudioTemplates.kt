package com.example.model

data class StudioTemplate(
    val id: String,
    val title: String,
    val category: String,
    val sketchId: String,
    val description: String,
    val builder: () -> StudioProject,
)

object StudioTemplates {
    val all: List<StudioTemplate> by lazy {
        listOf(
            StudioTemplate(
                id = "language_lesson",
                title = "درس لغة تركية / عربية",
                category = "لغات",
                sketchId = "book",
                description = "قالب جاهز لمفردات ومحادثة قصيرة مع نطق ومقارنة المعاني.",
            ) {
                StudioProject(
                    title = "درس لغة تركية: التحية اليومية",
                    description = "قالب تعليمي جاهز من Academiyat لمفردات اللغة التركية",
                    boardTheme = BoardTheme.WHITEBOARD,
                    fontStyle = BoardFontStyle.CAIRO,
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
                        StudioProject.buildEducationalScene(
                            title = "Teşekkür ederim",
                            explanation = "تعني شكراً لك، ويمكن اختصارها في الحديث اليومي إلى Teşekkürler.",
                            narration = "وللتعبير عن الشكر نقول تيشيكور إيديريم، أي شكراً لك.",
                            sketchId = "heart",
                            keyPoints = listOf("Rica ederim = عفواً", "Lütfen = من فضلك"),
                            accent = SketchAccent.AMBER,
                            durationSec = 7.5f,
                        ),
                    ),
                )
            },
            StudioTemplate(
                id = "science_lesson",
                title = "شرح علوم وتجارب",
                category = "علوم",
                sketchId = "atom",
                description = "مشاهد بصرية للعلوم مع حركة كاميرا وتقسيم منظم للنقاط.",
            ) {
                StudioProject(
                    title = "دورة الماء في الطبيعة",
                    description = "شرح مبسط لتبخر المياه وتكثفها وهطول الأمطار",
                    boardTheme = BoardTheme.NOTEBOOK,
                    fontStyle = BoardFontStyle.CAIRO,
                    scenes = listOf(
                        StudioProject.buildEducationalScene(
                            title = "1. التبخر",
                            explanation = "تسخن أشعة الشمس مياه البحار والأنهار فتتحول إلى بخار ماء يصعد للسماء.",
                            narration = "تبدأ دورة الماء بالتبخر حين تسخن الشمس سطح البحار.",
                            sketchId = "sun",
                            keyPoints = listOf("طاقة الشمس محرك الدورة", "يتحول السائل إلى بخار"),
                            accent = SketchAccent.AMBER,
                            durationSec = 8f,
                            zoomEffect = true,
                        ),
                        StudioProject.buildEducationalScene(
                            title = "2. التكثف والسحب",
                            explanation = "عندما يرتفع البخار يبرد في طبقات الجو العليا ويتكثف مكوناً الغيوم.",
                            narration = "في الأعلى يبرد البخار ويتجمع في قطرات دقيقة تشكل السحب.",
                            sketchId = "water_cycle",
                            keyPoints = listOf("البرودة تحول البخار لقطرات", "تتجمع القطرات في سحب"),
                            accent = SketchAccent.TEAL,
                            durationSec = 8f,
                        ),
                    ),
                )
            },
            StudioTemplate(
                id = "chalk_math",
                title = "سبورة رياضيات / تقنية",
                category = "رياضيات",
                sketchId = "code",
                description = "تصميم سبورة خضراء أنيق لشرح المعادلات والبرمجة.",
            ) {
                StudioProject(
                    title = "أساسيات التفكير البرمجي",
                    description = "مدخل سريع للخوارزميات والشروط المنطقية",
                    boardTheme = BoardTheme.CHALKBOARD,
                    fontStyle = BoardFontStyle.READEX,
                    handStyle = HandStyle.CHALK,
                    scenes = listOf(
                        StudioProject.buildEducationalScene(
                            title = "ما هي الخوارزمية؟",
                            explanation = "هي مجموعة خطوات مرتبة وواضحة لحل مشكلة محددة خطوة تلو الأخرى.",
                            narration = "الخوارزمية ببساطة هي خطة عمل دقيقة يمشي عليها الحاسوب.",
                            sketchId = "arrow_flow",
                            keyPoints = listOf("مدخلات ← معالجة ← مخرجات", "وضوح كل خطوة"),
                            accent = SketchAccent.AMBER,
                            durationSec = 8f,
                            zoomEffect = true,
                        ),
                        StudioProject.buildEducationalScene(
                            title = "قوة التكرار والشروط",
                            explanation = "يعتمد الكود على جمل الشرط والتكرار لأتمتة آلاف العمليات بسرعة.",
                            narration = "بفضل الشروط والتكرار يستطيع البرنامج اتخاذ القرارات بسرعة فائقة.",
                            sketchId = "code",
                            keyPoints = listOf("If / Else للقرارات", "Loop لتكرار المهام"),
                            accent = SketchAccent.TEAL,
                            durationSec = 8f,
                        ),
                    ),
                )
            },
            StudioTemplate(
                id = "promo_vertical",
                title = "ريلز تعليمي 9:16",
                category = "تسويق",
                sketchId = "rocket",
                description = "فيديو عمودي سريع جاهز لإنستغرام وتيك توك ويوتيوب شورتس.",
            ) {
                StudioProject(
                    title = "انطلق بمشروعك التعليمي",
                    description = "قالب عمودي قصير ومؤثر للتعريف بالدروس والدورات",
                    aspectRatio = AspectRatioPreset.PORTRAIT_9_16,
                    boardTheme = BoardTheme.BLUEPRINT,
                    fontStyle = BoardFontStyle.CAIRO,
                    scenes = listOf(
                        StudioScene(
                            title = "ابدأ اليوم",
                            narration = "تعلم مهارة جديدة كل يوم مع دروسنا المرئية القصيرة.",
                            durationSec = 6f,
                            cameraStart = CameraKeyframe(1.06f, 0f, -0.02f),
                            cameraEnd = CameraKeyframe(1f, 0f, 0f),
                            elements = listOf(
                                CanvasElement(
                                    type = ElementType.SKETCH,
                                    x = 0.5f,
                                    y = 0.34f,
                                    scale = 1.15f,
                                    startTimeSec = 0.1f,
                                    durationSec = 2.0f,
                                    animation = ElementAnimation.DRAW_HAND,
                                    colorHex = 0xFFFDE047,
                                    sketchId = "rocket",
                                    zIndex = 1,
                                ),
                                CanvasElement(
                                    type = ElementType.TEXT,
                                    x = 0.5f,
                                    y = 0.62f,
                                    startTimeSec = 1.5f,
                                    durationSec = 1.4f,
                                    animation = ElementAnimation.TYPEWRITER,
                                    colorHex = 0xFFFDE047,
                                    text = "ابدأ رحلة التعلّم اليوم",
                                    fontSizeSp = 40f,
                                    isBold = true,
                                    widthNorm = 0.84f,
                                    zIndex = 2,
                                ),
                                CanvasElement(
                                    type = ElementType.TEXT,
                                    x = 0.5f,
                                    y = 0.76f,
                                    startTimeSec = 2.6f,
                                    durationSec = 1.4f,
                                    animation = ElementAnimation.SLIDE_UP,
                                    colorHex = 0xFFFFFFFF,
                                    text = "دروس مبسطة • رسوم باليد • تطبيق عملي",
                                    fontSizeSp = 24f,
                                    isBold = false,
                                    widthNorm = 0.84f,
                                    zIndex = 3,
                                ),
                            ),
                        )
                    ),
                )
            },
        )
    }
}
