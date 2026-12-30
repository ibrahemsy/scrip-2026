package com.example.export

import com.example.model.MAX_VIDEO_TRACKS
import com.example.model.VideoClip

/**
 * Resolves the visible video layer for each track at a given timeline time.
 *
 * When multiple clips overlap on the same track, the clip added last wins for that
 * track. Different tracks remain active simultaneously and are returned from
 * lowest to highest visual layer.
 */
object VideoTrackMath {

    fun activeClipsAtTime(
        clips: List<VideoClip>,
        timeSec: Float,
    ): List<VideoClip> {
        val time = timeSec.coerceAtLeast(0f)
        val activeByTrack = LinkedHashMap<Int, VideoClip>()
        clips.forEach { clip ->
            if (
                clip.trackIndex in 0 until MAX_VIDEO_TRACKS &&
                time >= clip.startTimeSec &&
                time < clip.startTimeSec + clip.durationSec
            ) {
                activeByTrack[clip.trackIndex] = clip
            }
        }
        return activeByTrack.values.sortedBy { it.trackIndex }
    }
}
