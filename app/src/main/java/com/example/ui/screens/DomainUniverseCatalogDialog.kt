package com.example.ui.screens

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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.education.EducationDomainUniverseRepository
import com.example.education.EducationUniverseTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DomainUniverseCatalogDialog(
    repository: EducationDomainUniverseRepository,
    onDismiss: () -> Unit,
    onInsertTrack: (EducationUniverseTrack) -> Unit,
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
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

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
                                    modifier = Modifier.weight(1.15f).fillMaxHeight(),
                                )
                            }
                        }
                    }
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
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
