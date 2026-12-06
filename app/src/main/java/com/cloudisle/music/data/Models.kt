package com.cloudisle.music.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject

@Serializable
data class ArtistRef(
    val id: Long,
    val name: String,
)

data class Artist(
    val id: Long,
    val name: String,
    val avatarUrl: String,
    val description: String,
    val musicSize: Int,
)

data class ArtistDetail(
    val artist: Artist,
    val songs: List<Song>,
)

@Serializable
data class Song(
    val id: Long,
    val name: String,
    val artists: String,
    val album: String,
    val coverUrl: String,
    val durationMs: Long,
    val fee: Int,
    val mvid: Long = 0L,
    val artistRefs: List<ArtistRef> = emptyList(),
) {
    val isVip: Boolean get() = fee == 1 || fee == 4
    val durationLabel: String get() = formatDuration(durationMs)

    companion object {
        fun fromJson(o: JsonObject): Song {
            val ar = o.arrayOrNull("ar")
                ?: o.arrayOrNull("artists")
                ?: o.objOrNull("album")?.arrayOrNull("artists")
            val artistRefs = ar.orEmpty().mapNotNull { item ->
                val obj = item.obj ?: return@mapNotNull null
                val id = obj.firstLong("id")
                val name = obj.firstString("name")
                if (id > 0 && name.isNotBlank()) ArtistRef(id, name) else null
            }
            val artists = artistRefs.joinToString(" / ") { it.name }
                .ifBlank { "未知歌手" }

            val al = o.objOrNull("al") ?: o.objOrNull("album")
            val cover = al?.firstString("picUrl", "blurPicUrl", "img1v1Url").orEmpty()
            val duration = o.firstLong("dt", "duration")
            return Song(
                id = o.firstLong("id"),
                name = o.firstString("name").ifBlank { "未知歌曲" },
                artists = artists,
                album = al?.firstString("name").orEmpty().ifBlank { "未知专辑" },
                coverUrl = imageUrl(cover, 400),
                durationMs = duration,
                fee = o.int("fee"),
                mvid = o.firstLong("mvid", "mv"),
                artistRefs = artistRefs,
            )
        }
    }
}

data class Playlist(
    val id: Long,
    val name: String,
    val coverUrl: String,
    val trackCount: Int,
    val playCount: Long,
    val creator: String,
    val description: String = "",
) {
    val playCountLabel: String get() = formatCount(playCount)

    companion object {
        fun fromJson(o: JsonObject): Playlist {
            val creator = o.objOrNull("creator")?.firstString("nickname").orEmpty()
            return Playlist(
                id = o.firstLong("id"),
                name = o.firstString("name").ifBlank { "未命名歌单" },
                coverUrl = imageUrl(o.firstString("coverImgUrl", "picUrl"), 500),
                trackCount = o.int("trackCount"),
                playCount = (o["playCount"] as? JsonPrimitive)?.doubleOrNull?.toLong()
                    ?: (o["playcount"] as? JsonPrimitive)?.doubleOrNull?.toLong()
                    ?: 0L,
                creator = creator,
                description = o.firstString("description"),
            )
        }
    }
}

data class Profile(
    val userId: Long,
    val nickname: String,
    val avatarUrl: String,
    val vipType: Int,
    val signature: String = "",
) {
    val isVip: Boolean get() = vipType > 0

    companion object {
        fun fromJson(o: JsonObject): Profile = Profile(
            userId = o.firstLong("userId", "id"),
            nickname = o.firstString("nickname").ifBlank { "云屿用户" },
            avatarUrl = imageUrl(o.firstString("avatarUrl"), 200),
            vipType = o.int("vipType"),
            signature = o.firstString("signature"),
        )
    }
}

@Serializable
data class LyricLine(
    val timeMs: Long,
    val text: String,
    val translation: String? = null,
    val transliteration: String? = null,
)

data class SongUrl(
    val url: String?,
    val level: String,
    val br: Int,
    val size: Long,
    val type: String,
    val encodeType: String,
    val trial: Boolean,
) {
    val playable: Boolean get() = !url.isNullOrBlank()
}

@Serializable
data class PlaybackQualityInfo(
    val songId: Long,
    val requestedLevel: String,
    val actualLevel: String,
    val br: Int,
    val type: String,
    val size: Long,
    val trial: Boolean,
) {
    val actualLabel: String get() = Quality.label(actualLevel)
    val bitrateLabel: String get() = if (br > 0) "${br / 1000} kbps" else ""
}

data class QrLoginState(
    val key: String = "",
    val imageData: String = "",
    val status: QrStatus = QrStatus.IDLE,
    val message: String = "",
)

enum class QrStatus { IDLE, LOADING, WAITING, SCANNED, SUCCESS, EXPIRED, ERROR }

data class SearchResults(
    val songs: List<Song> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val hasMore: Boolean = false,
)

data class PlaylistDetail(
    val playlist: Playlist,
    val songs: List<Song>,
    val total: Int = songs.size,
    val hasMore: Boolean = songs.size < total,
)

data class Comment(
    val id: Long,
    val user: String,
    val avatarUrl: String,
    val content: String,
    val likedCount: Int,
    val time: Long,
)

data class CommentPage(
    val comments: List<Comment>,
    val total: Int,
    val hasMore: Boolean,
)

data class QualityOption(
    val key: String,
    val label: String,
    val hint: String,
)

object Quality {
    const val STANDARD = "standard"
    const val HIGHER = "higher"
    const val EXHIGH = "exhigh"
    const val LOSSLESS = "lossless"
    const val HIRES = "hires"
    const val JYEFFECT = "jyeffect"
    const val SKY = "sky"
    const val JYMASTER = "jymaster"
    const val HIGHEST = "highest"
    const val LOWEST = "lowest"

    val realOptions = listOf(
        QualityOption(JYMASTER, "超清母带", "最高音质 · 需要 SVIP"),
        QualityOption(SKY, "沉浸环绕声", "空间音频 · 需要 SVIP"),
        QualityOption(JYEFFECT, "高清环绕声", "增强临场感"),
        QualityOption(HIRES, "Hi-Res", "高解析度音频"),
        QualityOption(LOSSLESS, "无损", "FLAC / APE"),
        QualityOption(EXHIGH, "极高", "320 kbps"),
        QualityOption(HIGHER, "较高", "192 kbps"),
        QualityOption(STANDARD, "标准", "128 kbps"),
    )

    val options = listOf(
        QualityOption(HIGHEST, "最高", "这首歌能播多高就选多高"),
    ) + realOptions + listOf(
        QualityOption(LOWEST, "最低", "优先选择最低可播放音质"),
    )

    val levelsHighToLow: List<String> = realOptions.map { it.key }
    val levelsLowToHigh: List<String> = levelsHighToLow.reversed()

    fun option(level: String): QualityOption =
        options.firstOrNull { it.key == level } ?: options.first()

    fun label(level: String): String = option(level).label
}

fun formatDuration(ms: Long): String {
    if (ms <= 0) return "--:--"
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

fun formatCount(count: Long): String = when {
    count >= 100_000_000 -> "%.1f亿".format(count / 100_000_000.0)
    count >= 10_000 -> "%.1f万".format(count / 10_000.0)
    else -> count.toString()
}
