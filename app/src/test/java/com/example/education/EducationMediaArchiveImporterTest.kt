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
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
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
    fun importsExpandedArchiveAndVerifiesAssetIndexSha256() {
        val mediaEntries = linkedMapOf<String, ByteArray>()
        mediaEntries["01-medicine/01-001/drawings/overview.svg"] = "<svg/>".toByteArray()
        mediaEntries["01-medicine/01-001/models-3d/model.glb"] = validGlb()
        mediaEntries["01-medicine/01-001/animations/intro.html"] = "<html/>".toByteArray()
        mediaEntries["01-medicine/01-001/simulations/lab.html"] = "<html/>".toByteArray()
        mediaEntries["01-medicine/01-001/track.json"] = "{}".toByteArray()

        val indexPayload = mediaEntries.map { (path, bytes) ->
            JSONObject()
                .put("path", path)
                .put("type", "test")
                .put("bytes", bytes.size)
                .put("sha256", sha256(bytes))
                .toString()
        }.joinToString("\n", postfix = "\n").toByteArray()
        val allEntries = LinkedHashMap(mediaEntries)
        allEntries["file-index.jsonl"] = indexPayload

        val manifest = JSONObject()
            .put("schemaVersion", "2.0")
            .put("tracks", 1)
            .put("totalMediaFiles", 4)
            .put("totalSupportFiles", 2)
            .put("totalArchiveEntries", 7)
            .put(
                "mediaFiles",
                JSONObject()
                    .put("drawings", 1)
                    .put("models3d", 1)
                    .put("animations", 1)
                    .put("simulations", 1),
            )
            .put(
                "assetIndex",
                JSONObject()
                    .put("path", "file-index.jsonl")
                    .put("entries", mediaEntries.size)
                    .put("sha256", sha256(indexPayload)),
            )
        allEntries["manifest.json"] = manifest.toString().toByteArray()

        val archive = createBinaryArchive(allEntries)
        val root = temporaryFolder.newFolder("expanded-import")

        val result = EducationMediaArchiveImporter.importArchive(
            ByteArrayInputStream(archive),
            root,
        )

        assertEquals(1, result.tracks)
        assertEquals(4, result.mediaFiles)
        assertEquals(7, result.archiveEntries)
        assertTrue(File(result.directory, "file-index.jsonl").isFile)
        assertTrue(File(result.directory, "01-medicine/01-001/models-3d/model.glb").isFile)
    }

    @Test
    fun acceptsExpandedManifestCountRangeAboveTheOldLimitBeforeCountVerification() {
        val archive = createArchive(
            listOf(
                "01-medicine/01-001/drawings/overview.svg" to "<svg/>",
                "manifest.json" to JSONObject()
                    .put("tracks", 1)
                    .put("totalMediaFiles", 180_000)
                    .toString(),
            ),
        )
        val root = temporaryFolder.newFolder("expanded-count-range")

        try {
            EducationMediaArchiveImporter.importArchive(ByteArrayInputStream(archive), root)
            throw AssertionError("Expected the actual media count to mismatch the manifest.")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("Media count mismatch"))
            assertFalse(expected.message.orEmpty().contains("invalid media-file count"))
        }
        assertTrue(root.listFiles().orEmpty().isEmpty())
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

    private fun createArchive(entries: List<Pair<String, String>>): ByteArray =
        createBinaryArchive(entries.associate { (name, content) ->
            name to content.toByteArray(Charsets.UTF_8)
        })

    private fun createBinaryArchive(entries: Map<String, ByteArray>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content)
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }

    private fun validGlb(): ByteArray {
        val bytes = ByteArray(28)
        val header = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        header.putInt(0x46546C67)
        header.putInt(2)
        header.putInt(28)
        header.putInt(8)
        header.putInt(0x4E4F534A)
        bytes[20] = '{'.code.toByte()
        bytes[21] = '}'.code.toByte()
        for (index in 22 until 28) bytes[index] = 0x20
        return bytes
    }

    private fun sha256(bytes: ByteArray): String =
        java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { byte ->
            "%02x".format(java.util.Locale.ROOT, byte.toInt() and 0xFF)
        }
}
