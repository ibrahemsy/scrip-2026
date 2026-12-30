package com.example.creative

import android.content.Context
import com.example.model.CustomStroke
import com.example.model.ElementAnimation
import com.example.model.StrokePoint
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class CreativeAssetType(val id:String,val labelAr:String,val folder:String) {
    DRAWING("drawing","رسومات ومخططات","drawings"),
    SHAPE("shape","أشكال وعناصر","shapes"),
    ANIMATION("animation","حركات وتأثيرات","animations");
    companion object {
        fun fromId(id:String)=entries.firstOrNull{it.id==id}?:throw IllegalArgumentException("نوع أصل إبداعي غير معروف.")
    }
}
data class CreativeRemoteAsset(val id:String,val titleAr:String,val type:CreativeAssetType,val categoryAr:String,val descriptionAr:String,val dataPath:String,val blobSha1:String,val sizeBytes:Long)
data class CreativeAnimationPreset(val animation:ElementAnimation,val speed:Float)

class CreativeAssetRepository(context:Context) {
    private val root=File(context.applicationContext.filesDir,"creative-library")
    private val manifestFile=File(root,"manifest.json")

    suspend fun refreshCatalog():List<CreativeRemoteAsset> = withContext(Dispatchers.IO) {
        val bytes=request(MANIFEST_URL,MAX_MANIFEST)
        val result=parseCreativeAssetCatalog(bytes.toString(Charsets.UTF_8))
        writeAtomic(manifestFile,bytes)
        result
    }
    fun loadCachedCatalog():List<CreativeRemoteAsset> =
        if(!manifestFile.isFile||manifestFile.length() !in 2..MAX_MANIFEST.toLong()) emptyList()
        else runCatching{parseCreativeAssetCatalog(manifestFile.readText(Charsets.UTF_8))}.getOrDefault(emptyList())

    fun isDownloaded(asset:CreativeRemoteAsset):Boolean {
        val file=localFile(asset)
        return file.isFile&&file.length()==asset.sizeBytes&&runCatching{gitBlobSha1(file.readBytes())==asset.blobSha1}.getOrDefault(false)
    }

    suspend fun downloadAsset(asset:CreativeRemoteAsset):File = withContext(Dispatchers.IO) {
        validateAsset(asset)
        val target=localFile(asset)
        if(isDownloaded(asset)) return@withContext target
        val bytes=request(RAW_BASE+asset.dataPath,MAX_ASSET)
        require(bytes.size.toLong()==asset.sizeBytes){"حجم الملف لا يطابق الفهرس."}
        require(gitBlobSha1(bytes)==asset.blobSha1){"فشل التحقق من بصمة الملف القادم من المستودع."}
        val payload=JSONObject(bytes.toString(Charsets.UTF_8))
        require(payload.optString("assetId")==asset.id){"معرّف الملف لا يطابق الفهرس."}
        when(asset.type) {
            CreativeAssetType.DRAWING,CreativeAssetType.SHAPE ->
                require(payload.optJSONArray("strokes")?.length()?.let{it in 1..MAX_STROKES}==true){"ملف الرسم لا يحتوي على مسارات."}
            CreativeAssetType.ANIMATION -> {
                val id=payload.optString("animationId")
                require(id.isNotBlank()){"ملف الحركة يفتقد نوع الحركة."}
                ElementAnimation.fromId(id)
            }
        }
        writeAtomic(target,bytes)
        target
    }

    fun readDrawingStrokes(file:File):List<CustomStroke> {
        val array=JSONObject(file.readText(Charsets.UTF_8)).optJSONArray("strokes")?:JSONArray()
        require(array.length() in 1..MAX_STROKES)
        var total=0
        return (0 until array.length()).map{i->
            val item=array.getJSONObject(i)
            val pointsJson=item.optJSONArray("points")?:JSONArray()
            require(pointsJson.length() in 2..MAX_POINTS_PER_STROKE)
            total+=pointsJson.length()
            require(total<=MAX_TOTAL_POINTS)
            val points=(0 until pointsJson.length()).map{j->
                val pair=pointsJson.getJSONArray(j)
                require(pair.length()>=2)
                val x=pair.getDouble(0).toFloat()
                val y=pair.getDouble(1).toFloat()
                require(x.isFinite()&&y.isFinite()&&x in 0f..100f&&y in 0f..100f)
                StrokePoint(x,y)
            }
            CustomStroke(points,item.optLong("colorHex",DEFAULT_COLOR),false)
        }
    }
    fun readAnimationPreset(file:File):CreativeAnimationPreset {
        val json=JSONObject(file.readText(Charsets.UTF_8))
        val animation=ElementAnimation.fromId(json.optString("animationId","draw_hand"))
        val speed=json.optDouble("speed",1.0).toFloat()
        require(speed.isFinite()&&speed in 0.5f..2.5f)
        return CreativeAnimationPreset(animation,speed)
    }

    private fun validateAsset(a:CreativeRemoteAsset) {
        require(a.id.matches(Regex("^[a-z0-9_-]{2,64}$")))
        require(a.blobSha1.matches(Regex("^[a-f0-9]{40}$")))
        require(a.sizeBytes in 2..MAX_ASSET.toLong())
        require(a.dataPath=="assets/creative-library/${a.type.folder}/${a.id}.json")
    }
    private fun localFile(a:CreativeRemoteAsset):File {
        validateAsset(a)
        return File(root,"downloaded/${a.type.id}/${a.id}.json")
    }
    private fun writeAtomic(target:File,bytes:ByteArray) {
        target.parentFile?.mkdirs()
        val temp=File(target.parentFile,target.name+".part")
        try {
            temp.outputStream().use{it.write(bytes);it.flush()}
            require(temp.length()==bytes.size.toLong())
            if(target.exists()&&!target.delete()) error("تعذر استبدال الملف المحلي.")
            require(temp.renameTo(target)){"تعذر تثبيت الأصل في المكتبة المحلية."}
        } catch(e:Exception){temp.delete();throw e}
    }
    private fun request(address:String,limit:Int):ByteArray {
        val connection=(URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod="GET";connectTimeout=12_000;readTimeout=25_000;instanceFollowRedirects=true
            setRequestProperty("User-Agent","AcademiyatStudio-Android")
            setRequestProperty("Accept","application/json")
        }
        try {
            require(connection.responseCode in 200..299){"تعذر الاتصال بمستودع المكتبة (HTTP ${connection.responseCode})."}
            require(connection.contentLengthLong<=limit.toLong()){"حجم الملف المعلن يتجاوز الحد الآمن."}
            val output=ByteArrayOutputStream()
            connection.inputStream.use{input->
                val buffer=ByteArray(8192);var total=0
                while(true){val n=input.read(buffer);if(n<0)break;total+=n;require(total<=limit){"حجم الملف تجاوز الحد الآمن."};output.write(buffer,0,n)}
            }
            return output.toByteArray()
        } finally {connection.disconnect()}
    }
    private fun gitBlobSha1(bytes:ByteArray):String {
        val header="blob ${bytes.size}\\u0000".toByteArray(Charsets.US_ASCII)
        val digest=MessageDigest.getInstance("SHA-1")
        digest.update(header)
        digest.update(bytes)
        return digest.digest().joinToString(""){"%02x".format(it)}
    }

    companion object {
        private const val RAW_BASE="https://raw.githubusercontent.com/ibrahemsy/scrip-2026/content-management-platform/"
        private const val MANIFEST_URL=RAW_BASE+"assets/creative-library/manifest.json"
        private const val MAX_MANIFEST=2*1024*1024
        private const val MAX_ASSET=512*1024
        private const val MAX_STROKES=500
        private const val MAX_POINTS_PER_STROKE=2_000
        private const val MAX_TOTAL_POINTS=14_000
        private const val DEFAULT_COLOR=0xFF14213D
    }
}

internal fun parseCreativeAssetCatalog(text:String):List<CreativeRemoteAsset> {
    require(text.toByteArray(Charsets.UTF_8).size<=2*1024*1024)
    val root=JSONObject(text)
    require(root.optInt("schemaVersion")==1){"إصدار الفهرس غير مدعوم."}
    val array=root.optJSONArray("assets")?:JSONArray()
    require(array.length() in 1..5_000)
    val ids=HashSet<String>()
    return (0 until array.length()).map{i->
        val row=array.getJSONObject(i);val id=row.getString("id")
        require(ids.add(id)){"معرّف مكرر في المكتبة: $id"}
        val type=CreativeAssetType.fromId(row.getString("type"))
        val a=CreativeRemoteAsset(id,row.optString("titleAr",id).take(120),type,row.optString("categoryAr","عام").take(80),row.optString("descriptionAr","").take(500),row.getString("path"),row.getString("blobSha1").lowercase(),row.getLong("sizeBytes"))
        require(id.matches(Regex("^[a-z0-9_-]{2,64}$")))
        require(a.blobSha1.matches(Regex("^[a-f0-9]{40}$")))
        require(a.sizeBytes in 2..(512*1024).toLong())
        require(a.dataPath=="assets/creative-library/${type.folder}/${id}.json")
        a
    }
}
