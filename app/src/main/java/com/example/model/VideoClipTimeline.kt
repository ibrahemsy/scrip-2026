package com.example.model

/**
 * Shared timing and compositing order for video clips in the editor preview and MP4 exporter.
 * Track zero is the backmost lane; higher track indices are composited above lower ones.
 */
object VideoClipTimeline {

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
