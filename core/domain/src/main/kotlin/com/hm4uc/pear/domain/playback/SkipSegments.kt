package com.hm4uc.pear.domain.playback

/** A part of a recording to jump over, such as a non-music intro in a music video. */
data class SkipSegment(val startMs: Long, val endMs: Long)

/** Community skip data for a track. Returns an empty list when the source knows no segments. */
fun interface SkipSegmentProvider {
  suspend fun segments(trackId: String): List<SkipSegment>
}

object SkipSegments {
  /**
   * Sorts and merges overlapping or touching segments.
   * Ported from pear-desktop src/plugins/sponsorblock/segments.ts (sortSegments) at 5ef196ff050c.
   */
  fun merge(segments: List<SkipSegment>): List<SkipSegment> {
    val merged = mutableListOf<SkipSegment>()
    segments.filter { it.endMs > it.startMs }.sortedWith(compareBy({ it.startMs }, { it.endMs })).forEach { segment ->
      val last = merged.lastOrNull()
      if (last == null || last.endMs < segment.startMs) merged += segment
      else merged[merged.lastIndex] = last.copy(endMs = maxOf(last.endMs, segment.endMs))
    }
    return merged
  }

  /** Where to jump when [positionMs] falls inside a merged segment, else null. */
  fun skipTarget(merged: List<SkipSegment>, positionMs: Long): Long? =
    merged.firstOrNull { positionMs >= it.startMs && positionMs < it.endMs }?.endMs
}
