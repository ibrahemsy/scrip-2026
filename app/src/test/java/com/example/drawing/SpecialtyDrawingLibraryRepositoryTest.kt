package com.example.drawing

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpecialtyDrawingLibraryRepositoryTest {

    @Test
    fun releaseDescriptorMatchesThePublishedSpecialtyLibrary() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val release = SpecialtyDrawingLibraryRepository(context).release()

        assertEquals(525, release.specialtyCount)
        assertEquals(100, release.drawingsPerSpecialty)
        assertEquals(52_500, release.drawingCount)
        assertEquals(63_745_958L, release.sizeBytes)
        assertTrue(release.sha256.matches(Regex("^[a-f0-9]{64}$")))
        assertTrue(release.downloadUrl.startsWith("https://github.com/ibrahemsy/scrip-2026/releases/download/"))
    }

    @Test
    fun catalogParserAccepts525UniqueSpecialtiesWith100DrawingsEach() {
        val catalog = JSONArray()
        repeat(525) { index ->
            catalog.put(
                JSONObject().apply {
                    put("specialtyId", "subject_${index + 1}")
                    put("specialtyTitleAr", "التخصص ${index + 1}")
                    put("specialtyTitleEn", "Subject ${index + 1}")
                    put("groupId", "group_${index % 20}")
                    put("groupTitleAr", "المجموعة")
                    put("drawings", 100)
                }
            )
        }

        val parsed = parseSpecialtyDrawingCatalog(catalog.toString())

        assertEquals(525, parsed.size)
        assertEquals(525, parsed.map { it.specialtyId }.distinct().size)
        assertTrue(parsed.all { it.drawingCount == 100 })
    }

    @Test
    fun catalogParserRejectsDuplicateSpecialtyIds() {
        val catalog = JSONArray()
        repeat(525) { index ->
            val id = if (index == 524) "subject_1" else "subject_${index + 1}"
            catalog.put(
                JSONObject().apply {
                    put("specialtyId", id)
                    put("specialtyTitleAr", "التخصص ${index + 1}")
                    put("specialtyTitleEn", "Subject ${index + 1}")
                    put("groupId", "group")
                    put("groupTitleAr", "المجموعة")
                    put("drawings", 100)
                }
            )
        }

        try {
            parseSpecialtyDrawingCatalog(catalog.toString())
            fail("Expected duplicate specialty id to be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected: duplicate IDs must not be accepted into the install catalog.
        }
    }

    @Test
    fun catalogParserRejectsMissingDrawingCount() {
        val catalog = JSONArray()
        repeat(525) { index ->
            catalog.put(
                JSONObject().apply {
                    put("specialtyId", "subject_${index + 1}")
                    put("specialtyTitleAr", "التخصص ${index + 1}")
                    put("specialtyTitleEn", "Subject ${index + 1}")
                    put("groupId", "group")
                    put("groupTitleAr", "المجموعة")
                    put("drawings", if (index == 0) 99 else 100)
                }
            )
        }

        try {
            parseSpecialtyDrawingCatalog(catalog.toString())
            fail("Expected invalid drawing count to be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected: every specialty pack must contain exactly 100 SVG assets.
        }
    }
}
