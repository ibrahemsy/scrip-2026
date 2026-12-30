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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.simulation.PendulumParams
import com.example.simulation.PhysicsSimulationEngine
import com.example.simulation.ProjectileParams
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private enum class PhysicsExp(val labelAr: String) {
    PROJECTILE("حركة المقذوفات"),
    PENDULUM("البندول البسيط (RK4)"),
}

@Composable
fun PhysicsLabPane(modifier: Modifier = Modifier) {
    var experiment by remember { mutableStateOf(PhysicsExp.PROJECTILE) }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LabSectionHeading("اختيار التجربة", "انتقل بين حركة المقذوفات والبندول لمقارنة النماذج الفيزيائية.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PhysicsExp.entries.forEach { exp ->
                FilterChip(selected = experiment == exp, onClick = { experiment = exp }, label = { Text(exp.labelAr) })
            }
        }

        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                if (experiment == PhysicsExp.PROJECTILE)
                    "نموذج تحليلي دقيق — بإهمال مقاومة الهواء"
                else
                    "محاكاة عددية بطريقة Runge-Kutta (RK4) — غير خطية",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }

        if (experiment == PhysicsExp.PROJECTILE) ProjectileSimSection() else PendulumSimSection()
    }
}

@Composable
private fun ProjectileSimSection() {
    var speed by remember { mutableFloatStateOf(25f) }
    var angle by remember { mutableFloatStateOf(45f) }
    var gravity by remember { mutableFloatStateOf(9.81f) }
    var running by remember { mutableStateOf(true) }
    var timeSec by remember { mutableFloatStateOf(0f) }

    val params = remember(speed, angle, gravity) { ProjectileParams(speed, angle, gravity) }
    val summary = remember(params) { PhysicsSimulationEngine.computeProjectile(params) }

    LaunchedEffect(running, params) {
        while (running) {
            delay(33L)
            timeSec += 0.033f
            if (timeSec > summary.flightTimeSec) timeSec = 0f
        }
    }

    val current = PhysicsSimulationEngine.sampleProjectileAt(params, timeSec.coerceAtMost(summary.flightTimeSec))

    LabSectionHeading("محاكاة حركة المقذوف", "تابع المسار ومتجه السرعة خلال زمن الرحلة.")
    Card(shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column {
            Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(1.55f).padding(12.dp)) {
                val pad = 28f
                val maxX = summary.rangeM.coerceAtLeast(10f) * 1.08f
                val maxY = summary.maxHeightM.coerceAtLeast(5f) * 1.25f
                val plotW = size.width - pad * 2
                val plotH = size.height - pad * 2
                fun sx(x: Float) = pad + (x / maxX) * plotW
                fun sy(y: Float) = size.height - pad - (y / maxY) * plotH

                // Axes
                drawLine(Color(0xFF94A3B8), Offset(pad, size.height - pad), Offset(size.width - pad, size.height - pad), 3f)
                drawLine(Color(0xFF94A3B8), Offset(pad, pad), Offset(pad, size.height - pad), 3f)

                // Trajectory path
                val path = Path()
                summary.samples.forEachIndexed { idx, s ->
                    if (idx == 0) path.moveTo(sx(s.xM), sy(s.yM)) else path.lineTo(sx(s.xM), sy(s.yM))
                }
                drawPath(path, Color(0xFF0EA5E9), style = Stroke(width = 5f))

                // Current ball + velocity vector
                val bx = sx(current.xM); val by = sy(current.yM)
                drawLine(Color(0xFFD97706), Offset(bx, by), Offset(bx + current.vxMs * 1.8f, by - current.vyMs * 1.8f), 4f)
                drawCircle(Color(0xFFDC4C3E), radius = 14f, center = Offset(bx, by))
            }
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("t = ${"%.2f".format(timeSec)}s • v = ${"%.1f".format(current.speedMs)} m/s", style = MaterialTheme.typography.labelLarge)
                Row {
                    IconButton(onClick = { running = !running }) { Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "تشغيل/إيقاف") }
                    IconButton(onClick = { timeSec = 0f }) { Icon(Icons.Rounded.Replay, "إعادة") }
                }
            }
        }
    }

    LabSectionHeading("نتائج المقذوف", "المدى الأفقي وأقصى ارتفاع وزمن الطيران.")
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricChip("المدى الأفقي", "${"%.1f".format(summary.rangeM)} m", Modifier.weight(1f))
        MetricChip("أقصى ارتفاع", "${"%.1f".format(summary.maxHeightM)} m", Modifier.weight(1f))
        MetricChip("زمن الطيران", "${"%.2f".format(summary.flightTimeSec)} s", Modifier.weight(1f))
    }

    LabSectionHeading("معاملات المقذوف", "اضبط السرعة الابتدائية وزاوية الإطلاق وشدة الجاذبية.")
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("السرعة الابتدائية v₀: ${"%.0f".format(speed)} m/s", style = MaterialTheme.typography.labelLarge)
            Slider(value = speed, onValueChange = { speed = it; timeSec = 0f }, valueRange = 5f..60f)
            Text("زاوية الإطلاق θ: ${"%.0f".format(angle)}°", style = MaterialTheme.typography.labelLarge)
            Slider(value = angle, onValueChange = { angle = it; timeSec = 0f }, valueRange = 10f..80f)
            Text("الجاذبية g: ${"%.2f".format(gravity)} m/s² (الأرض 9.81 • القمر 1.62)", style = MaterialTheme.typography.labelLarge)
            Slider(value = gravity, onValueChange = { gravity = it; timeSec = 0f }, valueRange = 1.62f..24.79f)
        }
    }
}

@Composable
private fun PendulumSimSection() {
    var lengthM by remember { mutableFloatStateOf(1.6f) }
    var initAngle by remember { mutableFloatStateOf(40f) }
    var damping by remember { mutableFloatStateOf(0.03f) }
    var running by remember { mutableStateOf(true) }

    val params = remember(lengthM, initAngle, damping) { PendulumParams(lengthM, 9.81f, initAngle, damping) }
    var state by remember(params) { mutableStateOf(PhysicsSimulationEngine.initialPendulumState(params)) }

    LaunchedEffect(running, params) {
        while (running) {
            delay(16L)
            state = PhysicsSimulationEngine.stepPendulumRk4(state, params, 0.016f)
        }
    }

    val period = PhysicsSimulationEngine.pendulumSmallAnglePeriod(lengthM, 9.81f)
    val totalE = state.totalEnergyJ.coerceAtLeast(0.001f)

    LabSectionHeading("محاكاة البندول", "شاهد الحركة الدورية وتأثير طول الخيط وزاوية البدء والتخميد.")
    Card(shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column {
            Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(1.45f).padding(12.dp)) {
                val pivot = Offset(size.width / 2f, 26f)
                val rodPx = (size.height * 0.65f) * (lengthM / 2.2f).coerceIn(0.45f, 1.0f)
                val bob = Offset(
                    pivot.x + rodPx * sin(state.angleRad),
                    pivot.y + rodPx * cos(state.angleRad),
                )
                drawLine(Color(0xFF64748B), Offset(pivot.x - 80f, pivot.y), Offset(pivot.x + 80f, pivot.y), 6f)
                drawLine(Color(0xFF0F766E), pivot, bob, 5f)
                drawCircle(Color(0xFF14213D), 10f, pivot)
                drawCircle(Color(0xFFD97706), 24f, bob)
            }
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("θ = ${"%.1f".format(state.angleDeg)}° • T₀ ≈ ${"%.2f".format(period)} s", style = MaterialTheme.typography.labelLarge)
                Row {
                    IconButton(onClick = { running = !running }) { Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "تشغيل/إيقاف") }
                    IconButton(onClick = { state = PhysicsSimulationEngine.initialPendulumState(params) }) { Icon(Icons.Rounded.Replay, "إعادة") }
                }
            }
        }
    }

    LabSectionHeading("الطاقة ومعاملات البندول", "قارن طاقتي الحركة والوضع ثم عدّل خصائص التجربة.")
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("طاقة الحركة KE: ${"%.2f".format(state.kineticEnergyJ)} J", style = MaterialTheme.typography.labelSmall)
            LinearProgressIndicator(progress = { (state.kineticEnergyJ / totalE).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
            Text("طاقة الوضع PE: ${"%.2f".format(state.potentialEnergyJ)} J", style = MaterialTheme.typography.labelSmall)
            LinearProgressIndicator(progress = { (state.potentialEnergyJ / totalE).coerceIn(0f, 1f) }, color = Color(0xFFD97706), modifier = Modifier.fillMaxWidth())

            Text("طول الخيط L: ${"%.2f".format(lengthM)} m", style = MaterialTheme.typography.labelLarge)
            Slider(value = lengthM, onValueChange = { lengthM = it }, valueRange = 0.4f..3.0f)
            Text("الزاوية الابتدائية: ${"%.0f".format(initAngle)}°", style = MaterialTheme.typography.labelLarge)
            Slider(value = initAngle, onValueChange = { initAngle = it }, valueRange = 5f..85f)
            Text("معامل التخميد: ${"%.2f".format(damping)}", style = MaterialTheme.typography.labelLarge)
            Slider(value = damping, onValueChange = { damping = it }, valueRange = 0f..0.3f)
        }
    }
}

@Composable
fun MetricChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}
