package com.example.presentation

import android.graphics.BitmapFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/**
 * Imports the editable subset of PresentationML: slide order/size, text boxes, simple
 * preset shapes, flat background colors and embedded raster pictures.
 *
 * The source file is never modified. Embedded media is extracted into the local deck folder.
 */
object PptxPackageReader {
    private const val REL_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val MAX_TOTAL_BYTES = 250L * 1024L * 1024L
    private const val MAX_ENTRY_BYTES = 45L * 1024L * 1024L

    fun read(input: File, assetsDirectory: File, deckId: String = java.util.UUID.randomUUID().toString()): PresentationDeck {
        require(input.isFile && input.length() > 0L) { "ملف PowerPoint غير موجود أو فارغ." }
        val parts = readPackage(input)
        val presentationXml = parts["ppt/presentation.xml"]
            ?: throw IllegalArgumentException("الملف لا يحتوي على بنية PowerPoint صالحة.")
        val presentationRels = parseRelationships(parts["ppt/_rels/presentation.xml.rels"] ?: byteArrayOf())
        val slideOrder = parseSlideOrder(presentationXml)
        val orderedSlideParts = slideOrder.mapNotNull { relId ->
            presentationRels[relId]?.let { resolvePart("ppt/presentation.xml", it) }
        }.ifEmpty {
            parts.keys.filter { it.matches(Regex("ppt/slides/slide[0-9]+\\.xml")) }.sortedBy {
                it.substringAfter("slide").substringBefore(".").toIntOrNull() ?: Int.MAX_VALUE
            }
        }
        require(orderedSlideParts.isNotEmpty()) { "لم يتم العثور على شرائح داخل ملف PowerPoint." }

        val slideSize = parseSlideSize(presentationXml)
        val mediaFolder = File(assetsDirectory, "media").apply { mkdirs() }
        val slides = orderedSlideParts.mapIndexed { index, part ->
            val xml = parts[part] ?: throw IllegalArgumentException("الشريحة ${index + 1} غير قابلة للقراءة.")
            val relsPart = part.substringBeforeLast('/') + "/_rels/" + part.substringAfterLast('/') + ".rels"
            val rels = parseRelationships(parts[relsPart] ?: byteArrayOf())
            val parsedSlide = parseSlide(xml, part, rels, parts, mediaFolder, index, slideSize.first, slideSize.second)
            val notesTarget = rels.values.firstOrNull { it.contains("notesSlide") }
            val notesPart = notesTarget?.let { resolvePart(part, it) }
            val notes = notesPart?.let { parts[it] }?.let(::parseNotes).orEmpty()
            parsedSlide.copy(notes = notes)
        }

        return PresentationDeck(
            id = deckId,
            title = input.nameWithoutExtension.ifBlank { "عرض مستورد" },
            author = "PowerPoint import",
            widthEmu = slideSize.first,
            heightEmu = slideSize.second,
            slides = slides,
        )
    }

    private fun readPackage(input: File): Map<String, ByteArray> {
        val entries = linkedMapOf<String, ByteArray>()
        var totalBytes = 0L
        ZipInputStream(input.inputStream().buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory) {
                    zip.closeEntry()
                    continue
                }
                val name = normalizePath(entry.name)
                if (name.startsWith("../") || name.startsWith("/") || name.contains("/../")) {
                    throw IllegalArgumentException("ملف PowerPoint يحتوي على مسار داخلي غير آمن.")
                }
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                var entryBytes = 0L
                while (true) {
                    val read = zip.read(buffer)
                    if (read < 0) break
                    entryBytes += read
                    totalBytes += read
                    require(entryBytes <= MAX_ENTRY_BYTES && totalBytes <= MAX_TOTAL_BYTES) {
                        "حجم ملف العرض أكبر من الحد الآمن للاستيراد."
                    }
                    output.write(buffer, 0, read)
                }
                if (name.endsWith(".xml") || name.endsWith(".rels") ||
                    name.startsWith("ppt/slides/") || name.startsWith("ppt/media/") ||
                    name == "docProps/core.xml"
                ) {
                    entries[name] = output.toByteArray()
                }
                zip.closeEntry()
            }
        }
        return entries
    }

    private fun parseNotes(xmlBytes: ByteArray): String {
        if (xmlBytes.isEmpty()) return ""
        val parser = parser(xmlBytes)
        val text = StringBuilder()
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "t") {
                text.append(parser.nextText())
            } else if (parser.eventType == XmlPullParser.END_TAG && parser.name == "p") {
                if (text.isNotEmpty() && text.last() != '\n') text.append('\n')
            }
            parser.next()
        }
        return text.toString().trim()
    }

    private fun parseRelationships(xmlBytes: ByteArray): Map<String, String> {
        if (xmlBytes.isEmpty()) return emptyMap()
        val result = linkedMapOf<String, String>()
        val parser = parser(xmlBytes)
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "Relationship") {
                val id = attribute(parser, "Id")
                val target = attribute(parser, "Target")
                val mode = attribute(parser, "TargetMode")
                if (id.isNotBlank() && target.isNotBlank() && mode != "External") {
                    result[id] = target
                }
            }
            parser.next()
        }
        return result
    }

    private fun parseSlideOrder(xml: ByteArray): List<String> {
        val ids = mutableListOf<String>()
        val parser = parser(xml)
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "sldId") {
                val id = (0 until parser.attributeCount).firstNotNullOfOrNull { index ->
                    if (parser.getAttributeName(index) == "id" && parser.getAttributeNamespace(index) == REL_NS) {
                        parser.getAttributeValue(index)
                    } else null
                } ?: attribute(parser, "r:id")
                if (id.isNotBlank()) ids += id
            }
            parser.next()
        }
        return ids
    }

    private fun parseSlideSize(xml: ByteArray): Pair<Long, Long> {
        val parser = parser(xml)
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "sldSz") {
                val width = attribute(parser, "cx").toLongOrNull()
                val height = attribute(parser, "cy").toLongOrNull()
                if (width != null && height != null && width > 0 && height > 0) return width to height
            }
            parser.next()
        }
        return 12_192_000L to 6_858_000L
    }

    private data class ObjectBuilder(
        var kind: SlideObjectKind,
        var x: Long = 0L,
        var y: Long = 0L,
        var cx: Long = 2_000_000L,
        var cy: Long = 900_000L,
        val text: StringBuilder = StringBuilder(),
        var fillColor: Long = 0L,
        var lineColor: Long = 0xFF1F2937L,
        var textColor: Long = 0xFF111827L,
        var fontSize: Float = 24f,
        var bold: Boolean = false,
        var italic: Boolean = false,
        var underline: Boolean = false,
        var align: String = "left",
        var geometry: String = "rect",
        var imageRelId: String = "",
        var chartRelId: String = "",
        var chartType: String = "column",
        var chartLabels: List<String> = emptyList(),
        var chartValues: List<Float> = emptyList(),
        var cropLeft: Int = 0,
        var cropTop: Int = 0,
        var cropRight: Int = 0,
        var cropBottom: Int = 0,
        val tableCells: MutableList<List<String>> = mutableListOf(),
        var zOrder: Int = 0,
    )

    private fun parseSlide(
        xmlBytes: ByteArray,
        slidePart: String,
        relationships: Map<String, String>,
        allParts: Map<String, ByteArray>,
        mediaFolder: File,
        slideIndex: Int,
        slideWidthEmu: Long,
        slideHeightEmu: Long,
    ): PresentationSlide {
        var background = 0xFFFFFFFFL
        val objects = mutableListOf<SlideObject>()
        val parser = parser(xmlBytes)
        var current: ObjectBuilder? = null
        var inBackground = false
        var inTextBody = false
        var zOrder = 0
        var title = "الشريحة ${slideIndex + 1}"
        var transition = SlideTransition.NONE
        var currentTableRow: MutableList<String>? = null
        var currentTableCell: StringBuilder? = null

        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "bg" -> inBackground = true
                        "txBody" -> inTextBody = true
                        "sp" -> current = ObjectBuilder(SlideObjectKind.TEXT, zOrder = zOrder++)
                        "pic" -> current = ObjectBuilder(SlideObjectKind.IMAGE, zOrder = zOrder++)
                        "graphicFrame" -> current = ObjectBuilder(SlideObjectKind.TABLE, zOrder = zOrder++)
                        "chart" -> current?.let { builder ->
                            builder.kind = SlideObjectKind.CHART
                            builder.chartRelId = (0 until parser.attributeCount).firstNotNullOfOrNull { index ->
                                if (parser.getAttributeName(index) == "id") parser.getAttributeValue(index) else null
                            }.orEmpty()
                        }
                        "barChart" -> current?.chartType = "column"
                        "lineChart" -> current?.chartType = "line"
                        "tr" -> if (current?.kind == SlideObjectKind.TABLE) currentTableRow = mutableListOf()
                        "tc" -> if (current?.kind == SlideObjectKind.TABLE) currentTableCell = StringBuilder()
                        "off" -> current?.let {
                            it.x = attribute(parser, "x").toLongOrNull() ?: it.x
                            it.y = attribute(parser, "y").toLongOrNull() ?: it.y
                        }
                        "ext" -> current?.let {
                            it.cx = attribute(parser, "cx").toLongOrNull() ?: it.cx
                            it.cy = attribute(parser, "cy").toLongOrNull() ?: it.cy
                        }
                        "prstGeom" -> current?.let { it.geometry = attribute(parser, "prst").ifBlank { "rect" } }
                        "blip" -> current?.let {
                            it.imageRelId = (0 until parser.attributeCount).firstNotNullOfOrNull { index ->
                                if (parser.getAttributeName(index) == "embed") parser.getAttributeValue(index) else null
                            }.orEmpty()
                        }
                        "srcRect" -> current?.let {
                            it.cropLeft = ((attribute(parser, "l").toIntOrNull() ?: 0) / 1000).coerceIn(0, 90)
                            it.cropTop = ((attribute(parser, "t").toIntOrNull() ?: 0) / 1000).coerceIn(0, 90)
                            it.cropRight = ((attribute(parser, "r").toIntOrNull() ?: 0) / 1000).coerceIn(0, 90)
                            it.cropBottom = ((attribute(parser, "b").toIntOrNull() ?: 0) / 1000).coerceIn(0, 90)
                        }
                        "fade" -> transition = SlideTransition.FADE
                        "push" -> transition = SlideTransition.PUSH
                        "wipe" -> transition = SlideTransition.WIPE
                        "zoom" -> transition = SlideTransition.ZOOM
                        "srgbClr" -> {
                            val value = attribute(parser, "val")
                            val parsed = parseColor(value)
                            if (parsed != null) {
                                when {
                                    inBackground -> background = parsed
                                    current != null && inTextBody -> current!!.textColor = parsed
                                    current != null -> current!!.fillColor = parsed
                                }
                            }
                        }
                        "rPr", "defRPr" -> current?.let {
                            attribute(parser, "sz").toFloatOrNull()?.let { size -> it.fontSize = (size / 100f).coerceIn(6f, 120f) }
                            it.bold = attribute(parser, "b") == "1"
                            it.italic = attribute(parser, "i") == "1"
                            it.underline = attribute(parser, "u").isNotBlank() && attribute(parser, "u") != "none"
                        }
                        "pPr" -> current?.let {
                            it.align = when (attribute(parser, "algn")) {
                                "ctr" -> "center"
                                "r" -> "right"
                                else -> "left"
                            }
                        }
                        "t" -> {
                            val value = parser.nextText()
                            if (currentTableCell != null) currentTableCell?.append(value)
                            else current?.text?.append(value)
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "txBody") inTextBody = false
                    if (parser.name == "bg") inBackground = false
                    if (parser.name == "tc" && current?.kind == SlideObjectKind.TABLE) {
                        currentTableRow?.add(currentTableCell?.toString().orEmpty())
                        currentTableCell = null
                    }
                    if (parser.name == "tr" && current?.kind == SlideObjectKind.TABLE) {
                        current?.tableCells?.add(currentTableRow?.toList().orEmpty())
                        currentTableRow = null
                    }
                    if (parser.name == "sp" || parser.name == "pic" || parser.name == "graphicFrame") {
                        current?.let { builder ->
                            val nx = ((builder.x.toDouble() / slideWidthEmu.coerceAtLeast(1L)) * 10_000).toInt().coerceIn(0, 10_000)
                            val ny = ((builder.y.toDouble() / slideHeightEmu.coerceAtLeast(1L)) * 10_000).toInt().coerceIn(0, 10_000)
                            val nw = ((builder.cx.toDouble() / slideWidthEmu.coerceAtLeast(1L)) * 10_000).toInt().coerceIn(100, 10_000)
                            val nh = ((builder.cy.toDouble() / slideHeightEmu.coerceAtLeast(1L)) * 10_000).toInt().coerceIn(100, 10_000)
                            val kind = when {
                                builder.kind == SlideObjectKind.IMAGE -> SlideObjectKind.IMAGE
                                builder.kind == SlideObjectKind.TABLE -> SlideObjectKind.TABLE
                                builder.kind == SlideObjectKind.CHART -> SlideObjectKind.CHART
                                builder.text.isNotBlank() -> SlideObjectKind.TEXT
                                builder.geometry == "ellipse" -> SlideObjectKind.ELLIPSE
                                builder.geometry == "line" -> SlideObjectKind.LINE
                                else -> SlideObjectKind.RECTANGLE
                            }
                            val importedImage = if (kind == SlideObjectKind.IMAGE && builder.imageRelId.isNotBlank()) {
                                val target = relationships[builder.imageRelId]
                                val mediaPart = target?.let { resolvePart(slidePart, it) }
                                val bytes = mediaPart?.let(allParts::get)
                                if (bytes != null) {
                                    val file = File(mediaFolder, "slide${slideIndex + 1}_image_${objects.size}.png")
                                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                        ?: throw IllegalArgumentException("صورة داخل العرض غير مدعومة.")
                                    try {
                                        file.outputStream().use { output ->
                                            check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output)) {
                                                "تعذر استخراج صورة من العرض."
                                            }
                                        }
                                    } finally {
                                        bitmap.recycle()
                                    }
                                    file.absolutePath
                                } else ""
                            } else ""
                            val chartData = if (kind == SlideObjectKind.CHART && builder.chartRelId.isNotBlank()) {
                                val target = relationships[builder.chartRelId]
                                val chartPart = target?.let { resolvePart(slidePart, it) }
                                chartPart?.let(allParts::get)?.let(::parseChartData)
                            } else null
                            objects += SlideObject(
                                kind = kind,
                                x = nx, y = ny, width = nw, height = nh,
                                text = builder.text.toString().trimEnd(),
                                fillColor = builder.fillColor,
                                lineColor = builder.lineColor,
                                textColor = builder.textColor,
                                fontSizePt = builder.fontSize,
                                bold = builder.bold,
                                italic = builder.italic,
                                underline = builder.underline,
                                align = builder.align,
                                imagePath = importedImage,
                                cropLeft = builder.cropLeft,
                                cropTop = builder.cropTop,
                                cropRight = builder.cropRight,
                                cropBottom = builder.cropBottom,
                                tableCells = builder.tableCells.toList(),
                                chartType = chartData?.first ?: builder.chartType,
                                chartLabels = chartData?.second.orEmpty(),
                                chartValues = chartData?.third.orEmpty(),
                                zOrder = builder.zOrder,
                            )
                        }
                        current = null
                        inTextBody = false
                    }
                }
            }
            parser.next()
        }

        val firstText = objects.firstOrNull { it.text.isNotBlank() }?.text
        if (firstText != null) title = firstText.lineSequence().first().take(80)
        return PresentationSlide(
            title = title,
            backgroundColor = background,
            transition = transition,
            objects = objects,
        )
    }

    private fun parseChartData(xmlBytes: ByteArray): Triple<String, List<String>, List<Float>> {
        val parser = parser(xmlBytes)
        var collecting: String? = null
        var chartType = "column"
        val labels = mutableListOf<String>()
        val values = mutableListOf<Float>()
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "barChart" -> chartType = "column"
                    "lineChart" -> chartType = "line"
                    "strLit", "strCache" -> collecting = "labels"
                    "numLit", "numCache" -> collecting = "values"
                    "v" -> {
                        val value = parser.nextText()
                        when (collecting) {
                            "labels" -> labels += value
                            "values" -> values += value.toFloatOrNull()?.coerceIn(-1_000_000f, 1_000_000f) ?: 0f
                        }
                    }
                }
                XmlPullParser.END_TAG -> if (parser.name in setOf("strLit", "strCache", "numLit", "numCache")) {
                    collecting = null
                }
            }
            parser.next()
        }
        return Triple(chartType, labels.take(40), values.take(40))
    }

    private fun parseColor(value: String): Long? =
        value.takeIf { it.matches(Regex("[0-9A-Fa-f]{6}")) }?.toLongOrNull(16)?.or(0xFF000000L)

    private fun parser(bytes: ByteArray): XmlPullParser =
        XmlPullParserFactory.newInstance().newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            setInput(ByteArrayInputStream(bytes), "UTF-8")
        }

    private fun attribute(parser: XmlPullParser, name: String): String {
        for (index in 0 until parser.attributeCount) {
            if (parser.getAttributeName(index) == name) return parser.getAttributeValue(index)
        }
        return ""
    }

    private fun resolvePart(sourcePart: String, target: String): String {
        val combined = if (target.startsWith("/")) target.drop(1) else {
            sourcePart.substringBeforeLast('/') + "/" + target
        }
        return normalizePath(combined)
    }

    private fun normalizePath(value: String): String {
        val parts = ArrayDeque<String>()
        value.replace('\\', '/').split('/').forEach { part ->
            when (part) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeLast()
                else -> parts.addLast(part)
            }
        }
        return parts.joinToString("/")
    }
}
