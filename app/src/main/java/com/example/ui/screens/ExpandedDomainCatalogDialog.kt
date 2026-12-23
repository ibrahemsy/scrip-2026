package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.education.EducationDomainRepository
import com.example.education.EducationSpecialtyDomain
import kotlinx.coroutines.CancellationException

@Composable
fun ExpandedDomainCatalogDialog(
    repository: EducationDomainRepository,
    onDismiss: () -> Unit,
) {
    var domains by remember { mutableStateOf<List<EducationSpecialtyDomain>>(emptyList()) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var copied by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(repository) {
        loading = true
        try {
            domains = repository.loadExpandedDomains()
            selectedId = domains.firstOrNull()?.id
            error = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = failure.localizedMessage ?: "تعذر تحميل تصنيف المجالات الموسع."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(query) { copied = false }

    val visible = remember(domains, query) {
        val q = query.trim()
        if (q.isBlank()) domains else domains.filter {
            it.titleAr.contains(q, true) ||
                it.titleEn.contains(q, true) ||
                it.groupTitleAr.contains(q, true) ||
                it.groupTitleEn.contains(q, true) ||
                it.id.contains(q, true) ||
                it.subdomains.any { sub -> sub.contains(q, true) } ||
                it.visualizationExamplesAr.any { example -> example.contains(q, true) } ||
                it.specialtyScopeNoteAr.contains(q, true) ||
                it.visualizationProfileId.contains(q, true)
        }
    }
    val selected = domains.firstOrNull { it.id == selectedId }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.96f).fillMaxHeight(0.92f).widthIn(max = 980.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
        ) {
            Column(Modifier.fillMaxSize().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("دليل المجالات التعليمية الموسع", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("425 تخصصاً ومجالاً فرعياً • 20 مجموعة • 3 محاور فرعية لكل مجال",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "إغلاق")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("ابحث باسم المجال أو المجموعة أو المحور الفرعي") },
                )
                Spacer(Modifier.height(8.dp))
                if (loading) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (domains.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(error ?: "لا توجد مجالات متاحة.")
                    }
                } else {
                    Text(visible.size.toString() + " من " + domains.size + " مجال",
                        style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            items(visible, key = { it.id }) { domain ->
                                val active = domain.id == selectedId
                                Card(
                                    onClick = { selectedId = domain.id },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (active) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                    ),
                                ) {
                                    Column(Modifier.padding(9.dp)) {
                                        Text(domain.titleAr, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                                        Text(domain.groupTitleAr, style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        Divider(Modifier.fillMaxHeight().width(1.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        Column(Modifier.weight(1.15f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                            if (selected == null) {
                                Text("اختر مجالاً لعرض تفاصيله.")
                            } else {
                                Text(selected.titleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(selected.titleEn, style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(selected.id + " • تخصص أو مجال فرعي ضمن التصنيف الموسع",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                                Text(selected.groupTitleAr, fontWeight = FontWeight.SemiBold)
                                Text("المحاور الفرعية", fontWeight = FontWeight.Bold)
                                selected.subdomains.forEach { Text("• " + it, style = MaterialTheme.typography.bodySmall) }
                                Spacer(Modifier.height(8.dp))
                                Text("أنواع الرسومات المخطط لها", fontWeight = FontWeight.Bold)
                                selected.visualizationPlan.forEach { kind ->
                                    Text("• " + visualizationLabel(kind), style = MaterialTheme.typography.bodySmall)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("أمثلة رسومات موجهة لهذا التخصص", fontWeight = FontWeight.Bold)
                                selected.visualizationExamplesAr.forEach { example ->
                                    Text("• " + example, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(selected.specialtyScopeNoteAr, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        val outline = buildString {
                                            appendLine("بطاقة تخصص تعليمي")
                                            appendLine("التخصص: ${selected.titleAr} (${selected.titleEn})")
                                            appendLine("المعرّف: ${selected.id}")
                                            appendLine("المجموعة: ${selected.groupTitleAr}")
                                            appendLine("المحاور:")
                                            selected.subdomains.forEach { appendLine("- $it") }
                                            appendLine("خطة التمثيل البصري:")
                                            selected.visualizationPlan.forEach { appendLine("- ${visualizationLabel(it)}") }
                                            appendLine("أمثلة رسومات موجهة للمجموعة:")
                                            selected.visualizationExamplesAr.forEach { appendLine("- $it") }
                                            appendLine("تنبيه تخصصي: ${selected.specialtyScopeNoteAr}")
                                            appendLine("ملاحظة: هذه بطاقة تنظيمية وخطة إنتاج أولية، وليست درساً مكتملاً أو رسومات علمية معتمدة.")
                                        }
                                        clipboard.setText(AnnotatedString(outline))
                                        copied = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(if (copied) "تم نسخ بطاقة التخصص" else "نسخ بطاقة التخصص لإعداد الدرس")
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("هذا الدليل يعرض التصنيف وخطط التمثيل البصري. لا يعني أن كل محور أصبح درساً مكتمل المحتوى أو رسماً علمياً معتمداً.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}


private fun visualizationLabel(kind: String): String = when (kind) {
    "labeled-diagram" -> "رسم توضيحي بأجزاء مسماة"
    "process-flow" -> "مخطط تدفق للخطوات والعمليات"
    "concept-map" -> "خريطة مفاهيم مترابطة"
    "comparison-matrix" -> "مصفوفة مقارنة"
    "timeline" -> "خط زمني"
    "hierarchy-tree" -> "شجرة هرمية"
    "cycle-diagram" -> "مخطط دورة مترابطة"
    "radial-map" -> "خريطة شعاعية"
    "worked-example" -> "مثال تطبيقي محلول"
    "data-chart" -> "مخطط بيانات"
    "anatomical-callout" -> "رسم توضيحي بتسميات للأجزاء"
    "decision-tree" -> "شجرة قرار"
    else -> kind.replace("-", " ")
}
