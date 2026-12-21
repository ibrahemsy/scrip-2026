package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.drawing.SketchLibrary
import com.example.drawing.WhiteboardRenderer
import com.example.model.CustomStroke
import com.example.model.SketchAccent
import com.example.model.StrokePoint
import com.example.model.WhiteboardScene

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SceneEditorSheet(
    scene: WhiteboardScene,
    onSave: (WhiteboardScene) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(scene.id) { mutableStateOf(scene.title) }
    var explanation by remember(scene.id) { mutableStateOf(scene.explanation) }
    var narration by remember(scene.id) { mutableStateOf(scene.narration) }
    var keyPointsText by remember(scene.id) { mutableStateOf(scene.keyPoints.joinToString("\n")) }
    var sketchId by remember(scene.id) { mutableStateOf(scene.sketchId) }
    var accent by remember(scene.id) { mutableStateOf(scene.accent) }
    var durationSec by remember(scene.id) { mutableFloatStateOf(scene.durationSeconds.toFloat()) }
    var showDrawPad by remember { mutableStateOf(false) }
    val extraStrokes = remember(scene.id) { mutableStateListOf<CustomStroke>().apply { addAll(scene.customStrokes) } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("تعديل المشهد", style = MaterialTheme.typography.titleLarge)
                Row {
                    FilterChip(
                        selected = !showDrawPad,
                        onClick = { showDrawPad = false },
                        label = { Text("النص") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                    Spacer(Modifier.width(6.dp))
                    FilterChip(
                        selected = showDrawPad,
                        onClick = { showDrawPad = true },
                        label = { Text("رسم حر") },
                        leadingIcon = { Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                }
            }

            if (showDrawPad) {
                FreehandDrawPad(
                    baseSketchId = sketchId,
                    accentColor = Color(accent.colorHex),
                    strokes = extraStrokes,
                    onAddStroke = { extraStrokes.add(it) },
                    onClearStrokes = { extraStrokes.removeAll { it.isUserDrawn } },
                )
            } else {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان المشهد") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = explanation,
                    onValueChange = { explanation = it },
                    label = { Text("نص الشرح المكتوب باليد") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = narration,
                    onValueChange = { narration = it },
                    label = { Text("التعليق الصوتي العربي") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = keyPointsText,
                    onValueChange = { keyPointsText = it },
                    label = { Text("نقاط سريعة (سطر لكل نقطة)") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("الرسمة التوضيحية", style = MaterialTheme.typography.titleSmall)
                val context = LocalContext.current
                val previewRenderer = remember(context) { WhiteboardRenderer(context) }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(SketchLibrary.assets) { asset ->
                        val isSelected = asset.id == sketchId
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { sketchId = asset.id },
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(6.dp),
                            ) {
                                Canvas(modifier = Modifier.size(40.dp)) {
                                    previewRenderer.drawSketchPreview(
                                        canvas = drawContext.canvas.nativeCanvas,
                                        width = size.width,
                                        height = size.height,
                                        sketchId = asset.id,
                                        primaryColor = 0xFF14213D.toInt(),
                                        accentColor = accent.colorHex.toInt(),
                                        progress = 1f,
                                        showHand = false,
                                    )
                                }
                                Text(
                                    text = asset.labelAr.split(" ").first(),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Text("لون التمييز والقلم", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SketchAccent.entries.forEach { acc ->
                        val selected = acc == accent
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(acc.colorHex))
                                .clickable { accent = acc },
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = acc.labelAr, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("مدة المشهد", style = MaterialTheme.typography.titleSmall)
                    Text("${durationSec.toInt()} ثوانٍ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                }
                Slider(
                    value = durationSec,
                    onValueChange = { durationSec = it },
                    valueRange = 4f..14f,
                    steps = 9,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف المشهد", tint = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = {
                        onSave(
                            scene.copy(
                                title = title.trim().ifBlank { scene.title },
                                explanation = explanation.trim(),
                                narration = narration.trim().ifBlank { explanation.trim() },
                                keyPoints = keyPointsText.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(3),
                                sketchId = sketchId,
                                accent = accent,
                                durationSeconds = durationSec.toInt(),
                                customStrokes = extraStrokes.toList(),
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("حفظ التعديلات")
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun FreehandDrawPad(
    baseSketchId: String,
    accentColor: Color,
    strokes: List<CustomStroke>,
    onAddStroke: (CustomStroke) -> Unit,
    onClearStrokes: () -> Unit,
) {
    val context = LocalContext.current
    val renderer = remember(context) { WhiteboardRenderer(context) }
    val activePoints = remember { mutableStateListOf<StrokePoint>() }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "ارسم بإصبعك فوق الشكل لإضافة لمستك الخاصة، وستعيد اليد رسمها داخل الفيديو!",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            color = Color(0xFFFBF8F1),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.2f)
                .clip(RoundedCornerShape(20.dp)),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset: Offset ->
                                activePoints.clear()
                                val nx = (offset.x / size.width * 100f).coerceIn(0f, 100f)
                                val ny = (offset.y / size.height * 100f).coerceIn(0f, 100f)
                                activePoints.add(StrokePoint(nx, ny))
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val nx = (change.position.x / size.width * 100f).coerceIn(0f, 100f)
                                val ny = (change.position.y / size.height * 100f).coerceIn(0f, 100f)
                                val last = activePoints.lastOrNull()
                                if (last == null || (nx - last.x) * (nx - last.x) + (ny - last.y) * (ny - last.y) > 1.8f) {
                                    activePoints.add(StrokePoint(nx, ny))
                                }
                            },
                            onDragEnd = {
                                if (activePoints.size >= 2) {
                                    onAddStroke(
                                        CustomStroke(
                                            points = activePoints.toList(),
                                            colorHex = 0xFF14213D,
                                            isUserDrawn = true,
                                        )
                                    )
                                }
                                activePoints.clear()
                            },
                        )
                    }
            ) {
                renderer.drawSketchPreview(
                    canvas = drawContext.canvas.nativeCanvas,
                    width = size.width,
                    height = size.height,
                    sketchId = baseSketchId,
                    primaryColor = 0x4414213D,
                    accentColor = accentColor.copy(alpha = 0.35f).toArgb(),
                    progress = 1f,
                    showHand = false,
                    customStrokes = strokes,
                )
                if (activePoints.size >= 2) {
                    val path = Path().apply {
                        moveTo(activePoints.first().x / 100f * size.width, activePoints.first().y / 100f * size.height)
                        for (i in 1 until activePoints.size) {
                            lineTo(activePoints[i].x / 100f * size.width, activePoints[i].y / 100f * size.height)
                        }
                    }
                    drawPath(
                        path = path,
                        color = Color(0xFF14213D),
                        style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onClearStrokes) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("مسح الرسم الحر")
            }
        }
    }
}
