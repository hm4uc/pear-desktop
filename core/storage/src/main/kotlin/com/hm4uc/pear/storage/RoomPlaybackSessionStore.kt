package com.hm4uc.pear.storage

import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.playback.PlaybackSessionStore
import com.hm4uc.pear.domain.playback.QueueEntry
import com.hm4uc.pear.domain.playback.QueueEntryId
import com.hm4uc.pear.domain.playback.RepeatMode
import com.hm4uc.pear.domain.playback.SavedPlaybackSession

class RoomPlaybackSessionStore internal constructor(private val database: PearDatabase) : PlaybackSessionStore {
  override suspend fun load(): SavedPlaybackSession {
    val stored = database.playback().load()
    val state = stored.state
    return SavedPlaybackSession(
      entries = stored.entries.map { row -> QueueEntry(QueueEntryId(row.entryId), Track(
        row.trackId, row.title, row.artist, row.artworkUrl, row.durationMs, row.sourceId,
      )) },
      currentEntryId = state?.currentEntryId?.let(::QueueEntryId),
      positionMs = state?.positionMs ?: 0,
      shuffle = state?.shuffle ?: false,
      repeatMode = state?.repeatMode?.let { name -> RepeatMode.entries.firstOrNull { it.name == name } } ?: RepeatMode.OFF,
      speed = state?.speed ?: 1f,
      volumeLevel = state?.volumeLevel ?: 1f,
      skipSilence = state?.skipSilence ?: false,
    ).validated()
  }

  override suspend fun save(session: SavedPlaybackSession) {
    val valid = session.validated()
    database.playback().replace(
      valid.entries.mapIndexed { index, entry -> QueueRow(
        entry.id.value, index, entry.track.id, entry.track.sourceId,
        entry.track.title, entry.track.artist, entry.track.artworkUrl, entry.track.durationMs,
      ) },
      SessionRow(currentEntryId = valid.currentEntryId?.value, positionMs = valid.positionMs, shuffle = valid.shuffle, repeatMode = valid.repeatMode.name,
        speed = valid.speed, volumeLevel = valid.volumeLevel, skipSilence = valid.skipSilence),
    )
  }
}
