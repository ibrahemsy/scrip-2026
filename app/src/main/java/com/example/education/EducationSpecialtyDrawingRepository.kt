package com.example.education

import android.content.Context
import android.net.Uri
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Reads one independent 100-drawing ZIP pack for each canonical specialty (D001...D365). */
class EducationSpecialtyDrawingRepository(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun savedLibraryUri(): Uri? =
        preferences.getString(KEY_MASTER_LIBRARY_URI, null)?.let(Uri::parse)

    suspend fun registerLibrary(uri: Uri, specialtyId: String): Int = withContext(Dispatchers.IO) {
        require(SPECIALTY_ID_PATTERN.matches(specialtyId)) { "معرّف التخصص غير صالح." }
        val input = appContext.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("تعذر فتح مكتبة الرسومات الرئيسية.")
        input.use { readDrawingsFromLibraryZip(it, specialtyId) }

        try {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (failure: SecurityException) {
            throw IllegalArgumentException(
                "تعذر حفظ صلاحية قراءة المكتبة. أعد اختيار specialty-drawing-library.zip من مدير الملفات.",
                failure,
            )
        }

        val previous = savedLibraryUri()
        val saved = preferences.edit().putString(KEY_MASTER_LIBRARY_URI, uri.toString()).commit()
        require(saved) { "تعذر حفظ ربط مكتبة الرسومات الرئيسية." }
        if (previous != null && previous != uri) {
            try {
                appContext.contentResolver.releasePersistableUriPermission(
                    previous,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // The previous grant may already have been revoked.
            }
        }
        DRAWING_COUNT
    }

    suspend fun loadDrawings(specialtyId: String): Map<Int, String> = withContext(Dispatchers.IO) {
        val uri = savedLibraryUri()
            ?: throw IllegalStateException("لم يتم ربط مكتبة الرسومات الرئيسية بعد.")
        val input = appContext.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("تعذر فتح المكتبة المحفوظة. أعد اختيار الأرشيف الرئيسي.")
        input.use { readDrawingsFromLibraryZip(it, specialtyId) }
    }

    fun forgetLibrary() {
        val uri = savedLibraryUri()
        preferences.edit().remove(KEY_MASTER_LIBRARY_URI).apply()
        if (uri != null) {
            try {
                appContext.contentResolver.releasePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // The provider may already have revoked the grant.
            }
        }
    }

    companion object {
        const val DRAWING_COUNT = 100
        const val STAGE_BAND_COUNT = 10

        private const val PREFERENCES_NAME = "education-specialty-drawing-packs"
        private const val KEY_MASTER_LIBRARY_URI = "master_library_uri"
        private const val MAX_MANIFEST_BYTES = 128 * 1024
        private const val MAX_SVG_BYTES = 2 * 1024 * 1024
        private const val MAX_TOTAL_UNCOMPRESSED_BYTES = 64 * 1024 * 1024
        private const val MAX_MASTER_ARCHIVE_BYTES = 256 * 1024 * 1024
        private const val MAX_NESTED_PACK_BYTES = 16 * 1024 * 1024
        private val SPECIALTY_ID_PATTERN = Regex("^D[0-9]{3}$")
        private val MASTER_PACK_ENTRY_PATTERN = Regex("^specialties/(D[0-9]{3})\\.zip$")
        private val DRAWING_ENTRY_PATTERN =
            Regex("^drawings/([0-9]{3})-stage-[0-9]{2}-[a-z0-9-]+\\.svg$")

        /**
         * Reads the one master library ZIP and extracts only specialties/<id>.zip.
         * This lets the user select the master library once for all 365 specialties.
         */
        internal fun readDrawingsFromLibraryZip(input: InputStream, specialtyId: String): Map<Int, String> {
            require(SPECIALTY_ID_PATTERN.matches(specialtyId)) { "معرّف التخصص غير صالح." }
            val archiveBytes = readBoundedEntry(input, MAX_MASTER_ARCHIVE_BYTES)
            val firstEntryName = ZipInputStream(ByteArrayInputStream(archiveBytes)).use { archive ->
                archive.nextEntry?.name
            }
            require(firstEntryName == "library-manifest.json") {
                "اختر ملف المكتبة الرئيسي specialty-drawing-library.zip وليس حزمة تخصص منفردة."
            }

            var libraryManifestVerified = false
            var expectedSpecialtyIds: Set<String>? = null
            val actualSpecialtyIds = linkedSetOf<String>()
            var selectedPack: ByteArray? = null
            ZipInputStream(ByteArrayInputStream(archiveBytes)).use { archive ->
                var entry = archive.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name == "library-manifest.json") {
                        val manifest = JSONObject(
                            readBoundedEntry(archive, MAX_MANIFEST_BYTES).toString(Charsets.UTF_8)
                        )
                        require(manifest.optString("libraryType") == "scrip-specialty-drawing-library") {
                            "ملف ZIP ليس مكتبة الرسومات الرئيسية."
                        }
                        val baseSpecialties = manifest.optInt("baseSpecialties", -1)
                        val generatedPacks = manifest.optInt("generatedPacks", -1)
                        require(baseSpecialties in 1..999 &&
                            generatedPacks == baseSpecialties &&
                            manifest.optInt("drawingsPerSpecialty", -1) == DRAWING_COUNT
                        ) {
                            "إصدار مكتبة الرسومات أو أعداد التخصصات غير متطابقة."
                        }
                        val specialtyIds = manifest.optJSONArray("includedSpecialtyIds") ?: JSONArray()
                        val includedIds = (0 until specialtyIds.length()).map { specialtyIds.optString(it) }
                        require(includedIds.size == baseSpecialties &&
                            includedIds.distinct().size == baseSpecialties &&
                            includedIds.all { SPECIALTY_ID_PATTERN.matches(it) } &&
                            specialtyId in includedIds
                        ) {
                            "فهرس المكتبة الرئيسية لا يتضمن التخصص المطلوب أو أنه غير مكتمل."
                        }
                        expectedSpecialtyIds = includedIds.toSet()
                        libraryManifestVerified = true
                    } else if (!entry.isDirectory && entry.name.startsWith("specialties/")) {
                        val match = MASTER_PACK_ENTRY_PATTERN.matchEntire(entry.name)
                            ?: throw IllegalArgumentException("يوجد مسار حزمة تخصص غير صالح داخل المكتبة الرئيسية.")
                        val entrySpecialtyId = match.groupValues[1]
                        require(actualSpecialtyIds.add(entrySpecialtyId)) {
                            "توجد حزمة مكررة للتخصص $entrySpecialtyId داخل المكتبة."
                        }
                        if (entrySpecialtyId == specialtyId) {
                            selectedPack = readBoundedEntry(archive, MAX_NESTED_PACK_BYTES)
                        }
                    }
                    archive.closeEntry()
                    entry = archive.nextEntry
                }
            }

            require(libraryManifestVerified) { "الأرشيف لا يحتوي library-manifest.json صالحاً." }
            require(actualSpecialtyIds == expectedSpecialtyIds) {
                "قائمة التخصصات في بيان المكتبة لا تطابق حزم ZIP الموجودة فعلياً."
            }
            val nested = selectedPack
                ?: throw IllegalArgumentException("لم يتم العثور على حزمة التخصص $specialtyId داخل المكتبة الرئيسية.")
            return readDrawingsFromZip(ByteArrayInputStream(nested), specialtyId)
        }

        /** Validates and returns exactly the 100 SVGs for one requested specialty. */
        internal fun readDrawingsFromZip(input: InputStream, specialtyId: String): Map<Int, String> {
            require(SPECIALTY_ID_PATTERN.matches(specialtyId)) { "معرّف التخصص غير صالح." }
            val drawings = linkedMapOf<Int, String>()
            var manifestVerified = false
            var totalBytes = 0

            ZipInputStream(input.buffered()).use { archive ->
                var entry = archive.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name == "specialty-manifest.json") {
                        val payload = readBoundedEntry(archive, MAX_MANIFEST_BYTES)
                        val manifest = JSONObject(payload.toString(Charsets.UTF_8))
                        require(manifest.optString("specialtyId") == specialtyId) {
                            "هذه الحزمة تخص تخصصاً آخر."
                        }
                        require(manifest.optInt("drawingsPerSpecialty", -1) == DRAWING_COUNT) {
                            "يجب أن تحتوي حزمة التخصص على 100 رسمة."
                        }
                        require(manifest.optInt("stageBandCount", -1) == STAGE_BAND_COUNT) {
                            "حزمة التخصص لا تتضمن المراحل التعليمية والتدريبية العشر."
                        }
                        val types = manifest.optJSONArray("drawingTypes") ?: JSONArray()
                        require(types.length() == 10) { "قائمة أنواع الرسومات في الحزمة غير مكتملة." }
                        manifestVerified = true
                    } else if (!entry.isDirectory && entry.name.endsWith(".svg", ignoreCase = true)) {
                        val match = DRAWING_ENTRY_PATTERN.matchEntire(entry.name)
                            ?: throw IllegalArgumentException("اسم ملف رسم غير صالح داخل حزمة التخصص.")
                        val number = match.groupValues[1].toIntOrNull()
                            ?: throw IllegalArgumentException("رقم الرسم غير صالح داخل الحزمة.")
                        require(number in 1..DRAWING_COUNT) { "رقم الرسم خارج نطاق الحزمة." }
                        val bytes = readBoundedEntry(archive, MAX_SVG_BYTES)
                        totalBytes += bytes.size
                        require(totalBytes <= MAX_TOTAL_UNCOMPRESSED_BYTES) {
                            "الحزمة تتجاوز الحد المسموح للحجم بعد فك الضغط."
                        }
                        val svg = bytes.toString(Charsets.UTF_8)
                        validateSvg(svg, specialtyId, number)
                        require(drawings.put(number, svg) == null) {
                            "يوجد رقم رسم مكرر داخل الحزمة: $number."
                        }
                    }
                    archive.closeEntry()
                    entry = archive.nextEntry
                }
            }

            require(manifestVerified) { "ملف ZIP لا يحتوي specialty-manifest.json." }
            require(drawings.keys == (1..DRAWING_COUNT).toSet()) {
                "حزمة التخصص $specialtyId غير مكتملة؛ المتوقع 100 رسمة والموجود ${drawings.size}."
            }
            return drawings.toSortedMap()
        }

        private fun validateSvg(svg: String, specialtyId: String, number: Int) {
            require(svg.trimStart().startsWith("<svg", ignoreCase = true)) {
                "ملف الرسم $number ليس SVG صالحاً."
            }
            require(svg.contains(specialtyId) && svg.contains("specialtyId")) {
                "ملف الرسم $number لا يطابق التخصص المطلوب."
            }
            require(
                !svg.contains("<script", ignoreCase = true) &&
                    !svg.contains("javascript:", ignoreCase = true) &&
                    !svg.contains("foreignObject", ignoreCase = true) &&
                    !svg.contains("href=", ignoreCase = true) &&
                    !svg.contains("url(", ignoreCase = true) &&
                    !svg.contains("<!doctype", ignoreCase = true) &&
                    !svg.contains("<!entity", ignoreCase = true) &&
                    !Regex("""\bon[a-z]+\s*=""", RegexOption.IGNORE_CASE).containsMatchIn(svg)
            ) {
                "تم رفض رسم يحتوي على عناصر أو روابط نشطة غير مسموحة."
            }
        }

        private fun readBoundedEntry(input: InputStream, maxBytes: Int): ByteArray {
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                require(output.size() + count <= maxBytes) {
                    "أحد ملفات حزمة التخصص يتجاوز الحد المسموح."
                }
                output.write(buffer, 0, count)
            }
            return output.toByteArray()
        }
    }
}
