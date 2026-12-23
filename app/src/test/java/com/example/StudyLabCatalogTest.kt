package com.example

import com.example.model.StudioEngineRegistry
import com.example.study.CoreScienceLabCatalog
import com.example.study.StudyLabCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class StudyLabCatalogTest {

    @Test
    fun registryContainsAllSpecializedStudyLabsAndUniqueIds() {
        val ids = StudioEngineRegistry.modules.map { it.id }
        assertEquals(126, ids.size)
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(StudyLabCatalog.definitions.size >= 30)
        assertEquals(53, CoreScienceLabCatalog.definitions.size)
        val advancedIds = com.example.study.AdvancedScienceLabCatalog.definitions.map { it.id }
        assertEquals(36, advancedIds.size)
        val specializedIds = (StudyLabCatalog.definitions + CoreScienceLabCatalog.definitions).map { it.id }.toSet() + advancedIds
        assertTrue("Every study lab definition must be registered", ids.containsAll(specializedIds))
    }

    @Test
    fun quadraticSolverReturnsBothRealRoots() {
        val result = StudyLabCatalog.calculate("math", mapOf("a" to "1", "b" to "-5", "c" to "6"))
        assertTrue(result.details.any { it.contains("x₁ = 3.00") })
        assertTrue(result.details.any { it.contains("x₂ = 2.00") })
    }

    @Test
    fun descriptiveStatisticsCalculatesMeanMedianAndSpread() {
        val result = StudyLabCatalog.calculate("statistics", mapOf("values" to "2, 4, 4, 6"))
        assertTrue(result.details.any { it.contains("المتوسط الحسابي = 4.00") })
        assertTrue(result.details.any { it.contains("الوسيط = 4.00") })
        assertTrue(result.details.any { it.contains("المدى = 4.00") })
    }

    @Test
    fun dnaComplementUsesCorrectBasePairs() {
        val result = StudyLabCatalog.calculate("biology", mapOf("sequence" to "ATGC"))
        assertTrue(result.details.any { it == "الشريط المكمل: TACG" })
    }

    @Test
    fun subnetCalculatorFindsPrivateSlash24Network() {
        val result = StudyLabCatalog.calculate("cybersecurity", mapOf("ip" to "192.168.1.10", "prefix" to "24"))
        assertTrue(result.details.any { it == "عنوان الشبكة: 192.168.1.0" })
        assertTrue(result.details.any { it == "عنوان البث: 192.168.1.255" })
        assertTrue(result.details.any { it.contains("254") })
    }

    @Test
    fun invalidInputsAreRejectedWithReadableMessage() {
        try {
            StudyLabCatalog.calculate("math", mapOf("a" to "0", "b" to "1", "c" to "1"))
            fail("Expected invalid quadratic coefficient to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("a"))
        }
    }

    @Test
    fun academicCitationWorksheetCreatesReferenceDraft() {
        val result = StudyLabCatalog.calculate(
            "writing",
            mapOf("author" to "Smith, J.", "year" to "2024", "title" to "Learning Systems", "publisher" to "Open Press"),
        )
        assertTrue(result.details.first().contains("Smith, J. (2024). Learning Systems. Open Press"))
    }
}
