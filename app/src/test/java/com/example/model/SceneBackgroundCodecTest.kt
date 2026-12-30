package com.example.model

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SceneBackgroundCodecTest {

    @Test
    fun sceneBackgroundImageIsPreservedAcrossProjectSaveAndRestore() {
        val project = StudioProject(
            id = "background-project",
            title = "اختبار الخلفية",
            scenes = listOf(
                StudioScene(
                    id = "scene-background",
                    title = "المشهد الأول",
                    backgroundImageUri = "file:///data/user/0/com.example/files/images/background.png",
                    visualFilter = SceneVisualFilter.SEPIA,
                    subtitleText = "عنوان الدرس\\nالفقرة الأولى",
                    showSubtitle = true,
                    elements = emptyList(),
                ),
            ),
        )

        val restored = StudioJsonCodec.decodeProject(StudioJsonCodec.encodeProject(project))

        assertEquals(
            "file:///data/user/0/com.example/files/images/background.png",
            restored.scenes.first().backgroundImageUri,
        )
        assertEquals(SceneVisualFilter.SEPIA, restored.scenes.first().visualFilter)
        assertEquals("عنوان الدرس\\nالفقرة الأولى", restored.scenes.first().subtitleText)
        assertEquals(true, restored.scenes.first().showSubtitle)
    }

    @Test
    fun imageColorAdjustmentsAreSavedAndRestored() {
        val project = StudioProject(
            id = "image-adjustment-project",
            title = "اختبار ألوان الصورة",
            scenes = listOf(
                StudioScene(
                    id = "adjustment-scene",
                    title = "مشهد الألوان",
                    elements = listOf(
                        CanvasElement(
                            id = "adjusted-image",
                            type = ElementType.IMAGE,
                            imageUri = "file:///images/photo.png",
                            imageBrightness = 0.25f,
                            imageContrast = 1.4f,
                            imageSaturation = 0.7f,
                        ),
                    ),
                ),
            ),
        )

        val restored = StudioJsonCodec.decodeProject(StudioJsonCodec.encodeProject(project))
        val image = restored.scenes.first().elements.first()

        assertEquals(0.25f, image.imageBrightness, 0.0001f)
        assertEquals(1.4f, image.imageContrast, 0.0001f)
        assertEquals(0.7f, image.imageSaturation, 0.0001f)
    }

    @Test
    fun imageCropMarginsAreSavedAndRestored() {
        val project = StudioProject(
            id = "image-crop-project",
            title = "اختبار اقتصاص الصورة",
            scenes = listOf(
                StudioScene(
                    id = "crop-scene",
                    title = "مشهد القص",
                    elements = listOf(
                        CanvasElement(
                            id = "cropped-image",
                            type = ElementType.IMAGE,
                            imageUri = "file:///images/photo.png",
                            imageCropLeft = 0.10f,
                            imageCropTop = 0.15f,
                            imageCropRight = 0.20f,
                            imageCropBottom = 0.05f,
                        ),
                    ),
                ),
            ),
        )

        val restored = StudioJsonCodec.decodeProject(StudioJsonCodec.encodeProject(project))
        val image = restored.scenes.first().elements.first()

        assertEquals(0.10f, image.imageCropLeft, 0.0001f)
        assertEquals(0.15f, image.imageCropTop, 0.0001f)
        assertEquals(0.20f, image.imageCropRight, 0.0001f)
        assertEquals(0.05f, image.imageCropBottom, 0.0001f)
    }

    @Test
    fun elementAnimationSpeedIsSavedAndRestored() {
        val project = StudioProject(
            id = "element-speed-project",
            title = "اختبار سرعة الحركة",
            scenes = listOf(
                StudioScene(
                    id = "speed-scene",
                    title = "مشهد السرعة",
                    elements = listOf(
                        CanvasElement(
                            id = "speed-element",
                            type = ElementType.TEXT,
                            text = "نص متحرك",
                            animationSpeed = 2.25f,
                        ),
                    ),
                ),
            ),
        )

        val restored = StudioJsonCodec.decodeProject(StudioJsonCodec.encodeProject(project))

        assertEquals(2.25f, restored.scenes.first().elements.first().animationSpeed, 0.0001f)
    }

    @Test
    fun legacyElementsDefaultToNormalAnimationSpeed() {
        val oldProject = """{"id":"old-speed","title":"قديم","scenes":[{"id":"s1","title":"مشهد","durationSec":8.0,"elements":[{"id":"e1","type":"text"}],"audioClips":[]}]}"""
        val restored = StudioJsonCodec.decodeProject(oldProject)
        assertEquals(1f, restored.scenes.first().elements.first().animationSpeed, 0.0001f)
        assertEquals(0f, restored.scenes.first().elements.first().imageCropLeft, 0.0001f)
        assertEquals(0f, restored.scenes.first().elements.first().imageCropTop, 0.0001f)
        assertEquals(0f, restored.scenes.first().elements.first().imageCropRight, 0.0001f)
        assertEquals(0f, restored.scenes.first().elements.first().imageCropBottom, 0.0001f)
        assertEquals(0f, restored.scenes.first().elements.first().imageBrightness, 0.0001f)
        assertEquals(1f, restored.scenes.first().elements.first().imageContrast, 0.0001f)
        assertEquals(1f, restored.scenes.first().elements.first().imageSaturation, 0.0001f)
    }

    @Test
    fun olderProjectsWithoutSceneBackgroundKeepAnEmptyBackground() {
        val oldProject = """{"id":"old","title":"مشروع قديم","scenes":[{"id":"s1","title":"مشهد قديم","durationSec":8.0,"elements":[],"audioClips":[]}]}"""

        val restored = StudioJsonCodec.decodeProject(oldProject)

        assertEquals("", restored.scenes.first().backgroundImageUri)
        assertEquals(SceneVisualFilter.ORIGINAL, restored.scenes.first().visualFilter)
        assertEquals("", restored.scenes.first().subtitleText)
        assertEquals(false, restored.scenes.first().showSubtitle)
    }
}
