package com.hm4uc.pear.playback

import android.net.Uri
import androidx.media3.datasource.ByteArrayDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RefreshingDataSourceTest {
  @Test
  fun rejectedUrlIsRefreshedOnceBeforeRetryingTheSameRange() {
    var calls = 0
    var invalidations = 0
    val bytes = ByteArrayDataSource(ByteArray(32))
    val upstream = object : DataSource by bytes {
      override fun open(dataSpec: DataSpec): Long {
        calls++
        if (calls == 1) throw rejected(dataSpec)
        assertEquals(16L, dataSpec.position)
        return bytes.open(dataSpec)
      }
    }
    val resolver = object : PlaybackSourceResolver {
      override fun resolve(trackId: String): PlaybackSource = error("The resolving upstream owns this operation")
      override fun invalidate(trackId: String) { assertEquals("abcdefghijk", trackId); invalidations++ }
    }
    val source = RefreshingDataSource(upstream, resolver)
    try {
      assertEquals(16L, source.open(DataSpec.Builder().setUri(Uri.parse("pear://youtube-music/abcdefghijk")).setPosition(16).build()))
      assertEquals(2, calls)
      assertEquals(1, invalidations)
    } finally { source.close() }
  }

  @Test
  fun repeatedRejectionStopsAfterOneRefresh() {
    var calls = 0
    val upstream = object : DataSource by ByteArrayDataSource(ByteArray(1)) {
      override fun open(dataSpec: DataSpec): Long { calls++; throw rejected(dataSpec) }
    }
    val source = RefreshingDataSource(upstream, PlaybackSourceResolver { error("Not called") })
    try {
      source.open(DataSpec(Uri.parse("pear://youtube-music/abcdefghijk")))
      throw AssertionError("Expected the second rejection to be propagated")
    } catch (_: HttpDataSource.InvalidResponseCodeException) {
      assertEquals(2, calls)
    } finally { source.close() }
  }

  private fun rejected(spec: DataSpec) = HttpDataSource.InvalidResponseCodeException(403, "Forbidden", null, emptyMap(), spec, ByteArray(0))
}
