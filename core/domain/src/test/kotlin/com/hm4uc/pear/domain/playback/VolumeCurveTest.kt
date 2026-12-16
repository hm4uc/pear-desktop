package com.hm4uc.pear.domain.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class VolumeCurveTest {
  @Test
  fun preservesSilentAndMaximumLevels() {
    assertEquals(0f, VolumeCurve.toAmplitude(0f), 0f)
    assertEquals(1f, VolumeCurve.toAmplitude(1f), 0f)
  }

  @Test
  fun mapsHalfVolumeToOneEighthAmplitude() {
    assertEquals(0.125f, VolumeCurve.toAmplitude(0.5f), 0.000001f)
  }

  @Test
  fun roundTripsControlLevels() {
    for (step in 0..100) {
      val level = step / 100f
      assertEquals(level, VolumeCurve.toLevel(VolumeCurve.toAmplitude(level)), 0.000001f)
    }
  }

  @Test(expected = IllegalArgumentException::class)
  fun rejectsInvalidLevels() {
    VolumeCurve.toAmplitude(Float.NaN)
  }

  @Test(expected = IllegalArgumentException::class)
  fun rejectsOutOfRangeAmplitudes() {
    VolumeCurve.toLevel(1.1f)
  }
}
