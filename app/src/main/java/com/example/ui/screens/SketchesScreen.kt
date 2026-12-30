package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas as NativeCanvas
import android.graphics.Color as AndroidColor
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import com.example.drawing.InstalledSpecialtyDrawing
import com.example.drawing.SpecialtyDrawingLibraryUiState
import com.example.drawing.SpecialtyDrawingPackInfo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.drawing.SketchAsset
import com.example.drawing.SketchLibrary
import com.example.drawing.WhiteboardRenderer

@Composable
fun SketchesScreen(
    hasActiveProject: Boolean,
    onUseSketch: (sketchId: String, labelAr: String) -> Unit,
    specialtyLibraryState: SpecialtyDrawingLibraryUiState = SpecialtyDrawingLibraryUiState(),
    onLoadSpecialtyLibrary: () -> Unit = {},
    onRetryLoadSpecialtyLibrary: () -> Unit = {},
    onInstallSpecialtyPack: (SpecialtyDrawingPackInfo) -> Unit = {},
    onCloseSpecialtyPack: () -> Unit = {},
    onInsertSpecialtyDrawing: (ByteArray, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val renderer = remember(context) { WhiteboardRenderer(context) }
    val allAssets = remember { SketchLibrary.assets }
    val categories = remember { listOf("الكل") + allAssets.map { it.categoryAr }.distinct() }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedAsset by remember { mutableStateOf<SketchAsset>(allAssets.first()) }
    var replayTrigger by remember { mutableIntStateOf(0) }

    var showSpecialtyLibrary by remember { mutableStateOf(false) }

    val filtered = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allAssets.filter { asset ->
            val catOk = selectedCategory == "الكل" || asset.categoryAr == selectedCategory
            val qOk = q.isEmpty() ||
                asset.labelAr.lowercase().contains(q) ||
                asset.categoryAr.lowercase().contains(q) ||
                asset.keywords.any { it.lowercase().contains(q) }
            catOk && qOk
        }
    }

    LaunchedEffect(filtered) {
        if (filtered.isNotEmpty() && filtered.none { it.id == selectedAsset.id }) {
            selectedAsset = filtered.first()
        }
    }

    val progress = remember { Animatable(0f) }
    LaunchedEffect(selectedAsset.id, replayTrigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 2200, easing = LinearEasing))
    }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column {
            Text("مكتبة الرسومات باليد (${allAssets.size})", style = MaterialTheme.typography.headlineMedium)
            Text("ابحث وعاين حركة رسم اليد ثم أضف العنصر مباشرة للمشهد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        FilledTonalButton(
            onClick = {
                showSpecialtyLibrary = true
                onLoadSpecialtyLibrary()
            },
            modifier = Modifier.fillMaxWidth().testTag("open_specialty_drawing_library"),
        ) {
            Icon(Icons.Rounded.LibraryBooks, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("مكتبة الرسومات التخصصية")
                Text("525 تخصصاً • 52,500 رسمة SVG • تنزيل حسب التخصص", style = MaterialTheme.typography.labelSmall)
            }
            Icon(Icons.Rounded.CloudDownload, contentDescription = null)
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("ابحث بالاسم أو الكلمة (مثال: علوم، ذكاء، كتاب، ماء)") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Rounded.Close, contentDescription = "مسح البحث") }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
                FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
            }
        }

        // Live animated preview card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(124.dp).clip(RoundedCornerShape(18.dp)).clickable { replayTrigger++ },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        renderer.drawSketchPreview(
                            canvas = drawContext.canvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            sketchId = selectedAsset.id,
                            primaryColor = 0xFF14213D.toInt(),
                            accentColor = 0xFFD97706.toInt(),
                            progress = progress.value,
                            showHand = true,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(selectedAsset.labelAr, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                        IconButton(onClick = { replayTrigger++ }) { Icon(Icons.Rounded.Replay, contentDescription = "إعادة الرسم") }
                    }
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(50)) {
                        Text(selectedAsset.categoryAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { onUseSketch(selectedAsset.id, selectedAsset.labelAr) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (hasActiveProject) "إضافة للمشهد" else "ابدأ بهذه الرسمة")
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 102.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (filtered.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(
                            "لا توجد رسومات تطابق البحث والتصنيف. جرّب تغيير كلمة البحث أو اختر «الكل».",
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
            items(filtered, key = { it.id }) { asset ->
                val isSelected = asset.id == selectedAsset.id
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable {
                        selectedAsset = asset
                        replayTrigger++
                    },
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.1f), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(54.dp)) {
                                renderer.drawSketchPreview(
                                    canvas = drawContext.canvas.nativeCanvas,
                                    width = size.width,
                                    height = size.height,
                                    sketchId = asset.id,
                                    primaryColor = 0xFF14213D.toInt(),
                                    accentColor = 0xFF0F766E.toInt(),
                                    progress = 1f,
                                    showHand = false,
                                )
                            }
                        }
                        Text(asset.labelAr, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            }
        }
    }

    if (showSpecialtyLibrary) {
        SpecialtyDrawingLibrarySheet(
            state = specialtyLibraryState,
            hasActiveProject = hasActiveProject,
            onDismiss = {
                showSpecialtyLibrary = false
                onCloseSpecialtyPack()
            },
            onRetry = onRetryLoadSpecialtyLibrary,
            onInstallPack = onInstallSpecialtyPack,
            onClosePack = onCloseSpecialtyPack,
            onInsertDrawing = { bytes, title ->
                onInsertSpecialtyDrawing(bytes, title)
                showSpecialtyLibrary = false
                onCloseSpecialtyPack()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpecialtyDrawingLibrarySheet(
    state: SpecialtyDrawingLibraryUiState,
    hasActiveProject: Boolean,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onInstallPack: (SpecialtyDrawingPackInfo) -> Unit,
    onClosePack: () -> Unit,
    onInsertDrawing: (ByteArray, String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedDrawing by remember { mutableStateOf<InstalledSpecialtyDrawing?>(null) }
    var svgContent by remember { mutableStateOf<String?>(null) }
    var previewReady by remember { mutableStateOf(false) }
    var previewWebView by remember { mutableStateOf<WebView?>(null) }
    var loadedDrawingId by remember { mutableStateOf<String?>(null) }
    var snapshotError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.selectedPack?.specialty?.specialtyId) {
        selectedDrawing = state.selectedPack?.drawings?.firstOrNull()
        svgContent = null
        previewReady = false
        loadedDrawingId = null
    }
    LaunchedEffect(selectedDrawing?.filePath) {
        val drawing = selectedDrawing ?: return@LaunchedEffect
        previewReady = false
        snapshotError = null
        try {
            svgContent = withContext(Dispatchers.IO) {
                val file = File(drawing.filePath)
                require(file.isFile && file.length() in 80..(512L * 1024L)) {
                    "ملف الرسم المحدد غير موجود أو يتجاوز الحجم المسموح."
                }
                file.readText(Charsets.UTF_8)
            }
        } catch (failure: Exception) {
            svgContent = null
            snapshotError = failure.localizedMessage ?: "تعذر فتح ملف الرسم."
        }
    }

    val filteredPacks = remember(state.packs, query) {
        val term = query.trim()
        if (term.isBlank()) state.packs else state.packs.filter { pack ->
            pack.titleAr.contains(term, true) ||
                pack.titleEn.contains(term, true) ||
                pack.groupTitleAr.contains(term, true) ||
                pack.specialtyId.contains(term, true)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(max = 760.dp).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("مكتبة الرسومات التخصصية", style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (state.archiveInstalled) "الأرشيف محفوظ على الجهاز • التخصصات تُثبت عند الطلب"
                        else "أول استخدام ينزّل الأرشيف مرة واحدة، ثم تُثبت حزمة التخصص المطلوبة فقط",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!state.loadingCatalog && state.packs.isEmpty()) {
                    IconButton(onClick = onRetry) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "إعادة المحاولة")
                    }
                }
            }

            if (state.totalBytes > 0L && state.downloadedBytes > 0L) {
                val progress = (state.downloadedBytes.toFloat() / state.totalBytes.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
                Text(
                    "تنزيل الأرشيف: ${(progress * 100).toInt()}% • ${state.downloadedBytes / (1024 * 1024)} / ${state.totalBytes / (1024 * 1024)} MB",
                    style = MaterialTheme.typography.labelSmall,
                )
            } else if (state.loadingCatalog && state.packs.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("جارٍ تحميل فهرس مكتبة التخصصات...")
                }
            }

            if (state.errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(state.errorMessage, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = onRetry) { Text("إعادة المحاولة") }
                    }
                }
            }

            val activePack = state.selectedPack
            if (activePack == null) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("ابحث في 525 تخصصاً أو مجموعة") },
                    placeholder = { Text("مثال: طب الأسنان، الكيمياء، هندسة الطيران...") },
                )
                Text(
                    "التخصصات: ${filteredPacks.size} من ${state.packs.size} • مثبت على الجهاز: ${state.installedSpecialtyIds.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.installingSpecialtyId != null) {
                    LinearProgressIndicator(
                        progress = (state.installedDrawings.toFloat() / state.totalDrawings.coerceAtLeast(1)).coerceIn(0f, 1f),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "تثبيت الرسومات: ${state.installedDrawings} / ${state.totalDrawings}",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(430.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 30.dp),
                ) {
                    items(filteredPacks, key = { it.specialtyId }) { pack ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (state.installingSpecialtyId == null) onInstallPack(pack)
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (pack.specialtyId in state.installedSpecialtyIds)
                                    MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pack.titleAr, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${pack.groupTitleAr} • 100 رسمة • ${pack.specialtyId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (pack.specialtyId == state.installingSpecialtyId) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                } else {
                                    Text(
                                        if (pack.specialtyId in state.installedSpecialtyIds) "فتح" else "تثبيت",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                    if (filteredPacks.isEmpty() && !state.loadingCatalog) {
                        item {
                            Text(
                                if (state.packs.isEmpty()) "لا توجد بيانات للتخصصات بعد." else "لا توجد تخصصات تطابق البحث.",
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = {
                        selectedDrawing = null
                        onClosePack()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("كل التخصصات")
                    }
                    Text("${activePack.drawings.size} / 100", style = MaterialTheme.typography.labelMedium)
                }
                Text(activePack.specialty.titleAr, style = MaterialTheme.typography.titleMedium)
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        activePack.reviewNotice,
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                selectedDrawing?.let { drawing ->
                    Text(drawing.titleAr, style = MaterialTheme.typography.titleSmall)
                    AndroidView(
                        modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(12.dp)),
                        factory = { context ->
                            WebView(context).apply {
                                settings.javaScriptEnabled = false
                                settings.domStorageEnabled = false
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.blockNetworkLoads = true
                                setBackgroundColor(AndroidColor.WHITE)
                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView, url: String?) {
                                        previewReady = true
                                    }
                                }
                                previewWebView = this
                            }
                        },
                        update = { view ->
                            previewWebView = view
                            val drawingId = drawing.id
                            val svg = svgContent
                            if (svg != null && loadedDrawingId != drawingId) {
                                previewReady = false
                                loadedDrawingId = drawingId
                                val safeHtml = """
                                    <!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1">
                                    <style>html,body{margin:0;padding:0;width:100%;height:100%;overflow:hidden;background:#fff}
                                    svg{display:block;width:100%;height:100%;object-fit:contain}</style></head>
                                    <body>$svg</body></html>
                                """.trimIndent()
                                view.loadDataWithBaseURL(
                                    "https://localhost/",
                                    safeHtml,
                                    "text/html",
                                    "UTF-8",
                                    null,
                                )
                            }
                        },
                    )
                    if (!previewReady) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("جارٍ تجهيز معاينة الرسم...")
                        }
                    }
                    if (snapshotError != null) {
                        Text(snapshotError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = {
                            val view = previewWebView
                            if (!previewReady || view == null || view.width <= 0 || view.height <= 0) {
                                snapshotError = "انتظر حتى تكتمل معاينة الرسم."
                            } else {
                                runCatching {
                                    val width = view.width.coerceAtMost(1920)
                                    val height = view.height.coerceAtMost(1080)
                                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                    try {
                                        val canvas = NativeCanvas(bitmap)
                                        canvas.drawColor(AndroidColor.WHITE)
                                        canvas.scale(width.toFloat() / view.width, height.toFloat() / view.height)
                                        view.draw(canvas)
                                        ByteArrayOutputStream().use { output ->
                                            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                                                "تعذر تحويل الرسم إلى PNG."
                                            }
                                            val bytes = output.toByteArray()
                                            check(bytes.size <= 12 * 1024 * 1024) { "حجم صورة الرسم أكبر من الحد المسموح." }
                                            bytes
                                        }
                                    } finally {
                                        bitmap.recycle()
                                    }
                                }.onSuccess { png ->
                                    snapshotError = null
                                    onInsertDrawing(png, drawing.titleAr)
                                }.onFailure { failure ->
                                    snapshotError = failure.localizedMessage ?: "تعذر التقاط الرسم."
                                }
                            }
                        },
                        enabled = previewReady,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.AddCircleOutline, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (hasActiveProject) "إدراج الرسم إلى المشهد" else "إنشاء مشروع وإدراج الرسم")
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(bottom = 18.dp),
                ) {
                    items(activePack.drawings, key = { it.id }) { drawing ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { selectedDrawing = drawing },
                            color = if (selectedDrawing?.id == drawing.id) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(drawing.titleAr, style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        "${drawing.stageTitleAr} • ${drawing.drawingType}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (selectedDrawing?.id == drawing.id) {
                                    Text("معاينة", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
