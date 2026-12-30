package com.example.ui.screens.labs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.simulation.CircuitParams
import com.example.simulation.CircuitSimulationEngine
import com.example.simulation.CircuitTopology
import com.example.simulation.ScopeWaveform

@Composable
fun ElectronicsLabPane(modifier: Modifier = Modifier) {
    var topology by remember { mutableStateOf(CircuitTopology.SERIES) }
    var voltage by remember { mutableFloatStateOf(9f) }
    var r1 by remember { mutableFloatStateOf(330f) }
    var r2 by remember { mutableFloatStateOf(470f) }
    var capUf by remember { mutableFloatStateOf(100f) }
    var ledEnabled by remember { mutableStateOf(true) }
    var switchClosed by remember { mutableStateOf(true) }
    var waveform by remember { mutableStateOf(ScopeWaveform.SINE) }
    var freqHz by remember { mutableFloatStateOf(60f) }

    val params = remember(topology, voltage, r1, r2, capUf, ledEnabled, switchClosed) {
        CircuitParams(voltage, r1, r2, capUf, ledEnabled, 2.0f, switchClosed, topology)
    }
    val res = remember(params) { CircuitSimulationEngine.solve(params) }
    val scope = remember(waveform, voltage, freqHz, res.rcTimeConstantMs) {
        CircuitSimulationEngine.generateWaveform(waveform, voltage.coerceAtLeast(1f), freqHz, res.rcTimeConstantMs)
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LabSectionHeading("نوع الدارة", "اختر بنية التوصيل لإعادة حساب القيم تلقائياً.")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CircuitTopology.entries) { topo ->
                FilterChip(selected = topology == topo, onClick = { topology = topo }, label = { Text(topo.labelAr) })
            }
        }

        LabSectionHeading("المخطط الكهربائي", "تمثيل مبسط للمكونات وحالة المفتاح والصمام.")
        // Schematic diagram canvas
        Card(shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(2.05f).padding(12.dp)) {
                val left = 56f; val right = size.width - 56f
                val top = 36f; val bot = size.height - 36f
                val midY = (top + bot) / 2f
                val wireCol = if (switchClosed) Color(0xFF0EA5E9) else Color(0xFF64748B)

                // Outer loop wires
                drawLine(wireCol, Offset(left, top), Offset(right, top), 5f)
                drawLine(wireCol, Offset(left, bot), Offset(right, bot), 5f)
                drawLine(wireCol, Offset(left, top), Offset(left, bot), 5f)
                drawLine(wireCol, Offset(right, top), Offset(right, bot), 5f)

                // Battery symbol on left
                drawLine(Color(0xFFF59E0B), Offset(left - 24f, midY - 12f), Offset(left + 24f, midY - 12f), 6f)
                drawLine(Color(0xFFF59E0B), Offset(left - 12f, midY + 12f), Offset(left + 12f, midY + 12f), 6f)

                // Resistor R1 block on top
                drawRect(Color(0xFF0F766E), Offset(size.width * 0.34f, top - 16f), Size(size.width * 0.16f, 32f))
                // R2 or Capacitor on right
                val r2Col = if (topology == CircuitTopology.RC_CHARGING) Color(0xFF8B5CF6) else Color(0xFF0284C7)
                drawRect(r2Col, Offset(right - 16f, midY - 26f), Size(32f, 52f))

                // LED status glow
                if (ledEnabled) {
                    val glow = when {
                        !switchClosed || res.totalCurrentMa < 0.5f -> Color(0xFF475569)
                        res.totalCurrentMa > 30f -> Color(0xFFEF4444)
                        else -> Color(0xFF22C55E)
                    }
                    drawCircle(glow.copy(alpha = 0.28f), 34f, Offset(size.width * 0.68f, top))
                    drawCircle(glow, 14f, Offset(size.width * 0.68f, top))
                }
            }
        }

        if (res.warningAr != null) {
            Surface(color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                    Text(res.warningAr, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        LabSectionHeading("نتائج المحاكاة", "القيم المحسوبة للتيار والقدرة وثابت الزمن.")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricChip("التيار الكلي", "${"%.2f".format(res.totalCurrentMa)} mA", Modifier.weight(1f))
            MetricChip("القدرة", "${"%.1f".format(res.totalPowerMw)} mW", Modifier.weight(1f))
            MetricChip("ثابت RC τ", "${"%.1f".format(res.rcTimeConstantMs)} ms", Modifier.weight(1f))
        }
        Text("حالة LED: ${res.ledStatusAr}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

        LabSectionHeading("معاملات الدارة", "عدّل الجهد والمقاومات والسعة وحالة عناصر الدارة.")
        // Controls
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("إغلاق المفتاح (Switch)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = switchClosed, onCheckedChange = { switchClosed = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("تفعيل دايود LED (Vf = 2.0V)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = ledEnabled, onCheckedChange = { ledEnabled = it })
                }
                Text("جهد المصدر V: ${"%.1f".format(voltage)} V", style = MaterialTheme.typography.labelLarge)
                Slider(value = voltage, onValueChange = { voltage = it }, valueRange = 1f..24f)
                Text("المقاومة R1: ${"%.0f".format(r1)} Ω", style = MaterialTheme.typography.labelLarge)
                Slider(value = r1, onValueChange = { r1 = it }, valueRange = 50f..2200f)
                Text("المقاومة R2: ${"%.0f".format(r2)} Ω", style = MaterialTheme.typography.labelLarge)
                Slider(value = r2, onValueChange = { r2 = it }, valueRange = 50f..2200f)
                Text("السعة C: ${"%.0f".format(capUf)} µF", style = MaterialTheme.typography.labelLarge)
                Slider(value = capUf, onValueChange = { capUf = it }, valueRange = 10f..1000f)
            }
        }

        LabSectionHeading("راسم الإشارة الافتراضي", "اختر شكل الموجة واضبط التردد لمعاينة الاستجابة.")
        // Virtual Oscilloscope
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ScopeWaveform.entries) { wf ->
                FilterChip(selected = waveform == wf, onClick = { waveform = wf }, label = { Text(wf.labelAr) })
            }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1426)),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color(0xFF1E3A5F)),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(2.2f)) {
                    val midY = size.height / 2f
                    val gridCol = Color(0x2838BDF8)
                    for (i in 1..4) {
                        val y = size.height * i / 5f
                        drawLine(gridCol, Offset(0f, y), Offset(size.width, y), 1f)
                    }
                    for (i in 1..6) {
                        val x = size.width * i / 7f
                        drawLine(gridCol, Offset(x, 0f), Offset(x, size.height), 1f)
                    }
                    val maxT = scope.samples.lastOrNull()?.tMs?.coerceAtLeast(1f) ?: 1f
                    val amp = scope.peakV.coerceAtLeast(1f)
                    val path = Path()
                    scope.samples.forEachIndexed { idx, s ->
                        val px = (s.tMs / maxT) * size.width
                        val py = if (waveform == ScopeWaveform.SINE) {
                            midY - (s.voltageV / amp) * (size.height * 0.4f)
                        } else {
                            size.height * 0.85f - (s.voltageV / amp) * (size.height * 0.7f)
                        }
                        if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    drawPath(path, Color(0xFF22D3EE), style = Stroke(width = 4f))
                }
                Text(
                    "Peak: ${"%.1f".format(scope.peakV)}V • RMS: ${"%.2f".format(scope.rmsV)}V • f: ${"%.0f".format(freqHz)}Hz",
                    color = Color(0xFF7DD3FC),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        Text("التردد: ${"%.0f".format(freqHz)} Hz", style = MaterialTheme.typography.labelLarge)
        Slider(value = freqHz, onValueChange = { freqHz = it }, valueRange = 10f..500f)
    }
}
