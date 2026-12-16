package com.hm4uc.pear.domain.music

data class Track(
  val id: String,
  val title: String,
  val artist: String,
  val artworkUrl: String? = null,
  val durationMs: Long? = null,
  val sourceId: String = "youtube-music",
)

