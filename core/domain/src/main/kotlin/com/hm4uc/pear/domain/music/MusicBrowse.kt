package com.hm4uc.pear.domain.music

/** Where a browse page comes from. Page ids and params are opaque to everyone but the source. */
sealed interface BrowseTarget {
  data object Home : BrowseTarget
  data object Explore : BrowseTarget
  data class Page(val id: String, val params: String? = null) : BrowseTarget
  data class NextSongs(val token: String) : BrowseTarget
}

enum class CollectionKind { ALBUM, PLAYLIST, ARTIST, CATEGORY }

enum class SearchKind { ALBUMS, ARTISTS, PLAYLISTS }

/** Icons the source attaches to category buttons such as Explore's entry points. */
enum class CategoryIcon { NEW_RELEASES, CHARTS, MOODS }

sealed interface BrowseItem {
  data class Song(val track: Track) : BrowseItem
  /** [accentArgb] is the source's category colour as 0xAARRGGBB, when it has one. */
  data class Collection(
    val target: BrowseTarget.Page,
    val kind: CollectionKind,
    val title: String,
    val subtitle: String = "",
    val artworkUrl: String? = null,
    val accentArgb: Long? = null,
    val icon: CategoryIcon? = null,
  ) : BrowseItem
}

/** [isList] marks an ordered track list, as opposed to a row of suggestions. */
data class BrowseShelf(
  val title: String,
  val items: List<BrowseItem>,
  val isList: Boolean = false,
  val more: BrowseTarget.Page? = null,
  val nextSongs: BrowseTarget.NextSongs? = null,
)

data class BrowseHeader(
  val title: String,
  val subtitle: String = "",
  val detail: String = "",
  val artworkUrl: String? = null,
  val isArtist: Boolean = false,
)

data class BrowseFilter(val title: String, val target: BrowseTarget.Page)

data class BrowsePage(
  val header: BrowseHeader? = null,
  val shelves: List<BrowseShelf> = emptyList(),
  val filters: List<BrowseFilter> = emptyList(),
  val kind: CollectionKind? = null,
)

sealed interface BrowseResult {
  data class Success(val page: BrowsePage) : BrowseResult
  data class Failure(val reason: SourceFailure) : BrowseResult
}

data class Radio(val tracks: List<Track>, val related: BrowseTarget.Page? = null)

sealed interface RadioResult {
  data class Success(val radio: Radio) : RadioResult
  data class Failure(val reason: SourceFailure) : RadioResult
}

interface MusicBrowse {
  suspend fun browse(target: BrowseTarget): BrowseResult
  suspend fun find(query: String, kind: SearchKind): BrowseResult
  /** Best effort: an empty list when the source cannot help. */
  suspend fun suggestions(query: String): List<String>
  suspend fun radio(track: Track): RadioResult
}
