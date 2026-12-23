package com.example.education

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.Reader
import java.util.Locale
import java.util.zip.ZipInputStream

/**
 * Imports and searches the optional 182.5k learning-track catalogue.
 *
 * The JSONL file is streamed line-by-line into SQLite. The application never
 * loads the complete catalogue into memory.
 */
class EducationDomainUniverseRepository(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION,
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE domain_catalog (
                id TEXT PRIMARY KEY NOT NULL,
                title_ar TEXT NOT NULL,
                title_en TEXT NOT NULL,
                anchor_id TEXT NOT NULL,
                anchor_title_ar TEXT NOT NULL,
                anchor_title_en TEXT NOT NULL,
                group_id TEXT NOT NULL,
                group_title_ar TEXT NOT NULL,
                audience_id TEXT NOT NULL,
                audience_title_ar TEXT NOT NULL,
                context_id TEXT NOT NULL,
                context_title_ar TEXT NOT NULL,
                proficiency_id TEXT NOT NULL,
                proficiency_title_ar TEXT NOT NULL,
                profile_id TEXT NOT NULL,
                visual_examples TEXT NOT NULL,
                learning_axes TEXT NOT NULL,
                scope_note TEXT NOT NULL,
                search_text TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_domain_catalog_group ON domain_catalog(group_id)")
        db.execSQL("CREATE INDEX idx_domain_catalog_profile ON domain_catalog(profile_id)")
        db.execSQL("CREATE INDEX idx_domain_catalog_anchor ON domain_catalog(anchor_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Versioned migrations will be added here before changing the stored schema.
    }

    suspend fun importCatalog(
        context: Context,
        source: Uri,
        onProgress: (Int) -> Unit = {},
    ): Int = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(source)
            ?: throw IllegalArgumentException("تعذر فتح ملف الفهرس المحدد.")
        importCatalog(stream, onProgress = onProgress)
    }

    /**
     * Accept either plain UTF-8 JSONL or a GitHub Actions ZIP artifact containing
     * domain-catalog.jsonl. ZIP entries are streamed directly; nothing is extracted.
     */
    fun importCatalog(
        input: InputStream,
        expectedRecords: Int = EXPECTED_RECORD_COUNT,
        onProgress: ((Int) -> Unit)? = null,
    ): Int {
        BufferedInputStream(input).use { buffered ->
            buffered.mark(4)
            val signature = ByteArray(4)
            val signatureLength = buffered.read(signature)
            buffered.reset()
            val isZip = signatureLength == 4 &&
                signature[0] == 0x50.toByte() &&
                signature[1] == 0x4b.toByte() &&
                signature[2] == 0x03.toByte() &&
                signature[3] == 0x04.toByte()

            if (isZip) {
                ZipInputStream(buffered).use { archive ->
                    var entry = archive.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory &&
                            entry.name.substringAfterLast('/') == CATALOG_FILE_NAME
                        ) {
                            return importCatalog(
                                InputStreamReader(archive, Charsets.UTF_8),
                                expectedRecords = expectedRecords,
                                onProgress = onProgress,
                            )
                        }
                        archive.closeEntry()
                        entry = archive.nextEntry
                    }
                }
                throw IllegalArgumentException(
                    "لم يتم العثور على الملف $CATALOG_FILE_NAME داخل حزمة ZIP."
                )
            }

            BufferedReader(InputStreamReader(buffered, Charsets.UTF_8)).use { reader ->
                return importCatalog(
                    reader,
                    expectedRecords = expectedRecords,
                    onProgress = onProgress,
                )
            }
        }
    }

    /** Reader overload is also used by unit tests; the import itself stays streaming. */
    fun importCatalog(
        source: Reader,
        expectedRecords: Int = EXPECTED_RECORD_COUNT,
        onProgress: ((Int) -> Unit)? = null,
    ): Int {
        require(expectedRecords > 0) { "Expected record count must be positive." }
        val reader = if (source is BufferedReader) source else source.buffered()
        val db = writableDatabase
        var imported = 0
        db.beginTransaction()
        try {
            // Deletion is inside the transaction: a failed replacement keeps the previous catalogue.
            db.delete(TABLE, null, null)
            var lineNumber = 0
            while (true) {
                val line = readBoundedLine(reader) ?: break
                lineNumber++
                if (line.isBlank()) continue
                val record = try {
                    JSONObject(line)
                } catch (failure: Exception) {
                    throw IllegalArgumentException("سجل JSON غير صالح في السطر $lineNumber.", failure)
                }
                require(imported < expectedRecords) {
                    "يحتوي الملف على سجلات أكثر من العدد المتوقع $expectedRecords."
                }
                val values = recordToValues(record, lineNumber)
                db.insertOrThrow(TABLE, null, values)
                imported++
                if (imported % PROGRESS_INTERVAL == 0) onProgress?.invoke(imported)
            }
            require(imported == expectedRecords) {
                "عدد السجلات غير مكتمل: المتوقع $expectedRecords، والموجود $imported."
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        onProgress?.invoke(imported)
        return imported
    }

    suspend fun count(): Int = withContext(Dispatchers.IO) {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    suspend fun search(
        query: String,
        limit: Int = 40,
        groupId: String? = null,
        audienceId: String? = null,
        contextId: String? = null,
        proficiencyId: String? = null,
        profileId: String? = null,
        offset: Int = 0,
    ): List<EducationUniverseTrack> = withContext(Dispatchers.IO) {
            require(limit in 1..200) { "Search limit must be between 1 and 200." }
            require(offset >= 0) { "Search offset cannot be negative." }
            val terms = query.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            val conditions = mutableListOf<String>()
            val args = mutableListOf<String>()
            terms.forEach { term ->
                conditions += "search_text LIKE ?"
                args += "%${term.lowercase(Locale.ROOT)}%"
            }
            groupId?.let { conditions += "group_id = ?"; args += it }
            audienceId?.let { conditions += "audience_id = ?"; args += it }
            contextId?.let { conditions += "context_id = ?"; args += it }
            proficiencyId?.let { conditions += "proficiency_id = ?"; args += it }
            profileId?.let { conditions += "profile_id = ?"; args += it }
            val selection = if (conditions.isEmpty()) "" else
                " WHERE " + conditions.joinToString(" AND ")
            args += limit.toString()
            args += offset.toString()
            readableDatabase.rawQuery(
                """
                SELECT id, title_ar, title_en, anchor_id, anchor_title_ar,
                       group_id, group_title_ar, audience_id, audience_title_ar,
                       context_id, context_title_ar, proficiency_id, proficiency_title_ar,
                       profile_id, visual_examples, learning_axes, scope_note
                FROM $TABLE
                $selection
                ORDER BY title_ar COLLATE NOCASE
                LIMIT ? OFFSET ?
                """.trimIndent(),
                args.toTypedArray(),
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            EducationUniverseTrack(
                                id = cursor.getString(0),
                                titleAr = cursor.getString(1),
                                titleEn = cursor.getString(2),
                                anchorId = cursor.getString(3),
                                anchorTitleAr = cursor.getString(4),
                                groupId = cursor.getString(5),
                                groupTitleAr = cursor.getString(6),
                                audienceId = cursor.getString(7),
                                audienceTitleAr = cursor.getString(8),
                                contextId = cursor.getString(9),
                                contextTitleAr = cursor.getString(10),
                                proficiencyId = cursor.getString(11),
                                proficiencyTitleAr = cursor.getString(12),
                                visualizationProfileId = cursor.getString(13),
                                visualizationExamplesAr = jsonStringArray(cursor.getString(14)),
                                learningAxes = jsonStringArray(cursor.getString(15)),
                                specialtyScopeNoteAr = cursor.getString(16),
                            ),
                        )
                    }
                }
            }
        }

    private fun recordToValues(record: JSONObject, lineNumber: Int): ContentValues {
        fun required(key: String): String {
            val value = record.optString(key).trim()
            require(value.isNotBlank()) { "السجل في السطر $lineNumber يفتقد الحقل $key." }
            return value
        }

        val id = required("id")
        require(ID_PATTERN.matches(id)) { "معرّف غير صالح في السطر $lineNumber: $id" }
        val numericId = id.substringAfter("DOM-").toInt()
        require(numericId in 1..EXPECTED_RECORD_COUNT) { "معرّف خارج نطاق الموسوعة في السطر $lineNumber: $id" }
        required("taxonomySource")
        require(record.optString("domainKind") == "composite-learning-track") {
            "السجل $id ليس مسار تعلم مركباً معروف البنية."
        }
        require(!record.optBoolean("isIndependentSpecialty", true)) {
            "السجل $id لا يطابق تصنيف المسارات المركبة."
        }

        val audience = record.optJSONObject("audience")
            ?: throw IllegalArgumentException("السجل $id يفتقد بيانات الجمهور.")
        val context = record.optJSONObject("context")
            ?: throw IllegalArgumentException("السجل $id يفتقد بيانات السياق.")
        val proficiency = record.optJSONObject("proficiency")
            ?: throw IllegalArgumentException("السجل $id يفتقد بيانات المستوى.")
        val examples = record.optJSONArray("visualizationExamplesAr")
            ?: throw IllegalArgumentException("السجل $id يفتقد أمثلة الرسومات.")
        require(examples.length() >= 6) { "السجل $id يجب أن يحتوي ستة أمثلة رسومية على الأقل." }
        val axes = record.optJSONArray("learningAxes")
            ?: throw IllegalArgumentException("السجل $id يفتقد المحاور التعليمية.")

        val titleAr = required("titleAr")
        val titleEn = required("titleEn")
        val anchorId = required("anchorId")
        require(ANCHOR_ID_PATTERN.matches(anchorId) && anchorId.substringAfter("D").toInt() in 1..EXPECTED_BASE_SPECIALTY_COUNT) {
            "معرّف التخصص المرجعي غير صالح في السجل $id."
        }
        val anchorTitleAr = required("anchorTitleAr")
        val anchorTitleEn = required("anchorTitleEn")
        val groupId = required("groupId")
        val groupTitleAr = required("groupTitleAr")
        val audienceId = nestedRequired(audience, "id", id)
        require(audienceId in AUDIENCE_IDS) { "فئة جمهور غير معروفة في السجل $id." }
        val audienceTitleAr = nestedRequired(audience, "titleAr", id)
        val contextId = nestedRequired(context, "id", id)
        require(contextId in CONTEXT_IDS) { "سياق تعلم غير معروف في السجل $id." }
        val contextTitleAr = nestedRequired(context, "titleAr", id)
        val proficiencyId = nestedRequired(proficiency, "id", id)
        require(proficiencyId in PROFICIENCY_IDS) { "مستوى تعلم غير معروف في السجل $id." }
        val proficiencyTitleAr = nestedRequired(proficiency, "titleAr", id)
        val profileId = required("visualizationProfileId")
        require(profileId == groupId && PROFILE_ID_PATTERN.matches(profileId) && profileId.substringAfter("G").toInt() in 1..20) {
            "ملف التوجيه البصري لا يطابق مجموعة السجل $id."
        }
        val scopeNote = required("specialtyScopeNoteAr")
        for (index in 0 until examples.length()) {
            require(examples.optString(index).isNotBlank()) {
                "يحتوي السجل $id على مثال رسومي فارغ."
            }
        }
        val examplesJson = examples.toString()
        require(axes.length() > 0) { "السجل $id لا يحتوي محاور تعلم." }
        for (index in 0 until axes.length()) {
            require(axes.optString(index).isNotBlank()) { "يحتوي السجل $id على محور تعليمي فارغ." }
        }
        val axesJson = axes.toString()
        val searchable = listOf(
            id, titleAr, titleEn, anchorId, anchorTitleAr, anchorTitleEn,
            groupId, groupTitleAr, audienceId, audienceTitleAr,
            contextId, contextTitleAr, proficiencyId, proficiencyTitleAr,
            profileId, examplesJson, axesJson, scopeNote,
        ).joinToString(" ").lowercase(Locale.ROOT)

        return ContentValues().apply {
            put("id", id)
            put("title_ar", titleAr)
            put("title_en", titleEn)
            put("anchor_id", anchorId)
            put("anchor_title_ar", anchorTitleAr)
            put("anchor_title_en", anchorTitleEn)
            put("group_id", groupId)
            put("group_title_ar", groupTitleAr)
            put("audience_id", audienceId)
            put("audience_title_ar", audienceTitleAr)
            put("context_id", contextId)
            put("context_title_ar", contextTitleAr)
            put("proficiency_id", proficiencyId)
            put("proficiency_title_ar", proficiencyTitleAr)
            put("profile_id", profileId)
            put("visual_examples", examplesJson)
            put("learning_axes", axesJson)
            put("scope_note", scopeNote)
            put("search_text", searchable)
        }
    }

    private fun readBoundedLine(reader: BufferedReader): String? {
        val line = StringBuilder()
        while (true) {
            val next = reader.read()
            if (next == -1) {
                return if (line.isEmpty()) null else line.toString()
            }
            if (next == '\n'.code) return line.toString()
            if (next != '\r'.code) {
                line.append(next.toChar())
                require(line.length <= MAX_JSON_LINE_CHARS) {
                    "يتجاوز أحد سجلات الفهرس الحد الأقصى المسموح لحجم السطر."
                }
            }
        }
    }

    private fun nestedRequired(item: JSONObject, key: String, id: String): String {
        val value = item.optString(key).trim()
        require(value.isNotBlank()) { "السجل $id يفتقد الحقل الفرعي $key." }
        return value
    }

    private fun jsonStringArray(value: String): List<String> {
        val array = org.json.JSONArray(value)
        return List(array.length()) { index -> array.getString(index) }
    }

    companion object {
        const val DATABASE_NAME = "education-domain-universe.db"
        const val EXPECTED_BASE_SPECIALTY_COUNT = 365
        const val EXPECTED_RECORD_COUNT = EXPECTED_BASE_SPECIALTY_COUNT * 5 * 10 * 10
        private const val DATABASE_VERSION = 1
        private const val TABLE = "domain_catalog"
        private const val MAX_JSON_LINE_CHARS = 256_000
        private const val PROGRESS_INTERVAL = 1_000
        private const val CATALOG_FILE_NAME = "domain-catalog.jsonl"
        private val ID_PATTERN = Regex("^DOM-[0-9]{6}$")
        private val ANCHOR_ID_PATTERN = Regex("^D[0-9]{3}$")
        private val PROFILE_ID_PATTERN = Regex("^G[0-9]{2}$")
        private val AUDIENCE_IDS = setOf("school", "university", "vocational", "professional", "educator")
        private val CONTEXT_IDS = setOf(
            "fundamentals", "laboratory", "fieldwork", "design", "maintenance",
            "diagnostics", "safety", "quality", "research", "management",
        )
        private val PROFICIENCY_IDS = setOf(
            "intro", "basic", "intermediate", "advanced", "specialist",
            "practitioner", "supervisor", "analyst", "designer", "researcher",
        )
    }
}

data class EducationUniverseTrack(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val anchorId: String,
    val anchorTitleAr: String,
    val groupId: String,
    val groupTitleAr: String,
    val audienceId: String,
    val audienceTitleAr: String,
    val contextId: String,
    val contextTitleAr: String,
    val proficiencyId: String,
    val proficiencyTitleAr: String,
    val visualizationProfileId: String,
    val visualizationExamplesAr: List<String>,
    val learningAxes: List<String>,
    val specialtyScopeNoteAr: String,
)
