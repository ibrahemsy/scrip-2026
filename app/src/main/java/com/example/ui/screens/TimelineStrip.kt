package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.export.StudioAudioMixer
import com.example.model.AudioClip
import com.example.model.CanvasElement
import com.example.model.ElementType
import com.example.model.StudioScene
import com.example.model.VideoClip
import com.example.model.VideoLayerFitMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun TimelineStrip(
    scene: StudioScene,
    currentTimeSec: Float,
    selectedElementId: String?,
    onSelectElement: (String) -> Unit,
    onSeek: (Float) -> Unit = {},
    onSplitElement: (String, Float) -> Unit = { _, _ -> },
    onDuplicateElement: (String) -> Unit = {},
    onDeleteElement: (String) -> Unit = {},
    onToggleElementVisibility: (String) -> Unit = {},
    onToggleElementLock: (String) -> Unit = {},
    onEditCamera: () -> Unit,
    onOpenAudio: () -> Unit,
    onUpdateElement: (CanvasElement) -> Unit = {},
    onUpdateAudioClip: (AudioClip) -> Unit = {},
    onUpdateVideoClip: (VideoClip) -> Unit = {},
    onDeleteVideoClip: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var zoomPxPerSec by remember { mutableFloatStateOf(56f) }
    var snapToGrid by remember { mutableStateOf(true) }
    val pxPerSec: Dp = zoomPxPerSec.dp
    val density = LocalDensity.current
    val pxPerSecReal = with(density) { pxPerSec.toPx() }.coerceAtLeast(1f)
    val totalDuration = scene.durationSec.coerceAtLeast(TimelineTrimCalculator.MIN_DURATION_SEC)
    val totalWidth: Dp = (totalDuration * pxPerSec.value).dp
    val scroll = rememberScrollState()

    val sketchEls = scene.elements.filter { it.type == ElementType.SKETCH || it.type == ElementType.FREEHAND }
    val textEls = scene.elements.filter { it.type == ElementType.TEXT }
    val mediaEls = scene.elements.filter { it.type == ElementType.IMAGE || it.type == ElementType.SHAPE }
    val selectedElement = scene.elements.firstOrNull { it.id == selectedElementId }
    var selectedAudioClipId by remember(scene.id) { mutableStateOf<String?>(null) }
    val selectedAudioClip = scene.audioClips.firstOrNull { it.id == selectedAudioClipId }
    var selectedVideoClipId by remember(scene.id) { mutableStateOf<String?>(null) }
    val selectedVideoClip = scene.videoClips.firstOrNull { it.id == selectedVideoClipId }

    var selectedVideoAudioVolume by remember(selectedVideoClip?.id, selectedVideoClip?.audioVolume) {
        mutableFloatStateOf(selectedVideoClip?.audioVolume ?: 1f)
    }

    var selectedVideoCenterX by remember(selectedVideoClip?.id, selectedVideoClip?.centerX) {
        mutableFloatStateOf(selectedVideoClip?.centerX ?: 0.5f)
    }
    var selectedVideoCenterY by remember(selectedVideoClip?.id, selectedVideoClip?.centerY) {
        mutableFloatStateOf(selectedVideoClip?.centerY ?: 0.5f)
    }
    var selectedVideoWidth by remember(selectedVideoClip?.id, selectedVideoClip?.widthNorm) {
        mutableFloatStateOf(selectedVideoClip?.widthNorm ?: 1f)
    }
    var selectedVideoHeight by remember(selectedVideoClip?.id, selectedVideoClip?.heightNorm) {
        mutableFloatStateOf(selectedVideoClip?.heightNorm ?: 1f)
    }
    var selectedVideoOpacity by remember(selectedVideoClip?.id, selectedVideoClip?.opacity) {
        mutableFloatStateOf(selectedVideoClip?.opacity ?: 1f)
    }

    var selectedVideoFadeIn by remember(selectedVideoClip?.id, selectedVideoClip?.fadeInSec) {
        mutableFloatStateOf(selectedVideoClip?.fadeInSec ?: 0f)
    }
    var selectedVideoFadeOut by remember(selectedVideoClip?.id, selectedVideoClip?.fadeOutSec) {
        mutableFloatStateOf(selectedVideoClip?.fadeOutSec ?: 0f)
    }

    var selectedVideoRotation by remember(selectedVideoClip?.id, selectedVideoClip?.rotationDeg) {
        mutableFloatStateOf(selectedVideoClip?.rotationDeg ?: 0f)
    }

    var selectedVideoCropFocusX by remember(selectedVideoClip?.id, selectedVideoClip?.cropFocusX) {
        mutableFloatStateOf(selectedVideoClip?.cropFocusX ?: 0.5f)
    }
    var selectedVideoCropFocusY by remember(selectedVideoClip?.id, selectedVideoClip?.cropFocusY) {
        mutableFloatStateOf(selectedVideoClip?.cropFocusY ?: 0.5f)
    }

    fun applySnap(rawSec: Float): Float {
        val clamped = rawSec.coerceIn(0f, totalDuration)
        return if (snapToGrid) (clamped * 2f).roundToInt() / 2f else clamped
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth().testTag("pro_timeline_strip"),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Header with zoom, snap, and live playhead time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "الخط الزمني (${String.format("%.1f", scene.durationSec)} ث)",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        "المؤشر: ${String.format("%.1f", currentTimeSec)} ث${if (snapToGrid) " • محاذاة 0.5ث" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = snapToGrid,
                        onClick = { snapToGrid = !snapToGrid },
                        label = { Text("شبكة") },
                        leadingIcon = { Icon(Icons.Rounded.GridOn, contentDescription = null, modifier = Modifier.size(14.dp)) },
                        modifier = Modifier.testTag("timeline_snap_toggle"),
                    )
                    IconButton(
                        onClick = { zoomPxPerSec = (zoomPxPerSec - 14f).coerceAtLeast(36f) },
                        modifier = Modifier.testTag("timeline_zoom_out"),
                    ) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "تصغير الخط الزمني", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = { zoomPxPerSec = (zoomPxPerSec + 14f).coerceAtMost(112f) },
                        modifier = Modifier.testTag("timeline_zoom_in"),
                    ) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "تكبير الخط الزمني", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Selected clip quick actions (Split, Duplicate, Lock, Visibility, Delete)
            if (selectedElement != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                            Text(
                                "${selectedElement.type.labelAr}: ${String.format("%.1f", selectedElement.startTimeSec)}→${String.format("%.1f", selectedElement.startTimeSec + selectedElement.durationSec)}ث",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                when {
                                    selectedElement.isLocked -> "ألغِ قفل الطبقة أولاً لتعديل التوقيت بالسحب"
                                    else -> "اسحب مقبضي طرفي الشريط لتغيير البداية والنهاية"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onSplitElement(selectedElement.id, applySnap(currentTimeSec)) },
                                modifier = Modifier.testTag("timeline_split_btn"),
                            ) {
                                Icon(Icons.Rounded.ContentCut, contentDescription = "تقسيم عند المؤشر", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onDuplicateElement(selectedElement.id) },
                                modifier = Modifier.testTag("timeline_duplicate_btn"),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ العنصر", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onToggleElementVisibility(selectedElement.id) },
                                modifier = Modifier.testTag("timeline_visibility_btn"),
                            ) {
                                Icon(
                                    if (selectedElement.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = "إظهار أو إخفاء العنصر",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onToggleElementLock(selectedElement.id) },
                                modifier = Modifier.testTag("timeline_lock_btn"),
                            ) {
                                Icon(
                                    if (selectedElement.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = "قفل أو فتح العنصر",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onDeleteElement(selectedElement.id) },
                                modifier = Modifier.testTag("timeline_delete_btn"),
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف العنصر",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (selectedAudioClip != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("timeline_selected_audio_clip"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${selectedAudioClip.kind.labelAr}: ${selectedAudioClip.label}", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${String.format("%.1f", selectedAudioClip.startTimeSec)}→${String.format("%.1f", selectedAudioClip.startTimeSec + selectedAudioClip.durationSec)}ث • مستوى الصوت ${(selectedAudioClip.volume * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "تلاشي ${String.format("%.1f", selectedAudioClip.fadeInSec)}ث / ${String.format("%.1f", selectedAudioClip.fadeOutSec)}ث • ${if (selectedAudioClip.volumeAutomation.size == 5) "منحنى 5 نقاط" else "مستوى ثابت"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onUpdateAudioClip(selectedAudioClip.copy(isMuted = !selectedAudioClip.isMuted)) }, modifier = Modifier.testTag("timeline_audio_mute")) {
                            Icon(if (selectedAudioClip.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, contentDescription = if (selectedAudioClip.isMuted) "إلغاء كتم المقطع" else "كتم المقطع")
                        }
                        IconButton(onClick = onOpenAudio, modifier = Modifier.testTag("timeline_audio_settings")) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = "فتح أدوات الصوت")
                        }
                    }
                }
            }

            if (selectedVideoClip != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("timeline_selected_video_clip"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("فيديو: ${selectedVideoClip.label}", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${String.format("%.1f", selectedVideoClip.startTimeSec)}→${String.format("%.1f", selectedVideoClip.startTimeSec + selectedVideoClip.durationSec)}ث • قص المصدر من ${String.format("%.1f", selectedVideoClip.sourceStartSec)}ث",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text("اسحب جسم المقطع لنقله، أو المقبضين لتعديل القص.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    "صوت المصدر ${(selectedVideoAudioVolume * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        onUpdateVideoClip(selectedVideoClip.copy(isAudioMuted = !selectedVideoClip.isAudioMuted))
                                    },
                                    modifier = Modifier.size(36.dp).testTag("timeline_video_audio_mute"),
                                ) {
                                    Icon(
                                        if (selectedVideoClip.isAudioMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                        contentDescription = if (selectedVideoClip.isAudioMuted) "تشغيل صوت الفيديو" else "كتم صوت الفيديو",
                                    )
                                }
                            }
                            Slider(
                                value = selectedVideoAudioVolume,
                                onValueChange = { selectedVideoAudioVolume = it },
                                onValueChangeFinished = {
                                    onUpdateVideoClip(selectedVideoClip.copy(audioVolume = selectedVideoAudioVolume))
                                },
                                valueRange = 0f..1f,
                                modifier = Modifier.fillMaxWidth().testTag("timeline_video_audio_volume"),
                            )
                            Text("طبقة الفيديو والمسار المرئي", style = MaterialTheme.typography.labelMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                (0..3).forEach { track ->
                                    FilterChip(
                                        selected = selectedVideoClip.trackIndex == track,
                                        onClick = {
                                            val updated = when {
                                                track == 0 -> selectedVideoClip.copy(
                                                    trackIndex = 0,
                                                    centerX = 0.5f,
                                                    centerY = 0.5f,
                                                    widthNorm = 1f,
                                                    heightNorm = 1f,
                                                )
                                                selectedVideoClip.trackIndex == 0 -> {
                                                    val position = when (track) {
                                                        1 -> 0.76f to 0.24f
                                                        2 -> 0.24f to 0.24f
                                                        else -> 0.76f to 0.76f
                                                    }
                                                    selectedVideoClip.copy(
                                                        trackIndex = track,
                                                        centerX = position.first,
                                                        centerY = position.second,
                                                        widthNorm = 0.36f,
                                                        heightNorm = 0.36f,
                                                    )
                                                }
                                                else -> selectedVideoClip.copy(trackIndex = track)
                                            }
                                            onUpdateVideoClip(updated)
                                        },
                                        label = { Text("مسار ${track + 1}") },
                                        modifier = Modifier.testTag("video_track_select_$track"),
                                    )
                                }
                            }
                            Text("طريقة احتواء الفيديو داخل الإطار", style = MaterialTheme.typography.labelMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                VideoLayerFitMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = selectedVideoClip.fitMode == mode,
                                        onClick = { onUpdateVideoClip(selectedVideoClip.copy(fitMode = mode)) },
                                        label = { Text(mode.labelAr) },
                                        modifier = Modifier.testTag("video_layer_fit_${mode.id}"),
                                    )
                                }
                            }
                            Text("نقطة التركيز داخل القص (تعمل في وضع ملء مع قص)", style = MaterialTheme.typography.labelMedium)
                            Text("تركيز القص الأفقي: ${(selectedVideoCropFocusX * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = selectedVideoCropFocusX,
                                onValueChange = { selectedVideoCropFocusX = it },
                                onValueChangeFinished = {
                                    onUpdateVideoClip(selectedVideoClip.copy(cropFocusX = selectedVideoCropFocusX))
                                },
                                valueRange = 0f..1f,
                                enabled = selectedVideoClip.fitMode == VideoLayerFitMode.COVER,
                                modifier = Modifier.fillMaxWidth().testTag("video_layer_crop_focus_x"),
                            )
                            Text("تركيز القص العمودي: ${(selectedVideoCropFocusY * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = selectedVideoCropFocusY,
                                onValueChange = { selectedVideoCropFocusY = it },
                                onValueChangeFinished = {
                                    onUpdateVideoClip(selectedVideoClip.copy(cropFocusY = selectedVideoCropFocusY))
                                },
                                valueRange = 0f..1f,
                                enabled = selectedVideoClip.fitMode == VideoLayerFitMode.COVER,
                                modifier = Modifier.fillMaxWidth().testTag("video_layer_crop_focus_y"),
                            )
                            Text("الموضع الأفقي ${(selectedVideoCenterX * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = selectedVideoCenterX,
                                onValueChange = { selectedVideoCenterX = it },
                                onValueChangeFinished = {
                                    onUpdateVideoClip(selectedVideoClip.copy(centerX = selectedVideoCenterX))
                                },
                                valueRange = 0f..1f,
                                modifier = Modifier.fillMaxWidth().testTag("video_layer_center_x"),
                            )
                            Text("الموضع العمودي ${(selectedVideoCenterY * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = selectedVideoCenterY,
                                onValueChange = { selectedVideoCenterY = it },
                                onValueChangeFinished = {
                                    onUpdateVideoClip(selectedVideoClip.copy(centerY = selectedVideoCenterY))
                                },
                                valueRange = 0f..1f,
                                modifier = Modifier.fillMaxWidth().testTag("video_layer_center_y"),
                            )
                            Text("العرض ${(selectedVideoWidth * 100).toInt()}% • الارتفاع ${(selectedVideoHeight * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Slider(
                                    value = selectedVideoWidth,
                                    onValueChange = { selectedVideoWidth = it },
                                    onValueChangeFinished = {
                                        onUpdateVideoClip(selectedVideoClip.copy(widthNorm = selectedVideoWidth))
                                    },
                                    valueRange = 0.1f..1f,
                                    modifier = Modifier.weight(1f).testTag("video_layer_width"),
                                )
                                Slider(
                                    value = selectedVideoHeight,
                                    onValueChange = { selectedVideoHeight = it },
                                    onValueChangeFinished = {
                                        onUpdateVideoClip(selectedVideoClip.copy(heightNorm = selectedVideoHeight))
                                    },
                                    valueRange = 0.1f..1f,
                                    modifier = Modifier.weight(1f).testTag("video_layer_height"),
                                )
                            }
                            Text("الشفافية ${(selectedVideoOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = selectedVideoOpacity,
                                onValueChange = { selectedVideoOpacity = it },
                                onValueChangeFinished = {
                                    onUpdateVideoClip(selectedVideoClip.copy(opacity = selectedVideoOpacity))
                                },
                                valueRange = 0f..1f,
                                modifier = Modifier.fillMaxWidth().testTag("video_layer_opacity"),
                            )
                            val maxFadeSeconds = selectedVideoClip.durationSec.coerceAtMost(3f).coerceAtLeast(0.5f)
                            Text("تلاشي بصري عند البداية: ${String.format("%.1f", selectedVideoFadeIn)} ث", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = selectedVideoFadeIn.coerceIn(0f, maxFadeSeconds),
                                onValueChange = { selectedVideoFadeIn = it },
                                onValueChangeFinished = {
                                    onUpdateVideoClip(selectedVideoClip.copy(fadeInSec = selectedVideoFadeIn))
                                },
                                valueRange = 0f..maxFadeSeconds,
                                modifier = Modifier.fillMaxWidth().testTag("video_layer_fade_in"),
                            )
                            Text("تلاشي بصري عند النهاية: ${String.format("%.1f", selectedVideoFadeOut)} ث", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = selectedVideoFadeOut.coerceIn(0f, maxFadeSeconds),
                                onValueChange = { selectedVideoFadeOut = it },
                                onValueChangeFinished = {
                                    onUpdateVideoClip(selectedVideoClip.copy(fadeOutSec = selectedVideoFadeOut))
                                },
                                valueRange = 0f..maxFadeSeconds,
                                modifier = Modifier.fillMaxWidth().testTag("video_layer_fade_out"),
                            )
                            Text("تدوير الطبقة: ${selectedVideoRotation.toInt()}°", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = selectedVideoRotation,
                                onValueChange = { selectedVideoRotation = it },
                                onValueChangeFinished = {
                                    onUpdateVideoClip(selectedVideoClip.copy(rotationDeg = selectedVideoRotation))
                                },
                                valueRange = -180f..180f,
                                modifier = Modifier.fillMaxWidth().testTag("video_layer_rotation"),
                            )
                        }
                        IconButton(
                            onClick = {
                                onDeleteVideoClip(selectedVideoClip.id)
                                selectedVideoClipId = null
                            },
                            modifier = Modifier.testTag("timeline_video_delete"),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف مقطع الفيديو", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                // Fixed track headers column
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.width(68.dp)) {
                    Spacer(Modifier.height(22.dp))
                    TrackHeader(Icons.Rounded.Brush, "الرسوم")
                    TrackHeader(Icons.Rounded.TextFields, "النصوص")
                    TrackHeader(Icons.Rounded.Image, "وسائط")
                    repeat(4) { track -> TrackHeader(Icons.Rounded.Videocam, "فيديو ${track + 1}") }
                    TrackHeader(Icons.Rounded.Videocam, "كاميرا")
                    TrackHeader(Icons.Rounded.Mic, "الصوت")
                }

                // Horizontally scrollable tracks & interactive playhead
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(scroll)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.width(totalWidth),
                    ) {
                        // Interactive Time Ruler (tap or drag to scrub)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .pointerInput(totalDuration, pxPerSecReal, snapToGrid) {
                                    detectTapGestures { offset ->
                                        onSeek(applySnap(offset.x / pxPerSecReal))
                                    }
                                }
                                .pointerInput(totalDuration, pxPerSecReal, snapToGrid) {
                                    detectHorizontalDragGestures { change, _ ->
                                        change.consume()
                                        onSeek(applySnap(change.position.x / pxPerSecReal))
                                    }
                                },
                        ) {
                            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                val secs = totalDuration.toInt().coerceAtLeast(1)
                                for (s in 0..secs) {
                                    Text(
                                        text = "${s}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(pxPerSec).padding(start = 3.dp),
                                    )
                                }
                            }
                        }

                        // Sketches track
                        ElementTrackRow(
                            elements = sketchEls,
                            pxPerSec = pxPerSec,
                            barColor = Color(0xFFD97706),
                            selectedElementId = selectedElementId,
                            onSelectElement = onSelectElement,
                            totalDurationSec = totalDuration,
                            pxPerSecReal = pxPerSecReal,
                            snapIntervalSec = if (snapToGrid) 0.5f else null,
                            onUpdateElement = onUpdateElement,
                        )
                        // Texts track
                        ElementTrackRow(
                            elements = textEls,
                            pxPerSec = pxPerSec,
                            barColor = Color(0xFF14213D),
                            selectedElementId = selectedElementId,
                            onSelectElement = onSelectElement,
                            totalDurationSec = totalDuration,
                            pxPerSecReal = pxPerSecReal,
                            snapIntervalSec = if (snapToGrid) 0.5f else null,
                            onUpdateElement = onUpdateElement,
                        )
                        // Images / shapes track
                        ElementTrackRow(
                            elements = mediaEls,
                            pxPerSec = pxPerSec,
                            barColor = Color(0xFF0F766E),
                            selectedElementId = selectedElementId,
                            onSelectElement = onSelectElement,
                            totalDurationSec = totalDuration,
                            pxPerSecReal = pxPerSecReal,
                            snapIntervalSec = if (snapToGrid) 0.5f else null,
                            onUpdateElement = onUpdateElement,
                        )

                        // Four independent visual lanes. Higher lane numbers composite above lower lanes.
                        VideoTrackRow(
                            trackIndex = 0,
                            clips = scene.videoClips.filter { it.trackIndex == 0 },
                            pxPerSec = pxPerSec,
                            pxPerSecReal = pxPerSecReal,
                            totalDurationSec = totalDuration,
                            snapIntervalSec = if (snapToGrid) 0.5f else null,
                            selectedClipId = selectedVideoClipId,
                            onSelectClip = { selectedVideoClipId = it },
                            onUpdateClip = onUpdateVideoClip,
                        )
                        VideoTrackRow(
                            trackIndex = 1,
                            clips = scene.videoClips.filter { it.trackIndex == 1 },
                            pxPerSec = pxPerSec,
                            pxPerSecReal = pxPerSecReal,
                            totalDurationSec = totalDuration,
                            snapIntervalSec = if (snapToGrid) 0.5f else null,
                            selectedClipId = selectedVideoClipId,
                            onSelectClip = { selectedVideoClipId = it },
                            onUpdateClip = onUpdateVideoClip,
                        )
                        VideoTrackRow(
                            trackIndex = 2,
                            clips = scene.videoClips.filter { it.trackIndex == 2 },
                            pxPerSec = pxPerSec,
                            pxPerSecReal = pxPerSecReal,
                            totalDurationSec = totalDuration,
                            snapIntervalSec = if (snapToGrid) 0.5f else null,
                            selectedClipId = selectedVideoClipId,
                            onSelectClip = { selectedVideoClipId = it },
                            onUpdateClip = onUpdateVideoClip,
                        )
                        VideoTrackRow(
                            trackIndex = 3,
                            clips = scene.videoClips.filter { it.trackIndex == 3 },
                            pxPerSec = pxPerSec,
                            pxPerSecReal = pxPerSecReal,
                            totalDurationSec = totalDuration,
                            snapIntervalSec = if (snapToGrid) 0.5f else null,
                            selectedClipId = selectedVideoClipId,
                            onSelectClip = { selectedVideoClipId = it },
                            onUpdateClip = onUpdateVideoClip,
                        )

                        // Camera track bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF4338CA).copy(alpha = 0.16f))
                                .clickable { onEditCamera() }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("● البداية • ${String.format("%.2f", scene.cameraStart.zoom)}×", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4338CA))
                                    Text("أفقي ${String.format("%.2f", scene.cameraStart.panX)} • عمودي ${String.format("%.2f", scene.cameraStart.panY)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("→", color = Color(0xFF4338CA), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("النهاية • ${String.format("%.2f", scene.cameraEnd.zoom)}×", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4338CA))
                                    Text("أفقي ${String.format("%.2f", scene.cameraEnd.panX)} • عمودي ${String.format("%.2f", scene.cameraEnd.panY)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        // Audio track bar with real WAV waveform peak previews
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFDC4C3E).copy(alpha = 0.12f))
                                .clickable { onOpenAudio() },
                        ) {
                            if (scene.audioClips.isEmpty()) {
                                Text(
                                    text = if (scene.narration.isNotBlank()) "تعليق صوتي تلقائي — اضغط للتسجيل أو صوت جميني" else "اضغط لتسجيل صوت أو توليد صوت جميني",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFDC4C3E),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(horizontal = 8.dp),
                                )
                            } else {
                                scene.audioClips.forEach { clip ->
                                    AudioClipBar(
                                        clip = clip,
                                        pxPerSec = pxPerSec,
                                        pxPerSecReal = pxPerSecReal,
                                        totalDurationSec = totalDuration,
                                        snapIntervalSec = if (snapToGrid) 0.5f else null,
                                        selected = selectedAudioClipId == clip.id,
                                        onSelect = { selectedAudioClipId = clip.id },
                                        onUpdateClip = onUpdateAudioClip,
                                    )
                                }
                            }
                        }
                    }

                    // Live red playhead vertical indicator
                    val playheadOffset = (currentTimeSec.coerceIn(0f, totalDuration) * pxPerSec.value).dp
                    Box(
                        modifier = Modifier
                            .offset(x = playheadOffset)
                            .width(2.5.dp)
                            .height(356.dp)
                            .background(Color(0xFFDC4C3E))
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoTrackRow(
    trackIndex: Int,
    clips: List<VideoClip>,
    pxPerSec: Dp,
    pxPerSecReal: Float,
    totalDurationSec: Float,
    snapIntervalSec: Float?,
    selectedClipId: String?,
    onSelectClip: (String) -> Unit,
    onUpdateClip: (VideoClip) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF2563EB).copy(alpha = 0.12f)),
    ) {
        if (clips.isEmpty()) {
            Text(
                "المسار ${trackIndex + 1} — أضف مقطعاً أو انقله إلى هنا",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF2563EB),
                modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 8.dp),
            )
        } else {
            clips.forEach { clip ->
                VideoClipBar(
                    clip = clip,
                    pxPerSec = pxPerSec,
                    pxPerSecReal = pxPerSecReal,
                    totalDurationSec = totalDurationSec,
                    snapIntervalSec = snapIntervalSec,
                    selected = selectedClipId == clip.id,
                    onSelect = { onSelectClip(clip.id) },
                    onUpdateClip = onUpdateClip,
                )
            }
        }
    }
}

@Composable
private fun VideoClipBar(
    clip: VideoClip,
    pxPerSec: Dp,
    pxPerSecReal: Float,
    totalDurationSec: Float,
    snapIntervalSec: Float?,
    selected: Boolean,
    onSelect: () -> Unit,
    onUpdateClip: (VideoClip) -> Unit,
) {
    var previewClip by remember(clip.id) { mutableStateOf<VideoClip?>(null) }
    val shown = previewClip ?: clip
    val shownLeft = (shown.startTimeSec * pxPerSec.value).dp
    val shownWidth = (shown.durationSec * pxPerSec.value).dp.coerceAtLeast(42.dp)

    fun snap(value: Float): Float =
        if (snapIntervalSec != null) (value / snapIntervalSec).roundToInt() * snapIntervalSec else value

    Box(
        modifier = Modifier
            .offset(x = shownLeft)
            .width(shownWidth)
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF2563EB))
            .then(if (selected) Modifier.border(2.dp, Color(0xFFFDE047), RoundedCornerShape(8.dp)) else Modifier)
            .clickable(onClick = onSelect)
            .testTag("timeline_video_clip_${clip.id}"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            clip.label,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (selected) 18.dp else 6.dp)
                .pointerInput(clip.id, clip.startTimeSec, clip.durationSec, pxPerSecReal, totalDurationSec, snapIntervalSec) {
                    var draggedPx = 0f
                    var latest = clip
                    detectHorizontalDragGestures(
                        onDragStart = { draggedPx = 0f; latest = clip; onSelect(); previewClip = clip },
                        onDragEnd = { if (latest.startTimeSec != clip.startTimeSec) onUpdateClip(latest); previewClip = null },
                        onDragCancel = { previewClip = null },
                    ) { change, dragAmount ->
                        change.consume()
                        draggedPx += dragAmount
                        val delta = snap(draggedPx / pxPerSecReal.coerceAtLeast(1f))
                        val maxStart = (totalDurationSec - clip.durationSec).coerceAtLeast(0f)
                        latest = clip.copy(startTimeSec = (clip.startTimeSec + delta).coerceIn(0f, maxStart))
                        previewClip = latest
                    }
                },
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(14.dp)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.28f), RoundedCornerShape(topStart = 7.dp, bottomStart = 7.dp))
                    .testTag("timeline_video_trim_start")
                    .pointerInput(clip.id, clip.startTimeSec, clip.durationSec, clip.sourceStartSec, pxPerSecReal, snapIntervalSec) {
                        var draggedPx = 0f
                        var latest = clip
                        detectHorizontalDragGestures(
                            onDragStart = { draggedPx = 0f; latest = clip; onSelect(); previewClip = clip },
                            onDragEnd = {
                                if (latest.startTimeSec != clip.startTimeSec || latest.sourceStartSec != clip.sourceStartSec) onUpdateClip(latest)
                                previewClip = null
                            },
                            onDragCancel = { previewClip = null },
                        ) { change, dragAmount ->
                            change.consume()
                            draggedPx += dragAmount
                            val raw = draggedPx / pxPerSecReal.coerceAtLeast(1f)
                            val delta = if (snapIntervalSec != null) {
                                (raw / snapIntervalSec).roundToInt() * snapIntervalSec
                            } else raw
                            val safeDelta = delta.coerceIn(
                                -minOf(clip.startTimeSec, clip.sourceStartSec),
                                minOf(clip.durationSec - 0.5f, clip.sourceDurationSec - clip.sourceStartSec - 0.5f).coerceAtLeast(0f),
                            )
                            latest = clip.copy(
                                startTimeSec = clip.startTimeSec + safeDelta,
                                durationSec = clip.durationSec - safeDelta,
                                sourceStartSec = clip.sourceStartSec + safeDelta,
                            )
                            previewClip = latest
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.width(7.dp).fillMaxHeight().padding(vertical = 7.dp)) {
                    drawLine(Color.White, Offset(size.width * 0.35f, 0f), Offset(size.width * 0.35f, size.height), strokeWidth = 1.5f)
                    drawLine(Color.White, Offset(size.width * 0.7f, 0f), Offset(size.width * 0.7f, size.height), strokeWidth = 1.5f)
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(14.dp)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.28f), RoundedCornerShape(topEnd = 7.dp, bottomEnd = 7.dp))
                    .testTag("timeline_video_trim_end")
                    .pointerInput(clip.id, clip.startTimeSec, clip.durationSec, clip.sourceStartSec, clip.sourceDurationSec, pxPerSecReal, totalDurationSec, snapIntervalSec) {
                        var draggedPx = 0f
                        var latest = clip
                        detectHorizontalDragGestures(
                            onDragStart = { draggedPx = 0f; latest = clip; onSelect(); previewClip = clip },
                            onDragEnd = { if (latest.durationSec != clip.durationSec) onUpdateClip(latest); previewClip = null },
                            onDragCancel = { previewClip = null },
                        ) { change, dragAmount ->
                            change.consume()
                            draggedPx += dragAmount
                            val raw = draggedPx / pxPerSecReal.coerceAtLeast(1f)
                            val delta = if (snapIntervalSec != null) {
                                (raw / snapIntervalSec).roundToInt() * snapIntervalSec
                            } else raw
                            val maxDuration = minOf(
                                totalDurationSec - clip.startTimeSec,
                                clip.sourceDurationSec - clip.sourceStartSec,
                            ).coerceAtLeast(0.5f)
                            latest = clip.copy(durationSec = (clip.durationSec + delta).coerceIn(0.5f, maxDuration))
                            previewClip = latest
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.width(7.dp).fillMaxHeight().padding(vertical = 7.dp)) {
                    drawLine(Color.White, Offset(size.width * 0.35f, 0f), Offset(size.width * 0.35f, size.height), strokeWidth = 1.5f)
                    drawLine(Color.White, Offset(size.width * 0.7f, 0f), Offset(size.width * 0.7f, size.height), strokeWidth = 1.5f)
                }
            }
        }
    }
}

@Composable
private fun AudioClipBar(
    clip: AudioClip,
    pxPerSec: Dp,
    pxPerSecReal: Float,
    totalDurationSec: Float,
    snapIntervalSec: Float?,
    selected: Boolean,
    onSelect: () -> Unit,
    onUpdateClip: (AudioClip) -> Unit,
) {
    val peaks by produceState(
        initialValue = emptyList(),
        key1 = clip.filePath,
        key2 = clip.sourceStartSec,
        key3 = clip.durationSec,
    ) {
        value = withContext(Dispatchers.IO) {
            StudioAudioMixer.readWaveformPeaks(
                clip.filePath,
                bucketCount = 32,
                sourceStartSec = clip.sourceStartSec,
                durationSec = clip.durationSec,
            )
        }
    }
    var previewClip by remember(clip.id) { mutableStateOf<AudioClip?>(null) }
    val shownClip = previewClip ?: clip

    Box(
        modifier = Modifier
            .offset(x = (shownClip.startTimeSec * pxPerSec.value).dp)
            .width((shownClip.durationSec * pxPerSec.value).dp.coerceAtLeast(48.dp))
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (clip.isMuted) Color.Gray else when (clip.kind.id) {
                    "music" -> Color(0xFF0F766E)
                    "sfx" -> Color(0xFF7C3AED)
                    else -> Color(0xFFDC4C3E)
                }
            )
            .then(if (selected) Modifier.border(2.dp, Color(0xFFFDE047), RoundedCornerShape(8.dp)) else Modifier)
            .clickable(onClick = onSelect)
            .testTag("timeline_audio_clip_${clip.id}"),
        contentAlignment = Alignment.Center,
    ) {
        if (peaks.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 3.dp, vertical = 4.dp)) {
                val step = size.width / peaks.size.coerceAtLeast(1)
                val midY = size.height / 2f
                peaks.forEachIndexed { idx, amp ->
                    val half = (size.height * 0.45f * amp).coerceAtLeast(2f)
                    val x = idx * step + step * 0.5f
                    drawLine(
                        color = Color.White.copy(alpha = 0.35f),
                        start = Offset(x, midY - half),
                        end = Offset(x, midY + half),
                        strokeWidth = (step * 0.55f).coerceIn(1.5f, 4f),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        if (clip.fadeInSec > 0f || clip.fadeOutSec > 0f || clip.volumeAutomation.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 2.dp)) {
                val controls = clip.volumeAutomation.takeIf { it.size == 5 } ?: List(5) { 1f }
                val duration = clip.durationSec.coerceAtLeast(0.01f)
                val envelope = Path()
                controls.forEachIndexed { index, level ->
                    val progress = index / 4f
                    val elapsed = progress * duration
                    val fadeInGain = if (clip.fadeInSec > 0f) {
                        (elapsed / clip.fadeInSec).coerceIn(0f, 1f)
                    } else 1f
                    val remaining = duration - elapsed
                    val fadeOutGain = if (clip.fadeOutSec > 0f) {
                        (remaining / clip.fadeOutSec).coerceIn(0f, 1f)
                    } else 1f
                    val gain = (level.coerceIn(0f, 1f) * fadeInGain.coerceAtMost(fadeOutGain))
                        .coerceIn(0f, 1f)
                    val x = progress * size.width
                    val y = size.height * (0.88f - gain * 0.24f)
                    if (index == 0) envelope.moveTo(x, y) else envelope.lineTo(x, y)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.95f),
                        radius = 2.2f,
                        center = Offset(x, y),
                    )
                }
                drawPath(
                    path = envelope,
                    color = Color.White.copy(alpha = 0.95f),
                    style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 18.dp)
                .pointerInput(clip.id, clip.startTimeSec, clip.durationSec, pxPerSecReal, totalDurationSec, snapIntervalSec) {
                    var draggedPx = 0f
                    var latest = clip
                    detectHorizontalDragGestures(
                        onDragStart = {
                            draggedPx = 0f
                            latest = clip
                            onSelect()
                            previewClip = clip
                        },
                        onDragEnd = {
                            if (latest.startTimeSec != clip.startTimeSec) onUpdateClip(latest)
                            previewClip = null
                        },
                        onDragCancel = { previewClip = null },
                    ) { change, dragAmount ->
                        change.consume()
                        draggedPx += dragAmount
                        val movedStart = AudioClipTimingCalculator.move(
                            startTimeSec = clip.startTimeSec,
                            durationSec = clip.durationSec,
                            deltaSec = draggedPx / pxPerSecReal.coerceAtLeast(1f),
                            sceneDurationSec = totalDurationSec,
                            snapIntervalSec = snapIntervalSec,
                        )
                        latest = clip.copy(startTimeSec = movedStart)
                        previewClip = latest
                    }
                },
        ) {
            Text(clip.label, color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(16.dp)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.28f), RoundedCornerShape(topStart = 7.dp, bottomStart = 7.dp))
                    .testTag("timeline_audio_trim_start")
                    .pointerInput(clip.id, clip.startTimeSec, clip.durationSec, clip.sourceStartSec, clip.sourceDurationSec, pxPerSecReal, totalDurationSec, snapIntervalSec) {
                        var draggedPx = 0f
                        var latest = clip
                        detectHorizontalDragGestures(
                            onDragStart = {
                                draggedPx = 0f
                                latest = clip
                                onSelect()
                                previewClip = clip
                            },
                            onDragEnd = {
                                if (latest != clip) onUpdateClip(latest)
                                previewClip = null
                            },
                            onDragCancel = { previewClip = null },
                        ) { change, dragAmount ->
                            change.consume()
                            draggedPx += dragAmount
                            val timing = AudioClipTimingCalculator.trimStart(
                                startTimeSec = clip.startTimeSec,
                                durationSec = clip.durationSec,
                                sourceStartSec = clip.sourceStartSec,
                                sourceDurationSec = clip.sourceDurationSec,
                                deltaSec = draggedPx / pxPerSecReal.coerceAtLeast(1f),
                                sceneDurationSec = totalDurationSec,
                                snapIntervalSec = snapIntervalSec,
                            )
                            latest = clip.copy(
                                startTimeSec = timing.startTimeSec,
                                durationSec = timing.durationSec,
                                sourceStartSec = timing.sourceStartSec,
                            )
                            previewClip = latest
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.width(7.dp).fillMaxHeight().padding(vertical = 7.dp)) {
                    drawLine(Color.White, Offset(size.width * 0.35f, 0f), Offset(size.width * 0.35f, size.height), strokeWidth = 1.5f)
                    drawLine(Color.White, Offset(size.width * 0.7f, 0f), Offset(size.width * 0.7f, size.height), strokeWidth = 1.5f)
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(16.dp)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.28f), RoundedCornerShape(topEnd = 7.dp, bottomEnd = 7.dp))
                    .testTag("timeline_audio_trim_end")
                    .pointerInput(clip.id, clip.startTimeSec, clip.durationSec, pxPerSecReal, totalDurationSec, snapIntervalSec) {
                        var draggedPx = 0f
                        var latest = clip
                        detectHorizontalDragGestures(
                            onDragStart = {
                                draggedPx = 0f
                                latest = clip
                                onSelect()
                                previewClip = clip
                            },
                            onDragEnd = {
                                if (latest.durationSec != clip.durationSec) onUpdateClip(latest)
                                previewClip = null
                            },
                            onDragCancel = { previewClip = null },
                        ) { change, dragAmount ->
                            change.consume()
                            draggedPx += dragAmount
                            val duration = AudioClipTimingCalculator.resizeEnd(
                                startTimeSec = clip.startTimeSec,
                                durationSec = clip.durationSec,
                                sourceStartSec = clip.sourceStartSec,
                                sourceDurationSec = clip.sourceDurationSec,
                                deltaSec = draggedPx / pxPerSecReal.coerceAtLeast(1f),
                                sceneDurationSec = totalDurationSec,
                                snapIntervalSec = snapIntervalSec,
                            )
                            latest = clip.copy(durationSec = duration)
                            previewClip = latest
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.width(7.dp).fillMaxHeight().padding(vertical = 7.dp)) {
                    drawLine(Color.White, Offset(size.width * 0.35f, 0f), Offset(size.width * 0.35f, size.height), strokeWidth = 1.5f)
                    drawLine(Color.White, Offset(size.width * 0.7f, 0f), Offset(size.width * 0.7f, size.height), strokeWidth = 1.5f)
                }
            }
        }
    }
}

@Composable
private fun TrackHeader(icon: ImageVector, label: String) {
    Row(
        modifier = Modifier.height(30.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun ElementTrackRow(
    elements: List<CanvasElement>,
    pxPerSec: Dp,
    barColor: Color,
    selectedElementId: String?,
    onSelectElement: (String) -> Unit,
    totalDurationSec: Float,
    pxPerSecReal: Float,
    snapIntervalSec: Float?,
    onUpdateElement: (CanvasElement) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
    ) {
        elements.forEach { element ->
            TimelineElementClip(
                element = element,
                pxPerSec = pxPerSec,
                pxPerSecReal = pxPerSecReal,
                barColor = barColor,
                selected = element.id == selectedElementId,
                totalDurationSec = totalDurationSec,
                snapIntervalSec = snapIntervalSec,
                onSelect = { onSelectElement(element.id) },
                onUpdateElement = onUpdateElement,
            )
        }
    }
}

@Composable
private fun TimelineElementClip(
    element: CanvasElement,
    pxPerSec: Dp,
    pxPerSecReal: Float,
    barColor: Color,
    selected: Boolean,
    totalDurationSec: Float,
    snapIntervalSec: Float?,
    onSelect: () -> Unit,
    onUpdateElement: (CanvasElement) -> Unit,
) {
    var previewElement by remember(element.id) { mutableStateOf<CanvasElement?>(null) }
    val shown = previewElement ?: element
    val left = (shown.startTimeSec * pxPerSec.value).dp
    val width = (shown.durationSec * pxPerSec.value).dp.coerceAtLeast(42.dp)
    val label = when (element.type) {
        ElementType.TEXT -> element.text.ifBlank { "نص" }
        ElementType.SKETCH -> element.sketchId
        ElementType.SHAPE -> element.shapeKind.labelAr
        ElementType.IMAGE -> element.text.ifBlank { "صورة" }
        ElementType.FREEHAND -> "رسم حر"
    }

    Surface(
        color = if (element.isVisible) barColor.copy(alpha = if (selected) 1f else 0.78f) else Color.Gray.copy(alpha = 0.45f),
        shape = RoundedCornerShape(8.dp),
        border = if (selected) BorderStroke(2.dp, Color(0xFFFDE047)) else null,
        modifier = Modifier
            .offset(x = left)
            .width(width)
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onSelect),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                if (element.isLocked) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(2.dp))
                }
                Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            if (selected && !element.isLocked) {
                TimelineTrimHandle(
                    element = element,
                    isStartHandle = true,
                    totalDurationSec = totalDurationSec,
                    pxPerSecReal = pxPerSecReal,
                    snapIntervalSec = snapIntervalSec,
                    onPreview = { previewElement = it },
                    onCommit = onUpdateElement,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
                TimelineTrimHandle(
                    element = element,
                    isStartHandle = false,
                    totalDurationSec = totalDurationSec,
                    pxPerSecReal = pxPerSecReal,
                    snapIntervalSec = snapIntervalSec,
                    onPreview = { previewElement = it },
                    onCommit = onUpdateElement,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }
    }
}

@Composable
private fun TimelineTrimHandle(
    element: CanvasElement,
    isStartHandle: Boolean,
    totalDurationSec: Float,
    pxPerSecReal: Float,
    snapIntervalSec: Float?,
    onPreview: (CanvasElement?) -> Unit,
    onCommit: (CanvasElement) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(14.dp)
            .fillMaxHeight()
            .background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(5.dp))
            .pointerInput(
                element.id,
                element.startTimeSec,
                element.durationSec,
                totalDurationSec,
                pxPerSecReal,
                snapIntervalSec,
            ) {
                var draggedPx = 0f
                var latest = element
                detectHorizontalDragGestures(
                    onDragStart = {
                        draggedPx = 0f
                        latest = element
                        onPreview(element)
                    },
                    onDragEnd = {
                        if (latest.startTimeSec != element.startTimeSec ||
                            latest.durationSec != element.durationSec
                        ) {
                            onCommit(latest)
                        }
                        onPreview(null)
                    },
                    onDragCancel = {
                        onPreview(null)
                    },
                ) { change, dragAmount ->
                    change.consume()
                    draggedPx += dragAmount
                    val deltaSec = draggedPx / pxPerSecReal.coerceAtLeast(1f)
                    val timing = if (isStartHandle) {
                        TimelineTrimCalculator.trimStart(
                            startTimeSec = element.startTimeSec,
                            durationSec = element.durationSec,
                            deltaSec = deltaSec,
                            sceneDurationSec = totalDurationSec,
                            snapIntervalSec = snapIntervalSec,
                        )
                    } else {
                        TimelineTrimCalculator.trimEnd(
                            startTimeSec = element.startTimeSec,
                            durationSec = element.durationSec,
                            deltaSec = deltaSec,
                            sceneDurationSec = totalDurationSec,
                            snapIntervalSec = snapIntervalSec,
                        )
                    }
                    latest = element.copy(
                        startTimeSec = timing.startTimeSec,
                        durationSec = timing.durationSec,
                    )
                    onPreview(latest)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.width(8.dp).fillMaxHeight().padding(vertical = 8.dp)) {
            val x1 = size.width * 0.34f
            val x2 = size.width * 0.66f
            drawLine(Color.White, androidx.compose.ui.geometry.Offset(x1, 0f), androidx.compose.ui.geometry.Offset(x1, size.height), strokeWidth = 1.5f)
            drawLine(Color.White, androidx.compose.ui.geometry.Offset(x2, 0f), androidx.compose.ui.geometry.Offset(x2, size.height), strokeWidth = 1.5f)
        }
    }
}
