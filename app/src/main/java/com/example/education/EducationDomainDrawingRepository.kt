package com.example.education

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream

/**
 * Provides on-demand access to SVG drawings inside one 1,000-track media shard.
 *
 * The selected document URI is persisted per shard. Drawings are streamed from
 * the ZIP entry and are never extracted into the app's files directory.
 */
class EducationDomainDrawingRepository(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun shardNumber(domainId: String): Int = shardFor(domainId)

    fun shardFileName(domainId: String): String = "domains-%04d.zip".format(shardNumber(domainId))

    fun shardRange(domainId: String): String {
        val shard = shardNumber(domainId)
        val first = ((shard - 1) * DOMAINS_PER_SHARD) + 1
        val last = minOf(shard * DOMAINS_PER_SHARD, TOTAL_DOMAINS)
        return "DOM-%06d إلى DOM-%06d".format(first, last)
    }

    fun savedShardUri(domainId: String): Uri? {
        val shard = shardNumber(domainId)
        return preferences.getString(preferenceKey(shard), null)?.let(Uri::parse)
    }

    suspend fun registerShard(uri: Uri, domainId: String): Int =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val expectedShard = shardNumber(domainId)
            val input = appContext.contentResolver.openInputStream(uri)
                ?: throw IllegalArgumentException("تعذر فتح حزمة الرسومات المحددة.")
            val actualShard = input.use { readShardNumber(it) }
            require(actualShard == expectedShard) {
                "هذه الحزمة رقم $actualShard، بينما المسار يتطلب الحزمة رقم $expectedShard (${shardFileName(domainId)})."
            }

            try {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (failure: SecurityException) {
                throw IllegalArgumentException("تعذر حفظ صلاحية قراءة الحزمة. أعد اختيارها من مدير الملفات.", failure)
            }

            val previousUri = savedShardUri(domainId)
            preferences.edit().putString(preferenceKey(expectedShard), uri.toString()).apply()
            if (previousUri != null && previousUri != uri) {
                try {
                    appContext.contentResolver.releasePersistableUriPermission(
                        previousUri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                } catch (_: SecurityException) {
                    // The previous grant may already have been revoked.
                }
            }
            expectedShard
        }

    suspend fun loadDrawings(domainId: String): Map<Int, String> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val expectedShard = shardNumber(domainId)
            val uri = savedShardUri(domainId)
                ?: throw IllegalStateException("لم تُحدد حزمة الرسومات ${shardFileName(domainId)} بعد.")
            val cachedFile = ensureCachedShard(uri, expectedShard)
            readDrawingsFromFile(cachedFile, domainId, expectedShard)
        }

    fun forgetShard(domainId: String) {
        val shard = shardNumber(domainId)
        val uri = savedShardUri(domainId)
        val cachedShard = preferences.getInt(KEY_CACHED_SHARD, -1)
        val cachedUri = preferences.getString(KEY_CACHED_URI, null)
        val editor = preferences.edit().remove(preferenceKey(shard))
        if (cachedShard == shard && cachedUri == uri?.toString()) {
            File(appContext.cacheDir, CACHE_FILE_NAME).delete()
            editor.remove(KEY_CACHED_URI).remove(KEY_CACHED_SHARD)
        }
        editor.apply()
        if (uri != null) {
            try {
                appContext.contentResolver.releasePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // The provider may already have revoked the persisted grant.
            }
        }
    }

    private fun preferenceKey(shard: Int) = "shard_%04d_uri".format(shard)

    /** Cache only the currently selected shard so ZipFile can seek directly to SVG entries. */
    private fun ensureCachedShard(uri: Uri, expectedShard: Int): File {
        val target = File(appContext.cacheDir, CACHE_FILE_NAME)
        val cachedUri = preferences.getString(KEY_CACHED_URI, null)
        val cachedShard = preferences.getInt(KEY_CACHED_SHARD, -1)
        if (target.isFile && target.length() > 0L && cachedUri == uri.toString() && cachedShard == expectedShard) {
            return target
        }

        val temporary = File(appContext.cacheDir, CACHE_FILE_NAME + ".tmp")
        temporary.delete()
        try {
            val input = appContext.contentResolver.openInputStream(uri)
                ?: throw IllegalArgumentException("تعذر فتح حزمة الرسومات المحفوظة. أعد اختيار الحزمة.")
            input.use { source ->
                FileOutputStream(temporary).use { destination ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var totalBytes = 0L
                    while (true) {
                        val count = source.read(buffer)
                        if (count < 0) break
                        totalBytes += count
                        require(totalBytes <= MAX_SHARD_ZIP_BYTES) {
                            "حجم حزمة الرسومات يتجاوز الحد المسموح به للتخزين المؤقت."
                        }
                        destination.write(buffer, 0, count)
                    }
                    destination.fd.sync()
                }
            }
            val actualShard = FileInputStream(temporary).use { readShardNumber(it) }
            require(actualShard == expectedShard) { "رقم حزمة الرسومات لا يطابق المسار المطلوب." }
            require(target.delete() || !target.exists()) { "تعذر استبدال نسخة حزمة الرسومات المؤقتة." }
            require(temporary.renameTo(target)) { "تعذر حفظ حزمة الرسومات في التخزين المؤقت." }
            val saved = preferences.edit()
                .putString(KEY_CACHED_URI, uri.toString())
                .putInt(KEY_CACHED_SHARD, expectedShard)
                .commit()
            require(saved) { "تعذر حفظ حالة حزمة الرسومات المؤقتة." }
            return target
        } catch (failure: Exception) {
            temporary.delete()
            throw failure
        }
    }

    companion object {
        const val TOTAL_DOMAINS = 182_500
        const val DOMAINS_PER_SHARD = 1_000
        const val TOTAL_SHARDS = (TOTAL_DOMAINS + DOMAINS_PER_SHARD - 1) / DOMAINS_PER_SHARD
        const val DRAWING_COUNT = 10
        private const val LEGACY_DRAWING_COUNT = 3

        private const val PREFERENCES_NAME = "education-domain-drawing-shards"
        private const val CACHE_FILE_NAME = "education-domain-media-shard.zip"
        private const val KEY_CACHED_URI = "cached_uri"
        private const val KEY_CACHED_SHARD = "cached_shard"
        private const val MAX_MANIFEST_BYTES = 128 * 1024
        private const val MAX_SVG_BYTES = 2 * 1024 * 1024
        private const val MAX_SHARD_ZIP_BYTES = 128L * 1024 * 1024
        private val DOMAIN_ID_PATTERN = Regex("^DOM-[0-9]{6}$")

        private fun drawingCountForManifest(manifest: JSONObject): Int {
            val domainCount = manifest.optInt("domains", -1)
            val drawingCount = manifest.optInt("drawings", -1)
            require(domainCount in 1..DOMAINS_PER_SHARD && drawingCount > 0 && drawingCount % domainCount == 0) {
                "بيانات عدد المسارات والرسومات غير متطابقة داخل manifest."
            }
            val perDomain = drawingCount / domainCount
            require(perDomain == LEGACY_DRAWING_COUNT || perDomain == DRAWING_COUNT) {
                "إصدار حزمة الرسومات غير مدعوم؛ يجب أن تحتوي كل مسار على 3 أو 10 رسومات."
            }
            return perDomain
        }

        /** Reads and verifies the shard manifest from a ZIP stream. Closes the stream. */
        internal fun readShardNumber(input: InputStream): Int {
            ZipInputStream(BufferedInputStream(input)).use { archive ->
                var entry = archive.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name == "shard-manifest.json") {
                        val payload = readBoundedEntry(archive, MAX_MANIFEST_BYTES)
                        val manifest = JSONObject(payload.toString(Charsets.UTF_8))
                        val shard = manifest.optInt("shard", -1)
                        require(shard in 1..TOTAL_SHARDS) {
                            "رقم الحزمة غير صالح داخل ملف manifest."
                        }
                        drawingCountForManifest(manifest)
                        return shard
                    }
                    archive.closeEntry()
                    entry = archive.nextEntry
                }
            }
            throw IllegalArgumentException("ملف ZIP لا يحتوي shard-manifest.json؛ اختر إحدى حزم domains-####.zip.")
        }

        /** Reads exactly the requested SVG files using the ZIP central directory. */
        internal fun readDrawingsFromFile(
            file: File,
            domainId: String,
            expectedShard: Int,
        ): Map<Int, String> {
            require(file.isFile && file.length() in 1L..MAX_SHARD_ZIP_BYTES) {
                "ملف حزمة الرسومات المؤقت غير صالح أو يتجاوز الحجم المسموح."
            }
            require(expectedShard == shardFor(domainId)) { "رقم الحزمة لا يطابق معرّف المسار." }

            ZipFile(file).use { archive ->
                val manifestEntry = archive.getEntry("shard-manifest.json")
                    ?: throw IllegalArgumentException("حزمة الرسومات تفتقد shard-manifest.json.")
                val manifest = archive.getInputStream(manifestEntry).use {
                    JSONObject(readBoundedEntry(it, MAX_MANIFEST_BYTES).toString(Charsets.UTF_8))
                }
                require(manifest.optInt("shard", -1) == expectedShard) {
                    "حزمة الرسومات لا تطابق المسار المطلوب."
                }
                val expectedDrawingCount = drawingCountForManifest(manifest)
                val drawings = linkedMapOf<Int, String>()
                val entries = archive.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (entry.isDirectory ||
                        !entry.name.startsWith("domains/$domainId/drawings/") ||
                        !entry.name.endsWith(".svg", ignoreCase = true)
                    ) continue

                    val fileName = entry.name.substringAfterLast("/")
                    val variant = fileName.removeSuffix(".svg").substringAfterLast("-").toIntOrNull()
                    if (variant == null || variant !in 1..expectedDrawingCount) continue
                    require(entry.size in 1..MAX_SVG_BYTES.toLong()) {
                        "حجم ملف الرسم $variant يتجاوز الحد المسموح."
                    }
                    val svg = archive.getInputStream(entry).use {
                        readBoundedEntry(it, MAX_SVG_BYTES).toString(Charsets.UTF_8)
                    }
                    validateSvg(svg, domainId, variant)
                    drawings[variant] = svg
                }
                require(drawings.keys == (1..expectedDrawingCount).toSet()) {
                    "لم تكتمل رسومات المسار $domainId داخل الحزمة المحددة."
                }
                return drawings.toSortedMap()
            }
        }

        /** Extracts only the requested domain's SVG entries; nothing is extracted to disk. */
        internal fun readDrawingsFromZip(
            input: InputStream,
            domainId: String,
            expectedShard: Int,
        ): Map<Int, String> {
            require(DOMAIN_ID_PATTERN.matches(domainId)) { "معرّف المسار غير صالح." }
            require(expectedShard == shardFor(domainId)) { "رقم الحزمة لا يطابق معرّف المسار." }

            val drawings = linkedMapOf<Int, String>()
            var expectedDrawingCount = 0
            ZipInputStream(BufferedInputStream(input)).use { archive ->
                var manifestVerified = false
                var entry = archive.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name == "shard-manifest.json") {
                        val manifest = JSONObject(readBoundedEntry(archive, MAX_MANIFEST_BYTES).toString(Charsets.UTF_8))
                        require(manifest.optInt("shard", -1) == expectedShard) {
                            "حزمة الرسومات لا تطابق المسار المطلوب."
                        }
                        expectedDrawingCount = drawingCountForManifest(manifest)
                        manifestVerified = true
                    } else if (!entry.isDirectory && entry.name.startsWith("domains/$domainId/drawings/") &&
                        entry.name.endsWith(".svg", ignoreCase = true)
                    ) {
                        val fileName = entry.name.substringAfterLast('/')
                        val variant = fileName.removeSuffix(".svg").substringAfterLast('-').toIntOrNull()
                        if (variant != null && variant in 1..DRAWING_COUNT) {
                            val bytes = readBoundedEntry(archive, MAX_SVG_BYTES)
                            val svg = bytes.toString(Charsets.UTF_8)
                            validateSvg(svg, domainId, variant)
                            drawings[variant] = svg
                        }
                    }
                    archive.closeEntry()
                    if (expectedDrawingCount > 0 && drawings.size == expectedDrawingCount && manifestVerified) break
                    entry = archive.nextEntry
                }
            }
            require(expectedDrawingCount > 0 && drawings.keys == (1..expectedDrawingCount).toSet()) {
                "لم تكتمل رسومات المسار $domainId داخل الحزمة المحددة."
            }
            return drawings.toSortedMap()
        }

        private fun shardFor(domainId: String): Int {
            require(DOMAIN_ID_PATTERN.matches(domainId)) { "معرّف المسار غير صالح." }
            val number = domainId.substringAfter("DOM-").toInt()
            require(number in 1..TOTAL_DOMAINS) { "معرّف المسار خارج نطاق الموسوعة." }
            return ((number - 1) / DOMAINS_PER_SHARD) + 1
        }

        private fun validateSvg(svg: String, domainId: String, variant: Int) {
            require(svg.trimStart().startsWith("<svg", ignoreCase = true)) {
                "ملف الرسم $variant للمسار $domainId ليس SVG صالحاً."
            }
            require(!svg.contains("<script", ignoreCase = true) &&
                !svg.contains("javascript:", ignoreCase = true) &&
                !svg.contains("foreignObject", ignoreCase = true) &&
                !svg.contains("href=", ignoreCase = true) &&
                !svg.contains("url(", ignoreCase = true) &&
                !svg.contains("<!doctype", ignoreCase = true) &&
                !svg.contains("<!entity", ignoreCase = true) &&
                !Regex("""\bon[a-z]+\s*=""", RegexOption.IGNORE_CASE).containsMatchIn(svg)
            ) {
                "تم رفض رسم يحتوي عناصر أو روابط نشطة غير مسموحة."
            }
            require(svg.contains(domainId)) { "ملف الرسم لا يطابق معرّف المسار المطلوب." }
        }

        private fun readBoundedEntry(input: InputStream, maxBytes: Int): ByteArray {
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                require(output.size() + count <= maxBytes) {
                    "حجم أحد ملفات ZIP يتجاوز الحد المسموح."
                }
                output.write(buffer, 0, count)
            }
            return output.toByteArray()
        }
    }
}
