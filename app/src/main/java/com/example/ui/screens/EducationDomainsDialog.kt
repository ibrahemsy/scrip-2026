package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.education.EducationDomainFamily
import com.example.education.EducationDomainRepository
import com.example.education.EducationMediaGenerator
import com.example.education.EducationMediaArchiveTransfer
import com.example.education.EducationMediaArchiveImporter
import com.example.education.EducationDomainTrack
import com.example.education.EducationDomainUniverseRepository
import kotlinx.coroutines.CancellationException

@Composable
fun EducationDomainsDialog(
    onDismiss: () -> Unit,
    onUseTrack: (EducationDomainTrack) -> Unit,
    onInsertUniverseTrack: (String) -> Unit,
    onInsertUniverseDrawing: (String, Int, ByteArray) -> Unit,
) {
    val context = LocalContext.current
    val repository = remember(context) { EducationDomainRepository(context) }
    val universeRepository = remember(context) { EducationDomainUniverseRepository(context) }
    DisposableEffect(universeRepository) {
        onDispose { universeRepository.close() }
    }
    val scope = rememberCoroutineScope()

    var families by remember { mutableStateOf<List<EducationDomainFamily>>(emptyList()) }
    var selectedFamilyId by remember { mutableStateOf<String?>(null) }
    var tracks by remember { mutableStateOf<List<EducationDomainTrack>>(emptyList()) }
    var selectedTrackId by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var catalogLoading by remember { mutableStateOf(true) }
    var tracksLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var mediaGenerating by remember { mutableStateOf(false) }
    var mediaProgress by remember { mutableStateOf(0f) }
    var mediaStatus by remember { mutableStateOf<String?>(null) }
    var mediaArchivePath by remember { mutableStateOf<String?>(null) }
    var archiveTransferBusy by remember { mutableStateOf(false) }
    var archiveTransferStatus by remember { mutableStateOf<String?>(null) }
    var archiveImportBusy by remember { mutableStateOf(false) }
    var archiveImportStatus by remember { mutableStateOf<String?>(null) }
    var showExpandedCatalog by remember { mutableStateOf(false) }
    var showUniverseCatalog by remember { mutableStateOf(false) }
    var universeCatalogCount by remember { mutableIntStateOf(0) }
    var universeImportBusy by remember { mutableStateOf(false) }
    var universeImportProgress by remember { mutableIntStateOf(0) }
    var universeImportStatus by remember { mutableStateOf<String?>(null) }

    val importArchiveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { sourceUri ->
        if (sourceUri == null) {
            archiveImportStatus = "لم يتم اختيار ملف للاستيراد."
        } else {
            scope.launch {
                archiveImportBusy = true
                archiveImportStatus = "يجري فحص الأرشيف واستيراد ملفاته..."
                try {
                    val result = EducationMediaArchiveImporter.importFrom(
                        context = context,
                        source = sourceUri,
                    )
                    archiveImportStatus = "اكتمل الاستيراد والتحقق: " + result.tracks +
                        " مساراً، و" + result.mediaFiles + " ملف وسائط، و" +
                        result.archiveEntries + " ملفاً داخل الأرشيف.\nالمجلد: " +
                        result.directory.absolutePath
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    archiveImportStatus = "تعذر استيراد الأرشيف: " +
                        (error.localizedMessage ?: "ملف غير صالح أو غير مدعوم.")
                } finally {
                    archiveImportBusy = false
                }
            }
        }
    }

    val importUniverseCatalogLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { sourceUri ->
        if (sourceUri == null) {
            universeImportStatus = "لم يتم اختيار ملف فهرس للاستيراد."
        } else {
            scope.launch {
                universeImportBusy = true
                universeImportProgress = 0
                universeImportStatus = "يجري استيراد فهرس المسارات إلى قاعدة البيانات المحلية..."
                try {
                    val imported = universeRepository.importCatalog(context, sourceUri) { current ->
                        scope.launch { universeImportProgress = current }
                    }
                    universeImportProgress = imported
                    universeCatalogCount = imported
                    universeImportStatus = "اكتمل استيراد $imported مساراً. أصبح البحث المحلي متاحاً دون اتصال."
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    universeImportStatus = "تعذر استيراد فهرس المسارات: " +
                        (failure.localizedMessage ?: "ملف غير صالح أو غير مكتمل.")
                } finally {
                    universeImportBusy = false
                }
            }
        }
    }

    val saveArchiveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { destinationUri ->
        val sourcePath = mediaArchivePath
        if (destinationUri == null) {
            archiveTransferStatus = "أُلغي اختيار مكان الحفظ؛ الأرشيف الأصلي ما زال محفوظاً داخل التطبيق."
        } else if (sourcePath.isNullOrBlank()) {
            archiveTransferStatus = "لا يوجد أرشيف جاهز للحفظ."
        } else {
            scope.launch {
                archiveTransferBusy = true
                archiveTransferStatus = "يجري نسخ الأرشيف إلى الموقع الذي اخترته..."
                try {
                    val copiedBytes = EducationMediaArchiveTransfer.copyTo(
                        context = context,
                        source = File(sourcePath),
                        destination = destinationUri,
                    )
                    archiveTransferStatus = "تم حفظ الأرشيف بنجاح. عدد البايتات المنسوخة: " + copiedBytes
                } catch (error: Exception) {
                    archiveTransferStatus = "تعذر حفظ نسخة الأرشيف: " +
                        (error.localizedMessage ?: "خطأ غير معروف")
                } finally {
                    archiveTransferBusy = false
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        catalogLoading = true
        try {
            val catalog = repository.loadCatalog()
            families = catalog.families
            selectedFamilyId = catalog.families.firstOrNull()?.id
            errorMessage = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            errorMessage = error.localizedMessage ?: "تعذر تحميل فهرس المجالات التعليمية."
        } finally {
            catalogLoading = false
        }
    }

    LaunchedEffect(universeRepository) {
        try {
            universeCatalogCount = universeRepository.count()
        } catch (_: Exception) {
            universeCatalogCount = 0
        }
    }

    LaunchedEffect(selectedFamilyId) {
        val familyId = selectedFamilyId ?: return@LaunchedEffect
        tracksLoading = true
        tracks = emptyList()
        selectedTrackId = null
        errorMessage = null
        try {
            val loaded = repository.loadFamily(familyId)
            if (selectedFamilyId == familyId) tracks = loaded
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            errorMessage = error.localizedMessage ?: "تعذر تحميل مسارات هذا المجال."
        } finally {
            if (selectedFamilyId == familyId) tracksLoading = false
        }
    }

    val normalizedQuery = query.trim()
    val visibleFamilies = remember(families, normalizedQuery) {
        if (normalizedQuery.isBlank()) families
        else families.filter {
            it.titleAr.contains(normalizedQuery, ignoreCase = true) ||
                it.titleEn.contains(normalizedQuery, ignoreCase = true) ||
                it.id.contains(normalizedQuery, ignoreCase = true) ||
                it.subjectAreasAr.any { subject -> subject.contains(normalizedQuery, ignoreCase = true) }
        }
    }
    val visibleTracks = remember(tracks, normalizedQuery) {
        if (normalizedQuery.isBlank()) tracks
        else tracks.filter {
            it.titleAr.contains(normalizedQuery, ignoreCase = true) ||
                it.titleEn.contains(normalizedQuery, ignoreCase = true) ||
                it.subjectAreaAr.contains(normalizedQuery, ignoreCase = true) ||
                it.subjectAreaEn.contains(normalizedQuery, ignoreCase = true) ||
                it.id.contains(normalizedQuery, ignoreCase = true)
        }
    }
    val selectedTrack = tracks.firstOrNull { it.id == selectedTrackId }
    val selectedFamily = families.firstOrNull { it.id == selectedFamilyId }

    Dialog(
        onDismissRequest = { if (!universeImportBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .fillMaxHeight(0.94f)
                .widthIn(max = 1100.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مكتبة المجالات التعليمية",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "40 عائلة • 10,000 مسار تعليمي قابل للإدراج في مشروع الفيديو",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss, enabled = !universeImportBusy) {
                        Icon(Icons.Outlined.Close, contentDescription = "إغلاق المكتبة")
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("ابحث عن مجال أو مسار أو موضوع") },
                    placeholder = { Text("مثال: طب الأسنان، الكهرباء، الرسوم المتحركة") },
                )
                Button(
                    onClick = { showExpandedCatalog = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("استعراض التخصصات والمجالات الفرعية الـ425")
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            importUniverseCatalogLauncher.launch(arrayOf("*/*"))
                        },
                        enabled = !universeImportBusy && !mediaGenerating && !archiveTransferBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (universeImportBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("استيراد ${"%,d".format(universeImportProgress)} / 212,500")
                        } else {
                            Text("استيراد/تحديث فهرس 212,500 مسار")
                        }
                    }
                    Button(
                        onClick = { showUniverseCatalog = true },
                        enabled = universeCatalogCount == EducationDomainUniverseRepository.EXPECTED_RECORD_COUNT && !universeImportBusy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("بحث في الموسوعة (${"%,d".format(universeCatalogCount)})")
                    }
                }
                if (universeCatalogCount > 0 &&
                    universeCatalogCount != EducationDomainUniverseRepository.EXPECTED_RECORD_COUNT
                ) {
                    Text(
                        "الفهرس المحلي قديم: يحتوي ${"%,d".format(universeCatalogCount)} مساراً، بينما الإصدار الحالي يحتوي 212,500 مسار. استورد/حدّث الفهرس من الملف الجديد لإظهار التخصصات الستين المضافة؛ البحث في النسخة القديمة متوقف حتى اكتمال التحديث.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                universeImportStatus?.let { status ->
                    Text(
                        status,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (universeImportBusy) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (universeImportBusy) {
                    LinearProgressIndicator(
                        progress = { universeImportProgress.toFloat() / EducationDomainUniverseRepository.EXPECTED_RECORD_COUNT },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        importArchiveLauncher.launch(
                            arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
                        )
                    },
                    enabled = !archiveImportBusy && !mediaGenerating && !archiveTransferBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (archiveImportBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("جارٍ فحص واستيراد الأرشيف...")
                    } else {
                        Text("استيراد مكتبة وسائط ZIP من الجهاز")
                    }
                }
                archiveImportStatus?.let { status ->
                    Text(
                        status,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (archiveImportBusy) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))

                if (catalogLoading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (families.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(errorMessage ?: "لا توجد عائلات تعليمية في الفهرس.")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.width(190.dp).fillMaxHeight()) {
                            Text("العائلات", fontWeight = FontWeight.Bold)
                            Text(
                                visibleFamilies.size.toString() + " من " + families.size,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(6.dp))
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(visibleFamilies, key = { it.id }) { family ->
                                    val selected = family.id == selectedFamilyId
                                    Card(
                                        onClick = { selectedFamilyId = family.id },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = androidx.compose.material3.CardDefaults.cardColors(
                                            containerColor = if (selected)
                                                MaterialTheme.colorScheme.secondaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                        ),
                                    ) {
                                        Column(Modifier.padding(9.dp)) {
                                            Text(
                                                family.titleAr,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                            Text(
                                                family.recordCount.toString() + " مسار",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Divider(
                            modifier = Modifier.fillMaxHeight().width(1.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )

                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            Text(
                                selectedFamily?.titleAr ?: "المسارات التعليمية",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                selectedFamily?.titleEn.orEmpty(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                            )
                            Spacer(Modifier.height(6.dp))

                            if (tracksLoading) {
                                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            } else if (visibleTracks.isEmpty()) {
                                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Text("لا توجد نتائج مطابقة للبحث.")
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    items(visibleTracks, key = { it.id }) { track ->
                                        val selected = track.id == selectedTrackId
                                        Card(
                                            onClick = { selectedTrackId = track.id },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = androidx.compose.material3.CardDefaults.cardColors(
                                                containerColor = if (selected)
                                                    MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceVariant,
                                            ),
                                        ) {
                                            Column(Modifier.padding(10.dp)) {
                                                Text(
                                                    track.titleAr,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    track.id + " • " + track.subjectAreaAr,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            selectedTrack?.let { track ->
                                Spacer(Modifier.height(8.dp))
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = androidx.compose.material3.CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text(track.titleAr, fontWeight = FontWeight.Bold)
                                        Text(
                                            track.titleEn,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                        Text(
                                            "الأهداف التعليمية",
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                        track.learningObjectivesAr.take(3).forEach { objective ->
                                            Text("• " + objective, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(
                                            "المحتوى يتضمن " + track.drawingSpecs.size + " مواصفات رسومية، " +
                                                track.threeDSpecs.size + " مواصفات 3D، " +
                                                track.animationSpecs.size + " خطط أنيميشن و" +
                                                track.simulationSpecs.size + " سيناريوهات محاكاة.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Button(
                                            onClick = { onUseTrack(track) },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text("إدراج المسار في نص الدرس")
                                        }
                                        Button(
                                            onClick = {
                                                if (!mediaGenerating) {
                                                    scope.launch {
                                                        mediaGenerating = true
                                                        mediaStatus = "يتم توليد وسائط المسار المحدد..."
                                                        mediaArchivePath = null
                                                        archiveTransferStatus = null
                                                        try {
                                                            val target = File(context.filesDir, "generated-media/track-" + track.id + ".zip")
                                                            val result = withContext(Dispatchers.IO) {
                                                                EducationMediaGenerator.generateTrackArchive(track, target)
                                                            }
                                                            mediaArchivePath = result.archive.absolutePath
                                                            mediaStatus = "اكتمل توليد " + result.totalFiles + " ملفاً للمسار " +
                                                                track.id + " (16 رسماً SVG، 3 نماذج GLB، 3 أنيميشن، 3 محاكاة)."
                                                        } catch (error: Exception) {
                                                            mediaStatus = "تعذر توليد وسائط المسار: " + (error.localizedMessage ?: "خطأ غير معروف")
                                                        } finally {
                                                            mediaGenerating = false
                                                        }
                                                    }
                                                }
                                            },
                                            enabled = !mediaGenerating,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text("توليد وسائط هذا المسار (25 ملفاً)")
                                        }
                                        Button(
                                            onClick = {
                                                if (!mediaGenerating) {
                                                    scope.launch {
                                                        mediaGenerating = true
                                                        mediaProgress = 0f
                                                        mediaStatus = "بدأ توليد مكتبة الوسائط الكاملة..."
                                                        mediaArchivePath = null
                                                        archiveTransferStatus = null
                                                        try {
                                                            val target = File(context.filesDir, "generated-media/education-media-library.zip")
                                                            val result = EducationMediaGenerator.generateLibraryArchive(
                                                                repository = repository,
                                                                output = target,
                                                            ) { completed, total, currentId ->
                                                                mediaProgress = completed.toFloat() / total.toFloat()
                                                                mediaStatus = "تم توليد " + completed + " من " + total +
                                                                    " مساراً. آخر مسار: " + currentId
                                                            }
                                                            mediaArchivePath = result.archive.absolutePath
                                                            mediaStatus = "اكتمل توليد المكتبة: " + result.totalFiles +
                                                                " ملف وسائط من " + result.tracks + " مساراً."
                                                        } catch (error: Exception) {
                                                            mediaStatus = "تعذر إكمال المكتبة: " + (error.localizedMessage ?: "خطأ غير معروف")
                                                        } finally {
                                                            mediaGenerating = false
                                                        }
                                                    }
                                                }
                                            },
                                            enabled = !mediaGenerating,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text("توليد مكتبة الوسائط كاملة (250,000 ملف)")
                                        }
                                        mediaStatus?.let { status ->
                                            Text(
                                                status,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (mediaGenerating) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (mediaGenerating && mediaProgress > 0f) {
                                            Text(
                                                "نسبة الإنجاز: " + (mediaProgress * 100).toInt() + "%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        mediaArchivePath?.let { archivePath ->
                                            Text(
                                                "مكان الحفظ داخل بيانات التطبيق:\n" + archivePath,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Button(
                                                onClick = { saveArchiveLauncher.launch(File(archivePath).name) },
                                                enabled = !mediaGenerating && !archiveTransferBusy,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(
                                                    if (archiveTransferBusy) "جارٍ نسخ الأرشيف..."
                                                    else "حفظ نسخة خارج التطبيق"
                                                )
                                            }
                                        }
                                        archiveTransferStatus?.let { status ->
                                            Text(
                                                status,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (archiveTransferBusy) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            "المخرجات قوالب تعليمية مولّدة محلياً دون خدمة مدفوعة. النماذج والرسومات توضيحية عامة وليست رسومات علمية معتمدة؛ يلزم تدقيق المختصين قبل الاستخدام المهني.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                errorMessage?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    
    if (showExpandedCatalog) {
        ExpandedDomainCatalogDialog(
            repository = repository,
            onDismiss = { showExpandedCatalog = false },
        )
    }

    if (showUniverseCatalog) {
        DomainUniverseCatalogDialog(
            repository = universeRepository,
            onDismiss = { showUniverseCatalog = false },
            onInsertDrawing = { track, variant, pngBytes ->
                onInsertUniverseDrawing(track.titleAr, variant, pngBytes)
            },
            onInsertTrack = { track ->
                val lessonBrief = buildString {
                    appendLine("خطة درس تعليمية من موسوعة المسارات")
                    appendLine("العنوان: ${track.titleAr}")
                    appendLine("English: ${track.titleEn}")
                    appendLine("معرّف المسار: ${track.id}")
                    appendLine()
                    appendLine("التخصص المرجعي: ${track.anchorTitleAr} (${track.anchorId})")
                    appendLine("المجموعة: ${track.groupTitleAr} (${track.groupId})")
                    appendLine("الجمهور المستهدف: ${track.audienceTitleAr} (${track.audienceId})")
                    appendLine("سياق التعلم: ${track.contextTitleAr} (${track.contextId})")
                    appendLine("المستوى: ${track.proficiencyTitleAr} (${track.proficiencyId})")
                    appendLine()
                    appendLine("محاور التعلم:")
                    track.learningAxes.forEachIndexed { index, axis ->
                        appendLine("${index + 1}. $axis")
                    }
                    appendLine()
                    appendLine("أنواع الرسومات المقترحة:")
                    track.visualizationExamplesAr.forEachIndexed { index, example ->
                        appendLine("${index + 1}. $example")
                    }
                    appendLine()
                    appendLine("ملف التوجيه البصري: ${track.visualizationProfileId}")
                    appendLine()
                    appendLine("تعليمات إعداد الدرس:")
                    appendLine("- اشرح المفاهيم تدريجياً بما يناسب الجمهور والمستوى المحددين.")
                    appendLine("- حوّل المحاور إلى أهداف تعليمية ومشاهد مرئية وأمثلة وأنشطة وتقييمات.")
                    appendLine("- استخدم أمثلة الرسومات بوصفها مواصفات إنتاج أولية، ولا تدّعِ وجود رسومات تخصصية منفذة قبل إنشائها ومراجعتها.")
                    appendLine("- راعِ ملاحظة النطاق والسلامة التالية عند صياغة المحتوى:")
                    appendLine(track.specialtyScopeNoteAr)
                    appendLine()
                    appendLine("تصنيف السجل: مسار تعلم مركب مشتق من تخصص مرجعي، وليس تخصصاً مستقلاً أو شهادة مهنية معتمدة.")
                }
                onInsertUniverseTrack(lessonBrief)
            },
        )
    }
}
