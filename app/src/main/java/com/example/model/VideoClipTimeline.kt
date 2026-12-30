package com.example.model

/**
 * Shared timing and compositing order for video clips in the editor preview and MP4 exporter.
 * Track zero is the backmost lane; higher track indices are composited above lower ones.
 */
object VideoClipTimeline {

    fun opacityAt(clip: VideoClip, timeSec: Float): Float {
        if (!timeSec.isFinite() || clip.durationSec <= 0f) return 0f
        val elapsed = (timeSec - clip.startTimeSec).coerceAtLeast(0f)
        val remaining = (clip.startTimeSec + clip.durationSec - timeSec).coerceAtLeast(0f)
        val fadeIn = clip.fadeInSec.coerceIn(0f, clip.durationSec)
        val fadeOut = clip.fadeOutSec.coerceIn(0f, clip.durationSec)
        val fadeInProgress = if (fadeIn <= 0f) 1f else (elapsed / fadeIn).coerceIn(0f, 1f)
        val fadeOutProgress = if (fadeOut <= 0f) 1f else (remaining / fadeOut).coerceIn(0f, 1f)
        return clip.opacity.coerceIn(0f, 1f) * fadeInProgress * fadeOutProgress
    }

    fun activeAt(clips: List<VideoClip>, timeSec: Float): List<VideoClip> {
        if (!timeSec.isFinite()) return emptyList()
        return clips.withIndex()
            .filter { (_, clip) ->
                timeSec >= clip.startTimeSec &&
                    timeSec < clip.startTimeSec + clip.durationSec
            }
            .sortedWith(
                compareBy<IndexedValue<VideoClip>> { it.value.trackIndex.coerceIn(0, 3) }
                    .thenBy { it.index },
            )
            .map { it.value }
    }
}
