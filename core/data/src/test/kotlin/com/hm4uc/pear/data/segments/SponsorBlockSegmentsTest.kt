package com.hm4uc.pear.data.segments

import com.hm4uc.pear.domain.playback.SkipSegment
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SponsorBlockSegmentsTest {
  private lateinit var server: MockWebServer
  private lateinit var provider: SponsorBlockSegments
  private val id = "abcdefghijk"

  @Before fun setUp() {
    server = MockWebServer()
    server.start()
    provider = SponsorBlockSegments(server.url("/").toString())
  }
  @After fun tearDown() { provider.close(); server.shutdown() }

  @Test fun requestSendsOnlyAHashPrefixAndMergesThisVideosSegments() = runTest {
    server.enqueue(MockResponse().setBody("""[
      {"videoID":"zzzzzzzzzzz","segments":[{"segment":[0,99]}]},
      {"videoID":"$id","segments":[{"segment":[4.0,6.0]},{"segment":[0,5.5]},{"segment":[7,8.25]}]}
    ]"""))
    assertEquals(listOf(SkipSegment(0, 6_000), SkipSegment(7_000, 8_250)), provider.segments(id))
    val request = server.takeRequest()
    assertFalse(request.path!!.contains(id))
    assertTrue(request.requestUrl!!.encodedPath.matches(Regex("/api/skipSegments/[0-9a-f]{4}")))
    assertTrue(request.requestUrl!!.queryParameter("categories")!!.contains("music_offtopic"))
  }

  @Test fun notFoundMeansNoSegmentsAndIsCached() = runTest {
    server.enqueue(MockResponse().setResponseCode(404))
    assertEquals(emptyList<SkipSegment>(), provider.segments(id))
    assertEquals(emptyList<SkipSegment>(), provider.segments(id))
    assertEquals(1, server.requestCount)
  }

  @Test(expected = IOException::class)
  fun serverErrorIsReportedNotTreatedAsEmpty() = runTest {
    server.enqueue(MockResponse().setResponseCode(503))
    provider.segments(id)
  }

  @Test(expected = IOException::class)
  fun malformedBodyIsReported() = runTest {
    server.enqueue(MockResponse().setBody("{not json"))
    provider.segments(id)
  }

  @Test fun nonYouTubeIdentifierMakesNoRequest() = runTest {
    assertEquals(emptyList<SkipSegment>(), provider.segments("../local"))
    assertEquals(0, server.requestCount)
  }
}
