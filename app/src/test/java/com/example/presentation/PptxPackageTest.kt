package com.example.presentation

import java.io.File
import java.util.zip.ZipFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PptxPackageTest {

    @Test
    fun exportsAValidOpenXmlPackageWithOrderedSlides() {
        val directory = java.nio.file.Files.createTempDirectory("pptx-export-").toFile()
        val file = File(directory, "sample.pptx")
        try {
            val deck = sampleDeck()
            PptxPackageWriter.write(deck, file)

            assertTrue(file.isFile && file.length() > 0L)
            ZipFile(file).use { zip ->
                assertTrue(zip.getEntry("[Content_Types].xml") != null)
                assertTrue(zip.getEntry("ppt/presentation.xml") != null)
                assertTrue(zip.getEntry("ppt/slides/slide1.xml") != null)
                assertTrue(zip.getEntry("ppt/slides/slide2.xml") != null)
                assertTrue(zip.getEntry("ppt/notesSlides/notesSlide1.xml") != null)
                assertTrue(zip.getEntry("ppt/charts/chart1_1.xml") != null)
                val xml = zip.getInputStream(zip.getEntry("ppt/slides/slide1.xml"))
                    .bufferedReader().use { it.readText() }
                assertTrue(xml.contains("عنوان الشريحة الأولى"))
                assertTrue(xml.contains("<p:transition"))
            }
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun importsTextShapesAndTransitionsFromGeneratedPowerPoint() {
        val directory = java.nio.file.Files.createTempDirectory("pptx-roundtrip-").toFile()
        val file = File(directory, "roundtrip.pptx")
        val assets = File(directory, "assets")
        try {
            val original = sampleDeck()
            PptxPackageWriter.write(original, file)
            val imported = PptxPackageReader.read(file, assets, original.id)

            assertEquals(original.id, imported.id)
            assertEquals(2, imported.slides.size)
            assertEquals(original.widthEmu, imported.widthEmu)
            assertEquals(original.heightEmu, imported.heightEmu)
            assertTrue(imported.slides.first().objects.any { it.text.contains("عنوان الشريحة الأولى") })
            assertTrue(imported.slides.first().objects.any { it.kind == SlideObjectKind.RECTANGLE })
            val importedTable = imported.slides.first().objects.firstOrNull { it.kind == SlideObjectKind.TABLE }
            assertTrue(importedTable != null)
            assertEquals("اسم الطالب", importedTable?.tableCells?.firstOrNull()?.firstOrNull())
            val importedChart = imported.slides.first().objects.firstOrNull { it.kind == SlideObjectKind.CHART }
            assertTrue(importedChart != null)
            assertEquals(listOf("الربع الأول", "الربع الثاني"), importedChart?.chartLabels)
            assertEquals(listOf(30f, 45f), importedChart?.chartValues)
            assertEquals(SlideTransition.FADE, imported.slides.first().transition)
            assertEquals("ملاحظات المقدم", imported.slides.first().notes)
            assertFalse(imported.slides.last().objects.isEmpty())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun deckJsonCodecPreservesSlideContentAndNotes() {
        val original = sampleDeck()
        val restored = PresentationDeckCodec.decode(PresentationDeckCodec.encode(original))
        assertEquals(original.id, restored.id)
        assertEquals(original.title, restored.title)
        assertEquals(original.slides.size, restored.slides.size)
        assertEquals("ملاحظات المقدم", restored.slides.first().notes)
        assertEquals(original.slides.first().objects.first().text, restored.slides.first().objects.first().text)
    }

    private fun sampleDeck() = PresentationDeck(
        id = "test-presentation",
        title = "اختبار PowerPoint",
        widthEmu = 12_192_000L,
        heightEmu = 6_858_000L,
        slides = listOf(
            PresentationSlide(
                title = "الشريحة الأولى",
                backgroundColor = 0xFFF8FAFCL,
                notes = "ملاحظات المقدم",
                transition = SlideTransition.FADE,
                objects = listOf(
                    SlideObject(
                        kind = SlideObjectKind.TEXT,
                        x = 600, y = 700, width = 8000, height = 1500,
                        text = "عنوان الشريحة الأولى",
                        fontSizePt = 32f, bold = true,
                        textColor = 0xFF14213DL,
                    ),
                    SlideObject(
                        kind = SlideObjectKind.RECTANGLE,
                        x = 2000, y = 3000, width = 2500, height = 2000,
                        fillColor = 0xFFDBEAFEL,
                        lineColor = 0xFF2563EBL,
                    ),
                    SlideObject(
                        kind = SlideObjectKind.TABLE,
                        x = 3000, y = 5400, width = 6000, height = 2400,
                        tableCells = listOf(
                            listOf("اسم الطالب", "العلامة"),
                            listOf("ليلى", "95"),
                        ),
                    ),
                    SlideObject(
                        kind = SlideObjectKind.CHART,
                        x = 3000, y = 1000, width = 6000, height = 3500,
                        text = "نتائج الفصل",
                        chartType = "column",
                        chartLabels = listOf("الربع الأول", "الربع الثاني"),
                        chartValues = listOf(30f, 45f),
                    ),
                ),
            ),
            PresentationSlide(
                title = "الشريحة الثانية",
                transition = SlideTransition.WIPE,
                objects = listOf(
                    SlideObject(
                        kind = SlideObjectKind.TEXT,
                        text = "المحتوى الثاني",
                        x = 900, y = 1000, width = 7000, height = 1300,
                    ),
                ),
            ),
        ),
    )
}
