package com.hm4uc.pear.data.source

import com.hm4uc.pear.domain.music.CatalogResult
import com.hm4uc.pear.domain.music.SourceFailure
import com.hm4uc.pear.domain.music.SearchCursor
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class YouTubeMusicSourceTest {
  private lateinit var server: MockWebServer
  private lateinit var source: YouTubeMusicSource

  @Before
  fun setUp() {
    server = MockWebServer()
    server.start()
    source = YouTubeMusicSource(baseUrl = server.url("/").toString())
  }

  @After
  fun tearDown() {
    source.close()
    server.shutdown()
  }

  @Test
  fun searchReturnsMusicMetadataThroughCatalogContract() = runTest {
    server.enqueue(MockResponse().setBody("""
      <script>ytcfg.set({"INNERTUBE_CONTEXT":{"client":{"clientName":"WEB_REMIX","clientVersion":"test-version"}}});</script>
    """))
    server.enqueue(MockResponse().setHeader("Content-Type", "application/json").setBody("""
      {"contents":{"tabbedSearchResultsRenderer":{"tabs":[{"tabRenderer":{"content":{"sectionListRenderer":{"contents":[
        {"musicShelfRenderer":{"contents":[{"musicResponsiveListItemRenderer":{
          "playlistItemData":{"videoId":"test-track"},
          "flexColumns":[
            {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"A song"}]}}},
            {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[
              {"text":"An artist","navigationEndpoint":{"browseEndpoint":{"browseId":"UCartist"}}},
              {"text":" • "},{"text":"An album"},{"text":" • "},{"text":"3:31"}
            ]}}}
          ],
          "thumbnail":{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[{"url":"https://example.test/art.jpg","width":120}]}}}
        }}],"continuations":[{"nextContinuationData":{"continuation":"next-page-token"}}]}}
      ]}}}}]}}}
    """))

    val result = source.search("  lofi  ") as CatalogResult.Success

    assertEquals("test-track", result.page.tracks.single().id)
    assertEquals("A song", result.page.tracks.single().title)
    assertEquals("An artist", result.page.tracks.single().artist)
    assertEquals(211000L, result.page.tracks.single().durationMs)
    assertEquals("https://example.test/art.jpg", result.page.tracks.single().artworkUrl)
    assertEquals("lofi", result.page.nextCursor?.query)
    assertEquals("next-page-token", result.page.nextCursor?.token)
    server.takeRequest()
    val request = server.takeRequest()
    assertTrue(request.path!!.startsWith("/youtubei/v1/search"))
    assertTrue(request.body.readUtf8().contains("\"query\":\"lofi\""))
  }

  @Test
  fun blankQueryDoesNotAccessNetwork() = runTest {
    assertEquals(CatalogResult.Failure(SourceFailure.INVALID_REQUEST), source.search("  "))
    assertEquals(0, server.requestCount)
  }

  @Test
  fun aCursorCannotBeReusedForAnotherQueryOrSource() = runTest {
    val cursor = SearchCursor("first", "youtube-music", "opaque")
    assertEquals(CatalogResult.Failure(SourceFailure.INVALID_REQUEST), source.search("second", cursor))
    assertEquals(CatalogResult.Failure(SourceFailure.INVALID_REQUEST), source.search("first", cursor.copy(sourceId = "other")))
    assertEquals(0, server.requestCount)
  }

  @Test
  fun continuationUsesTheSameGuestContextAndReturnsTheNextPage() = runTest {
    server.enqueue(MockResponse().setBody("""
      <script>ytcfg.set({"INNERTUBE_CONTEXT":{"client":{"clientVersion":"test-version"}}});</script>
    """))
    server.enqueue(MockResponse().setBody("""{"contents":{"musicShelfRenderer":{"contents":[]}}}"""))
    assertTrue(source.search("first") is CatalogResult.Success)
    server.enqueue(MockResponse().setBody("""
      {"continuationContents":{"musicShelfContinuation":{"contents":[],"continuations":[{"nextContinuationData":{"continuation":"page-three"}}]}}}
    """))

    val next = source.search("first", SearchCursor("first", "youtube-music", "page-two")) as CatalogResult.Success

    assertEquals("page-three", next.page.nextCursor?.token)
    assertEquals(3, server.requestCount)
    server.takeRequest()
    server.takeRequest()
    val request = server.takeRequest().body.readUtf8()
    assertTrue(request.contains("\"continuation\":\"page-two\""))
    assertTrue(!request.contains("\"query\""))
  }

  @Test
  fun rateLimitingIsReportedAsFailureInsteadOfAnEmptySuccessfulSearch() = runTest {
    server.enqueue(MockResponse().setBody("""
      <script>ytcfg.set({"INNERTUBE_CONTEXT":{"client":{"clientVersion":"test-version"}}});</script>
    """))
    server.enqueue(MockResponse().setResponseCode(429))
    assertEquals(CatalogResult.Failure(SourceFailure.RATE_LIMITED), source.search("lofi"))
  }

  @Test
  fun aChangedBootstrapPageIsNotTreatedAsAnEmptyCatalog() = runTest {
    server.enqueue(MockResponse().setBody("<html>Unsupported browser or changed configuration</html>"))
    assertEquals(CatalogResult.Failure(SourceFailure.INVALID_RESPONSE), source.search("lofi"))
    assertEquals(1, server.requestCount)
  }

  @Test
  fun anUnrecognizedJsonResponseIsNotTreatedAsAnEmptyCatalog() = runTest {
    server.enqueue(MockResponse().setBody("""
      <script>ytcfg.set({"INNERTUBE_CONTEXT":{"client":{"clientVersion":"test-version"}}});</script>
    """))
    server.enqueue(MockResponse().setBody("{}"))
    assertEquals(CatalogResult.Failure(SourceFailure.INVALID_RESPONSE), source.search("lofi"))
  }
}
