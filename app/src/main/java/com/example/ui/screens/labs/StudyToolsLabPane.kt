package com.example.ui.screens.labs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.study.StudyLabCatalog
import com.example.study.CoreScienceLabCatalog
import com.example.study.AdvancedScienceLabCatalog
import com.example.study.StudyLabOutcome

@Composable
fun StudyToolsLabPane(
    labId: String,
    modifier: Modifier = Modifier,
) {
    val definition = remember(labId) { StudyLabCatalog.get(labId) ?: CoreScienceLabCatalog.get(labId) ?: AdvancedScienceLabCatalog.get(labId) }
    if (definition == null) {
        Column(modifier = modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("لم يتم العثور على المختبر", style = MaterialTheme.typography.titleLarge)
            Text("تحقق من تحديث التطبيق أو اختر مختبراً آخر.")
        }
        return
    }

    var values by remember(labId) {
        mutableStateOf(definition.fields.associate { it.key to it.defaultValue })
    }
    var outcome by remember(labId) { mutableStateOf<StudyLabOutcome?>(null) }
    var error by remember(labId) { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(definition.titleAr, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(definition.summaryAr, style = MaterialTheme.typography.bodyMedium)
                Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), shape = RoundedCornerShape(12.dp)) {
                    Text(
                        "بيئة تعلم تفاعلية • أدوات وتطبيقات ومراجعة",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        Card(shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("ماذا ستدرس في هذا المختبر؟", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                definition.tools.forEachIndexed { index, tool ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${index + 1}.", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(tool, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        Card(shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.Icon(Icons.Rounded.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("أداة المختبر التفاعلية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Text(definition.exerciseAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                definition.fields.forEach { field ->
                    OutlinedTextField(
                        value = values[field.key].orEmpty(),
                        onValueChange = { newValue ->
                            values = values + (field.key to newValue)
                            outcome = null
                            error = null
                        },
                        label = { Text(field.label) },
                        placeholder = { Text(field.hint) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = !field.multiline,
                        minLines = if (field.multiline) 3 else 1,
                        maxLines = if (field.multiline) 5 else 1,
                        shape = RoundedCornerShape(14.dp),
                    )
                }
                Button(
                    onClick = {
                        try {
                            outcome = if (AdvancedScienceLabCatalog.contains(labId)) AdvancedScienceLabCatalog.calculate(labId, values) else if (CoreScienceLabCatalog.contains(labId)) CoreScienceLabCatalog.calculate(labId, values) else StudyLabCatalog.calculate(labId, values)
                            error = null
                        } catch (e: IllegalArgumentException) {
                            outcome = null
                            error = e.message ?: "تعذر تنفيذ الحساب؛ راجع المدخلات."
                        } catch (e: Exception) {
                            outcome = null
                            error = "تعذر تنفيذ الأداة. راجع القيم المدخلة وحاول مجدداً."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (definition.calculator == "worksheet" || definition.calculator in setOf("language", "citation", "history", "law")) "إنشاء ورقة العمل" else "احسب واعرض النتيجة")
                }
                if (error != null) {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                        Text(error.orEmpty(), modifier = Modifier.fillMaxWidth().padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
                outcome?.let { result ->
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(result.titleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            result.details.forEach { line ->
                                Text("• $line", style = MaterialTheme.typography.bodyMedium)
                            }
                            if (result.cautionAr.isNotBlank()) {
                                Text(result.cautionAr, color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(18.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("نشاط للمراجعة والتطبيق", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Text(definition.exerciseAr, style = MaterialTheme.typography.bodyMedium)
                Text("سجّل خطواتك، والوحدات، والمراجع، والافتراضات قبل اعتماد النتيجة في واجب أو مشروع.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        AdvancedScienceLabQuizCard(labId = labId)

        if (definition.scopeNoteAr.isNotBlank()) {
            Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(14.dp)) {
                Text(
                    definition.scopeNoteAr,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
    }
}


@Composable
private fun AdvancedScienceLabQuizCard(labId: String) {
    val quiz = remember(labId) { com.example.study.AdvancedScienceQuizCatalog.get(labId) }
    if (quiz != null) {
        var selectedIndex by remember(labId) { mutableStateOf<Int?>(null) }
        var submitted by remember(labId) { mutableStateOf(false) }

        Card(
            shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Text("اختبر فهمك", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(quiz.question, style = MaterialTheme.typography.bodyMedium)
                quiz.options.forEachIndexed { index, option ->
                    Button(
                        onClick = { if (!submitted) selectedIndex = index },
                        enabled = !submitted,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("${index + 1}. $option")
                    }
                }
                Button(
                    onClick = { submitted = true },
                    enabled = selectedIndex != null && !submitted,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("تحقق من الإجابة")
                }
                if (submitted) {
                    val isCorrect = selectedIndex == quiz.correctIndex
                    Surface(
                        color = if (isCorrect) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                if (isCorrect) "إجابة صحيحة ✓" else "الإجابة غير صحيحة",
                                fontWeight = FontWeight.Bold,
                                color = if (isCorrect) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(quiz.explanation, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Button(
                        onClick = { selectedIndex = null; submitted = false },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("إعادة المحاولة")
                    }
                }
            }
        }
    }
}
