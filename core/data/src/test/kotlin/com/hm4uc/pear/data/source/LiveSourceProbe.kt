package com.hm4uc.pear.data.source

import com.hm4uc.pear.domain.music.CatalogResult
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request

/** Explicit opt-in network probe; excluded from the deterministic unit-test suite. */
object LiveSourceProbe {
  @JvmStatic
  fun main(args: Array<String>) = runBlocking {
    val query = args.firstOrNull() ?: "lofi hip hop"
    val catalog = YouTubeMusicSource()
    val first = catalog.search(query)
    check(first is CatalogResult.Success) { "Live search failed: $first" }
    check(first.page.tracks.isNotEmpty()) { "Live search returned no tracks." }
    println("Live metadata: ${first.page.tracks.size} tracks")
    first.page.nextCursor?.let { cursor ->
      val next = catalog.search(query, cursor)
      check(next is CatalogResult.Success) { "Live pagination failed: $next" }
      println("Live pagination: ${next.page.tracks.size} tracks")
    }
    val resolver = NewPipeStreamResolver()
    val audio = resolver.resolve(first.page.tracks.first().id)
    println("Live extraction: $audio")
    val saver = resolver.resolve(first.page.tracks.first().id, lowBitrate = true)
    check(saver.bitrateKbps <= audio.bitrateKbps) { "Data saver chose a higher bitrate than high quality." }
    println("Live data saver: $saver")
    val request = Request.Builder().url(audio.uri).header("Range", "bytes=0-1023").apply {
      audio.headers.forEach { (key, value) -> header(key, value) }
    }.build()
    OkHttpClient().newCall(request).execute().use { response ->
      check(response.isSuccessful) { "Audio range request failed with HTTP ${response.code}." }
      val bytes = ByteArray(1024)
      val count = response.body?.byteStream()?.read(bytes) ?: -1
      check(count > 0) { "Audio response is empty." }
      check(!String(bytes, 0, minOf(count, 30)).trimStart().startsWith("<")) { "Source returned HTML instead of audio." }
      println("Live audio range: HTTP ${response.code}, $count bytes, ${response.header("Content-Type")}")
    }
    catalog.close()
  }
}
