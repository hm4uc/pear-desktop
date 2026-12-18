package com.hm4uc.pear.domain.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SkipSegmentsTest {
  private fun s(start: Long, end: Long) = SkipSegment(start, end)

  // The three cases of pear-desktop src/plugins/sponsorblock/tests/segments.test.js at 5ef196ff050c.
  @Test
  fun sortsSeparateSegments() {
    assertEquals(listOf(s(0, 3), s(5, 6), s(7, 8)), SkipSegments.merge(listOf(s(0, 3), s(7, 8), s(5, 6))))
  }

  @Test
  fun mergesChainedOverlaps() {
    assertEquals(listOf(s(0, 8)), SkipSegments.merge(listOf(s(0, 5), s(6, 8), s(4, 6))))
  }

  @Test
  fun mergesContainedSegmentOnly() {
    assertEquals(listOf(s(0, 6), s(7, 8)), SkipSegments.merge(listOf(s(0, 6), s(7, 8), s(4, 6))))
  }

  @Test
  fun dropsEmptyOrReversedSegments() {
    assertEquals(listOf(s(2, 4)), SkipSegments.merge(listOf(s(5, 5), s(9, 1), s(2, 4))))
  }

  @Test
  fun skipTargetIsEndOfContainingSegment() {
    val merged = SkipSegments.merge(listOf(s(1_000, 3_000), s(10_000, 12_000)))
    assertEquals(3_000L, SkipSegments.skipTarget(merged, 1_000))
    assertEquals(12_000L, SkipSegments.skipTarget(merged, 11_999))
    assertNull(SkipSegments.skipTarget(merged, 999))
    assertNull(SkipSegments.skipTarget(merged, 3_000))
    assertNull(SkipSegments.skipTarget(emptyList(), 0))
  }
}
