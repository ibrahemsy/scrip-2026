package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.drawing.SketchAsset
import com.example.drawing.SketchLibrary
import com.example.drawing.WhiteboardRenderer

@Composable
fun SketchesScreen(
    hasActiveProject: Boolean,
    onUseSketch: (sketchId: String, labelAr: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val renderer = remember(context) { WhiteboardRenderer(context) }
    val allAssets = remember { SketchLibrary.assets }
    val categories = remember { listOf("الكل") + allAssets.map { it.categoryAr }.distinct() }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedAsset by remember { mutableStateOf<SketchAsset>(allAssets.first()) }
    var replayTrigger by remember { mutableIntStateOf(0) }

    val filtered = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allAssets.filter { asset ->
            val catOk = selectedCategory == "الكل" || asset.categoryAr == selectedCategory
            val qOk = q.isEmpty() ||
                asset.labelAr.lowercase().contains(q) ||
                asset.categoryAr.lowercase().contains(q) ||
                asset.keywords.any { it.lowercase().contains(q) }
            catOk && qOk
        }
    }

    LaunchedEffect(filtered) {
        if (filtered.isNotEmpty() && filtered.none { it.id == selectedAsset.id }) {
            selectedAsset = filtered.first()
        }
    }

    val progress = remember { Animatable(0f) }
    LaunchedEffect(selectedAsset.id, replayTrigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 2200, easing = LinearEasing))
    }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column {
            Text("مكتبة الرسومات باليد (${allAssets.size})", style = MaterialTheme.typography.headlineMedium)
            Text("ابحث وعاين حركة رسم اليد ثم أضف العنصر مباشرة للمشهد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("ابحث بالاسم أو الكلمة (مثال: علوم، ذكاء، كتاب، ماء)") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Rounded.Close, contentDescription = "مسح البحث") }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
                FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
            }
        }

        // Live animated preview card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(124.dp).clip(RoundedCornerShape(18.dp)).clickable { replayTrigger++ },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        renderer.drawSketchPreview(
                            canvas = drawContext.canvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            sketchId = selectedAsset.id,
                            primaryColor = 0xFF14213D.toInt(),
                            accentColor = 0xFFD97706.toInt(),
                            progress = progress.value,
                            showHand = true,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(selectedAsset.labelAr, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                        IconButton(onClick = { replayTrigger++ }) { Icon(Icons.Rounded.Replay, contentDescription = "إعادة الرسم") }
                    }
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(50)) {
                        Text(selectedAsset.categoryAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { onUseSketch(selectedAsset.id, selectedAsset.labelAr) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (hasActiveProject) "إضافة للمشهد" else "ابدأ بهذه الرسمة")
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 102.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (filtered.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(
                            "لا توجد رسومات تطابق البحث والتصنيف. جرّب تغيير كلمة البحث أو اختر «الكل».",
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
            items(filtered, key = { it.id }) { asset ->
                val isSelected = asset.id == selectedAsset.id
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable {
                        selectedAsset = asset
                        replayTrigger++
                    },
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.1f), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(54.dp)) {
                                renderer.drawSketchPreview(
                                    canvas = drawContext.canvas.nativeCanvas,
                                    width = size.width,
                                    height = size.height,
                                    sketchId = asset.id,
                                    primaryColor = 0xFF14213D.toInt(),
                                    accentColor = 0xFF0F766E.toInt(),
                                    progress = 1f,
                                    showHand = false,
                                )
                            }
                        }
                        Text(asset.labelAr, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            }
        }
    }
}
