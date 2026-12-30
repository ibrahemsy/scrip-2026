package com.example.ui.screens.labs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.simulation.MedicalRepairKnowledge

@Composable
fun RepairLabPane(
    onOpen3DModel: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var moduleId by remember { mutableStateOf(MedicalRepairKnowledge.repairModules.first().id) }
    val module = remember(moduleId) {
        MedicalRepairKnowledge.repairModules.first { it.id == moduleId }
    }
    var activeStepNum by remember(moduleId) { mutableIntStateOf(1) }
    var selectedAnswers by remember(moduleId) { mutableStateOf(emptyMap<String, Int>()) }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LabSectionHeading("اختيار الجهاز", "حدد الجهاز لعرض العطل الشائع وخطة الفحص المناسبة.")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MedicalRepairKnowledge.repairModules, key = { it.id }) { mod ->
                FilterChip(
                    selected = mod.id == moduleId,
                    onClick = { moduleId = mod.id },
                    label = { Text(mod.deviceTitleAr.substringBefore(":")) },
                )
            }
        }

        // Mandatory Safety Banner
        Surface(
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(22.dp))
                Text(module.safetyBannerAr, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(module.deviceTitleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("العرض/العطل: ${module.faultSymptomAr}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { onOpen3DModel(module.model3DId) }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.ViewInAr, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("فتح التوأم الرقمي 3D وتفكيك الجهاز")
                }
            }
        }

        LabSectionHeading("أدوات العمل", "الأدوات التي يتطلبها سيناريو الفحص والصيانة.")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(module.tools) { tool ->
                Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(50)) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text(tool, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        LabSectionHeading("خطوات الصيانة", "اتبع الخطوات بالترتيب ولا تتجاوز تنبيهات السلامة.")
        module.steps.forEach { step ->
            val selected = step.number == activeStepNum
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().clickable { activeStepNum = step.number },
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
                        Text("${step.number}. ${step.titleAr}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(step.instructionAr, style = MaterialTheme.typography.bodySmall)
                    if (step.safetyNoteAr.isNotBlank()) {
                        Text("⚠ ${step.safetyNoteAr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        LabSectionHeading("اختبر فهمك", "أسئلة قصيرة لمراجعة خطوات التشخيص ومبادئ الصيانة.")
        module.quiz.forEach { q ->
            val chosen = selectedAnswers[q.id]
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(q.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    q.options.forEachIndexed { idx, opt ->
                        val isCorrect = idx == q.correctIndex
                        val bg = when {
                            chosen == null -> MaterialTheme.colorScheme.surfaceVariant
                            idx == chosen && isCorrect -> Color(0xFFDCFCE7)
                            idx == chosen && !isCorrect -> Color(0xFFFEE2E2)
                            isCorrect -> Color(0xFFDCFCE7)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().clickable { selectedAnswers = selectedAnswers + (q.id to idx) },
                        ) {
                            Text(opt, style = MaterialTheme.typography.bodySmall, color = Color(0xFF0F172A), modifier = Modifier.padding(10.dp))
                        }
                    }
                    if (chosen != null) {
                        Text(q.explanation, style = MaterialTheme.typography.labelSmall, color = Color(0xFF0F766E))
                    }
                }
            }
        }
    }
}
