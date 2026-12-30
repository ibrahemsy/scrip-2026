package com.example.presentation

import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Writes a standards-based Open XML .pptx package.
 *
 * Supported on export: 16:9/custom slide size, text boxes, simple preset shapes,
 * local PNG/JPEG/GIF pictures, flat slide backgrounds, and slide sequence.
 */
object PptxPackageWriter {

    fun write(deck: PresentationDeck, output: File) {
        require(deck.slides.isNotEmpty()) { "يجب أن يحتوي العرض على شريحة واحدة على الأقل." }
        output.parentFile?.mkdirs()
        ZipOutputStream(FileOutputStream(output)).use { zip ->
            put(zip, "[Content_Types].xml", contentTypes(deck))
            put(zip, "_rels/.rels", rootRelationships())
            put(zip, "docProps/app.xml", appProperties(deck))
            put(zip, "docProps/core.xml", coreProperties(deck))
            put(zip, "ppt/presentation.xml", presentation(deck))
            put(zip, "ppt/_rels/presentation.xml.rels", presentationRelationships(deck.slides.size))
            put(zip, "ppt/slideMasters/slideMaster1.xml", slideMaster())
            put(zip, "ppt/slideMasters/_rels/slideMaster1.xml.rels", masterRelationships())
            put(zip, "ppt/slideLayouts/slideLayout1.xml", slideLayout())
            put(zip, "ppt/slideLayouts/_rels/slideLayout1.xml.rels", layoutRelationships())
            put(zip, "ppt/theme/theme1.xml", theme(deck))
            put(zip, "ppt/notesMasters/notesMaster1.xml", notesMaster())
            put(zip, "ppt/notesMasters/_rels/notesMaster1.xml.rels", notesMasterRelationships())

            deck.slides.forEachIndexed { index, slide ->
                val slideNumber = index + 1
                val imageFiles = linkedMapOf<String, File>()
                var nextRelationship = 2
                val relationshipIds = mutableMapOf<String, String>()
                val chartRelationshipIds = mutableMapOf<String, String>()
                val chartPartNames = mutableMapOf<String, String>()
                val backgroundImage = slide.backgroundImagePath.takeIf { it.isNotBlank() }?.let(::File)
                if (backgroundImage?.isFile == true) {
                    val relId = "rId$nextRelationship"
                    nextRelationship++
                    relationshipIds["__background__"] = relId
                    imageFiles[relId] = backgroundImage
                }
                slide.objects.sortedBy { it.zOrder }.forEach { item ->
                    when (item.kind) {
                        SlideObjectKind.IMAGE -> if (item.imagePath.isNotBlank()) {
                            val image = File(item.imagePath)
                            if (image.isFile) {
                                val relId = "rId$nextRelationship"
                                nextRelationship++
                                relationshipIds[item.id] = relId
                                imageFiles[relId] = image
                            }
                        }
                        SlideObjectKind.CHART -> {
                            val relId = "rId$nextRelationship"
                            nextRelationship++
                            chartRelationshipIds[item.id] = relId
                            chartPartNames[item.id] = "chart${slideNumber}_${chartPartNames.size + 1}.xml"
                        }
                        else -> Unit
                    }
                }

                put(
                    zip,
                    "ppt/slides/slide$slideNumber.xml",
                    slideXml(deck, slide, relationshipIds, chartRelationshipIds),
                )
                put(
                    zip,
                    "ppt/slides/_rels/slide$slideNumber.xml.rels",
                    slideRelationships(slideNumber, relationshipIds, imageFiles, chartPartNames.mapKeys { chartRelationshipIds.getValue(it.key) }),
                )
                put(zip, "ppt/notesSlides/notesSlide$slideNumber.xml", notesSlide(slide))
                put(zip, "ppt/notesSlides/_rels/notesSlide$slideNumber.xml.rels", notesSlideRelationships(slideNumber))
                imageFiles.forEach { (relId, image) ->
                    val extension = safeImageExtension(image)
                    val mediaName = "image_${slideNumber}_${relId}_${image.nameWithoutExtension}.$extension"
                    putFile(zip, "ppt/media/$mediaName", image)
                }
                slide.objects.filter { it.kind == SlideObjectKind.CHART }.forEach { item ->
                    val partName = chartPartNames[item.id] ?: return@forEach
                    put(zip, "ppt/charts/$partName", chartXml(item))
                }
                // Replace targets created by relationship generation with deterministic media names.
                // Slide relationship XML uses exactly the same target function.
            }
        }
    }

    private fun put(zip: ZipOutputStream, name: String, text: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(text.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun putFile(zip: ZipOutputStream, name: String, file: File) {
        zip.putNextEntry(ZipEntry(name))
        file.inputStream().use { it.copyTo(zip) }
        zip.closeEntry()
    }

    private fun contentTypes(deck: PresentationDeck) = buildString {
        val slideCount = deck.slides.size
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Default Extension="png" ContentType="image/png"/>""")
        append("""<Default Extension="jpg" ContentType="image/jpeg"/>""")
        append("""<Default Extension="jpeg" ContentType="image/jpeg"/>""")
        append("""<Default Extension="gif" ContentType="image/gif"/>""")
        append("""<Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>""")
        append("""<Override PartName="/ppt/slideMasters/slideMaster1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideMaster+xml"/>""")
        append("""<Override PartName="/ppt/slideLayouts/slideLayout1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideLayout+xml"/>""")
        append("""<Override PartName="/ppt/notesMasters/notesMaster1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.notesMaster+xml"/>""")
        append("""<Override PartName="/ppt/theme/theme1.xml" ContentType="application/vnd.openxmlformats-officedocument.theme+xml"/>""")
        append("""<Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>""")
        append("""<Override PartName="/docProps/app.xml" ContentType="application/vnd.openxmlformats-officedocument.extended-properties+xml"/>""")
        repeat(slideCount) { index ->
            append("""<Override PartName="/ppt/slides/slide${index + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>""")
            append("""<Override PartName="/ppt/notesSlides/notesSlide${index + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.notesSlide+xml"/>""")
        }
        deck.slides.forEachIndexed { slideIndex, slide ->
            slide.objects.filter { it.kind == SlideObjectKind.CHART }.forEachIndexed { chartIndex, _ ->
                append("""<Override PartName="/ppt/charts/chart${slideIndex + 1}_${chartIndex + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.drawingml.chart+xml"/>""")
            }
        }
        append("</Types>")
    }

    private fun rootRelationships() = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>
          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>
          <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties" Target="docProps/app.xml"/>
        </Relationships>
    """.trimIndent()

    private fun presentation(deck: PresentationDeck) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<p:presentation xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">""")
        append("""<p:sldMasterIdLst><p:sldMasterId id="2147483648" r:id="rId1"/></p:sldMasterIdLst>""")
        append("<p:sldIdLst>")
        deck.slides.forEachIndexed { index, _ ->
            append("""<p:sldId id="${256 + index}" r:id="rId${index + 2}"/>""")
        }
        append("</p:sldIdLst>")
        append("""<p:notesMasterIdLst><p:notesMasterId r:id="rId${deck.slides.size + 2}"/></p:notesMasterIdLst>""")
        append("""<p:sldSz cx="${deck.widthEmu}" cy="${deck.heightEmu}" type="screen16x9"/>""")
        append("""<p:notesSz cx="6858000" cy="9144000"/>""")
        append("""<p:defaultTextStyle><a:defPPr><a:defRPr lang="ar-SA"/></a:defPPr></p:defaultTextStyle>""")
        append("</p:presentation>")
    }

    private fun presentationRelationships(slideCount: Int) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="slideMasters/slideMaster1.xml"/>""")
        repeat(slideCount) { index ->
            append("""<Relationship Id="rId${index + 2}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide${index + 1}.xml"/>""")
        }
        append("""<Relationship Id="rId${slideCount + 2}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/notesMaster" Target="notesMasters/notesMaster1.xml"/>""")
        append("</Relationships>")
    }

    private fun slideMaster() = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <p:sldMaster xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
          <p:cSld><p:spTree>
            <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
            <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
          </p:spTree></p:cSld>
          <p:clrMap bg1="lt1" tx1="dk1" bg2="lt2" tx2="dk2" accent1="accent1" accent2="accent2" accent3="accent3" accent4="accent4" accent5="accent5" accent6="accent6" hlink="hlink" folHlink="folHlink"/>
          <p:sldLayoutIdLst><p:sldLayoutId id="1" r:id="rId1"/></p:sldLayoutIdLst>
          <p:txStyles><p:titleStyle/><p:bodyStyle/><p:otherStyle/></p:txStyles>
        </p:sldMaster>
    """.trimIndent()

    private fun masterRelationships() = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme" Target="../theme/theme1.xml"/>
        </Relationships>
    """.trimIndent()

    private fun slideLayout() = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <p:sldLayout xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" type="blank" preserve="1">
          <p:cSld name="Blank"><p:spTree>
            <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
            <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
          </p:spTree></p:cSld>
          <p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr>
        </p:sldLayout>
    """.trimIndent()

    private fun layoutRelationships() = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="../slideMasters/slideMaster1.xml"/>
        </Relationships>
    """.trimIndent()

    private fun theme(deck: PresentationDeck): String {
        val primary = rgb(deck.themePrimary)
        val secondary = rgb(deck.themeSecondary)
        return """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <a:theme xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" name="Academiyat">
          <a:themeElements>
            <a:clrScheme name="Academiyat">
              <a:dk1><a:srgbClr val="1F2937"/></a:dk1><a:lt1><a:srgbClr val="FFFFFF"/></a:lt1>
              <a:dk2><a:srgbClr val="334155"/></a:dk2><a:lt2><a:srgbClr val="F8FAFC"/></a:lt2>
              <a:accent1><a:srgbClr val="$primary"/></a:accent1><a:accent2><a:srgbClr val="$secondary"/></a:accent2>
              <a:accent3><a:srgbClr val="0EA5E9"/></a:accent3><a:accent4><a:srgbClr val="D97706"/></a:accent4>
              <a:accent5><a:srgbClr val="7C3AED"/></a:accent5><a:accent6><a:srgbClr val="DB2777"/></a:accent6>
              <a:hlink><a:srgbClr val="2563EB"/></a:hlink><a:folHlink><a:srgbClr val="7C3AED"/></a:folHlink>
            </a:clrScheme>
            <a:fontScheme name="Academiyat"><a:majorFont><a:latin typeface="Aptos Display"/><a:ea typeface=""/><a:cs typeface="Arial"/></a:majorFont><a:minorFont><a:latin typeface="Aptos"/><a:ea typeface=""/><a:cs typeface="Arial"/></a:minorFont></a:fontScheme>
            <a:fmtScheme name="Academiyat"><a:fillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:fillStyleLst><a:lnStyleLst><a:ln w="9525"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln></a:lnStyleLst><a:effectStyleLst><a:effectStyle><a:effectLst/></a:effectStyle></a:effectStyleLst><a:bgFillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:bgFillStyleLst></a:fmtScheme>
          </a:themeElements>
        </a:theme>
        """.trimIndent()
    }

    private fun slideXml(
        deck: PresentationDeck,
        slide: PresentationSlide,
        relationshipIds: Map<String, String>,
        chartRelationshipIds: Map<String, String>,
    ) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:cSld>""")
        append("""<p:bg><p:bgPr><a:solidFill><a:srgbClr val="${rgb(slide.backgroundColor)}"/></a:solidFill><a:effectLst/></p:bgPr></p:bg>""")
        append("<p:spTree>")
        append("""<p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>""")
        append("""<p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>""")
        val slideBackground = slide.backgroundImagePath.takeIf { it.isNotBlank() }
        if (slideBackground != null && relationshipIds["__background__"] != null) {
            append(pictureXml(
                2, "خلفية الشريحة", relationshipIds.getValue("__background__"),
                0, 0, 10_000, 10_000, deck.widthEmu, deck.heightEmu,
            ))
        }
        slide.objects.sortedBy { it.zOrder }.forEachIndexed { index, item ->
            val id = index + 3
            when (item.kind) {
                SlideObjectKind.IMAGE -> {
                    val rel = relationshipIds[item.id]
                    if (rel != null) {
                        append(pictureXml(id, item.text.ifBlank { "صورة" }, rel, item.x, item.y, item.width, item.height, deck.widthEmu, deck.heightEmu, item.cropLeft, item.cropTop, item.cropRight, item.cropBottom))
                    }
                }
                SlideObjectKind.TABLE -> append(tableXml(id, item, deck.widthEmu, deck.heightEmu))
                SlideObjectKind.CHART -> chartRelationshipIds[item.id]?.let { rel -> append(chartFrameXml(id, item, rel, deck.widthEmu, deck.heightEmu)) }
                else -> append(shapeXml(id, item, deck.widthEmu, deck.heightEmu))
            }
        }
        append("</p:spTree></p:cSld>")
        append("<p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr>")
        when (slide.transition) {
            SlideTransition.NONE -> Unit
            SlideTransition.FADE -> append("""<p:transition spd="med"><p:fade/></p:transition>""")
            SlideTransition.PUSH -> append("""<p:transition spd="med"><p:push dir="l"/></p:transition>""")
            SlideTransition.WIPE -> append("""<p:transition spd="med"><p:wipe dir="l"/></p:transition>""")
            SlideTransition.ZOOM -> append("""<p:transition spd="med"><p:zoom dir="in"/></p:transition>""")
        }
        append("</p:sld>")
    }

    private fun chartFrameXml(
        id: Int,
        item: SlideObject,
        relationshipId: String,
        widthEmu: Long,
        heightEmu: Long,
    ): String {
        val x = item.x * widthEmu / 10_000L
        val y = item.y * heightEmu / 10_000L
        val width = item.width * widthEmu / 10_000L
        val height = item.height * heightEmu / 10_000L
        return """<p:graphicFrame><p:nvGraphicFramePr><p:cNvPr id="$id" name="${xml(item.text.ifBlank { "رسم بياني" })}"/><p:cNvGraphicFramePr/><p:nvPr/></p:nvGraphicFramePr><p:xfrm><a:off x="$x" y="$y"/><a:ext cx="$width" cy="$height"/></p:xfrm><a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/chart"><c:chart xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" r:id="$relationshipId"/></a:graphicData></a:graphic></p:graphicFrame>"""
    }

    private fun chartXml(item: SlideObject): String {
        val labels = item.chartLabels.take(40).ifEmpty { listOf("الفئة 1", "الفئة 2", "الفئة 3") }
        val values = item.chartValues.take(40).ifEmpty { listOf(3f, 5f, 4f) }
        val count = minOf(labels.size, values.size).coerceAtLeast(1)
        val safeLabels = labels.take(count)
        val safeValues = values.take(count).map { if (it.isFinite()) it.coerceIn(-1_000_000f, 1_000_000f) else 0f }
        val categoryCache = buildString {
            append("""<c:strCache><c:ptCount val="$count"/>""")
            safeLabels.forEachIndexed { index, label -> append("""<c:pt idx="$index"><c:v>${xml(label)}</c:v></c:pt>""") }
            append("</c:strCache>")
        }
        val valueCache = buildString {
            append("""<c:numCache><c:formatCode>General</c:formatCode><c:ptCount val="$count"/>""")
            safeValues.forEachIndexed { index, value -> append("""<c:pt idx="$index"><c:v>$value</c:v></c:pt>""") }
            append("</c:numCache>")
        }
        val series = """<c:ser><c:idx val="0"/><c:order val="0"/><c:tx><c:v>Series 1</c:v></c:tx><c:cat><c:strRef><c:f>Sheet1!\$A\$2:\$A\${count + 1}</c:f>$categoryCache</c:strRef></c:cat><c:val><c:numRef><c:f>Sheet1!\$B\$2:\$B\${count + 1}</c:f>$valueCache</c:numRef></c:val></c:ser>"""
        val plot = if (item.chartType == "line") {
            """<c:lineChart><c:grouping val="standard"/>$series<c:marker val="1"/><c:smooth val="0"/><c:axId val="1111"/><c:axId val="1112"/></c:lineChart>"""
        } else {
            """<c:barChart><c:barDir val="col"/><c:grouping val="clustered"/><c:varyColors val="0"/>$series<c:gapWidth val="150"/><c:overlap val="0"/><c:axId val="1111"/><c:axId val="1112"/></c:barChart>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><c:chartSpace xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"><c:lang val="ar-SA"/><c:chart><c:title><c:tx><c:rich><a:bodyPr/><a:lstStyle/><a:p><a:r><a:rPr lang="ar-SA" sz="1400"/><a:t>${xml(item.text.ifBlank { "الرسم البياني" })}</a:t></a:r></a:p></c:rich></c:tx><c:overlay val="0"/></c:title><c:plotArea><c:layout/>$plot<c:catAx><c:axId val="1111"/><c:scaling><c:orientation val="minMax"/></c:scaling><c:delete val="0"/><c:axPos val="b"/><c:tickLblPos val="nextTo"/><c:crossAx val="1112"/><c:crosses val="autoZero"/><c:auto val="1"/><c:lblAlgn val="ctr"/><c:lblOffset val="100"/></c:catAx><c:valAx><c:axId val="1112"/><c:scaling><c:orientation val="minMax"/></c:scaling><c:delete val="0"/><c:axPos val="l"/><c:majorGridlines/><c:numFmt formatCode="General" sourceLinked="1"/><c:tickLblPos val="nextTo"/><c:crossAx val="1111"/><c:crosses val="autoZero"/><c:crossBetween val="between"/></c:valAx></c:plotArea><c:legend><c:legendPos val="b"/><c:layout/></c:legend><c:plotVisOnly val="1"/><c:dispBlanksAs val="gap"/><c:showDLblsOverMax val="0"/></c:chart></c:chartSpace>"""
    }

    private fun tableXml(id: Int, item: SlideObject, widthEmu: Long, heightEmu: Long): String {
        val rows = item.tableCells.take(40).map { it.take(16) }.filter { it.isNotEmpty() }
            .ifEmpty { listOf(listOf("العنوان", "القيمة"), listOf("العنصر 1", "البيانات")) }
        val columnCount = rows.maxOfOrNull { it.size }?.coerceIn(1, 16) ?: 1
        val x = item.x * widthEmu / 10_000L
        val y = item.y * heightEmu / 10_000L
        val width = item.width * widthEmu / 10_000L
        val height = item.height * heightEmu / 10_000L
        val columnWidth = (width / columnCount).coerceAtLeast(1L)
        val rowHeight = (height / rows.size).coerceAtLeast(1L)
        return buildString {
            append("""<p:graphicFrame><p:nvGraphicFramePr><p:cNvPr id="$id" name="جدول"/><p:cNvGraphicFramePr/><p:nvPr/></p:nvGraphicFramePr>""")
            append("""<p:xfrm><a:off x="$x" y="$y"/><a:ext cx="$width" cy="$height"/></p:xfrm>""")
            append("""<a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/table"><a:tbl>""")
            append("""<a:tblPr firstRow="1" bandRow="1"><a:tableStyleId>{5C22544A-7EE6-4342-B048-85BDC9FD1C3A}</a:tableStyleId></a:tblPr>""")
            append("<a:tblGrid>")
            repeat(columnCount) { append("""<a:gridCol w="$columnWidth"/>""") }
            append("</a:tblGrid>")
            rows.forEach { row ->
                append("""<a:tr h="$rowHeight">""")
                repeat(columnCount) { column ->
                    val cellText = row.getOrNull(column).orEmpty()
                    append("""<a:tc><a:txBody><a:bodyPr/><a:lstStyle/><a:p><a:pPr algn="ctr"/><a:r><a:rPr lang="ar-SA" sz="1200"><a:solidFill><a:srgbClr val="1F2937"/></a:solidFill></a:rPr><a:t xml:space="preserve">${xml(cellText)}</a:t></a:r><a:endParaRPr lang="ar-SA" sz="1200"/></a:p></a:txBody><a:tcPr marL="45720" marR="45720" marT="22860" marB="22860"><a:solidFill><a:srgbClr val="FFFFFF"/></a:solidFill><a:lnL w="9525"><a:solidFill><a:srgbClr val="CBD5E1"/></a:solidFill></a:lnL><a:lnR w="9525"><a:solidFill><a:srgbClr val="CBD5E1"/></a:solidFill></a:lnR><a:lnT w="9525"><a:solidFill><a:srgbClr val="CBD5E1"/></a:solidFill></a:lnT><a:lnB w="9525"><a:solidFill><a:srgbClr val="CBD5E1"/></a:solidFill></a:lnB></a:tcPr></a:tc>""")
                }
                append("</a:tr>")
            }
            append("</a:tbl></a:graphicData></a:graphic></p:graphicFrame>")
        }
    }

    private fun shapeXml(id: Int, item: SlideObject, widthEmu: Long, heightEmu: Long): String {
        val geometry = when (item.kind) {
            SlideObjectKind.ELLIPSE -> "ellipse"
            SlideObjectKind.LINE -> "line"
            else -> "rect"
        }
        val x = item.x * widthEmu / 10_000L
        val y = item.y * heightEmu / 10_000L
        val w = item.width * widthEmu / 10_000L
        val h = item.height * heightEmu / 10_000L
        val fill = if (item.fillColor ushr 24 == 0L) "<a:noFill/>" else "<a:solidFill><a:srgbClr val=\"${rgb(item.fillColor)}\"/></a:solidFill>"
        val line = if (item.lineWidthPt <= 0f) "<a:ln><a:noFill/></a:ln>" else
            """<a:ln w="${(item.lineWidthPt * 12700f).toInt().coerceAtLeast(1)}"><a:solidFill><a:srgbClr val="${rgb(item.lineColor)}"/></a:solidFill></a:ln>"""
        val textBody = if (item.text.isBlank()) "" else textBodyXml(item)
        return """<p:sp><p:nvSpPr><p:cNvPr id="$id" name="${xml(item.text.take(80).ifBlank { item.kind.labelAr })}"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr><p:spPr><a:xfrm><a:off x="$x" y="$y"/><a:ext cx="$w" cy="$h"/></a:xfrm><a:prstGeom prst="$geometry"><a:avLst/></a:prstGeom>$fill$line</p:spPr>$textBody</p:sp>"""
    }

    private fun textBodyXml(item: SlideObject): String {
        val align = when (item.align) { "center" -> "ctr"; "right" -> "r"; else -> "l" }
        val size = (item.fontSizePt * 100f).toInt().coerceIn(600, 12000)
        val b = if (item.bold) """ b="1"""" else ""
        val i = if (item.italic) """ i="1"""" else ""
        val u = if (item.underline) """ u="sng"""" else ""
        val paragraphs = item.text.replace("\r", "").split("\n").joinToString("") { line ->
            """<a:p><a:pPr algn="$align"/><a:r><a:rPr lang="ar-SA" sz="$size"$b$i$u dirty="0"><a:solidFill><a:srgbClr val="${rgb(item.textColor)}"/></a:solidFill><a:latin typeface="${xml(item.fontFamily)}"/><a:cs typeface="Arial"/></a:rPr><a:t xml:space="preserve">${xml(line)}</a:t></a:r><a:endParaRPr lang="ar-SA" sz="$size"/></a:p>"""
        }
        return """<p:txBody><a:bodyPr wrap="square" lIns="91440" tIns="45720" rIns="91440" bIns="45720" anchor="ctr"/><a:lstStyle/>$paragraphs</p:txBody>"""
    }

    private fun pictureXml(
        id: Int, name: String, relationshipId: String,
        nx: Int, ny: Int, nw: Int, nh: Int,
        widthEmu: Long, heightEmu: Long,
        cropLeft: Int = 0, cropTop: Int = 0, cropRight: Int = 0, cropBottom: Int = 0,
    ): String {
        val x = nx * widthEmu / 10_000L
        val y = ny * heightEmu / 10_000L
        val w = nw * widthEmu / 10_000L
        val h = nh * heightEmu / 10_000L
        val crop = if (cropLeft + cropRight + cropTop + cropBottom > 0) {
            """<a:srcRect l="${cropLeft.coerceIn(0, 90) * 1000}" t="${cropTop.coerceIn(0, 90) * 1000}" r="${cropRight.coerceIn(0, 90) * 1000}" b="${cropBottom.coerceIn(0, 90) * 1000}"/>"""
        } else ""
        return """<p:pic><p:nvPicPr><p:cNvPr id="$id" name="${xml(name)}"/><p:cNvPicPr><a:picLocks noChangeAspect="1"/></p:cNvPicPr><p:nvPr/></p:nvPicPr><p:blipFill><a:blip r:embed="$relationshipId"/>$crop<a:stretch><a:fillRect/></a:stretch></p:blipFill><p:spPr><a:xfrm><a:off x="$x" y="$y"/><a:ext cx="$w" cy="$h"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr></p:pic>"""
    }


    private fun notesMaster() = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <p:notesMaster xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
          <p:cSld><p:spTree>
            <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
            <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
          </p:spTree></p:cSld>
          <p:clrMap bg1="lt1" tx1="dk1" bg2="lt2" tx2="dk2" accent1="accent1" accent2="accent2" accent3="accent3" accent4="accent4" accent5="accent5" accent6="accent6" hlink="hlink" folHlink="folHlink"/>
          <p:notesStyle/>
        </p:notesMaster>
    """.trimIndent()

    private fun notesMasterRelationships() = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme" Target="../theme/theme1.xml"/>
        </Relationships>
    """.trimIndent()

    private fun notesSlide(slide: PresentationSlide) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<p:notes xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"><p:cSld><p:spTree>""")
        append("""<p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr><p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>""")
        append("""<p:sp><p:nvSpPr><p:cNvPr id="2" name="Notes Placeholder"/><p:cNvSpPr txBox="1"/><p:nvPr><p:ph type="body" idx="1"/></p:nvPr></p:nvSpPr><p:spPr><a:xfrm><a:off x="914400" y="914400"/><a:ext cx="6858000" cy="4572000"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr>""")
        append("""<p:txBody><a:bodyPr/><a:lstStyle/><a:p><a:r><a:rPr lang="ar-SA" sz="1800"/><a:t xml:space="preserve">""")
        append(xml(slide.notes))
        append("""</a:t></a:r><a:endParaRPr lang="ar-SA"/></a:p></p:txBody></p:sp></p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:notes>""")
    }

    private fun notesSlideRelationships(slideNumber: Int) = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="../slides/slide$slideNumber.xml"/>
          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/notesMaster" Target="../notesMasters/notesMaster1.xml"/>
        </Relationships>
    """.trimIndent()

    private fun slideRelationships(
        slideNumber: Int,
        ids: Map<String, String>,
        images: Map<String, File>,
        charts: Map<String, String>,
    ) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>""")
        images.forEach { (relId, image) ->
            val mediaName = "image_${slideNumber}_${relId}_${image.nameWithoutExtension}.${safeImageExtension(image)}"
            append("""<Relationship Id="$relId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="../media/$mediaName"/>""")
        }
        var chartIndex = 0
        charts.forEach { (relId, partName) ->
            chartIndex++
            append("""<Relationship Id="$relId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/chart" Target="../charts/$partName"/>""")
        }
        val notesRelationshipId = "rId${ids.size + charts.size + 2}"
        append("""<Relationship Id="$notesRelationshipId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/notesSlide" Target="../notesSlides/notesSlide$slideNumber.xml"/>""")
        append("</Relationships>")
    }

    private fun safeImageExtension(file: File): String = when (file.extension.lowercase()) {
        "jpeg", "jpg" -> "jpg"
        "png" -> "png"
        "gif" -> "gif"
        else -> "png"
    }

    private fun rgb(color: Long): String =
        (color and 0xFFFFFFL).toString(16).uppercase().padStart(6, '0')

    private fun xml(value: String): String = value
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&apos;")

    private fun appProperties(deck: PresentationDeck) = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Properties xmlns="http://schemas.openxmlformats.org/officeDocument/2006/extended-properties" xmlns:vt="http://schemas.openxmlformats.org/officeDocument/2006/docPropsVTypes">
          <Application>Academiyat Studio</Application><PresentationFormat>On-screen Show (16:9)</PresentationFormat><Slides>${deck.slides.size}</Slides>
        </Properties>
    """.trimIndent()

    private fun coreProperties(deck: PresentationDeck) = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:dcterms="http://purl.org/dc/terms/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
          <dc:title>${xml(deck.title)}</dc:title><dc:creator>${xml(deck.author)}</dc:creator><cp:lastModifiedBy>Academiyat Studio</cp:lastModifiedBy>
          <dcterms:created xsi:type="dcterms:W3CDTF">2026-12-30T00:00:00Z</dcterms:created>
        </cp:coreProperties>
    """.trimIndent()
}
