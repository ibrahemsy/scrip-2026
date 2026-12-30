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
