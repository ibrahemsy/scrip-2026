package com.example.ai

import com.example.model.CustomStroke

enum class AiVisualKind(val labelAr: String) {
    SHAPE("شكل متجهي"),
    DRAWING("رسم توضيحي"),
    IMAGE("صورة مولّدة"),
}

data class AiVectorArtwork(
    val title: String,
    val strokes: List<CustomStroke>,
)

data class AiVisualPreview(
    val id: String,
    val kind: AiVisualKind,
    val title: String,
    val prompt: String,
    val imagePath: String? = null,
    val strokes: List<CustomStroke> = emptyList(),
)

data class AiVisualGenerationState(
    val isGenerating: Boolean = false,
    val statusText: String? = null,
    val errorText: String? = null,
    val preview: AiVisualPreview? = null,
    val previousPreviews: List<AiVisualPreview> = emptyList(),
)

/**
 * Calculates a power-of-two decode sample size that keeps both decoded dimensions
 * at or below the requested bounds whenever the source dimensions permit it.
 */
internal fun calculateAiVisualInSampleSize(
    width: Int,
    height: Int,
    maxWidth: Int,
    maxHeight: Int,
): Int {
    require(width > 0 && height > 0 && maxWidth > 0 && maxHeight > 0) {
        "Image dimensions and decode bounds must be positive."
    }

    var sampleSize = 1
    while (width / sampleSize > maxWidth || height / sampleSize > maxHeight) {
        // The largest possible positive Int bitmap dimension fits within this sample size.
        if (sampleSize >= (1 shl 30)) break
        sampleSize *= 2
    }
    return sampleSize
}
