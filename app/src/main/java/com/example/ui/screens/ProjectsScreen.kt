package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.drawing.StudioRenderer
import com.example.model.HandStyle
import com.example.model.StudioProject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudioProjectsScreen(
    projects: List<StudioProject>,
    onOpenProject: (StudioProject) -> Unit,
    onDuplicateProject: (StudioProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onImportJson: (Uri) -> Unit,
    onCreateNew: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val jsonPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportJson(uri)
    }
    var query by remember { mutableStateOf("") }
    val filteredProjects = remember(projects, query) {
        val search = query.trim()
        if (search.isBlank()) projects else projects.filter { project ->
            project.title.contains(search, ignoreCase = true) ||
                project.language.label.contains(search, ignoreCase = true) ||
                project.aspectRatio.label.contains(search, ignoreCase = true)
        }
    }

    if (projects.isEmpty()) {
        Column(
            modifier = modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_scenes_1797791016178),
                contentDescription = "مكتبة المشاريع فارغة",
                contentScale = ContentScale.Fit,
                modifier = Modifier.widthIn(max = 280.dp).aspectRatio(4f / 3f).clip(RoundedCornerShape(24.dp)),
            )
            Spacer(Modifier.height(20.dp))
            Text("مشاريع Academiyat Video Studio", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("كل مشروع تحفظه أو تستورده بصيغة JSON يظهر هنا جاهزاً للتعديل وإعادة التصدير دون إنترنت.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 380.dp))
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onCreateNew, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("مشروع جديد")
                }
                OutlinedButton(
                    onClick = { jsonPicker.launch(arrayOf("application/json", "text/plain")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("استيراد JSON")
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val renderer = remember(context) { StudioRenderer(context) }
    val formatter = remember { SimpleDateFormat("dd MMM • HH:mm", Locale.forLanguageTag("ar")) }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("مشاريعي (${projects.size})", style = MaterialTheme.typography.headlineMedium)
                    Text("محفوظة محلياً وقابلة للنسخ الاحتياطي JSON", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = { jsonPicker.launch(arrayOf("application/json", "text/plain")) }) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = "استيراد مشروع JSON")
                    }
                    Button(onClick = onCreateNew, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("جديد")
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("ابحث باسم المشروع أو اللغة أو أبعاد الفيديو") },
            )
            Text(
                "المعروض: " + filteredProjects.size + " من " + projects.size + " مشروع",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                if (filteredProjects.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Text(
                                "لا توجد مشاريع تطابق البحث. جرّب عنواناً أو لغة مختلفة.",
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                items(filteredProjects, key = { it.id }) { project ->
                    val firstScene = project.scenes.firstOrNull()
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable { onOpenProject(project) },
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.width(116.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp))) {
                                if (firstScene != null) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        renderer.drawSceneFrame(
                                            canvas = drawContext.canvas.nativeCanvas,
                                            width = size.width,
                                            height = size.height,
                                            scene = firstScene,
                                            sceneIndex = 0,
                                            totalScenes = project.scenes.size,
                                            timeSec = firstScene.durationSec,
                                            boardTheme = project.boardTheme,
                                            fontStyle = project.fontStyle,
                                            handStyle = HandStyle.NONE,
                                            language = project.language,
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(project.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${project.aspectRatio.label} • ${project.scenes.size} مشاهد • ${project.totalDurationSeconds.toInt()}ث", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${project.language.label} • ${formatter.format(Date(project.updatedAtMillis))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                            }
                            Row {
                                IconButton(onClick = { onDuplicateProject(project) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ المشروع")
                                }
                                IconButton(onClick = { onOpenProject(project) }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "فتح المشروع", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onDeleteProject(project.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف المشروع", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
