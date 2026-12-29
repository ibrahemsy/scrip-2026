package com.example.education

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EducationDomainRepositoryTest {

    private fun repository(): EducationDomainRepository {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return EducationDomainRepository(context)
    }

    @Test
    fun catalogExposesFortyFamiliesAndTenThousandTracks() = runBlocking {
        val catalog = repository().loadCatalog()

        assertEquals(40, catalog.familyCount)
        assertEquals(40, catalog.families.size)
        assertEquals(10_000, catalog.totalRecords)
        assertEquals(250, catalog.families.first().recordCount)
    }

    @Test
    fun loadsFiveHundredTwentyFiveSpecialtiesIncludingCurriculumAndSupplementalFields() = runBlocking {
        val domains = repository().loadExpandedDomains()

        assertEquals(525, domains.size)
        assertEquals(525, domains.map { it.id }.distinct().size)
        assertEquals(20, domains.map { it.visualizationProfileId }.distinct().size)
        assertEquals("D525", domains.last().id)
        assertTrue(domains.any { it.titleAr == "التشريح" })
        assertTrue(domains.all { it.visualizationExamplesAr.size >= 6 })
        assertTrue(domains.all { it.specialtyScopeNoteAr.isNotBlank() })
        val derived = domains.filter { it.id >= "D201" && it.id <= "D365" }
        assertEquals(165, derived.size)
        val supplemental = domains.filter { it.id >= "D366" }
        assertEquals(160, supplemental.size)
        assertEquals(20, supplemental.map { it.visualizationProfileId }.distinct().size)
        assertTrue(supplemental.all { it.subdomains.size == 3 && it.visualizationExamplesAr.size == 6 })
        assertEquals(100, supplemental.count { it.id >= "D426" })
        assertEquals(5, supplemental.filter { it.id >= "D426" }.groupBy { it.visualizationProfileId }.values.first().size)
        assertTrue(supplemental.filter { it.id >= "D426" }.groupBy { it.visualizationProfileId }.values.all { it.size == 5 })
        assertTrue(derived.all { it.subdomains.size == 3 })
        assertTrue(derived.all { it.visualizationExamplesAr.size == 6 })
        assertTrue(derived.all { domain ->
            domain.subdomains.all { it.startsWith(domain.titleAr) } &&
                domain.visualizationExamplesAr.all { it.contains(domain.titleAr) }
        })
        assertEquals("G01", domains.first().visualizationProfileId)
    }

    @Test
    fun loadsOneFamilyAndReturnsItsTrackMetadata() = runBlocking {
        val repository = repository()
        val tracks = repository.loadFamily("01-medicine")

        assertEquals(250, tracks.size)
        assertEquals("01-001", tracks.first().id)
        assertTrue(tracks.first().titleAr.isNotBlank())
        assertEquals(8, tracks.first().drawingSpecs.size)
        assertEquals(3, tracks.first().threeDSpecs.size)
        assertEquals(3, tracks.first().animationSpecs.size)
        assertEquals(3, tracks.first().simulationSpecs.size)
    }

    @Test
    fun findsTrackByIdAndRejectsMalformedIds() = runBlocking {
        val repository = repository()

        val track = repository.findTrack("31-001")
        assertNotNull(track)
        assertEquals("31-languages", track?.familyId)

        val lastFamilyTrack = repository.findTrack("40-250")
        assertNotNull(lastFamilyTrack)
        assertEquals("40-logistics", lastFamilyTrack?.familyId)
        assertNull(repository.findTrack("not-a-track"))
    }
}
