package com.hm4uc.pear.playback

import android.net.Uri
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.ByteArrayDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StableUriDataSourceTest {
  @Test
  fun downloadCacheContainsBytesAndStableMetadataWithoutTheSignedUrl() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val directory = File(context.cacheDir, "cache-test-${UUID.randomUUID()}")
    val database = StandaloneDatabaseProvider(context)
    val cache = SimpleCache(directory, NoOpCacheEvictor(), database)
    try {
      val stable = Uri.parse("pear://youtube-music/abcdefghijk")
      val source = object : DataSource by ByteArrayDataSource(ByteArray(1024) { 1 }) {
        override fun getUri(): Uri = Uri.parse("https://example.com/audio?signature=synthetic-secret")
      }
      val factory = CacheDataSource.Factory().setCache(cache).setUpstreamDataSourceFactory { StableUriDataSource(source) }
      CacheWriter(factory.createDataSource(), DataSpec.Builder().setUri(stable).setKey("test-track").build(), null, null).cache()
      assertEquals(1024, cache.getCachedBytes("test-track", 0, 1024))
      assertNull(cache.getContentMetadata("test-track").get(ContentMetadata.KEY_REDIRECTED_URI, null as String?))
    } finally {
      cache.release()
      database.close()
      directory.deleteRecursively()
    }
  }
}
