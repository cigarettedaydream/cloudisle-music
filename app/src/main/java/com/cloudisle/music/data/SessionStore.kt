package com.cloudisle.music.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "cloud_isle_session")

data class StoredPlayback(
    val song: Song,
    val positionMs: Long,
)

data class StoredSession(
    val baseUrl: String = DEFAULT_BASE_URL,
    val cookie: String = "",
    val userId: Long = 0L,
    val nickname: String = "",
    val avatarUrl: String = "",
    val vipType: Int = 0,
    val quality: String = Quality.JYMASTER,
    val prefetchCount: Int = 2,
    val showTranslation: Boolean = true,
    val showTransliteration: Boolean = false,
    val lyricAnchor: Float = 0.18f,
    val lyricScale: Float = 1f,
    val lyricOffsetMs: Int = 0,
    val immersiveDelaySeconds: Int = 5,
    val immersiveDelayCustomized: Boolean = false,
    val autoPlayOnLaunch: Boolean = false,
    val autoOpenPlayerOnLaunch: Boolean = false,
    val pulseGain: Float = 1f,
    val repeatMode: Int = 2,
    val shuffle: Boolean = false,
    val cacheLimitGb: Int = 2,
) {
    val loggedIn: Boolean get() = cookie.isNotBlank()
    val profile: Profile?
        get() = if (userId > 0) {
            Profile(userId, nickname.ifBlank { "云屿用户" }, avatarUrl, vipType)
        } else null

    companion object {
        const val DEFAULT_BASE_URL = "direct"
    }
}

class SessionStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val baseUrl = stringPreferencesKey("base_url")
        val cookie = stringPreferencesKey("cookie")
        val userId = longPreferencesKey("user_id")
        val nickname = stringPreferencesKey("nickname")
        val avatarUrl = stringPreferencesKey("avatar_url")
        val vipType = intPreferencesKey("vip_type")
        val quality = stringPreferencesKey("quality")
        val prefetchCount = intPreferencesKey("prefetch_count")
        val showTranslation = booleanPreferencesKey("show_translation")
        val showTransliteration = booleanPreferencesKey("show_transliteration")
        val lyricAnchor = floatPreferencesKey("lyric_anchor")
        val lyricScale = floatPreferencesKey("lyric_scale")
        val lyricOffsetMs = intPreferencesKey("lyric_offset_ms")
        val immersiveDelay = intPreferencesKey("immersive_delay_seconds")
        val immersiveDelayCustomized = booleanPreferencesKey("immersive_delay_customized")
        val autoPlayOnLaunch = booleanPreferencesKey("auto_play_on_launch")
        val autoOpenPlayerOnLaunch = booleanPreferencesKey("auto_open_player_on_launch")
        val pulseGain = floatPreferencesKey("pulse_gain")
        val repeatMode = intPreferencesKey("repeat_mode")
        val shuffle = booleanPreferencesKey("shuffle")
        val cacheLimitGb = intPreferencesKey("cache_limit_gb")
        val qualityCache = stringPreferencesKey("quality_cache")
        val lastSong = stringPreferencesKey("last_song_json")
        val lastPosition = longPreferencesKey("last_position_ms")
        val lastQueue = stringPreferencesKey("last_queue_json")
    }

    val session: Flow<StoredSession> = context.dataStore.data.map { prefs ->
        StoredSession(
            baseUrl = prefs[Keys.baseUrl]?.takeIf { it.isNotBlank() } ?: StoredSession.DEFAULT_BASE_URL,
            cookie = prefs[Keys.cookie].orEmpty(),
            userId = prefs[Keys.userId] ?: 0L,
            nickname = prefs[Keys.nickname].orEmpty(),
            avatarUrl = prefs[Keys.avatarUrl].orEmpty(),
            vipType = prefs[Keys.vipType] ?: 0,
            quality = prefs[Keys.quality]?.takeIf { it.isNotBlank() } ?: Quality.JYMASTER,
            prefetchCount = (prefs[Keys.prefetchCount] ?: 2).coerceIn(0, 5),
            showTranslation = prefs[Keys.showTranslation] ?: true,
            showTransliteration = prefs[Keys.showTransliteration] ?: false,
            lyricAnchor = (prefs[Keys.lyricAnchor] ?: 0.18f).coerceIn(0f, 0.46f),
            lyricScale = (prefs[Keys.lyricScale] ?: 1f).coerceIn(0.6f, 3.2f),
            lyricOffsetMs = (prefs[Keys.lyricOffsetMs] ?: 0).coerceIn(-5000, 5000),
            immersiveDelayCustomized = prefs[Keys.immersiveDelayCustomized] ?: false,
            autoPlayOnLaunch = prefs[Keys.autoPlayOnLaunch] ?: false,
            autoOpenPlayerOnLaunch = prefs[Keys.autoOpenPlayerOnLaunch] ?: false,
            pulseGain = (prefs[Keys.pulseGain] ?: 1f).coerceIn(0f, 2.5f),
            repeatMode = (prefs[Keys.repeatMode] ?: 2).coerceIn(0, 2),
            shuffle = prefs[Keys.shuffle] ?: false,
            cacheLimitGb = (prefs[Keys.cacheLimitGb] ?: 2).coerceIn(1, 8),
            immersiveDelaySeconds = if (prefs[Keys.immersiveDelayCustomized] == true) {
                (prefs[Keys.immersiveDelay] ?: 5).coerceIn(0, 30)
            } else {
                5
            },
        )
    }

    suspend fun saveBaseUrl(url: String) {
        context.dataStore.edit { it[Keys.baseUrl] = url }
    }

    suspend fun saveLogin(cookie: String, profile: Profile?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.cookie] = cookie
            if (profile != null) {
                prefs[Keys.userId] = profile.userId
                prefs[Keys.nickname] = profile.nickname
                prefs[Keys.avatarUrl] = profile.avatarUrl
                prefs[Keys.vipType] = profile.vipType
            }
        }
    }

    suspend fun saveQuality(level: String) {
        context.dataStore.edit { it[Keys.quality] = level }
    }

    suspend fun savePrefetchCount(count: Int) {
        context.dataStore.edit { it[Keys.prefetchCount] = count.coerceIn(0, 5) }
    }

    suspend fun saveShowTranslation(show: Boolean) {
        context.dataStore.edit { it[Keys.showTranslation] = show }
    }

    suspend fun saveShowTransliteration(show: Boolean) {
        context.dataStore.edit { it[Keys.showTransliteration] = show }
    }

    suspend fun saveLyricAnchor(anchor: Float) {
        context.dataStore.edit { it[Keys.lyricAnchor] = anchor.coerceIn(0f, 0.46f) }
    }

    suspend fun saveLyricScale(scale: Float) {
        context.dataStore.edit { it[Keys.lyricScale] = scale.coerceIn(0.6f, 3.2f) }
    }

    suspend fun saveLyricOffset(offsetMs: Int) {
        context.dataStore.edit { it[Keys.lyricOffsetMs] = offsetMs.coerceIn(-5000, 5000) }
    }

    suspend fun qualityCache(): Map<Long, PlaybackQualityInfo> {
        val raw = context.dataStore.data.first()[Keys.qualityCache] ?: return emptyMap()
        return runCatching {
            json.decodeFromString(
                MapSerializer(Long.serializer(), PlaybackQualityInfo.serializer()),
                raw,
            )
        }.getOrDefault(emptyMap())
    }

    suspend fun saveQualityCache(values: Map<Long, PlaybackQualityInfo>) {
        val serializer = MapSerializer(Long.serializer(), PlaybackQualityInfo.serializer())
        context.dataStore.edit { prefs ->
            prefs[Keys.qualityCache] = json.encodeToString(serializer, values)
        }
    }

    suspend fun saveCacheLimitGb(gb: Int) {
        context.dataStore.edit { it[Keys.cacheLimitGb] = gb.coerceIn(1, 8) }
    }

    suspend fun savePlaybackMode(repeatMode: Int, shuffle: Boolean) {
        context.dataStore.edit {
            it[Keys.repeatMode] = repeatMode.coerceIn(0, 2)
            it[Keys.shuffle] = shuffle
        }
    }

    suspend fun saveAutoPlayOnLaunch(enabled: Boolean) {
        context.dataStore.edit { it[Keys.autoPlayOnLaunch] = enabled }
    }

    suspend fun saveAutoOpenPlayerOnLaunch(enabled: Boolean) {
        context.dataStore.edit { it[Keys.autoOpenPlayerOnLaunch] = enabled }
    }

    suspend fun savePulseGain(gain: Float) {
        context.dataStore.edit { it[Keys.pulseGain] = gain.coerceIn(0f, 2.5f) }
    }

    suspend fun saveImmersiveDelay(seconds: Int) {
        context.dataStore.edit {
            it[Keys.immersiveDelay] = seconds.coerceIn(0, 30)
            it[Keys.immersiveDelayCustomized] = true
        }
    }

    suspend fun saveLastPlayback(song: Song, positionMs: Long) {
        context.dataStore.edit {
            it[Keys.lastSong] = json.encodeToString(Song.serializer(), song)
            it[Keys.lastPosition] = positionMs.coerceAtLeast(0L)
        }
    }

    suspend fun savePlaybackQueue(queue: List<Song>) {
        context.dataStore.edit {
            it[Keys.lastQueue] = json.encodeToString(ListSerializer(Song.serializer()), queue)
        }
    }

    suspend fun lastQueue(): List<Song> {
        val raw = context.dataStore.data.first()[Keys.lastQueue]?.takeIf { it.isNotBlank() }
            ?: return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(Song.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    suspend fun clearLastPlayback() {
        context.dataStore.edit {
            it.remove(Keys.lastSong)
            it.remove(Keys.lastPosition)
            it.remove(Keys.lastQueue)
        }
    }

    suspend fun lastPlayback(): StoredPlayback? {
        val prefs = context.dataStore.data.first()
        val raw = prefs[Keys.lastSong]?.takeIf { it.isNotBlank() } ?: return null
        val song = runCatching { json.decodeFromString(Song.serializer(), raw) }.getOrNull() ?: return null
        return StoredPlayback(song, prefs[Keys.lastPosition] ?: 0L)
    }

    suspend fun clearLogin() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.cookie)
            prefs.remove(Keys.userId)
            prefs.remove(Keys.nickname)
            prefs.remove(Keys.avatarUrl)
            prefs.remove(Keys.vipType)
        }
    }
}
