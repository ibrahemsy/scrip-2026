package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.drawing.WhiteboardRenderer
import com.example.model.AppLanguage
import com.example.model.AspectRatioPreset
import com.example.model.BoardFontStyle
import com.example.model.BoardTheme
import com.example.model.GenerationState
import com.example.model.ContentWorkflowProfile
import com.example.model.ContentPurpose
import com.example.model.AiAssistanceMode
import com.example.model.PublishingPlatform
import com.example.model.CreativeTone
import com.example.model.HandStyle
import com.example.model.StudioProject
import com.example.model.StudioTemplates
import com.example.ui.theme.BlueprintNavy
import com.example.ui.theme.ChalkboardGreen

private val sampleTopics = listOf(
    "دورة الماء في الطبيعة وتكوّن الأمطار والسحب بأسلوب مبسط للطلاب",
    "كيف يعمل الذكاء الاصطناعي وتعلم الآلة في حياتنا اليومية",
    "عملية البناء الضوئي في النبات وكيف يصنع الغذاء من ضوء الشمس",
    "قواعد التحية الأساسية في اللغة التركية مع أمثلة عربية",
    "نصائح عملية لتنظيم الوقت والمذاكرة الفعالة للطلاب",
)

@Composable
fun CreateStudioScreen(
    scriptInput: String,
    targetScenes: Int,
    selectedDomain: com.example.model.StudioDomain,
    contentProfile: ContentWorkflowProfile,
    language: AppLanguage,
    aspectRatio: AspectRatioPreset,
    selectedTheme: BoardTheme,
    selectedFont: BoardFontStyle,
    handStyle: HandStyle,
    enableVoice: Boolean,
    darkMode: Boolean,
    generationState: GenerationState,
    onScriptChange: (String) -> Unit,
    onTargetScenesChange: (Int) -> Unit,
    onDomainChange: (com.example.model.StudioDomain) -> Unit,
    onContentProfileChange: (ContentWorkflowProfile) -> Unit,
    onOpenDomainLab: (String) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onAspectChange: (AspectRatioPreset) -> Unit,
    onThemeChange: (BoardTheme) -> Unit,
    onFontChange: (BoardFontStyle) -> Unit,
    onHandChange: (HandStyle) -> Unit,
    onEnableVoiceChange: (Boolean) -> Unit,
    onToggleDarkMode: () -> Unit,
    onGenerateAi: () -> Unit,
    onCancelGeneration: () -> Unit,
    onSplitManual: () -> Unit,
    onCreateBlank: () -> Unit,
    onOpenTemplate: (StudioProject) -> Unit,
    selectedGeminiVoice: com.example.audio.GeminiVoicePreset = com.example.audio.GeminiVoicePreset.KORE,
    onSelectGeminiVoice: (com.example.audio.GeminiVoicePreset) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val isGenerating = generationState is GenerationState.Generating
    val context = LocalContext.current
    val previewRenderer = remember(context) { WhiteboardRenderer(context) }
    var showBrandDetails by remember(
        contentProfile.brandName,
        contentProfile.callToAction,
        contentProfile.brandGuidelines,
    ) {
        mutableStateOf(
            contentProfile.brandName.isNotBlank() ||
                contentProfile.callToAction.isNotBlank() ||
                contentProfile.brandGuidelines.isNotBlank()
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top bar header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Draw, contentDescription = "شعار الاستوديو", tint = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(24.dp))
                        }
                    }
                    Column {
                        Text("Academiyat Video Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("محرر فيديوهات السبورة البيضاء المتكامل", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onToggleDarkMode, modifier = Modifier.testTag("theme_toggle_button")) {
                    Icon(if (darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, contentDescription = "تبديل المظهر")
                }
            }

            // Editorial Hero Banner
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().height(166.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_whiteboard_1797791017396),
                        contentDescription = "لوحة رسم تعليمية",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.horizontalGradient(listOf(Color(0x0D14213D), Color(0xB314213D), Color(0xEA14213D)))
                        )
                    )
                    Column(
                        modifier = Modifier.align(Alignment.CenterStart).fillMaxWidth(0.75f).padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(color = Color(0xFFF59E0B), shape = RoundedCornerShape(50)) {
                            Text(
                                "رسم باليد • خط زمني • كاميرا • صوت",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF14213D),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Text("صمّم دروسك كمحترف بدون تعقيد", style = MaterialTheme.typography.headlineMedium, color = Color.White, maxLines = 2)
                        Text("محرر متكامل بمسارات متعددة ومشاريع قابلة للتعديل والتصدير بدقة 720p/1080p.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFE2E8F0), maxLines = 2)
                    }
                }
            }

            CreateSectionHeading(
                number = "01",
                title = "حدد مجال المشروع",
                description = "اختر التخصص؛ سيقترح البرنامج بيئة العمل والمختبر المناسبين.",
            )

            // Domain Workspace Selector (Unified Studio -> Specialized Workspaces)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختر مجال المشروع (2D + 3D + محاكاة)", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(com.example.model.StudioDomain.entries, key = { it.id }) { dom ->
                            FilterChip(
                                selected = selectedDomain == dom,
                                onClick = { onDomainChange(dom) },
                                label = { Text(dom.labelFor(language)) },
                                modifier = Modifier.testTag("domain_chip_${dom.id}"),
                            )
                        }
                    }
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(selectedDomain.taglineAr, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = { onOpenDomainLab(selectedDomain.suggestedLabId) }) {
                                Text("افتح المختبر")
                            }
                        }
                    }
                }
            }

            CreateSectionHeading(
                number = "02",
                title = "خطة المحتوى والجمهور",
                description = "حدد هدف الفيديو وطريقة المساعدة والمنصة والنبرة والجمهور.",
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("موجز المحتوى واستراتيجية الإنتاج", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "اختر هدف الفيديو والجمهور والمنصة. ستتغير بنية السيناريو والمشاهد وفق ذلك.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("هدف المحتوى", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(ContentPurpose.entries, key = { it.id }) { option ->
                            FilterChip(
                                selected = contentProfile.purpose == option,
                                onClick = { onContentProfileChange(contentProfile.copy(purpose = option)) },
                                label = { Text(option.labelAr) },
                            )
                        }
                    }
                    Text("دعم الذكاء الاصطناعي", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(AiAssistanceMode.entries, key = { it.id }) { option ->
                            FilterChip(
                                selected = contentProfile.aiAssistanceMode == option,
                                onClick = { onContentProfileChange(contentProfile.copy(aiAssistanceMode = option)) },
                                label = { Text(option.labelAr) },
                            )
                        }
                    }
                    Text(
                        when (contentProfile.aiAssistanceMode) {
                            AiAssistanceMode.OFF -> "التوليد والشرح الصوتي بالذكاء الاصطناعي متوقفان؛ يظل التحرير اليدوي والتقسيم المحلي متاحين."
                            AiAssistanceMode.ON_DEMAND -> "الذكاء الاصطناعي لا ينفذ أي خطوة تلقائياً؛ استخدمه عندما تطلب ذلك."
                            AiAssistanceMode.GUIDED -> "المساعدة تكون خطوة بخطوة عند طلبها، مع إعداد تعليمات إنتاج تفصيلية لكل مشهد."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("منصة النشر", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(PublishingPlatform.entries, key = { it.id }) { option ->
                            FilterChip(
                                selected = contentProfile.platform == option,
                                onClick = { onContentProfileChange(contentProfile.copy(platform = option)) },
                                label = { Text(option.labelAr) },
                            )
                        }
                    }
                    Text("النبرة الإبداعية", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(CreativeTone.entries, key = { it.id }) { option ->
                            FilterChip(
                                selected = contentProfile.tone == option,
                                onClick = { onContentProfileChange(contentProfile.copy(tone = option)) },
                                label = { Text(option.labelAr) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = contentProfile.audience,
                        onValueChange = { onContentProfileChange(contentProfile.copy(audience = it)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("الجمهور المستهدف") },
                        placeholder = { Text("مثال: طلاب المرحلة الثانوية أو أصحاب المتاجر") },
                    )
                    TextButton(
                        onClick = { showBrandDetails = !showBrandDetails },
                        modifier = Modifier.align(Alignment.Start).testTag("create_brand_details_toggle"),
                    ) {
                        Text(
                            if (showBrandDetails) "إخفاء تفاصيل الهوية والحملة" else "إعدادات اختيارية للهوية والحملة"
                        )
                    }
                    AnimatedVisibility(visible = showBrandDetails) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = contentProfile.brandName,
                                onValueChange = { onContentProfileChange(contentProfile.copy(brandName = it)) },
                                modifier = Modifier.fillMaxWidth().testTag("create_brand_name"),
                                singleLine = true,
                                label = { Text("اسم العلامة التجارية (اختياري)") },
                            )
                            OutlinedTextField(
                                value = contentProfile.callToAction,
                                onValueChange = { onContentProfileChange(contentProfile.copy(callToAction = it)) },
                                modifier = Modifier.fillMaxWidth().testTag("create_call_to_action"),
                                singleLine = true,
                                label = { Text("الدعوة إلى الإجراء CTA") },
                                placeholder = { Text("مثال: اشترك الآن، سجّل في الدورة، اطلب عرض السعر") },
                            )
                            OutlinedTextField(
                                value = contentProfile.brandGuidelines,
                                onValueChange = { onContentProfileChange(contentProfile.copy(brandGuidelines = it)) },
                                modifier = Modifier.fillMaxWidth().testTag("create_brand_guidelines"),
                                minLines = 2,
                                maxLines = 3,
                                label = { Text("تعليمات الهوية البصرية أو قيود المحتوى") },
                            )
                        }
                    }
                }
            }

            CreateSectionHeading(
                number = "03",
                title = "اختر نقطة البداية",
                description = "ابدأ بقالب قابل للتعديل أو افتح لوحة فارغة.",
            )

            // Templates Carousel
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("قوالب جاهزة قابلة للتعديل", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onCreateBlank) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("لوحة فارغة")
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
                items(StudioTemplates.all, key = { it.id }) { tpl ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.width(190.dp).clip(RoundedCornerShape(18.dp)).clickable { onOpenTemplate(tpl.builder()) },
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Canvas(modifier = Modifier.size(34.dp)) {
                                    previewRenderer.drawSketchPreview(
                                        canvas = drawContext.canvas.nativeCanvas,
                                        width = size.width,
                                        height = size.height,
                                        sketchId = tpl.sketchId,
                                        primaryColor = 0xFF14213D.toInt(),
                                        accentColor = 0xFFD97706.toInt(),
                                        progress = 1f,
                                        showHand = false,
                                    )
                                }
                                Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(50)) {
                                    Text(tpl.category, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            }
                            Text(tpl.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            CreateSectionHeading(
                number = "04",
                title = "اكتب محتوى الفيديو",
                description = "أدخل نص الدرس أو الفكرة، ويمكنك اختيار مثال جاهز للبدء.",
            )

            // AI Script Generator Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                        Text("ابدأ بنص الدرس أو فكرة الفيديو", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = scriptInput,
                        onValueChange = onScriptChange,
                        modifier = Modifier.fillMaxWidth().height(126.dp).testTag("script_input_field"),
                        placeholder = {
                            Text("اكتب موضوع الدرس أو الصق النص الكامل، وسينشئ البرنامج المشاهد والطبقات والرسومات...", style = MaterialTheme.typography.bodyMedium)
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        trailingIcon = {
                            if (scriptInput.isNotEmpty() && !isGenerating) {
                                IconButton(onClick = { onScriptChange("") }) { Icon(Icons.Rounded.Close, contentDescription = "مسح") }
                            }
                        },
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(sampleTopics) { topic ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onScriptChange(topic) },
                            ) {
                                Text(topic.split(" ").take(4).joinToString(" "), style = MaterialTheme.typography.labelMedium, maxLines = 1, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                            }
                        }
                    }
                }
            }

            CreateSectionHeading(
                number = "05",
                title = "إعدادات الفيديو والصوت",
                description = "اضبط الأبعاد واللغة والسبورة والخط والصوت وعدد المشاهد.",
            )

            // Project Defaults Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("إعدادات المشروع والإخراج", style = MaterialTheme.typography.titleMedium)

                    // Video Orientation (Prominent Vertical vs Horizontal choice!)
                    Text("اتجاه ومقاس الفيديو", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AspectRatioPreset.entries.forEach { ar ->
                            FilterChip(
                                selected = aspectRatio == ar,
                                onClick = { onAspectChange(ar) },
                                label = { Text(ar.orientationLabelAr) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier.weight(1f).testTag("aspect_chip_${ar.id}"),
                            )
                        }
                    }

                    // Crisp Gemini Voice preset selector
                    Text("صوت جميني الصافي (Gemini HD)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(com.example.audio.GeminiVoicePreset.entries, key = { it.id }) { preset ->
                            FilterChip(
                                selected = selectedGeminiVoice == preset,
                                onClick = { onSelectGeminiVoice(preset) },
                                label = { Text("${preset.labelAr} (${preset.toneAr})") },
                                modifier = Modifier.testTag("gemini_voice_${preset.id}"),
                            )
                        }
                    }

                    // Language
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppLanguage.entries) { lang ->
                            FilterChip(selected = language == lang, onClick = { onLanguageChange(lang) }, label = { Text(lang.label) })
                        }
                    }

                    // Board themes
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BoardTheme.entries) { theme ->
                            val selected = theme == selectedTheme
                            val swatch = when (theme) {
                                BoardTheme.WHITEBOARD -> Color(0xFFFBF8F1)
                                BoardTheme.CHALKBOARD -> ChalkboardGreen
                                BoardTheme.NOTEBOOK -> Color(0xFFFFFEFA)
                                BoardTheme.BLUEPRINT -> BlueprintNavy
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { onThemeChange(theme) },
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(swatch))
                                    Text(theme.labelAr, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    // Hand style + font
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(HandStyle.entries) { h ->
                            FilterChip(selected = handStyle == h, onClick = { onHandChange(h) }, label = { Text(h.labelAr) })
                        }
                        items(BoardFontStyle.entries) { f ->
                            FilterChip(selected = selectedFont == f, onClick = { onFontChange(f) }, label = { Text(f.labelAr) })
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("عدد المشاهد المقترح", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3, 4, 5, 6).forEach { count ->
                                FilterChip(
                                    selected = targetScenes == count,
                                    onClick = { onTargetScenesChange(count) },
                                    label = { Text("$count") },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary),
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                            Text("تشغيل التعليق الصوتي التلقائي", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = enableVoice, onCheckedChange = onEnableVoiceChange)
                    }
                }
            }

            CreateSectionHeading(
                number = "06",
                title = "راجع ثم أنشئ",
                description = "أنشئ المشروع بمساعدة الذكاء الاصطناعي أو قسّم نصك محلياً دون توليد.",
            )

            AnimatedVisibility(visible = generationState is GenerationState.Generating) {
                val st = generationState as? GenerationState.Generating
                if (st != null) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(st.statusText, style = MaterialTheme.typography.titleSmall)
                                if (st.streamedPreview.isNotBlank()) Text(st.streamedPreview, style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(onClick = onCancelGeneration) { Text("إلغاء") }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = generationState is GenerationState.Error) {
                val err = generationState as? GenerationState.Error
                if (err != null) {
                    Surface(color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(err.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Button(
                onClick = onGenerateAi,
                enabled = !isGenerating && contentProfile.aiAssistanceMode != AiAssistanceMode.OFF,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("generate_ai_button"),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isGenerating) "جاري البناء..." else "إنشاء مشروع قابل للتعديل بالذكاء", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = onSplitManual,
                enabled = !isGenerating,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("split_manual_button"),
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("تقسيم فوري لنصّي كما هو")
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun CreateSectionHeading(number: String, title: String, description: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 2.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(
                modifier = Modifier.size(34.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    number,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

