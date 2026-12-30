package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.audio.GeminiVoicePreset
import com.example.model.AudioClip
import com.example.model.AudioKind
import com.example.model.CameraKeyframe
import com.example.model.CustomStroke
import com.example.model.StrokePoint
import com.example.model.StudioScene
import com.example.model.TransitionType
import com.example.model.SceneVisualFilter
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraAndSceneSheet(
    scene: StudioScene,
    onSave: (title: String, narration: String, subtitleText: String, showSubtitle: Boolean, visualPrompt: String, videoGenerationPrompt: String, audioDirection: String, durationSec: Float, startCam: CameraKeyframe, endCam: CameraKeyframe, transition: TransitionType, visualFilter: SceneVisualFilter) -> Unit,
    onDeleteScene: () -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember(scene.id) { mutableStateOf(scene.title) }
    var narration by remember(scene.id) { mutableStateOf(scene.narration) }
    var subtitleText by remember(scene.id) { mutableStateOf(scene.subtitleText) }
    var showSubtitle by remember(scene.id) { mutableStateOf(scene.showSubtitle) }
    var visualPrompt by remember(scene.id) { mutableStateOf(scene.visualPrompt) }
    var videoGenerationPrompt by remember(scene.id) { mutableStateOf(scene.videoGenerationPrompt) }
    var audioDirection by remember(scene.id) { mutableStateOf(scene.audioDirection) }
    var transition by remember(scene.id) { mutableStateOf(scene.transition) }
    var visualFilter by remember(scene.id) { mutableStateOf(scene.visualFilter) }
    var duration by remember(scene.id) { mutableFloatStateOf(scene.durationSec) }
    var startZoom by remember(scene.id) { mutableFloatStateOf(scene.cameraStart.zoom) }
    var endZoom by remember(scene.id) { mutableFloatStateOf(scene.cameraEnd.zoom) }
    var startPanX by remember(scene.id) { mutableFloatStateOf(scene.cameraStart.panX) }
    var endPanX by remember(scene.id) { mutableFloatStateOf(scene.cameraEnd.panX) }
    var startPanY by remember(scene.id) { mutableFloatStateOf(scene.cameraStart.panY) }
    var endPanY by remember(scene.id) { mutableFloatStateOf(scene.cameraEnd.panY) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("إعدادات المشهد والكاميرا", style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("اسم المشهد") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = narration,
                onValueChange = { narration = it },
                label = { Text("نص التعليق الصوتي (TTS)") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Text("الترجمة الظاهرة على الفيديو", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = subtitleText,
                onValueChange = { subtitleText = it },
                label = { Text("نص الترجمة") },
                placeholder = { Text("اكتب الترجمة التي تظهر أسفل المشهد") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Text("موجّه إنتاج المشهد بالذكاء الاصطناعي", style = MaterialTheme.typography.titleSmall)
            Text(
                "هذه تعليمات إنتاج قابلة للتعديل والنسخ إلى مزود توليد الصور أو الفيديو أو الصوت. حفظها لا يعني أن ملفاً مولداً قد أُنشئ.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = visualPrompt,
                onValueChange = { visualPrompt = it },
                label = { Text("التوجيه البصري / الصورة المرجعية") },
                placeholder = { Text("صف العناصر والأسلوب والإضاءة والتكوين المطلوب") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = videoGenerationPrompt,
                onValueChange = { videoGenerationPrompt = it },
                label = { Text("Prompt توليد مقطع الفيديو") },
                placeholder = { Text("صف الموضوع والحركة وحركة الكاميرا والعدسة والإضاءة") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = audioDirection,
                onValueChange = { audioDirection = it },
                label = { Text("توجيه الموسيقى والمؤثرات الصوتية") },
                placeholder = { Text("مثال: موسيقى وثائقية هادئة مع صوت المختبر في الخلفية") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("إظهار الترجمة في الفيديو", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "تُحرق الترجمة داخل إطار الفيديو وتظهر في المعاينة والتصدير.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = showSubtitle, onCheckedChange = { showSubtitle = it })
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("مدة المشهد", style = MaterialTheme.typography.titleSmall)
                Text("${String.format("%.1f", duration)} ثانية", color = MaterialTheme.colorScheme.secondary)
            }
            Slider(value = duration, onValueChange = { duration = it }, valueRange = 3f..25f)

            Text("مؤثر الانتقال إلى المشهد", style = MaterialTheme.typography.titleSmall)
            Text(
                "يُطبق التأثير عند الانتقال من المشهد السابق إلى هذا المشهد أثناء تصدير MP4.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    TransitionType.NONE,
                    TransitionType.FADE,
                    TransitionType.SLIDE_RTL,
                    TransitionType.ZOOM,
                ).forEach { option ->
                    FilterChip(
                        selected = transition == option,
                        onClick = { transition = option },
                        label = {
                            Text(
                                when (option) {
                                    TransitionType.NONE -> "مباشر"
                                    TransitionType.FADE -> "تلاشي"
                                    TransitionType.SLIDE_RTL -> "انزلاق"
                                    TransitionType.ZOOM -> "تقريب"
                                },
                            )
                        },
                    )
                }
            }

            Text("مرشح ألوان المشهد", style = MaterialTheme.typography.titleSmall)
            Text(
                "يطبق على كامل المشهد في المعاينة وتصدير MP4.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(SceneVisualFilter.entries) { option ->
                    FilterChip(
                        selected = visualFilter == option,
                        onClick = { visualFilter = option },
                        label = { Text(option.labelAr) },
                    )
                }
            }

            Text("حركة الكاميرا (Zoom & Pan)", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("تقريب البداية", style = MaterialTheme.typography.labelMedium)
                Text("${String.format("%.2f", startZoom)}x", style = MaterialTheme.typography.labelMedium)
            }
            Slider(value = startZoom, onValueChange = { startZoom = it }, valueRange = 0.7f..1.8f)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("تقريب النهاية", style = MaterialTheme.typography.labelMedium)
                Text("${String.format("%.2f", endZoom)}x", style = MaterialTheme.typography.labelMedium)
            }
            Slider(value = endZoom, onValueChange = { endZoom = it }, valueRange = 0.7f..1.8f)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("إزاحة أفقية (بداية → نهاية)", style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = { startZoom = 1f; endZoom = 1f; startPanX = 0f; endPanX = 0f; startPanY = 0f; endPanY = 0f }) {
                    Text("إعادة ضبط")
                }
            }
            Slider(value = startPanX, onValueChange = { startPanX = it }, valueRange = -0.3f..0.3f)
            Slider(value = endPanX, onValueChange = { endPanX = it }, valueRange = -0.3f..0.3f)
            Text("إزاحة عمودية (بداية → نهاية)", style = MaterialTheme.typography.labelMedium)
            Slider(value = startPanY, onValueChange = { startPanY = it }, valueRange = -0.3f..0.3f)
            Slider(value = endPanY, onValueChange = { endPanY = it }, valueRange = -0.3f..0.3f)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDeleteScene, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف المشهد", tint = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = {
                        onSave(
                            title,
                            narration,
                            subtitleText,
                            showSubtitle,
                            visualPrompt,
                            videoGenerationPrompt,
                            audioDirection,
                            duration,
                            CameraKeyframe(startZoom, startPanX, startPanY),
                            CameraKeyframe(endZoom, endPanX, endPanY),
                            transition,
                            visualFilter,
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("حفظ إعدادات المشهد")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioStudioSheet(
    scene: StudioScene,
    musicPath: String,
    musicVolume: Float,
    isRecording: Boolean,
    elapsedSec: Float,
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onPreviewClip: (AudioClip) -> Unit,
    onDeleteClip: (String) -> Unit,
    onUpdateClip: (AudioClip) -> Unit,
    onPickMusic: () -> Unit,
    onPickSceneAudio: (AudioKind) -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onRemoveMusic: () -> Unit,
    onPermissionDenied: () -> Unit,
    onDismiss: () -> Unit,
    selectedGeminiVoice: GeminiVoicePreset = GeminiVoicePreset.KORE,
    isGeneratingVoice: Boolean = false,
    voiceStatusText: String? = null,
    voiceErrorText: String? = null,
    onSelectGeminiVoice: (GeminiVoicePreset) -> Unit = {},
    onGenerateGeminiVoiceScene: () -> Unit = {},
    onGenerateGeminiVoiceAll: () -> Unit = {},
    musicDuckingEnabled: Boolean = true,
    musicDuckingLevel: Float = 0.45f,
    musicDuckingAttackMs: Int = 140,
    musicDuckingReleaseMs: Int = 420,
    onMusicDuckingEnabledChange: (Boolean) -> Unit = {},
    onMusicDuckingLevelChange: (Float) -> Unit = {},
    onMusicDuckingAttackChange: (Int) -> Unit = {},
    onMusicDuckingReleaseChange: (Int) -> Unit = {},
    onCleanClip: (AudioClip, Float) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    var sceneAudioKind by remember(scene.id) { mutableStateOf(AudioKind.SFX) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartRecord() else onPermissionDenied()
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (isRecording) onStopRecord()
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("استوديو الصوت والتعليق", style = MaterialTheme.typography.titleLarge)

            // Crisp Gemini AI Voice Card
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("صوت جميني الصافي (Gemini HD Voice)", style = MaterialTheme.typography.titleSmall)
                            Text("صوت طبيعي نقي عربي/إنجليزي/تركي يُدمج مباشرة بالمشهد.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GeminiVoicePreset.entries, key = { it.id }) { preset ->
                            FilterChip(
                                selected = selectedGeminiVoice == preset,
                                onClick = { onSelectGeminiVoice(preset) },
                                label = { Text("${preset.labelAr} • ${preset.toneAr}") },
                            )
                        }
                    }
                    if (!voiceErrorText.isNullOrBlank()) {
                        Text(voiceErrorText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onGenerateGeminiVoiceScene,
                            enabled = !isGeneratingVoice,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            if (isGeneratingVoice) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text(voiceStatusText ?: "جاري التوليد...", maxLines = 1)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("لهذا المشهد")
                            }
                        }
                        OutlinedButton(
                            onClick = onGenerateGeminiVoiceAll,
                            enabled = !isGeneratingVoice,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("لكل المشاهد")
                        }
                    }
                }
            }

            // Microphone Recording Card
            Surface(
                color = if (isRecording) MaterialTheme.colorScheme.error.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isRecording) "جاري تسجيل التعليق الصوتي..." else "تسجيل صوتي مباشر لهذا المشهد",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            if (isRecording) "المدة: ${String.format("%.1f", elapsedSec)} ثانية" else "يتزامن تلقائياً مع حركة اليد عند التشغيل.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = {
                            if (isRecording) {
                                onStopRecord()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) onStartRecord() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isRecording) "إيقاف" else "تسجيل")
                    }
                }
            }

            // Import independent audio clip for this scene.
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("إضافة ملف صوتي إلى هذا المشهد", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "استورد تعليقاً أو موسيقى خاصة بالمشهد أو مؤثراً صوتياً. سيُنسخ الملف إلى مساحة التطبيق ويظهر في الخط الزمني.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AudioKind.entries, key = { it.id }) { kind ->
                            FilterChip(
                                selected = sceneAudioKind == kind,
                                onClick = { sceneAudioKind = kind },
                                label = { Text(kind.labelAr) },
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onPickSceneAudio(sceneAudioKind) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("اختيار ملف صوتي من الجهاز")
                    }
                }
            }

            // Attached clips on this scene
            if (scene.audioClips.isNotEmpty()) {
                Text("المقاطع الصوتية المرفقة بالمشهد", style = MaterialTheme.typography.titleSmall)
                scene.audioClips.forEach { clip ->
                    val maxFade = (clip.durationSec / 2f).coerceAtLeast(0.01f)
                    val initialAutomation = clip.volumeAutomation.takeIf { it.size == 5 } ?: List(5) { 1f }
                    var clipVolume by remember(clip.id, clip.volume) { mutableFloatStateOf(clip.volume) }
                    var fadeIn by remember(clip.id, clip.fadeInSec) { mutableFloatStateOf(clip.fadeInSec.coerceIn(0f, maxFade)) }
                    var fadeOut by remember(clip.id, clip.fadeOutSec) { mutableFloatStateOf(clip.fadeOutSec.coerceIn(0f, maxFade)) }
                    var automationStart by remember(clip.id, clip.volumeAutomation) { mutableFloatStateOf(initialAutomation[0]) }
                    var automationQuarter by remember(clip.id, clip.volumeAutomation) { mutableFloatStateOf(initialAutomation[1]) }
                    var automationMiddle by remember(clip.id, clip.volumeAutomation) { mutableFloatStateOf(initialAutomation[2]) }
                    var automationThreeQuarter by remember(clip.id, clip.volumeAutomation) { mutableFloatStateOf(initialAutomation[3]) }
                    var automationEnd by remember(clip.id, clip.volumeAutomation) { mutableFloatStateOf(initialAutomation[4]) }
                    var automationExpanded by remember(clip.id) { mutableStateOf(clip.volumeAutomation.isNotEmpty()) }
                    var cleanupStrength by remember(clip.id) { mutableFloatStateOf(0.72f) }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${clip.kind.labelAr} • ${clip.label}", style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                    Text(
                                        "البداية ${String.format("%.1f", clip.startTimeSec)}ث • المدة ${String.format("%.1f", clip.durationSec)}ث • المصدر ${String.format("%.1f", clip.sourceStartSec)}ث",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onUpdateClip(clip.copy(isMuted = !clip.isMuted)) }) {
                                    Icon(
                                        if (clip.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                        contentDescription = if (clip.isMuted) "إلغاء كتم المقطع" else "كتم المقطع",
                                    )
                                }
                                IconButton(onClick = { onPreviewClip(clip) }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "تشغيل المقطع")
                                }
                                IconButton(onClick = { onDeleteClip(clip.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف المقطع", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            Text("مستوى صوت هذا التسجيل: ${(clipVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = clipVolume,
                                onValueChange = { clipVolume = it },
                                onValueChangeFinished = { onUpdateClip(clip.copy(volume = clipVolume)) },
                                valueRange = 0f..1f,
                            )
                            Text("تلاشي تدريجي عند البداية: ${String.format("%.1f", fadeIn)} ث", style = MaterialTheme.typography.labelMedium)
                            Slider(value = fadeIn, onValueChange = { fadeIn = it },
                                onValueChangeFinished = { onUpdateClip(clip.copy(fadeInSec = fadeIn)) }, valueRange = 0f..maxFade)
                            Text("تلاشي تدريجي عند النهاية: ${String.format("%.1f", fadeOut)} ث", style = MaterialTheme.typography.labelMedium)
                            Slider(value = fadeOut, onValueChange = { fadeOut = it },
                                onValueChangeFinished = { onUpdateClip(clip.copy(fadeOutSec = fadeOut)) }, valueRange = 0f..maxFade)
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.32f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("تنقية الضوضاء وتحسين وضوح الصوت", style = MaterialTheme.typography.titleSmall)
                                    Text("القوة: ${(cleanupStrength * 100).toInt()}% • خفض طيفي للهسيس والضجيج الثابت، مع بوابة تكيفية ومرشح للهمهمة المنخفضة. يُنشئ نسخة جديدة ولا يغيّر الملف الأصلي.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Slider(
                                        value = cleanupStrength,
                                        onValueChange = { cleanupStrength = it },
                                        valueRange = 0.15f..1f,
                                    )
                                    TextButton(
                                        onClick = { onCleanClip(clip, cleanupStrength) },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("إنشاء نسخة صوتية منقّاة")
                                    }
                                }
                            }
                            TextButton(onClick = {
                                if (clip.volumeAutomation.isEmpty()) {
                                    onUpdateClip(clip.copy(volumeAutomation = listOf(automationStart, automationQuarter, automationMiddle, automationThreeQuarter, automationEnd)))
                                    automationExpanded = true
                                } else automationExpanded = !automationExpanded
                            }, modifier = Modifier.fillMaxWidth()) {
                                Text(if (automationExpanded) "إخفاء نقاط التحكم بمستوى الصوت" else "التحكم بمستوى الصوت أثناء المقطع")
                            }
                            if (automationExpanded) {
                                Text("خمس نقاط عند 0% و25% و50% و75% و100% من مدة المقطع. ينتقل الصوت بسلاسة بين النقاط.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("بداية المقطع: ${(automationStart * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                                Slider(value = automationStart, onValueChange = { automationStart = it }, onValueChangeFinished = { onUpdateClip(clip.copy(volumeAutomation = listOf(automationStart, automationQuarter, automationMiddle, automationThreeQuarter, automationEnd))) }, valueRange = 0f..1f)
                                Text("عند 25%: ${(automationQuarter * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                                Slider(value = automationQuarter, onValueChange = { automationQuarter = it }, onValueChangeFinished = { onUpdateClip(clip.copy(volumeAutomation = listOf(automationStart, automationQuarter, automationMiddle, automationThreeQuarter, automationEnd))) }, valueRange = 0f..1f)
                                Text("منتصف المقطع: ${(automationMiddle * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                                Slider(value = automationMiddle, onValueChange = { automationMiddle = it }, onValueChangeFinished = { onUpdateClip(clip.copy(volumeAutomation = listOf(automationStart, automationQuarter, automationMiddle, automationThreeQuarter, automationEnd))) }, valueRange = 0f..1f)
                                Text("عند 75%: ${(automationThreeQuarter * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                                Slider(value = automationThreeQuarter, onValueChange = { automationThreeQuarter = it }, onValueChangeFinished = { onUpdateClip(clip.copy(volumeAutomation = listOf(automationStart, automationQuarter, automationMiddle, automationThreeQuarter, automationEnd))) }, valueRange = 0f..1f)
                                Text("نهاية المقطع: ${(automationEnd * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                                Slider(value = automationEnd, onValueChange = { automationEnd = it }, onValueChangeFinished = { onUpdateClip(clip.copy(volumeAutomation = listOf(automationStart, automationQuarter, automationMiddle, automationThreeQuarter, automationEnd))) }, valueRange = 0f..1f)
                            }
                        }
                    }
                }
            }

            // Background Music Track
            Text("الموسيقى الخلفية للمشروع", style = MaterialTheme.typography.titleSmall)
            if (musicPath.isBlank()) {
                OutlinedButton(
                    onClick = onPickMusic,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("استيراد ملف موسيقى من الجهاز")
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("موسيقى خلفية مفعّلة", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = onRemoveMusic) { Text("إزالة") }
                        }
                        Text("مستوى الصوت: ${(musicVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(value = musicVolume, onValueChange = onMusicVolumeChange, valueRange = 0f..1f)
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.30f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("خفض الموسيقى تلقائياً أثناء الكلام", style = MaterialTheme.typography.titleSmall)
                            Text("يخفض صوت الموسيقى عند وجود تعليق صوتي، ثم يعيده تدريجياً بعد انتهائه.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = musicDuckingEnabled, onCheckedChange = onMusicDuckingEnabledChange)
                    }
                    if (musicDuckingEnabled) {
                        Text("مستوى الموسيقى أثناء التعليق: ${(musicDuckingLevel * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(value = musicDuckingLevel, onValueChange = onMusicDuckingLevelChange, valueRange = 0.05f..1f)
                        Text("زمن خفض الموسيقى: ${musicDuckingAttackMs} مللي ثانية", style = MaterialTheme.typography.labelMedium)
                        Slider(value = musicDuckingAttackMs.toFloat(), onValueChange = { onMusicDuckingAttackChange(it.toInt()) }, valueRange = 20f..2000f)
                        Text("زمن عودة الموسيقى: ${musicDuckingReleaseMs} مللي ثانية", style = MaterialTheme.typography.labelMedium)
                        Slider(value = musicDuckingReleaseMs.toFloat(), onValueChange = { onMusicDuckingReleaseChange(it.toInt()) }, valueRange = 20f..4000f)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FreehandCreateSheet(
    onSave: (strokes: List<CustomStroke>, colorHex: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val completed = remember { mutableStateListOf<CustomStroke>() }
    val active = remember { mutableStateListOf<StrokePoint>() }
    var colorHex by remember { mutableStateOf(0xFF14213D) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("رسم حر بإصبعك أو القلم", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { completed.clear(); active.clear() }) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("مسح")
                }
            }
            Surface(
                color = Color(0xFFFBF8F1),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(colorHex) {
                            detectDragGestures(
                                onDragStart = { offset: Offset ->
                                    active.clear()
                                    active.add(StrokePoint((offset.x / size.width * 100f).coerceIn(0f, 100f), (offset.y / size.height * 100f).coerceIn(0f, 100f)))
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val nx = (change.position.x / size.width * 100f).coerceIn(0f, 100f)
                                    val ny = (change.position.y / size.height * 100f).coerceIn(0f, 100f)
                                    val last = active.lastOrNull()
                                    if (last == null || (nx - last.x) * (nx - last.x) + (ny - last.y) * (ny - last.y) > 1.8f) {
                                        active.add(StrokePoint(nx, ny))
                                    }
                                },
                                onDragEnd = {
                                    if (active.size >= 2) {
                                        completed.add(CustomStroke(active.toList(), colorHex = colorHex, isUserDrawn = true))
                                    }
                                    active.clear()
                                },
                            )
                        }
                ) {
                    val strokeStyle = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    for (cs in completed) {
                        val p = Path().apply {
                            moveTo(cs.points.first().x / 100f * size.width, cs.points.first().y / 100f * size.height)
                            for (i in 1 until cs.points.size) {
                                lineTo(cs.points[i].x / 100f * size.width, cs.points[i].y / 100f * size.height)
                            }
                        }
                        drawPath(p, Color(cs.colorHex), style = strokeStyle)
                    }
                    if (active.size >= 2) {
                        val p = Path().apply {
                            moveTo(active.first().x / 100f * size.width, active.first().y / 100f * size.height)
                            for (i in 1 until active.size) {
                                lineTo(active[i].x / 100f * size.width, active[i].y / 100f * size.height)
                            }
                        }
                        drawPath(p, Color(colorHex), style = strokeStyle)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(0xFF14213D, 0xFF0F766E, 0xFFD97706, 0xFFDC4C3E, 0xFF4338CA).forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .padding(2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        IconButton(onClick = { colorHex = hex }) {
                            if (colorHex == hex) Icon(Icons.Rounded.Check, contentDescription = "اللون المحدد", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Button(
                onClick = { onSave(completed.toList(), colorHex) },
                enabled = completed.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text("إضافة الرسمة إلى المشهد")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
