package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ai.AiVisualGenerationState
import com.example.ai.AiVisualKind
import com.example.drawing.StudioRenderer
import com.example.drawing.VideoFrameLayer
import com.example.export.VideoFrameDecoder
import com.example.model.AspectRatioPreset
import com.example.model.AudioClip
import com.example.model.AudioKind
import com.example.model.BoardTheme
import com.example.model.CameraKeyframe
import com.example.model.CanvasElement
import com.example.model.CustomStroke
import com.example.model.ElementType
import com.example.model.ExportResolution
import com.example.model.ExportState
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.HandStyle
import com.example.model.ShapeKind
import com.example.model.StudioProject
import com.example.model.VideoClip
import com.example.model.VideoClipTimeline
import com.example.ui.theme.StudioTeal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun EditorScreen(
    project: StudioProject?,
    activeSceneIndex: Int,
    selectedElementId: String?,
    currentTimeSec: Float,
    isPlaying: Boolean,
    playbackSpeed: Float,
    isFullscreen: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    isRecordingAudio: Boolean,
    recordingElapsedSec: Float,
    exportState: ExportState,
    exportResolution: ExportResolution,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onRestart: () -> Unit,
    onSelectScene: (Int) -> Unit,
    onSeek: (Float) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    onSelectElement: (String?) -> Unit,
    onMoveElementDelta: (String, Float, Float) -> Unit,
    onUpdateElement: (CanvasElement) -> Unit,
    onDuplicateElement: (String) -> Unit,
    onDeleteElement: (String) -> Unit,
    onReorderElementZ: (String, Boolean) -> Unit,
    onAddText: () -> Unit,
    onOpenSketches: () -> Unit,
    onAddShape: (ShapeKind) -> Unit,
    onImportImage: (Uri) -> Unit,
    onImportBackgroundImage: (Uri) -> Unit = {},
    onClearBackgroundImage: () -> Unit = {},
    onRemoveImageBackground: (String, Float) -> Unit = { _, _ -> },
    onAddFreehand: (List<CustomStroke>, Long) -> Unit,
    onAddScene: () -> Unit,
    onDeleteScene: () -> Unit,
    onMoveScene: (Int, Int) -> Unit,
    onUpdateSceneMeta: (String, String, String, Boolean, String, String, String, Float, CameraKeyframe, CameraKeyframe, com.example.model.TransitionType, com.example.model.SceneVisualFilter) -> Unit,
    onChangeAspect: (AspectRatioPreset) -> Unit,
    onChangeTheme: (BoardTheme) -> Unit,
    onChangeHand: (HandStyle) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onPreviewClip: (AudioClip) -> Unit,
    onDeleteClip: (String) -> Unit,
    onUpdateAudioClip: (AudioClip) -> Unit,
    onUpdateVideoClip: (VideoClip) -> Unit,
    onDeleteVideoClip: (String) -> Unit,
    onImportMusic: (Uri) -> Unit,
    onImportAudioClip: (Uri, AudioKind) -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onRemoveMusic: () -> Unit,
    onExportJson: (Uri) -> Unit,
    onSetExportResolution: (ExportResolution) -> Unit,
    onExportMp4: () -> Unit,
    onCancelExport: () -> Unit,
    onDismissExport: () -> Unit,
    onPermissionDenied: () -> Unit,
    onCreateBlank: () -> Unit,
    onGoToCreate: () -> Unit,
    onOpenKnowledge: () -> Unit = {},
    onOpenDomainLab: (String) -> Unit = {},
    selectedGeminiVoice: com.example.audio.GeminiVoicePreset = com.example.audio.GeminiVoicePreset.KORE,
    isGeneratingVoice: Boolean = false,
    voiceStatusText: String? = null,
    voiceErrorText: String? = null,
    onSelectGeminiVoice: (com.example.audio.GeminiVoicePreset) -> Unit = {},
    onGenerateGeminiVoiceScene: () -> Unit = {},
    onGenerateGeminiVoiceAll: () -> Unit = {},
    exportFps: Int = 24,
    preferHevc: Boolean = false,
    supportsHevc: Boolean = false,
    supports1080p: Boolean = true,
    freeStorageMb: Long = 0L,
    canPaste: Boolean = false,
    onSetExportFps: (Int) -> Unit = {},
    onSetPreferHevc: (Boolean) -> Unit = {},
    onCopyElement: (String) -> Unit = {},
    onPasteElement: () -> Unit = {},
    onSplitElement: (String, Float) -> Unit = { _, _ -> },
    onToggleElementVisibility: (String) -> Unit = {},
    onToggleElementLock: (String) -> Unit = {},
    onSetMusicDuckingEnabled: (Boolean) -> Unit = {},
    onSetMusicDuckingLevel: (Float) -> Unit = {},
    onSetMusicDuckingAttack: (Int) -> Unit = {},
    onSetMusicDuckingRelease: (Int) -> Unit = {},
    onCleanAudioClip: (AudioClip, Float) -> Unit = { _, _ -> },
    aiVisualGenerationState: AiVisualGenerationState = AiVisualGenerationState(),
    onGenerateAiVisual: (String, AiVisualKind) -> Unit = { _, _ -> },
    onAddAiVisualPreview: () -> Unit = {},
    onClearAiVisualPreview: () -> Unit = {},
    onReviseAiVisual: (String) -> Unit = {},
    onUndoAiVisualRevision: () -> Unit = {},
    onCopyAiVideoPromptPack: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (project == null || project.scenes.isEmpty()) {
        Column(
            modifier = modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_scenes_1797791016178),
                contentDescription = "المحرر فارغ",
                contentScale = ContentScale.Fit,
                modifier = Modifier.widthIn(max = 260.dp).aspectRatio(4f / 3f).clip(RoundedCornerShape(24.dp)),
            )
            Spacer(Modifier.height(18.dp))
            Text("افتح مشروعاً أو ابدأ مشروعاً جديداً", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("يمكنك البدء من لوحة فارغة أو إنشاء فيديو كامل بالذكاء الاصطناعي.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onCreateBlank, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(48.dp)) {
                    Text("لوحة فارغة")
                }
                Button(
                    onClick = onGoToCreate,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("إنشاء بالذكاء")
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val renderer = remember(context) { StudioRenderer(context) }
    val safeIndex = activeSceneIndex.coerceIn(0, project.scenes.lastIndex)
    val scene = project.scenes[safeIndex]
    val selectedElement = scene.elements.firstOrNull { it.id == selectedElementId }
    val activeVideoClips = VideoClipTimeline.activeAt(scene.videoClips, currentTimeSec)
    val activeVideoClipKey = activeVideoClips.joinToString("|") { "${it.id}:${it.filePath}" }
    val videoFrameBucket = (currentTimeSec.coerceAtLeast(0f) * 5f).toInt()
    val videoPreviewFrames by produceState<Map<String, Bitmap>>(
        initialValue = emptyMap(),
        key1 = scene.id,
        key2 = activeVideoClipKey,
        key3 = videoFrameBucket,
    ) {
        val decodedFrames = withContext(Dispatchers.IO) {
            val decoded = mutableMapOf<String, Bitmap>()
            activeVideoClips.forEach { clip ->
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(clip.filePath)
                    val clipElapsed = (currentTimeSec - clip.startTimeSec).coerceAtLeast(0f)
                    val sourceTimeUs = ((clip.sourceStartSec + clipElapsed) * 1_000_000f).toLong()
                    VideoFrameDecoder.decodeFrame(
                        retriever = retriever,
                        sourceTimeUs = sourceTimeUs,
                        maxWidth = 960,
                        maxHeight = 540,
                    )?.let { decoded[clip.id] = it }
                } catch (_: Exception) {
                    // Keep other video layers available if one source is temporarily unreadable.
                } finally {
                    runCatching { retriever.release() }
                }
            }
            decoded.toMap()
        }
        value = decodedFrames
    }
    DisposableEffect(videoPreviewFrames) {
        onDispose {
            videoPreviewFrames.values.forEach { bitmap ->
                runCatching { if (!bitmap.isRecycled) bitmap.recycle() }
            }
        }
    }
    val videoPreviewLayers = activeVideoClips.mapNotNull { clip ->
        videoPreviewFrames[clip.id]?.let { bitmap -> VideoFrameLayer(clip, bitmap) }
    }
    val orderedLayers = remember(scene.id, scene.elements) {
        scene.elements.sortedByDescending { it.zIndex }
    }

    var showLayerPanel by remember(scene.id) { mutableStateOf(false) }
    var showInspector by remember { mutableStateOf(false) }
    var showCameraSheet by remember { mutableStateOf(false) }
    var showShapePicker by remember { mutableStateOf(false) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var pendingSceneAudioKind by remember(scene.id) { mutableStateOf(AudioKind.SFX) }
    var showFreehandSheet by remember { mutableStateOf(false) }
    var showAiVisualDialog by remember { mutableStateOf(false) }
    var aiVisualPrompt by remember { mutableStateOf("") }
    var selectedAiVisualKind by remember { mutableStateOf(AiVisualKind.DRAWING) }
    var aiVisualRevisionPrompt by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportImage(uri)
    }
    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportBackgroundImage(uri)
    }
    val musicPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportMusic(uri)
    }
    val sceneAudioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportAudioClip(uri, pendingSceneAudioKind)
    }
    val jsonSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExportJson(uri)
    }

    if (isFullscreen) {
        BackHandler { onToggleFullscreen(false) }
        Dialog(onDismissRequest = { onToggleFullscreen(false) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0F1A)).padding(12.dp)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(project.aspectRatio.ratio)
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onTogglePlayPause() }
                ) {
                    renderer.drawSceneFrame(
                        canvas = drawContext.canvas.nativeCanvas,
                        width = size.width,
                        height = size.height,
                        scene = scene,
                        sceneIndex = safeIndex,
                        totalScenes = project.scenes.size,
                        timeSec = currentTimeSec,
                        boardTheme = project.boardTheme,
                        fontStyle = project.fontStyle,
                        handStyle = project.handStyle,
                        language = project.language,
                        selectedElementId = null,
                        showEditorOverlay = false,
                        videoFrameLayers = videoPreviewLayers,
                    )
                }
                IconButton(
                    onClick = { onToggleFullscreen(false) },
                    modifier = Modifier.align(Alignment.TopEnd).background(Color.Black.copy(alpha = 0.55f), CircleShape),
                ) {
                    Icon(Icons.Rounded.FullscreenExit, contentDescription = "إغلاق ملء الشاشة", tint = Color.White)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top Editor Toolbar (Title, Undo, Redo, Save JSON, Fullscreen)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(project.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${project.aspectRatio.label} • ${project.scenes.size} مشاهد • ${project.totalDurationSeconds.toInt()}ث", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onUndo, enabled = canUndo) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "تراجع")
                    }
                    IconButton(onClick = onRedo, enabled = canRedo) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "إعادة")
                    }
                    if (canPaste) {
                        IconButton(onClick = onPasteElement, modifier = Modifier.testTag("editor_paste_button")) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = "لصق العنصر عند المؤشر")
                        }
                    }
                    IconButton(onClick = {
                        val safeTitle = project.title.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "academiyat_project" }
                        jsonSaveLauncher.launch("$safeTitle.json")
                    }) {
                        Icon(Icons.Rounded.Save, contentDescription = "حفظ نسخه JSON")
                    }
                    IconButton(onClick = onOpenKnowledge, modifier = Modifier.testTag("open_knowledge_button")) {
                        Icon(Icons.Rounded.StarOutline, contentDescription = "اشرح أي شيء والاختبار والمراجع")
                    }
                    IconButton(onClick = { onOpenDomainLab(project.domain.suggestedLabId) }, modifier = Modifier.testTag("open_lab_button")) {
                        Icon(Icons.Rounded.Palette, contentDescription = "فتح المختبر و3D")
                    }
                    IconButton(onClick = { onToggleFullscreen(true) }) {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = "معاينة بملء الشاشة")
                    }
                }
            }

            EditorSectionHeading("معاينة المشهد", "حدد العناصر مباشرة على اللوحة، واسحبها لتغيير مواضعها.")

            // Interactive Canvas Stage (Tap to select element, Drag to reposition!)
            Card(
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(vertical = if (project.aspectRatio == AspectRatioPreset.PORTRAIT_9_16) 8.dp else 0.dp),
                ) {
                    val stageModifier = when (project.aspectRatio) {
                        AspectRatioPreset.LANDSCAPE_16_9 -> Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                        AspectRatioPreset.SQUARE_1_1 -> Modifier.fillMaxWidth(0.76f).aspectRatio(1f)
                        AspectRatioPreset.PORTRAIT_9_16 -> Modifier.height(340.dp).aspectRatio(9f / 16f)
                    }
                    Canvas(
                        modifier = stageModifier
                            .clip(RoundedCornerShape(12.dp))
                            .testTag("editor_canvas_stage")
                            .pointerInput(scene.id, scene.elements, isPlaying) {
                                detectTapGestures { offset ->
                                    if (isPlaying) {
                                        onTogglePlayPause()
                                    } else {
                                        val hit = renderer.hitTestElement(
                                            scene,
                                            offset.x / size.width,
                                            offset.y / size.height,
                                        )
                                        onSelectElement(hit?.id)
                                    }
                                }
                            }
                            .pointerInput(scene.id, selectedElementId, isPlaying) {
                                if (!isPlaying) {
                                    detectDragGestures { change, dragAmount ->
                                        val targetId = selectedElementId ?: return@detectDragGestures
                                        change.consume()
                                        onMoveElementDelta(targetId, dragAmount.x / size.width, dragAmount.y / size.height)
                                    }
                                }
                            }
                    ) {
                        renderer.drawSceneFrame(
                            canvas = drawContext.canvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            scene = scene,
                            sceneIndex = safeIndex,
                            totalScenes = project.scenes.size,
                            timeSec = currentTimeSec,
                            boardTheme = project.boardTheme,
                            fontStyle = project.fontStyle,
                            handStyle = project.handStyle,
                            language = project.language,
                            selectedElementId = if (isPlaying) null else selectedElementId,
                            showEditorOverlay = !isPlaying,
                            videoFrameLayers = videoPreviewLayers,
                        )
                    }
                }
            }

            // Selected Element quick bar
            AnimatedVisibility(visible = selectedElement != null && !isPlaying) {
                selectedElement?.let { el ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val elementLabel = el.text.takeIf { el.type == com.example.model.ElementType.IMAGE && it.isNotBlank() }
                            Text(
                                "محدد: ${el.type.labelAr}" + (elementLabel?.let { " — $it" } ?: "") + " (اسحبه لتحريكه)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onCopyElement(el.id) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ العنصر", modifier = Modifier.size(18.dp))
                                }
                                TextButton(onClick = { showInspector = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("خصائص")
                                }
                                IconButton(onClick = { onSelectElement(null) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "إلغاء التحديد", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            EditorSectionHeading("معاينة التشغيل", "تحكم بالمؤشر والتشغيل والتنقل بين المشاهد.")

            // Transport & Scrubber Bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Slider(
                        value = currentTimeSec.coerceIn(0f, scene.durationSec),
                        onValueChange = onSeek,
                        valueRange = 0f..scene.durationSec.coerceAtLeast(1f),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onToggleVoice(!project.enableVoice) }) {
                                Icon(
                                    if (project.enableVoice) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                    contentDescription = "الصوت",
                                    tint = if (project.enableVoice) StudioTeal else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                )
                            }
                            Text("${String.format("%.1f", currentTimeSec)}/${String.format("%.0f", scene.durationSec)}s", style = MaterialTheme.typography.labelSmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onSelectScene((safeIndex - 1).coerceAtLeast(0)) }) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "السابق")
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onTogglePlayPause() }
                                    .testTag("editor_play_pause"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "تشغيل أو إيقاف",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            }
                            IconButton(onClick = { onSelectScene((safeIndex + 1).coerceAtMost(project.scenes.lastIndex)) }) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "التالي")
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onRestart) { Icon(Icons.Rounded.Replay, contentDescription = "إعادة") }
                            TextButton(onClick = onCycleSpeed) { Text("${playbackSpeed}x", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }

            EditorSectionHeading("إضافة محتوى إلى المشهد", "أضف النصوص والرسومات والصور والأشكال والصوت والكاميرا من هنا.")

            // Quick-Add Element Toolbar (Sketches, Text, Photo, Shapes, Freehand, Audio, Camera)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { ToolPill(Icons.Rounded.Palette, "رسمة", onOpenSketches) }
                item { ToolPill(Icons.Rounded.AutoAwesome, "تصميم بالذكاء") { showAiVisualDialog = true } }
                item { ToolPill(Icons.Rounded.TextFields, "نص", onAddText) }
                item {
                    ToolPill(Icons.Rounded.Image, "صورة") {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }
                item {
                    ToolPill(Icons.Rounded.Image, "خلفية") {
                        backgroundPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }
                if (scene.backgroundImageUri.isNotBlank()) {
                    item {
                        ToolPill(Icons.Rounded.Close, "إزالة الخلفية", onClearBackgroundImage)
                    }
                }
                item { ToolPill(Icons.Rounded.StarOutline, "أشكال") { showShapePicker = true } }
                item { ToolPill(Icons.Rounded.Brush, "رسم حر") { showFreehandSheet = true } }
                item { ToolPill(Icons.Rounded.Mic, "صوت") { showAudioSheet = true } }
                item { ToolPill(Icons.Rounded.Videocam, "كاميرا") { showCameraSheet = true } }
            }


            EditorSectionHeading("تنظيم العناصر", "رتّب الطبقات، وأخفِ العناصر أو اقفلها، ثم اضبط توقيتها في الخط الزمني.")

            // Scene layer manager: top-most element is listed first.
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                modifier = Modifier.fillMaxWidth().testTag("editor_layer_manager"),
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("طبقات المشهد", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    scene.elements.size.toString() + " عناصر • الأعلى يظهر فوق العناصر الأخرى",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        TextButton(
                            onClick = { showLayerPanel = !showLayerPanel },
                            enabled = !isPlaying,
                            modifier = Modifier.testTag("editor_layer_toggle"),
                        ) {
                            Text(if (showLayerPanel) "إخفاء الطبقات" else "عرض الطبقات")
                        }
                    }
                    AnimatedVisibility(visible = showLayerPanel) {
                        if (orderedLayers.isEmpty()) {
                            Text(
                                "لا توجد عناصر في هذا المشهد بعد. أضف نصاً أو رسمة أو صورة لتظهر هنا.",
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                orderedLayers.forEachIndexed { layerIndex, element ->
                                    val selected = element.id == selectedElementId
                                    val layerTitle = when (element.type) {
                                        ElementType.TEXT -> element.text.ifBlank { "نص بدون محتوى" }
                                        ElementType.IMAGE -> element.text.ifBlank { "صورة مستوردة" }
                                        ElementType.SKETCH -> "رسمة: " + element.sketchId
                                        ElementType.SHAPE -> element.shapeKind.labelAr
                                        ElementType.FREEHAND -> "رسم يدوي"
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            )
                                            .clickable(enabled = !isPlaying) { onSelectElement(element.id) }
                                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                            .testTag("editor_layer_item_" + layerIndex),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                layerTitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                element.type.labelAr + " • Z" + element.zIndex + " • " +
                                                    String.format("%.1f", element.startTimeSec) + "–" +
                                                    String.format("%.1f", element.startTimeSec + element.durationSec) + "ث",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                        IconButton(
                                            onClick = { onToggleElementVisibility(element.id) },
                                            enabled = !isPlaying,
                                            modifier = Modifier.size(36.dp).testTag("editor_layer_visibility_" + layerIndex),
                                        ) {
                                            Icon(
                                                if (element.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                                contentDescription = if (element.isVisible) "إخفاء الطبقة" else "إظهار الطبقة",
                                                tint = if (element.isVisible) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onToggleElementLock(element.id) },
                                            enabled = !isPlaying,
                                            modifier = Modifier.size(36.dp).testTag("editor_layer_lock_" + layerIndex),
                                        ) {
                                            Icon(
                                                if (element.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                                contentDescription = if (element.isLocked) "إلغاء قفل الطبقة" else "قفل الطبقة",
                                                tint = if (element.isLocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onReorderElementZ(element.id, true) },
                                            enabled = !isPlaying && layerIndex > 0,
                                            modifier = Modifier.size(36.dp).testTag("editor_layer_forward_" + layerIndex),
                                        ) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "تقديم الطبقة", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onReorderElementZ(element.id, false) },
                                            enabled = !isPlaying && layerIndex < orderedLayers.lastIndex,
                                            modifier = Modifier.size(36.dp).testTag("editor_layer_backward_" + layerIndex),
                                        ) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "إرسال الطبقة للخلف", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onDeleteElement(element.id) },
                                            enabled = !isPlaying,
                                            modifier = Modifier.size(36.dp).testTag("editor_layer_delete_" + layerIndex),
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "حذف الطبقة",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            EditorSectionHeading("الخط الزمني", "حرّك بداية العناصر ومدتها، وعدّل مسارات الصوت والكاميرا.")

            // Multi-Track Timeline Strip
            TimelineStrip(
                scene = scene,
                currentTimeSec = currentTimeSec,
                selectedElementId = selectedElementId,
                onSelectElement = { id ->
                    onSelectElement(id)
                },
                onSeek = onSeek,
                onSplitElement = onSplitElement,
                onDuplicateElement = onDuplicateElement,
                onDeleteElement = onDeleteElement,
                onToggleElementVisibility = onToggleElementVisibility,
                onToggleElementLock = onToggleElementLock,
                onUpdateElement = onUpdateElement,
                onUpdateAudioClip = onUpdateAudioClip,
                onUpdateVideoClip = onUpdateVideoClip,
                onDeleteVideoClip = onDeleteVideoClip,
                onEditCamera = { showCameraSheet = true },
                onOpenAudio = { showAudioSheet = true },
            )

            EditorSectionHeading("إعدادات مظهر المشهد", "اختر اتجاه الفيديو ونمط اللوحة وأسلوب اليد.")

            // Quick Orientation Toggle (Vertical 9:16 / Horizontal 16:9 / Square 1:1)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(AspectRatioPreset.entries) { _, ar ->
                    FilterChip(
                        selected = project.aspectRatio == ar,
                        onClick = { onChangeAspect(ar) },
                        label = { Text(ar.orientationLabelAr) },
                        modifier = Modifier.testTag("editor_aspect_${ar.id}"),
                    )
                }
                itemsIndexed(HandStyle.entries) { _, h ->
                    FilterChip(
                        selected = project.handStyle == h,
                        onClick = { onChangeHand(h) },
                        label = { Text(h.labelAr) },
                    )
                }
                itemsIndexed(BoardTheme.entries) { _, t ->
                    FilterChip(
                        selected = project.boardTheme == t,
                        onClick = { onChangeTheme(t) },
                        label = { Text(t.labelAr) },
                    )
                }
            }

            EditorSectionHeading("ترتيب المشاهد", "أضف المشاهد وبدّل ترتيبها واضبط إعدادات كل مشهد.")

            // Scenes filmstrip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("المشاهد (${project.scenes.size})", style = MaterialTheme.typography.titleMedium)
                Row {
                    TextButton(onClick = { showCameraSheet = true }) { Text("إعداد المشهد") }
                    TextButton(onClick = onAddScene) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("مشهد جديد")
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
                itemsIndexed(project.scenes, key = { _, s -> s.id }) { idx, s ->
                    val selected = idx == safeIndex
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.width(136.dp).clip(RoundedCornerShape(14.dp)).clickable { onSelectScene(idx) },
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${idx + 1}. ${s.title}", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${s.elements.size} عناصر • ${s.durationSec.toInt()}ث", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (selected) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    IconButton(onClick = { onMoveScene(idx, -1) }, enabled = idx > 0) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "تقديم", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { onMoveScene(idx, 1) }, enabled = idx < project.scenes.lastIndex) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "تأخير", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            EditorSectionHeading("تصدير الفيديو", "راجع إعدادات الجودة والإطارات ثم صدّر ملف MP4.")

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("توليد فيديو كامل بمزوّد ذكاء اصطناعي", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "اجمع مطالب جميع المشاهد في حزمة واحدة جاهزة للنسخ إلى مزوّد توليد فيديو خارجي. بعد توليد المقاطع هناك، استوردها إلى مكتبة الوسائط وأضفها إلى الخط الزمني.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onCopyAiVideoPromptPack,
                        modifier = Modifier.fillMaxWidth().testTag("copy_ai_video_prompt_pack"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("نسخ حزمة مطالب الفيديو لكل المشاهد")
                    }
                }
            }

            // Export Controls (720p / 1080p MP4 with real Audio Muxing & Validation)
            AnimatedVisibility(visible = exportState is ExportState.Exporting) {
                val st = exportState as? ExportState.Exporting
                if (st != null) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(st.statusLabel.ifBlank { "جاري تصدير MP4 (${st.sceneIndex + 1}/${st.totalScenes})..." }, style = MaterialTheme.typography.titleSmall)
                                Text("${(st.progress * 100).toInt()}%", fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(progress = { st.progress }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
                            TextButton(onClick = onCancelExport, modifier = Modifier.align(Alignment.End)) { Text("إلغاء") }
                        }
                    }
                }
            }
            AnimatedVisibility(visible = exportState is ExportState.Error) {
                val err = exportState as? ExportState.Error
                if (err != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("editor_export_error_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تعذر تصدير الفيديو", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                                Text(err.message, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                            TextButton(onClick = onExportMp4) { Text("إعادة المحاولة") }
                            IconButton(onClick = onDismissExport) { Icon(Icons.Rounded.Close, contentDescription = "إغلاق") }
                        }
                    }
                }
            }
            AnimatedVisibility(visible = exportState is ExportState.Success) {
                val ok = exportState as? ExportState.Success
                if (ok != null) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تم تصدير الفيديو!", style = MaterialTheme.typography.titleSmall)
                                Text("Movies/AcademiyatStudio/${ok.displayName}", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val sizeMb = if (ok.fileSizeBytes > 0L) String.format("%.2f MB", ok.fileSizeBytes / (1024f * 1024f)) else ""
                                val audioNote = if (ok.hasAudio) "مع الصوت (AAC)" else "بدون صوت"
                                val durNote = if (ok.durationMs > 0L) "${String.format("%.1f", ok.durationMs / 1000f)}ث" else ""
                                val summary = listOf(ok.codecLabel, audioNote, durNote, sizeMb).filter { it.isNotBlank() }.joinToString(" • ")
                                Text(summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            }
                            IconButton(onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "video/mp4"
                                    putExtra(Intent.EXTRA_STREAM, Uri.parse(ok.uriString))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "مشاركة فيديو Academiyat"))
                            }) { Icon(Icons.Rounded.Share, contentDescription = "مشاركة") }
                            IconButton(onClick = onDismissExport) { Icon(Icons.Rounded.Close, contentDescription = "إغلاق") }
                        }
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                itemsIndexed(ExportResolution.entries) { _, res ->
                    val enabled = res != ExportResolution.FHD_1080P || supports1080p
                    FilterChip(
                        selected = exportResolution == res,
                        enabled = enabled,
                        onClick = { onSetExportResolution(res) },
                        label = { Text(if (enabled) res.id else "${res.id} غير مدعوم") },
                    )
                }
                itemsIndexed(listOf(24, 25, 30)) { _, fps ->
                    FilterChip(
                        selected = exportFps == fps,
                        onClick = { onSetExportFps(fps) },
                        label = { Text("${fps}fps") },
                    )
                }
                if (supportsHevc) {
                    item {
                        FilterChip(
                            selected = preferHevc,
                            onClick = { onSetPreferHevc(!preferHevc) },
                            label = { Text("H.265") },
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (freeStorageMb > 0L) {
                    Text(
                        "المساحة المتاحة: $freeStorageMb MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = onExportMp4,
                    enabled = exportState !is ExportState.Exporting,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.height(48.dp).testTag("editor_export_mp4"),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تصدير MP4")
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showInspector && selectedElement != null) {
        ElementInspectorSheet(
            element = selectedElement,
            sceneDurationSec = scene.durationSec,
            onUpdate = {
                onUpdateElement(it)
                showInspector = false
            },
            onDuplicate = {
                onDuplicateElement(selectedElement.id)
                showInspector = false
            },
            onDelete = {
                onDeleteElement(selectedElement.id)
                showInspector = false
            },
            onRemoveBackground = onRemoveImageBackground,
            onBringForward = { onReorderElementZ(selectedElement.id, true) },
            onSendBackward = { onReorderElementZ(selectedElement.id, false) },
            onDismiss = { showInspector = false },
        )
    }

    if (showShapePicker) {
        AlertDialog(
            onDismissRequest = { showShapePicker = false },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("مكتبة الأشكال")
                    Text(
                        "${ShapeKind.entries.size} شكلاً قابلاً للتحرير والتحريك",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShapeKind.entries.chunked(2).forEach { rowShapes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowShapes.forEach { kind ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        onAddShape(kind)
                                        showShapePicker = false
                                    },
                                    label = { Text(kind.labelAr) },
                                    modifier = Modifier.weight(1f).testTag("shape_picker_option_${kind.id}"),
                                )
                            }
                            if (rowShapes.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showShapePicker = false }) { Text("إغلاق") }
            },
        )
    }

    if (showCameraSheet) {
        CameraAndSceneSheet(
            scene = scene,
            onSave = { title, narration, subtitleText, showSubtitle, visualPrompt, videoPrompt, audioDirection, dur, startCam, endCam, transition, visualFilter ->
                onUpdateSceneMeta(title, narration, subtitleText, showSubtitle, visualPrompt, videoPrompt, audioDirection, dur, startCam, endCam, transition, visualFilter)
                showCameraSheet = false
            },
            onDeleteScene = {
                onDeleteScene()
                showCameraSheet = false
            },
            onDismiss = { showCameraSheet = false },
        )
    }

    if (showAudioSheet) {
        AudioStudioSheet(
            scene = scene,
            musicPath = project.musicPath,
            musicVolume = project.musicVolume,
            musicDuckingEnabled = project.musicDuckingEnabled,
            musicDuckingLevel = project.musicDuckingLevel,
            musicDuckingAttackMs = project.musicDuckingAttackMs,
            musicDuckingReleaseMs = project.musicDuckingReleaseMs,
            onMusicDuckingEnabledChange = onSetMusicDuckingEnabled,
            onMusicDuckingLevelChange = onSetMusicDuckingLevel,
            onMusicDuckingAttackChange = onSetMusicDuckingAttack,
            onMusicDuckingReleaseChange = onSetMusicDuckingRelease,
            isRecording = isRecordingAudio,
            elapsedSec = recordingElapsedSec,
            onStartRecord = onStartRecord,
            onStopRecord = onStopRecord,
            onPreviewClip = onPreviewClip,
            onDeleteClip = onDeleteClip,
            onUpdateClip = onUpdateAudioClip,
            onCleanClip = onCleanAudioClip,
            onPickMusic = { musicPicker.launch(arrayOf("audio/*")) },
            onPickSceneAudio = { kind ->
                pendingSceneAudioKind = kind
                sceneAudioPicker.launch(arrayOf("audio/*"))
            },
            onMusicVolumeChange = onMusicVolumeChange,
            onRemoveMusic = onRemoveMusic,
            onPermissionDenied = onPermissionDenied,
            onDismiss = { showAudioSheet = false },
            selectedGeminiVoice = selectedGeminiVoice,
            isGeneratingVoice = isGeneratingVoice,
            voiceStatusText = voiceStatusText,
            voiceErrorText = voiceErrorText,
            onSelectGeminiVoice = onSelectGeminiVoice,
            onGenerateGeminiVoiceScene = onGenerateGeminiVoiceScene,
            onGenerateGeminiVoiceAll = onGenerateGeminiVoiceAll,
        )
    }


    if (showAiVisualDialog) {
        val preview = aiVisualGenerationState.preview
        val previewBitmap = remember(preview?.imagePath) {
            preview?.imagePath?.let { BitmapFactory.decodeFile(it) }
        }
        AlertDialog(
            onDismissRequest = {
                showAiVisualDialog = false
                onClearAiVisualPreview()
            },
            title = { Text("مصمم الرسومات بالذكاء الاصطناعي") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "اكتب ما تريد تصميمه، واختر رسماً متجهياً أو شكلاً أو صورة. ستظهر المعاينة أولاً ثم تضيفها إلى الفيديو.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = aiVisualPrompt,
                        onValueChange = { aiVisualPrompt = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5,
                        enabled = !aiVisualGenerationState.isGenerating,
                        label = { Text("وصف التصميم") },
                        placeholder = { Text("مثال: رسم تعليمي يوضح تركيب الذرة مع الإلكترونات والمدارات بألوان واضحة") },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AiVisualKind.entries.forEach { kind ->
                            FilterChip(
                                selected = selectedAiVisualKind == kind,
                                enabled = !aiVisualGenerationState.isGenerating,
                                onClick = { selectedAiVisualKind = kind },
                                label = { Text(kind.labelAr) },
                            )
                        }
                    }
                    if (selectedAiVisualKind == AiVisualKind.IMAGE) {
                        Text(
                            "توليد الصور يستخدم نموذج Gemini Image السحابي، ويتطلب تفعيل متطلبات Firebase AI Logic والفوترة المناسبة.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    if (aiVisualGenerationState.isGenerating) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text(aiVisualGenerationState.statusText.orEmpty(), style = MaterialTheme.typography.labelMedium)
                    }
                    if (!aiVisualGenerationState.errorText.isNullOrBlank()) {
                        Text(
                            aiVisualGenerationState.errorText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    if (preview != null) {
                        Text("اطلب تعديلات على التصميم الحالي", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = aiVisualRevisionPrompt,
                            onValueChange = { aiVisualRevisionPrompt = it },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 4,
                            enabled = !aiVisualGenerationState.isGenerating,
                            label = { Text("ما الذي تريد تغييره؟") },
                            placeholder = { Text("مثال: غيّر لون الخلفية إلى الأزرق، كبّر العنصر الرئيسي، واحذف التفاصيل الزائدة") },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = { onReviseAiVisual(aiVisualRevisionPrompt); aiVisualRevisionPrompt = "" },
                                enabled = aiVisualRevisionPrompt.trim().length >= 3 && !aiVisualGenerationState.isGenerating,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تنفيذ التعديل")
                            }
                            if (aiVisualGenerationState.previousPreviews.isNotEmpty()) {
                                TextButton(onClick = onUndoAiVisualRevision, enabled = !aiVisualGenerationState.isGenerating) {
                                    Text("تراجع عن التعديل")
                                }
                            }
                        }
                        if (aiVisualGenerationState.previousPreviews.isNotEmpty()) {
                            Text(
                                "توجد ${aiVisualGenerationState.previousPreviews.size} نسخ سابقة محفوظة.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (preview != null) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(preview.title, style = MaterialTheme.typography.titleSmall)
                                if (preview.kind == AiVisualKind.IMAGE && previewBitmap != null) {
                                    Image(
                                        bitmap = previewBitmap.asImageBitmap(),
                                        contentDescription = preview.title,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(12.dp)),
                                    )
                                } else if (preview.strokes.isNotEmpty()) {
                                    Canvas(
                                        modifier = Modifier.fillMaxWidth().height(190.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        preview.strokes.forEach { stroke ->
                                            if (stroke.points.size >= 2) {
                                                val path = Path()
                                                stroke.points.forEachIndexed { index, point ->
                                                    val x = point.x / 100f * size.width
                                                    val y = point.y / 100f * size.height
                                                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                                }
                                                drawPath(
                                                    path = path,
                                                    color = Color(stroke.colorHex.toInt()),
                                                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        "تولّد الأصل، لكن تعذرت قراءة المعاينة. أعد التوليد.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                                Text(
                                    if (preview.kind == AiVisualKind.IMAGE) "سيُحفظ في مكتبة الوسائط ويُدرج في المشهد."
                                    else "${preview.strokes.size} مساراً متجهياً • سيُدرج مع حركة الرسم ويمكن تعديله وتحريكه.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (preview != null) {
                        TextButton(
                            onClick = {
                                onAddAiVisualPreview()
                                showAiVisualDialog = false
                            },
                            enabled = !aiVisualGenerationState.isGenerating,
                        ) { Text("إضافة إلى الفيديو") }
                    }
                    Button(
                        onClick = { onGenerateAiVisual(aiVisualPrompt, selectedAiVisualKind) },
                        enabled = aiVisualPrompt.trim().length >= 4 && !aiVisualGenerationState.isGenerating,
                    ) {
                        if (aiVisualGenerationState.isGenerating) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (preview == null) "توليد" else "توليد من جديد")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAiVisualDialog = false
                        onClearAiVisualPreview()
                    }
                ) { Text("إغلاق") }
            },
        )
    }

    if (showFreehandSheet) {
        FreehandCreateSheet(
            onSave = { strokes, hex ->
                onAddFreehand(strokes, hex)
                showFreehandSheet = false
            },
            onDismiss = { showFreehandSheet = false },
        )
    }
}

@Composable
private fun EditorSectionHeading(title: String, description: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 2.dp, end = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            description,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ToolPill(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}
