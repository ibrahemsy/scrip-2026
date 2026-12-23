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
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
                        Text(activeModule.accuracyTag.labelAr, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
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
                if (visibleModules.isEmpty()) {
                    Text("لا توجد نتائج مطابقة. جرّب كلمة بحث أخرى.", modifier = Modifier.padding(horizontal = 18.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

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
