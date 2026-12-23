package com.example.education

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EducationDomainUniverseRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val repository = EducationDomainUniverseRepository(context)

    @After
    fun tearDown() {
        repository.close()
        context.deleteDatabase(EducationDomainUniverseRepository.DATABASE_NAME)
    }

    private fun record(
        id: String = "DOM-000001",
        titleAr: String = "الهندسة الكهربائية — طلاب الجامعات — التطبيقات المخبرية — متقدم",
        titleEn: String = "Electrical Engineering — university students — laboratory applications — advanced",
        groupId: String = "G08",
    ): JSONObject = JSONObject().apply {
        put("id", id)
        put("domainKind", "composite-learning-track")
        put("isIndependentSpecialty", false)
        put("taxonomySource", "assets/education-domains/domain-taxonomy-200.json")
        put("titleAr", titleAr)
        put("titleEn", titleEn)
        put("anchorId", "D071")
        put("anchorTitleAr", "الهندسة الكهربائية")
        put("anchorTitleEn", "Electrical Engineering")
        put("groupId", groupId)
        put("groupTitleAr", "الهندسة الكهربائية والإلكترونية")
        put("audience", JSONObject().put("id", "university").put("titleAr", "طلاب الجامعات"))
        put("context", JSONObject().put("id", "laboratory").put("titleAr", "التطبيقات المخبرية"))
        put("proficiency", JSONObject().put("id", "advanced").put("titleAr", "متقدم"))
        put("visualizationProfileId", groupId)
        put("visualizationExamplesAr", org.json.JSONArray(listOf(
            "مخططات الدارات الكهربائية والإلكترونية",
            "مخططات الكتل والتحكم",
            "أشكال الموجات والإشارات",
            "توصيلات أجهزة القياس والاستشعار",
            "مسارات القدرة والتحويل الكهربائي",
            "مخططات الأنظمة المضمنة والواجهات",
        )))
        put("learningAxes", org.json.JSONArray(listOf("الدوائر", "التحكم")))
        put("specialtyScopeNoteAr", "رسوم تعليمية فقط؛ راجع المختصين وإجراءات السلامة.")
    }

    @Test
    fun exposesCurrentExpandedCatalogContract() {
        assertEquals(425, EducationDomainUniverseRepository.EXPECTED_BASE_SPECIALTY_COUNT)
        assertEquals(212_500, EducationDomainUniverseRepository.EXPECTED_RECORD_COUNT)
    }

    @Test
    fun importsAndSearchesCatalogWithoutLosingArabicOrEnglishFields() = runBlocking {
        val second = record(
            id = "DOM-000002",
            titleAr = "الهندسة الميكانيكية — طلاب المدارس",
            titleEn = "Mechanical Engineering — school learners",
            groupId = "G09",
        ).put("audience", JSONObject().put("id", "school").put("titleAr", "طلاب المدارس"))
            .put("context", JSONObject().put("id", "fundamentals").put("titleAr", "المفاهيم والأساسيات"))
            .put("proficiency", JSONObject().put("id", "basic").put("titleAr", "أساسي"))
            .put("groupTitleAr", "الهندسة الميكانيكية والصناعية")
            .put("anchorId", "D081")
            .put("anchorTitleAr", "الهندسة الميكانيكية")
            .put("anchorTitleEn", "Mechanical Engineering")
            .put("visualizationExamplesAr", org.json.JSONArray(listOf(
                "رسومات تفكيك وتجميع الآلات",
                "مقاطع الأجزاء والآليات الميكانيكية",
                "دورات الطاقة والحرارة والموائع",
                "مخططات عمليات التصنيع والإنتاج",
                "مسارات الفحص والصيانة واتخاذ القرار",
                "رسومات أنظمة المركبات والطائرات والتكييف",
            )))

        val data = record().toString() + "\n" + second.toString() + "\n"
        val progress = mutableListOf<Int>()
        assertEquals(
            2,
            repository.importCatalog(
                StringReader(data),
                expectedRecords = 2,
                onProgress = { progress += it },
            ),
        )
        assertEquals(listOf(2), progress)
        assertEquals(2, repository.count())

        val arabic = repository.search("الهندسة الكهربائية مخططات الدارات")
        assertEquals(1, arabic.size)
        assertEquals("DOM-000001", arabic.first().id)
        assertEquals(6, arabic.first().visualizationExamplesAr.size)

        val english = repository.search("Electrical Engineering laboratory")
        assertEquals(1, english.size)
        assertEquals("DOM-000001", english.first().id)

        val filtered = repository.search(
            query = "",
            groupId = "G08",
            audienceId = "university",
            contextId = "laboratory",
            proficiencyId = "advanced",
        )
        assertEquals(listOf("DOM-000001"), filtered.map { it.id })

        val wrongGroup = repository.search(query = "", groupId = "G09")
        assertEquals(listOf("DOM-000002"), wrongGroup.map { it.id })

        val firstPage = repository.search(query = "", limit = 1, offset = 0)
        val secondPage = repository.search(query = "", limit = 1, offset = 1)
        assertEquals(1, firstPage.size)
        assertEquals(1, secondPage.size)
        assertTrue(firstPage.first().id != secondPage.first().id)
    }

    @Test
    fun importsCompactCatalogueDirectlyFromGitHubArtifactZip() = runBlocking {
        val second = record(
            id = "DOM-000002",
            titleAr = "الهندسة الميكانيكية — طلاب المدارس",
            titleEn = "Mechanical Engineering — school learners",
            groupId = "G09",
        )
        val jsonl = record().toString() + "\n" + second.toString() + "\n"
        val bytes = ByteArrayOutputStream().use { output ->
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry("artifact/domain-catalog.jsonl"))
                zip.write(jsonl.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            output.toByteArray()
        }

        assertEquals(
            2,
            repository.importCatalog(ByteArrayInputStream(bytes), expectedRecords = 2),
        )
        assertEquals(2, repository.count())
        assertEquals("DOM-000001", repository.search("الهندسة الكهربائية").first().id)
    }

    @Test
    fun invalidReplacementRollsBackAndPreservesPreviousCatalog() = runBlocking {
        assertEquals(1, repository.importCatalog(StringReader(record().toString() + "\n"), expectedRecords = 1))
        val invalid = record(id = "BAD-ID").toString() + "\n"

        var rejected = false
        try {
            repository.importCatalog(StringReader(invalid))
        } catch (_: IllegalArgumentException) {
            rejected = true
        }

        assertTrue(rejected)

        var partialRejected = false
        try {
            repository.importCatalog(
                StringReader(record().toString() + "\n"),
                expectedRecords = 2,
            )
        } catch (_: IllegalArgumentException) {
            partialRejected = true
        }

        assertTrue(partialRejected)
        assertEquals(1, repository.count())
        assertEquals("DOM-000001", repository.search("الهندسة الكهربائية").single().id)
    }
}
