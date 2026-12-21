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
            assertEquals(8, result.drawings)
            assertEquals(3, result.models3d)
            assertEquals(3, result.animations)
            assertEquals(3, result.simulations)
            assertEquals(17, result.totalFiles)
            assertTrue(archive.exists())
            assertTrue(archive.length() > 1024L)
            archive.delete()
        }
    }
}
