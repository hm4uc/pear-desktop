package com.hm4uc.pear.data.source

import okhttp3.OkHttpClient
import okhttp3.Request

object LiveRangeResumeProbe {
  @JvmStatic fun main(args: Array<String>) {
    val audio = NewPipeStreamResolver().resolveBlocking("lYBUbBu4W08")
    val client = OkHttpClient()
    listOf(0L, 2_400_000L).forEach { offset ->
      val builder = Request.Builder().url(audio.uri).header("Range", "bytes=$offset-${offset + 1023}")
      audio.headers.forEach { (key, value) -> builder.header(key, value) }
      client.newCall(builder.build()).execute().use { response ->
        val count = response.body?.byteStream()?.readNBytes(1024)?.size ?: 0
        println("Live range offset=$offset: status=${response.code}, bytes=$count, mime=${response.header("Content-Type")}")
        check(response.code == 206 && count == 1024) { "The ranged stream request failed." }
      }
    }
    client.connectionPool.evictAll()
    client.dispatcher.executorService.shutdown()
  }
}
