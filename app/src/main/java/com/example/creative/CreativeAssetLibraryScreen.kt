package com.example.creative

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
    assets:List<CreativeRemoteAsset>,loading:Boolean,downloadingAssetId:String?,
    downloadedIds:Set<String>,canApplyAnimation:Boolean,message:String?,
    onRefresh:()->Unit,onDownloadAndUse:(CreativeRemoteAsset)->Unit,modifier:Modifier=Modifier
) {
    var query by remember{mutableStateOf("")}
    var selectedType by remember{mutableStateOf<CreativeAssetType?>(null)}
    LaunchedEffect(Unit){onRefresh()}
    val filtered=remember(assets,query,selectedType){assets.filter{a->
        (selectedType==null||a.type==selectedType)&&(query.isBlank()||a.titleAr.contains(query.trim(),true)||a.categoryAr.contains(query.trim(),true)||a.descriptionAr.contains(query.trim(),true)||a.id.contains(query.trim(),true))
    }}
    Column(modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){
                Text("المكتبة الإبداعية المتصلة",style=MaterialTheme.typography.headlineSmall)
                Text("تتصل بالمستودع مباشرة؛ كل رسم أو شكل أو حركة ملف مستقل يُنزّل ويُتحقق منه ويُحفظ محلياً. لا توجد حزم ZIP.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick=onRefresh,enabled=!loading){if(loading)CircularProgressIndicator(strokeWidth=2.dp) else Icon(Icons.Rounded.Refresh,contentDescription="تحديث المكتبة")}
        }
        OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,label={Text("ابحث عن شكل أو رسمة أو حركة")})
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
            FilterChip(selectedType==null,{selectedType=null},label={Text("الكل")})
            CreativeAssetType.entries.forEach{type->FilterChip(selectedType==type,{selectedType=type},label={Text(type.labelAr)})}
        }
        if(!message.isNullOrBlank()) Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.secondaryContainer)){Text(message,Modifier.fillMaxWidth().padding(10.dp),style=MaterialTheme.typography.bodySmall)}
        if(loading&&assets.isEmpty()){
            Column(Modifier.weight(1f).fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){CircularProgressIndicator();Text("جارٍ الاتصال بالمستودع…",Modifier.padding(top=10.dp))}
        } else if(filtered.isEmpty()){
            Column(Modifier.weight(1f).fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){Icon(Icons.Rounded.AutoAwesome,null);Text(if(assets.isEmpty())"لا توجد عناصر مخزنة. اتصل بالإنترنت وحدّث المكتبة." else "لا توجد نتائج مطابقة.")}
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
                item{Text("العناصر: ${assets.size} • المحفوظ محلياً: ${downloadedIds.size}",style=MaterialTheme.typography.labelMedium)}
                items(filtered,key={it.id}){asset->
                    val busy=downloadingAssetId==asset.id
                    Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerLow)){
                        Row(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                            Icon(when(asset.type){CreativeAssetType.DRAWING->Icons.Rounded.AutoAwesome;CreativeAssetType.SHAPE->Icons.Rounded.Palette;CreativeAssetType.ANIMATION->Icons.Rounded.PlayArrow},null,tint=MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                                Text(asset.titleAr,style=MaterialTheme.typography.titleMedium)
                                Text("${asset.type.labelAr} • ${asset.categoryAr} • ${String.format(java.util.Locale.ROOT,"%.1f KB",asset.sizeBytes/1024f)}",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.secondary)
                                Text(asset.descriptionAr,style=MaterialTheme.typography.bodySmall)
                                if(asset.id in downloadedIds)Text("محفوظ على الجهاز",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
                            }
                            Button(onClick={onDownloadAndUse(asset)},enabled=!busy&&(asset.type!=CreativeAssetType.ANIMATION||canApplyAnimation)){
                                if(busy)CircularProgressIndicator(strokeWidth=2.dp) else Text(if(asset.type==CreativeAssetType.ANIMATION)"تنزيل وتطبيق" else "تنزيل وإضافة")
                            }
                        }
                    }
                }
            }
        }
    }
}
