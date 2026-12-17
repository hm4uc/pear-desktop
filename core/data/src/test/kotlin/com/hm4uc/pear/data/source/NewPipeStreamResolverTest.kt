package com.hm4uc.pear.data.source

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NewPipeStreamResolverTest {
  @Test
  fun `retry after a rejected stream bypasses the cached URL`() {
    var calls = 0
    val resolver = NewPipeStreamResolver({ 1_000L }) {
      calls++
      audio("https://example.com/audio?attempt=$calls", 120_000)
    }
    resolver.resolveBlocking("abcdefghijk")
    resolver.invalidate("abcdefghijk")
    assertEquals("https://example.com/audio?attempt=2", resolver.resolveBlocking("abcdefghijk").uri)
  }

  @Test
  fun `reuse temporary stream then resolve again before source expiry`() {
    var now = 1_000_000L
    var calls = 0
    val resolver = NewPipeStreamResolver({ now }) {
      calls++
      audio("https://example.com/audio?signature=$calls", now + 120_000)
    }
    val first = resolver.resolveBlocking("abcdefghijk")
    now += 59_999
    assertEquals(first, resolver.resolveBlocking("abcdefghijk"))
    assertEquals(1, calls)
    now++
    assertEquals("https://example.com/audio?signature=2", resolver.resolveBlocking("abcdefghijk").uri)
    assertEquals(2, calls)
  }

  @Test
  fun `long source expiry never keeps a signed URL longer than five minutes`() {
    var now = 1_000_000L
    var calls = 0
    val resolver = NewPipeStreamResolver({ now }) {
      calls++
      audio("https://example.com/audio", now + 86_400_000)
    }
    assertEquals(now + 300_000, resolver.resolveBlocking("abcdefghijk").expiresAtMs)
    now += 240_000
    resolver.resolveBlocking("abcdefghijk")
    assertEquals(2, calls)
  }

  @Test(expected = IOException::class)
  fun `already expired stream is rejected`() {
    NewPipeStreamResolver({ 1_000L }) { audio("https://example.com/audio", 999) }
      .resolveBlocking("abcdefghijk")
  }

  @Test(expected = IllegalArgumentException::class)
  fun `invalid identifier is rejected before extraction`() {
    NewPipeStreamResolver({ 0L }) { error("Must not call the extractor") }.resolveBlocking("../invalid")
  }

  @Test
  fun `diagnostic string hides URL and headers`() {
    val audio = audio("https://example.com/audio?signature=secret", 1_000)
      .copy(headers = mapOf("Authorization" to "private-token"))
    assertFalse(audio.toString().contains("secret"))
    assertFalse(audio.toString().contains("private-token"))
  }

  private fun audio(uri: String, expiry: Long) = ResolvedAudio(uri, emptyMap(), "audio/webm", 160, expiry)
}
