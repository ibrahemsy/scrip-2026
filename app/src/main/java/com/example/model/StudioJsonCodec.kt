package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object StudioJsonCodec {

    fun encodeProject(project: StudioProject): String {
        return JSONObject().apply {
            put("schemaVersion", project.schemaVersion)
            put("id", project.id)
            put("title", project.title)
            put("description", project.description)
            put("language", project.language.code)
            put("aspectRatio", project.aspectRatio.id)
            put("boardTheme", project.boardTheme.id)
            put("fontStyle", project.fontStyle.id)
            put("handStyle", project.handStyle.id)
            put("enableVoice", project.enableVoice)
            put("musicPath", project.musicPath)
            put("musicVolume", project.musicVolume.toDouble())
            put("updatedAtMillis", project.updatedAtMillis)
            put("scenes", encodeScenesArray(project.scenes))
        }.toString(2)
    }

    fun decodeProject(json: String): StudioProject {
        val obj = JSONObject(json)
        return StudioProject(
            id = obj.optString("id", UUID.randomUUID().toString()),
            schemaVersion = obj.optInt("schemaVersion", 2),
            title = obj.optString("title", "مشروع مستورد"),
            description = obj.optString("description", ""),
            language = AppLanguage.fromCode(obj.optString("language", "ar")),
            aspectRatio = AspectRatioPreset.fromId(obj.optString("aspectRatio", "16_9")),
            boardTheme = BoardTheme.fromId(obj.optString("boardTheme", "whiteboard")),
            fontStyle = BoardFontStyle.fromId(obj.optString("fontStyle", "cairo")),
            handStyle = HandStyle.fromId(obj.optString("handStyle", "marker")),
            enableVoice = obj.optBoolean("enableVoice", true),
            musicPath = obj.optString("musicPath", ""),
            musicVolume = obj.optDouble("musicVolume", 0.25).toFloat().coerceIn(0f, 1f),
            scenes = decodeScenesArray(obj.optJSONArray("scenes") ?: JSONArray()),
            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
        )
    }

    fun encodeScenes(scenes: List<StudioScene>): String = encodeScenesArray(scenes).toString()

    fun decodeScenes(json: String): List<StudioScene> {
        return try {
            decodeScenesArray(JSONArray(json))
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeScenesArray(scenes: List<StudioScene>): JSONArray {
        val arr = JSONArray()
        for (scene in scenes) {
            arr.put(
                JSONObject().apply {
                    put("id", scene.id)
                    put("title", scene.title)
                    put("narration", scene.narration)
                    put("durationSec", scene.durationSec.toDouble())
                    put("transition", scene.transition.id)
                    put("cameraStart", encodeCamera(scene.cameraStart))
                    put("cameraEnd", encodeCamera(scene.cameraEnd))
                    put("elements", encodeElements(scene.elements))
                    put("audioClips", encodeAudioClips(scene.audioClips))
                }
            )
        }
        return arr
    }

    private fun decodeScenesArray(arr: JSONArray): List<StudioScene> {
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            StudioScene(
                id = obj.optString("id", UUID.randomUUID().toString()),
                title = obj.optString("title", "مشهد ${i + 1}"),
                narration = obj.optString("narration", ""),
                durationSec = obj.optDouble("durationSec", 8.0).toFloat().coerceIn(2f, 60f),
                transition = TransitionType.fromId(obj.optString("transition", "fade")),
                cameraStart = decodeCamera(obj.optJSONObject("cameraStart")),
                cameraEnd = decodeCamera(obj.optJSONObject("cameraEnd")),
                elements = decodeElements(obj.optJSONArray("elements") ?: JSONArray()),
                audioClips = decodeAudioClips(obj.optJSONArray("audioClips") ?: JSONArray()),
            )
        }
    }

    private fun encodeCamera(cam: CameraKeyframe): JSONObject = JSONObject().apply {
        put("zoom", cam.zoom.toDouble())
        put("panX", cam.panX.toDouble())
        put("panY", cam.panY.toDouble())
    }

    private fun decodeCamera(obj: JSONObject?): CameraKeyframe {
        if (obj == null) return CameraKeyframe()
        return CameraKeyframe(
            zoom = obj.optDouble("zoom", 1.0).toFloat().coerceIn(0.6f, 2.4f),
            panX = obj.optDouble("panX", 0.0).toFloat().coerceIn(-0.45f, 0.45f),
            panY = obj.optDouble("panY", 0.0).toFloat().coerceIn(-0.45f, 0.45f),
        )
    }

    private fun encodeElements(elements: List<CanvasElement>): JSONArray {
        val arr = JSONArray()
        for (el in elements) {
            arr.put(
                JSONObject().apply {
                    put("id", el.id)
                    put("type", el.type.id)
                    put("x", el.x.toDouble())
                    put("y", el.y.toDouble())
                    put("scale", el.scale.toDouble())
                    put("rotationDeg", el.rotationDeg.toDouble())
                    put("opacity", el.opacity.toDouble())
                    put("startTimeSec", el.startTimeSec.toDouble())
                    put("durationSec", el.durationSec.toDouble())
                    put("animation", el.animation.id)
                    put("colorHex", el.colorHex)
                    put("text", el.text)
                    put("fontSizeSp", el.fontSizeSp.toDouble())
                    put("isBold", el.isBold)
                    put("widthNorm", el.widthNorm.toDouble())
                    put("sketchId", el.sketchId)
                    put("imageUri", el.imageUri)
                    put("shapeKind", el.shapeKind.id)
                    put("zIndex", el.zIndex)
                    put("isVisible", el.isVisible)
                    put("isLocked", el.isLocked)
                    val sArr = JSONArray()
                    for (stroke in el.customStrokes) {
                        sArr.put(
                            JSONObject().apply {
                                put("colorHex", stroke.colorHex)
                                put("isUserDrawn", stroke.isUserDrawn)
                                val pts = JSONArray()
                                stroke.points.forEach { p -> pts.put(JSONArray().put(p.x.toDouble()).put(p.y.toDouble())) }
                                put("points", pts)
                            }
                        )
                    }
                    put("customStrokes", sArr)
                }
            )
        }
        return arr
    }

    private fun decodeElements(arr: JSONArray): List<CanvasElement> {
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val sArr = obj.optJSONArray("customStrokes") ?: JSONArray()
            val strokes = (0 until sArr.length()).mapNotNull { si ->
                val sObj = sArr.optJSONObject(si) ?: return@mapNotNull null
                val ptsArr = sObj.optJSONArray("points") ?: return@mapNotNull null
                val pts = (0 until ptsArr.length()).mapNotNull { pi ->
                    val pair = ptsArr.optJSONArray(pi) ?: return@mapNotNull null
                    if (pair.length() < 2) null else StrokePoint(
                        pair.optDouble(0).toFloat().coerceIn(0f, 100f),
                        pair.optDouble(1).toFloat().coerceIn(0f, 100f),
                    )
                }
                if (pts.size < 2) null else CustomStroke(
                    points = pts,
                    colorHex = sObj.optLong("colorHex", 0xFF14213D),
                    isUserDrawn = sObj.optBoolean("isUserDrawn", false),
                )
            }
            CanvasElement(
                id = obj.optString("id", UUID.randomUUID().toString()),
                type = ElementType.fromId(obj.optString("type", "text")),
                x = obj.optDouble("x", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                y = obj.optDouble("y", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                scale = obj.optDouble("scale", 1.0).toFloat().coerceIn(0.25f, 3.0f),
                rotationDeg = obj.optDouble("rotationDeg", 0.0).toFloat().coerceIn(-180f, 180f),
                opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
                startTimeSec = obj.optDouble("startTimeSec", 0.0).toFloat().coerceAtLeast(0f),
                durationSec = obj.optDouble("durationSec", 2.0).toFloat().coerceIn(0.3f, 30f),
                animation = ElementAnimation.fromId(obj.optString("animation", "draw_hand")),
                colorHex = obj.optLong("colorHex", 0xFF14213D),
                text = obj.optString("text", ""),
                fontSizeSp = obj.optDouble("fontSizeSp", 32.0).toFloat().coerceIn(12f, 96f),
                isBold = obj.optBoolean("isBold", true),
                widthNorm = obj.optDouble("widthNorm", 0.52).toFloat().coerceIn(0.18f, 0.92f),
                sketchId = obj.optString("sketchId", "lightbulb"),
                imageUri = obj.optString("imageUri", ""),
                shapeKind = ShapeKind.fromId(obj.optString("shapeKind", "round_rect")),
                customStrokes = strokes,
                zIndex = obj.optInt("zIndex", i),
                isVisible = obj.optBoolean("isVisible", true),
                isLocked = obj.optBoolean("isLocked", false),
            )
        }
    }

    private fun encodeAudioClips(clips: List<AudioClip>): JSONArray {
        val arr = JSONArray()
        for (c in clips) {
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("label", c.label)
                    put("kind", c.kind.id)
                    put("filePath", c.filePath)
                    put("startTimeSec", c.startTimeSec.toDouble())
                    put("durationSec", c.durationSec.toDouble())
                    put("volume", c.volume.toDouble())
                    put("isMuted", c.isMuted)
                }
            )
        }
        return arr
    }

    private fun decodeAudioClips(arr: JSONArray): List<AudioClip> {
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            AudioClip(
                id = obj.optString("id", UUID.randomUUID().toString()),
                label = obj.optString("label", "تسجيل صوتي"),
                kind = AudioKind.fromId(obj.optString("kind", "voiceover")),
                filePath = obj.optString("filePath", ""),
                startTimeSec = obj.optDouble("startTimeSec", 0.0).toFloat().coerceAtLeast(0f),
                durationSec = obj.optDouble("durationSec", 4.0).toFloat().coerceAtLeast(0.5f),
                volume = obj.optDouble("volume", 1.0).toFloat().coerceIn(0f, 1f),
                isMuted = obj.optBoolean("isMuted", false),
            )
        }
    }
}
