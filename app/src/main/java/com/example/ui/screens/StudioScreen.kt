package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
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
import com.example.drawing.WhiteboardRenderer
import com.example.model.BoardTheme
import com.example.model.ExportState
import com.example.model.WhiteboardProject
import com.example.model.WhiteboardScene

@Composable
fun StudioScreen(
    project: WhiteboardProject?,
    activeSceneIndex: Int,
    sceneProgress: Float,
    isPlaying: Boolean,
    playbackSpeed: Float,
    isFullscreen: Boolean,
    exportState: ExportState,
    onTogglePlayPause: () -> Unit,
    onRestart: () -> Unit,
    onSelectScene: (Int) -> Unit,
    onScrub: (Float) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    onToggleHand: (Boolean) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onChangeTheme: (BoardTheme) -> Unit,
    onUpdateScene: (WhiteboardScene) -> Unit,
    onAddBlankScene: () -> Unit,
    onDeleteScene: (String) -> Unit,
    onMoveScene: (Int, Int) -> Unit,
    onExportMp4: () -> Unit,
    onCancelExport: () -> Unit,
    onDismissExport: () -> Unit,
    onGoToCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (project == null || project.scenes.isEmpty()) {
        StudioEmptyState(onGoToCreate = onGoToCreate, modifier = modifier)
        return
    }

    val context = LocalContext.current
    val renderer = remember(context) { WhiteboardRenderer(context) }
    val safeIndex = activeSceneIndex.coerceIn(0, project.scenes.lastIndex)
    val currentScene = project.scenes[safeIndex]
    var editingScene by remember { mutableStateOf<WhiteboardScene?>(null) }

    if (isFullscreen) {
        BackHandler { onToggleFullscreen(false) }
        Dialog(
            onDismissRequest = { onToggleFullscreen(false) },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A0F1A))
                    .padding(12.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onTogglePlayPause() }
                ) {
                    renderer.drawSceneFrame(
                        canvas = drawContext.canvas.nativeCanvas,
                        width = size.width,
                        height = size.height,
                        scene = currentScene,
                        sceneIndex = safeIndex,
                        totalScenes = project.scenes.size,
                        progress = sceneProgress,
                        boardTheme = project.boardTheme,
                        fontStyle = project.fontStyle,
                        showHand = project.showHand,
                        projectTitle = project.title,
                    )
                }

                IconButton(
                    onClick = { onToggleFullscreen(false) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                ) {
                    Icon(Icons.Rounded.FullscreenExit, contentDescription = "إغلاق ملء الشاشة", tint = Color.White)
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = { onSelectScene((safeIndex - 1).coerceAtLeast(0)) }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "المشهد السابق", tint = Color.White)
                    }
                    IconButton(onClick = onTogglePlayPause) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                            tint = Color.White,
                        )
                    }
                    IconButton(onClick = { onSelectScene((safeIndex + 1).coerceAtMost(project.scenes.lastIndex)) }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "المشهد التالي", tint = Color.White)
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${project.scenes.size} مشاهد • المدة الكلية ${project.totalDurationSeconds} ثانية",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { onToggleFullscreen(true) }) {
                    Icon(Icons.Rounded.Fullscreen, contentDescription = "عرض بملء الشاشة")
                }
            }

            // Main 16:9 Live VideoScribe Whiteboard Stage
            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clickable { onTogglePlayPause() }
                        .testTag("whiteboard_canvas_stage"),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        renderer.drawSceneFrame(
                            canvas = drawContext.canvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            scene = currentScene,
                            sceneIndex = safeIndex,
                            totalScenes = project.scenes.size,
                            progress = sceneProgress,
                            boardTheme = project.boardTheme,
                            fontStyle = project.fontStyle,
                            showHand = project.showHand,
                            projectTitle = project.title,
                        )
                    }
                    if (!isPlaying && sceneProgress == 0f) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .align(Alignment.Center)
                                .background(Color(0xD914213D), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "تشغيل الفيديو",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                    }
                }
            }

            // Playback controls & scrubber
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "المشهد ${safeIndex + 1} من ${project.scenes.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "${(sceneProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Slider(
                        value = sceneProgress,
                        onValueChange = onScrub,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onToggleHand(!project.showHand) },
                                modifier = Modifier.testTag("toggle_hand_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.Draw,
                                    contentDescription = "إظهار أو إخفاء اليد",
                                    tint = if (project.showHand) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                )
                            }
                            IconButton(
                                onClick = { onToggleVoice(!project.enableVoice) },
                                modifier = Modifier.testTag("toggle_voice_button"),
                            ) {
                                Icon(
                                    if (project.enableVoice) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                    contentDescription = "التعليق الصوتي",
                                    tint = if (project.enableVoice) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { onSelectScene((safeIndex - 1).coerceAtLeast(0)) }) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "المشهد السابق")
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .clickable { onTogglePlayPause() }
                                    .testTag("play_pause_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            IconButton(onClick = { onSelectScene((safeIndex + 1).coerceAtMost(project.scenes.lastIndex)) }) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "المشهد التالي")
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onRestart) {
                                Icon(Icons.Rounded.Replay, contentDescription = "إعادة التشغيل من البداية")
                            }
                            TextButton(onClick = onCycleSpeed) {
                                Text("${playbackSpeed}x", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Quick board theme switcher row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(BoardTheme.entries) { _, theme ->
                    FilterChip(
                        selected = project.boardTheme == theme,
                        onClick = { onChangeTheme(theme) },
                        label = { Text(theme.labelAr) },
                    )
                }
            }

            // Export MP4 action + status banner
            AnimatedVisibility(visible = exportState is ExportState.Exporting) {
                val st = exportState as? ExportState.Exporting
                if (st != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "جاري تصدير الفيديو MP4 (المشهد ${st.sceneIndex + 1}/${st.totalScenes})...",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Text("${(st.progress * 100).toInt()}%", fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { st.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                            TextButton(onClick = onCancelExport, modifier = Modifier.align(Alignment.End)) {
                                Text("إلغاء التصدير")
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = exportState is ExportState.Success) {
                val ok = exportState as? ExportState.Success
                if (ok != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تم حفظ الفيديو بنجاح!", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Movies/QalamScribe/${ok.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "video/mp4"
                                    putExtra(Intent.EXTRA_STREAM, Uri.parse(ok.uriString))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "مشاركة فيديو الشرح"))
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = "مشاركة الفيديو")
                            }
                            IconButton(onClick = onDismissExport) {
                                Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = exportState is ExportState.Error) {
                val err = exportState as? ExportState.Error
                if (err != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(err.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            IconButton(onClick = onDismissExport) {
                                Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onExportMp4,
                    enabled = exportState !is ExportState.Exporting,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("export_mp4_button"),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تصدير فيديو MP4", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = { editingScene = currentScene },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("edit_scene_button"),
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تعديل")
                }
            }

            // Storyboard Filmstrip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("شريط المشاهد", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onAddBlankScene) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("مشهد جديد")
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                itemsIndexed(project.scenes, key = { _, s -> s.id }) { idx, scene ->
                    val selected = idx == safeIndex
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .width(154.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectScene(idx) },
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    color = Color(scene.accent.colorHex),
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text(
                                        "${idx + 1}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                                Text("${scene.durationSeconds}ث", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = scene.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = scene.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (selected) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    IconButton(
                                        onClick = { onMoveScene(idx, -1) },
                                        enabled = idx > 0,
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "تقديم المشهد", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { editingScene = scene }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل المشهد", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onMoveScene(idx, 1) },
                                        enabled = idx < project.scenes.lastIndex,
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "تأخير المشهد", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    editingScene?.let { scene ->
        SceneEditorSheet(
            scene = scene,
            onSave = { updated ->
                onUpdateScene(updated)
                editingScene = null
            },
            onDelete = {
                onDeleteScene(scene.id)
                editingScene = null
            },
            onDismiss = { editingScene = null },
        )
    }
}

@Composable
private fun StudioEmptyState(
    onGoToCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_scenes_1797791016178),
            contentDescription = "لا يوجد مشروع مفتوح حالياً",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(24.dp)),
        )
        Spacer(Modifier.height(20.dp))
        Text("الاستوديو جاهز لمشروعك القادم", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            "أدخل نص الشرح في صفحة الإنشاء ليتحول تلقائياً إلى مشاهد مكتوبة ومرسومة باليد.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 360.dp),
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onGoToCreate,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.height(50.dp),
        ) {
            Text("ابدأ إنشاء فيديو الآن")
        }
    }
}
