package com.cloudisle.music.data

import android.content.Context
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

/** 封面走 Coil 磁盘缓存；歌词单独落盘，离线时优先读取。 */
class OfflineAssets(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val lyricsDir = File(context.filesDir, "offline_lyrics").apply { mkdirs() }

    private fun lyricsFile(songId: Long) = File(lyricsDir, "$songId.json")

    fun hasLyrics(songId: Long): Boolean = lyricsFile(songId).exists()

    fun readLyrics(songId: Long): List<LyricLine>? {
        val file = lyricsFile(songId)
        if (!file.exists()) return null
        return runCatching {
            json.decodeFromString(ListSerializer(LyricLine.serializer()), file.readText())
        }.getOrNull()
    }

    fun writeLyrics(songId: Long, lyrics: List<LyricLine>) {
        if (lyrics.isEmpty()) return
        runCatching {
            lyricsFile(songId).writeText(
                json.encodeToString(ListSerializer(LyricLine.serializer()), lyrics)
            )
        }
    }

    suspend fun cacheCover(url: String) {
        if (url.isBlank()) return
        runCatching {
            context.imageLoader.execute(
                ImageRequest.Builder(context)
                    .data(url)
                    .memoryCachePolicy(CachePolicy.DISABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build()
            )
        }
    }

    fun clearLyrics() {
        runCatching { lyricsDir.listFiles()?.forEach { it.delete() } }
    }
}
