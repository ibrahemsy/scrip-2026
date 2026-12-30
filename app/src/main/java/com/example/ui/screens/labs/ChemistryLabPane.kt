package com.example.ui.screens.labs

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine3d.BuiltIn3DModels
import com.example.engine3d.Render3DConfig
import com.example.engine3d.Scene3DRenderer
import com.example.simulation.ChemistrySimulationEngine
import kotlinx.coroutines.delay

@Composable
fun ChemistryLabPane(
    onInsertSnapshotToBoard: (Uri, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val renderer = remember(context) { Scene3DRenderer(context) }

    var selectedId by remember { mutableStateOf("h2o") }
    val molecule = remember(selectedId) { ChemistrySimulationEngine.moleculeById(selectedId) }
    val model3D = remember(molecule) { BuiltIn3DModels.fromMolecule(molecule) }

    var yaw by remember { mutableFloatStateOf(24f) }
    var pitch by remember { mutableFloatStateOf(16f) }
    var autoRotate by remember { mutableStateOf(true) }

    LaunchedEffect(autoRotate, selectedId) {
        while (autoRotate) {
            delay(33L)
            yaw = (yaw + 0.9f) % 360f
        }
    }

    val config = Render3DConfig(yawDeg = yaw, pitchDeg = pitch, zoom = 1.05f, showLabels = true, darkBackdrop = true)

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LabSectionHeading("اختيار الجزيء", "اختر الصيغة الكيميائية لعرض نموذجها ثلاثي الأبعاد.")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ChemistrySimulationEngine.molecules, key = { it.id }) { mol ->
                FilterChip(
                    selected = selectedId == mol.id,
                    onClick = { selectedId = mol.id },
                    label = { Text("${mol.formula} — ${mol.nameAr}") },
                )
            }
        }

        LabSectionHeading("المجسم الجزيئي", "اسحب داخل مساحة العرض لتدوير النموذج وفحص الروابط.")
        Card(shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.35f)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            autoRotate = false
                            yaw += dragAmount.x * 0.55f
                            pitch = (pitch + dragAmount.y * 0.45f).coerceIn(-75f, 75f)
                        }
                    }
            ) {
                renderer.draw(drawContext.canvas.nativeCanvas, size.width, size.height, model3D, config)
            }
        }

        LabSectionHeading("خصائص الجزيء", "قيم فيزيائية وكيميائية مرتبطة بالنموذج المختار.")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricChip("الكتلة المولية", "${"%.2f".format(molecule.molarMassGPerMol)} g/mol", Modifier.weight(1f))
            MetricChip("زاوية الرابطة", molecule.bondAngleDeg, Modifier.weight(1f))
            MetricChip("القطبية", molecule.polarityAr, Modifier.weight(1f))
        }

        Button(
            onClick = {
                val uri = renderer.renderSnapshotToUri(context, model3D, config)
                onInsertSnapshotToBoard(uri, model3D.titleAr)
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("إدراج نموذج الجزيء بالسبورة")
        }

        LabSectionHeading("التفاعلات الكيميائية", "معادلات موزونة مع توضيح التحقق من أعداد الذرات.")
        ChemistrySimulationEngine.reactions.forEach { rx ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF0F766E), modifier = Modifier.size(18.dp))
                        Text(rx.titleAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                        Text(rx.equation, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                    Text(rx.explanationAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "تحقق الذرات: " + rx.atomCountsCheck.entries.joinToString(" • ") { "${it.key}: ${it.value.first}=${it.value.second}" },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF0F766E),
                    )
                }
            }
        }
    }
}
