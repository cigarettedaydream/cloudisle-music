package com.cloudisle.music

import android.app.Application
import android.content.Context
import com.cloudisle.music.data.NcmApi
import com.cloudisle.music.playback.PlayerController
import com.cloudisle.music.data.PlaybackQualityInfo
import com.cloudisle.music.data.Quality
import com.cloudisle.music.data.SessionStore
import com.cloudisle.music.data.StoredSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val sessionStore = SessionStore(appContext)
    val api = NcmApi(appContext)

    /** 所有 Activity/ViewModel 共用同一个播放队列，不能各建一份 PlayerController。 */
    val player: PlayerController by lazy { PlayerController(appContext) }
    val mediaCache = com.cloudisle.music.playback.MediaCache(appContext)
    val offlineAssets = com.cloudisle.music.data.OfflineAssets(appContext)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    var baseUrl: String = StoredSession.DEFAULT_BASE_URL
        private set

    @Volatile
    var cookie: String = ""
        private set

    @Volatile
    var quality: String = Quality.JYMASTER
        private set

    @Volatile
    private var playbackQualityOverride: String? = null

    @Volatile
    var prefetchCount: Int = 2
        private set

    private val _session = MutableStateFlow(StoredSession())
    val session: StateFlow<StoredSession> = _session.asStateFlow()

    private val _actualQuality = MutableStateFlow<PlaybackQualityInfo?>(null)
    val actualQuality: StateFlow<PlaybackQualityInfo?> = _actualQuality.asStateFlow()
    private val qualityCache = java.util.concurrent.ConcurrentHashMap<Long, PlaybackQualityInfo>()

    init {
        // 播放器恢复可能早于异步协程，音质缓存必须先同步就绪，避免当前歌曲被误判为未知
        runBlocking {
            runCatching { sessionStore.qualityCache() }.getOrDefault(emptyMap()).forEach { (id, info) ->
                qualityCache[id] = info
            }
        }
        scope.launch {
            sessionStore.session.collect { stored ->
                baseUrl = stored.baseUrl
                cookie = stored.cookie
                quality = stored.quality
                prefetchCount = stored.prefetchCount
                _session.value = stored
            }
        }
    }

    fun updateBaseUrl(url: String) {
        baseUrl = url
        scope.launch { sessionStore.saveBaseUrl(url) }
    }

    fun applySessionForImmediateUse(url: String, newCookie: String) {
        baseUrl = url
        cookie = newCookie
    }

    fun updatePrefetchCount(count: Int) {
        prefetchCount = count.coerceIn(0, 5)
        scope.launch { sessionStore.savePrefetchCount(prefetchCount) }
    }

    fun playbackQuality(): String = playbackQualityOverride ?: quality

    fun setDecoderFallbackQuality(level: String) {
        playbackQualityOverride = level
    }

    fun updateQuality(level: String) {
        quality = level
        playbackQualityOverride = null
        qualityCache.clear()
        _actualQuality.value = null
        scope.launch {
            sessionStore.saveQuality(level)
            sessionStore.saveQualityCache(emptyMap())
        }
    }

    fun reportActualQuality(info: PlaybackQualityInfo) {
        qualityCache[info.songId] = info
        if (qualityCache.size > 300) {
            qualityCache.keys.take(qualityCache.size - 300).forEach { qualityCache.remove(it) }
        }
        _actualQuality.value = info
        scope.launch { sessionStore.saveQualityCache(qualityCache.toMap()) }
    }

    fun cachedQuality(songId: Long): PlaybackQualityInfo? = qualityCache[songId]

    fun clearActualQuality() {
        _actualQuality.value = null
    }
}

class CloudIsleApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        AppGraph.set(container)
        com.cloudisle.music.playback.BydLightController.init(this)
    }
}

object AppGraph {
    lateinit var container: AppContainer
        private set

    fun set(container: AppContainer) {
        this.container = container
    }
}
