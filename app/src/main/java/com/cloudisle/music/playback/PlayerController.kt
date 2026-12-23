package com.cloudisle.music.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.cloudisle.music.AppGraph
import com.cloudisle.music.data.PlaybackQualityInfo
import com.cloudisle.music.data.Quality
import com.cloudisle.music.data.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlayerUiState(
    val connected: Boolean = false,
    val current: Song? = null,
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val cacheProgress: Float = 0f,
    val repeatMode: Int = Player.REPEAT_MODE_ALL,
    val shuffle: Boolean = false,
    val error: String? = null,
)

class PlayerController(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefetchScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val qualityScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var qualityJob: Job? = null
    private var retryJob: Job? = null
    private var currentPrefetchJob: Job? = null
    private val cacheCleanupJobs = mutableMapOf<Long, Job>()
    private val cacheSpeedSamples = mutableMapOf<Long, Pair<Long, Long>>()
    private var retryCount = 0
    private var decoderRecoveryAttempts = 0
    private val ticker: Job

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var queue: List<Song> = emptyList()
    private var windowStart: Int = 0
    private var pending: PendingPlay? = null
    private val backStack = java.util.ArrayDeque<Int>()
    private var pendingRestore: PendingRestore? = null
    private var pendingRepeatMode: Int? = null
    private var pendingShuffle: Boolean? = null
    private var originalQueue: List<Song>? = null
    private var lastSnapshotAt = 0L
    private var lastCacheCheckAt = 0L
    private var queuePreparing = false
    private var savedRepeatMode = Player.REPEAT_MODE_OFF
    private var savedShuffle = false
    var onQueuePreparingNotice: (() -> Unit)? = null
    private val prefetching = mutableSetOf<Long>()

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queueFlow: StateFlow<List<Song>> = _queue.asStateFlow()

    private val _cacheTasks = MutableStateFlow<List<CacheTaskStatus>>(emptyList())
    val cacheTasks: StateFlow<List<CacheTaskStatus>> = _cacheTasks.asStateFlow()

    private data class PendingPlay(val songs: List<Song>, val startIndex: Int, val autoPlay: Boolean)

    private data class PendingRestore(
        val queue: List<Song>,
        val index: Int,
        val positionMs: Long,
        val autoPlay: Boolean,
    )

    private companion object {
        const val WINDOW_SIZE = 160
    }

    private val listener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val previousSongId = _state.value.current?.id
            retryCount = 0
            decoderRecoveryAttempts = 0
            retryJob?.cancel()
            extendWindowIfNeeded()
            sync()
            val fullIndex = controller?.let { currentFullIndex(it) } ?: -1
            val nowSongId = _state.value.current?.id
            if (previousSongId != null && previousSongId != nowSongId &&
                (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)
            ) {
                scheduleCacheCleanup(previousSongId)
            }
            nowSongId?.let { cacheCleanupJobs.remove(it)?.cancel() }
            queue.getOrNull(fullIndex)?.let { song ->
                // 缓存命中时立即补查；未缓存时给数据源一个回报窗口，避免和解析重复。
                // 若窗口内没有结果（例如预缓存刚好完成导致走缓存），再补查一次。
                scheduleQualityCheck(
                    songId = song.id,
                    cached = AppGraph.container.mediaCache.isCached(song.id),
                )
                // 先补完整当前歌曲，再按设置顺序补接下来要播放的几首
                currentPrefetchJob?.cancel()
                val queueSnapshot = queue
                val count = AppGraph.container.prefetchCount.coerceIn(0, 5)
                val plan = buildList {
                    add(song)
                    for (offset in 1..count) {
                        queueSnapshot.getOrNull(fullIndex + offset)?.let { add(it) }
                    }
                }
                _cacheTasks.value = plan.map { item ->
                    CacheTaskStatus(
                        songId = item.id,
                        title = item.name,
                        artist = item.artists,
                        cachedBytes = AppGraph.container.mediaCache.cachedBytes(item.id),
                        totalBytes = AppGraph.container.cachedQuality(item.id)?.size ?: 0L,
                    )
                }
                currentPrefetchJob = prefetchScope.launch {
                    delay(1_200L)
                    // 不能在 IO 线程调用 MediaController；用状态流里的当前歌曲判断
                    if (_state.value.current?.id != song.id) return@launch
                    try {
                        for (item in plan) {
                            if (_state.value.current?.id != song.id) return@launch
                            if (item.id != song.id) {
                                // 待播歌曲至少等当前歌曲播放 10 秒，避免连续切歌反复缓存
                                while (_state.value.current?.id == song.id &&
                                    _state.value.positionMs < 10_000L
                                ) {
                                    delay(500L)
                                }
                                if (_state.value.current?.id != song.id) return@launch
                            }
                            prefetchOne(item)
                        }
                    } finally {
                        reconcileCacheTasks(plan)
                    }
                }
            }
            saveSnapshot(force = true)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                retryCount = 0
                retryJob?.cancel()
                _state.update { it.copy(isPlaying = true, error = null) }
            } else {
                _state.update { it.copy(isPlaying = false) }
            }
            saveSnapshot(force = true)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED && queuePreparing) {
                controller?.seekTo(0, 0L)
                controller?.play()
                onQueuePreparingNotice?.invoke()
            } else if (playbackState == Player.STATE_ENDED) {
                _state.value.current?.id?.let { scheduleCacheCleanup(it, allowCurrent = true) }
            }
            sync()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = repeatMode) }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffle = pendingShuffle ?: shuffleModeEnabled) }
        }

        override fun onPlayerError(error: PlaybackException) {
            val detail = generateSequence(error as Throwable) { it.cause }
                .mapNotNull { it.message }
                .firstOrNull { it.isNotBlank() && it != "Source error" }
            val friendly = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                    "网络连接失败，请检查车机网络"
                PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                    "音频请求被拒绝，可能是版权、会员或地区限制"
                PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                    "音频地址不存在或已过期，请切换音质重试"
                else -> detail ?: "播放失败，请稍后重试"
            }
            if (tryDecoderFallback(error)) return

            val retryable = error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED
            if (retryable && retryCount < 5 && controller != null) {
                retryCount++
                _state.update {
                    it.copy(
                        error = "$friendly，正在重试（$retryCount/5）…",
                        isPlaying = false,
                    )
                }
                retryJob?.cancel()
                retryJob = scope.launch {
                    delay(3_000L)
                    val mediaController = controller ?: return@launch
                    val index = mediaController.currentMediaItemIndex
                    if (index >= 0) {
                        mediaController.seekTo(index, 0L)
                        mediaController.prepare()
                        mediaController.play()
                    }
                }
            } else {
                _state.update { it.copy(error = friendly, isPlaying = false) }
            }
        }
    }

    init {
        connect()
        ticker = scope.launch {
            while (isActive) {
                controller?.let {
                    syncPosition(it)
                    saveSnapshot()
                    val now = System.currentTimeMillis()
                    if (now - lastCacheCheckAt >= 10_000L) {
                        lastCacheCheckAt = now
                        // 缓存由 LeastRecentlyUsedCacheEvictor 自动淘汰，播放中不能释放 SimpleCache
                    }
                }
                delay(500L)
            }
        }
    }

    private fun connect() {
        val token = SessionToken(
            appContext,
            ComponentName(appContext, PlaybackService::class.java),
        )
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { mediaController ->
                        controller = mediaController
                        mediaController.addListener(listener)
                        pendingRepeatMode?.let { mediaController.repeatMode = it }
                        // 随机顺序由本控制器物化到队列，关闭 ExoPlayer 自身的随机，保证预缓存顺序与实际播放一致
                        mediaController.shuffleModeEnabled = false
                        _state.update { it.copy(connected = true, error = null) }
                        pending?.let { play(it.songs, it.startIndex, it.autoPlay) }
                        pending = null
                        pendingRestore?.let { restoreNow(it) }
                        pendingRestore = null
                        sync()
                    }
                    .onFailure { error ->
                        _state.update {
                            it.copy(
                                connected = false,
                                error = "播放器连接失败：${error.message ?: "未知错误"}",
                            )
                        }
                    }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    fun play(songs: List<Song>, startIndex: Int, autoPlay: Boolean = true) {
        if (songs.isEmpty()) return
        val index = startIndex.coerceIn(0, songs.lastIndex)
        originalQueue = songs.toList()
        val selected = songs[index]
        val playOrder = if (pendingShuffle == true) {
            materializedShuffle(songs, selected.id)
        } else songs
        val playIndex = playOrder.indexOfFirst { it.id == selected.id }.coerceAtLeast(0)
        queue = playOrder
        _queue.value = queue
        backStack.clear()
        saveQueueSnapshot()
        val mediaController = controller
        if (mediaController == null) {
            pending = PendingPlay(songs, index, autoPlay)
            return
        }
        AppGraph.container.clearActualQuality()
        controller?.shuffleModeEnabled = false
        windowStart = (playIndex - 20).coerceAtLeast(0)
        val end = (windowStart + WINDOW_SIZE).coerceAtMost(queue.size)
        val items = queue.subList(windowStart, end).map { it.toMediaItem() }
        runCatching {
            mediaController.setMediaItems(items, playIndex - windowStart, 0L)
            mediaController.prepare()
            mediaController.playWhenReady = autoPlay
        }.onFailure { error ->
            _state.update { it.copy(error = "无法开始播放：${error.message}") }
        }
        sync()
    }

    private fun loadWindow(startIndex: Int, autoPlay: Boolean) {
        val mediaController = controller ?: return
        if (queue.isEmpty()) return
        val index = startIndex.coerceIn(0, queue.lastIndex)
        windowStart = (index - 20).coerceAtLeast(0)
        val end = (windowStart + WINDOW_SIZE).coerceAtMost(queue.size)
        val items = queue.subList(windowStart, end).map { it.toMediaItem() }
        runCatching {
            mediaController.setMediaItems(items, index - windowStart, 0L)
            mediaController.prepare()
            mediaController.playWhenReady = autoPlay
        }.onFailure { error ->
            _state.update { it.copy(error = "加载播放队列失败：${error.message}") }
        }
        sync()
    }

    private fun extendWindowIfNeeded() {
        val mediaController = controller ?: return
        val localEnd = mediaController.mediaItemCount
        val fullEnd = windowStart + localEnd
        if (mediaController.currentMediaItemIndex >= localEnd - 12 && fullEnd < queue.size) {
            val addEnd = (fullEnd + 100).coerceAtMost(queue.size)
            runCatching {
                mediaController.addMediaItems(queue.subList(fullEnd, addEnd).map { it.toMediaItem() })
            }
        }
    }

    private fun scheduleQualityCheck(songId: Long, cached: Boolean) {
        qualityJob?.cancel()
        qualityJob = qualityScope.launch {
            if (!cached) delay(1_500L)
            if (AppGraph.container.actualQuality.value?.songId == songId) return@launch
            probeQualityNow(songId)
        }
    }

    private suspend fun probeQualityNow(songId: Long) {
            val container = AppGraph.container
            container.cachedQuality(songId)?.let {
                container.reportActualQuality(it)
                return
            }
            val requested = container.quality
            val levels = when (requested) {
                Quality.HIGHEST -> Quality.levelsHighToLow
                Quality.LOWEST -> Quality.levelsLowToHigh
                else -> (listOf(requested) + Quality.levelsHighToLow).distinct()
            }
            levels.forEach { level ->
                val info = runCatching {
                    container.api.songUrl(container.baseUrl, container.cookie, songId, level)
                }.getOrNull()
                if (info?.playable == true) {
                    container.reportActualQuality(
                        PlaybackQualityInfo(
                            songId = songId,
                            requestedLevel = requested,
                            actualLevel = info.level,
                            br = info.br,
                            type = info.type,
                            size = info.size,
                            trial = info.trial,
                        )
                    )
                    return
                }
            }
    }

    private suspend fun prefetchOne(song: Song) {
        synchronized(prefetching) {
            if (!prefetching.add(song.id)) return
        }
        updateCacheTask(song.id) { it.copy(state = CacheTaskState.DOWNLOADING) }
        var lastBytes = 0L
        var lastAt = System.currentTimeMillis()
        try {
            repeat(3) { attempt ->
                val complete = runCatching {
                    AppGraph.container.mediaCache.prefetch(song.id) { bytes, total ->
                        val now = System.currentTimeMillis()
                        val elapsed = (now - lastAt).coerceAtLeast(1L)
                        val speed = ((bytes - lastBytes).coerceAtLeast(0L) * 1_000L / elapsed)
                        updateCacheTask(song.id) { task ->
                            task.copy(
                                cachedBytes = bytes,
                                // CacheWriter 的 total 是当前请求长度，不是整首歌大小；
                                // 总大小只使用音质信息里的文件大小，避免错误地跳到 100%。
                                speedBytesPerSecond = speed,
                                state = CacheTaskState.DOWNLOADING,
                            )
                        }
                        lastBytes = bytes
                        lastAt = now
                    }
                }.getOrDefault(false)
                if (complete) {
                    val bytes = AppGraph.container.mediaCache.cachedBytes(song.id)
                        .coerceAtLeast(lastBytes)
                    val total = AppGraph.container.cachedQuality(song.id)?.size
                        ?.takeIf { it > 0L }
                        ?: if (bytes > 0L) bytes else 0L
                    updateCacheTask(song.id) {
                        it.copy(
                            cachedBytes = bytes,
                            totalBytes = total,
                            speedBytesPerSecond = 0L,
                            state = CacheTaskState.DONE,
                        )
                    }
                    return
                }
                if (attempt < 2) delay(3_000L)
            }
            updateCacheTask(song.id) {
                it.copy(speedBytesPerSecond = 0L, state = CacheTaskState.FAILED)
            }
        } finally {
            synchronized(prefetching) { prefetching.remove(song.id) }
            cacheOfflineAssets(song)
        }
    }

    private suspend fun cacheOfflineAssets(song: Song) {
        val container = AppGraph.container
        if (!container.offlineAssets.hasLyrics(song.id)) {
            runCatching {
                container.api.lyric(container.baseUrl, container.cookie, song.id)
            }.onSuccess { lyrics ->
                if (lyrics.isNotEmpty()) container.offlineAssets.writeLyrics(song.id, lyrics)
            }
        }
        runCatching { container.offlineAssets.cacheCover(song.coverUrl) }
    }

    /** 设置页每 500ms 调用；即使缓存任务协程没有更新，也强制从磁盘对账一次 */
    fun refreshCacheTaskProgress() {
        val now = System.currentTimeMillis()
        _cacheTasks.update { tasks ->
            tasks.map { task ->
                val diskBytes = AppGraph.container.mediaCache.cachedBytes(task.songId)
                val total = AppGraph.container.cachedQuality(task.songId)?.size
                    ?.takeIf { it > 0L } ?: task.totalBytes
                // 下载中的临时文件不会立刻出现在 SimpleCache.getCachedBytes 里，
                // 以 CacheWriter.ProgressListener 的字节为准，不能让磁盘对账把它冲回 0。
                val bytes = if (task.state == CacheTaskState.DOWNLOADING) {
                    maxOf(task.cachedBytes, diskBytes)
                } else diskBytes
                val previous = cacheSpeedSamples[task.songId]
                val diskSpeed = if (previous != null && now > previous.second) {
                    ((bytes - previous.first).coerceAtLeast(0L) * 1_000L /
                        (now - previous.second).coerceAtLeast(1L))
                } else 0L
                cacheSpeedSamples[task.songId] = bytes to now
                val done = task.state == CacheTaskState.DONE ||
                    (total > 0L && bytes >= total)
                task.copy(
                    cachedBytes = bytes,
                    totalBytes = total,
                    speedBytesPerSecond = if (done) 0L
                        else if (task.state == CacheTaskState.DOWNLOADING) {
                            maxOf(task.speedBytesPerSecond, diskSpeed)
                        } else diskSpeed,
                    state = when {
                        done -> CacheTaskState.DONE
                        task.state == CacheTaskState.FAILED -> CacheTaskState.FAILED
                        bytes > 0L -> CacheTaskState.DOWNLOADING
                        else -> task.state
                    },
                )
            }
        }
    }

    private fun reconcileCacheTasks(songs: List<Song>) {
        songs.forEach { song ->
            val bytes = AppGraph.container.mediaCache.cachedBytes(song.id)
            if (bytes <= 0L) return@forEach
            updateCacheTask(song.id) { task ->
                val total = AppGraph.container.cachedQuality(song.id)?.size
                    ?: task.totalBytes.takeIf { it > 0L }
                    ?: bytes
                val done = bytes >= total
                task.copy(
                    cachedBytes = bytes,
                    totalBytes = total,
                    speedBytesPerSecond = if (done) 0L else task.speedBytesPerSecond,
                    state = when {
                        done -> CacheTaskState.DONE
                        task.state == CacheTaskState.FAILED -> CacheTaskState.FAILED
                        else -> CacheTaskState.DOWNLOADING
                    },
                )
            }
        }
    }

    private fun updateCacheTask(songId: Long, transform: (CacheTaskStatus) -> CacheTaskStatus) {
        _cacheTasks.update { tasks ->
            tasks.map { if (it.songId == songId) transform(it) else it }
        }
    }

    private fun tryDecoderFallback(error: PlaybackException): Boolean {
        val errorText = generateSequence(error as Throwable) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" ")
        // 192kHz FLAC / 音频输出卡死时，Media3 会抛 ERROR_CODE_UNSPECIFIED 的
        // "Playback stuck buffering and not loading"，这属于解码/输出恢复范围。
        val decoderIssue = error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
            error.errorCode == PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED ||
            error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
            error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ||
            error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ||
            error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED ||
            error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED ||
            errorText.contains("MediaCodecAudioRenderer", ignoreCase = true) ||
            errorText.contains("Playback stuck buffering and not loading", ignoreCase = true)
        if (!decoderIssue) return false
        val current = _state.value.current ?: return false
        val position = _state.value.positionMs.coerceAtLeast(0L)
        val requested = AppGraph.container.playbackQuality()

        // 先原地重载：暂停/恢复后解码器可能只是进入了坏状态，设备本身仍支持 192kHz。
        if (decoderRecoveryAttempts == 0) {
            decoderRecoveryAttempts++
            _state.update {
                it.copy(
                    isPlaying = false,
                    error = "音频解码异常，正在从当前位置恢复播放…",
                )
            }
            retryJob?.cancel()
            retryJob = scope.launch {
                delay(600L)
                val mediaController = controller ?: return@launch
                val index = mediaController.currentMediaItemIndex
                if (index >= 0) {
                    runCatching { mediaController.stop() }
                    mediaController.seekTo(index, position)
                    mediaController.prepare()
                    mediaController.play()
                }
            }
            return true
        }

        // 同一音质连续失败，才降级：优先无损，再退到 320k。
        val fallback = when (requested) {
            Quality.JYMASTER, Quality.HIGHEST, Quality.SKY, Quality.JYEFFECT,
            Quality.HIRES -> Quality.LOSSLESS
            Quality.LOSSLESS -> Quality.EXHIGH
            else -> return false
        }
        AppGraph.container.setDecoderFallbackQuality(fallback)
        // 同 URI 的缓存可能还是高码率文件，先移除，否则会再次解码失败
        AppGraph.container.mediaCache.removeCached(current.id)
        _state.update {
            it.copy(
                isPlaying = false,
                error = "高解析度音频连续解码失败，已切换到 ${Quality.label(fallback)} 重试",
            )
        }
        retryJob?.cancel()
        retryJob = scope.launch {
            delay(800L)
            val mediaController = controller ?: return@launch
            val index = mediaController.currentMediaItemIndex
            if (index >= 0) {
                runCatching { mediaController.stop() }
                mediaController.seekTo(index, position)
                mediaController.prepare()
                mediaController.play()
            }
        }
        return true
    }

    private fun scheduleCacheCleanup(songId: Long, allowCurrent: Boolean = false) {
        cacheCleanupJobs.remove(songId)?.cancel()
        val job = scope.launch {
            delay(60_000L)
            if (!allowCurrent && _state.value.current?.id == songId) return@launch
            if (allowCurrent && _state.value.current?.id == songId && _state.value.isPlaying) {
                return@launch
            }
            withContext(Dispatchers.IO) {
                AppGraph.container.mediaCache.removeCached(songId)
            }
            cacheCleanupJobs.remove(songId)
        }
        cacheCleanupJobs[songId] = job
    }

    private fun playQueueIndexInternal(index: Int) {
        queue.getOrNull(index) ?: return
        val controller = controller ?: return
        val local = index - windowStart
        if (local in 0 until controller.mediaItemCount) {
            controller.seekTo(local, 0L)
            controller.play()
        } else {
            loadWindow(index, autoPlay = true)
        }
    }

    private fun rebuildQueue(newQueue: List<Song>, index: Int, positionMs: Long, autoPlay: Boolean) {
        val mediaController = controller ?: return
        queue = newQueue
        _queue.value = queue
        backStack.clear()
        saveQueueSnapshot()
        windowStart = (index - 20).coerceAtLeast(0)
        val end = (windowStart + WINDOW_SIZE).coerceAtMost(queue.size)
        val items = queue.subList(windowStart, end).map { it.toMediaItem() }
        runCatching {
            mediaController.setMediaItems(items, index - windowStart, positionMs.coerceAtLeast(0L))
            mediaController.prepare()
            mediaController.playWhenReady = autoPlay
        }
        sync()
    }

    fun restoreLast(song: Song, positionMs: Long, autoPlay: Boolean = false) {
        restoreQueue(listOf(song), 0, positionMs, autoPlay)
    }

    fun restoreQueue(queue: List<Song>, index: Int, positionMs: Long, autoPlay: Boolean) {
        if (queue.isEmpty()) return
        val safeIndex = index.coerceIn(0, queue.lastIndex)
        val restore = PendingRestore(queue, safeIndex, positionMs, autoPlay)
        if (controller == null) {
            pendingRestore = restore
            return
        }
        restoreNow(restore)
    }

    private fun restoreNow(restore: PendingRestore) {
        val mediaController = controller ?: return
        originalQueue = restore.queue.toList()
        val selected = restore.queue.getOrNull(restore.index)
            ?: restore.queue.first()
        val restoredQueue = if (pendingShuffle == true) {
            materializedShuffle(restore.queue, selected.id)
        } else restore.queue
        val restoredIndex = restoredQueue.indexOfFirst { it.id == selected.id }
            .coerceAtLeast(0)
        queue = restoredQueue
        _queue.value = queue
        mediaController.shuffleModeEnabled = false
        windowStart = (restoredIndex - 20).coerceAtLeast(0)
        val end = (windowStart + WINDOW_SIZE).coerceAtMost(queue.size)
        val items = queue.subList(windowStart, end).map { it.toMediaItem() }
        runCatching {
            mediaController.setMediaItems(
                items,
                restoredIndex - windowStart,
                restore.positionMs.coerceAtLeast(0L),
            )
            mediaController.prepare()
            mediaController.playWhenReady = restore.autoPlay
        }
        saveQueueSnapshot()
        sync()
    }

    private fun saveQueueSnapshot() {
        // 保存用户原始队列；随机顺序只在本次播放中物化，重启后重新洗牌
        val snapshot = (originalQueue ?: queue).toList()
        if (snapshot.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                AppGraph.container.sessionStore.savePlaybackQueue(snapshot)
            }
        }
    }

    private fun saveSnapshot(force: Boolean = false) {
        val mediaController = controller ?: return
        val now = System.currentTimeMillis()
        if (!force && now - lastSnapshotAt < 5_000L) return
        val fullIndex = currentFullIndex(mediaController)
        val song = queue.getOrNull(fullIndex) ?: return
        val position = mediaController.currentPosition.coerceAtLeast(0L)
        lastSnapshotAt = now
        scope.launch(Dispatchers.IO) {
            runCatching {
                AppGraph.container.sessionStore.saveLastPlayback(song, position)
            }
        }
    }

    fun refreshState() {
        controller?.let { sync() }
    }

    private fun currentFullIndex(mediaController: MediaController): Int {
        val local = mediaController.currentMediaItemIndex
        val byPosition = windowStart + local
        val mediaId = mediaController.currentMediaItem?.mediaId?.toLongOrNull()
        val byId = mediaId?.let { id -> queue.indexOfFirst { it.id == id } } ?: -1
        return if (byId >= 0) byId else byPosition.coerceIn(0, queue.lastIndex.coerceAtLeast(0))
    }

    private fun sync() {
        val mediaController = controller ?: return
        val localIndex = mediaController.currentMediaItemIndex
        val fullIndex = currentFullIndex(mediaController)
        val current = queue.getOrNull(fullIndex)
        val duration = mediaController.duration.takeIf { it > 0L } ?: current?.durationMs ?: 0L
        _state.update {
            it.copy(
                connected = true,
                current = current,
                currentIndex = fullIndex,
                isPlaying = mediaController.isPlaying,
                positionMs = mediaController.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                bufferedMs = mediaController.bufferedPosition.coerceAtLeast(0L),
                repeatMode = mediaController.repeatMode,
                shuffle = pendingShuffle ?: mediaController.shuffleModeEnabled,
            )
        }
    }

    private fun syncPosition(mediaController: MediaController) {
        val fullIndex = currentFullIndex(mediaController)
        val duration = mediaController.duration.takeIf { it > 0L }
            ?: queue.getOrNull(fullIndex)?.durationMs
            ?: 0L
        val currentSong = queue.getOrNull(fullIndex)
        // 预缓存下一首时，数据源可能把下一首的音质写进全局状态；当前歌曲用自身缓存记录纠正
        currentSong?.let { song ->
            val known = AppGraph.container.cachedQuality(song.id)
            if (known != null && AppGraph.container.actualQuality.value?.songId != song.id) {
                AppGraph.container.reportActualQuality(known)
            }
        }
        val qualitySize = AppGraph.container.actualQuality.value
            ?.takeIf { it.songId == currentSong?.id }
            ?.size ?: 0L
        val cachedBytes = currentSong?.let { AppGraph.container.mediaCache.cachedBytes(it.id) } ?: 0L
        val cacheProgress = if (qualitySize > 0L) {
            (cachedBytes.toFloat() / qualitySize.toFloat()).coerceIn(0f, 1f)
        } else 0f
        _state.update {
            it.copy(
                currentIndex = fullIndex,
                current = currentSong,
                positionMs = mediaController.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                bufferedMs = mediaController.bufferedPosition.coerceAtLeast(0L),
                cacheProgress = cacheProgress,
            )
        }
    }

    fun stop() {
        controller?.stop()
        queue = emptyList()
        _queue.value = emptyList()
        originalQueue = null
        backStack.clear()
        _state.update { PlayerUiState(connected = it.connected) }
        saveQueueSnapshot()
    }

    fun toggle() {
        val mediaController = controller ?: return
        if (mediaController.isPlaying) mediaController.pause() else mediaController.play()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun reloadCurrentForQuality() {
        val mediaController = controller ?: return
        val index = mediaController.currentMediaItemIndex
        if (index < 0) return
        val position = mediaController.currentPosition.coerceAtLeast(0L)
        mediaController.seekTo(index, position)
        mediaController.prepare()
    }

    fun setShuffle(enabled: Boolean) {
        if (pendingShuffle == enabled) return
        pendingShuffle = enabled
        val current = _state.value.current
        val position = _state.value.positionMs
        val playing = _state.value.isPlaying
        if (enabled) {
            originalQueue = originalQueue ?: queue.toList()
            val selectedId = current?.id ?: queue.firstOrNull()?.id
            val shuffled = materializedShuffle(queue, selectedId)
            val index = shuffled.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
            controller?.shuffleModeEnabled = false
            rebuildQueue(shuffled, index, position, playing)
        } else {
            val restored = originalQueue ?: queue
            val selectedId = current?.id
            val index = restored.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
            controller?.shuffleModeEnabled = false
            rebuildQueue(restored, index, position, playing)
        }
        _state.update { it.copy(shuffle = enabled) }
        scope.launch(Dispatchers.IO) {
            runCatching { AppGraph.container.sessionStore.savePlaybackMode(pendingRepeatMode ?: 0, enabled) }
        }
    }

    private fun materializedShuffle(source: List<Song>, currentId: Long?): List<Song> {
        if (source.size <= 1) return source
        val current = currentId?.let { id -> source.firstOrNull { it.id == id } }
        val rest = source.filter { it.id != current?.id }.shuffled()
        return if (current != null) listOf(current) + rest else rest
    }

    fun setRepeatMode(mode: Int) {
        pendingRepeatMode = mode
        controller?.repeatMode = mode
        scope.launch(Dispatchers.IO) {
            runCatching { AppGraph.container.sessionStore.savePlaybackMode(mode, pendingShuffle ?: false) }
        }
    }

    fun next() {
        val mediaController = controller ?: return
        if (queue.isEmpty()) return
        val currentIndex = windowStart + mediaController.currentMediaItemIndex
        val index = when {
            currentIndex < queue.lastIndex -> currentIndex + 1
            mediaController.repeatMode == Player.REPEAT_MODE_ALL -> 0
            mediaController.repeatMode == Player.REPEAT_MODE_ONE -> currentIndex
            else -> null
        } ?: return
        playQueueIndex(index)
    }

    fun previous() {
        val mediaController = controller ?: return
        if (queue.isEmpty()) return
        if (backStack.isNotEmpty()) {
            playQueueIndexInternal(backStack.removeLast())
            return
        }
        val currentIndex = windowStart + mediaController.currentMediaItemIndex
        val index = when {
            currentIndex > 0 -> currentIndex - 1
            mediaController.repeatMode == Player.REPEAT_MODE_ALL -> queue.lastIndex
            else -> null
        } ?: return
        playQueueIndexInternal(index)
    }

    fun playQueueIndex(index: Int) {
        val mediaController = controller ?: return
        val current = windowStart + mediaController.currentMediaItemIndex
        if (current != index) {
            if (current in queue.indices) {
                backStack.addLast(current)
                while (backStack.size > 50) backStack.removeFirst()
            }
            playQueueIndexInternal(index)
        }
    }

    fun addToQueue(song: Song) {
        if (queue.any { it.id == song.id }) return
        queue = queue + song
        _queue.value = queue
        controller?.addMediaItem(song.toMediaItem())
        saveQueueSnapshot()
    }

    fun appendToQueue(songs: List<Song>) {
        if (songs.isEmpty()) return
        val existing = queue.map { it.id }.toSet()
        val fresh = songs.filter { it.id !in existing }
        if (fresh.isEmpty()) return
        originalQueue = (originalQueue ?: queue) + fresh
        val appended = if (pendingShuffle == true) fresh.shuffled() else fresh
        queue = queue + appended
        _queue.value = queue
        controller?.addMediaItems(appended.map { it.toMediaItem() })
        saveQueueSnapshot()
    }

    fun removeFromQueue(songId: Long) {
        val index = queue.indexOfFirst { it.id == songId }
        if (index < 0) return
        val current = _state.value.current
        val position = _state.value.positionMs
        val playing = _state.value.isPlaying
        val newQueue = queue.toMutableList().apply { removeAt(index) }
        if (newQueue.isEmpty()) {
            stop()
            return
        }
        val newIndex = current?.let { song -> newQueue.indexOfFirst { it.id == song.id } }
            ?.coerceAtLeast(0) ?: 0
        rebuildQueue(newQueue, newIndex, position, playing)
    }

    fun pinToTop(songId: Long) {
        val index = queue.indexOfFirst { it.id == songId }
        if (index <= 0) return
        val song = queue[index]
        val current = _state.value.current
        val position = _state.value.positionMs
        val playing = _state.value.isPlaying
        val newQueue = listOf(song) + queue.filterIndexed { i, _ -> i != index }
        val newIndex = current?.let { s -> newQueue.indexOfFirst { it.id == s.id } }
            ?.coerceAtLeast(0) ?: 0
        rebuildQueue(newQueue, newIndex, position, playing)
    }

    fun beginQueuePreparation() {
        queuePreparing = true
    }

    fun finishQueuePreparation() {
        queuePreparing = false
    }

    private fun Song.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(name)
            .setArtist(artists)
            .setAlbumTitle(album)
            .setDurationMs(durationMs)
            .setIsPlayable(true)
            .apply {
                if (coverUrl.isNotBlank()) setArtworkUri(Uri.parse(coverUrl))
            }
            .build()
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri("cloudisle://track/$id")
            .setMediaMetadata(metadata)
            .build()
    }
}
