package com.hm4uc.pear.domain.music

data class SearchCursor(
  val query: String,
  val sourceId: String,
  val token: String,
) {
  override fun toString(): String = "SearchCursor(query=$query, sourceId=$sourceId, token=[redacted])"
}

data class SearchPage(
  val tracks: List<Track>,
  val nextCursor: SearchCursor? = null,
)

enum class SourceFailure {
  NETWORK,
  AUTHENTICATION_REQUIRED,
  UNAVAILABLE,
  RATE_LIMITED,
  UNSUPPORTED,
  INVALID_RESPONSE,
  INVALID_REQUEST,
}

sealed interface CatalogResult {
  data class Success(val page: SearchPage) : CatalogResult
  data class Failure(val reason: SourceFailure) : CatalogResult
}

interface MusicCatalog {
  suspend fun search(query: String, cursor: SearchCursor? = null): CatalogResult
}
