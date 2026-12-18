package com.hm4uc.pear.data.source

import com.hm4uc.pear.domain.music.BrowseFilter
import com.hm4uc.pear.domain.music.BrowseHeader
import com.hm4uc.pear.domain.music.BrowseItem
import com.hm4uc.pear.domain.music.BrowsePage
import com.hm4uc.pear.domain.music.BrowseShelf
import com.hm4uc.pear.domain.music.BrowseTarget
import com.hm4uc.pear.domain.music.CategoryIcon
import com.hm4uc.pear.domain.music.CollectionKind
import com.hm4uc.pear.domain.music.Radio
import com.hm4uc.pear.domain.music.Track
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/** Maps the source's renderer tree onto domain pages. Unknown renderers are skipped, never guessed. */
internal object BrowseParser {
  const val SOURCE_ID = "youtube-music"
  private val DURATION = Regex("""\d+(?::[0-5]\d){1,2}""")
  private val ARTWORK_SIZE = Regex("""=w\d+-h\d+""")
  private val TYPE_LABELS = setOf("Song", "Video", "Bài hát")
  private val HEADERS = listOf(
    "musicResponsiveHeaderRenderer", "musicDetailHeaderRenderer",
    "musicImmersiveHeaderRenderer", "musicVisualHeaderRenderer", "musicHeaderRenderer",
  )
  private val SHELVES = setOf("musicCarouselShelfRenderer", "musicShelfRenderer", "musicPlaylistShelfRenderer", "gridRenderer")

  fun page(root: JsonObject): BrowsePage {
    val header = header(root)
    val shelves = findSections(root, SHELVES).mapNotNull { (kind, shelf) -> shelf(kind, shelf, header) }
    val filters = findObjects(root, "chipCloudChipRenderer").mapNotNull { chip ->
      val title = runsText(chip.obj("text"))
      val target = browseTarget(chip.obj("navigationEndpoint"))
      if (title.isBlank() || target == null) null else BrowseFilter(title, target)
    }
    return BrowsePage(header, shelves, filters)
  }

  fun radio(root: JsonObject): Radio {
    val panel = findObjects(root, "playlistPanelRenderer").firstOrNull()
    val tracks = panel?.array("contents").orEmpty().mapNotNull { item ->
      val row = item as? JsonObject ?: return@mapNotNull null
      val video = row.obj("playlistPanelVideoRenderer")
        ?: row.obj("playlistPanelVideoWrapperRenderer")?.obj("primaryRenderer")?.obj("playlistPanelVideoRenderer")
        ?: return@mapNotNull null
      val id = video.text("videoId") ?: return@mapNotNull null
      val title = runsText(video.obj("title")).ifBlank { return@mapNotNull null }
      val byline = runs(video.obj("longBylineText"))
      Track(
        id, title, artists(byline),
        artwork(video.obj("thumbnail")), duration(runsText(video.obj("lengthText"))), SOURCE_ID,
      )
    }.distinctBy { it.id }
    val related = findObjects(root, "tabRenderer")
      .mapNotNull { browseTarget(it.obj("endpoint")) }
      .firstOrNull { it.id.startsWith("MPTR") }
    return Radio(tracks, related)
  }

  fun suggestions(root: JsonObject): List<String> = findObjects(root, "searchSuggestionRenderer")
    .map { runsText(it.obj("suggestion")) }.filter { it.isNotBlank() }.distinct()

  /** A list row that plays a song, or null when the row is something else. */
  fun song(row: JsonObject, fallbackArtist: String = "", fallbackArtwork: String? = null): Track? {
    val id = row.obj("playlistItemData")?.text("videoId")
      ?: row.obj("navigationEndpoint")?.obj("watchEndpoint")?.text("videoId")
      ?: findObjects(row, "watchEndpoint").firstOrNull()?.text("videoId")
      ?: return null
    val columns = columns(row, "flexColumns", "musicResponsiveListItemFlexColumnRenderer")
    val title = columns.firstOrNull()?.joinToString("") { it.text("text").orEmpty() }?.takeIf { it.isNotBlank() } ?: return null
    val metadata = columns.getOrNull(1).orEmpty()
    val fixed = columns(row, "fixedColumns", "musicResponsiveListItemFixedColumnRenderer").flatten()
    val duration = (metadata + fixed).mapNotNull { it.text("text") }.lastOrNull { DURATION.matches(it) }
    return Track(
      id, title, artists(metadata).ifBlank { fallbackArtist },
      artwork(row.obj("thumbnail")) ?: fallbackArtwork, duration?.let(::duration), SOURCE_ID,
    )
  }

  private fun header(root: JsonObject): BrowseHeader? {
    for (key in HEADERS) {
      val header = findObjects(root, key).firstOrNull() ?: continue
      val title = runsText(header.obj("title")).ifBlank { continue }
      val isArtist = key == "musicImmersiveHeaderRenderer" || key == "musicVisualHeaderRenderer"
      val subtitle = listOf(runsText(header.obj("straplineTextOne")), runsText(header.obj("subtitle")))
        .filter { it.isNotBlank() }.joinToString(" • ")
      val detail = if (isArtist) runsText(header.obj("monthlyListenerCount")) else runsText(header.obj("secondSubtitle"))
      return BrowseHeader(title, subtitle, detail, header.obj("thumbnail")?.let(::artwork), isArtist)
    }
    return null
  }

  private fun shelf(kind: String, shelf: JsonObject, header: BrowseHeader?): BrowseShelf? {
    val isList = kind == "musicShelfRenderer" || kind == "musicPlaylistShelfRenderer"
    val heading = shelf.obj("header")?.let { findObjects(it, "musicCarouselShelfBasicHeaderRenderer").firstOrNull() }
    val gridHeading = shelf.obj("header")?.obj("gridHeaderRenderer")
    val title = runsText(heading?.obj("title") ?: gridHeading?.obj("title") ?: shelf.obj("title"))
    // Album rows carry neither artist nor artwork; both belong to the page header.
    val albumArtist = header?.takeUnless { it.isArtist }?.subtitle?.substringBefore(" • ").orEmpty()
    val contents = if (kind == "gridRenderer") shelf.array("items") else shelf.array("contents")
    val items = contents.mapNotNull { item(it, albumArtist, header?.takeUnless { h -> h.isArtist }?.artworkUrl) }
    if (items.isEmpty()) return null
    val more = heading?.obj("moreContentButton")?.obj("buttonRenderer")?.obj("navigationEndpoint")?.let(::browseTarget)
      ?: shelf.obj("bottomEndpoint")?.let(::browseTarget)
    return BrowseShelf(title, items, isList, more, if (isList) nextToken(shelf, contents) else null)
  }

  private fun nextToken(shelf: JsonObject, contents: List<JsonElement>): BrowseTarget.NextSongs? {
    val token = shelf.array("continuations").firstNotNullOfOrNull {
      (it as? JsonObject)?.obj("nextContinuationData")?.text("continuation")
    } ?: contents.firstNotNullOfOrNull {
      (it as? JsonObject)?.obj("continuationItemRenderer")?.obj("continuationEndpoint")
        ?.obj("continuationCommand")?.text("token")
    }
    return token?.takeIf { it.isNotBlank() }?.let(BrowseTarget::NextSongs)
  }

  fun nextSongs(root: JsonObject): BrowseShelf? {
    val continuation = root.obj("continuationContents")
    val shelf = continuation?.obj("musicPlaylistShelfContinuation") ?: continuation?.obj("musicShelfContinuation")
      ?: findObjects(root, "appendContinuationItemsAction").firstOrNull { it.containsKey("continuationItems") }
      ?: return null
    val contents = if (shelf.containsKey("continuationItems")) shelf.array("continuationItems") else shelf.array("contents")
    return BrowseShelf("", contents.mapNotNull { item(it, "", null) }, isList = true, nextSongs = nextToken(shelf, contents))
  }

  private fun item(element: JsonElement, fallbackArtist: String, fallbackArtwork: String?): BrowseItem? {
    val wrapper = element as? JsonObject ?: return null
    wrapper.obj("musicResponsiveListItemRenderer")?.let { row ->
      val columns = columns(row, "flexColumns", "musicResponsiveListItemFlexColumnRenderer")
      val collection = collection(
        row.obj("navigationEndpoint"),
        columns.firstOrNull()?.joinToString("") { it.text("text").orEmpty() }.orEmpty(),
        columns.getOrNull(1)?.joinToString("") { it.text("text").orEmpty() }.orEmpty(),
        artwork(row.obj("thumbnail")),
      )
      return collection ?: song(row, fallbackArtist, fallbackArtwork)?.let(BrowseItem::Song)
    }
    wrapper.obj("musicTwoRowItemRenderer")?.let { card ->
      val title = runsText(card.obj("title")).ifBlank { return null }
      val subtitle = runs(card.obj("subtitleText") ?: card.obj("subtitle"))
      val image = artwork(card.obj("thumbnailRenderer"))
      val endpoint = card.obj("navigationEndpoint")
      endpoint?.obj("watchEndpoint")?.text("videoId")?.let { id ->
        return BrowseItem.Song(Track(id, title, artists(subtitle), image, sourceId = SOURCE_ID))
      }
      val subtitleText = subtitle.joinToString("") { it.text("text").orEmpty() }
      collection(endpoint, title, subtitleText, image)?.let { return it }
      return endpoint?.obj("watchPlaylistEndpoint")?.text("playlistId")?.let { id ->
        BrowseItem.Collection(BrowseTarget.Page("VL$id"), CollectionKind.PLAYLIST, title, subtitleText, image)
      }
    }
    wrapper.obj("musicNavigationButtonRenderer")?.let { button ->
      val title = runsText(button.obj("buttonText")).ifBlank { return null }
      val target = browseTarget(button.obj("clickCommand")) ?: return null
      val accent = button.obj("solid")?.text("leftStripeColor")?.toLongOrNull()?.takeIf { it in 0..0xFFFFFFFFL }
      val icon = when (button.obj("iconStyle")?.obj("icon")?.text("iconType")) {
        "MUSIC_NEW_RELEASE" -> CategoryIcon.NEW_RELEASES
        "TRENDING_UP" -> CategoryIcon.CHARTS
        "STICKER_EMOTICON" -> CategoryIcon.MOODS
        else -> null
      }
      return BrowseItem.Collection(target, CollectionKind.CATEGORY, title, accentArgb = accent, icon = icon)
    }
    return null
  }

  private fun collection(endpoint: JsonObject?, title: String, subtitle: String, image: String?): BrowseItem.Collection? {
    val target = browseTarget(endpoint) ?: return null
    if (title.isBlank()) return null
    val pageType = endpoint?.obj("browseEndpoint")?.obj("browseEndpointContextSupportedConfigs")
      ?.obj("browseEndpointContextMusicConfig")?.text("pageType").orEmpty()
    val kind = when {
      "ALBUM" in pageType || "AUDIOBOOK" in pageType -> CollectionKind.ALBUM
      "PLAYLIST" in pageType -> CollectionKind.PLAYLIST
      "ARTIST" in pageType || "USER_CHANNEL" in pageType -> CollectionKind.ARTIST
      else -> return null
    }
    return BrowseItem.Collection(target, kind, title, subtitle, image)
  }

  private fun browseTarget(endpoint: JsonObject?): BrowseTarget.Page? {
    val browse = endpoint?.obj("browseEndpoint") ?: return null
    val id = browse.text("browseId")?.takeIf { it.isNotBlank() } ?: return null
    return BrowseTarget.Page(id, browse.text("params"))
  }

  /** Linked artist names when present; otherwise the first segment that is not a type label. */
  private fun artists(runs: List<JsonObject>): String {
    val linked = runs.filter {
      it.obj("navigationEndpoint")?.obj("browseEndpoint")?.text("browseId")?.startsWith("UC") == true
    }.mapNotNull { it.text("text") }
    if (linked.isNotEmpty()) return linked.joinToString(", ")
    val segments = runs.joinToString("") { it.text("text").orEmpty() }.split(" • ").map { it.trim() }
    return segments.firstOrNull { it.isNotEmpty() && it !in TYPE_LABELS && !DURATION.matches(it) }.orEmpty()
  }

  private fun columns(row: JsonObject, key: String, renderer: String): List<List<JsonObject>> =
    row.array(key).mapNotNull { column -> (column as? JsonObject)?.obj(renderer)?.obj("text")?.let(::runs) }

  private fun runs(text: JsonObject?): List<JsonObject> = text?.array("runs").orEmpty().mapNotNull { it as? JsonObject }
  private fun runsText(text: JsonObject?): String = runs(text).joinToString("") { it.text("text").orEmpty() }

  private fun duration(value: String): Long? = value.takeIf { DURATION.matches(it) }
    ?.split(':')?.fold(0L) { seconds, part -> seconds * 60 + part.toLong() }?.times(1000)

  private fun artwork(container: JsonObject?): String? {
    if (container == null) return null
    val largest = findObjects(container, "thumbnail").ifEmpty { listOf(container) }
      .flatMap { it.array("thumbnails") }.mapNotNull { it as? JsonObject }
      .maxByOrNull { it["width"]?.jsonPrimitive?.intOrNull ?: 0 }
    val url = largest?.text("url") ?: return null
    val absolute = if (url.startsWith("//")) "https:$url" else url
    // The image host resizes on request; ask for enough pixels for the full-screen player.
    return if ("googleusercontent.com" in absolute) absolute.replace(ARTWORK_SIZE, "=w544-h544") else absolute
  }
}
