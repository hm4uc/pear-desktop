package com.hm4uc.pear.data.source

import com.hm4uc.pear.domain.music.BrowseItem
import com.hm4uc.pear.domain.music.BrowseTarget
import com.hm4uc.pear.domain.music.CategoryIcon
import com.hm4uc.pear.domain.music.CollectionKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowseParserTest {
  @Test
  fun playlistContinuationsPreserveDuplicateSongsAndOnlyFollowTheShelfCursor() {
    val row = """{"musicResponsiveListItemRenderer":{"playlistItemData":{"videoId":"same"},"flexColumns":[${flex(runs("Song"))}]}}"""
    val cursor = """{"continuationItemRenderer":{"continuationEndpoint":{"continuationCommand":{"token":"more"}}}}"""
    val first = BrowseParser.page(parse("""{"musicPlaylistShelfRenderer":{"contents":[$row,$cursor]}}"""))
    assertEquals(BrowseTarget.NextSongs("more"), first.shelves.single().nextSongs)
    val next = BrowseParser.nextSongs(parse("""{"onResponseReceivedActions":[{"appendContinuationItemsAction":{"continuationItems":[$row,$row]}}]}"""))!!
    assertEquals(2, next.items.size)
    assertNull(next.nextSongs)
    val legacy = BrowseParser.nextSongs(parse("""{"continuationContents":{"musicPlaylistShelfContinuation":{"contents":[$row],
      "continuations":[{"nextContinuationData":{"continuation":"again"}}]}}}"""))!!
    assertEquals(BrowseTarget.NextSongs("again"), legacy.nextSongs)
    assertNull(BrowseParser.nextSongs(parse("""{"unrecognized":[]}""")))
  }
  private fun parse(text: String) = Json.parseToJsonElement(text).jsonObject

  private fun browse(id: String, type: String) =
    """{"browseEndpoint":{"browseId":"$id","browseEndpointContextSupportedConfigs":{"browseEndpointContextMusicConfig":{"pageType":"MUSIC_PAGE_TYPE_$type"}}}}"""

  private fun runs(vararg texts: String) = """{"runs":[${texts.joinToString(",") { """{"text":"$it"}""" }}]}"""

  private fun flex(text: String) = """{"musicResponsiveListItemFlexColumnRenderer":{"text":$text}}"""

  @Test
  fun albumRowsInheritArtistAndArtworkFromThePageHeader() {
    val page = BrowseParser.page(parse("""
      {"contents":{"a":{"musicResponsiveHeaderRenderer":{
          "title":${runs("Parachutes")},"straplineTextOne":${runs("Coldplay")},"subtitle":${runs("Album", " • ", "2000")},
          "secondSubtitle":${runs("10 songs")},
          "thumbnail":{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[{"url":"https://lh3.googleusercontent.com/x=w60-h60-l90","width":60}]}}}}},
        "b":{"musicShelfRenderer":{"contents":[{"musicResponsiveListItemRenderer":{
          "playlistItemData":{"videoId":"song-one"},
          "flexColumns":[${flex(runs("Yellow"))},${flex("""{}""")}],
          "fixedColumns":[{"musicResponsiveListItemFixedColumnRenderer":{"text":${runs("4:29")}}}]
        }}]}}}}
    """))

    assertEquals("Parachutes", page.header!!.title)
    assertEquals("Coldplay • Album • 2000", page.header!!.subtitle)
    val shelf = page.shelves.single()
    assertTrue(shelf.isList)
    val track = (shelf.items.single() as BrowseItem.Song).track
    assertEquals("Coldplay", track.artist)
    assertEquals(269_000L, track.durationMs)
    assertEquals("https://lh3.googleusercontent.com/x=w544-h544-l90", track.artworkUrl)
  }

  @Test
  fun carouselKeepsSongsCollectionsAndCategoriesApartAndSkipsUnknownRenderers() {
    val page = BrowseParser.page(parse("""
      {"contents":{"musicCarouselShelfRenderer":{
        "header":{"musicCarouselShelfBasicHeaderRenderer":{"title":${runs("Mixed")},
          "moreContentButton":{"buttonRenderer":{"navigationEndpoint":${browse("MOREpage", "PLAYLIST")}}}}},
        "contents":[
          {"musicTwoRowItemRenderer":{"title":${runs("A video")},"subtitle":${runs("Singer", " • ", "1M views")},
            "navigationEndpoint":{"watchEndpoint":{"videoId":"video-one"}}}},
          {"musicTwoRowItemRenderer":{"title":${runs("An album")},"subtitle":${runs("Single")},
            "navigationEndpoint":${browse("MPREb_1", "ALBUM")}}},
          {"musicNavigationButtonRenderer":{"buttonText":${runs("Chill")},"solid":{"leftStripeColor":4288988671},
            "clickCommand":{"browseEndpoint":{"browseId":"moods","params":"abc"}}}},
          {"musicNavigationButtonRenderer":{"buttonText":${runs("Charts")},"iconStyle":{"icon":{"iconType":"TRENDING_UP"}},
            "clickCommand":{"browseEndpoint":{"browseId":"charts"}}}},
          {"somethingNewRenderer":{}}
        ]}}}
    """))

    val shelf = page.shelves.single()
    assertEquals("Mixed", shelf.title)
    assertEquals(BrowseTarget.Page("MOREpage"), shelf.more)
    assertEquals(4, shelf.items.size)
    assertEquals("Singer", (shelf.items[0] as BrowseItem.Song).track.artist)
    assertEquals(CollectionKind.ALBUM, (shelf.items[1] as BrowseItem.Collection).kind)
    val category = shelf.items[2] as BrowseItem.Collection
    assertEquals(BrowseTarget.Page("moods", "abc"), category.target)
    assertEquals(4288988671L, category.accentArgb)
    assertNull(category.icon)
    val charts = shelf.items[3] as BrowseItem.Collection
    assertEquals(CategoryIcon.CHARTS, charts.icon)
    assertNull(charts.accentArgb)
  }

  @Test
  fun homeChipsBecomeFiltersAndAnEmptyShelfIsDropped() {
    val page = BrowseParser.page(parse("""
      {"contents":{
        "chips":[{"chipCloudChipRenderer":{"text":${runs("Relax")},
          "navigationEndpoint":{"browseEndpoint":{"browseId":"FEmusic_home","params":"relax"}}}}],
        "empty":{"musicCarouselShelfRenderer":{"contents":[]}}}}
    """))

    assertEquals("Relax", page.filters.single().title)
    assertEquals(BrowseTarget.Page("FEmusic_home", "relax"), page.filters.single().target)
    assertTrue(page.shelves.isEmpty())
    assertNull(page.header)
  }

  @Test
  fun radioReadsTheUpNextPanelAndTheRelatedTab() {
    val radio = BrowseParser.radio(parse("""
      {"tabs":[{"tabRenderer":{"title":"Related","endpoint":${browse("MPTRt_1", "TRACK_RELATED")}}}],
       "playlistPanelRenderer":{"contents":[
         {"playlistPanelVideoRenderer":{"videoId":"seed","title":${runs("Seed")},
           "longBylineText":${runs("Singer", " • ", "5M views")},"lengthText":${runs("2:53")}}},
         {"playlistPanelVideoWrapperRenderer":{"primaryRenderer":{"playlistPanelVideoRenderer":{
           "videoId":"next","title":${runs("Next")},"longBylineText":${runs("Other")}}}}},
         {"automixPreviewVideoRenderer":{}}
       ]}}
    """))

    assertEquals(listOf("seed", "next"), radio.tracks.map { it.id })
    assertEquals("Singer", radio.tracks.first().artist)
    assertEquals(173_000L, radio.tracks.first().durationMs)
    assertEquals("MPTRt_1", radio.related!!.id)
  }
}
