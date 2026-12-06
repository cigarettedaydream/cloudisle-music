package com.cloudisle.music.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

val JsonElement?.obj: JsonObject?
    get() = this as? JsonObject

val JsonElement?.array: JsonArray?
    get() = this as? JsonArray

fun JsonObject.str(key: String): String =
    (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()

fun JsonObject.strOrNull(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }

fun JsonObject.long(key: String): Long {
    val primitive = this[key] as? JsonPrimitive ?: return 0L
    return primitive.longOrNull ?: primitive.doubleOrNull?.toLong() ?: 0L
}

fun JsonObject.int(key: String): Int = long(key).toInt()

fun JsonObject.bool(key: String): Boolean =
    (this[key] as? JsonPrimitive)?.booleanOrNull ?: false

fun JsonObject.objOrNull(key: String): JsonObject? = (this[key] as? JsonObject)

fun JsonObject.arrayOrNull(key: String): JsonArray? = (this[key] as? JsonArray)

fun JsonObject.array(key: String): JsonArray = arrayOrNull(key) ?: JsonArray(emptyList())

fun JsonObject.stringList(key: String): List<String> =
    array(key).mapNotNull { (it as? JsonPrimitive)?.contentOrNull }

fun JsonObject.firstString(vararg keys: String): String =
    keys.firstNotNullOfOrNull { strOrNull(it) }.orEmpty()

fun JsonObject.firstLong(vararg keys: String): Long =
    keys.firstNotNullOfOrNull { key ->
        (this[key] as? JsonPrimitive)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() }
    } ?: 0L

fun imageUrl(url: String, size: Int = 400): String {
    if (url.isBlank()) return url
    val separator = if (url.contains("?")) "&" else "?"
    return "$url${separator}param=${size}y$size"
}

fun JsonArray.songList(): List<Song> = mapNotNull { item ->
    (item as? JsonObject)?.let { runCatching { Song.fromJson(it) }.getOrNull() }
}
