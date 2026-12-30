package com.example.creative

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun CreativeAssetLibraryScreen(
    assets: List<CreativeRemoteAsset>,
    loading: Boolean,
    downloadingAssetId: String?,
    downloadedIds: Set<String>,
    canApplyAnimation: Boolean,
    message: String?,
    onRefresh: () -> Unit,
    onDownloadAndUse: (CreativeRemoteAsset) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<CreativeAssetType?>(null) }
    LaunchedEffect(Unit) { onRefresh() }

    val filtered = remember(assets, query, selectedType) {
        val search = query.trim()
        assets.filter { asset ->
            (selectedType == null || asset.type == selectedType) &&
                (search.isBlank() ||
                    asset.titleAr.contains(search, true) ||
                    asset.categoryAr.contains(search, true) ||
                    asset.descriptionAr.contains(search, true) ||
                    asset.id.contains(search, true))
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("المكتبة الإبداعية", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "رسومات وأشكال وحركات تُجلب من المستودع وتُحفظ محلياً لاستخدامها داخل المشروع.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalButton(onClick = onRefresh, enabled = !loading) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                }
                Spacer(Modifier.width(6.dp))
                Text("تحديث")
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("ابحث بالاسم أو المجال أو الوصف") },
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = selectedType == null,
                    onClick = { selectedType = null },
                    label = { Text("الكل (" + assets.size + ")") },
                )
            }
            items(CreativeAssetType.entries) { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                    label = { Text(type.labelAr + " (" + assets.count { it.type == type } + ")") },
                )
            }
        }

        Text(
            "المعروض: " + filtered.size + " من " + assets.size +
                " • المحفوظ على الجهاز: " + downloadedIds.size,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (!message.isNullOrBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Text(
                    message,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        when {
            loading && assets.isEmpty() -> CreativeLibraryStatus(
                title = "جارٍ الاتصال بالمستودع",
                detail = "يتم جلب فهرس الرسومات والأشكال والحركات.",
                loading = true,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            filtered.isEmpty() -> CreativeLibraryStatus(
                title = if (assets.isEmpty()) "المكتبة لا تحتوي عناصر بعد" else "لا توجد نتائج مطابقة",
                detail = if (assets.isEmpty()) {
                    "تحقق من اتصال الإنترنت ثم حدّث المكتبة لجلب العناصر من المستودع."
                } else {
                    "غيّر عبارة البحث أو اختر تصنيف «الكل» لعرض عناصر أخرى."
                },
                onRefresh = if (assets.isEmpty()) onRefresh else null,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(filtered, key = { it.id }) { asset ->
                    val busy = downloadingAssetId == asset.id
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = when (asset.type) {
                                        CreativeAssetType.DRAWING -> Icons.Rounded.AutoAwesome
                                        CreativeAssetType.SHAPE -> Icons.Rounded.Palette
                                        CreativeAssetType.ANIMATION -> Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(asset.titleAr, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        asset.type.labelAr + " • " + asset.categoryAr + " • " +
                                            String.format(java.util.Locale.ROOT, "%.1f KB", asset.sizeBytes / 1024f),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                if (asset.id in downloadedIds) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = MaterialTheme.shapes.small,
                                    ) {
                                        Text(
                                            "محفوظ",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                            }
                            Text(asset.descriptionAr, style = MaterialTheme.typography.bodySmall)
                            if (asset.type == CreativeAssetType.ANIMATION && !canApplyAnimation) {
                                Text(
                                    "تطبيق الحركة يتطلب مشهداً يدعم هذا النوع من الحركات. اختر مشهداً متوافقاً لتفعيل الإجراء.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Button(
                                onClick = { onDownloadAndUse(asset) },
                                enabled = !busy && (asset.type != CreativeAssetType.ANIMATION || canApplyAnimation),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                if (busy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Text(if (asset.type == CreativeAssetType.ANIMATION) "تنزيل وتطبيق" else "تنزيل وإضافة")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreativeLibraryStatus(
    title: String,
    detail: String,
    loading: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (loading) {
                CircularProgressIndicator()
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (onRefresh != null) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onRefresh) { Text("تحديث المكتبة") }
            }
        }
    }
}
