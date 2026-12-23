package com.cloudisle.music.data

import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

class ApiException(val code: Int, override val message: String) : IOException(message)

data class QrCheckResult(
    val code: Int,
    val message: String,
    val cookie: String?,
)

/**
 * 直接连接网易云的 API 客户端。
 * 登录、Cookie、weapi/eapi 加密、二维码轮询全部在 App 内完成。
 */
class NcmApi(context: Context? = null) {
    private val playlistTrackIds = mutableMapOf<Long, List<Long>>()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val cookies = CookieStore()
    private val deviceId: String = context
        ?.let { Settings.Secure.getString(it.contentResolver, Settings.Secure.ANDROID_ID) }
        ?.takeIf { it.isNotBlank() }
        ?: UUID.randomUUID().toString().replace("-", "").take(16)

    private val formType = "application/x-www-form-urlencoded".toMediaType()
    private val eapiUserAgent =
        "NeteaseMusic 9.0.90/5038 (iPhone; iOS 16.2; zh_CN)"
    private val weapiUserAgent =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36 Edg/124.0.0.0"

    fun clearCookies() = cookies.clear()

    fun normalizeBaseUrl(@Suppress("UNUSED_PARAMETER") input: String): String = "direct"

    suspend fun testConnection(@Suppress("UNUSED_PARAMETER") baseUrl: String) {
        eapi("/api/cloudsearch/pc", buildJsonObject {
            put("s", JsonPrimitive("test"))
            put("type", JsonPrimitive(1))
            put("limit", JsonPrimitive(1))
            put("offset", JsonPrimitive(0))
            put("total", JsonPrimitive(true))
        })
    }

    suspend fun loginCellphone(
        @Suppress("UNUSED_PARAMETER") baseUrl: String,
        phone: String,
        password: String? = null,
        captcha: String? = null,
        countryCode: String = "86",
    ): String {
        val data = buildJsonObject {
            put("type", JsonPrimitive("1"))
            put("https", JsonPrimitive("true"))
            put("phone", JsonPrimitive(phone))
            put("countrycode", JsonPrimitive(countryCode))
            put("remember", JsonPrimitive("true"))
            put("secureCaptcha", JsonPrimitive(""))
            if (!captcha.isNullOrBlank()) {
                put("captcha", JsonPrimitive(captcha))
            } else {
                put("password", JsonPrimitive(NeteaseCrypto.md5Hex(password.orEmpty())))
            }
        }
        val result = weapi("/api/w/login/cellphone", data)
        if (result.int("code") != 200) {
            throw ApiException(result.int("code"), result.firstString("message", "msg").ifBlank { "登录失败" })
        }
        if (cookies.get("MUSIC_U").isNullOrBlank()) {
            throw ApiException(-1, "登录成功但没有拿到 MUSIC_U Cookie")
        }
        return cookies.header()
    }

    suspend fun sendCaptcha(
        @Suppress("UNUSED_PARAMETER") baseUrl: String,
        phone: String,
        countryCode: String = "86",
    ) {
        val result = weapi(
            "/api/sms/captcha/sent",
            buildJsonObject {
                put("ctcode", JsonPrimitive(countryCode))
                put("secrete", JsonPrimitive("music_middleuser_pclogin"))
                put("cellphone", JsonPrimitive(phone))
            },
        )
        if (result.int("code") != 200) {
            throw ApiException(result.int("code"), result.firstString("message", "msg").ifBlank { "验证码发送失败" })
        }
    }

    suspend fun loginStatus(
        @Suppress("UNUSED_PARAMETER") baseUrl: String,
        cookie: String,
    ): Profile? {
        if (cookie.isNotBlank()) cookies.seed(cookie)
        val obj = eapi("/api/w/nuser/account/get", buildJsonObject {})
        val data = obj.objOrNull("data") ?: obj
        val profile = data.objOrNull("profile") ?: return null
        return Profile.fromJson(profile)
    }

    suspend fun logout(
        @Suppress("UNUSED_PARAMETER") baseUrl: String,
        @Suppress("UNUSED_PARAMETER") cookie: String,
    ) {
        cookies.clear()
    }

    suspend fun qrKey(@Suppress("UNUSED_PARAMETER") baseUrl: String): String {
        val obj = eapi(
            "/api/login/qrcode/unikey",
            buildJsonObject { put("type", JsonPrimitive(3)) },
        )
        return obj.strOrNull("unikey")
            ?: obj.objOrNull("data")?.strOrNull("unikey")
            ?: throw ApiException(-1, "无法获取二维码 key")
    }

    suspend fun qrCreate(
        @Suppress("UNUSED_PARAMETER") baseUrl: String,
        key: String,
    ): String = "https://music.163.com/login?codekey=$key"

    suspend fun qrCheck(
        @Suppress("UNUSED_PARAMETER") baseUrl: String,
        key: String,
    ): QrCheckResult {
        val obj = eapi(
            "/api/login/qrcode/client/login",
            buildJsonObject {
                put("key", JsonPrimitive(key))
                put("type", JsonPrimitive(3))
            },
            allowCodes = setOf(800, 801, 802, 803),
        )
        val code = obj.int("code")
        return QrCheckResult(
            code = code,
            message = obj.firstString("message", "msg"),
            cookie = if (code == 803) cookies.header() else null,
        )
    }

    suspend fun searchSongs(
        @Suppress("UNUSED_PARAMETER") baseUrl: String,
        cookie: String,
        keywords: String,
        limit: Int = 30,
        offset: Int = 0,
    ): SearchResults {
        cookies.seed(cookie)
        val obj = eapi(
            "/api/cloudsearch/pc",
            buildJsonObject {
                put("s", JsonPrimitive(keywords))
                put("type", JsonPrimitive(1))
                put("limit", JsonPrimitive(limit))
                put("offset", JsonPrimitive(offset))
                put("total", JsonPrimitive(true))
            },
        )
        val result = obj.objOrNull("result") ?: return SearchResults()
        val songs = result.arrayOrNull("songs")?.songList().orEmpty()
        return SearchResults(
            songs = songs,
            hasMore = result.int("songCount") > offset + songs.size,
        )
    }

    suspend fun searchPlaylists(
        @Suppress("UNUSED_PARAMETER") baseUrl: String,
        cookie: String,
        keywords: String,
        limit: Int = 24,
        offset: Int = 0,
    ): SearchResults {
        cookies.seed(cookie)
        val obj = eapi(
            "/api/cloudsearch/pc",
            buildJsonObject {
                put("s", JsonPrimitive(keywords))
                put("type", JsonPrimitive(1000))
                put("limit", JsonPrimitive(limit))
                put("offset", JsonPrimitive(offset))
                put("total", JsonPrimitive(true))
            },
        )
        val result = obj.objOrNull("result") ?: return SearchResults()
        val playlists = result.arrayOrNull("playlists").orEmpty().mapNotNull { item ->
            (item as? JsonObject)?.let { runCatching { Playlist.fromJson(it) }.getOrNull() }
        }
        return SearchResults(
            playlists = playlists,
            hasMore = result.int("playlistCount") > offset + playlists.size,
        )
    }

    suspend fun personalized(
        @Suppress("UNUSED_PARAMETER") baseUrl: String,
        cookie: String,
        limit: Int = 12,
    ): List<Playlist> {
        cookies.seed(cookie)
        val obj = eapi(
            "/api/personalized/playlist",
            buildJsonObject {
                put("limit", JsonPrimitive(limit))
                put("total", JsonPrimitive(true))
                put("n", JsonPrimitive(1000))
            },
        )
        return obj.arrayOrNull("result").orEmpty().mapNotNull { item ->
            (item as? JsonObject)?.let { runCatching { Playlist.fromJson(it) }.getOrNull() }
        }
    }

    suspend fun recommendSongs(
        @Suppress("UNUSED_PARAMETER") baseUrl: String,
        cookie: String,
    ): List<Song> {
        cookies.seed(cookie)
        val obj = eapi(
            "/api/v3/discovery/recommend/songs",
            buildJsonObject { put("afresh", JsonPrimitive(false)) },
        )
        val data = obj.objOrNull("data") ?: return emptyList()
        return data.arrayOrNull("dailySongs")?.songList().orEmpty()
    }

    suspend fun playlistDetail(
        @Suppress("UNUSED_PARAMETER") baseUrl: String,
        cookie: String,
        id: Long,
    ): PlaylistDetail {
        cookies.seed(cookie)
        val obj = eapi(
            "/api/v6/playlist/detail",
            buildJsonObject {
                put("id", JsonPrimitive(id))
                put("n", JsonPrimitive(50))
                put("s", JsonPrimitive(8))
            },
        )
        val playlistObj = obj.objOrNull("playlist") ?: throw ApiException(-1, "歌单不存在")
        val playlist = Playlist.fromJson(playlistObj)
        val initialSongs = obj.arrayOrNull("songs")?.songList()
            ?: playlistObj.arrayOrNull("tracks")?.songList()
            ?: emptyList()
        val trackIds = playlistObj.arrayOrNull("trackIds").orEmpty().mapNotNull { item ->
            (item as? JsonObject)?.firstLong("id")?.takeIf { it > 0 }
        }
        if (trackIds.isNotEmpty()) playlistTrackIds[id] = trackIds

        val total = playlist.trackCount.coerceAtLeast(initialSongs.size)
        val firstIds = trackIds.take(50)
        val firstSongs = if (firstIds.isNotEmpty()) {
            val byId = initialSongs.associateBy { it.id }.toMutableMap()
            val missing = firstIds.filter { it !in byId }
            if (missing.isNotEmpty()) {
                runCatching { songDetails(missing) }.getOrDefault(emptyList()).forEach { song ->
                    byId[song.id] = song
                }
            }
            firstIds.mapNotNull { byId[it] }.ifEmpty { initialSongs.take(50) }
        } else {
            initialSongs.take(50)
        }
        return PlaylistDetail(
            playlist = playlist,
            songs = firstSongs,
            total = total,
            hasMore = firstSongs.size < total,
        )
    }

    suspend fun artistDetail(artistId: Long): ArtistDetail {
        val info = eapi("/api/v1/artist/$artistId", buildJsonObject {})
        val artistObj = info.objOrNull("artist") ?: throw ApiException(-1, "歌手不存在")
        val artist = Artist(
            id = artistObj.firstLong("id").takeIf { it > 0 } ?: artistId,
            name = artistObj.firstString("name").ifBlank { "未知歌手" },
            avatarUrl = imageUrl(
                artistObj.firstString("picUrl", "cover", "img1v1Url"),
                500,
            ),
            description = artistObj.firstString("briefDesc"),
            musicSize = artistObj.int("musicSize"),
        )
        val songsObj = runCatching {
            eapi(
                "/api/v1/artist/songs",
                buildJsonObject {
                    put("id", JsonPrimitive(artistId))
                    put("limit", JsonPrimitive(100))
                    put("offset", JsonPrimitive(0))
                },
            )
        }.getOrNull()
        val songs = songsObj?.arrayOrNull("songs")?.songList().orEmpty()
        return ArtistDetail(artist, songs)
    }

    suspend fun playlistTracks(id: Long, offset: Int, limit: Int = 50): List<Song> {
        val cached = playlistTrackIds[id]
        if (cached != null && offset < cached.size) {
            val ids = cached.drop(offset).take(limit)
            if (ids.isNotEmpty()) {
                val details = songDetails(ids)
                val byId = details.associateBy { it.id }
                val ordered = ids.mapNotNull { byId[it] }
                if (ordered.isNotEmpty()) return ordered
            }
        }
        val obj = runCatching {
            eapi(
                "/api/v6/playlist/track/all",
                buildJsonObject {
                    put("id", JsonPrimitive(id))
                    put("offset", JsonPrimitive(offset))
                    put("limit", JsonPrimitive(limit))
                },
            )
        }.getOrNull() ?: return emptyList()
        return obj.arrayOrNull("songs")?.songList().orEmpty()
    }

    suspend fun songDetails(ids: List<Long>): List<Song> {
        if (ids.isEmpty()) return emptyList()
        val c = ids.joinToString(",") { "{\"id\":$it}" }
        val obj = eapi(
            "/api/v3/song/detail",
            buildJsonObject { put("c", JsonPrimitive("[$c]")) },
        )
        return obj.arrayOrNull("songs")?.songList().orEmpty()
    }

    suspend fun likedSongIds(uid: Long): Set<Long> {
        if (uid <= 0) return emptySet()
        val obj = runCatching {
            eapi("/api/song/like/get", buildJsonObject { put("uid", JsonPrimitive(uid)) })
        }.getOrNull() ?: return emptySet()
        val data = obj.arrayOrNull("data")
            ?: obj.arrayOrNull("ids")
            ?: obj.objOrNull("data")?.arrayOrNull("ids")
        return data.orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.toLongOrNull() }.toSet()
    }

    suspend fun setSongLike(songId: Long, uid: Long, like: Boolean) {
        if (uid <= 0) throw ApiException(-1, "请先登录后再收藏")
        eapi(
            "/api/song/like",
            buildJsonObject {
                put("trackId", JsonPrimitive(songId))
                put("userid", JsonPrimitive(uid))
                put("like", JsonPrimitive(like))
            },
        )
    }

    suspend fun userPlaylists(
        @Suppress("UNUSED_PARAMETER") baseUrl: String,
        cookie: String,
        uid: Long,
    ): List<Playlist> {
        cookies.seed(cookie)
        val obj = eapi(
            "/api/user/playlist",
            buildJsonObject {
                put("uid", JsonPrimitive(uid))
                put("limit", JsonPrimitive(50))
                put("offset", JsonPrimitive(0))
                put("includeVideo", JsonPrimitive(true))
            },
        )
        return obj.arrayOrNull("playlist").orEmpty().mapNotNull { item ->
            (item as? JsonObject)?.let { runCatching { Playlist.fromJson(it) }.getOrNull() }
        }
    }

    suspend fun songUrl(
        @Suppress("UNUSED_PARAMETER") baseUrl: String,
        cookie: String,
        songId: Long,
        level: String,
    ): SongUrl {
        cookies.seed(cookie)
        val obj = eapi(
            "/api/song/enhance/player/url/v1",
            buildJsonObject {
                put("ids", JsonPrimitive("[$songId]"))
                put("level", JsonPrimitive(level))
                put("encodeType", JsonPrimitive("flac"))
            },
        )
        val item = obj.arrayOrNull("data")?.firstOrNull() as? JsonObject
            ?: throw ApiException(-1, "没有拿到播放地址")
        return SongUrl(
            url = item.strOrNull("url"),
            level = item.strOrNull("level") ?: level,
            br = item.int("br"),
            size = item.long("size"),
            type = item.strOrNull("type").orEmpty(),
            encodeType = item.strOrNull("encodeType").orEmpty(),
            trial = item.objOrNull("freeTrialInfo") != null,
        )
    }

    suspend fun lyric(
        @Suppress("UNUSED_PARAMETER") baseUrl: String,
        cookie: String,
        songId: Long,
    ): List<LyricLine> {
        cookies.seed(cookie)
        val obj = eapi(
            "/api/song/lyric",
            buildJsonObject {
                put("id", JsonPrimitive(songId))
                put("tv", JsonPrimitive(-1))
                put("lv", JsonPrimitive(-1))
                put("rv", JsonPrimitive(-1))
                put("kv", JsonPrimitive(-1))
                put("_nmclfl", JsonPrimitive(1))
            },
        )
        val lyric = obj.objOrNull("lrc")?.strOrNull("lyric").orEmpty()
        val translation = obj.objOrNull("tlyric")?.strOrNull("lyric").orEmpty()
        val transliteration = obj.objOrNull("romalrc")?.strOrNull("lyric").orEmpty()
        return parseLyric(lyric, translation, transliteration)
    }

    suspend fun comments(
        @Suppress("UNUSED_PARAMETER") baseUrl: String,
        cookie: String,
        songId: Long,
        limit: Int = 50,
        offset: Int = 0,
    ): CommentPage {
        cookies.seed(cookie)
        val obj = eapi(
            "/api/v1/resource/comments/R_SO_4_$songId",
            buildJsonObject {
                put("rid", JsonPrimitive(songId))
                put("limit", JsonPrimitive(limit))
                put("offset", JsonPrimitive(offset))
                put("beforeTime", JsonPrimitive(0))
            },
        )
        val hot = if (offset == 0) obj.arrayOrNull("hotComments").orEmpty() else emptyList()
        val normal = obj.arrayOrNull("comments").orEmpty()
        val list = (hot + normal).mapNotNull { item ->
            (item as? JsonObject)?.let { comment ->
                runCatching {
                    val user = comment.objOrNull("user")
                    Comment(
                        id = comment.firstLong("commentId", "id"),
                        user = user?.firstString("nickname").orEmpty().ifBlank { "网易云用户" },
                        avatarUrl = imageUrl(user?.firstString("avatarUrl").orEmpty(), 100),
                        content = comment.firstString("content"),
                        likedCount = comment.int("likedCount"),
                        time = comment.long("time"),
                    )
                }.getOrNull()
            }
        }.distinctBy { it.id }
        val total = obj.int("total").takeIf { it > 0 } ?: 0
        return CommentPage(
            comments = list,
            total = total,
            hasMore = obj.bool("more") || (total > offset + list.size),
        )
    }

    /**
     * 网易云当前只把 clientlog 域名的 eapi weblog 计入最近播放/听歌排行。
     * startplay 驱动“最近播放”，play + 实际播放秒数驱动“听歌排行”。
     * 使用 PC 客户端身份（os=osx），android 身份会被服务端静默丢弃。
     */
    suspend fun scrobbleStart(songId: Long, sourceId: Long = 0L) {
        if (songId <= 0L || cookies.get("MUSIC_U").isNullOrBlank()) return
        val event = buildJsonObject {
            put("action", JsonPrimitive("startplay"))
            put("json", buildJsonObject {
                put("id", JsonPrimitive(songId.toString()))
                put("type", JsonPrimitive("song"))
                put("mainsite", JsonPrimitive("1"))
                put("mainsiteWeb", JsonPrimitive("1"))
                put("content", JsonPrimitive("id=${sourceId.coerceAtLeast(0L)}"))
            })
        }
        val logs = buildJsonArray { add(event) }.toString()
        clientLogEapi("/api/feedback/weblog", buildJsonObject {
            put("logs", JsonPrimitive(logs))
            put("e_r", JsonPrimitive(false))
        })
    }

    suspend fun scrobblePlay(songId: Long, sourceId: Long = 0L, playedMs: Long) {
        if (songId <= 0L || cookies.get("MUSIC_U").isNullOrBlank()) return
        val seconds = (playedMs / 1000L).coerceAtLeast(1L)
        val event = buildJsonObject {
            put("action", JsonPrimitive("play"))
            put("json", buildJsonObject {
                put("type", JsonPrimitive("song"))
                put("wifi", JsonPrimitive(0))
                put("download", JsonPrimitive(0))
                put("id", JsonPrimitive(songId.toString()))
                put("time", JsonPrimitive(seconds))
                put("end", JsonPrimitive("playend"))
                put("source", JsonPrimitive("list"))
                put("sourceId", JsonPrimitive(sourceId.coerceAtLeast(0L).toString()))
                put("mainsite", JsonPrimitive("1"))
                put("mainsiteWeb", JsonPrimitive("1"))
                put("content", JsonPrimitive("id=${sourceId.coerceAtLeast(0L)}"))
            })
        }
        val logs = buildJsonArray { add(event) }.toString()
        clientLogEapi("/api/feedback/weblog", buildJsonObject {
            put("logs", JsonPrimitive(logs))
            put("e_r", JsonPrimitive(false))
        })
    }

    private suspend fun clientLogEapi(path: String, data: JsonObject): JsonObject = withContext(Dispatchers.IO) {
        val header = buildJsonObject {
            put("osver", JsonPrimitive("15.5"))
            put("deviceId", JsonPrimitive(deviceId))
            put("os", JsonPrimitive("osx"))
            put("appver", JsonPrimitive("3.1.10.5100"))
            put("versioncode", JsonPrimitive("140"))
            put("mobilename", JsonPrimitive(""))
            put("buildver", JsonPrimitive((System.currentTimeMillis() / 1000).toString()))
            put("resolution", JsonPrimitive("1920x1080"))
            put("__csrf", JsonPrimitive(cookies.get("__csrf").orEmpty()))
            put("channel", JsonPrimitive("netease"))
            put("requestId", JsonPrimitive("${System.currentTimeMillis()}_0001"))
            cookies.get("MUSIC_U")?.takeIf { it.isNotBlank() }?.let { put("MUSIC_U", JsonPrimitive(it)) }
            cookies.get("NMTID")?.takeIf { it.isNotBlank() }?.let { put("NMTID", JsonPrimitive(it)) }
        }
        val payload = buildJsonObject {
            data.forEach { (key, value) -> put(key, value) }
            put("header", header)
        }
        val body = "params=${NeteaseCrypto.eapi(path, payload.toString())}".toRequestBody(formType)
        val cookieHeader = header.entries.joinToString("; ") { (key, value) ->
            "${NeteaseCrypto.encode(key)}=${NeteaseCrypto.encode((value as JsonPrimitive).content)}"
        }
        val request = Request.Builder()
            .url("https://clientlog.music.163.com/eapi/${path.removePrefix("/api/")}")
            .header("Cookie", cookieHeader)
            .header("User-Agent", weapiUserAgent)
            .header("Referer", "https://music.163.com")
            .post(body)
            .build()
        execute(request)
    }

    suspend fun scrobble(
        baseUrl: String,
        cookie: String,
        songId: Long,
        sourceId: Long,
        playedMs: Long,
    ) {
        scrobbleStart(songId, sourceId)
        scrobblePlay(songId, sourceId, playedMs)
    }

    fun parseLyric(
        lrc: String,
        translated: String = "",
        transliterated: String = "",
    ): List<LyricLine> {
        if (lrc.isBlank()) return emptyList()
        val translations = parseLrc(translated).associate { it.timeMs to it.text }
        val transliterations = parseLrc(transliterated).associate { it.timeMs to it.text }
        return parseLrc(lrc).map { line ->
            line.copy(
                translation = translations[line.timeMs]?.takeIf { it != line.text },
                transliteration = transliterations[line.timeMs]?.takeIf { it != line.text },
            )
        }
    }

    private fun parseLrc(raw: String): List<LyricLine> {
        val tagRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
        val lines = mutableListOf<LyricLine>()
        raw.lineSequence().forEach { line ->
            val matches = tagRegex.findAll(line).toList()
            if (matches.isEmpty()) return@forEach
            val text = line.substring(matches.last().range.last + 1).trim()
            if (text.isBlank()) return@forEach
            matches.forEach { match ->
                val minutes = match.groupValues[1].toLongOrNull() ?: return@forEach
                val seconds = match.groupValues[2].toLongOrNull() ?: return@forEach
                val fraction = match.groupValues[3]
                val millis = when (fraction.length) {
                    1 -> fraction.toLongOrNull()?.times(100) ?: 0
                    2 -> fraction.toLongOrNull()?.times(10) ?: 0
                    3 -> fraction.toLongOrNull() ?: 0
                    else -> 0
                }
                lines += LyricLine(minutes * 60_000 + seconds * 1_000 + millis, text)
            }
        }
        return lines.distinctBy { it.timeMs }.sortedBy { it.timeMs }
    }

    private suspend fun eapi(
        path: String,
        data: JsonObject,
        allowCodes: Set<Int> = emptySet(),
    ): JsonObject = withContext(Dispatchers.IO) {
        val header = buildEapiHeader()
        val payload = buildJsonObject {
            data.forEach { (key, value) -> put(key, value) }
            put("header", header)
        }
        val params = NeteaseCrypto.eapi(path, payload.toString())
        val body = "params=$params".toRequestBody(formType)
        val cookieHeader = header.entries.joinToString("; ") { (key, value) ->
            "${NeteaseCrypto.encode(key)}=${NeteaseCrypto.encode((value as JsonPrimitive).content)}"
        }
        val request = Request.Builder()
            .url("https://interfacepc.music.163.com/eapi/${path.removePrefix("/api/")}")
            .header("Cookie", cookieHeader)
            .header("User-Agent", eapiUserAgent)
            .post(body)
            .build()
        execute(request, allowCodes)
    }

    private suspend fun weapi(path: String, data: JsonObject): JsonObject = withContext(Dispatchers.IO) {
        val withCsrf = buildJsonObject {
            data.forEach { (key, value) -> put(key, value) }
            put("csrf_token", JsonPrimitive(cookies.get("__csrf").orEmpty()))
        }
        val (params, encSecKey) = NeteaseCrypto.weapi(withCsrf.toString())
        val body = FormBody.Builder()
            .add("params", params)
            .add("encSecKey", encSecKey)
            .build()
        val request = Request.Builder()
            .url("https://music.163.com/weapi/${path.removePrefix("/api/")}")
            .header("Referer", "https://music.163.com")
            .header("User-Agent", weapiUserAgent)
            .header("Cookie", weapiCookieHeader())
            .post(body)
            .build()
        execute(request)
    }

    private fun execute(request: Request, allowCodes: Set<Int> = emptySet()): JsonObject {
        client.newCall(request).execute().use { response ->
            saveCookies(response)
            val text = response.body?.string().orEmpty()
            if (text.isBlank()) {
                throw ApiException(response.code, "网易云返回为空（HTTP ${response.code}）")
            }
            val obj = runCatching { json.parseToJsonElement(text).jsonObject }
                .getOrElse { throw ApiException(-1, "网易云返回格式异常，可能需要更新接口") }
            val code = obj.int("code")
            if (!response.isSuccessful ||
                (code != 0 && code != 200 && code !in allowCodes)
            ) {
                val message = obj.firstString("message", "msg").ifBlank { "请求失败（$code）" }
                throw ApiException(if (code == 0) response.code else code, message)
            }
            return obj
        }
    }

    private fun buildEapiHeader(): JsonObject = buildJsonObject {
        put("osver", JsonPrimitive("14"))
        put("deviceId", JsonPrimitive(deviceId))
        put("os", JsonPrimitive("android"))
        put("appver", JsonPrimitive("9.5.61"))
        put("versioncode", JsonPrimitive("140"))
        put("mobilename", JsonPrimitive(""))
        put("buildver", JsonPrimitive((System.currentTimeMillis() / 1000).toString()))
        put("resolution", JsonPrimitive("1920x1080"))
        put("__csrf", JsonPrimitive(cookies.get("__csrf").orEmpty()))
        put("channel", JsonPrimitive("xiaomi"))
        put("requestId", JsonPrimitive("${System.currentTimeMillis()}_0001"))
        cookies.get("MUSIC_U")?.takeIf { it.isNotBlank() }?.let { put("MUSIC_U", JsonPrimitive(it)) }
        cookies.get("MUSIC_A")?.takeIf { it.isNotBlank() }?.let { put("MUSIC_A", JsonPrimitive(it)) }
        cookies.get("NMTID")?.takeIf { it.isNotBlank() }?.let { put("NMTID", JsonPrimitive(it)) }
    }

    private fun weapiCookieHeader(): String {
        val parts = mutableListOf(
            "os=pc",
            "appver=3.1.17.204416",
            "osver=Microsoft-Windows-10-Professional-build-19045-64bit",
            "channel=netease",
        )
        cookies.all().forEach { (key, value) ->
            if (key !in setOf("os", "appver", "osver", "channel")) {
                parts += "${NeteaseCrypto.encode(key)}=${NeteaseCrypto.encode(value)}"
            }
        }
        return parts.joinToString("; ")
    }

    private fun saveCookies(response: Response) {
        response.headers.values("Set-Cookie").forEach { raw ->
            val first = raw.substringBefore(";").trim()
            val index = first.indexOf('=')
            if (index > 0) {
                val name = first.substring(0, index).trim()
                val value = first.substring(index + 1).trim().removeSurrounding("\"")
                if (name.isNotBlank() && value.isNotBlank()) cookies.put(name, value)
            }
        }
    }

    private class CookieStore {
        private val map = LinkedHashMap<String, String>()

        @Synchronized
        fun seed(header: String) {
            if (header.isBlank()) return
            header.split(";").forEach { part ->
                val index = part.indexOf('=')
                if (index > 0) {
                    val name = part.substring(0, index).trim()
                    val value = part.substring(index + 1).trim()
                    if (name.isNotBlank() && value.isNotBlank()) map[name] = value
                }
            }
        }

        @Synchronized
        fun put(name: String, value: String) {
            map[name] = value
        }

        @Synchronized
        fun get(name: String): String? = map[name]

        @Synchronized
        fun all(): Map<String, String> = LinkedHashMap(map)

        @Synchronized
        fun header(): String = map.entries.joinToString("; ") { "${it.key}=${it.value}" }

        @Synchronized
        fun clear() = map.clear()
    }
}
