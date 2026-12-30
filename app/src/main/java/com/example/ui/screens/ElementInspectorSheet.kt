package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.drawing.SketchLibrary
import com.example.drawing.WhiteboardRenderer
import com.example.model.CanvasElement
import com.example.model.ElementAnimation
import com.example.model.ElementType
import com.example.model.ShapeKind
import com.example.model.SketchAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElementInspectorSheet(
    element: CanvasElement,
    sceneDurationSec: Float,
    onUpdate: (CanvasElement) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onRemoveBackground: (String, Float) -> Unit = { _, _ -> },
    onBringForward: () -> Unit,
    onSendBackward: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val minElementDurationSec = 0.4f
    val maxStartTimeSec = (sceneDurationSec - minElementDurationSec).coerceAtLeast(0f)
    var text by remember(element.id) { mutableStateOf(element.text) }
    var fontSize by remember(element.id) { mutableFloatStateOf(element.fontSizeSp) }
    var isBold by remember(element.id) { mutableStateOf(element.isBold) }
    var scale by remember(element.id) { mutableFloatStateOf(element.scale) }
    var rotation by remember(element.id) { mutableFloatStateOf(element.rotationDeg) }
    var opacity by remember(element.id) { mutableFloatStateOf(element.opacity) }
    var startTime by remember(element.id) {
        mutableFloatStateOf(element.startTimeSec.coerceIn(0f, maxStartTimeSec))
    }
    var duration by remember(element.id) {
        val maxForInitialStart = (sceneDurationSec - startTime).coerceAtLeast(minElementDurationSec).coerceAtMost(10f)
        mutableFloatStateOf(element.durationSec.coerceIn(minElementDurationSec, maxForInitialStart))
    }
    var animationSpeed by remember(element.id) { mutableFloatStateOf(element.animationSpeed.coerceIn(0.5f, 2.5f)) }
    val maxDurationForCurrentStart = (sceneDurationSec - startTime)
        .coerceAtLeast(minElementDurationSec)
        .coerceAtMost(10f)
    var animation by remember(element.id) { mutableStateOf(element.animation) }
    var colorHex by remember(element.id) { mutableStateOf(element.colorHex) }
    var sketchId by remember(element.id) { mutableStateOf(element.sketchId) }
    var shapeKind by remember(element.id) { mutableStateOf(element.shapeKind) }
    var isVisible by remember(element.id) { mutableStateOf(element.isVisible) }
    var isLocked by remember(element.id) { mutableStateOf(element.isLocked) }
    var backgroundTolerance by remember(element.id) { mutableFloatStateOf(42f) }
    var cropLeft by remember(element.id) { mutableFloatStateOf(element.imageCropLeft) }
    var cropTop by remember(element.id) { mutableFloatStateOf(element.imageCropTop) }
    var cropRight by remember(element.id) { mutableFloatStateOf(element.imageCropRight) }
    var cropBottom by remember(element.id) { mutableFloatStateOf(element.imageCropBottom) }
    var imageBrightness by remember(element.id) { mutableFloatStateOf(element.imageBrightness) }
    var imageContrast by remember(element.id) { mutableFloatStateOf(element.imageContrast) }
    var imageSaturation by remember(element.id) { mutableFloatStateOf(element.imageSaturation) }
    val availableAnimations = remember(element.type) {
        ElementAnimation.entries.filter {
            element.type == ElementType.IMAGE || it != ElementAnimation.REVEAL_IMAGE
        }
    }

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
            // Header + quick layer actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("خصائص ${element.type.labelAr}", style = MaterialTheme.typography.titleLarge)
                Row {
                    IconButton(onClick = { isVisible = !isVisible }) {
                        Icon(if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = "إخفاء أو إظهار")
                    }
                    IconButton(onClick = { isLocked = !isLocked }) {
                        Icon(if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen, contentDescription = "قفل العنصر")
                    }
                    IconButton(onClick = onBringForward) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "تقديم للأمام")
                    }
                    IconButton(onClick = onSendBackward) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "إرسال للخلف")
                    }
                }
            }

            // Type-specific content editors
            if (element.type == ElementType.TEXT) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("محتوى النص") },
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
                    Text("حجم الخط: ${fontSize.toInt()}sp", style = MaterialTheme.typography.labelMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("عريض", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.width(6.dp))
                        Switch(checked = isBold, onCheckedChange = { isBold = it })
                    }
                }
                Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 16f..68f)
            }

            if (element.type == ElementType.IMAGE) {
                Text("وصف الصورة", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("اسم الرسم أو وصف الصورة") },
                    placeholder = { Text("مثال: خريطة مفاهيم تركيب الخلية") },
                    supportingText = { Text("يساعدك هذا الاسم على تمييز الصورة عند تحديدها داخل المشهد.") },
                    minLines = 1,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (element.type == ElementType.IMAGE) {
                Text("اقتصاص الصورة", style = MaterialTheme.typography.titleSmall)
                Text(
                    "قص غير إتلافي: حرّك حدود القص، ويمكنك تعديلها لاحقاً أو إعادة ضبطها. لا تتغير الصورة الأصلية.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                listOf(
                    "اليسار" to cropLeft,
                    "الأعلى" to cropTop,
                    "اليمين" to cropRight,
                    "الأسفل" to cropBottom,
                ).forEachIndexed { index, (label, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium)
                        Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    }
                    Slider(
                        value = value,
                        onValueChange = { next ->
                            when (index) {
                                0 -> cropLeft = next
                                1 -> cropTop = next
                                2 -> cropRight = next
                                else -> cropBottom = next
                            }
                        },
                        valueRange = 0f..0.4f,
                    )
                }
                Button(
                    onClick = {
                        cropLeft = 0f
                        cropTop = 0f
                        cropRight = 0f
                        cropBottom = 0f
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("إعادة ضبط الاقتصاص")
                }
            }
            if (element.type == ElementType.IMAGE) {
                Text("تحسين ألوان الصورة", style = MaterialTheme.typography.titleSmall)
                Text(
                    "تعديلات غير إتلافية على الصورة المحددة فقط؛ لا تغيّر ملف المصدر.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("السطوع", style = MaterialTheme.typography.labelMedium)
                    Text("${(imageBrightness * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                }
                Slider(
                    value = imageBrightness,
                    onValueChange = { imageBrightness = it },
                    valueRange = -0.5f..0.5f,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("التباين", style = MaterialTheme.typography.labelMedium)
                    Text("${(imageContrast * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                }
                Slider(
                    value = imageContrast,
                    onValueChange = { imageContrast = it },
                    valueRange = 0.5f..2f,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("التشبّع", style = MaterialTheme.typography.labelMedium)
                    Text("${(imageSaturation * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                }
                Slider(
                    value = imageSaturation,
                    onValueChange = { imageSaturation = it },
                    valueRange = 0f..2f,
                )
                Button(
                    onClick = {
                        imageBrightness = 0f
                        imageContrast = 1f
                        imageSaturation = 1f
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("إعادة ضبط ألوان الصورة")
                }
            }
            if (element.type == ElementType.IMAGE) {
                Text("قص الخلفية", style = MaterialTheme.typography.titleSmall)
                Text(
                    "يزيل الخلفية المتجانسة المتصلة بحواف الصورة مثل الأبيض أو الأخضر أو الأزرق. لا يحل محل قصّ الأشخاص بالذكاء الاصطناعي في الصور ذات الخلفيات المعقدة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("حساسية القص: ${backgroundTolerance.toInt()}")
                Slider(
                    value = backgroundTolerance,
                    onValueChange = { backgroundTolerance = it },
                    valueRange = 12f..100f,
                )
                Button(
                    onClick = { onRemoveBackground(element.id, backgroundTolerance) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("إزالة الخلفية المتجانسة")
                }
            }

            if (element.type == ElementType.SKETCH) {
                val context = LocalContext.current
                val renderer = remember(context) { WhiteboardRenderer(context) }
                Text("تغيير الرسمة", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SketchLibrary.assets) { asset ->
                        val selected = asset.id == sketchId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .size(66.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { sketchId = asset.id },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.size(40.dp)) {
                                    renderer.drawSketchPreview(
                                        canvas = drawContext.canvas.nativeCanvas,
                                        width = size.width,
                                        height = size.height,
                                        sketchId = asset.id,
                                        primaryColor = 0xFF14213D.toInt(),
                                        accentColor = colorHex.toInt(),
                                        progress = 1f,
                                        showHand = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (element.type == ElementType.SHAPE) {
                Text("نوع الشكل", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ShapeKind.entries) { kind ->
                        FilterChip(
                            selected = kind == shapeKind,
                            onClick = { shapeKind = kind },
                            label = { Text(kind.labelAr) },
                        )
                    }
                }
            }

            // Color swatches
            if (element.type != ElementType.IMAGE) {
                Text("اللون", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SketchAccent.entries.forEach { acc ->
                        val selected = colorHex == acc.colorHex
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(acc.colorHex))
                                .clickable { colorHex = acc.colorHex },
                        ) {
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = acc.labelAr, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // Animation picker
            Text("حركة الظهور", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableAnimations) { anim ->
                    FilterChip(
                        selected = animation == anim,
                        onClick = { animation = anim },
                        label = { Text(anim.labelAr) },
                    )
                }
            }
            if (element.type == ElementType.IMAGE && animation == ElementAnimation.REVEAL_IMAGE) {
                Text(
                    "يحافظ هذا الوضع على ألوان الصورة وتفاصيلها الأصلية كما هي، ويكشفها تدريجياً بحركة يد متعرجة. النتيجة النهائية تطابق الصورة الأصلية بصرياً؛ لكنها تظل صورة نقطية وليست مسارات قلم منفصلة قابلة للتحرير.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            // Independent Timeline Timing
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("وقت البداية", style = MaterialTheme.typography.labelMedium)
                Text("${String.format("%.1f", startTime)} ث", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            }
            Slider(
                value = startTime,
                onValueChange = {
                    startTime = it
                    duration = duration.coerceAtMost((sceneDurationSec - it).coerceAtLeast(minElementDurationSec))
                },
                valueRange = 0f..maxStartTimeSec,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("مدة الظهور", style = MaterialTheme.typography.labelMedium)
                Text("${String.format("%.1f", duration)} ث", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            }
            Slider(
                value = duration.coerceIn(minElementDurationSec, maxDurationForCurrentStart),
                onValueChange = { duration = it },
                valueRange = minElementDurationSec..maxDurationForCurrentStart,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("سرعة الحركة", style = MaterialTheme.typography.labelMedium)
                Text(
                    "${String.format("%.1f", animationSpeed)}×",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Slider(
                value = animationSpeed,
                onValueChange = { animationSpeed = it },
                valueRange = 0.5f..2.5f,
            )
            Text(
                "0.5× حركة بطيئة • 1× طبيعية • 2.5× سريعة",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("نهاية العنصر", style = MaterialTheme.typography.labelMedium)
                Text(
                    "${String.format("%.1f", startTime + duration)} ث",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Transform controls
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("الحجم", style = MaterialTheme.typography.labelMedium)
                Text("${(scale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
            }
            Slider(value = scale, onValueChange = { scale = it }, valueRange = 0.35f..2.2f)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("الدوران", style = MaterialTheme.typography.labelMedium)
                Text("${rotation.toInt()}°", style = MaterialTheme.typography.labelMedium)
            }
            Slider(value = rotation, onValueChange = { rotation = it }, valueRange = -180f..180f)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("الشفافية", style = MaterialTheme.typography.labelMedium)
                Text("${(opacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
            }
            Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.1f..1f)

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف العنصر", tint = MaterialTheme.colorScheme.error)
                }
                IconButton(onClick = onDuplicate) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "تكرار العنصر")
                }
                Button(
                    onClick = {
                        onUpdate(
                            element.copy(
                                text = text,
                                fontSizeSp = fontSize,
                                isBold = isBold,
                                scale = scale,
                                rotationDeg = rotation,
                                opacity = opacity,
                                startTimeSec = startTime,
                                durationSec = duration,
                                animationSpeed = animationSpeed,
                                imageCropLeft = cropLeft,
                                imageCropTop = cropTop,
                                imageCropRight = cropRight,
                                imageCropBottom = cropBottom,
                                imageBrightness = imageBrightness,
                                imageContrast = imageContrast,
                                imageSaturation = imageSaturation,
                                animation = animation,
                                colorHex = colorHex,
                                sketchId = sketchId,
                                shapeKind = shapeKind,
                                isVisible = isVisible,
                                isLocked = isLocked,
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
                    Text("تطبيق على العنصر")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
