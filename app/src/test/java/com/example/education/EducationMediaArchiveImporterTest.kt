package com.example.education

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.Rule

class EducationMediaArchiveImporterTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun importsValidArchiveAndChecksItsManifest() {
        val archive = createArchive(
            listOf(
                "01-medicine/01-001/drawings/overview.svg" to "<svg/>",
                "manifest.json" to JSONObject()
                    .put("schemaVersion", "1.0")
                    .put("tracks", 1)
                    .put("totalMediaFiles", 1)
                    .put("totalArchiveEntries", 2)
                    .put("drawingsSvg", 1)
                    .put("models3dGlb", 0)
                    .put("animationsHtml", 0)
                    .put("simulationsHtml", 0)
                    .toString(),
            ),
        )
        val root = temporaryFolder.newFolder("imports")

        val result = EducationMediaArchiveImporter.importArchive(
            ByteArrayInputStream(archive),
            root,
        )

        assertEquals(1, result.tracks)
        assertEquals(1, result.mediaFiles)
        assertEquals(2, result.archiveEntries)
        assertEquals("<svg/>", File(result.directory, "01-medicine/01-001/drawings/overview.svg").readText())
        assertTrue(result.directory.name.startsWith("imported-"))
    }

    @Test
    fun rejectsZipSlipPathsAndRemovesTheTemporaryImport() {
        val archive = createArchive(
            listOf(
                "../outside.svg" to "malicious",
                "manifest.json" to JSONObject()
                    .put("tracks", 1)
                    .put("totalMediaFiles", 1)
                    .toString(),
            ),
        )
        val parent = temporaryFolder.newFolder("zip-slip")
        val root = File(parent, "imports")

        try {
            EducationMediaArchiveImporter.importArchive(ByteArrayInputStream(archive), root)
            throw AssertionError("Expected unsafe ZIP path to be rejected.")
        } catch (_: IllegalArgumentException) {
            // Expected: path traversal is rejected before a file is written.
        }

        assertFalse(File(parent, "outside.svg").exists())
        assertTrue(root.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun rejectsManifestMediaCountMismatch() {
        val archive = createArchive(
            listOf(
                "01-medicine/01-001/drawings/overview.svg" to "<svg/>",
                "manifest.json" to JSONObject()
                    .put("tracks", 1)
                    .put("totalMediaFiles", 2)
                    .toString(),
            ),
        )
        val root = temporaryFolder.newFolder("bad-manifest")

        try {
            EducationMediaArchiveImporter.importArchive(ByteArrayInputStream(archive), root)
            throw AssertionError("Expected manifest mismatch to be rejected.")
        } catch (_: IllegalArgumentException) {
            // Expected: declared file counts must match extracted content.
        }

        assertTrue(root.listFiles().orEmpty().isEmpty())
    }

    private fun createArchive(entries: List<Pair<String, String>>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }
}
