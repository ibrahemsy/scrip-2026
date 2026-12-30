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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.simulation.WeatherSimulationEngine
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WeatherLabPane(modifier: Modifier = Modifier) {
    var altitudeKm by remember { mutableFloatStateOf(2.0f) }
    var surfaceTempC by remember { mutableFloatStateOf(26f) }
    var humidityPct by remember { mutableFloatStateOf(65f) }
    var windMs by remember { mutableFloatStateOf(12f) }
    var spin by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(windMs) {
        while (true) {
            delay(33L)
            spin += 0.02f + (windMs / 350f)
        }
    }

    val sample = remember(altitudeKm, surfaceTempC, humidityPct, windMs) {
        WeatherSimulationEngine.computeAtmosphere(altitudeKm, surfaceTempC, humidityPct, windMs)
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                "نموذج الغلاف الجوي القياسي ISA ومعادلة ماغنوس التعليمية (ليس للتنبؤ التشغيلي).",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(10.dp),
            )
        }

        LabSectionHeading("مشهد الغلاف الجوي", "مقطع تعليمي يوضح الطبقات والسحب وحركة نموذج الضغط المنخفض.")
        // Combined Atmospheric Cross-Section + Animated Cyclone Radar
        Card(shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(1.65f)) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0B1120), Color(0xFF1D4ED8), Color(0xFF38BDF8), Color(0xFFBAE6FD))
                    )
                )

                // Cloud base LCL altitude band
                val cloudRatio = (1f - (sample.cloudBaseM / 12000f).coerceIn(0.05f, 0.85f))
                val cloudY = size.height * (0.28f + cloudRatio * 0.62f)
                drawCircle(Color.White.copy(alpha = 0.72f), 32f, Offset(size.width * 0.25f, cloudY))
                drawCircle(Color.White.copy(alpha = 0.82f), 40f, Offset(size.width * 0.31f, cloudY - 8f))
                drawCircle(Color.White.copy(alpha = 0.70f), 30f, Offset(size.width * 0.37f, cloudY + 2f))

                // Altitude probe marker
                val probeY = size.height * (1f - (altitudeKm / 30f).coerceIn(0.04f, 0.96f))
                drawLine(Color(0xFFFDE047), Offset(0f, probeY), Offset(size.width * 0.56f, probeY), 3f)
                drawCircle(Color(0xFFF59E0B), 10f, Offset(size.width * 0.50f, probeY))

                // Animated Low-Pressure Cyclone Spiral on the right
                val cx = size.width * 0.77f
                val cy = size.height * 0.52f
                drawCircle(Color(0x440F172A), size.height * 0.34f, Offset(cx, cy))
                for (arm in 0..3) {
                    val p = Path()
                    val baseAngle = spin + arm * (Math.PI.toFloat() / 2f)
                    for (s in 0..24) {
                        val t = s / 24f
                        val r = 10f + t * (size.height * 0.30f)
                        val a = baseAngle + t * 2.8f
                        val px = cx + r * cos(a)
                        val py = cy + r * sin(a)
                        if (s == 0) p.moveTo(px, py) else p.lineTo(px, py)
                    }
                    drawPath(p, Color(0xFF7DD3FC), style = Stroke(width = 3.5f))
                }
                drawCircle(Color(0xFFEF4444), 10f, Offset(cx, cy))
            }
        }

        LabSectionHeading("المؤشرات الجوية", "قيم مشتقة من مدخلات المحاكاة التعليمية.")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricChip("الضغط", "${"%.0f".format(sample.pressureHpa)} hPa", Modifier.weight(1f))
            MetricChip("الحرارة عند الارتفاع", "${"%.1f".format(sample.temperatureC)} °C", Modifier.weight(1f))
            MetricChip("قاعدة السحب LCL", "${"%.0f".format(sample.cloudBaseM)} m", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricChip("نقطة الندى", "${"%.1f".format(sample.dewPointC)} °C", Modifier.weight(1f))
            MetricChip("الكثافة", "${"%.2f".format(sample.densityKgM3)} kg/m³", Modifier.weight(1f))
            MetricChip("الرياح", sample.windScaleAr, Modifier.weight(1f))
        }

        Text("الطبقة الجوية: ${sample.layerAr}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

        LabSectionHeading("مدخلات المحاكاة", "غيّر الارتفاع وحرارة السطح والرطوبة وسرعة الرياح.")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("الارتفاع: ${"%.1f".format(altitudeKm)} km", style = MaterialTheme.typography.labelLarge)
                Slider(value = altitudeKm, onValueChange = { altitudeKm = it }, valueRange = 0f..35f)
                Text("حرارة السطح: ${"%.0f".format(surfaceTempC)} °C", style = MaterialTheme.typography.labelLarge)
                Slider(value = surfaceTempC, onValueChange = { surfaceTempC = it }, valueRange = -15f..48f)
                Text("الرطوبة النسبية: ${"%.0f".format(humidityPct)}%", style = MaterialTheme.typography.labelLarge)
                Slider(value = humidityPct, onValueChange = { humidityPct = it }, valueRange = 10f..100f)
                Text("سرعة الرياح: ${"%.0f".format(windMs)} m/s", style = MaterialTheme.typography.labelLarge)
                Slider(value = windMs, onValueChange = { windMs = it }, valueRange = 0f..35f)
            }
        }
    }
}
