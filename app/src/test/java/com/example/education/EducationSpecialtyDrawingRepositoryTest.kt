package com.example.education

import java.io.ByteArrayInputStream
import java.io.File
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EducationSpecialtyDrawingRepositoryTest {
    private val types = listOf(
        "labeled-diagram", "process-flow", "concept-map", "comparison-matrix",
        "timeline", "hierarchy-tree", "cycle-diagram", "radial-map", "worked-example", "data-chart",
    )

    private fun makePack(
        specialtyId: String = "D046",
        drawings: Int = 100,
        svgOverride: Map<Int, String> = emptyMap(),
    ): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            val manifest = JSONObject()
                .put("specialtyId", specialtyId)
                .put("drawingsPerSpecialty", 100)
                .put("stageBandCount", 10)
                .put("drawingTypes", JSONArray(types))
            zip.putNextEntry(ZipEntry("specialty-manifest.json"))
            zip.write(manifest.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            for (number in 1..drawings) {
                val stage = ((number - 1) / 10) + 1
                val type = types[(number - 1) % 10]
                val svg = svgOverride[number]
                    ?: """<svg xmlns="http://www.w3.org/2000/svg"><metadata>{"specialtyId":"$specialtyId"}</metadata><text>$specialtyId $number</text></svg>"""
                zip.putNextEntry(ZipEntry("drawings/%03d-stage-%02d-%s.svg".format(number, stage, type)))
                zip.write(svg.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }

    @Test
    fun readsAllOneHundredDrawingsForSpecialty() {
        val result = EducationSpecialtyDrawingRepository.readDrawingsFromZip(
            ByteArrayInputStream(makePack()),
            "D046",
        )
        assertEquals((1..100).toSet(), result.keys)
        assertTrue(result[1].orEmpty().contains("D046 1"))
        assertTrue(result[100].orEmpty().contains("D046 100"))
    }

    private fun makeMasterLibrary(
        specialtyId: String = "D046",
        manifestIds: List<String> = listOf(specialtyId),
        nestedPackIds: List<String> = listOf(specialtyId),
    ): ByteArray {
        val bytes = ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(bytes).use { zip ->
            val libraryManifest = JSONObject()
                .put("libraryType", "scrip-specialty-drawing-library")
                .put("baseSpecialties", manifestIds.size)
                .put("generatedPacks", manifestIds.size)
                .put("drawingsPerSpecialty", 100)
                .put("stageBandCount", 10)
                .put("includedSpecialtyIds", JSONArray(manifestIds))
            zip.putNextEntry(ZipEntry("library-manifest.json"))
            zip.write(libraryManifest.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            for (nestedId in nestedPackIds) {
                zip.putNextEntry(ZipEntry("specialties/$nestedId.zip"))
                zip.write(makePack(nestedId))
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }

    @Test
    fun readsSelectedSpecialtyFromMasterLibraryArchive() {
        val result = EducationSpecialtyDrawingRepository.readDrawingsFromLibraryZip(
            ByteArrayInputStream(makeMasterLibrary()),
            "D046",
        )
        assertEquals((1..100).toSet(), result.keys)
        assertTrue(result[100].orEmpty().contains("D046 100"))
    }

    @Test
    fun readsSelectedSpecialtyFromInstalledMasterLibraryFile() {
        val archive = File.createTempFile("scrip-specialty-library", ".zip")
        try {
            archive.writeBytes(makeMasterLibrary())
            val result = EducationSpecialtyDrawingRepository.readDrawingsFromLibraryFile(
                archive,
                "D046",
            )
            assertEquals((1..100).toSet(), result.keys)
            assertTrue(result[100].orEmpty().contains("D046 100"))
        } finally {
            archive.delete()
        }
    }

    @Test
    fun rejectsWrongSpecialtyWhenReadingMasterLibrary() {
        var rejected = false
        try {
            EducationSpecialtyDrawingRepository.readDrawingsFromLibraryZip(
                ByteArrayInputStream(makeMasterLibrary("D031")),
                "D046",
            )
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }


    @Test
    fun rejectsMasterLibraryWhenManifestAndNestedPacksDoNotMatch() {
        val malformed = makeMasterLibrary(
            specialtyId = "D046",
            manifestIds = listOf("D046", "D031"),
            nestedPackIds = listOf("D046"),
        )
        var rejected = false
        try {
            EducationSpecialtyDrawingRepository.readDrawingsFromLibraryZip(
                ByteArrayInputStream(malformed),
                "D046",
            )
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test
    fun rejectsInvalidNestedSpecialtyPackPath() {
        val malformed = makeMasterLibrary(
            specialtyId = "D046",
            manifestIds = listOf("D046"),
            nestedPackIds = listOf("not-a-specialty"),
        )
        var rejected = false
        try {
            EducationSpecialtyDrawingRepository.readDrawingsFromLibraryZip(
                ByteArrayInputStream(malformed),
                "D046",
            )
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test
    fun rejectsPackForDifferentSpecialty() {
        var rejected = false
        try {
            EducationSpecialtyDrawingRepository.readDrawingsFromZip(
                ByteArrayInputStream(makePack("D031")),
                "D046",
            )
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test
    fun rejectsIncompleteSpecialtyPack() {
        var rejected = false
        try {
            EducationSpecialtyDrawingRepository.readDrawingsFromZip(
                ByteArrayInputStream(makePack(drawings = 99)),
                "D046",
            )
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test
    fun rejectsSvgWithActiveContent() {
        var rejected = false
        try {
            EducationSpecialtyDrawingRepository.readDrawingsFromZip(
                ByteArrayInputStream(makePack(svgOverride = mapOf(
                    3 to """<svg xmlns="http://www.w3.org/2000/svg"><script>alert(1)</script><metadata>{"specialtyId":"D046"}</metadata></svg>"""
                ))),
                "D046",
            )
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }
}
