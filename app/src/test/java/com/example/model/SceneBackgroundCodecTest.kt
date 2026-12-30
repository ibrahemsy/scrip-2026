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
    fun contentWorkflowProfileIsPersistedWithProject() {
        val profile = ContentWorkflowProfile(
            purpose = ContentPurpose.MARKETING,
            aiAssistanceMode = AiAssistanceMode.GUIDED,
            audience = "أصحاب المشاريع الصغيرة",
            platform = PublishingPlatform.INSTAGRAM_REELS,
            tone = CreativeTone.PERSUASIVE,
            callToAction = "اطلب عرض السعر",
            brandName = "Academiyat",
            brandGuidelines = "ألوان كحلية وذهبية، تجنب الوعود غير المثبتة",
        )
        val project = StudioProject(
            id = "marketing-brief",
            title = "حملة تسويقية",
            contentProfile = profile,
            scenes = listOf(
                StudioScene(
                    id = "shot-1",
                    title = "المشهد الأول",
                    visualPrompt = "لقطة منتج على خلفية بسيطة",
                    videoGenerationPrompt = "Slow product reveal with soft studio lighting",
                    audioDirection = "موسيقى تجارية خفيفة",
                ),
            ),
        )

        val restored = StudioJsonCodec.decodeProject(StudioJsonCodec.encodeProject(project))

        assertEquals(profile, restored.contentProfile)
        assertEquals("Slow product reveal with soft studio lighting", restored.scenes.first().videoGenerationPrompt)
        assertEquals("موسيقى تجارية خفيفة", restored.scenes.first().audioDirection)
    }

    @Test
    fun projectsWithoutContentProfileRemainCompatible() {
        val legacy = """{"id":"legacy-profile","title":"مشروع قديم","scenes":[{"id":"s1","title":"مشهد قديم","durationSec":8.0,"elements":[],"audioClips":[]}]}"""
        val restored = StudioJsonCodec.decodeProject(legacy)

        assertEquals(ContentWorkflowProfile(), restored.contentProfile)
        assertEquals("", restored.scenes.first().visualPrompt)
        assertEquals("", restored.scenes.first().videoGenerationPrompt)
        assertEquals("", restored.scenes.first().audioDirection)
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
