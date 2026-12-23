package com.example.ui.screens

import android.graphics.Bitmap
import android.text.Html
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.os.SystemClock
import android.util.Base64
import android.view.View
import com.example.drawing.EducationDrawingRasterizer
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.education.EducationDomainUniverseRepository
import com.example.education.EducationDomainDrawingRepository
import com.example.education.EducationSpecialtyDrawingRepository
import com.example.education.EducationUniverseTrack
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Composable
fun DomainUniverseCatalogDialog(
    repository: EducationDomainUniverseRepository,
    onDismiss: () -> Unit,
    onInsertTrack: (EducationUniverseTrack) -> Unit,
    onInsertDrawing: (EducationUniverseTrack, Int, ByteArray) -> Unit,
) {
    var totalCount by remember { mutableIntStateOf(0) }
    var records by remember { mutableStateOf<List<EducationUniverseTrack>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var selectedGroupId by remember { mutableStateOf<String?>(null) }
    var selectedAudienceId by remember { mutableStateOf<String?>(null) }
    var selectedContextId by remember { mutableStateOf<String?>(null) }
    var selectedProficiencyId by remember { mutableStateOf<String?>(null) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var copied by remember { mutableStateOf(false) }
    var hasMore by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var drawingBusy by remember { mutableStateOf(false) }
    var drawingMessage by remember { mutableStateOf<String?>(null) }
    var pendingDrawingTrack by remember { mutableStateOf<EducationUniverseTrack?>(null) }
    var pendingSpecialtyTrack by remember { mutableStateOf<EducationUniverseTrack?>(null) }
    var drawingPreviews by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var drawingPreviewTrack by remember { mutableStateOf<EducationUniverseTrack?>(null) }
    var selectedDrawingVariant by remember { mutableIntStateOf(1) }
    var showDrawingPreview by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val drawingRepository = remember(context) { EducationDomainDrawingRepository(context) }
    val specialtyDrawingRepository = remember(context) { EducationSpecialtyDrawingRepository(context) }
    val scope = rememberCoroutineScope()

    val mediaShardPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val track = pendingDrawingTrack
        if (uri == null) {
            drawingMessage = "لم يتم اختيار حزمة الرسومات."
            pendingDrawingTrack = null
        } else if (track != null) {
            scope.launch {
                drawingBusy = true
                drawingMessage = "يجري التحقق من الحزمة وقراءة رسومات المسار..."
                try {
                    val shard = drawingRepository.registerShard(uri, track.id)
                    drawingPreviews = drawingRepository.loadDrawings(track.id)
                    drawingPreviewTrack = track
                    selectedDrawingVariant = 1
                    showDrawingPreview = true
                    drawingMessage = "تم ربط الحزمة $shard بملفات هذا النطاق. ستُستخدم تلقائياً للمسارات الأخرى في الحزمة نفسها."
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    drawingMessage = failure.localizedMessage ?: "تعذر تحميل رسومات المسار."
                } finally {
                    drawingBusy = false
                    pendingDrawingTrack = null
                }
            }
        }
    }

    val specialtyPackPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val track = pendingSpecialtyTrack
        if (uri == null) {
            drawingMessage = "لم يتم اختيار حزمة رسومات التخصص."
            pendingSpecialtyTrack = null
        } else if (track != null) {
            scope.launch {
                drawingBusy = true
                drawingMessage = "يجري التحقق من حزمة التخصص وتحميل الرسومات المئة..."
                try {
                    specialtyDrawingRepository.registerLibrary(uri, track.anchorId)
                    drawingPreviews = specialtyDrawingRepository.loadDrawings(track.anchorId)
                    drawingPreviewTrack = track
                    selectedDrawingVariant = 1
                    showDrawingPreview = true
                    drawingMessage = "تم ربط 100 رسمة بالتخصص المرجعي " + track.anchorTitleAr + "."
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    drawingMessage = failure.localizedMessage ?: "تعذر تحميل حزمة رسومات التخصص."
                } finally {
                    drawingBusy = false
                    pendingSpecialtyTrack = null
                }
            }
        }
    }

    val forgetTrackDrawings: (EducationUniverseTrack) -> Unit = { track ->
        drawingRepository.forgetShard(track.id)
        drawingMessage = "تم إزالة ربط حزمة ${drawingRepository.shardFileName(track.id)}. ستحتاج إلى اختيارها مجدداً عند فتح رسومات مسار ضمن النطاق نفسه."
        drawingPreviews = emptyMap()
        drawingPreviewTrack = null
        showDrawingPreview = false
    }

    val openTrackDrawings: (EducationUniverseTrack) -> Unit = { track ->
        val storedUri = drawingRepository.savedShardUri(track.id)
        if (storedUri == null) {
            pendingDrawingTrack = track
            drawingMessage = "حدد ${drawingRepository.shardFileName(track.id)} (النطاق ${drawingRepository.shardRange(track.id)})."
            mediaShardPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
        } else {
            scope.launch {
                drawingBusy = true
                drawingMessage = "يجري تحميل الرسومات من الحزمة المحفوظة..."
                try {
                    drawingPreviews = drawingRepository.loadDrawings(track.id)
                    drawingPreviewTrack = track
                    selectedDrawingVariant = 1
                    showDrawingPreview = true
                    drawingMessage = "تم تحميل الرسومات من الحزمة المحفوظة."
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    drawingRepository.forgetShard(track.id)
                    drawingMessage = (failure.localizedMessage ?: "تعذر فتح الحزمة المحفوظة.") +
                        " أعد اختيار حزمة المسار."
                } finally {
                    drawingBusy = false
                }
            }
        }
    }

    val forgetSpecialtyDrawings: (EducationUniverseTrack) -> Unit = { track ->
        specialtyDrawingRepository.forgetLibrary()
        drawingMessage = "تم إزالة حزمة الرسومات الخاصة بالتخصص " + track.anchorTitleAr + "."
        drawingPreviews = emptyMap()
        drawingPreviewTrack = null
        showDrawingPreview = false
    }

    val openSpecialtyDrawings: (EducationUniverseTrack) -> Unit = { track ->
        if (specialtyDrawingRepository.savedLibraryUri() == null) {
            pendingSpecialtyTrack = track
            drawingMessage = "اختر ملف المكتبة الرئيسي specialty-drawing-library.zip مرة واحدة؛ سيقرأ التطبيق منه 100 رسمة خاصة بـ " +
                track.anchorTitleAr + " (" + track.anchorId + ")."
            specialtyPackPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
        } else {
            scope.launch {
                drawingBusy = true
                drawingMessage = "يجري تحميل 100 رسمة للتخصص..."
                try {
                    drawingPreviews = specialtyDrawingRepository.loadDrawings(track.anchorId)
                    drawingPreviewTrack = track
                    selectedDrawingVariant = 1
                    showDrawingPreview = true
                    drawingMessage = "تم تحميل 100 رسمة للتخصص من الحزمة المحفوظة."
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    drawingMessage = (failure.localizedMessage ?: "تعذر فتح رسومات التخصص.") +
                        " احتفظنا بربط المكتبة؛ تحقق من اكتمال إصدارها أو أعد ربط ملف مكتبة صحيح."
                } finally {
                    drawingBusy = false
                }
            }
        }
    }

    LaunchedEffect(repository) {
        try {
            totalCount = repository.count()
            records = repository.search("", limit = PAGE_SIZE)
            hasMore = records.size == PAGE_SIZE
            selectedId = records.firstOrNull()?.id
            error = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = failure.localizedMessage ?: "تعذر فتح فهرس المسارات المحلي."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(query, selectedGroupId, selectedAudienceId, selectedContextId, selectedProficiencyId) {
        loading = true
        hasMore = false
        delay(250)
        try {
            records = withContext(Dispatchers.IO) {
                repository.search(
                    query = query,
                    limit = PAGE_SIZE,
                    groupId = selectedGroupId,
                    audienceId = selectedAudienceId,
                    contextId = selectedContextId,
                    proficiencyId = selectedProficiencyId,
                )
            }
            hasMore = records.size == PAGE_SIZE
            if (selectedId == null || records.none { it.id == selectedId }) {
                selectedId = records.firstOrNull()?.id
            }
            copied = false
            error = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = failure.localizedMessage ?: "تعذر البحث في فهرس المسارات."
        } finally {
            loading = false
        }
    }

    val selected = records.firstOrNull { it.id == selectedId }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.97f).fillMaxHeight(0.94f).widthIn(max = 1100.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
        ) {
            Column(Modifier.fillMaxSize().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("موسوعة المسارات التعليمية", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold)
                        Text(
                            "فهرس محلي • ${"%,d".format(totalCount)} مسار • البحث يعمل دون اتصال",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "إغلاق")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("ابحث بالعربية أو الإنجليزية أو بمعرّف المسار") },
                    placeholder = { Text("مثال: الهندسة الكهربائية، Electrical Engineering، DOM-000001") },
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CatalogFilterMenu(
                        label = "المجموعة",
                        value = selectedGroupId,
                        options = GROUP_FILTERS,
                        onSelect = { selectedGroupId = it },
                    )
                    CatalogFilterMenu(
                        label = "الجمهور",
                        value = selectedAudienceId,
                        options = AUDIENCE_FILTERS,
                        onSelect = { selectedAudienceId = it },
                    )
                    CatalogFilterMenu(
                        label = "السياق",
                        value = selectedContextId,
                        options = CONTEXT_FILTERS,
                        onSelect = { selectedContextId = it },
                    )
                    CatalogFilterMenu(
                        label = "المستوى",
                        value = selectedProficiencyId,
                        options = PROFICIENCY_FILTERS,
                        onSelect = { selectedProficiencyId = it },
                    )
                    TextButton(
                        onClick = {
                            selectedGroupId = null
                            selectedAudienceId = null
                            selectedContextId = null
                            selectedProficiencyId = null
                        },
                    ) {
                        Text("مسح الفلاتر")
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    "${records.size} نتيجة معروضة من أصل ${"%,d".format(totalCount)} مسار في الصفحة الحالية؛ يمكن تضييق النتائج بالبحث والفلاتر.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                if (hasMore) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                loadingMore = true
                                try {
                                    val nextPage = withContext(Dispatchers.IO) {
                                        repository.search(
                                            query = query,
                                            limit = PAGE_SIZE,
                                            groupId = selectedGroupId,
                                            audienceId = selectedAudienceId,
                                            contextId = selectedContextId,
                                            proficiencyId = selectedProficiencyId,
                                            offset = records.size,
                                        )
                                    }
                                    val existingIds = records.mapTo(mutableSetOf()) { it.id }
                                    records = records + nextPage.filterNot { it.id in existingIds }
                                    hasMore = nextPage.size == PAGE_SIZE
                                    error = null
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (failure: Exception) {
                                    error = failure.localizedMessage ?: "تعذر تحميل بقية النتائج."
                                } finally {
                                    loadingMore = false
                                }
                            }
                        },
                        enabled = !loadingMore,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (loadingMore) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("جارٍ تحميل النتائج...")
                        } else {
                            Text("تحميل 50 مساراً إضافياً")
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }

                if (loading && records.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (records.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("لا توجد نتائج مطابقة.")
                    }
                } else {
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                        val compact = maxWidth < 600.dp
                        if (compact) {
                            Column(
                                Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                UniverseTrackList(
                                    records = records,
                                    selectedId = selectedId,
                                    onSelect = { selectedId = it; copied = false },
                                    modifier = Modifier.weight(0.9f).fillMaxWidth(),
                                )
                                Divider(
                                    modifier = Modifier.fillMaxWidth().height(1.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                                UniverseTrackDetails(
                                    selected = selected,
                                    copied = copied,
                                    onCopy = { card ->
                                        clipboard.setText(AnnotatedString(card))
                                        copied = true
                                    },
                                    onInsertTrack = onInsertTrack,
                                    onOpenDrawings = openTrackDrawings,
                                    onForgetDrawings = forgetTrackDrawings,
                                    hasSavedDrawingShard = selected?.let { drawingRepository.savedShardUri(it.id) != null } == true,
                                    onOpenSpecialtyDrawings = openSpecialtyDrawings,
                                    onForgetSpecialtyDrawings = forgetSpecialtyDrawings,
                                    hasSavedSpecialtyPack = selected?.let { specialtyDrawingRepository.savedLibraryUri() != null } == true,
                                    drawingBusy = drawingBusy,
                                    modifier = Modifier.weight(1.1f).fillMaxWidth(),
                                )
                            }
                        } else {
                            Row(
                                Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                UniverseTrackList(
                                    records = records,
                                    selectedId = selectedId,
                                    onSelect = { selectedId = it; copied = false },
                                    modifier = Modifier.weight(0.95f).fillMaxHeight(),
                                )
                                Divider(
                                    modifier = Modifier.fillMaxHeight().width(1.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                                UniverseTrackDetails(
                                    selected = selected,
                                    copied = copied,
                                    onCopy = { card ->
                                        clipboard.setText(AnnotatedString(card))
                                        copied = true
                                    },
                                    onInsertTrack = onInsertTrack,
                                    onOpenDrawings = openTrackDrawings,
                                    onForgetDrawings = forgetTrackDrawings,
                                    hasSavedDrawingShard = selected?.let { drawingRepository.savedShardUri(it.id) != null } == true,
                                    onOpenSpecialtyDrawings = openSpecialtyDrawings,
                                    onForgetSpecialtyDrawings = forgetSpecialtyDrawings,
                                    hasSavedSpecialtyPack = selected?.let { specialtyDrawingRepository.savedLibraryUri() != null } == true,
                                    drawingBusy = drawingBusy,
                                    modifier = Modifier.weight(1.15f).fillMaxHeight(),
                                )
                            }
                        }
                    }
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                drawingMessage?.let {
                    Text(
                        it,
                        color = if (drawingBusy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }

    if (showDrawingPreview && drawingPreviews.isNotEmpty()) {
        SvgDrawingPreviewDialog(
            title = (drawingPreviewTrack?.anchorTitleAr ?: "رسومات المسار") + " — " + drawingPreviews.size + " رسومات",
            drawings = drawingPreviews,
            selectedVariant = selectedDrawingVariant,
            onSelectVariant = { selectedDrawingVariant = it },
            onInsertDrawing = { variant, pngBytes ->
                drawingPreviewTrack?.let { track -> onInsertDrawing(track, variant, pngBytes) }
            },
            onDismiss = {
                showDrawingPreview = false
                drawingPreviewTrack = null
            },
        )
    }
}


@Composable
private fun UniverseTrackList(
    records: List<EducationUniverseTrack>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        items(records, key = { it.id }) { item ->
            val active = item.id == selectedId
            Card(
                onClick = { onSelect(item.id) },
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (active) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Column(Modifier.padding(9.dp)) {
                    Text(
                        item.titleAr,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 2,
                    )
                    Text(
                        item.id + " • " + item.groupTitleAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun UniverseTrackDetails(
    selected: EducationUniverseTrack?,
    copied: Boolean,
    onCopy: (String) -> Unit,
    onInsertTrack: (EducationUniverseTrack) -> Unit,
    onOpenDrawings: (EducationUniverseTrack) -> Unit,
    onForgetDrawings: (EducationUniverseTrack) -> Unit,
    hasSavedDrawingShard: Boolean,
    onOpenSpecialtyDrawings: (EducationUniverseTrack) -> Unit,
    onForgetSpecialtyDrawings: (EducationUniverseTrack) -> Unit,
    hasSavedSpecialtyPack: Boolean,
    drawingBusy: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (selected == null) {
            Text("اختر مساراً لعرض التفاصيل.")
        } else {
            Text(selected.titleAr, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold)
            Text(selected.titleEn, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(selected.id + " • " + selected.anchorId, style = MaterialTheme.typography.labelSmall)
            Text("التخصص المرجعي: " + selected.anchorTitleAr, fontWeight = FontWeight.SemiBold)
            Text("المجموعة: " + selected.groupTitleAr, style = MaterialTheme.typography.bodySmall)
            Text("الجمهور: " + selected.audienceTitleAr, style = MaterialTheme.typography.bodySmall)
            Text("السياق: " + selected.contextTitleAr, style = MaterialTheme.typography.bodySmall)
            Text("المستوى: " + selected.proficiencyTitleAr, style = MaterialTheme.typography.bodySmall)
            Text("المحاور التعليمية", fontWeight = FontWeight.Bold)
            selected.learningAxes.forEach { Text("• " + it, style = MaterialTheme.typography.bodySmall) }
            Text("أمثلة الرسومات المقترحة", fontWeight = FontWeight.Bold)
            selected.visualizationExamplesAr.forEach {
                Text("• " + it, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                selected.specialtyScopeNoteAr,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
            Button(
                onClick = {
                    val card = buildString {
                        appendLine("بطاقة مسار تعليمي مركب")
                        appendLine("العنوان: ${selected.titleAr}")
                        appendLine("English: ${selected.titleEn}")
                        appendLine("المعرّف: ${selected.id}")
                        appendLine("التخصص المرجعي: ${selected.anchorTitleAr} (${selected.anchorId})")
                        appendLine("المجموعة: ${selected.groupTitleAr} (${selected.groupId})")
                        appendLine("الجمهور: ${selected.audienceTitleAr} (${selected.audienceId})")
                        appendLine("السياق: ${selected.contextTitleAr} (${selected.contextId})")
                        appendLine("المستوى: ${selected.proficiencyTitleAr} (${selected.proficiencyId})")
                        appendLine("المحاور:")
                        selected.learningAxes.forEach { appendLine("- $it") }
                        appendLine("أنواع الرسومات المقترحة:")
                        selected.visualizationExamplesAr.forEach { appendLine("- $it") }
                        appendLine("ملف التوجيه البصري: ${selected.visualizationProfileId}")
                        appendLine("تنبيه: هذا مسار تعلم مركب وليس تخصصاً مستقلاً؛ وأمثلة الرسومات خطط إنتاج تحتاج إلى تنفيذ ومراجعة مختصين.")
                        appendLine(selected.specialtyScopeNoteAr)
                    }
                    onCopy(card)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (copied) "تم نسخ بطاقة المسار" else "نسخ بطاقة المسار لإعداد الدرس")
            }
            OutlinedButton(
                onClick = { onInsertTrack(selected) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("إدراج المسار مباشرة في نص الدرس")
            }
            if (hasSavedDrawingShard) {
                TextButton(
                    onClick = { onForgetDrawings(selected) },
                    enabled = !drawingBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("إزالة ربط حزمة الرسومات المحفوظة")
                }
            }
            if (hasSavedSpecialtyPack) {
                TextButton(
                    onClick = { onForgetSpecialtyDrawings(selected) },
                    enabled = !drawingBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("إزالة ربط مكتبة الرسومات الشاملة")
                }
            }
            OutlinedButton(
                onClick = { onOpenSpecialtyDrawings(selected) },
                enabled = !drawingBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (drawingBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("جارٍ تحميل رسومات التخصص...")
                } else {
                    Text("عرض رسومات التخصص (100) من المكتبة الشاملة")
                }
            }
            OutlinedButton(
                onClick = { onOpenDrawings(selected) },
                enabled = !drawingBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (drawingBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("جارٍ تحميل الرسومات...")
                } else {
                    Text("عرض الرسومات الفعلية للمسار (10 ملفات SVG)")
                }
            }
        }
    }
}


@Composable
private fun CatalogFilterMenu(
    label: String,
    value: String?,
    options: List<Pair<String, String>>,
    onSelect: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == value }?.second
    Box {
        FilterChip(
            selected = value != null,
            onClick = { expanded = true },
            label = { Text(selectedLabel ?: label, maxLines = 1) },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text("الكل") },
                onClick = {
                    onSelect(null)
                    expanded = false
                },
            )
            options.forEach { (id, title) ->
                DropdownMenuItem(
                    text = { Text(title) },
                    onClick = {
                        onSelect(id)
                        expanded = false
                    },
                )
            }
        }
    }
}

private val GROUP_FILTERS = listOf(
    "G01" to "الطب والعلوم الصحية",
    "G02" to "طب الأسنان والرعاية",
    "G03" to "العلوم الحيوية",
    "G04" to "الكيمياء والمواد",
    "G05" to "الفيزياء والرياضيات",
    "G06" to "الحوسبة والبرمجة",
    "G07" to "الذكاء والأمن الرقمي",
    "G08" to "الهندسة الكهربائية والإلكترونية",
    "G09" to "الهندسة الميكانيكية والصناعية",
    "G10" to "الهندسة المدنية والبيئية",
    "G11" to "العمارة والتصميم المكاني",
    "G12" to "الزراعة والغذاء",
    "G13" to "البيئة والأرض والفضاء",
    "G14" to "الأعمال والمال",
    "G15" to "القانون والسياسات",
    "G16" to "التعليم واللغات",
    "G17" to "الآداب والعلوم الإنسانية",
    "G18" to "الفنون والإعلام",
    "G19" to "الحرف والخدمات المهنية",
    "G20" to "النقل والرياضة والمهارات",
)

private val AUDIENCE_FILTERS = listOf(
    "school" to "طلاب المدارس",
    "university" to "طلاب الجامعات",
    "vocational" to "المتعلمون المهنيون",
    "professional" to "الممارسون المختصون",
    "educator" to "المعلمون والمدربون",
)

private val CONTEXT_FILTERS = listOf(
    "fundamentals" to "المفاهيم والأساسيات",
    "laboratory" to "التطبيقات المخبرية",
    "fieldwork" to "التطبيقات الميدانية",
    "design" to "التصميم والتخطيط",
    "maintenance" to "التشغيل والصيانة",
    "diagnostics" to "الفحص وتحليل المشكلات",
    "safety" to "السلامة وإدارة المخاطر",
    "quality" to "الجودة والتحقق",
    "research" to "البحث والتطوير",
    "management" to "الإدارة واتخاذ القرار",
)

private val PROFICIENCY_FILTERS = listOf(
    "intro" to "تمهيدي",
    "basic" to "أساسي",
    "intermediate" to "متوسط",
    "advanced" to "متقدم",
    "specialist" to "تخصصي",
    "practitioner" to "تطبيقي",
    "supervisor" to "إشرافي",
    "analyst" to "تحليلي",
    "designer" to "تصميمي",
    "researcher" to "بحثي",
)


private const val PAGE_SIZE = 50

private val SPECIALTY_DRAWING_TYPE_LABELS = mapOf(
    "labeled-diagram" to "رسم توضيحي مُعنون",
    "process-flow" to "مخطط تدفق",
    "concept-map" to "خريطة مفاهيم",
    "comparison-matrix" to "مصفوفة مقارنة",
    "timeline" to "خط زمني",
    "hierarchy-tree" to "شجرة هرمية",
    "cycle-diagram" to "مخطط دورة",
    "radial-map" to "خريطة شعاعية",
    "worked-example" to "مثال تطبيقي",
    "data-chart" to "مخطط بيانات",
)

private fun readSpecialtyDrawingMetadata(svg: String): JSONObject? {
    val encoded = Regex(
        pattern = "<metadata>(.*?)</metadata>",
        option = RegexOption.DOT_MATCHES_ALL,
    ).find(svg)?.groupValues?.getOrNull(1) ?: return null
    val decoded = Html.fromHtml(encoded, Html.FROM_HTML_MODE_LEGACY).toString()
    return runCatching { JSONObject(decoded) }.getOrNull()
}

private fun specialtyDrawingGradeLabel(code: String): String? = when (code) {
    "G01" -> "الصف الأول"
    "G02" -> "الصف الثاني"
    "G03" -> "الصف الثالث"
    "G04" -> "الصف الرابع"
    "G05" -> "الصف الخامس"
    "G06" -> "الصف السادس"
    "G07" -> "الصف السابع"
    "G08" -> "الصف الثامن"
    "G09" -> "الصف التاسع"
    "G10" -> "الصف العاشر"
    "G11" -> "الصف الحادي عشر"
    "G12" -> "الصف الثاني عشر"
    else -> null
}

private fun specialtyDrawingStageLabel(metadata: JSONObject?): String {
    if (metadata == null) return "مرحلة غير محددة"
    return when (metadata.optString("stageId")) {
        "early-childhood" -> "رياض الأطفال"
        "grades-01-03" -> "الصفوف 1–3"
        "grades-04-06" -> "الصفوف 4–6"
        "grades-07-09" -> "الصفوف 7–9"
        "grades-10-12" -> "الصفوف 10–12"
        "vocational-foundation" -> "التأسيس المهني"
        "technical-diploma" -> "المعاهد والدبلومات"
        "university-undergraduate" -> "الجامعة والكليات"
        "postgraduate-research" -> "الدراسات العليا"
        "professional-continuing" -> "التدريب المهني المستمر"
        else -> metadata.optString("stageTitleAr", "مرحلة غير محددة")
    }
}


@Composable
private fun SvgDrawingPreviewDialog(
    title: String,
    drawings: Map<Int, String>,
    selectedVariant: Int,
    onSelectVariant: (Int) -> Unit,
    onInsertDrawing: (Int, ByteArray) -> Unit,
    onDismiss: () -> Unit,
) {
    val selectedSvg = drawings[selectedVariant]
    val metadataByVariant = remember(drawings) {
        drawings.mapValues { (_, svg) -> readSpecialtyDrawingMetadata(svg) }
    }
    val selectedMetadata = metadataByVariant[selectedVariant]
    var selectedStageId by remember(drawings) { mutableStateOf<String?>(null) }
    var selectedDrawingType by remember(drawings) { mutableStateOf<String?>(null) }
    val stageFilters = remember(metadataByVariant) {
        val filters = linkedMapOf<String, String>()
        metadataByVariant.values.forEach metadataLoop@ { nullableMetadata ->
            val metadata = nullableMetadata ?: return@metadataLoop
            val stageId = metadata.optString("stageId").takeIf { it.isNotBlank() }
                ?: return@metadataLoop
            val stageTitle = specialtyDrawingStageLabel(metadata)
            filters.putIfAbsent("stage:$stageId", stageTitle)
            val gradeCodes = metadata.optJSONArray("gradeCodes")
            if (gradeCodes != null) {
                for (index in 0 until gradeCodes.length()) {
                    val code = gradeCodes.optString(index)
                    val gradeTitle = specialtyDrawingGradeLabel(code) ?: continue
                    filters.putIfAbsent("grade:$code", "$gradeTitle • ضمن $stageTitle")
                }
            }
        }
        filters.toList()
    }
    val drawingTypeFilters = remember(metadataByVariant) {
        metadataByVariant.values.mapNotNull { metadata ->
            val type = metadata?.optString("drawingType")?.takeIf {
                SPECIALTY_DRAWING_TYPE_LABELS.containsKey(it)
            } ?: return@mapNotNull null
            type
        }.distinct().mapNotNull { type ->
            SPECIALTY_DRAWING_TYPE_LABELS[type]?.let { title -> type to title }
        }
    }
    fun matchesStage(metadata: JSONObject?, filterId: String?): Boolean {
        if (filterId == null) return true
        return when {
            filterId.startsWith("grade:") -> {
                val gradeCode = filterId.removePrefix("grade:")
                val codes = metadata?.optJSONArray("gradeCodes")
                codes != null && (0 until codes.length()).any { codes.optString(it) == gradeCode }
            }
            else -> metadata?.optString("stageId") == filterId.removePrefix("stage:")
        }
    }
    var previewWebView by remember(selectedSvg) { mutableStateOf<WebView?>(null) }
    var insertError by remember(selectedSvg) { mutableStateOf<String?>(null) }
    var capturing by remember(selectedSvg) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val labels = if (drawings.size == EducationSpecialtyDrawingRepository.DRAWING_COUNT) {
        drawings.keys.sorted().map { variant ->
            val metadata = metadataByVariant[variant]
            val stage = specialtyDrawingStageLabel(metadata)
            val drawingType = metadata?.optString("drawingType")
                ?.let { SPECIALTY_DRAWING_TYPE_LABELS[it] }
                ?: "رسم " + variant.toString().padStart(3, '0')
            variant to ("${variant.toString().padStart(3, '0')} • $stage • $drawingType")
        }
    } else {
        listOf(
            1 to "رسم تخصصي مُعنون",
            2 to "تسلسل تدفق",
            3 to "خريطة مفاهيم",
            4 to "مصفوفة مقارنة",
            5 to "خط زمني",
            6 to "شجرة هرمية",
            7 to "دورة مترابطة",
            8 to "خريطة شعاعية",
            9 to "مثال تطبيقي",
            10 to "مخطط بيانات",
        )
    }
    val activeFilterId = selectedStageId
    val visibleLabels = labels.filter { (variant, _) ->
        val metadata = metadataByVariant[variant]
        val stageMatches = matchesStage(metadata, activeFilterId)
        val typeMatches = selectedDrawingType == null ||
            metadata?.optString("drawingType") == selectedDrawingType
        drawings.containsKey(variant) && stageMatches && typeMatches
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.98f).fillMaxHeight(0.92f).widthIn(max = 1100.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
        ) {
            Column(Modifier.fillMaxSize().padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "إغلاق معاينة الرسومات")
                    }
                }
                if (stageFilters.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = selectedStageId == null,
                            onClick = {
                                selectedStageId = null
                                labels.firstOrNull { (variant, _) ->
                                    matchesStage(metadataByVariant[variant], null) &&
                                        (selectedDrawingType == null ||
                                            metadataByVariant[variant]?.optString("drawingType") == selectedDrawingType)
                                }?.first?.let(onSelectVariant)
                            },
                            label = { Text("كل المراحل والصفوف") },
                        )
                        stageFilters.forEach { (filterId, filterTitle) ->
                            FilterChip(
                                selected = selectedStageId == filterId,
                                onClick = {
                                    selectedStageId = filterId
                                    labels.firstOrNull { (variant, _) ->
                                        val metadata = metadataByVariant[variant]
                                        matchesStage(metadata, filterId) &&
                                            (selectedDrawingType == null ||
                                                metadata?.optString("drawingType") == selectedDrawingType)
                                    }?.first?.let(onSelectVariant)
                                },
                                label = { Text(filterTitle, maxLines = 1) },
                            )
                        }
                    }
                }
                if (drawingTypeFilters.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = selectedDrawingType == null,
                            onClick = {
                                selectedDrawingType = null
                                labels.firstOrNull { (variant, _) ->
                                    matchesStage(metadataByVariant[variant], selectedStageId)
                                }?.first?.let(onSelectVariant)
                            },
                            label = { Text("كل أنواع الرسومات") },
                        )
                        drawingTypeFilters.forEach { (typeId, typeTitle) ->
                            FilterChip(
                                selected = selectedDrawingType == typeId,
                                onClick = {
                                    selectedDrawingType = typeId
                                    labels.firstOrNull { (variant, _) ->
                                        val metadata = metadataByVariant[variant]
                                        matchesStage(metadata, selectedStageId) &&
                                            metadata?.optString("drawingType") == typeId
                                    }?.first?.let(onSelectVariant)
                                },
                                label = { Text(typeTitle, maxLines = 1) },
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    visibleLabels.forEach { (variant, label) ->
                        FilterChip(
                            selected = selectedVariant == variant,
                            onClick = { onSelectVariant(variant) },
                            label = { Text(label, maxLines = 1) },
                        )
                    }
                }
                selectedMetadata?.let { metadata ->
                    val stage = specialtyDrawingStageLabel(metadata)
                    val topic = metadata.optString("topicAr").takeIf { it.isNotBlank() }
                    val drawingType = SPECIALTY_DRAWING_TYPE_LABELS[metadata.optString("drawingType")]
                        ?: "رسم تعليمي"
                    val gradeCodes = metadata.optJSONArray("gradeCodes")
                    val applicableGrades = if (gradeCodes == null) emptyList() else
                        (0 until gradeCodes.length()).mapNotNull { specialtyDrawingGradeLabel(gradeCodes.optString(it)) }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text("المرحلة: $stage", style = MaterialTheme.typography.labelLarge)
                            if (applicableGrades.isNotEmpty()) {
                                Text(
                                    "الصفوف الملائمة: ${applicableGrades.joinToString("، ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            topic?.let { Text("الموضوع: $it", style = MaterialTheme.typography.bodyMedium) }
                            Text("نوع الرسم: $drawingType", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                } ?: Spacer(Modifier.height(8.dp))
                val svg = drawings[selectedVariant]
                if (svg == null) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("ملف الرسم غير متوفر داخل الحزمة.")
                    }
                } else {
                    SvgDrawingWebPreview(
                        svg = svg,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        onReady = { previewWebView = it },
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "رسومات SVG تعليمية مولدة آلياً؛ الرسومات التخصصية قوالب أولية غير مقياسية، وتحتاج مراجعة خبير المجال قبل أي استخدام مهني.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                insertError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = {
                            val webView = previewWebView ?: return@Button
                            scope.launch {
                                capturing = true
                                insertError = null
                                try {
                                    val pngBytes = captureSvgPreviewAsPng(webView)
                                    onInsertDrawing(selectedVariant, pngBytes)
                                    onDismiss()
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (failure: Exception) {
                                    insertError = failure.localizedMessage ?: "تعذر تحويل الرسم إلى صورة PNG."
                                } finally {
                                    capturing = false
                                }
                            }
                        },
                        enabled = previewWebView != null && selectedSvg != null && !capturing,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (capturing) "جارٍ تجهيز صورة PNG..." else "إدراج الرسم المحدد في المشهد")
                    }
                    TextButton(onClick = onDismiss) {
                        Text("إغلاق")
                    }
                }
            }
        }
    }
}

@Composable
private fun SvgDrawingWebPreview(
    svg: String,
    modifier: Modifier = Modifier,
    onReady: (WebView) -> Unit,
) {
    val encodedSvg = remember(svg) {
        Base64.encodeToString(svg.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }
    val html = remember(encodedSvg) {
        """<!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1"></head><body style="margin:0;padding:0;background:#f2f6fb;overflow:hidden"><img alt="SVG drawing" src="data:image/svg+xml;base64,$encodedSvg" style="width:100%;height:100vh;object-fit:contain"/></body></html>"""
    }
    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            WebView(viewContext).apply {
                settings.javaScriptEnabled = false
                settings.domStorageEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.blockNetworkLoads = true
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String?) {
                        notifyWebViewVisualState(view, onReady)
                    }
                }
                setBackgroundColor(AndroidColor.rgb(242, 246, 251))
                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            }
        },
        update = { webView ->
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    notifyWebViewVisualState(view, onReady)
                }
            }
            if (webView.tag != html) {
                webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                webView.tag = html
            }
        },
    )
}


private fun notifyWebViewVisualState(view: WebView, onReady: (WebView) -> Unit) {
    view.postVisualStateCallback(
        SystemClock.uptimeMillis(),
        object : WebView.VisualStateCallback() {
            override fun onComplete(requestId: Long) {
                view.post { onReady(view) }
            }
        },
    )
}

/**
 * Wait for the WebView compositor to commit the selected SVG before capturing.
 * This avoids exporting a blank or partially painted preview.
 */
private suspend fun captureSvgPreviewAsPng(webView: WebView): ByteArray =
    withTimeout(5_000L) {
        suspendCancellableCoroutine { continuation ->
            webView.post {
                try {
                    check(webView.isAttachedToWindow && webView.width > 0 && webView.height > 0) {
                        "نافذة معاينة الرسم لم تعد جاهزة."
                    }
                    webView.postVisualStateCallback(
                        SystemClock.uptimeMillis(),
                        object : WebView.VisualStateCallback() {
                            override fun onComplete(requestId: Long) {
                                if (!continuation.isActive) return
                                try {
                                    val scale = minOf(
                                        1f,
                                        1280f / webView.width.toFloat(),
                                        720f / webView.height.toFloat(),
                                    )
                                    val width = (webView.width * scale).toInt().coerceAtLeast(1)
                                    val height = (webView.height * scale).toInt().coerceAtLeast(1)
                                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                    val png = try {
                                        val canvas = Canvas(bitmap)
                                        val background = AndroidColor.rgb(242, 246, 251)
                                        canvas.drawColor(background)
                                        canvas.scale(scale, scale)
                                        webView.draw(canvas)
                                        EducationDrawingRasterizer.encodeVisiblePng(bitmap, background)
                                    } finally {
                                        bitmap.recycle()
                                    }
                                    continuation.resume(png)
                                } catch (failure: Throwable) {
                                    continuation.resumeWithException(failure)
                                }
                            }
                        },
                    )
                } catch (failure: Throwable) {
                    continuation.resumeWithException(failure)
                }
            }
        }
    }
