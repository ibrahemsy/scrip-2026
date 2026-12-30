package com.example.ui.screens.labs

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine3d.BuiltIn3DModels
import com.example.engine3d.ObjImporter
import com.example.engine3d.Render3DConfig
import com.example.engine3d.Scene3DModel
import com.example.engine3d.Scene3DRenderer
import kotlinx.coroutines.delay
import kotlin.math.sin

private data class ModelChoice(val id: String, val label: String)

private val builtinChoices = listOf(
    ModelChoice("heart", "القلب البشري"),
    ModelChoice("phone", "الهاتف الذكي"),
    ModelChoice("motor", "المحرك الكهربائي"),
    ModelChoice("dna", "الحمض النووي DNA"),
)

@Composable
fun Studio3DLabPane(
    initialModelId: String = "heart",
    customModelOverride: Scene3DModel? = null,
    onInsertSnapshotToBoard: (Uri, String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val renderer = remember(context) { Scene3DRenderer(context) }

    var activeModelId by remember(initialModelId) { mutableStateOf(initialModelId) }
    var importedModel by remember { mutableStateOf<Scene3DModel?>(null) }
    val model = customModelOverride ?: importedModel ?: remember(activeModelId) { BuiltIn3DModels.byId(activeModelId) }

    var yawDeg by remember { mutableFloatStateOf(28f) }
    var pitchDeg by remember { mutableFloatStateOf(16f) }
    var zoom by remember { mutableFloatStateOf(1.05f) }
    var exploded by remember { mutableFloatStateOf(0f) }
    var crossSectionY by remember { mutableFloatStateOf(1.5f) }
    var xRay by remember { mutableStateOf(false) }
    var showLabels by remember { mutableStateOf(true) }
    var autoRotate by remember { mutableStateOf(true) }
    var hiddenPartIds by remember(model.id) { mutableStateOf(emptySet<String>()) }
    var selectedPartId by remember(model.id) { mutableStateOf<String?>(model.parts.firstOrNull()?.id) }
    var animTick by remember { mutableFloatStateOf(0f) }

    val objLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                } ?: throw IllegalStateException("ملف فارغ")
                val parsed = ObjImporter.parseObj(text)
                importedModel = parsed
                onNotify("تم استيراد نموذج .OBJ (${parsed.triangleCount} مثلث)")
            } catch (e: Exception) {
                onNotify("تعذر قراءة ملف .OBJ: ${e.localizedMessage ?: ""}")
            }
        }
    }

    LaunchedEffect(autoRotate, model.id) {
        while (autoRotate) {
            delay(33L)
            yawDeg = (yawDeg + 0.9f) % 360f
            animTick += 0.06f
        }
    }

    val motorAngle = if (model.id == "motor") animTick * 2.2f else 0f
    val pulseScale = if (model.id == "heart") 1f + 0.035f * sin(animTick * 3.8f) else 1f
    val config = Render3DConfig(
        yawDeg = yawDeg,
        pitchDeg = pitchDeg,
        zoom = zoom,
        exploded = exploded,
        xRayMode = xRay,
        crossSectionY = crossSectionY,
        showLabels = showLabels,
        motorAngleRad = motorAngle,
        pulseScale = pulseScale,
        hiddenPartIds = hiddenPartIds,
        darkBackdrop = true,
    )

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (customModelOverride == null) {
            LabSectionHeading("اختيار النموذج", "اختر نموذجاً جاهزاً أو استورد ملف OBJ ثلاثي الأبعاد.")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(builtinChoices, key = { it.id }) { choice ->
                    FilterChip(
                        selected = importedModel == null && activeModelId == choice.id,
                        onClick = {
                            importedModel = null
                            activeModelId = choice.id
                            exploded = 0f
                            crossSectionY = 1.5f
                        },
                        label = { Text(choice.label) },
                    )
                }
                item {
                    OutlinedButton(onClick = { objLauncher.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("استيراد OBJ")
                    }
                }
            }
        }

        LabSectionHeading("مساحة العرض ثلاثي الأبعاد", "اسحب لتدوير النموذج ومراجعة تفاصيله من زوايا مختلفة.")
        // Interactive 3D Viewport
        Card(
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.18f)
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                autoRotate = false
                                yawDeg += dragAmount.x * 0.55f
                                pitchDeg = (pitchDeg + dragAmount.y * 0.45f).coerceIn(-75f, 75f)
                            }
                        }
                        .testTag("viewport_3d_canvas"),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        renderer.draw(drawContext.canvas.nativeCanvas, size.width, size.height, model, config)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                    ) {
                        Text(
                            "اسحب للتدوير • ${model.triangleCount} مثلث",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(model.titleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(model.subtitleAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (model.disclaimerAr.isNotBlank()) {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                    Text(model.disclaimerAr, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        LabSectionHeading("أوضاع العرض", "تحكم بالدوران التلقائي والشفافية والتسميات.")
        // Mode Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = autoRotate,
                    onClick = { autoRotate = !autoRotate },
                    leadingIcon = { Icon(if (autoRotate) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (autoRotate) "إيقاف الدوران" else "دوران تلقائي") },
                )
            }
            item {
                FilterChip(selected = xRay, onClick = { xRay = !xRay }, label = { Text("شفافية X-Ray") })
            }
            item {
                FilterChip(
                    selected = showLabels,
                    onClick = { showLabels = !showLabels },
                    leadingIcon = { Icon(Icons.Rounded.Label, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("التسميات") },
                )
            }
        }

        LabSectionHeading("أدوات التحكم بالمجسم", "اضبط التفكيك والمقطع العرضي ومستوى التقريب.")
        // Controls Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(18.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تفكيك المجسم (Exploded View): ${(exploded * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                Slider(value = exploded, onValueChange = { exploded = it }, valueRange = 0f..1.2f)

                Text("مقطع عرضي (Cross-Section): ${"%.2f".format(crossSectionY)}", style = MaterialTheme.typography.labelLarge)
                Slider(value = crossSectionY, onValueChange = { crossSectionY = it }, valueRange = -0.8f..1.5f)

                Text("تقريب الكاميرا (Zoom): ${"%.1f".format(zoom)}×", style = MaterialTheme.typography.labelLarge)
                Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 0.6f..2.0f)
            }
        }

        LabSectionHeading("أجزاء النموذج", "أظهر الأجزاء أو أخفها، واختر جزءاً لقراءة وصفه.")
        // Part Visibility & Inspection
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(model.parts, key = { it.id }) { part ->
                val hidden = part.id in hiddenPartIds
                FilterChip(
                    selected = !hidden,
                    onClick = {
                        selectedPartId = part.id
                        hiddenPartIds = if (hidden) hiddenPartIds - part.id else hiddenPartIds + part.id
                    },
                    leadingIcon = { Icon(if (hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null, modifier = Modifier.size(16.dp)) },
                    label = { Text(part.labelAr) },
                )
            }
        }

        model.parts.firstOrNull { it.id == selectedPartId }?.let { part ->
            Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(part.labelAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(part.descriptionAr, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Button(
            onClick = {
                val uri = renderer.renderSnapshotToUri(context, model, config)
                onInsertSnapshotToBoard(uri, model.titleAr)
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("insert_3d_snapshot_button"),
        ) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("إدراج لقطة 3D داخل مشهد السبورة")
        }
    }
}
