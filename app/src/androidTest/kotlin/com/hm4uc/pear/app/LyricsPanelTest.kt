package com.hm4uc.pear.app

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hm4uc.pear.app.designsystem.PearTheme
import com.hm4uc.pear.app.feature.player.LyricsPanel
import com.hm4uc.pear.app.feature.player.LyricsViewModel
import com.hm4uc.pear.domain.lyrics.LyricLine
import com.hm4uc.pear.domain.lyrics.LyricWord
import com.hm4uc.pear.domain.lyrics.Lyrics
import com.hm4uc.pear.domain.lyrics.LyricsProvider
import com.hm4uc.pear.domain.lyrics.LyricsResult
import com.hm4uc.pear.domain.lyrics.SongLyrics
import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.playback.PlaybackController
import com.hm4uc.pear.domain.playback.PlaybackSnapshot
import com.hm4uc.pear.domain.playback.PlaybackStatus
import com.hm4uc.pear.domain.playback.QueueEntryId
import com.hm4uc.pear.domain.playback.RepeatMode
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LyricsPanelTest {
  @get:Rule val compose = createComposeRule()

  @Test
  fun sessionPositionSelectsLineAndTappingLineSeeksSameController() {
    val controller = TestController()
    showLyrics(controller)
    compose.onNodeWithText("Line 2").assertIsSelected().performClick()
    assertEquals(2_000L, controller.lastSeek)
    compose.runOnIdle { controller.state.value = controller.state.value.copy(positionMs = 4_500) }
    compose.onNodeWithText("Line 4").assertIsSelected()
  }

  @Test
  fun manualScrollStopsFollowingUntilUserRequestsItAgain() {
    val controller = TestController()
    showLyrics(controller)
    compose.onNode(hasScrollAction()).performTouchInput { swipeUp() }
    val label = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
      .targetContext.getString(R.string.follow_lyrics)
    compose.onNodeWithText(label).performClick()
    compose.onNodeWithText(label).assertIsNotDisplayed()
    compose.onNodeWithText("Line 2").assertIsSelected()
  }

  @Test
  fun largeTextInShortWindowStillExposesTheActiveLine() {
    val controller = TestController()
    showLyrics(controller, compact = true)
    compose.onNodeWithText("Line 2").assertIsDisplayed().assertIsSelected().performClick()
    assertEquals(2_000L, controller.lastSeek)
  }

  @Test
  fun timestampsAndWordHighlightFollowSessionAcrossASeekIntoAnInterlude() {
    val controller = TestController()
    val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
    showLyrics(controller, lines = listOf(LyricLine(0, 2_000, ""),
      LyricLine(2_000, null, "One two", listOf(LyricWord(2_000, "One", 0), LyricWord(2_400, "two", 4)))))
    compose.onNodeWithText(context.getString(R.string.lyric_timestamps)).performClick()
    val node = compose.onNodeWithText("[0:02] One two").assertIsSelected().fetchSemanticsNode()
    val text = node.config[SemanticsProperties.Text].single()
    val range = text.spanStyles.single()
    assertEquals("two", text.text.substring(range.start, range.end))
    compose.runOnIdle { controller.state.value = controller.state.value.copy(positionMs = 500) }
    compose.onNodeWithText("[0:00] " + context.getString(R.string.lyric_interlude)).assertIsSelected()
  }

  private fun showLyrics(controller: TestController, compact: Boolean = false,
    lines: List<LyricLine> = (0..40).map { LyricLine(it * 1_000L, 1_000L, "Line $it") }) {
    val lyrics = SongLyrics(synced = Lyrics(lines = lines))
    val model = LyricsViewModel(LyricsProvider { LyricsResult.Found(lyrics) })
    compose.setContent {
      val density = LocalDensity.current
      CompositionLocalProvider(LocalDensity provides Density(density.density, if (compact) 2f else density.fontScale)) {
        PearTheme { LyricsPanel(controller, model, if (compact) Modifier.height(160.dp) else Modifier) }
      }
    }
    compose.waitUntil(5_000) { model.state.value.result is LyricsResult.Found }
    compose.waitForIdle()
  }

  private class TestController : PlaybackController {
    override val state = MutableStateFlow(PlaybackSnapshot(
      track = Track("fixture", "Lyrics fixture", "Test artist", durationMs = 60_000),
      status = PlaybackStatus.PAUSED, positionMs = 2_500, durationMs = 60_000, canSeek = true,
    ))
    var lastSeek: Long? = null
    override fun seekTo(positionMs: Long) { lastSeek = positionMs }
    private fun unexpected(): Nothing = error("Lyrics must only seek and observe the existing session")
    override fun play(track: Track) = unexpected()
    override fun playQueue(tracks: List<Track>, startIndex: Int) = unexpected()
    override fun pause() = unexpected()
    override fun resume() = unexpected()
    override fun enqueue(track: Track): QueueEntryId = unexpected()
    override fun playNext(track: Track): QueueEntryId = unexpected()
    override fun appendToQueue(tracks: List<Track>) = unexpected()
    override fun selectEntry(id: QueueEntryId) = unexpected()
    override fun removeEntry(id: QueueEntryId) = unexpected()
    override fun moveEntry(id: QueueEntryId, toIndex: Int) = unexpected()
    override fun next() = unexpected()
    override fun previous() = unexpected()
    override fun setShuffle(enabled: Boolean) = unexpected()
    override fun setRepeatMode(mode: RepeatMode) = unexpected()
    override fun retry() = unexpected()
    override fun setSpeed(speed: Float) = unexpected()
    override fun setVolumeLevel(level: Float) = unexpected()
    override fun setSkipSilence(enabled: Boolean) = unexpected()
    override fun setSleepTimer(durationMs: Long?) = unexpected()
  }
}
