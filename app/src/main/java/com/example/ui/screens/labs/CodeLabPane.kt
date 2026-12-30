package com.example.ui.screens.labs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.simulation.AlgorithmKind
import com.example.simulation.AlgorithmVisualizerEngine
import kotlinx.coroutines.delay

@Composable
fun CodeLabPane(modifier: Modifier = Modifier) {
    var algo by remember { mutableStateOf(AlgorithmKind.BUBBLE_SORT) }
    val sampleData = remember { listOf(42, 15, 27, 8, 35, 19, 12) }
    val steps = remember(algo) { AlgorithmVisualizerEngine.trace(algo, sampleData, target = 27) }
    var stepIdx by remember(algo) { mutableIntStateOf(0) }
    var autoPlay by remember(algo) { mutableStateOf(false) }

    LaunchedEffect(autoPlay, algo) {
        while (autoPlay) {
            delay(650L)
            if (stepIdx < steps.lastIndex) stepIdx++ else autoPlay = false
        }
    }

    val current = steps[stepIdx.coerceIn(0, steps.lastIndex)]
    val maxVal = (current.array.maxOrNull() ?: 1).coerceAtLeast(1)

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LabSectionHeading("اختيار الخوارزمية", "بدّل طريقة الترتيب أو البحث لمقارنة خطوات التنفيذ.")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AlgorithmKind.entries) { kind ->
                FilterChip(selected = algo == kind, onClick = { algo = kind }, label = { Text(kind.labelAr) })
            }
        }

        LabSectionHeading("تصور التنفيذ", "راقب تغيّر عناصر المصفوفة والعناصر النشطة في كل خطوة.")
        // Animated Bars Visualizer
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(170.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    current.array.forEachIndexed { idx, value ->
                        val barColor = when {
                            idx in current.swappedIndices -> Color(0xFFDC4C3E)
                            idx in current.activeIndices -> Color(0xFFF59E0B)
                            idx in current.sortedIndices -> Color(0xFF0F766E)
                            else -> Color(0xFF3B82F6)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            Text("$value", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(((value.toFloat() / maxVal) * 135f).dp.coerceAtLeast(14.dp))
                                    .background(barColor, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            )
                            Text("[$idx]", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Time Machine Scrubber
                Text("آلة الزمن (Time Machine): خطوة ${stepIdx + 1} من ${steps.size}", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = stepIdx.toFloat(),
                    onValueChange = { autoPlay = false; stepIdx = it.toInt().coerceIn(0, steps.lastIndex) },
                    valueRange = 0f..steps.lastIndex.coerceAtLeast(1).toFloat(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { autoPlay = false; stepIdx = (stepIdx - 1).coerceAtLeast(0) }) {
                        Icon(Icons.Rounded.SkipPrevious, "الخطوة السابقة")
                    }
                    IconButton(onClick = {
                        if (stepIdx >= steps.lastIndex) stepIdx = 0
                        autoPlay = !autoPlay
                    }) {
                        Icon(if (autoPlay) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "تشغيل/إيقاف")
                    }
                    IconButton(onClick = { autoPlay = false; stepIdx = (stepIdx + 1).coerceAtMost(steps.lastIndex) }) {
                        Icon(Icons.Rounded.SkipNext, "الخطوة التالية")
                    }
                }
            }
        }

        LabSectionHeading("شرح الخطوة الحالية", "يتغير الشرح تلقائياً مع تقدم المحاكاة.")
        // Step Explanation
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Text(current.explanationAr, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
        }

        LabSectionHeading("متغيرات التنفيذ", "القيم الحالية للمتغيرات أثناء تنفيذ الخوارزمية.")
        // Live Variable Watch Table
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(current.variables.entries.toList()) { (k, v) ->
                Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(12.dp)) {
                    Text("$k = $v", style = MaterialTheme.typography.labelLarge, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
        }

        LabSectionHeading("الشيفرة شبه البرمجية", "يتم تمييز السطر المرتبط بالخطوة الحالية.")
        // Highlighted Pseudocode
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                algo.pseudocode.forEachIndexed { lineIdx, line ->
                    val active = lineIdx == current.activeLine
                    Surface(color = if (active) Color(0x33F59E0B) else Color.Transparent, shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "${lineIdx + 1}  $line",
                            color = if (active) Color(0xFFFDE047) else Color(0xFFCBD5E1),
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
