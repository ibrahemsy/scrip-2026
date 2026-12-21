package com.example.education

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipFile
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EducationMediaGeneratorTest {

    @Test
    fun generatesAllFourMediaTypesForASelectedTrack() {
        runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = EducationDomainRepository(context)
        val track = repository.findTrack("01-001")
        assertNotNull(track)

        val archive = File(context.cacheDir, "education-media-test.zip")
        val result = EducationMediaGenerator.generateTrackArchive(requireNotNull(track), archive)

        assertTrue(archive.exists())
        assertTrue(archive.length() > 0L)
        assertEquals(1, result.tracks)
        assertEquals(8, result.drawings)
        assertEquals(3, result.models3d)
        assertEquals(3, result.animations)
        assertEquals(3, result.simulations)
        assertEquals(17, result.totalFiles)

        ZipFile(archive).use { zip ->
            val names = mutableListOf<String>()
            val entries = zip.entries()
            while (entries.hasMoreElements()) names += entries.nextElement().name

            assertEquals(18, names.size) // 17 media files plus manifest.json
            assertTrue(names.any { it.endsWith(".svg") })
            assertTrue(names.any { it.endsWith(".glb") })
            assertTrue(names.any { it.endsWith(".html") && it.contains("/animations/") })
            assertTrue(names.any { it.endsWith(".html") && it.contains("/simulations/") })

            val drawingName = names.first { it.endsWith(".svg") }
            val drawing = zip.getInputStream(zip.getEntry(drawingName)).bufferedReader().use { it.readText() }
            assertTrue(drawing.startsWith("<svg"))
            assertTrue(drawing.contains("التشريح"))

            val modelName = names.first { it.endsWith(".glb") }
            val modelBytes = zip.getInputStream(zip.getEntry(modelName)).use { it.readBytes() }
            val header = ByteBuffer.wrap(modelBytes).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals(0x46546C67, header.int)
            assertEquals(2, header.int)
            assertEquals(modelBytes.size, header.int)

            val manifest = zip.getInputStream(zip.getEntry("manifest.json")).bufferedReader().use { it.readText() }
            assertTrue(manifest.contains("\"totalMediaFiles\": 17"))
        }
        archive.delete()
        Unit
        }
    }
}
