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
    fun olderProjectsWithoutSceneBackgroundKeepAnEmptyBackground() {
        val oldProject = """{"id":"old","title":"مشروع قديم","scenes":[{"id":"s1","title":"مشهد قديم","durationSec":8.0,"elements":[],"audioClips":[]}]}"""

        val restored = StudioJsonCodec.decodeProject(oldProject)

        assertEquals("", restored.scenes.first().backgroundImageUri)
        assertEquals(SceneVisualFilter.ORIGINAL, restored.scenes.first().visualFilter)
        assertEquals("", restored.scenes.first().subtitleText)
        assertEquals(false, restored.scenes.first().showSubtitle)
    }
}
