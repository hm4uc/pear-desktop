package com.hm4uc.pear.data.source

import com.hm4uc.pear.domain.music.BrowseItem
import com.hm4uc.pear.domain.music.BrowsePage
import com.hm4uc.pear.domain.music.BrowseResult
import com.hm4uc.pear.domain.music.BrowseTarget
import com.hm4uc.pear.domain.music.CollectionKind
import com.hm4uc.pear.domain.music.RadioResult
import com.hm4uc.pear.domain.music.SearchKind
import kotlinx.coroutines.runBlocking

/** Opt-in live check of guest browsing; prints shapes and counts only. */
object LiveBrowseProbe {
  @JvmStatic
  fun main(args: Array<String>) = runBlocking {
    // Pass a language code to check parsing of localized responses.
    val language = args.firstOrNull() ?: "en"
    YouTubeMusicSource(language = { language }).use { source ->
      suspend fun page(label: String, result: BrowseResult): BrowsePage {
        check(result is BrowseResult.Success) { "$label failed: $result" }
        val page = result.page
        println("$label: header=${page.header != null} filters=${page.filters.size} shelves=" + page.shelves.joinToString { shelf ->
          val songs = shelf.items.count { it is BrowseItem.Song }
          "[list=${shelf.isList} songs=$songs collections=${shelf.items.size - songs}]"
        })
        check(page.shelves.isNotEmpty()) { "$label returned nothing usable" }
        return page
      }
      fun BrowsePage.first(kind: CollectionKind) = shelves.flatMap { it.items }
        .filterIsInstance<BrowseItem.Collection>().first { it.kind == kind }.target

      val home = page("home", source.browse(BrowseTarget.Home))
      home.filters.firstOrNull()?.let { page("home chip", source.browse(it.target)) }
      val explore = page("explore", source.browse(BrowseTarget.Explore))
      page("category", source.browse(explore.first(CollectionKind.CATEGORY)))
      val albums = page("find albums", source.find("coldplay", SearchKind.ALBUMS))
      val artists = page("find artists", source.find("coldplay", SearchKind.ARTISTS))
      val playlists = page("find playlists", source.find("coldplay", SearchKind.PLAYLISTS))
      page("album", source.browse(albums.first(CollectionKind.ALBUM)))
      page("artist", source.browse(artists.first(CollectionKind.ARTIST)))
      val playlist = page("playlist", source.browse(playlists.first(CollectionKind.PLAYLIST)))
      val pagedList = if (playlist.shelves.any { it.nextSongs != null }) playlist else {
        val candidates = page("long playlists", source.find("1000 songs", SearchKind.PLAYLISTS))
        candidates.shelves.flatMap { it.items }.filterIsInstance<BrowseItem.Collection>().take(4)
          .firstNotNullOfOrNull { item ->
            (source.browse(item.target) as? BrowseResult.Success)?.page?.takeIf { p -> p.shelves.any { it.nextSongs != null } }
          }
      }
      val cursor = pagedList?.shelves?.firstNotNullOfOrNull { it.nextSongs }
      if (cursor == null) println("playlist continuation: no multi-page sample")
      else check(page("playlist continuation", source.browse(cursor)).shelves.single().items.isNotEmpty())
      val seed = playlist.shelves.flatMap { it.items }.filterIsInstance<BrowseItem.Song>().first().track
      val radio = source.radio(seed)
      check(radio is RadioResult.Success) { "radio failed: $radio" }
      println("radio: tracks=${radio.radio.tracks.size} related=${radio.radio.related != null}")
      radio.radio.related?.let { page("related", source.browse(it)) }
      println("suggestions: ${source.suggestions("coldp").size}")
    }
  }
}
