package com.example.presentation

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PresentToAll
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PresentationStudioScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember(context) { PresentationRepository(context) }
    val scope = rememberCoroutineScope()
    var decks by remember { mutableStateOf<List<PresentationDeck>>(emptyList()) }
    var deck by remember { mutableStateOf(PresentationDeck()) }
    var selectedSlideId by remember { mutableStateOf(deck.slides.first().id) }
    var selectedObjectId by remember { mutableStateOf<String?>(null) }
    var isLoaded by remember { mutableStateOf(false) }
    var isPresenting by remember { mutableStateOf(false) }
    var showDecks by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }
    var importAsBackground by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("مساحة العروض التقديمية جاهزة") }
    val currentSlideIndex = deck.slides.indexOfFirst { it.id == selectedSlideId }.coerceAtLeast(0)
    val slide = deck.slides.getOrElse(currentSlideIndex) { deck.slides.first() }
    val selectedObject = slide.objects.firstOrNull { it.id == selectedObjectId }

    fun updateDeck(updated: PresentationDeck) {
        val localUpdate = updated.copy(updatedAtMillis = System.currentTimeMillis())
        deck = localUpdate
        decks = decks.filterNot { it.id == localUpdate.id } + localUpdate
    }

    fun insertTemplate(template: SlideTemplate) {
        val created = SlideTemplateFactory.create(template, deck.slides.size + 1)
        val nextSlides = deck.slides.toMutableList().apply { add(currentSlideIndex + 1, created) }
        updateDeck(deck.copy(slides = nextSlides))
        selectedSlideId = created.id
        selectedObjectId = null
        showTemplates = false
        status = "تم إنشاء شريحة من القالب المحدد"
    }

    fun updateSlide(updated: PresentationSlide) {
        updateDeck(deck.copy(slides = deck.slides.mapIndexed { index, item ->
            if (index == currentSlideIndex) updated else item
        }))
    }

    fun updateObject(updated: SlideObject) {
        updateSlide(slide.copy(objects = slide.objects.map { if (it.id == updated.id) updated else it }))
    }

    val importPptx = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val importedId = java.util.UUID.randomUUID().toString()
                    val imported = withContext(Dispatchers.IO) {
                        val temp = File(context.cacheDir, "import_${System.currentTimeMillis()}.pptx")
                        context.contentResolver.openInputStream(uri)?.use { source ->
                            FileOutputStream(temp).use { output -> source.copyTo(output) }
                        } ?: throw IllegalStateException("تعذر فتح ملف PowerPoint.")
                        try {
                            PptxPackageReader.read(temp, repository.deckFolder(importedId), importedId)
                        } finally {
                            temp.delete()
                        }
                    }
                    deck = repository.save(imported)
                    decks = repository.listDecks()
                    selectedSlideId = deck.slides.first().id
                    selectedObjectId = null
                    status = "تم استيراد ${deck.slides.size} شريحة. راجع العناصر بعد الاستيراد."
                }.onFailure {
                    status = "تعذر استيراد العرض: ${it.localizedMessage ?: "ملف غير مدعوم"}"
                }
            }
        }
    }
    val exportPptx = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.presentationml.presentation")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val temp = withContext(Dispatchers.IO) {
                        val file = File(context.cacheDir, "presentation_${deck.id}.pptx")
                        PptxPackageWriter.write(deck, file)
                        file
                    }
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        temp.inputStream().use { input -> input.copyTo(out) }
                    } ?: throw IllegalStateException("تعذر إنشاء ملف PowerPoint في الموقع المختار.")
                    temp.delete()
                    status = "تم تصدير ملف PowerPoint: ${deck.title}"
                }.onFailure {
                    status = "فشل تصدير PowerPoint: ${it.localizedMessage ?: "خطأ غير معروف"}"
                }
            }
        }
    }
    val addImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val imagePath = withContext(Dispatchers.IO) { copyImageToDeck(context, repository, deck, uri) }
                    val nextZ = (slide.objects.maxOfOrNull { it.zOrder } ?: 0) + 1
                    if (importAsBackground) {
                        updateSlide(slide.copy(backgroundImagePath = imagePath))
                        selectedObjectId = null
                        status = "تم تعيين صورة خلفية للشريحة"
                        importAsBackground = false
                    } else {
                        val image = SlideObject(
                            kind = SlideObjectKind.IMAGE,
                            x = 2200, y = 1800, width = 5200, height = 4200,
                            imagePath = imagePath,
                            text = "صورة",
                            zOrder = nextZ,
                        )
                        updateSlide(slide.copy(objects = slide.objects + image))
                        selectedObjectId = image.id
                        status = "تمت إضافة الصورة إلى الشريحة"
                    }
                }.onFailure { status = "تعذر إدراج الصورة: ${it.localizedMessage ?: "تحقق من الملف"}" }
            }
        }
    }



    LaunchedEffect(Unit) {
        runCatching {
            val saved = repository.listDecks()
            decks = saved
            if (saved.isNotEmpty()) {
                deck = saved.first()
                selectedSlideId = saved.first().slides.first().id
            } else {
                deck = repository.save(deck)
                decks = listOf(deck)
            }
        }.onFailure { status = "تعذر تحميل العروض المحفوظة: ${it.localizedMessage}" }
        isLoaded = true
    }

    LaunchedEffect(deck, isLoaded) {
        if (isLoaded) {
            delay(400)
            runCatching {
                val saved = repository.save(deck)
                decks = decks.filterNot { it.id == saved.id } + saved
            }
        }
    }

    if (isPresenting) {
        Dialog(
            onDismissRequest = { isPresenting = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(color = Color(0xFF080D18), modifier = Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Center) {
                    SlidePreview(
                        slide = slide,
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        aspectRatio = deck.widthEmu.toFloat() / deck.heightEmu.toFloat(),
                        editable = false,
                        onSelectObject = {},
                        onMoveObject = { _, _, _ -> },
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = {
                            val target = (currentSlideIndex - 1).coerceAtLeast(0)
                            selectedSlideId = deck.slides[target].id
                        }, enabled = currentSlideIndex > 0) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null); Text("السابق")
                        }
                        Text("${currentSlideIndex + 1} / ${deck.slides.size}", color = Color.White)
                        TextButton(onClick = {
                            val target = (currentSlideIndex + 1).coerceAtMost(deck.slides.lastIndex)
                            selectedSlideId = deck.slides[target].id
                        }, enabled = currentSlideIndex < deck.slides.lastIndex) {
                            Text("التالي"); Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
                        }
                    }
                }
            }
        }
    }

    if (showDecks) {
        AlertDialog(
            onDismissRequest = { showDecks = false },
            title = { Text("العروض المحفوظة") },
            text = {
                Column(Modifier.height(320.dp).verticalScroll(rememberScrollState())) {
                    decks.forEach { item ->
                        TextButton(
                            onClick = {
                                deck = item
                                selectedSlideId = item.slides.first().id
                                selectedObjectId = null
                                showDecks = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(item.title, fontWeight = FontWeight.SemiBold)
                                Text("${item.slides.size} شريحة", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDecks = false }) { Text("إغلاق") } },
        )
    }

    if (showTemplates) {
        AlertDialog(
            onDismissRequest = { showTemplates = false },
            title = { Text("قوالب الشرائح الجاهزة") },
            text = {
                Column(
                    Modifier.height(340.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SlideTemplate.entries.forEach { template ->
                        TextButton(
                            onClick = { insertTemplate(template) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(template.labelAr, fontWeight = FontWeight.SemiBold)
                                Text(
                                    when (template) {
                                        SlideTemplate.BLANK -> "لوحة فارغة بالكامل"
                                        SlideTemplate.TITLE -> "عنوان رئيسي وعنوان فرعي"
                                        SlideTemplate.TITLE_CONTENT -> "عنوان ومساحة للمحتوى"
                                        SlideTemplate.TWO_COLUMNS -> "مساحتان متوازيتان للمقارنة"
                                        SlideTemplate.SECTION -> "فاصل لبدء قسم جديد"
                                        SlideTemplate.IMAGE_CAPTION -> "صورة مع عنوان وشرح"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTemplates = false }) { Text("إغلاق") } },
        )
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("العروض التقديمية", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("محرر شرائح متوافق مع PowerPoint", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { showDecks = true }) { Icon(Icons.Rounded.FolderOpen, "العروض المحفوظة") }
            IconButton(onClick = { importPptx.launch(arrayOf("application/vnd.openxmlformats-officedocument.presentationml.presentation", "application/vnd.ms-powerpoint")) }) {
                Icon(Icons.Rounded.Download, "استيراد PPTX")
            }
            IconButton(onClick = { exportPptx.launch(deck.title.ifBlank { "presentation" } + ".pptx") }) {
                Icon(Icons.Rounded.Save, "تصدير PPTX")
            }
            IconButton(onClick = { isPresenting = true }) { Icon(Icons.Rounded.PresentToAll, "عرض الشرائح") }
        }

        PresentationSectionHeading(
            title = "بيانات العرض",
            description = "اكتب اسماً واضحاً يسهل العثور على العرض عند فتح العروض المحفوظة.",
        )
        OutlinedTextField(
            value = deck.title,
            onValueChange = { updateDeck(deck.copy(title = it)) },
            label = { Text("اسم العرض") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        PresentationSectionHeading(
            title = "إدارة العرض والشرائح",
            description = "أنشئ عرضاً جديداً، أو كرر الشريحة الحالية، أو احذفها عند الحاجة.",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            FilledTonalButton(onClick = {
                val newDeck = PresentationDeck(title = "عرض جديد")
                updateDeck(newDeck)
                selectedSlideId = newDeck.slides.first().id
                selectedObjectId = null
            }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(4.dp)); Text("عرض جديد")
            }
            OutlinedButton(onClick = {
                val copy = slide.copy(id = java.util.UUID.randomUUID().toString(), title = slide.title + " (نسخة)")
                val next = deck.slides.toMutableList().apply { add(currentSlideIndex + 1, copy) }
                updateDeck(deck.copy(slides = next))
                selectedSlideId = copy.id
                selectedObjectId = null
            }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.ViewCarousel, null); Text("تكرار الشريحة")
            }
            OutlinedButton(onClick = {
                if (deck.slides.size > 1) {
                    val next = deck.slides.filterNot { it.id == slide.id }
                    updateDeck(deck.copy(slides = next))
                    selectedSlideId = next[(currentSlideIndex - 1).coerceAtLeast(0)].id
                    selectedObjectId = null
                }
            }, enabled = deck.slides.size > 1) {
                Icon(Icons.Rounded.DeleteOutline, null)
            }
        }

        FilledTonalButton(
            onClick = {
                val next = PresentationSlide(title = "الشريحة ${deck.slides.size + 1}")
                updateDeck(deck.copy(slides = deck.slides + next))
                selectedSlideId = next.id
                selectedObjectId = null
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.Add, null)
            Spacer(Modifier.width(6.dp))
            Text("إضافة شريحة")
        }

        PresentationSectionHeading(
            title = "إدراج المحتوى والخلفيات",
            description = "أضف صورة داخل الشريحة أو استخدمها خلفية كاملة.",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                importAsBackground = false
                addImage.launch("image/*")
            }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.AddPhotoAlternate, null); Text("إدراج صورة")
            }
            OutlinedButton(onClick = {
                importAsBackground = true
                addImage.launch("image/*")
            }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.AddPhotoAlternate, null); Text("استبدال الخلفية")
            }
        }

        PresentationSectionHeading(
            title = "قالب وأبعاد العرض",
            description = "اختر قالباً جاهزاً ونسبة أبعاد تناسب شاشة العرض أو الفيديو.",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { showTemplates = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Description, null)
                Text("قوالب الشرائح")
            }
            FilterChip(
                selected = deck.widthEmu.toFloat() / deck.heightEmu.toFloat() > 1.6f,
                onClick = { updateDeck(deck.copy(widthEmu = 12_192_000L, heightEmu = 6_858_000L)) },
                label = { Text("16:9") },
            )
            FilterChip(
                selected = kotlin.math.abs(deck.widthEmu.toFloat() / deck.heightEmu.toFloat() - 4f / 3f) < 0.05f,
                onClick = { updateDeck(deck.copy(widthEmu = 9_144_000L, heightEmu = 6_858_000L)) },
                label = { Text("4:3") },
            )
            FilterChip(
                selected = kotlin.math.abs(deck.widthEmu.toFloat() / deck.heightEmu.toFloat() - 1f) < 0.05f,
                onClick = { updateDeck(deck.copy(widthEmu = 9_144_000L, heightEmu = 9_144_000L)) },
                label = { Text("1:1") },
            )
        }

        PresentationSectionHeading(
            title = "مخطط الشرائح",
            description = "اختر شريحة للانتقال إليها، ثم غيّر ترتيبها بالسابق أو التالي.",
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(deck.slides, key = { _, item -> item.id }) { index, item ->
                Card(
                    onClick = { selectedSlideId = item.id; selectedObjectId = null },
                    border = BorderStroke(
                        if (item.id == selectedSlideId) 2.dp else 1.dp,
                        if (item.id == selectedSlideId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    colors = CardDefaults.cardColors(containerColor = Color(item.backgroundColor.toInt())),
                    modifier = Modifier.width(112.dp).height(78.dp),
                ) {
                    Box(Modifier.fillMaxSize().padding(5.dp)) {
                        Text(
                            item.objects.firstOrNull { it.text.isNotBlank() }?.text ?: item.title,
                            maxLines = 2,
                            fontSize = 10.sp,
                            color = Color(0xFF111827),
                        )
                        Text("${index + 1}", modifier = Modifier.align(Alignment.BottomEnd), fontSize = 9.sp, color = Color(0xFF64748B))
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = {
                    val target = currentSlideIndex - 1
                    if (target >= 0) {
                        val next = deck.slides.toMutableList()
                        val selected = next.removeAt(currentSlideIndex)
                        next.add(target, selected)
                        updateDeck(deck.copy(slides = next))
                    }
                },
                enabled = currentSlideIndex > 0,
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null)
                Text("تحريك إلى اليسار")
            }
            TextButton(
                onClick = {
                    val target = currentSlideIndex + 1
                    if (target < deck.slides.size) {
                        val next = deck.slides.toMutableList()
                        val selected = next.removeAt(currentSlideIndex)
                        next.add(target, selected)
                        updateDeck(deck.copy(slides = next))
                    }
                },
                enabled = currentSlideIndex < deck.slides.lastIndex,
            ) {
                Text("تحريك إلى اليمين")
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
            }
        }

        PresentationSectionHeading(
            title = "مساحة تحرير الشريحة ${currentSlideIndex + 1}",
            description = "اسحب العناصر لتغيير مواضعها، واضغط على عنصر لتحديده وتعديل خصائصه.",
        )
        SlidePreview(
            slide = slide,
            modifier = Modifier.fillMaxWidth(),
            aspectRatio = deck.widthEmu.toFloat() / deck.heightEmu.toFloat(),
            editable = true,
            selectedObjectId = selectedObjectId,
            onSelectObject = { selectedObjectId = it },
            onMoveObject = { id, dx, dy ->
                val item = slide.objects.firstOrNull { it.id == id } ?: return@SlidePreview
                updateObject(item.copy(
                    x = (item.x + dx).coerceIn(0, 10_000 - item.width),
                    y = (item.y + dy).coerceIn(0, 10_000 - item.height),
                ))
            },
        )

        PresentationSectionHeading(
            title = "إضافة عناصر إلى الشريحة",
            description = "أدرج نصوصاً وأشكالاً وجداول ورسومًا بيانية قابلة للتحرير.",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalButton(onClick = {
                val item = SlideObject(
                    kind = SlideObjectKind.TEXT,
                    x = 800, y = 700, width = 8200, height = 1500,
                    text = "انقر لتحرير النص",
                    fontSizePt = 28f, bold = true, zOrder = (slide.objects.maxOfOrNull { it.zOrder } ?: 0) + 1,
                )
                updateSlide(slide.copy(objects = slide.objects + item))
                selectedObjectId = item.id
            }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.TextFields, null); Text("مربع نص")
            }
            FilledTonalButton(onClick = {
                val item = SlideObject(
                    kind = SlideObjectKind.RECTANGLE,
                    x = 1800, y = 2200, width = 2500, height = 1700,
                    fillColor = 0xFFDBEAFE, lineColor = 0xFF2563EB,
                    zOrder = (slide.objects.maxOfOrNull { it.zOrder } ?: 0) + 1,
                )
                updateSlide(slide.copy(objects = slide.objects + item))
                selectedObjectId = item.id
            }, modifier = Modifier.weight(1f)) { Text("مستطيل") }
            FilledTonalButton(onClick = {
                val item = SlideObject(
                    kind = SlideObjectKind.ELLIPSE,
                    x = 4500, y = 2200, width = 1800, height = 1800,
                    fillColor = 0xFFDCFCE7, lineColor = 0xFF16A34A,
                    zOrder = (slide.objects.maxOfOrNull { it.zOrder } ?: 0) + 1,
                )
                updateSlide(slide.copy(objects = slide.objects + item))
                selectedObjectId = item.id
            }, modifier = Modifier.weight(1f)) { Text("دائرة") }
        }
        FilledTonalButton(
            onClick = {
                val table = SlideObject(
                    kind = SlideObjectKind.TABLE,
                    x = 700, y = 1800, width = 8600, height = 5200,
                    tableCells = listOf(
                        listOf("العنوان", "القيمة", "ملاحظات"),
                        listOf("الصف الأول", "بيانات", ""),
                        listOf("الصف الثاني", "بيانات", ""),
                    ),
                    zOrder = (slide.objects.maxOfOrNull { it.zOrder } ?: 0) + 1,
                )
                updateSlide(slide.copy(objects = slide.objects + table))
                selectedObjectId = table.id
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("إدراج جدول قابل للتحرير")
        }
        FilledTonalButton(
            onClick = {
                val chart = SlideObject(
                    kind = SlideObjectKind.CHART,
                    x = 800, y = 1500, width = 8400, height = 6500,
                    text = "نتائج ومقارنة",
                    chartType = "column",
                    chartLabels = listOf("يناير", "فبراير", "مارس", "أبريل"),
                    chartValues = listOf(12f, 18f, 15f, 24f),
                    zOrder = (slide.objects.maxOfOrNull { it.zOrder } ?: 0) + 1,
                )
                updateSlide(slide.copy(objects = slide.objects + chart))
                selectedObjectId = chart.id
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("إدراج رسم بياني قابل للتحرير")
        }

        if (selectedObject != null) {
            Divider()
            PresentationSectionHeading(
                title = "خصائص العنصر المحدد",
                description = "عدّل المحتوى والمظهر، أو غيّر ترتيب العنصر واحذفه.",
            )
            if (selectedObject.kind == SlideObjectKind.TABLE) {
                Text("محتويات الجدول — استخدم Tab للفصل بين الأعمدة وسطر جديد لكل صف.", style = MaterialTheme.typography.bodySmall)
                val tableText = selectedObject.tableCells.joinToString("\n") { row -> row.joinToString("\t") }
                OutlinedTextField(
                    value = tableText,
                    onValueChange = { raw ->
                        val cells = raw.lineSequence().take(40)
                            .map { line -> line.split('\t').take(16) }
                            .toList()
                        updateObject(selectedObject.copy(tableCells = cells))
                    },
                    label = { Text("خلايا الجدول") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (selectedObject.kind == SlideObjectKind.CHART) {
                Text("بيانات الرسم البياني", style = MaterialTheme.typography.labelLarge)
                Text("اكتب فئة ثم قيمة رقمية، وافصل بينهما بعلامة Tab. كل سطر يمثل نقطة بيانات.")
                val chartText = selectedObject.chartLabels.zip(selectedObject.chartValues)
                    .joinToString("\n") { (label, value) -> "$label\t$value" }
                OutlinedTextField(
                    value = chartText,
                    onValueChange = { raw ->
                        val pairs = raw.lineSequence().take(40).map { line ->
                            val cells = line.split('\t', limit = 2)
                            (cells.firstOrNull().orEmpty()) to (cells.getOrNull(1)?.toFloatOrNull() ?: 0f)
                        }.filter { it.first.isNotBlank() }.toList()
                        updateObject(selectedObject.copy(
                            chartLabels = pairs.map { it.first },
                            chartValues = pairs.map { it.second },
                        ))
                    },
                    label = { Text("الفئات والقيم") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedObject.chartType == "column",
                        onClick = { updateObject(selectedObject.copy(chartType = "column")) },
                        label = { Text("أعمدة") },
                    )
                    FilterChip(
                        selected = selectedObject.chartType == "line",
                        onClick = { updateObject(selectedObject.copy(chartType = "line")) },
                        label = { Text("خطي") },
                    )
                }
            }
            if (selectedObject.kind == SlideObjectKind.IMAGE) {
                Text("قص الصورة", style = MaterialTheme.typography.labelLarge)
                Text("يمين الصورة: ${selectedObject.cropLeft}%")
                Slider(
                    value = selectedObject.cropLeft.toFloat(),
                    onValueChange = { value ->
                        val maximum = (90 - selectedObject.cropRight).coerceAtLeast(0)
                        updateObject(selectedObject.copy(cropLeft = value.toInt().coerceIn(0, maximum)))
                    },
                    valueRange = 0f..45f,
                )
                Text("يسار الصورة: ${selectedObject.cropRight}%")
                Slider(
                    value = selectedObject.cropRight.toFloat(),
                    onValueChange = { value ->
                        val maximum = (90 - selectedObject.cropLeft).coerceAtLeast(0)
                        updateObject(selectedObject.copy(cropRight = value.toInt().coerceIn(0, maximum)))
                    },
                    valueRange = 0f..45f,
                )
                Text("أعلى الصورة: ${selectedObject.cropTop}%")
                Slider(
                    value = selectedObject.cropTop.toFloat(),
                    onValueChange = { value ->
                        val maximum = (90 - selectedObject.cropBottom).coerceAtLeast(0)
                        updateObject(selectedObject.copy(cropTop = value.toInt().coerceIn(0, maximum)))
                    },
                    valueRange = 0f..45f,
                )
                Text("أسفل الصورة: ${selectedObject.cropBottom}%")
                Slider(
                    value = selectedObject.cropBottom.toFloat(),
                    onValueChange = { value ->
                        val maximum = (90 - selectedObject.cropTop).coerceAtLeast(0)
                        updateObject(selectedObject.copy(cropBottom = value.toInt().coerceIn(0, maximum)))
                    },
                    valueRange = 0f..45f,
                )
                TextButton(onClick = {
                    updateObject(selectedObject.copy(cropLeft = 0, cropTop = 0, cropRight = 0, cropBottom = 0))
                }) { Text("إعادة تعيين القص") }
            }
            if (selectedObject.kind == SlideObjectKind.TEXT || selectedObject.text.isNotBlank()) {
                OutlinedTextField(
                    value = selectedObject.text,
                    onValueChange = { updateObject(selectedObject.copy(text = it)) },
                    label = { Text("النص") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("حجم الخط: ${selectedObject.fontSizePt.toInt()} نقطة")
                Slider(
                    value = selectedObject.fontSizePt,
                    onValueChange = { updateObject(selectedObject.copy(fontSizePt = it)) },
                    valueRange = 8f..72f,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selectedObject.align == "left", { updateObject(selectedObject.copy(align = "left")) }, label = { Text("يسار") })
                    FilterChip(selectedObject.align == "center", { updateObject(selectedObject.copy(align = "center")) }, label = { Text("توسيط") })
                    FilterChip(selectedObject.align == "right", { updateObject(selectedObject.copy(align = "right")) }, label = { Text("يمين") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selectedObject.bold, { updateObject(selectedObject.copy(bold = !selectedObject.bold)) }, label = { Text("عريض") })
                    FilterChip(selectedObject.italic, { updateObject(selectedObject.copy(italic = !selectedObject.italic)) }, label = { Text("مائل") })
                    FilterChip(selectedObject.underline, { updateObject(selectedObject.copy(underline = !selectedObject.underline)) }, label = { Text("تحته خط") })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = {
                    val order = (slide.objects.maxOfOrNull { it.zOrder } ?: 0) + 1
                    updateObject(selectedObject.copy(zOrder = order))
                }) { Text("إحضار للأمام") }
                TextButton(onClick = {
                    updateSlide(slide.copy(objects = slide.objects.filterNot { it.id == selectedObject.id }))
                    selectedObjectId = null
                }) { Text("حذف العنصر") }
            }
        }

        Divider()
        PresentationSectionHeading(
            title = "إعدادات التقديم",
            description = "أضف ملاحظات للمقدم واضبط الانتقال ولون خلفية الشريحة.",
        )
        Text("ملاحظات المتحدث", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = slide.notes,
            onValueChange = { updateSlide(slide.copy(notes = it)) },
            placeholder = { Text("اكتب ملاحظات تظهر للمقدم ولا تظهر على الشريحة...") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        Text("انتقال الشريحة", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SlideTransition.entries) { transition ->
                FilterChip(
                    selected = slide.transition == transition,
                    onClick = { updateSlide(slide.copy(transition = transition)) },
                    label = { Text(transition.labelAr) },
                )
            }
        }
        Text("لون الخلفية", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf(0xFFFFFFFFL, 0xFFF8FAFCL, 0xFF0F172AL, 0xFFDBEAFEL, 0xFFE0F2F1L, 0xFFFFF7EDL)) { color ->
                Surface(
                    color = Color(color.toInt()),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(34.dp).clickable { updateSlide(slide.copy(backgroundColor = color)) },
                ) {}
            }
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        Text(
            "التوافق الحالي: شرائح ونصوص وأشكال بسيطة وصور وخلفيات مسطحة. قد لا تنتقل بعض تأثيرات PowerPoint المعقدة أو SmartArt أو الجداول/الرسوم البيانية المتقدمة بالكامل بعد.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PresentationSectionHeading(
    title: String,
    description: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SlidePreview(
    slide: PresentationSlide,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 16f / 9f,
    editable: Boolean,
    selectedObjectId: String? = null,
    onSelectObject: (String?) -> Unit,
    onMoveObject: (String, Int, Int) -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier.aspectRatio(aspectRatio.coerceIn(0.5f, 2.4f))
            .clip(RoundedCornerShape(10.dp))
            .background(Color(slide.backgroundColor.toInt()))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
    ) {
        val slideWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) { maxWidth.toPx() }
        val slideHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) { maxHeight.toPx() }
        val backgroundBitmap = remember(slide.backgroundImagePath) {
            slide.backgroundImagePath.takeIf { it.isNotBlank() }?.let { path ->
                runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
            }
        }
        if (backgroundBitmap != null) {
            Image(backgroundBitmap, contentDescription = "خلفية الشريحة", modifier = Modifier.fillMaxSize())
        }
        slide.objects.sortedBy { it.zOrder }.forEach { item ->
            val left = maxWidth * (item.x / 10_000f)
            val top = maxHeight * (item.y / 10_000f)
            val width = (maxWidth * (item.width / 10_000f)).coerceAtLeast(10.dp)
            val height = (maxHeight * (item.height / 10_000f)).coerceAtLeast(10.dp)
            val selected = item.id == selectedObjectId
            val dragModifier = if (editable) {
                Modifier.pointerInput(item.id, slideWidthPx, slideHeightPx) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        onMoveObject(
                            item.id,
                            (drag.x / slideWidthPx.coerceAtLeast(1f) * 10_000).toInt(),
                            (drag.y / slideHeightPx.coerceAtLeast(1f) * 10_000).toInt(),
                        )
                    }
                }
            } else Modifier
            Box(
                modifier = Modifier.offset(x = left, y = top).width(width).height(height)
                    .zIndex(item.zOrder.toFloat())
                    .then(dragModifier)
                    .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary) else Modifier)
                    .clickable(enabled = editable) { onSelectObject(item.id) },
            ) {
                when (item.kind) {
                    SlideObjectKind.IMAGE -> {
                        val bitmap = remember(item.imagePath) {
                            runCatching { BitmapFactory.decodeFile(item.imagePath) }.getOrNull()
                        }
                        if (bitmap != null) {
                            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                val left = (bitmap.width * item.cropLeft.coerceIn(0, 90) / 100f).toInt()
                                val top = (bitmap.height * item.cropTop.coerceIn(0, 90) / 100f).toInt()
                                val right = (bitmap.width * (100 - item.cropRight.coerceIn(0, 90)) / 100f).toInt().coerceAtLeast(left + 1)
                                val bottom = (bitmap.height * (100 - item.cropBottom.coerceIn(0, 90)) / 100f).toInt().coerceAtLeast(top + 1)
                                drawContext.canvas.nativeCanvas.drawBitmap(
                                    bitmap,
                                    Rect(left, top, right.coerceAtMost(bitmap.width), bottom.coerceAtMost(bitmap.height)),
                                    RectF(0f, 0f, size.width, size.height),
                                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
                                )
                            }
                        } else {
                            Surface(color = Color(0xFFE2E8F0), modifier = Modifier.fillMaxSize()) {
                                Text("صورة غير متاحة", textAlign = TextAlign.Center, fontSize = 10.sp)
                            }
                        }
                    }
                    SlideObjectKind.RECTANGLE -> Surface(
                        color = Color(item.fillColor.toInt()),
                        shape = RoundedCornerShape(2.dp),
                        border = BorderStroke(1.dp, Color(item.lineColor.toInt())),
                        modifier = Modifier.fillMaxSize(),
                    ) { if (item.text.isNotBlank()) Text(item.text, modifier = Modifier.padding(4.dp)) }
                    SlideObjectKind.ELLIPSE -> Surface(
                        color = Color(item.fillColor.toInt()),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color(item.lineColor.toInt())),
                        modifier = Modifier.fillMaxSize(),
                    ) { if (item.text.isNotBlank()) Text(item.text, modifier = Modifier.padding(4.dp)) }
                    SlideObjectKind.CHART -> {
                        val labels = item.chartLabels
                        val values = item.chartValues
                        val maxValue = (values.maxOfOrNull { kotlin.math.abs(it) } ?: 1f).coerceAtLeast(1f)
                        Column(
                            Modifier.fillMaxSize().background(Color.White).padding(5.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(item.text.ifBlank { "رسم بياني" }, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1F2937))
                            Row(
                                Modifier.fillMaxWidth().weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                labels.zip(values).forEach { (label, value) ->
                                    Column(
                                        Modifier.weight(1f).fillMaxHeight(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom,
                                    ) {
                                        Text(value.toString(), fontSize = 7.sp, color = Color(0xFF334155), maxLines = 1)
                                        Box(
                                            Modifier.fillMaxWidth(0.55f)
                                                .height((height * (kotlin.math.abs(value) / maxValue) * 0.72f).coerceAtLeast(3.dp))
                                                .background(Color(0xFF2563EB), RoundedCornerShape(2.dp)),
                                        )
                                        Text(label, fontSize = 7.sp, color = Color(0xFF475569), maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                    SlideObjectKind.TABLE -> {
                        val rows = item.tableCells.ifEmpty { listOf(listOf("العنوان", "القيمة"), listOf("", "")) }
                        val columns = rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
                        Column(
                            Modifier.fillMaxSize().border(1.dp, Color(0xFF64748B)),
                        ) {
                            rows.forEach { row ->
                                Row(Modifier.weight(1f).fillMaxWidth()) {
                                    repeat(columns) { column ->
                                        Box(
                                            Modifier.weight(1f).fillMaxHeight()
                                                .border(0.5.dp, Color(0xFF94A3B8))
                                                .padding(2.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                row.getOrNull(column).orEmpty(),
                                                color = Color(0xFF1F2937),
                                                fontSize = 9.sp,
                                                textAlign = TextAlign.Center,
                                                maxLines = 3,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    SlideObjectKind.LINE -> androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        drawLine(Color(item.lineColor.toInt()), androidx.compose.ui.geometry.Offset.Zero,
                            androidx.compose.ui.geometry.Offset(size.width, size.height), strokeWidth = item.lineWidthPt.dp.toPx())
                    }
                    SlideObjectKind.TEXT -> Box(
                        Modifier.fillMaxSize().padding(2.dp),
                        contentAlignment = when (item.align) {
                            "center" -> Alignment.Center
                            "right" -> Alignment.CenterEnd
                            else -> Alignment.CenterStart
                        },
                    ) {
                        Text(
                            item.text,
                            color = Color(item.textColor.toInt()),
                            fontSize = (item.fontSizePt * 1.15f).sp,
                            fontWeight = if (item.bold) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (item.italic) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
                            textAlign = when (item.align) {
                                "center" -> TextAlign.Center
                                "right" -> TextAlign.End
                                else -> TextAlign.Start
                            },
                            lineHeight = (item.fontSizePt * 1.35f).sp,
                        )
                    }
                }
            }
        }
    }
}

private suspend fun copyImageToDeck(
    context: android.content.Context,
    repository: PresentationRepository,
    deck: PresentationDeck,
    uri: Uri,
): String = withContext(Dispatchers.IO) {
    val folder = repository.deckFolder(deck.id)
    val file = File(folder, "image_${System.currentTimeMillis()}.png")
    val bitmap = context.contentResolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input)
    } ?: throw IllegalArgumentException("تعذر فك ترميز الصورة.")
    try {
        FileOutputStream(file).use { output ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) { "تعذر حفظ الصورة." }
        }
    } finally {
        bitmap.recycle()
    }
    file.absolutePath
}
