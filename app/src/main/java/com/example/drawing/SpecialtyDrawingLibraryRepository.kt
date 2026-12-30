package com.example.drawing

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import android.os.StatFs
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream

data class SpecialtyDrawingRelease(
    val version: String,
    val downloadUrl: String,
    val sha256: String,
    val sizeBytes: Long,
    val specialtyCount: Int,
    val drawingsPerSpecialty: Int,
    val drawingCount: Int,
)

data class SpecialtyDrawingPackInfo(
    val specialtyId: String,
    val titleAr: String,
    val titleEn: String,
    val groupId: String,
    val groupTitleAr: String,
    val drawingCount: Int,
)

data class InstalledSpecialtyDrawing(
    val id: String,
    val filePath: String,
    val fileName: String,
    val stageTitleAr: String,
    val drawingType: String,
    val titleAr: String,
)

data class SpecialtyDrawingPack(
    val specialty: SpecialtyDrawingPackInfo,
    val drawings: List<InstalledSpecialtyDrawing>,
    val reviewNotice: String,
)

data class SpecialtyDrawingLibraryUiState(
    val loadingCatalog: Boolean = false,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val packs: List<SpecialtyDrawingPackInfo> = emptyList(),
    val installedSpecialtyIds: Set<String> = emptySet(),
    val installingSpecialtyId: String? = null,
    val installedDrawings: Int = 0,
    val totalDrawings: Int = 100,
    val selectedPack: SpecialtyDrawingPack? = null,
    val errorMessage: String? = null,
    val archiveInstalled: Boolean = false,
)

internal fun parseSpecialtyDrawingCatalog(json: String): List<SpecialtyDrawingPackInfo> {
    val array = JSONArray(json)
    require(array.length() == 525) { "عدد التخصصات داخل المكتبة لا يطابق البيان." }
    val ids = HashSet<String>()
    return (0 until array.length()).map { index ->
        val item = array.getJSONObject(index)
        val id = item.getString("specialtyId")
        require(id.matches(Regex("^[A-Za-z0-9_-]{2,64}$")) && ids.add(id)) { "معرّف تخصص مكرر أو غير آمن." }
        SpecialtyDrawingPackInfo(
            specialtyId = id,
            titleAr = item.getString("specialtyTitleAr"),
            titleEn = item.getString("specialtyTitleEn"),
            groupId = item.getString("groupId"),
            groupTitleAr = item.getString("groupTitleAr"),
            drawingCount = item.optInt("drawings", 100),
        ).also {
            require(it.titleAr.isNotBlank() && it.groupId.isNotBlank())
            require(it.drawingCount == 100) { "عدد الرسومات في تخصص ${it.titleAr} لا يطابق العدد المتوقع." }
        }
    }
}

class SpecialtyDrawingLibraryRepository(context: Context) {
    private val appContext = context.applicationContext
    private val root = File(appContext.filesDir, "specialty-drawing-library")
    private val archiveFile = File(root, "specialty-drawing-library.zip")
    private val markerFile = File(root, "archive-installed.txt")

    fun release(): SpecialtyDrawingRelease {
        val json = appContext.assets.open(RELEASE_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val obj = JSONObject(json)
        require(obj.optString("libraryType") == RELEASE_TYPE) { "نوع مكتبة الرسومات غير معروف." }
        val release = SpecialtyDrawingRelease(
            version = obj.getString("libraryVersion"),
            downloadUrl = obj.getString("downloadUrl"),
            sha256 = obj.getString("sha256").lowercase(Locale.ROOT),
            sizeBytes = obj.getLong("sizeBytes"),
            specialtyCount = obj.getInt("baseSpecialties"),
            drawingsPerSpecialty = obj.getInt("drawingsPerSpecialty"),
            drawingCount = obj.getInt("generatedDrawings"),
        )
        require(release.downloadUrl.startsWith("https://github.com/ibrahemsy/scrip-2026/releases/download/"))
        require(release.sha256.matches(Regex("^[a-f0-9]{64}$")))
        require(release.sizeBytes in 1..MAX_ARCHIVE_BYTES)
        require(release.specialtyCount == EXPECTED_SPECIALTIES)
        require(release.drawingsPerSpecialty == EXPECTED_DRAWINGS_PER_SPECIALTY)
        require(release.drawingCount == release.specialtyCount * release.drawingsPerSpecialty)
        return release
    }

    fun isArchiveInstalled(): Boolean {
        if (!archiveFile.isFile) return false
        val rel = runCatching { release() }.getOrNull() ?: return false
        return archiveFile.length() == rel.sizeBytes &&
            markerFile.isFile &&
            markerFile.readText(Charsets.UTF_8).trim() == "${rel.version}|${rel.sha256}"
    }

    suspend fun ensureArchive(
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): SpecialtyDrawingRelease = withContext(Dispatchers.IO) {
        val rel = release()
        if (isArchiveInstalled()) return@withContext rel
        if (!root.exists() && !root.mkdirs()) error("تعذر إنشاء مجلد مكتبة الرسومات.")
        val availableBytes = StatFs(appContext.filesDir.absolutePath).availableBytes
        require(availableBytes >= rel.sizeBytes + MIN_INSTALL_HEADROOM_BYTES) {
            "المساحة الحرة غير كافية لتنزيل مكتبة الرسومات (يلزم نحو ${(rel.sizeBytes + MIN_INSTALL_HEADROOM_BYTES) / (1024 * 1024)} MB على الأقل)."
        }
        val partFile = File(root, "specialty-drawing-library.zip.part")
        partFile.delete()
        try {
            downloadAndVerify(rel, partFile, onProgress)
            if (archiveFile.exists() && !archiveFile.delete()) error("تعذر استبدال إصدار المكتبة القديم.")
            require(partFile.renameTo(archiveFile)) { "تعذر تثبيت أرشيف المكتبة بعد تنزيله." }
            markerFile.writeText("${rel.version}|${rel.sha256}", Charsets.UTF_8)
            rel
        } catch (failure: Exception) {
            partFile.delete()
            throw failure
        }
    }

    suspend fun loadCatalog(
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): List<SpecialtyDrawingPackInfo> = withContext(Dispatchers.IO) {
        ensureArchive(onProgress)
        ZipFile(archiveFile).use { zip ->
            val entry = zip.getEntry(CATALOG_ENTRY) ?: error("فهرس التخصصات غير موجود داخل الأرشيف.")
            require(entry.size in 2..MAX_CATALOG_BYTES) { "حجم فهرس التخصصات غير صالح." }
            val json = zip.getInputStream(entry).use { input ->
                input.readBytesBounded(MAX_CATALOG_BYTES).toString(Charsets.UTF_8)
            }
            parseSpecialtyDrawingCatalog(json)
        }
    }

    suspend fun installSpecialtyPack(
        specialty: SpecialtyDrawingPackInfo,
        onProgress: (installedDrawings: Int, totalDrawings: Int) -> Unit = { _, _ -> },
    ): SpecialtyDrawingPack = withContext(Dispatchers.IO) {
        ensureArchive()
        require(specialty.specialtyId.matches(SPECIALTY_ID_REGEX)) { "معرّف التخصص غير صالح." }
        val packsRoot = File(root, "installed")
        if (!packsRoot.exists() && !packsRoot.mkdirs()) error("تعذر إنشاء مجلد التخصصات المثبتة.")
        val installedDir = File(packsRoot, specialty.specialtyId)
        val stagingDir = File(packsRoot, "${specialty.specialtyId}.installing")
        stagingDir.deleteRecursively()
        if (!stagingDir.mkdirs()) error("تعذر تجهيز مساحة تثبيت التخصص.")

        try {
            val nestedEntryName = "specialties/${specialty.specialtyId}.zip"
            ZipFile(archiveFile).use { master ->
                val nestedEntry = master.getEntry(nestedEntryName)
                    ?: error("حزمة التخصص غير موجودة في مكتبة الرسومات.")
                require(nestedEntry.size in 1..MAX_NESTED_PACK_BYTES) { "حجم حزمة التخصص يتجاوز الحد المسموح." }
                val input = master.getInputStream(nestedEntry)
                ZipInputStream(input.buffered()).use { nested ->
                    var manifest: JSONObject? = null
                    var drawingCount = 0
                    var totalBytes = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val entry = nested.nextEntry ?: break
                        if (entry.isDirectory) {
                            nested.closeEntry()
                            continue
                        }
                        val name = entry.name
                        when {
                            name == PACK_MANIFEST_ENTRY -> {
                                require(manifest == null) { "بيان التخصص مكرر." }
                                manifest = JSONObject(nested.readBytesBounded(MAX_PACK_MANIFEST_BYTES).toString(Charsets.UTF_8))
                            }
                            name.matches(DRAWING_PATH_REGEX) -> {
                                require(drawingCount < EXPECTED_DRAWINGS_PER_SPECIALTY) { "حزمة التخصص تحتوي رسومات أكثر من الحد المتوقع." }
                                val destination = File(stagingDir, name.removePrefix("drawings/"))
                                val written = nested.copyBoundedTo(destination, MAX_SVG_BYTES)
                                totalBytes += written
                                require(totalBytes <= MAX_SPECIALTY_BYTES) { "حجم رسومات التخصص تجاوز الحد المسموح." }
                                validateSvg(destination)
                                drawingCount++
                                onProgress(drawingCount, EXPECTED_DRAWINGS_PER_SPECIALTY)
                            }
                            else -> error("تحتوي حزمة التخصص على مسار ملف غير مسموح: $name")
                        }
                        nested.closeEntry()
                    }
                    val packManifest = manifest ?: error("بيان حزمة التخصص غير موجود.")
                    require(packManifest.optString("specialtyId") == specialty.specialtyId)
                    require(packManifest.optString("schemaVersion") == "1.0.0")
                    require(packManifest.optInt("drawingsPerSpecialty") == EXPECTED_DRAWINGS_PER_SPECIALTY)
                    require(drawingCount == EXPECTED_DRAWINGS_PER_SPECIALTY) {
                        "لم يتم استخراج الرسومات المئة كاملة من التخصص."
                    }
                    val installedMarker = JSONObject().apply {
                        put("specialtyId", specialty.specialtyId)
                        put("specialtyTitleAr", specialty.titleAr)
                        put("drawingCount", drawingCount)
                        put("reviewNotice", packManifest.optString("reviewNotice", DEFAULT_REVIEW_NOTICE))
                        put("libraryVersion", release().version)
                    }
                    File(stagingDir, INSTALLED_MARKER).writeText(installedMarker.toString(2), Charsets.UTF_8)
                }
            }

            val oldDir = File(packsRoot, "${specialty.specialtyId}.previous")
            oldDir.deleteRecursively()
            if (installedDir.exists()) {
                require(installedDir.renameTo(oldDir)) { "تعذر حفظ النسخة المثبتة السابقة." }
            }
            if (!stagingDir.renameTo(installedDir)) {
                oldDir.renameTo(installedDir)
                error("تعذر تثبيت حزمة التخصص.")
            }
            oldDir.deleteRecursively()
            readInstalledPack(specialty, installedDir)
        } catch (failure: Exception) {
            stagingDir.deleteRecursively()
            throw failure
        }
    }

    fun installedSpecialtyIds(): Set<String> {
        val directory = File(root, "installed")
        return directory.listFiles()?.asSequence()
            ?.filter { it.isDirectory && it.name.matches(SPECIALTY_ID_REGEX) }
            ?.filter { child ->
                runCatching {
                    val marker = JSONObject(File(child, INSTALLED_MARKER).readText(Charsets.UTF_8))
                    val drawingFiles = child.listFiles { file ->
                        file.isFile && file.name.matches(DRAWING_FILE_REGEX)
                    }?.size ?: 0
                    marker.optString("specialtyId") == child.name &&
                        marker.optInt("drawingCount") == EXPECTED_DRAWINGS_PER_SPECIALTY &&
                        drawingFiles == EXPECTED_DRAWINGS_PER_SPECIALTY
                }.getOrDefault(false)
            }
            ?.map { it.name }
            ?.toSet()
            .orEmpty()
    }

    fun loadInstalledPack(specialty: SpecialtyDrawingPackInfo): SpecialtyDrawingPack? {
        val dir = File(File(root, "installed"), specialty.specialtyId)
        if (!dir.isDirectory) return null
        return runCatching { readInstalledPack(specialty, dir) }.getOrNull()
    }

    fun installedDrawingFile(specialtyId: String, fileName: String): File {
        require(specialtyId.matches(SPECIALTY_ID_REGEX))
        require(fileName.matches(DRAWING_FILE_REGEX))
        val dir = File(File(root, "installed"), specialtyId).canonicalFile
        val file = File(dir, fileName).canonicalFile
        require(file.parentFile == dir && file.isFile) { "ملف الرسم التخصصي غير موجود." }
        validateSvg(file)
        return file
    }

    private fun readInstalledPack(specialty: SpecialtyDrawingPackInfo, directory: File): SpecialtyDrawingPack {
        val marker = JSONObject(File(directory, INSTALLED_MARKER).readText(Charsets.UTF_8))
        require(marker.optString("specialtyId") == specialty.specialtyId)
        require(marker.optInt("drawingCount") == EXPECTED_DRAWINGS_PER_SPECIALTY)
        val drawings = directory.listFiles { file ->
            file.isFile && file.name.endsWith(".svg", ignoreCase = true) && file.name.matches(DRAWING_FILE_REGEX)
        }?.sortedBy { it.name }.orEmpty()
        require(drawings.size == EXPECTED_DRAWINGS_PER_SPECIALTY)
        return SpecialtyDrawingPack(
            specialty = specialty,
            drawings = drawings.mapIndexed { index, file ->
                val type = file.name.substringAfter("-stage-")
                    .substringAfter("-", missingDelimiterValue = "")
                    .removeSuffix(".svg")
                val stageNumber = file.name.substringAfter("-stage-").substringBefore('-').toIntOrNull() ?: 0
                val typeLabel = DRAWING_TYPE_LABELS[type] ?: "رسم توضيحي"
                InstalledSpecialtyDrawing(
                    id = "${specialty.specialtyId}-${file.name.removeSuffix(".svg")}",
                    filePath = file.absolutePath,
                    fileName = file.name,
                    stageTitleAr = "المرحلة $stageNumber",
                    drawingType = type,
                    titleAr = "رسم ${index + 1} • $typeLabel",
                )
            },
            reviewNotice = marker.optString("reviewNotice", DEFAULT_REVIEW_NOTICE),
        )
    }

    private suspend fun downloadAndVerify(
        rel: SpecialtyDrawingRelease,
        destination: File,
        onProgress: (Long, Long) -> Unit,
    ) {
        val connection = (URL(rel.downloadUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/zip")
        }
        val digest = MessageDigest.getInstance("SHA-256")
        var total = 0L
        try {
            val code = connection.responseCode
            require(code in 200..299) { "تعذر تنزيل مكتبة الرسومات (HTTP $code)." }
            val declared = connection.contentLengthLong
            require(declared <= 0L || declared == rel.sizeBytes) { "حجم الأرشيف الذي أرسله المستودع لا يطابق بيان الإصدار." }
            connection.inputStream.use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= rel.sizeBytes) { "حجم المكتبة تجاوز الحد المسجل." }
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                        onProgress(total, rel.sizeBytes)
                    }
                    output.fd.sync()
                }
            }
        } finally {
            connection.disconnect()
        }
        require(total == rel.sizeBytes) { "لم يكتمل تنزيل مكتبة الرسومات." }
        val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
        require(actualHash == rel.sha256) { "فشل التحقق من بصمة SHA-256 لمكتبة الرسومات." }
        ZipFile(destination).use { archive ->
            require(archive.getEntry(CATALOG_ENTRY) != null && archive.getEntry(LIBRARY_MANIFEST_ENTRY) != null) {
                "أرشيف المكتبة لا يحتوي على فهرس التخصصات وبيان الإصدار."
            }
            val libraryManifestEntry = archive.getEntry(LIBRARY_MANIFEST_ENTRY)
            require(libraryManifestEntry.size in 2..MAX_CATALOG_BYTES.toLong()) {
                "بيان إصدار الأرشيف غير صالح."
            }
            val libraryManifest = archive.getInputStream(libraryManifestEntry).use {
                JSONObject(it.readBytesBounded(MAX_CATALOG_BYTES).toString(Charsets.UTF_8))
            }
            require(libraryManifest.optString("libraryType") == "scrip-specialty-drawing-library")
            require(libraryManifest.optString("schemaVersion") == "1.0.0")
            require(libraryManifest.optInt("baseSpecialties") == EXPECTED_SPECIALTIES)
            require(libraryManifest.optInt("generatedPacks") == EXPECTED_SPECIALTIES)
            require(libraryManifest.optInt("drawingsPerSpecialty") == EXPECTED_DRAWINGS_PER_SPECIALTY)
            require(libraryManifest.optInt("generatedDrawings") == EXPECTED_SPECIALTIES * EXPECTED_DRAWINGS_PER_SPECIALTY)
            val catalogEntry = archive.getEntry(CATALOG_ENTRY)
            require(catalogEntry.size in 2..MAX_CATALOG_BYTES.toLong())
            val catalog = archive.getInputStream(catalogEntry).use {
                it.readBytesBounded(MAX_CATALOG_BYTES).toString(Charsets.UTF_8)
            }
            val packs = parseSpecialtyDrawingCatalog(catalog)
            require(packs.all { pack ->
                val nested = archive.getEntry("specialties/${pack.specialtyId}.zip")
                nested != null && nested.size in 1..MAX_NESTED_PACK_BYTES
            }) { "هناك حزمة تخصص مفقودة أو غير صالحة داخل الأرشيف." }
        }
    }

    private fun validateSvg(file: File) {
        require(file.isFile && file.length() in 80..MAX_SVG_BYTES.toLong())
        val text = file.readText(Charsets.UTF_8)
        require(text.startsWith("<svg") || text.startsWith("<?xml")) { "ملف الرسم ليس SVG صالحاً." }
        require("<svg" in text && "</svg>" in text) { "ملف الرسم التخصصي غير مكتمل." }
        val forbidden = listOf("<script", "javascript:", "onload=", "onerror=", "<foreignObject", "href=", "xlink:href", "url(")
        require(forbidden.none { text.contains(it, ignoreCase = true) }) {
            "ملف SVG يحتوي على محتوى نشط أو مرجع خارجي غير مسموح."
        }
    }

    private suspend fun ZipInputStream.copyBoundedTo(target: File, maxBytes: Int): Long {
        target.parentFile?.let { if (!it.exists() && !it.mkdirs()) error("تعذر إنشاء مجلد ملف الرسم.") }
        var total = 0L
        FileOutputStream(target).use { output ->
            val buffer = ByteArray(8192)
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = read(buffer)
                if (count < 0) break
                total += count
                require(total <= maxBytes) { "حجم ملف SVG تجاوز الحد المسموح." }
                output.write(buffer, 0, count)
            }
            output.fd.sync()
        }
        require(total > 0L)
        return total
    }

    private fun java.io.InputStream.readBytesBounded(maxBytes: Int): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            require(output.size() + count <= maxBytes) { "البيانات التي تم تنزيلها تجاوزت الحد المسموح." }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    companion object {
        private const val RELEASE_ASSET = "specialty-drawing-library-release.json"
        private const val RELEASE_TYPE = "scrip-specialty-drawing-library-release"
        private const val EXPECTED_SPECIALTIES = 525
        private const val EXPECTED_DRAWINGS_PER_SPECIALTY = 100
        private const val MAX_ARCHIVE_BYTES = 75L * 1024L * 1024L
        private const val MIN_INSTALL_HEADROOM_BYTES = 24L * 1024L * 1024L
        private const val MAX_NESTED_PACK_BYTES = 2L * 1024L * 1024L
        private const val MAX_CATALOG_BYTES = 2 * 1024 * 1024
        private const val MAX_PACK_MANIFEST_BYTES = 64 * 1024
        private const val MAX_SVG_BYTES = 512 * 1024
        private const val MAX_SPECIALTY_BYTES = 12L * 1024L * 1024L
        private const val DOWNLOAD_BUFFER_BYTES = 64 * 1024
        private const val CONNECT_TIMEOUT_MS = 20_000
        private const val READ_TIMEOUT_MS = 45_000
        private const val USER_AGENT = "AcademiyatVideoStudio-Android"
        private const val CATALOG_ENTRY = "specialty-catalog.json"
        private const val LIBRARY_MANIFEST_ENTRY = "library-manifest.json"
        private const val PACK_MANIFEST_ENTRY = "specialty-manifest.json"
        private const val INSTALLED_MARKER = "installed.json"
        private val SPECIALTY_ID_REGEX = Regex("^[A-Za-z0-9_-]{2,64}$")
        private val DRAWING_PATH_REGEX = Regex("""^drawings/[A-Za-z0-9_-]+\.svg$""")
        private val DRAWING_FILE_REGEX = Regex("""^[A-Za-z0-9_-]+\.svg$""")
        private val DRAWING_TYPE_LABELS = mapOf(
            "specialty-diagram" to "مخطط تخصصي",
            "process-flow" to "تسلسل عملية",
            "concept-map" to "خريطة مفاهيم",
            "comparison-matrix" to "مصفوفة مقارنة",
            "timeline" to "خط زمني",
            "hierarchy-tree" to "شجرة هرمية",
            "cycle" to "دورة مترابطة",
            "radial-map" to "خريطة شعاعية",
            "case-study" to "مثال تطبيقي",
            "data-template" to "قالب بيانات",
        )
        private const val DEFAULT_REVIEW_NOTICE =
            "رسومات تعليمية أولية مولدة آلياً؛ يلزم تدقيق المختص ومطابقة المنهج قبل الاعتماد."
    }
}
