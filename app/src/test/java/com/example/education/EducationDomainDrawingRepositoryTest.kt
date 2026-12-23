package com.example.education

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EducationDomainDrawingRepositoryTest {
    private fun makeShard(
        shard: Int,
        domainId: String,
        svgOverride: Map<Int, String> = emptyMap(),
        drawingsPerDomain: Int = EducationDomainDrawingRepository.DRAWING_COUNT,
    ): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            for (variant in 1..drawingsPerDomain) {
                val svg = svgOverride[variant]
                    ?: """<svg xmlns="http://www.w3.org/2000/svg" width="1280" height="720" aria-label="$domainId"><text>$domainId - $variant</text></svg>"""
                zip.putNextEntry(
                    ZipEntry("domains/$domainId/drawings/$domainId-abcdef123456-$variant.svg"),
                )
                zip.write(svg.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            zip.putNextEntry(ZipEntry("shard-manifest.json"))
            zip.write(
                """{"shard":$shard,"domains":1,"drawings":$drawingsPerDomain}""".toByteArray(Charsets.UTF_8),
            )
            zip.closeEntry()
        }
        return bytes.toByteArray()
    }

    @Test
    fun supportsAllExpanded212500TracksAcross213Shards() {
        val repository = EducationDomainDrawingRepository(RuntimeEnvironment.getApplication())

        assertEquals(212_500, EducationDomainDrawingRepository.TOTAL_DOMAINS)
        assertEquals(213, EducationDomainDrawingRepository.TOTAL_SHARDS)
        assertEquals(101, repository.shardNumber("DOM-100001"))
        assertEquals(213, repository.shardNumber("DOM-212001"))
        assertEquals(213, repository.shardNumber("DOM-212500"))
        assertEquals("domains-0213.zip", repository.shardFileName("DOM-212500"))
        assertEquals("DOM-212001 إلى DOM-212500", repository.shardRange("DOM-212500"))
    }

    @Test
    fun rejectsTrackIdsBeyondExpandedCatalogueLimit() {
        val repository = EducationDomainDrawingRepository(RuntimeEnvironment.getApplication())
        var rejected = false
        try {
            repository.shardNumber("DOM-212501")
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test
    fun acceptsManifestForLastPartialShard() {
        val bytes = makeShard(213, "DOM-212500")
        assertEquals(
            213,
            EducationDomainDrawingRepository.readShardNumber(ByteArrayInputStream(bytes)),
        )
    }

    @Test
    fun rejectsManifestForNonexistent214thShard() {
        val bytes = makeShard(214, "DOM-212500")
        var rejected = false
        try {
            EducationDomainDrawingRepository.readShardNumber(ByteArrayInputStream(bytes))
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test
    fun readsAllTenDrawingsForTrackFromItsShard() {
        val bytes = makeShard(1, "DOM-000001")
        val drawings = EducationDomainDrawingRepository.readDrawingsFromZip(
            ByteArrayInputStream(bytes),
            "DOM-000001",
            expectedShard = 1,
        )

        assertEquals((1..10).toSet(), drawings.keys)
        assertTrue(drawings.values.all { it.contains("DOM-000001") })
        assertTrue(drawings[10].orEmpty().contains("DOM-000001 - 10"))
    }

    @Test
    fun stillReadsPreviouslyGeneratedThreeDrawingShards() {
        val bytes = makeShard(1, "DOM-000001", drawingsPerDomain = 3)
        val drawings = EducationDomainDrawingRepository.readDrawingsFromZip(
            ByteArrayInputStream(bytes),
            "DOM-000001",
            expectedShard = 1,
        )
        assertEquals(setOf(1, 2, 3), drawings.keys)
        assertTrue(drawings.values.all { it.contains("DOM-000001") })
    }

    @Test
    fun rejectsWrongShardBeforeRendering() {
        val bytes = makeShard(2, "DOM-001001")
        var rejected = false
        try {
            EducationDomainDrawingRepository.readDrawingsFromZip(
                ByteArrayInputStream(bytes),
                "DOM-001001",
                expectedShard = 1,
            )
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test
    fun readsOnlyRequestedTrackFromCachedShardFile() {
        val bytes = makeShard(1, "DOM-000001")
        val cached = File.createTempFile("scrip-domain-shard", ".zip")
        try {
            cached.writeBytes(bytes)
            val drawings = EducationDomainDrawingRepository.readDrawingsFromFile(
                cached,
                "DOM-000001",
                expectedShard = 1,
            )
            assertEquals((1..10).toSet(), drawings.keys)
            assertTrue(drawings.values.all { it.contains("DOM-000001") })
        } finally {
            cached.delete()
        }
    }

    @Test
    fun detectsShardNumberFromManifest() {
        val bytes = makeShard(37, "DOM-036001")
        assertEquals(
            37,
            EducationDomainDrawingRepository.readShardNumber(ByteArrayInputStream(bytes)),
        )
    }

    @Test
    fun rejectsSvgWithActiveScriptContent() {
        val unsafe = mapOf(
            2 to """<svg xmlns="http://www.w3.org/2000/svg" aria-label="DOM-000001"><script>alert(1)</script></svg>""",
        )
        val bytes = makeShard(1, "DOM-000001", unsafe)
        var rejected = false
        try {
            EducationDomainDrawingRepository.readDrawingsFromZip(
                ByteArrayInputStream(bytes),
                "DOM-000001",
                expectedShard = 1,
            )
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }
}
