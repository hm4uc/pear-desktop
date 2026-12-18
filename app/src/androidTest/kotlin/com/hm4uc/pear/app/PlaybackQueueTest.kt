package com.hm4uc.pear.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.playback.PlaybackSnapshot
import com.hm4uc.pear.domain.playback.RepeatMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaybackQueueTest {
  @Test
  fun mediaSessionOwnsDuplicateEntriesOrderingNavigationAndModes() = runBlocking {
    val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as PearApplication
    val playback = app.playbackController
    val observation = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    observation.launch { playback.state.collect {} }
    suspend fun await(label: String, predicate: (PlaybackSnapshot) -> Boolean): PlaybackSnapshot =
      withTimeoutOrNull(15_000) { playback.state.first(predicate) }
        ?: throw AssertionError("$label: ${playback.state.value}")
    var completed = false
    try {
      val song = Track("abcdefghijk", "Queue test", "Artist")
      val first = playback.enqueue(song)
      val second = playback.enqueue(song)
      val third = playback.enqueue(song.copy(id = "lmnopqrstuv"))
      val ids = setOf(first, second, third)
      await("three enqueues acknowledged") { it.queue.any { entry -> entry.id == third } }
      playback.state.value.queue.filter { it.id !in ids }.forEach { playback.removeEntry(it.id) }
      await("queue size") { it.queue.size == 3 }
      assertEquals(3, playback.state.value.queue.map { it.id }.distinct().size)
      playback.moveEntry(second, 0)
      await("move second to first") { it.queue.first().id == second }
      assertEquals(first, playback.state.value.currentEntryId)
      playback.next()
      await("next") { it.currentEntryId == third }
      playback.previous()
      await("previous") { it.currentEntryId == first }
      playback.removeEntry(second)
      await("remove") { it.queue.size == 2 }
      assertEquals(listOf(first, third), playback.state.value.queue.map { it.id })
      val upNext = playback.playNext(song.copy(id = "wxyzabcdefg"))
      await("play next") { it.queue.any { entry -> entry.id == upNext } }
      assertEquals(listOf(first, upNext, third), playback.state.value.queue.map { it.id })
      playback.appendToQueue(listOf(song, song))
      await("append") { it.queue.size == 5 }
      assertEquals(listOf(first, upNext, third), playback.state.value.queue.take(3).map { it.id })
      (playback.state.value.queue.drop(3).map { it.id } + upNext).forEach { playback.removeEntry(it) }
      await("back to two entries") { it.queue.size == 2 }
      playback.setShuffle(true)
      playback.setRepeatMode(RepeatMode.ONE)
      await("modes") { it.shuffle && it.repeatMode == RepeatMode.ONE }
      playback.setSpeed(1.5f)
      playback.setVolumeLevel(0.5f)
      playback.setSkipSilence(true)
      await("audio controls") { it.speed == 1.5f && kotlin.math.abs(it.volumeLevel - 0.5f) < 0.001 && it.skipSilence }
      playback.setSleepTimer(1_000)
      await("timer starts") { it.sleepTimerRemainingMs != null }
      await("timer expires") { it.sleepTimerRemainingMs == null }
      assertTrue(playback.state.value.queue.map { it.id }.containsAll(listOf(first, third)))
      withTimeout(15_000) {
        while (app.playbackSessionStore.load().let { it.entries.size != 2 || !it.shuffle || it.repeatMode != RepeatMode.ONE }) delay(50)
      }
      completed = true
    } finally {
      playback.pause()
      playback.state.value.queue.forEach { playback.removeEntry(it.id) }
      playback.setShuffle(false)
      playback.setRepeatMode(RepeatMode.OFF)
      playback.setSpeed(1f)
      playback.setVolumeLevel(1f)
      playback.setSkipSilence(false)
      playback.setSleepTimer(null)
      val clean = withTimeoutOrNull(5_000) { playback.state.first { it.queue.isEmpty() && !it.shuffle && it.repeatMode == RepeatMode.OFF } }
      val saved = withTimeoutOrNull(5_000) { while (app.playbackSessionStore.load().entries.isNotEmpty()) delay(50); true }
      observation.cancel()
      if (completed) {
        assertTrue("The session must be cleaned before another test", clean != null)
        assertEquals(true, saved)
      }
    }
  }
}
