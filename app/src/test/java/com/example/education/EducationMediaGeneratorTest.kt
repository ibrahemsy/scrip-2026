package com.example.education

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EducationMediaGeneratorTest {

    @Test
    fun selectedTrackProducesExpectedMediaBundle() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val repository = EducationDomainRepository(context)
            val track = requireNotNull(repository.findTrack("01-001"))

            val archive = File(context.cacheDir, "education-media-test.zip")
            val result = EducationMediaGenerator.generateTrackArchive(track, archive)

            assertEquals(1, result.tracks)
            assertEquals(16, result.drawings)
            assertEquals(3, result.models3d)
            assertEquals(3, result.animations)
            assertEquals(3, result.simulations)
            assertEquals(25, result.totalFiles)
            assertTrue(archive.exists())
            assertTrue(archive.length() > 1024L)
            java.util.zip.ZipFile(archive).use { zip ->
                val names = mutableListOf<String>()
                val enumeration = zip.entries()
                while (enumeration.hasMoreElements()) names += enumeration.nextElement().name
                val drawings = names.filter { it.endsWith(".svg") }
                assertEquals(16, drawings.size)
                listOf(
                    "timeline-09.svg", "hierarchy-tree-10.svg", "cycle-diagram-11.svg",
                    "comparison-matrix-12.svg", "radial-map-13.svg", "data-chart-14.svg",
                    "labeled-parts-15.svg", "decision-tree-16.svg",
                ).forEach { suffix ->
                    val entry = drawings.singleOrNull { it.endsWith("/drawings/$suffix") }
                    assertTrue("Missing generated drawing $suffix", entry != null)
                    val svg = zip.getInputStream(zip.getEntry(entry!!)).use { it.readBytes() }
                    javax.xml.parsers.DocumentBuilderFactory.newInstance()
                        .newDocumentBuilder()
                        .parse(java.io.ByteArrayInputStream(svg))
                }
            }
            archive.delete()
        }
    }
}
