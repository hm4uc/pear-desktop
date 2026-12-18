package com.hm4uc.pear.data.source

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
internal fun JsonObject.array(key: String): List<JsonElement> = (this[key] as? JsonArray).orEmpty()
internal fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.content

/** Every object stored under [key], in document order. */
internal fun findObjects(element: JsonElement, key: String): List<JsonObject> = when (element) {
  is JsonObject -> listOfNotNull(element[key] as? JsonObject) + element.values.flatMap { findObjects(it, key) }
  is JsonArray -> element.flatMap { findObjects(it, key) }
  else -> emptyList()
}

/** The outermost objects stored under any of [keys], in document order, with the key that matched. */
internal fun findSections(element: JsonElement, keys: Set<String>): List<Pair<String, JsonObject>> = when (element) {
  is JsonObject -> element.entries.flatMap { (key, value) ->
    if (key in keys && value is JsonObject) listOf(key to value) else findSections(value, keys)
  }
  is JsonArray -> element.flatMap { findSections(it, keys) }
  else -> emptyList()
}
