package com.example.export

import com.example.model.StudioProject
import java.util.Locale

/**
 * Builds one provider-ready text pack from the prompts already stored on every scene.
 * It does not call a video-generation provider or claim that video media has been created.
 */
object AiVideoPromptPackBuilder {

    fun build(project: StudioProject): String {
        require(project.scenes.isNotEmpty()) { "لا توجد مشاهد لإنشاء حزمة مطالب الفيديو." }
        val profile = project.contentProfile
        val totalSeconds = project.totalDurationSeconds

        return buildString {
            appendLine("# حزمة مطالب توليد الفيديو بالذكاء الاصطناعي")
            appendLine()
            appendLine("## إعدادات المشروع")
            appendLine("- العنوان: ${project.title}")
            appendLine("- المجال: ${project.domain.labelAr}")
            appendLine("- الغرض: ${profile.purpose.labelAr}")
            appendLine("- اللغة: ${project.language.label}")
            appendLine("- الأبعاد: ${project.aspectRatio.label}")
            appendLine("- المنصة المستهدفة: ${profile.platform.labelAr}")
            appendLine("- النبرة: ${profile.tone.labelAr}")
            if (profile.audience.isNotBlank()) appendLine("- الجمهور: ${profile.audience.trim()}")
            if (profile.brandName.isNotBlank()) appendLine("- العلامة التجارية: ${profile.brandName.trim()}")
            if (profile.brandGuidelines.isNotBlank()) appendLine("- إرشادات الهوية: ${profile.brandGuidelines.trim()}")
            if (profile.callToAction.isNotBlank()) appendLine("- الدعوة إلى الإجراء: ${profile.callToAction.trim()}")
            appendLine("- عدد المشاهد: ${project.scenes.size}")
            appendLine("- المدة الإجمالية المخططة: ${formatSeconds(totalSeconds)} ثانية")
            appendLine()

            appendLine("## تعليمات موحدة لمزوّد الفيديو")
            appendLine("أنشئ تسلسلاً واحداً متماسكاً من المقاطع التالية بالترتيب. حافظ على اتساق الشخصيات والألوان والبيئة والأسلوب البصري بين المشاهد.")
            appendLine("التزم بنسبة الأبعاد والمدة المحددتين لكل مشهد. لا تضف علامة مائية أو توقيعاً أو واجهة تطبيق أو نصوصاً عشوائية داخل الصورة.")
            appendLine("اترك مساحة مناسبة للعناوين والترجمة التي سيضيفها المحرر لاحقاً. لا تستبدل المعلومات العلمية أو المنتج أو الشخصيات بعناصر غير موجودة في المطالب.")
            appendLine("ولّد الفيديو المرئي فقط؛ استخدم نص التعليق الصوتي وتوجيه الصوت كتعليمات منفصلة لمسار الصوت في المحرر.")
            appendLine()

            project.scenes.forEachIndexed { index, scene ->
                val scenePrompt = scene.videoGenerationPrompt.trim()
                    .ifBlank { scene.visualPrompt.trim() }
                    .ifBlank {
                        "Create a clear video scene titled '${scene.title}' based on the narration below. Keep the visual composition appropriate for ${project.aspectRatio.label}."
                    }
                appendLine("## المشهد ${index + 1}: ${scene.title}")
                appendLine("- المدة: ${formatSeconds(scene.durationSec)} ثانية")
                appendLine("- الانتقال إلى هذا المشهد: ${scene.transition.labelAr}")
                appendLine("- حركة الكاميرا: تقريب ${formatSeconds(scene.cameraStart.zoom)} → ${formatSeconds(scene.cameraEnd.zoom)}، إزاحة البداية (${formatSeconds(scene.cameraStart.panX)}, ${formatSeconds(scene.cameraStart.panY)})، النهاية (${formatSeconds(scene.cameraEnd.panX)}, ${formatSeconds(scene.cameraEnd.panY)})")
                appendLine()
                appendLine("### مطالبة الفيديو")
                appendLine(scenePrompt)
                if (scene.visualPrompt.isNotBlank() && scene.videoGenerationPrompt.isNotBlank() &&
                    scene.visualPrompt.trim() != scene.videoGenerationPrompt.trim()
                ) {
                    appendLine()
                    appendLine("### توجيه بصري إضافي")
                    appendLine(scene.visualPrompt.trim())
                }
                if (scene.narration.isNotBlank()) {
                    appendLine()
                    appendLine("### التعليق الصوتي")
                    appendLine(scene.narration.trim())
                }
                if (scene.audioDirection.isNotBlank()) {
                    appendLine()
                    appendLine("### توجيه الموسيقى والمؤثرات")
                    appendLine(scene.audioDirection.trim())
                }
                if (scene.showSubtitle && scene.subtitleText.isNotBlank()) {
                    appendLine()
                    appendLine("### الترجمة التي سيضيفها المحرر")
                    appendLine(scene.subtitleText.trim())
                }
                appendLine()
                appendLine("---")
                appendLine()
            }

            appendLine("## ملاحظات الإنتاج")
            appendLine("- هذه الحزمة تعليمات نصية للمزوّد؛ يجب توليد المقاطع هناك ثم استيراد ملفات الفيديو الناتجة إلى مكتبة الوسائط في Academiyat Video Studio.")
            appendLine("- الانتقالات بين المشاهد وتحرير الصوت والعناوين والرسومات النهائية تُضبط داخل المحرر بعد استيراد المقاطع.")
        }
    }

    private fun formatSeconds(value: Float): String =
        String.format(Locale.US, "%.2f", value.coerceAtLeast(0f))
}
