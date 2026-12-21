package com.example.education

import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Creates offline media files from education-track specifications.
 * Outputs are deterministic teaching templates, not expert-validated scientific media.
 */
object EducationMediaGenerator {
    data class Summary(
        val archive: File,
        val tracks: Int,
        val drawings: Int,
        val models3d: Int,
        val animations: Int,
        val simulations: Int,
        val totalFiles: Int,
    )

    private data class Counts(
        var tracks: Int = 0,
        var drawings: Int = 0,
        var models: Int = 0,
        var animations: Int = 0,
        var simulations: Int = 0,
    ) {
        val total: Int get() = drawings + models + animations + simulations
    }

    fun generateTrackArchive(track: EducationDomainTrack, output: File): Summary {
        val counts = Counts()
        prepareOutput(output)
        ZipOutputStream(BufferedOutputStream(FileOutputStream(output))).use { zip ->
            zip.setLevel(Deflater.BEST_SPEED)
            writeTrack(zip, track, counts)
            counts.tracks = 1
            writeManifest(zip, counts, "single-track")
        }
        return summary(output, counts)
    }

    /** Streams the full 10,000-track catalog into one compressed archive. */
    suspend fun generateLibraryArchive(
        repository: EducationDomainRepository,
        output: File,
        onProgress: (completedTracks: Int, totalTracks: Int, currentTrackId: String) -> Unit = { _, _, _ -> },
    ): Summary = withContext(Dispatchers.IO) {
        val catalog = repository.loadCatalog()
        val counts = Counts()
        prepareOutput(output)
        try {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(output))).use { zip ->
                zip.setLevel(Deflater.BEST_SPEED)
                for (family in catalog.families) {
                    currentCoroutineContext().ensureActive()
                    val tracks = repository.loadFamily(family.id)
                    for (track in tracks) {
                        currentCoroutineContext().ensureActive()
                        writeTrack(zip, track, counts)
                        counts.tracks += 1
                        if (counts.tracks % 10 == 0 || counts.tracks == catalog.totalRecords) {
                            onProgress(counts.tracks, catalog.totalRecords, track.id)
                        }
                    }
                    repository.clearCache()
                }
                writeManifest(zip, counts, "full-catalog")
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            output.delete()
            throw cancelled
        } catch (error: Exception) {
            output.delete()
            throw error
        }
        summary(output, counts)
    }

    private fun prepareOutput(output: File) {
        output.parentFile?.let { parent ->
            require(parent.exists() || parent.mkdirs()) { "Cannot create output directory: " + parent }
        }
        if (output.exists()) require(output.delete()) { "Cannot replace existing archive: " + output }
    }

    private fun summary(output: File, counts: Counts) = Summary(
        archive = output,
        tracks = counts.tracks,
        drawings = counts.drawings,
        models3d = counts.models,
        animations = counts.animations,
        simulations = counts.simulations,
        totalFiles = counts.total,
    )

    private fun writeTrack(zip: ZipOutputStream, track: EducationDomainTrack, counts: Counts) {
        val root = safe(track.familyId) + "/" + safe(track.id) + "/"
        track.drawingSpecs.forEachIndexed { index, spec ->
            val id = safe(spec.optString("id").ifBlank { "drawing-" + (index + 1) })
            writeText(zip, root + "drawings/" + id + ".svg", drawingSvg(track, spec))
            counts.drawings += 1
        }
        track.threeDSpecs.forEachIndexed { index, spec ->
            val id = safe(spec.optString("id").ifBlank { spec.optString("type", "model") + "-" + (index + 1) })
            writeBytes(zip, root + "models-3d/" + id + ".glb", cubeGlb(track, spec))
            counts.models += 1
        }
        track.animationSpecs.forEachIndexed { index, spec ->
            val id = safe(spec.optString("id").ifBlank { spec.optString("type", "animation") + "-" + (index + 1) })
            writeText(zip, root + "animations/" + id + ".html", animationHtml(track, spec))
            counts.animations += 1
        }
        track.simulationSpecs.forEachIndexed { index, spec ->
            val id = safe(spec.optString("id").ifBlank { spec.optString("type", "simulation") + "-" + (index + 1) })
            writeText(zip, root + "simulations/" + id + ".html", simulationHtml(track, spec))
            counts.simulations += 1
        }
    }

    private fun writeManifest(zip: ZipOutputStream, counts: Counts, scope: String) {
        val manifest = JSONObject()
            .put("schemaVersion", "1.0")
            .put("generator", "Scrip 2026 Offline Education Media Generator")
            .put("generationMode", "deterministic-template")
            .put("scope", scope)
            .put("tracks", counts.tracks)
            .put("drawingsSvg", counts.drawings)
            .put("models3dGlb", counts.models)
            .put("animationsHtml", counts.animations)
            .put("simulationsHtml", counts.simulations)
            .put("totalMediaFiles", counts.total)
            .put("reviewNotice", "Illustrative educational templates only. Not clinically, technically, or operationally validated.")
        writeText(zip, "manifest.json", manifest.toString(2))
    }

    private fun drawingSvg(track: EducationDomainTrack, spec: JSONObject): String {
        val title = xml(spec.optString("titleAr").ifBlank { track.titleAr })
        val brief = xml(spec.optString("briefAr").ifBlank { track.subjectAreaAr })
        val subject = xml(track.subjectAreaAr)
        val focus = xml(track.competencyFocusAr)
        val objective1 = xml(track.learningObjectivesAr.getOrNull(0) ?: track.titleAr)
        val objective2 = xml(track.learningObjectivesAr.getOrNull(1) ?: track.subjectAreaAr)
        val objective3 = xml(track.learningObjectivesAr.getOrNull(2) ?: track.competencyFocusAr)
        val body = when (spec.optString("type")) {
            "process-flow", "step-sequence" -> listOf(
                "<path d=\"M190 350 H1080\" stroke=\"#3566A8\" stroke-width=\"5\" stroke-dasharray=\"10 9\" fill=\"none\"/>",
                card(170, 245, 270, 210, "01", objective1),
                card(505, 245, 270, 210, "02", objective2),
                card(840, 245, 270, 210, "03", objective3),
            ).joinToString("\n")
            "concept-map" -> listOf(
                "<path d=\"M640 345 L330 205 M640 345 L950 205 M640 345 L330 535 M640 345 L950 535\" stroke=\"#6B83AE\" stroke-width=\"5\" fill=\"none\"/>",
                node(640, 345, 235, 145, subject),
                node(330, 205, 200, 112, focus),
                node(950, 205, 200, 112, "المفاهيم"),
                node(330, 535, 200, 112, "التطبيق"),
                node(950, 535, 200, 112, "التقييم"),
            ).joinToString("\n")
            "comparison-chart" -> listOf(
                card(150, 235, 450, 300, "المفهوم", objective1),
                card(680, 235, 450, 300, "التطبيق", objective2),
                "<path d=\"M640 245 V540\" stroke=\"#91A2BE\" stroke-width=\"4\" stroke-dasharray=\"9 9\"/>",
            ).joinToString("\n")
            "cross-section" -> listOf(
                "<circle cx=\"640\" cy=\"385\" r=\"220\" fill=\"#E8EFF9\" stroke=\"#456DA9\" stroke-width=\"8\"/>",
                "<circle cx=\"640\" cy=\"385\" r=\"165\" fill=\"#C9DDF4\" stroke=\"#456DA9\" stroke-width=\"6\"/>",
                "<circle cx=\"640\" cy=\"385\" r=\"108\" fill=\"#A9C6E8\" stroke=\"#456DA9\" stroke-width=\"6\"/>",
                "<circle cx=\"640\" cy=\"385\" r=\"48\" fill=\"#648BBE\"/>",
                "<path d=\"M795 235 L1030 130 H1160\" stroke=\"#304F7E\" stroke-width=\"4\" fill=\"none\"/>",
                "<text x=\"1150\" y=\"115\" text-anchor=\"end\" class=\"label\">طبقة خارجية</text>",
                "<path d=\"M760 385 H1090\" stroke=\"#304F7E\" stroke-width=\"4\"/>",
                "<text x=\"1150\" y=\"375\" text-anchor=\"end\" class=\"label\">بنية داخلية</text>",
                card(115, 520, 350, 115, "ملاحظة", "مقطع توضيحي عام يحتاج إلى تخصيص علمي"),
            ).joinToString("\n")
            "worked-example" -> listOf(
                card(165, 220, 950, 160, "المعطيات", objective1),
                card(165, 405, 950, 110, "خطوة التحليل", objective2),
                card(165, 540, 950, 110, "النتيجة والتفسير", objective3),
            ).joinToString("\n")
            else -> listOf(
                card(150, 230, 440, 190, "الفكرة الأساسية", objective1),
                card(690, 230, 440, 190, "المفهوم المرتبط", objective2),
                card(420, 465, 440, 155, "التطبيق والتقييم", objective3),
            ).joinToString("\n")
        }
        return """
            <svg xmlns="http://www.w3.org/2000/svg" width="1280" height="720" viewBox="0 0 1280 720" role="img" aria-label="$title">
              <defs><linearGradient id="bg" x1="0" y1="0" x2="1" y2="1"><stop stop-color="#F7FAFF"/><stop offset="1" stop-color="#E9F0FA"/></linearGradient></defs>
              <style>
                text{font-family:Arial,'Noto Sans Arabic',sans-serif;fill:#21324D}
                .title{font-size:34px;font-weight:700}.subtitle{font-size:20px;fill:#5B6E8A}
                .label{font-size:23px;font-weight:700}.small{font-size:17px;fill:#536781}
                .node{fill:#fff;stroke:#5477A8;stroke-width:4}
              </style>
              <rect width="1280" height="720" rx="28" fill="url(#bg)"/>
              <text x="640" y="65" text-anchor="middle" class="title" direction="rtl">$title</text>
              <text x="640" y="105" text-anchor="middle" class="subtitle" direction="rtl">$subject — $focus</text>
              $body
              <rect x="34" y="665" width="1212" height="2" fill="#CBD6E6"/>
              <text x="640" y="698" text-anchor="middle" class="small" direction="rtl">رسم تعليمي مولّد آلياً • $brief • راجع الدقة العلمية قبل الاستخدام</text>
            </svg>
        """.trimIndent()
    }

    private fun card(x: Int, y: Int, width: Int, height: Int, heading: String, body: String): String {
        return "<rect x=\"" + x + "\" y=\"" + y + "\" width=\"" + width + "\" height=\"" + height +
            "\" rx=\"24\" fill=\"#FFFFFF\" stroke=\"#9CB2D1\" stroke-width=\"3\"/>" +
            "<text x=\"" + (x + width / 2) + "\" y=\"" + (y + 48) +
            "\" text-anchor=\"middle\" class=\"label\" direction=\"rtl\">" + xml(heading) + "</text>" +
            "<foreignObject x=\"" + (x + 22) + "\" y=\"" + (y + 68) +
            "\" width=\"" + (width - 44) + "\" height=\"" + (height - 82) +
            "\"><div xmlns=\"http://www.w3.org/1999/xhtml\" style=\"font:19px Arial,sans-serif;color:#405675;text-align:center;direction:rtl;overflow-wrap:anywhere\">" +
            xml(body) + "</div></foreignObject>"
    }

    private fun node(cx: Int, cy: Int, rx: Int, ry: Int, label: String): String {
        return "<ellipse cx=\"" + cx + "\" cy=\"" + cy + "\" rx=\"" + rx + "\" ry=\"" + ry + "\" class=\"node\"/>" +
            "<text x=\"" + cx + "\" y=\"" + cy + "\" text-anchor=\"middle\" dominant-baseline=\"middle\" class=\"label\" direction=\"rtl\">" +
            xml(label) + "</text>"
    }

    /** Emits a valid glTF 2.0 GLB with a reusable primitive mesh. It is intentionally generic. */
    private fun cubeGlb(track: EducationDomainTrack, spec: JSONObject): ByteArray {
        val vertices = floatArrayOf(
            -0.5f,-0.5f,-0.5f, 0.5f,-0.5f,-0.5f,
            0.5f,0.5f,-0.5f, -0.5f,0.5f,-0.5f,
            -0.5f,-0.5f,0.5f, 0.5f,-0.5f,0.5f,
            0.5f,0.5f,0.5f, -0.5f,0.5f,0.5f,
        )
        val indices = shortArrayOf(
            0,2,1, 0,3,2, 4,5,6, 4,6,7,
            0,1,5, 0,5,4, 2,3,7, 2,7,6,
            0,4,7, 0,7,3, 1,2,6, 1,6,5,
        )
        val raw = ByteBuffer.allocate(vertices.size * 4 + indices.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        vertices.forEach { raw.putFloat(it) }
        indices.forEach { raw.putShort(it) }
        val binary = raw.array()
        val paddedBinary = padBytes(binary, 0)
        val positionView = JSONObject().put("buffer", 0).put("byteOffset", 0).put("byteLength", vertices.size * 4).put("target", 34962)
        val indexView = JSONObject().put("buffer", 0).put("byteOffset", vertices.size * 4).put("byteLength", indices.size * 2).put("target", 34963)
        val positionAccessor = JSONObject()
            .put("bufferView", 0).put("componentType", 5126).put("count", 8).put("type", "VEC3")
            .put("min", JSONArray().put(-0.5).put(-0.5).put(-0.5))
            .put("max", JSONArray().put(0.5).put(0.5).put(0.5))
        val indexAccessor = JSONObject().put("bufferView", 1).put("componentType", 5123).put("count", indices.size).put("type", "SCALAR")
        val material = JSONObject().put("name", "Illustrative educational material").put(
            "pbrMetallicRoughness",
            JSONObject().put("baseColorFactor", JSONArray().put(0.26).put(0.48).put(0.78).put(1.0))
                .put("metallicFactor", 0.05).put("roughnessFactor", 0.72),
        )
        val primitive = JSONObject().put("attributes", JSONObject().put("POSITION", 0)).put("indices", 1).put("material", 0).put("mode", 4)
        val mesh = JSONObject().put("name", track.subjectAreaEn + " illustrative primitive").put("primitives", JSONArray().put(primitive))
        val nodeName = track.titleEn + " — " + spec.optString("type")
        val gltf = JSONObject()
            .put("asset", JSONObject().put("version", "2.0").put("generator", "Scrip 2026 deterministic media generator"))
            .put("scene", 0)
            .put("scenes", JSONArray().put(JSONObject().put("nodes", JSONArray().put(0))))
            .put("nodes", JSONArray().put(JSONObject().put("mesh", 0).put("name", nodeName)))
            .put("meshes", JSONArray().put(mesh))
            .put("materials", JSONArray().put(material))
            .put("buffers", JSONArray().put(JSONObject().put("byteLength", binary.size)))
            .put("bufferViews", JSONArray().put(positionView).put(indexView))
            .put("accessors", JSONArray().put(positionAccessor).put(indexAccessor))
        val jsonBytes = padBytes(gltf.toString().toByteArray(Charsets.UTF_8), 0x20)
        val output = ByteArrayOutputStream()
        val data = DataOutputStream(output)
        data.writeIntLE(0x46546C67)
        data.writeIntLE(2)
        data.writeIntLE(12 + 8 + jsonBytes.size + 8 + paddedBinary.size)
        data.writeIntLE(jsonBytes.size)
        data.writeIntLE(0x4E4F534A)
        data.write(jsonBytes)
        data.writeIntLE(paddedBinary.size)
        data.writeIntLE(0x004E4942)
        data.write(paddedBinary)
        data.flush()
        return output.toByteArray()
    }

    private fun animationHtml(track: EducationDomainTrack, spec: JSONObject): String {
        val sequence = spec.optJSONArray("sequence") ?: JSONArray()
        val steps = JSONArray()
        for (i in 0 until sequence.length()) steps.put(sequence.optString(i))
        if (steps.length() == 0) steps.put("المقدمة").put("الفكرة الرئيسية").put("الشرح").put("المراجعة")
        val title = html(track.titleAr + " — " + spec.optString("type"))
        val duration = spec.optInt("durationSeconds", 20).coerceIn(5, 180)
        return """
          <!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
          <title>$title</title>
          <style>
            *{box-sizing:border-box}body{margin:0;background:#eef3fb;color:#20324d;font-family:Arial,sans-serif;padding:24px}
            main{max-width:900px;margin:auto;background:white;border-radius:24px;padding:28px;box-shadow:0 12px 40px #1b35551a}
            h1{font-size:26px}.stage{height:260px;border-radius:18px;background:linear-gradient(135deg,#dfeafa,#f8fbff);display:grid;place-items:center;position:relative;overflow:hidden}
            .orb{width:92px;height:92px;border-radius:50%;background:#4b79b7;box-shadow:0 0 0 20px #4b79b71c;animation:pulse 2s infinite alternate}
            @keyframes pulse{to{transform:scale(1.55);background:#75a3db}}
            .caption{font-size:24px;font-weight:bold;text-align:center;margin:22px}.bar{height:9px;background:#e1e8f2;border-radius:9px;overflow:hidden}.fill{height:100%;width:0;background:#4777b8;transition:width .2s}
            .controls{display:flex;gap:10px;flex-wrap:wrap;margin-top:18px}button{border:0;border-radius:12px;padding:12px 18px;background:#315f9b;color:white;font-size:16px}
            .notice{color:#64748b;font-size:13px;margin-top:22px;line-height:1.7}
          </style><main><h1>$title</h1><div class="stage"><div class="orb"></div></div>
          <div id="caption" class="caption">اضغط تشغيل لبدء الشرح المرئي</div><div class="bar"><div id="fill" class="fill"></div></div>
          <div class="controls"><button onclick="play()">تشغيل</button><button onclick="pause()">إيقاف مؤقت</button><button onclick="reset()">إعادة</button></div>
          <p class="notice">مدة الخطة: $duration ثانية. هذا مشهد حركي توضيحي مولّد من مواصفات المسار، ويمكن استبدال القالب بمحتوى متخصص قبل النشر.</p></main>
          <script>
            const steps=$steps;let current=0,timer=null;
            function show(){document.getElementById('caption').textContent=steps[current]||steps[steps.length-1];document.getElementById('fill').style.width=((current+1)/steps.length*100)+'%';}
            function play(){if(timer)return;show();timer=setInterval(()=>{current++;if(current>=steps.length){pause();current=steps.length-1;}show();},Math.max(1200,$duration*1000/steps.length));}
            function pause(){if(timer){clearInterval(timer);timer=null;}}
            function reset(){pause();current=0;show();}
          </script></html>
        """.trimIndent().replace("$steps", steps.toString()).replace("$duration", duration.toString())
    }

    private fun simulationHtml(track: EducationDomainTrack, spec: JSONObject): String {
        val title = html(track.titleAr + " — " + spec.optString("type"))
        val purpose = html(spec.optString("purposeAr").ifBlank { track.subjectAreaAr })
        val controls = spec.optJSONArray("controls") ?: JSONArray()
        val controlLabels = (0 until controls.length()).joinToString("، ") { controls.optString(it) }
        return """
          <!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
          <title>$title</title><style>
            *{box-sizing:border-box}body{margin:0;padding:22px;background:#eef3fb;color:#20324d;font-family:Arial,sans-serif}
            main{max-width:900px;margin:auto;background:#fff;border-radius:22px;padding:26px;box-shadow:0 12px 40px #1b35551a}
            .panel{padding:20px;border-radius:16px;background:#f3f7fc;margin:18px 0}input{width:100%;accent-color:#315f9b}
            button{border:0;border-radius:12px;padding:12px 18px;background:#315f9b;color:white;font-size:16px;margin:6px}
            output{font-size:30px;font-weight:bold;color:#315f9b}.note{color:#64748b;font-size:13px;line-height:1.7}
          </style><main><h1>$title</h1><p>$purpose</p>
          <section class="panel"><label for="level">غيّر قيمة المتغير التعليمي</label><input id="level" type="range" min="0" max="100" value="50" oninput="update()">
          <p>القيمة الحالية: <output id="value">50</output></p><p id="feedback">حرّك المؤشر لملاحظة التغيير.</p></section>
          <button onclick="update()">تطبيق القيمة</button><button onclick="resetLab()">إعادة الضبط</button>
          <p class="note">عناصر التحكم المذكورة في المواصفة: $controlLabels</p>
          <p class="note">محاكاة تعليمية مبسطة مولّدة آلياً. لا تستخدم نتائجها لاتخاذ قرارات طبية أو هندسية أو تشغيلية في العالم الحقيقي.</p></main>
          <script>
            function update(){const v=Number(document.getElementById('level').value);document.getElementById('value').textContent=v;
              document.getElementById('feedback').textContent=v<35?'قيمة منخفضة: راقب أثر تقليل المتغير.':v>70?'قيمة مرتفعة: راقب أثر زيادة المتغير.':'قيمة متوسطة: قارن النتيجة بالحالتين.';}
            function resetLab(){document.getElementById('level').value=50;update();}update();
          </script></html>
        """.trimIndent().replace("$controlLabels", html(controlLabels))
    }

    private fun writeText(zip: ZipOutputStream, path: String, content: String) =
        writeBytes(zip, path, content.toByteArray(Charsets.UTF_8))

    private fun writeBytes(zip: ZipOutputStream, path: String, content: ByteArray) {
        val entry = ZipEntry(path)
        entry.time = 0L
        zip.putNextEntry(entry)
        zip.write(content)
        zip.closeEntry()
    }

    private fun safe(value: String): String =
        value.replace(Regex("[^A-Za-z0-9_-]+"), "-").trim('-').ifBlank { "item" }

    private fun xml(value: String): String = value
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&apos;")

    private fun html(value: String): String = xml(value)

    private fun padBytes(input: ByteArray, paddingByte: Int): ByteArray {
        val length = (input.size + 3) and -4
        if (length == input.size) return input
        return input.copyOf(length).also { result ->
            for (index in input.size until length) result[index] = paddingByte.toByte()
        }
    }

    private fun DataOutputStream.writeIntLE(value: Int) {
        writeByte(value and 0xFF)
        writeByte((value ushr 8) and 0xFF)
        writeByte((value ushr 16) and 0xFF)
        writeByte((value ushr 24) and 0xFF)
    }
}
