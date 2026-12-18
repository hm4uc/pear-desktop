package com.hm4uc.pear.app.feature.player

import com.hm4uc.pear.domain.music.BrowseResult
import com.hm4uc.pear.domain.music.BrowseTarget
import com.hm4uc.pear.domain.music.MusicBrowse
import com.hm4uc.pear.domain.music.Radio
import com.hm4uc.pear.domain.music.RadioResult
import com.hm4uc.pear.domain.music.SearchKind
import com.hm4uc.pear.domain.music.SourceFailure
import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.playback.PlaybackController
import com.hm4uc.pear.domain.playback.PlaybackSnapshot
import com.hm4uc.pear.domain.playback.QueueEntry
import com.hm4uc.pear.domain.playback.QueueEntryId
import com.hm4uc.pear.domain.playback.RepeatMode
import com.hm4uc.pear.domain.settings.AppLanguage
import com.hm4uc.pear.domain.settings.AudioQuality
import com.hm4uc.pear.domain.settings.ThemeMode
import com.hm4uc.pear.domain.settings.UserPreferences
import com.hm4uc.pear.domain.settings.UserPreferencesStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val seed = Track("seed", "Seed", "Artist")
  private val similar = Track("similar", "Similar", "Artist")

  @Before fun setUp() = Dispatchers.setMain(dispatcher)
  @After fun tearDown() = Dispatchers.resetMain()

  @Test
  fun autoplayLinesUpSimilarSongsWithoutRepeatingTheSeed() = runTest(dispatcher) {
    val controller = FakeController()
    model(controller, FakeBrowse(RadioResult.Success(Radio(listOf(seed, similar))))).play(seed)
    advanceUntilIdle()
    assertEquals(listOf("seed", "similar"), controller.queued())
  }

  @Test
  fun autoplayOffPlaysOnlyTheChosenSongButRadioStillWorks() = runTest(dispatcher) {
    val controller = FakeController()
    val model = model(controller, FakeBrowse(RadioResult.Success(Radio(listOf(seed, similar)))), autoplay = false)
    model.play(seed)
    advanceUntilIdle()
    assertEquals(listOf("seed"), controller.queued())
    model.startRadio(seed)
    advanceUntilIdle()
    assertEquals(listOf("seed", "similar"), controller.queued())
  }

  @Test
  fun aSlowRadioForAnEarlierSongNeverReachesTheNewerQueue() = runTest(dispatcher) {
    val controller = FakeController()
    val slow = CompletableDeferred<RadioResult>()
    val model = model(controller, FakeBrowse(pending = slow))
    model.play(seed)
    advanceUntilIdle()
    controller.playQueue(listOf(similar, seed), 0)
    slow.complete(RadioResult.Success(Radio(listOf(Track("late", "Late", "Artist")))))
    advanceUntilIdle()
    assertEquals(listOf("similar", "seed"), controller.queued())
  }

  @Test
  fun onlyAnExplicitRadioRequestReportsFailure() = runTest(dispatcher) {
    val model = model(FakeController(), FakeBrowse(RadioResult.Failure(SourceFailure.NETWORK)))
    model.play(seed)
    advanceUntilIdle()
    assertFalse(model.radioFailed.value)
    model.startRadio(seed)
    advanceUntilIdle()
    assertTrue(model.radioFailed.value)
  }

  private fun model(controller: PlaybackController, browse: MusicBrowse, autoplay: Boolean = true) =
    PlayViewModel(controller, browse, FakePreferences(autoplay))

  private class FakePreferences(autoplay: Boolean) : UserPreferencesStore {
    override val preferences = MutableStateFlow(UserPreferences(autoplay = autoplay))
    override suspend fun setTheme(theme: ThemeMode) = Unit
    override suspend fun setLanguage(language: AppLanguage) = Unit
    override suspend fun setDownloadsWifiOnly(enabled: Boolean) = Unit
    override suspend fun setAutoplay(enabled: Boolean) = Unit
    override suspend fun setAudioQuality(quality: AudioQuality) = Unit
    override suspend fun setBassBoost(enabled: Boolean) = Unit
    override suspend fun setAudioCompressor(enabled: Boolean) = Unit
    override suspend fun setSkipNonMusicSegments(enabled: Boolean) = Unit
  }

  private class FakeBrowse(
    private val result: RadioResult? = null,
    private val pending: CompletableDeferred<RadioResult>? = null,
  ) : MusicBrowse {
    override suspend fun radio(track: Track) = result ?: pending!!.await()
    override suspend fun browse(target: BrowseTarget): BrowseResult = error("unused")
    override suspend fun find(query: String, kind: SearchKind): BrowseResult = error("unused")
    override suspend fun suggestions(query: String): List<String> = error("unused")
  }

  private class FakeController : PlaybackController {
    override val state = MutableStateFlow(PlaybackSnapshot())
    private var next = 0
    fun queued() = state.value.queue.map { it.track.id }
    private fun entry(track: Track) = QueueEntry(QueueEntryId("${next++}"), track)
    override fun play(track: Track) = playQueue(listOf(track), 0)
    override fun playQueue(tracks: List<Track>, startIndex: Int) {
      state.value = state.value.copy(queue = tracks.map(::entry))
    }
    override fun appendToQueue(tracks: List<Track>) {
      state.value = state.value.copy(queue = state.value.queue + tracks.map(::entry))
    }
    override fun pause() = Unit
    override fun resume() = Unit
    override fun seekTo(positionMs: Long) = Unit
    override fun enqueue(track: Track) = entry(track).id
    override fun playNext(track: Track) = entry(track).id
    override fun selectEntry(id: QueueEntryId) = Unit
    override fun removeEntry(id: QueueEntryId) = Unit
    override fun moveEntry(id: QueueEntryId, toIndex: Int) = Unit
    override fun next() = Unit
    override fun previous() = Unit
    override fun setShuffle(enabled: Boolean) = Unit
    override fun setRepeatMode(mode: RepeatMode) = Unit
    override fun retry() = Unit
    override fun setSpeed(speed: Float) = Unit
    override fun setVolumeLevel(level: Float) = Unit
    override fun setSkipSilence(enabled: Boolean) = Unit
    override fun setSleepTimer(durationMs: Long?) = Unit
  }
}
