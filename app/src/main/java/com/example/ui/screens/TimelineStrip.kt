package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.CanvasElement
import com.example.model.ElementType
import com.example.model.StudioScene

@Composable
fun TimelineStrip(
    scene: StudioScene,
    currentTimeSec: Float,
    selectedElementId: String?,
    onSelectElement: (String) -> Unit,
    onEditCamera: () -> Unit,
    onOpenAudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pxPerSec: Dp = 56.dp
    val totalWidth: Dp = (scene.durationSec.coerceAtLeast(4f) * pxPerSec.value).dp
    val scroll = rememberScrollState()

    val sketchEls = scene.elements.filter { it.type == ElementType.SKETCH || it.type == ElementType.FREEHAND }
    val textEls = scene.elements.filter { it.type == ElementType.TEXT }
    val mediaEls = scene.elements.filter { it.type == ElementType.IMAGE || it.type == ElementType.SHAPE }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("الخط الزمني للمشهد (${String.format("%.1f", scene.durationSec)} ث)", style = MaterialTheme.typography.labelLarge)
                Text(
                    "المؤشر: ${String.format("%.1f", currentTimeSec)} ث",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                // Fixed track headers column
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.width(66.dp)) {
                    Spacer(Modifier.height(16.dp))
                    TrackHeader(Icons.Rounded.Brush, "الرسوم")
                    TrackHeader(Icons.Rounded.TextFields, "النصوص")
                    TrackHeader(Icons.Rounded.Image, "وسائط")
                    TrackHeader(Icons.Rounded.Videocam, "كاميرا")
                    TrackHeader(Icons.Rounded.Mic, "الصوت")
                }

                // Horizontally scrollable tracks & playhead
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(scroll)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.width(totalWidth),
                    ) {
                        // Time ruler
                        Row(modifier = Modifier.height(16.dp)) {
                            val secs = scene.durationSec.toInt().coerceAtLeast(4)
                            for (s in 0..secs) {
                                Text(
                                    text = "${s}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(pxPerSec),
                                )
                            }
                        }

                        // Sketches track
                        ElementTrackRow(
                            elements = sketchEls,
                            pxPerSec = pxPerSec,
                            barColor = Color(0xFFD97706),
                            selectedElementId = selectedElementId,
                            onSelectElement = onSelectElement,
                        )
                        // Texts track
                        ElementTrackRow(
                            elements = textEls,
                            pxPerSec = pxPerSec,
                            barColor = Color(0xFF14213D),
                            selectedElementId = selectedElementId,
                            onSelectElement = onSelectElement,
                        )
                        // Images / shapes track
                        ElementTrackRow(
                            elements = mediaEls,
                            pxPerSec = pxPerSec,
                            barColor = Color(0xFF0F766E),
                            selectedElementId = selectedElementId,
                            onSelectElement = onSelectElement,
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
                            val camText = "Zoom ${String.format("%.1f", scene.cameraStart.zoom)}x → ${String.format("%.1f", scene.cameraEnd.zoom)}x"
                            Text(
                                text = camText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF4338CA),
                                maxLines = 1,
                            )
                        }

                        // Audio track bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFDC4C3E).copy(alpha = 0.12f))
                                .clickable { onOpenAudio() },
                        ) {
                            if (scene.audioClips.isEmpty()) {
                                Text(
                                    text = if (scene.narration.isNotBlank()) "تعليق صوتي تلقائي (TTS) — اضغط للتسجيل" else "اضغط لتسجيل صوت أو إضافة موسيقى",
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
                                    Box(
                                        modifier = Modifier
                                            .offset(x = (clip.startTimeSec * pxPerSec.value).dp)
                                            .width((clip.durationSec * pxPerSec.value).dp.coerceAtLeast(44.dp))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFDC4C3E)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(clip.label, color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    // Live red playhead vertical indicator
                    val playheadOffset = (currentTimeSec.coerceIn(0f, scene.durationSec) * pxPerSec.value).dp
                    Box(
                        modifier = Modifier
                            .offset(x = playheadOffset)
                            .width(2.5.dp)
                            .height(198.dp)
                            .background(Color(0xFFDC4C3E))
                    )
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
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
    ) {
        elements.forEach { el ->
            val selected = el.id == selectedElementId
            val left = (el.startTimeSec * pxPerSec.value).dp
            val width = (el.durationSec * pxPerSec.value).dp.coerceAtLeast(42.dp)
            val label = when (el.type) {
                ElementType.TEXT -> el.text.ifBlank { "نص" }
                ElementType.SKETCH -> el.sketchId
                ElementType.SHAPE -> el.shapeKind.labelAr
                ElementType.IMAGE -> "صورة"
                ElementType.FREEHAND -> "رسم حر"
            }
            Surface(
                color = if (el.isVisible) barColor.copy(alpha = if (selected) 1f else 0.78f) else Color.Gray.copy(alpha = 0.45f),
                shape = RoundedCornerShape(8.dp),
                border = if (selected) BorderStroke(2.dp, Color(0xFFFDE047)) else null,
                modifier = Modifier
                    .offset(x = left)
                    .width(width)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelectElement(el.id) },
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                    Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
