package com.cloudisle.music.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.PreferencesProto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import okio.Buffer
import java.io.File

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cloud_isle_session",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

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
    val lyricHighlightScale: Float = 1f,
    val lyricOffsetMs: Int = 0,
    val immersiveDelaySeconds: Int = 5,
    val immersiveDelayCustomized: Boolean = false,
    val autoPlayOnLaunch: Boolean = false,
    val autoOpenPlayerOnLaunch: Boolean = false,
    val autoCheckUpdates: Boolean = true,
    val pulseGain: Float = 1f,
    val pulseDiffusion: Float = 1f,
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
    private val mainPreferencesFile = File(
        context.filesDir,
        "datastore/cloud_isle_session.preferences_pb",
    )
    private val backupPreferencesFile = File(
        context.filesDir,
        "cloud_isle_session.preferences_pb.bak",
    )
    private val backupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        // DataStore 的写入可能被车机突然断电截断。启动前先校验主文件，
        // 损坏时用上一份完整备份覆盖恢复，恢复失败才让 CorruptionHandler 重置。
        repairFromBackup()
        backupScope.launch {
            context.dataStore.data.collect {
                runCatching { backupIfValid() }
            }
        }
    }

    private fun fileIsValid(file: File): Boolean {
        if (!file.exists() || file.length() == 0L) return false
        return runCatching {
            PreferencesProto.PreferenceMap.parseFrom(file.readBytes())
            true
        }.getOrDefault(false)
    }

    private fun repairFromBackup() {
        if (!mainPreferencesFile.exists() || fileIsValid(mainPreferencesFile)) return
        if (!fileIsValid(backupPreferencesFile)) return
        runCatching {
            val temp = File(mainPreferencesFile.parentFile, "preferences_pb.restore.tmp")
            backupPreferencesFile.copyTo(temp, overwrite = true)
            if (!temp.renameTo(mainPreferencesFile)) {
                temp.copyTo(mainPreferencesFile, overwrite = true)
                temp.delete()
            }
        }
    }

    private fun backupIfValid() {
        // 主文件刚由 DataStore 成功写出；直接复制，避免校验器误判导致没有备份
        runCatching {
            val temp = File(mainPreferencesFile.parentFile, "preferences_pb.backup.tmp")
            mainPreferencesFile.copyTo(temp, overwrite = true)
            if (!temp.renameTo(backupPreferencesFile)) {
                temp.copyTo(backupPreferencesFile, overwrite = true)
                temp.delete()
            }
        }
    }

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
        val lyricHighlightScale = floatPreferencesKey("lyric_highlight_scale")
        val lyricOffsetMs = intPreferencesKey("lyric_offset_ms")
        val immersiveDelay = intPreferencesKey("immersive_delay_seconds")
        val immersiveDelayCustomized = booleanPreferencesKey("immersive_delay_customized")
        val autoPlayOnLaunch = booleanPreferencesKey("auto_play_on_launch")
        val autoOpenPlayerOnLaunch = booleanPreferencesKey("auto_open_player_on_launch")
        val autoCheckUpdates = booleanPreferencesKey("auto_check_updates")
        val pulseGain = floatPreferencesKey("pulse_gain")
        val pulseDiffusion = floatPreferencesKey("pulse_diffusion")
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
            lyricHighlightScale = (prefs[Keys.lyricHighlightScale] ?: 1f).coerceIn(0f, 1.5f),
            lyricOffsetMs = (prefs[Keys.lyricOffsetMs] ?: 0).coerceIn(-5000, 5000),
            immersiveDelayCustomized = prefs[Keys.immersiveDelayCustomized] ?: false,
            autoPlayOnLaunch = prefs[Keys.autoPlayOnLaunch] ?: false,
            autoOpenPlayerOnLaunch = prefs[Keys.autoOpenPlayerOnLaunch] ?: false,
            autoCheckUpdates = prefs[Keys.autoCheckUpdates] ?: true,
            pulseGain = (prefs[Keys.pulseGain] ?: 1f).coerceIn(0f, 2.5f),
            pulseDiffusion = (prefs[Keys.pulseDiffusion] ?: 1f).coerceIn(0.4f, 2.0f),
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

    suspend fun saveLyricHighlightScale(scale: Float) {
        context.dataStore.edit { it[Keys.lyricHighlightScale] = scale.coerceIn(0f, 1.5f) }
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

    suspend fun saveAutoCheckUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.autoCheckUpdates] = enabled }
    }

    suspend fun savePulseGain(gain: Float) {
        context.dataStore.edit { it[Keys.pulseGain] = gain.coerceIn(0f, 2.5f) }
    }

    suspend fun savePulseDiffusion(diffusion: Float) {
        context.dataStore.edit { it[Keys.pulseDiffusion] = diffusion.coerceIn(0.4f, 2.0f) }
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
