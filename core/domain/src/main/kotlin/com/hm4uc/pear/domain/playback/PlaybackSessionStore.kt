package com.hm4uc.pear.domain.playback

/** Durable metadata only. Playback intent and temporary stream URLs are never persisted. */
data class SavedPlaybackSession(
  val entries: List<QueueEntry> = emptyList(),
  val currentEntryId: QueueEntryId? = null,
  val positionMs: Long = 0,
  val shuffle: Boolean = false,
  val repeatMode: RepeatMode = RepeatMode.OFF,
  val speed: Float = 1f,
  val volumeLevel: Float = 1f,
  val skipSilence: Boolean = false,
) {
  fun validated(): SavedPlaybackSession {
    val valid = entries.filter { it.id.value.isNotBlank() && it.track.id.isNotBlank() && it.track.sourceId.isNotBlank() }
      .distinctBy { it.id }
    val selected = currentEntryId?.takeIf { id -> valid.any { it.id == id } } ?: valid.firstOrNull()?.id
    return copy(
      entries = valid,
      currentEntryId = selected,
      positionMs = if (selected != null && selected == currentEntryId) positionMs.coerceAtLeast(0) else 0,
      speed = if (speed.isFinite()) speed.coerceIn(0.25f, 3f) else 1f,
      volumeLevel = if (volumeLevel.isFinite()) volumeLevel.coerceIn(0f, 1f) else 1f,
    )
  }
}

interface PlaybackSessionStore {
  suspend fun load(): SavedPlaybackSession
  suspend fun save(session: SavedPlaybackSession)
}
