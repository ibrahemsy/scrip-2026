package com.example.ui.screens.labs

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.StudioEngineRegistry

@Composable
fun LabsHubScreen(
    initialLabId: String = "studio3d",
    onInsertSnapshotToBoard: (Uri, String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeLabId by remember(initialLabId) { mutableStateOf(initialLabId) }
    var target3DModelId by remember { mutableStateOf("heart") }
    var searchQuery by remember { mutableStateOf("") }

    val modules = StudioEngineRegistry.modules
    val activeModule = remember(activeLabId) { StudioEngineRegistry.byId(activeLabId) ?: modules.first() }
    val visibleModules = remember(searchQuery, modules) {
        val q = searchQuery.trim()
        if (q.isBlank()) modules else modules.filter {
            it.titleAr.contains(q, ignoreCase = true) ||
                it.subtitleAr.contains(q, ignoreCase = true) ||
                it.engineType.contains(q, ignoreCase = true) ||
                it.id.contains(q, ignoreCase = true)
        }
    }

    LaunchedEffect(visibleModules) {
        if (visibleModules.isNotEmpty() && visibleModules.none { it.id == activeLabId }) {
            activeLabId = visibleModules.first().id
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 1.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("مراكز الدراسة والمختبرات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${modules.size} مختبراً تخصصياً • اختر المجال أو ابحث عنه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (visibleModules.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(activeModule.titleAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(activeModule.subtitleAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "نوع المحرك: " + activeModule.engineType + " • " + activeModule.accuracyTag.labelAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    singleLine = true,
                    placeholder = { Text("ابحث عن مختبر: طب، لغات، محاسبة، هندسة...") },
                    shape = MaterialTheme.shapes.large,
                )
                Text(
                    "المجالات المتاحة: " + visibleModules.size + " من " + modules.size,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    items(visibleModules, key = { it.id }) { mod ->
                        FilterChip(
                            selected = activeLabId == mod.id,
                            onClick = { activeLabId = mod.id },
                            label = { Text(mod.titleAr.removePrefix("مختبر ").removePrefix("استوديو ").take(20)) },
                            modifier = Modifier.testTag("lab_tab_${mod.id}"),
                        )
                    }
                }
            }
        }

        if (visibleModules.isEmpty()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Rounded.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("لا توجد مختبرات تطابق البحث", style = MaterialTheme.typography.titleMedium)
                Text(
                    "جرّب كلمة أوسع مثل: علوم، هندسة، طب أو لغات.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            when (activeLabId) {
            "studio3d" -> Studio3DLabPane(
                initialModelId = target3DModelId,
                onInsertSnapshotToBoard = onInsertSnapshotToBoard,
                onNotify = onNotify,
                modifier = Modifier.weight(1f),
            )
            "physics" -> PhysicsLabPane(modifier = Modifier.weight(1f))
            "electronics" -> ElectronicsLabPane(modifier = Modifier.weight(1f))
            "chemistry" -> ChemistryLabPane(
                onInsertSnapshotToBoard = onInsertSnapshotToBoard,
                modifier = Modifier.weight(1f),
            )
            "repair" -> RepairLabPane(
                onOpen3DModel = { id ->
                    target3DModelId = id
                    activeLabId = "studio3d"
                },
                modifier = Modifier.weight(1f),
            )
            "weather" -> WeatherLabPane(modifier = Modifier.weight(1f))
            "code" -> CodeLabPane(modifier = Modifier.weight(1f))
            else -> StudyToolsLabPane(labId = activeLabId, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun LabSectionHeading(
    title: String,
    description: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        if (!description.isNullOrBlank()) {
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
