package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import com.example.model.StudioProject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectKnowledgeSheet(
    project: StudioProject,
    explainAnswer: String,
    isExplaining: Boolean,
    onAskExplain: (topic: String, levelAr: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    var topic by remember { mutableStateOf(project.title) }
    var level by remember { mutableStateOf("مبسّط للطالب") }
    var answers by remember { mutableStateOf(emptyMap<String, Int>()) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("معرفة المشروع: ${project.domain.labelAr}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            if (project.domain.safetyDisclaimerAr.isNotBlank()) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(project.domain.safetyDisclaimerAr, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp)) }, label = { Text("اشرح أي شيء") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, leadingIcon = { Icon(Icons.Rounded.Quiz, null, Modifier.size(16.dp)) }, label = { Text("الاختبار (${project.quizQuestions.size})") })
                FilterChip(selected = tab == 2, onClick = { tab = 2 }, leadingIcon = { Icon(Icons.Rounded.MenuBook, null, Modifier.size(16.dp)) }, label = { Text("المراجع (${project.references.size})") })
            }

            when (tab) {
                0 -> {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("ما المفهوم الذي تريد شرحه؟") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("مبسّط للطالب", "متوسط", "متقدم جامعي").forEach { lv ->
                            FilterChip(selected = level == lv, onClick = { level = lv }, label = { Text(lv) })
                        }
                    }
                    Button(
                        onClick = { onAskExplain(topic, level) },
                        enabled = !isExplaining && topic.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (isExplaining) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Text("اشرح الآن بالذكاء الاصطناعي")
                        }
                    }
                    if (explainAnswer.isNotBlank()) {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), shape = RoundedCornerShape(14.dp)) {
                            Text(explainAnswer, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                        }
                    }
                }
                1 -> {
                    if (project.quizQuestions.isEmpty()) {
                        Text("لا توجد أسئلة بعد. أنشئ مشروعاً بالذكاء الاصطناعي أو جرّب استوديو الصيانة والمحاكاة.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        project.quizQuestions.forEach { q ->
                            val chosen = answers[q.id]
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(q.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    q.options.forEachIndexed { idx, opt ->
                                        val bg = when {
                                            chosen == null -> MaterialTheme.colorScheme.surfaceVariant
                                            idx == q.correctIndex -> Color(0xFFDCFCE7)
                                            idx == chosen -> Color(0xFFFEE2E2)
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                        Surface(color = bg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().clickable { answers = answers + (q.id to idx) }) {
                                            Text(opt, style = MaterialTheme.typography.bodySmall, color = Color(0xFF0F172A), modifier = Modifier.padding(10.dp))
                                        }
                                    }
                                    if (chosen != null && q.explanation.isNotBlank()) {
                                        Text(q.explanation, style = MaterialTheme.typography.labelSmall, color = Color(0xFF0F766E))
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (project.references.isEmpty()) {
                        Text("لا توجد مراجع مسجلة لهذا المشروع بعد.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        project.references.forEach { ref ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(ref.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(ref.authorOrSource, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(ref.accuracyTag.labelAr, style = MaterialTheme.typography.labelSmall, color = Color(0xFF0F766E))
                                    if (ref.licenseNote.isNotBlank()) Text(ref.licenseNote, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
