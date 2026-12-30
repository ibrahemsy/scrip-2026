package com.example.export

import com.example.model.AspectRatioPreset
import com.example.model.ContentPurpose
import com.example.model.CreativeTone
import com.example.model.PublishingPlatform
import com.example.model.StudioDomain
import com.example.model.StudioProject
import com.example.model.StudioScene
import com.example.model.TransitionType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiVideoPromptPackBuilderTest {

    @Test
    fun buildsProjectWidePackWithEverySceneAndProductionField() {
        val project = StudioProject(
            title = "درس الطاقة",
            domain = StudioDomain.PHYSICS,
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            contentProfile = com.example.model.ContentWorkflowProfile(
                purpose = ContentPurpose.EDUCATION,
                audience = "طلاب المرحلة الثانوية",
                platform = PublishingPlatform.YOUTUBE,
                tone = CreativeTone.ACADEMIC,
                brandName = "Academiyat",
                callToAction = "راجع الدرس التالي",
            ),
            scenes = listOf(
                StudioScene(
                    title = "مقدمة الطاقة",
                    durationSec = 6f,
                    videoGenerationPrompt = "A cinematic opening shot of a glowing light bulb.",
                    narration = "الطاقة هي القدرة على بذل شغل.",
                    audioDirection = "Soft orchestral music with a subtle chime.",
                ),
                StudioScene(
                    title = "أنواع الطاقة",
                    durationSec = 8f,
                    videoGenerationPrompt = "Show kinetic and potential energy side by side.",
                    visualPrompt = "Use clear educational diagrams and a dark blue background.",
                    narration = "توجد للطاقة صور متعددة.",
                    subtitleText = "الطاقة الحركية وطاقة الوضع",
                    showSubtitle = true,
                    transition = TransitionType.CIRCLE_REVEAL,
                ),
            ),
        )

        val pack = AiVideoPromptPackBuilder.build(project)

        assertTrue(pack.contains("درس الطاقة"))
        assertTrue(pack.contains("طلاب المرحلة الثانوية"))
        assertTrue(pack.contains("Academiyat"))
        assertTrue(pack.contains("A cinematic opening shot of a glowing light bulb."))
        assertTrue(pack.contains("Show kinetic and potential energy side by side."))
        assertTrue(pack.contains("Soft orchestral music with a subtle chime."))
        assertTrue(pack.contains("الطاقة هي القدرة على بذل شغل."))
        assertTrue(pack.contains("الطاقة الحركية وطاقة الوضع"))
        assertTrue(pack.contains("كشف دائري"))
        assertTrue(pack.contains("14"))
    }

    @Test
    fun fallsBackToVisualPromptWhenVideoGenerationPromptIsBlank() {
        val project = StudioProject(
            title = "مشروع تجريبي",
            scenes = listOf(
                StudioScene(
                    title = "مشهد بصري",
                    visualPrompt = "A close-up of a leaf with water droplets.",
                    videoGenerationPrompt = "",
                ),
            ),
        )

        val pack = AiVideoPromptPackBuilder.build(project)

        assertTrue(pack.contains("A close-up of a leaf with water droplets."))
    }

    @Test
    fun omitsHiddenSubtitlesAndDocumentsExternalProviderRequirement() {
        val project = StudioProject(
            title = "مشروع",
            scenes = listOf(
                StudioScene(
                    title = "مشهد",
                    videoGenerationPrompt = "Create a slow camera movement over the subject.",
                    subtitleText = "هذه ترجمة مخفية",
                    showSubtitle = false,
                ),
            ),
        )

        val pack = AiVideoPromptPackBuilder.build(project)

        assertFalse(pack.contains("هذه ترجمة مخفية"))
        assertTrue(pack.contains("مزوّد الفيديو"))
        assertTrue(pack.contains("استيراد ملفات الفيديو الناتجة"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsProjectsWithoutScenes() {
        AiVideoPromptPackBuilder.build(StudioProject(title = "فارغ"))
    }
}
