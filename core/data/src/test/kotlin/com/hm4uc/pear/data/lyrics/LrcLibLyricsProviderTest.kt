package com.hm4uc.pear.data.lyrics

import com.hm4uc.pear.domain.lyrics.LyricsResult
import com.hm4uc.pear.domain.music.SourceFailure
import com.hm4uc.pear.domain.music.Track
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LrcLibLyricsProviderTest {
  private lateinit var server: MockWebServer
  private lateinit var provider: LrcLibLyricsProvider
  private val track = Track("a", "Test song", "Test artist", durationMs = 180_000)
  @Before fun setUp() {
    server = MockWebServer()
    server.start()
    provider = LrcLibLyricsProvider(server.url("/").toString())
  }
  @After fun tearDown() { provider.close(); server.shutdown() }

  @Test fun syncedLyricsAreParsedAndSuccessfulRequestsAreCached() = runTest {
    server.enqueue(MockResponse().setBody("""{"duration":180,"syncedLyrics":"[00:01.00]First test line\n[00:02.00]Second test line"}"""))
    val result = provider.lyrics(track) as LyricsResult.Found
    val lines = result.lyrics.synced!!.lines.filter { it.text.isNotBlank() }
    assertEquals(2, lines.size)
    assertEquals(1_000L, lines.first().timeMs)
    assertEquals(result, provider.lyrics(track))
    assertEquals(1, server.requestCount)
    val request = server.takeRequest()
    assertEquals("Test song", request.requestUrl!!.queryParameter("track_name"))
    assertEquals("180", request.requestUrl!!.queryParameter("duration"))
    assertTrue(request.getHeader("User-Agent")!!.contains("hm4uc/pear-desktop"))
  }
  @Test fun plainLyricsRemainAvailableWithoutInventedTimings() = runTest {
    server.enqueue(MockResponse().setBody("""{"plainLyrics":"A synthetic test line","syncedLyrics":null}"""))
    val lyrics = (provider.lyrics(track) as LyricsResult.Found).lyrics
    assertEquals(null, lyrics.synced)
    assertEquals("A synthetic test line", lyrics.plainText)
  }
  @Test fun mismatchedDurationDoesNotAttachLyricsToAnotherRecording() = runTest {
    server.enqueue(MockResponse().setBody("""{"duration":210,"plainLyrics":"A test line"}"""))
    assertEquals(LyricsResult.NotFound, provider.lyrics(track))
  }
  @Test fun instrumentalHasAnExplicitResult() = runTest {
    server.enqueue(MockResponse().setBody("""{"instrumental":true}"""))
    assertTrue((provider.lyrics(track) as LyricsResult.Found).lyrics.instrumental)
  }
  @Test fun retryAfterPreventsRepeatedRequestsDuringTheCooldown() = runTest {
    server.enqueue(MockResponse().setResponseCode(429).addHeader("Retry-After", "60"))
    assertEquals(LyricsResult.Failure(SourceFailure.RATE_LIMITED), provider.lyrics(track))
    assertEquals(LyricsResult.Failure(SourceFailure.RATE_LIMITED), provider.lyrics(track))
    assertEquals(1, server.requestCount)
  }
  @Test fun missingAndMalformedResponsesAreDifferentOutcomes() = runTest {
    server.enqueue(MockResponse().setResponseCode(404))
    assertEquals(LyricsResult.NotFound, provider.lyrics(track))
    server.enqueue(MockResponse().setBody("not json"))
    assertEquals(LyricsResult.Failure(SourceFailure.INVALID_RESPONSE), provider.lyrics(track.copy(id = "b")))
  }
}
