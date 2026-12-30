package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MediaAsset
import com.example.data.MediaAssetType
import java.util.Locale

@Composable
fun MediaLibraryScreen(
    assets: List<MediaAsset>,
    hasActiveProject: Boolean,
    onImport: (List<Uri>) -> Unit,
    onInsert: (MediaAsset) -> Unit,
    onUpdateMetadata: (String, String, String, String, String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) onImport(uris)
    }
    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<MediaAssetType?>(null) }
    val filteredAssets = remember(assets, query, selectedType) {
        assets.filter { asset ->
            val typeMatches = selectedType == null || asset.type == selectedType
            val search = query.trim()
            val textMatches = search.isBlank() ||
                asset.displayName.contains(search, true) ||
                asset.tags.contains(search, true) ||
                asset.collectionName.contains(search, true) ||
                asset.mimeType.contains(search, true)
            typeMatches && textMatches
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("مكتبة المحتوى والوسائط", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "نظّم وسائطك محلياً. يمكن إدراج الصور والصوت في المشروع؛ أما الفيديو فيُحفظ في المكتبة إلى حين اكتمال مسار تحرير الفيديو.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { picker.launch(arrayOf("image/*", "video/*", "audio/*", "application/pdf")) }) {
                Icon(Icons.Rounded.LibraryAdd, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("استيراد")
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("البحث بالاسم أو الوسوم أو المجموعة") },
        )
        Text(
            "النتائج: " + filteredAssets.size + " من " + assets.size + " ملف",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "الإدراج المباشر متاح حالياً للصور والصوت. ملفات الفيديو محفوظة وقابلة للبحث وإدارة البيانات، لكنها لا تُضاف بعد كطبقات قابلة للتحرير على الخط الزمني.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = selectedType == null,
                    onClick = { selectedType = null },
                    label = { Text("الكل (${assets.size})") },
                )
            }
            items(MediaAssetType.entries) { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                    label = { Text("${type.labelAr} (${assets.count { it.type == type }})") },
                )
            }
        }
        if (filteredAssets.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.LibraryAdd, contentDescription = null, modifier = Modifier.size(42.dp))
                    Text(if (assets.isEmpty()) "مكتبتك فارغة حالياً" else "لا توجد نتائج مطابقة", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "استورد الصور والفيديوهات والموسيقى. يحتفظ التطبيق بنسخة خاصة محلياً لتبقى متاحة دون اتصال.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (assets.isEmpty()) {
                        OutlinedButton(onClick = { picker.launch(arrayOf("image/*", "video/*", "audio/*", "application/pdf")) }) {
                            Text("إضافة أول ملف")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filteredAssets, key = { it.id }) { asset ->
                    MediaAssetCard(
                        asset = asset,
                        hasActiveProject = hasActiveProject,
                        onInsert = { onInsert(asset) },
                        onUpdateMetadata = onUpdateMetadata,
                        onDelete = { onDelete(asset.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaAssetCard(
    asset: MediaAsset,
    hasActiveProject: Boolean,
    onInsert: () -> Unit,
    onUpdateMetadata: (String, String, String, String, String) -> Unit,
    onDelete: () -> Unit,
) {
    var displayName by remember(asset.id) { mutableStateOf(asset.displayName) }
    var tags by remember(asset.id) { mutableStateOf(asset.tags) }
    var collection by remember(asset.id) { mutableStateOf(asset.collectionName) }
    var licenseNote by remember(asset.id) { mutableStateOf(asset.licenseNote) }
    var isEditingMetadata by remember(asset.id) { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when (asset.type) {
                        MediaAssetType.IMAGE -> Icons.Rounded.Image
                        MediaAssetType.VIDEO -> Icons.Rounded.VideoLibrary
                        MediaAssetType.AUDIO -> Icons.Rounded.AudioFile
                        MediaAssetType.OTHER -> Icons.Rounded.InsertDriveFile
                    },
                    contentDescription = null,
                    modifier = Modifier.size(34.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(asset.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${asset.type.labelAr} • ${formatBytes(asset.fileSizeBytes)} • ${asset.mimeType}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val details = buildList {
                        if (asset.width != null && asset.height != null) add("${asset.width}×${asset.height}")
                        asset.durationMs?.let { add(formatDuration(it)) }
                    }.joinToString(" • ")
                    if (details.isNotBlank()) Text(details, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف الوسيط")
                }
            }
            OutlinedButton(
                onClick = { isEditingMetadata = !isEditingMetadata },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (isEditingMetadata) "إخفاء بيانات التنظيم" else "تعديل بيانات التنظيم")
            }
            if (isEditingMetadata) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("اسم العرض") },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = collection,
                        onValueChange = { collection = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text("المجموعة / الحملة") },
                    )
                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text("وسوم مفصولة بفواصل") },
                    )
                }
                OutlinedTextField(
                    value = licenseNote,
                    onValueChange = { licenseNote = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("المصدر أو الترخيص / الملاحظات") },
                )
                Button(
                    onClick = {
                        onUpdateMetadata(asset.id, displayName, tags, collection, licenseNote)
                        isEditingMetadata = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("حفظ بيانات التنظيم")
                }
            }
            if (asset.type == MediaAssetType.IMAGE || asset.type == MediaAssetType.AUDIO) {
                Button(
                    onClick = onInsert,
                    enabled = hasActiveProject,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (asset.type == MediaAssetType.IMAGE) "إدراج في المشهد" else "إضافة إلى الصوت")
                }
            }
            if (asset.type == MediaAssetType.VIDEO) {
                Text(
                    "الفيديو محفوظ وقابل للبحث والتنظيم. إدراجه كطبقة مستقلة على الخط الزمني يحتاج محرر مسارات فيديو متعدد الطبقات.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format(Locale.ROOT, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
}

private fun formatDuration(durationMs: Long): String {
    val seconds = (durationMs / 1000L).coerceAtLeast(0L)
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
