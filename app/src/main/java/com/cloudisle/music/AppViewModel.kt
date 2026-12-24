package com.cloudisle.music

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cloudisle.music.data.ApiException
import com.cloudisle.music.data.ArtistDetail
import com.cloudisle.music.data.ArtistRef
import com.cloudisle.music.data.Comment
import com.cloudisle.music.data.LyricLine
import com.cloudisle.music.data.NcmApi
import com.cloudisle.music.data.Playlist
import com.cloudisle.music.data.PlaylistDetail
import com.cloudisle.music.data.Profile
import com.cloudisle.music.data.QrLoginState
import com.cloudisle.music.data.QrStatus
import com.cloudisle.music.data.Quality
import com.cloudisle.music.data.UpdateChecker
import com.cloudisle.music.data.UpdateInfo
import com.cloudisle.music.data.SearchResults
import com.cloudisle.music.data.Song
import com.cloudisle.music.data.StoredSession
import com.cloudisle.music.playback.PlayerController
import com.cloudisle.music.playback.PlayerUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class LoginMode { PASSWORD, CAPTCHA, QR }

enum class SearchTab { SONGS, PLAYLISTS }

sealed interface Destination {
    data object Home : Destination
    data object Search : Destination
    data object Library : Destination
    data class Playlist(val id: Long, val title: String) : Destination
    data class Artist(val id: Long, val title: String) : Destination
}

data class LoginUiState(
    val phone: String = "",
    val password: String = "",
    val captcha: String = "",
    val mode: LoginMode = LoginMode.QR,
    val loading: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    val captchaCooldown: Int = 0,
    val qr: QrLoginState = QrLoginState(),
)

data class AuthUiState(
    val ready: Boolean = false,
    val loggedIn: Boolean = false,
    val checking: Boolean = false,
    val profile: Profile? = null,
)

data class HomeUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val dailySongs: List<Song> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val userPlaylists: List<Playlist> = emptyList(),
)

data class SearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val submitted: Boolean = false,
    val songs: List<Song> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val error: String? = null,
    val tab: SearchTab = SearchTab.SONGS,
)

data class PlaylistUiState(
    val id: Long = 0L,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val detail: PlaylistDetail? = null,
    val error: String? = null,
)

data class QueueImportState(
    val active: Boolean = false,
    val loaded: Int = 0,
    val total: Int = 0,
)

data class ArtistUiState(
    val id: Long = 0L,
    val loading: Boolean = false,
    val detail: ArtistDetail? = null,
    val error: String? = null,
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as CloudIsleApp).container
    private val api: NcmApi = container.api

    val player = PlayerController(application)
    val playerState: StateFlow<PlayerUiState> = player.state
    val queue: StateFlow<List<Song>> = player.queueFlow
    private val _queueImport = MutableStateFlow(QueueImportState())
    val queueImport: StateFlow<QueueImportState> = _queueImport.asStateFlow()
    private val _queueNotice = MutableStateFlow<String?>(null)
    val queueNotice: StateFlow<String?> = _queueNotice.asStateFlow()
    val cacheTasks: StateFlow<List<com.cloudisle.music.playback.CacheTaskStatus>> =
        player.cacheTasks
    val actualQuality = container.actualQuality
    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    val cacheLimitGb: StateFlow<Int> = container.session
        .map { it.cacheLimitGb }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 2)

    private val _auth = MutableStateFlow(AuthUiState())
    val auth: StateFlow<AuthUiState> = _auth.asStateFlow()

    private val _login = MutableStateFlow(LoginUiState())
    val login: StateFlow<LoginUiState> = _login.asStateFlow()

    private val _home = MutableStateFlow(HomeUiState())
    val home: StateFlow<HomeUiState> = _home.asStateFlow()

    private val _search = MutableStateFlow(SearchUiState())
    val search: StateFlow<SearchUiState> = _search.asStateFlow()

    private val _playlist = MutableStateFlow(PlaylistUiState())
    val playlist: StateFlow<PlaylistUiState> = _playlist.asStateFlow()

    private val _artist = MutableStateFlow(ArtistUiState())
    val artist: StateFlow<ArtistUiState> = _artist.asStateFlow()

    private val _artistPicker = MutableStateFlow<List<ArtistRef>?>(null)
    val artistPicker: StateFlow<List<ArtistRef>?> = _artistPicker.asStateFlow()

    private val _quality = MutableStateFlow(Quality.JYMASTER)
    val quality: StateFlow<String> = _quality.asStateFlow()

    private val _lyrics = MutableStateFlow<List<LyricLine>>(emptyList())
    val lyrics: StateFlow<List<LyricLine>> = _lyrics.asStateFlow()

    private val _comments = MutableStateFlow<List<Comment>>(emptyList())
    val comments: StateFlow<List<Comment>> = _comments.asStateFlow()

    private val _commentsTotal = MutableStateFlow(0)
    val commentsTotal: StateFlow<Int> = _commentsTotal.asStateFlow()

    private val _commentsLoading = MutableStateFlow(false)
    val commentsLoading: StateFlow<Boolean> = _commentsLoading.asStateFlow()

    private val _commentsHasMore = MutableStateFlow(false)
    val commentsHasMore: StateFlow<Boolean> = _commentsHasMore.asStateFlow()

    private val _likedIds = MutableStateFlow<Set<Long>>(emptySet())
    val likedIds: StateFlow<Set<Long>> = _likedIds.asStateFlow()

    private val _showPlayer = MutableStateFlow(false)
    val showPlayer: StateFlow<Boolean> = _showPlayer.asStateFlow()

    private val _settingsOpen = MutableStateFlow(false)
    val settingsOpen: StateFlow<Boolean> = _settingsOpen.asStateFlow()

    private val _stack = MutableStateFlow<List<Destination>>(listOf(Destination.Home))
    val destination: StateFlow<Destination> = _stack
        .map { it.last() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Destination.Home)

    private val lyricCache = mutableMapOf<Long, List<LyricLine>>()
    private var commentSongId: Long = 0L
    private var commentJob: Job? = null
    private var scrobbleSongId: Long = 0L
    private var scrobbleSourceId: Long = 0L
    private var scrobbleStarted: Boolean = false
    private var scrobbleReported: Boolean = false
    private var scrobbleListenedMs: Long = 0L
    private var scrobbleLastPositionMs: Long = 0L
    private var scrobbleThresholdMs: Long = 30_000L
    private var playlistPlayJob: Job? = null
    private var qrJob: Job? = null
    private var captchaJob: Job? = null

    init {
        viewModelScope.launch {
            val stored = container.sessionStore.session.first()
            _quality.value = stored.quality
            container.mediaCache.updateCacheLimit(stored.cacheLimitGb * 1024L * 1024L * 1024L)
            player.setRepeatMode(stored.repeatMode)
            player.setShuffle(stored.shuffle)
            if (stored.cookie.isNotBlank()) {
                verifySession(stored)
            } else {
                _auth.value = AuthUiState(ready = true)
            }
        }
        player.onQueuePreparingNotice = {
            _queueNotice.value = "播放列表还没有统计完 (｡•́︿•̀｡) 稍微等一会叭"
        }
        observeCurrentSong()
        observePlaybackHistory()
        viewModelScope.launch {
            delay(2_500)
            if (container.session.value.autoCheckUpdates) checkForUpdates(silent = true)
        }
        viewModelScope.launch {
            val snapshot = runCatching { container.sessionStore.lastPlayback() }.getOrNull()
            if (snapshot != null && player.state.value.current == null) {
                // 快照只用于定位歌曲；封面和歌名尽量重新取一次，避免旧错误封面
                val fresh = runCatching { api.songDetails(listOf(snapshot.song.id)).firstOrNull { it.id == snapshot.song.id } }
                    .getOrNull()
                val song = if (fresh != null) {
                    snapshot.song.copy(
                        name = fresh.name,
                        artists = fresh.artists,
                        album = fresh.album,
                        coverUrl = fresh.coverUrl,
                        durationMs = fresh.durationMs,
                        artistRefs = fresh.artistRefs,
                    )
                } else snapshot.song
                val launchAutoPlay = runCatching {
                    container.sessionStore.session.first().autoPlayOnLaunch
                }.getOrDefault(autoPlayOnLaunch.value)
                val openPlayerOnLaunch = runCatching {
                    container.sessionStore.session.first().autoOpenPlayerOnLaunch
                }.getOrDefault(autoOpenPlayerOnLaunch.value)
                val storedQueue = runCatching { container.sessionStore.lastQueue() }
                    .getOrDefault(emptyList())
                val queue = if (storedQueue.isEmpty()) {
                    listOf(song)
                } else {
                    storedQueue.toMutableList().apply {
                        if (none { it.id == song.id }) add(0, song)
                    }
                }
                val index = queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                player.restoreQueue(queue, index, snapshot.positionMs, launchAutoPlay)
                if (openPlayerOnLaunch) _showPlayer.value = true
            }
        }
    }

    private suspend fun verifySession(stored: StoredSession) {
        _auth.value = AuthUiState(ready = false, checking = true)
        runCatching { api.loginStatus(stored.baseUrl, stored.cookie) }
            .onSuccess { profile ->
                if (profile != null) {
                    container.sessionStore.saveLogin(stored.cookie, profile)
                    _auth.value = AuthUiState(ready = true, loggedIn = true, profile = profile)
                    loadLikedSongs()
                    loadHome()
                } else {
                    container.sessionStore.clearLogin()
                    _auth.value = AuthUiState(ready = true)
                    _login.update { it.copy(error = "登录已过期，请重新登录") }
                }
            }
            .onFailure { error ->
                _auth.value = AuthUiState(ready = true)
                _login.update {
                    it.copy(error = "无法连接网易云：${humanError(error)}")
                }
            }
    }

    fun continueAsGuest() {
        qrJob?.cancel()
        qrJob = null
        api.clearCookies()
        container.applySessionForImmediateUse(container.baseUrl, "")
        _likedIds.value = emptySet()
        _auth.value = AuthUiState(ready = true, loggedIn = true, profile = null)
        _login.update { it.copy(loading = false, error = null, info = null) }
        loadHome()
    }

    fun retrySession() {
        viewModelScope.launch {
            val stored = container.sessionStore.session.first()
            if (stored.cookie.isNotBlank()) verifySession(stored)
            else _auth.value = AuthUiState(ready = true)
        }
    }

    fun updatePhone(value: String) {
        _login.update { it.copy(phone = value.filter { c -> c.isDigit() }.take(11), error = null) }
    }

    fun updatePassword(value: String) {
        _login.update { it.copy(password = value, error = null) }
    }

    fun updateCaptcha(value: String) {
        _login.update { it.copy(captcha = value.filter { c -> c.isDigit() }.take(6), error = null) }
    }

    fun switchLoginMode(mode: LoginMode) {
        if (mode == LoginMode.QR) {
            _login.update { it.copy(mode = mode, error = null, info = null) }
            startQrLogin()
        } else {
            qrJob?.cancel()
            qrJob = null
            _login.update { it.copy(mode = mode, error = null, info = null, qr = QrLoginState()) }
        }
    }

    fun sendCaptcha() {
        val state = _login.value
        if (state.phone.length < 11) {
            _login.update { it.copy(error = "请输入 11 位手机号") }
            return
        }
        if (state.captchaCooldown > 0) return
        viewModelScope.launch {
            _login.update { it.copy(error = null, info = null) }
            runCatching {
                api.sendCaptcha("direct", state.phone)
            }.onSuccess {
                _login.update { it.copy(info = "验证码已发送，请查看短信") }
                captchaJob?.cancel()
                captchaJob = viewModelScope.launch {
                    for (remain in 60 downTo 1) {
                        _login.update { it.copy(captchaCooldown = remain) }
                        delay(1_000)
                    }
                    _login.update { it.copy(captchaCooldown = 0) }
                }
            }.onFailure { error ->
                _login.update { it.copy(error = "发送验证码失败：${humanError(error)}") }
            }
        }
    }

    fun loginWithPassword() {
        val state = _login.value
        if (state.phone.length < 11) {
            _login.update { it.copy(error = "请输入 11 位手机号") }
            return
        }
        if (state.password.isBlank()) {
            _login.update { it.copy(error = "请输入密码") }
            return
        }
        viewModelScope.launch {
            _login.update { it.copy(loading = true, error = null, info = null) }
            api.clearCookies()
            runCatching { api.loginCellphone("direct", state.phone, password = state.password) }
                .onSuccess { cookie -> finishLogin("direct", cookie) }
                .onFailure { error ->
                    _login.update {
                        it.copy(loading = false, error = "登录失败：${humanError(error)}")
                    }
                }
        }
    }

    fun loginWithCaptcha() {
        val state = _login.value
        if (state.phone.length < 11) {
            _login.update { it.copy(error = "请输入 11 位手机号") }
            return
        }
        if (state.captcha.length < 4) {
            _login.update { it.copy(error = "请输入短信验证码") }
            return
        }
        viewModelScope.launch {
            _login.update { it.copy(loading = true, error = null, info = null) }
            api.clearCookies()
            runCatching { api.loginCellphone("direct", state.phone, captcha = state.captcha) }
                .onSuccess { cookie -> finishLogin("direct", cookie) }
                .onFailure { error ->
                    _login.update {
                        it.copy(loading = false, error = "登录失败：${humanError(error)}")
                    }
                }
        }
    }

    fun refreshQr() {
        startQrLogin()
    }

    fun cancelQrLogin() {
        qrJob?.cancel()
        qrJob = null
        _login.update {
            it.copy(
                loading = false,
                error = null,
                info = null,
                qr = QrLoginState(),
            )
        }
    }

    private fun startQrLogin() {
        qrJob?.cancel()
        qrJob = viewModelScope.launch {
            _login.update {
                it.copy(
                    loading = false,
                    error = null,
                    info = null,
                    qr = QrLoginState(status = QrStatus.LOADING),
                )
            }
            val url = "direct"
            val key = runCatching { api.qrKey(url) }.getOrElse { error ->
                _login.update {
                    it.copy(
                        qr = QrLoginState(
                            status = QrStatus.ERROR,
                            message = "二维码生成失败：${humanError(error)}",
                        )
                    )
                }
                return@launch
            }
            val image = runCatching { api.qrCreate(url, key) }.getOrElse { error ->
                _login.update {
                    it.copy(
                        qr = QrLoginState(
                            key = key,
                            status = QrStatus.ERROR,
                            message = "二维码生成失败：${humanError(error)}",
                        )
                    )
                }
                return@launch
            }
            _login.update {
                it.copy(
                    qr = QrLoginState(
                        key = key,
                        imageData = image,
                        status = QrStatus.WAITING,
                        message = "请使用网易云音乐 App 扫码",
                    )
                )
            }

            while (isActive) {
                delay(2_000)
                val result = runCatching { api.qrCheck(url, key) }.getOrElse { error ->
                    _login.update {
                        it.copy(
                            qr = it.qr.copy(
                                status = QrStatus.ERROR,
                                message = "二维码状态查询失败：${humanError(error)}",
                            )
                        )
                    }
                    return@launch
                }
                when (result.code) {
                    800 -> {
                        _login.update {
                            it.copy(
                                qr = it.qr.copy(
                                    status = QrStatus.EXPIRED,
                                    message = "二维码已过期，请刷新",
                                )
                            )
                        }
                        return@launch
                    }
                    801 -> _login.update {
                        it.copy(qr = it.qr.copy(status = QrStatus.WAITING, message = "等待扫码"))
                    }
                    802 -> _login.update {
                        it.copy(
                            qr = it.qr.copy(
                                status = QrStatus.SCANNED,
                                message = "已扫码，请在手机上确认登录",
                            )
                        )
                    }
                    803 -> {
                        val cookie = result.cookie
                        if (cookie.isNullOrBlank()) {
                            _login.update {
                                it.copy(
                                    qr = it.qr.copy(
                                        status = QrStatus.ERROR,
                                        message = "登录成功但没有拿到 Cookie",
                                    )
                                )
                            }
                        } else {
                            qrJob = null
                            finishLogin(url, cookie)
                        }
                        return@launch
                    }
                    else -> _login.update {
                        it.copy(
                            qr = it.qr.copy(
                                status = QrStatus.ERROR,
                                message = result.message.ifBlank { "扫码登录失败（${result.code}）" },
                            )
                        )
                    }
                }
            }
        }
    }

    private suspend fun finishLogin(baseUrl: String, cookie: String) {
        container.applySessionForImmediateUse(baseUrl, cookie)
        val profile = runCatching { api.loginStatus(baseUrl, cookie) }.getOrNull()
        container.sessionStore.saveLogin(cookie, profile)
        _auth.value = AuthUiState(ready = true, loggedIn = true, profile = profile)
        loadLikedSongs()
        _login.update {
            it.copy(
                loading = false,
                error = null,
                info = null,
                password = "",
                captcha = "",
                qr = QrLoginState(status = QrStatus.SUCCESS, message = "登录成功"),
            )
        }
        loadHome()
    }

    fun logout() {
        qrJob?.cancel()
        qrJob = null
        captchaJob?.cancel()
        captchaJob = null
        api.clearCookies()
        viewModelScope.launch {
            runCatching { api.logout(container.baseUrl, container.cookie) }
            container.sessionStore.clearLogin()
            container.applySessionForImmediateUse(container.baseUrl, "")
            player.stop()
            lyricCache.clear()
            _lyrics.value = emptyList()
            _comments.value = emptyList()
            _commentsTotal.value = 0
            _commentsHasMore.value = false
            _auth.value = AuthUiState(ready = true)
            _likedIds.value = emptySet()
            _home.value = HomeUiState()
            _search.value = SearchUiState()
            _playlist.value = PlaylistUiState()
            _artist.value = ArtistUiState()
            _artistPicker.value = null
            _stack.value = listOf(Destination.Home)
            _showPlayer.value = false
            _settingsOpen.value = false
            _login.update {
                it.copy(
                    loading = false,
                    error = null,
                    info = null,
                    password = "",
                    captcha = "",
                    qr = QrLoginState(),
                )
            }
        }
    }

    fun loadHome() {
        if (!_auth.value.loggedIn || _home.value.loading) return
        viewModelScope.launch {
            _home.update { it.copy(loading = true, error = null) }
            val base = container.baseUrl
            val cookie = container.cookie
            val uid = _auth.value.profile?.userId ?: 0L
            val result = coroutineScope {
                val playlistsDeferred = async {
                    runCatching { api.personalized(base, cookie, 12) }
                }
                val dailyDeferred = async {
                    runCatching { api.recommendSongs(base, cookie) }
                }
                val userDeferred = async {
                    if (uid > 0) runCatching { api.userPlaylists(base, cookie, uid) }
                    else Result.success(emptyList<Playlist>())
                }
                Triple(
                    playlistsDeferred.await(),
                    dailyDeferred.await(),
                    userDeferred.await(),
                )
            }
            val (playlistsResult, dailyResult, userResult) = result
            val daily = dailyResult.getOrDefault(emptyList())
            val playlists = playlistsResult.getOrDefault(emptyList())
            val userPlaylists = userResult.getOrDefault(emptyList())
            val firstError = listOf(dailyResult, playlistsResult, userResult)
                .firstNotNullOfOrNull { it.exceptionOrNull() }
            _home.value = HomeUiState(
                loading = false,
                error = if (daily.isEmpty() && playlists.isEmpty() && firstError != null) {
                    "加载首页失败：${humanError(firstError)}"
                } else null,
                dailySongs = daily,
                playlists = playlists,
                userPlaylists = userPlaylists,
            )
        }
    }

    fun updateSearchQuery(value: String) {
        _search.update { it.copy(query = value) }
    }

    fun submitSearch() {
        val query = _search.value.query.trim()
        if (query.isBlank()) return
        viewModelScope.launch {
            _search.update { it.copy(loading = true, submitted = true, error = null) }
            val base = container.baseUrl
            val cookie = container.cookie
            val result = coroutineScope {
                val songsDeferred = async {
                    runCatching { api.searchSongs(base, cookie, query, limit = 40) }
                }
                val playlistsDeferred = async {
                    runCatching { api.searchPlaylists(base, cookie, query, limit = 24) }
                }
                songsDeferred.await() to playlistsDeferred.await()
            }
            val (songsResult, playlistsResult) = result
            val songs = songsResult.getOrDefault(SearchResults()).songs
            val playlists = playlistsResult.getOrDefault(SearchResults()).playlists
            val firstError = listOf(songsResult, playlistsResult)
                .firstNotNullOfOrNull { it.exceptionOrNull() }
            _search.update {
                it.copy(
                    loading = false,
                    songs = songs,
                    playlists = playlists,
                    error = if (songs.isEmpty() && playlists.isEmpty() && firstError != null) {
                        "搜索失败：${humanError(firstError)}"
                    } else null,
                )
            }
        }
    }

    fun selectSearchTab(tab: SearchTab) {
        _search.update { it.copy(tab = tab) }
    }

    fun openPlaylist(id: Long, title: String) {
        _stack.value = _stack.value + Destination.Playlist(id, title)
        _playlist.value = PlaylistUiState(id = id, loading = true)
        viewModelScope.launch {
            runCatching { api.playlistDetail(container.baseUrl, container.cookie, id) }
                .onSuccess { detail ->
                    _playlist.value = PlaylistUiState(id = id, detail = detail)
                }
                .onFailure { error ->
                    _playlist.value = PlaylistUiState(
                        id = id,
                        error = "加载歌单失败：${humanError(error)}",
                    )
                }
        }
    }

    fun loadMorePlaylist() {
        val current = _playlist.value
        val detail = current.detail ?: return
        if (current.loadingMore || !detail.hasMore) return
        _playlist.value = current.copy(loadingMore = true)
        viewModelScope.launch {
            val next = runCatching {
                api.playlistTracks(detail.playlist.id, detail.songs.size, 50)
            }.getOrDefault(emptyList())
            val merged = (detail.songs + next).distinctBy { it.id }
            val hasMore = next.isNotEmpty() && merged.size < detail.total
            _playlist.value = _playlist.value.copy(
                loadingMore = false,
                detail = detail.copy(songs = merged, hasMore = hasMore),
            )
        }
    }

    fun openArtist(id: Long, title: String) {
        _stack.value = _stack.value + Destination.Artist(id, title)
        _artist.value = ArtistUiState(id = id, loading = true)
        viewModelScope.launch {
            runCatching { api.artistDetail(id) }
                .onSuccess { detail -> _artist.value = ArtistUiState(id = id, detail = detail) }
                .onFailure { error ->
                    _artist.value = ArtistUiState(id = id, error = "加载歌手失败：${humanError(error)}")
                }
        }
    }

    fun openArtistFromSong(refs: List<ArtistRef>) {
        if (refs.isEmpty()) return
        // 先最小化播放页，否则弹出的歌手页会被全屏播放页挡住
        _showPlayer.value = false
        when {
            refs.size == 1 -> openArtist(refs.first().id, refs.first().name)
            else -> _artistPicker.value = refs
        }
    }

    fun selectArtist(ref: ArtistRef) {
        _artistPicker.value = null
        openArtist(ref.id, ref.name)
    }

    fun dismissArtistPicker() {
        _artistPicker.value = null
    }

    fun navigate(destination: Destination) {
        _stack.value = when (destination) {
            is Destination.Playlist, is Destination.Artist -> _stack.value + destination
            else -> listOf(destination)
        }
    }

    fun back(): Boolean {
        if (_settingsOpen.value) {
            _settingsOpen.value = false
            return true
        }
        if (_showPlayer.value) {
            _showPlayer.value = false
            return true
        }
        if (_stack.value.size > 1) {
            _stack.value = _stack.value.dropLast(1)
            return true
        }
        return false
    }

    fun openPlayer() {
        player.refreshState()
        if (playerState.value.current != null) _showPlayer.value = true
    }

    fun closePlayer() {
        _showPlayer.value = false
    }

    fun openSettings() {
        _settingsOpen.value = true
        _cacheSizeBytes.value = container.mediaCache.cacheSizeBytes()
    }

    fun clearSongCache() {
        if (playerState.value.current != null) {
            _queueNotice.value = "播放中不能清理缓存，请先暂停并清空播放列表后再试"
            return
        }
        container.mediaCache.clear()
        _cacheSizeBytes.value = container.mediaCache.cacheSizeBytes()
    }

    fun setCacheLimitGb(gb: Int) {
        val safe = gb.coerceIn(1, 8)
        container.mediaCache.updateCacheLimit(safe * 1024L * 1024L * 1024L)
        _cacheSizeBytes.value = container.mediaCache.cacheSizeBytes()
        viewModelScope.launch { container.sessionStore.saveCacheLimitGb(safe) }
    }

    fun closeSettings() {
        _settingsOpen.value = false
    }

    fun playSong(song: Song, queue: List<Song> = listOf(song)) {
        val index = queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        if (queue.isEmpty()) return
        cancelQueueImport()
        player.play(queue, index)
    }

    fun playAll(songs: List<Song>) {
        if (songs.isEmpty()) return
        cancelQueueImport()
        player.play(songs, 0)
        _showPlayer.value = true
    }



    val prefetchCount: StateFlow<Int> = container.session
        .map { it.prefetchCount }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 2)

    val autoPlayOnLaunch: StateFlow<Boolean> = container.session
        .map { it.autoPlayOnLaunch }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val autoOpenPlayerOnLaunch: StateFlow<Boolean> = container.session
        .map { it.autoOpenPlayerOnLaunch }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val autoCheckUpdates: StateFlow<Boolean> = container.session
        .map { it.autoCheckUpdates }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    private val _updateInfo = MutableStateFlow<UpdateInfo?>(null)
    val updateInfo: StateFlow<UpdateInfo?> = _updateInfo.asStateFlow()
    private val _updateChecking = MutableStateFlow(false)
    val updateChecking: StateFlow<Boolean> = _updateChecking.asStateFlow()
    private val _updateMessage = MutableStateFlow("")
    val updateMessage: StateFlow<String> = _updateMessage.asStateFlow()

    val pulseGain: StateFlow<Float> = container.session
        .map { it.pulseGain }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 1f)

    val pulseDiffusion: StateFlow<Float> = container.session
        .map { it.pulseDiffusion }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 1f)

    val showTranslation: StateFlow<Boolean> = container.session
        .map { it.showTranslation }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val showTransliteration: StateFlow<Boolean> = container.session
        .map { it.showTransliteration }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val lyricAnchor: StateFlow<Float> = container.session
        .map { it.lyricAnchor }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0.18f)

    val lyricScale: StateFlow<Float> = container.session
        .map { it.lyricScale }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 1f)

    val lyricHighlightScale: StateFlow<Float> = container.session
        .map { it.lyricHighlightScale }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 1f)

    val lyricOffsetMs: StateFlow<Int> = container.session
        .map { it.lyricOffsetMs }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val immersiveDelaySeconds: StateFlow<Int> = container.session
        .map { it.immersiveDelaySeconds }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 5)

    fun setPrefetchCount(count: Int) = container.updatePrefetchCount(count)

    fun refreshCacheTaskProgress() = player.refreshCacheTaskProgress()

    fun setAutoPlayOnLaunch(enabled: Boolean) {
        viewModelScope.launch { container.sessionStore.saveAutoPlayOnLaunch(enabled) }
    }

    fun setAutoOpenPlayerOnLaunch(enabled: Boolean) {
        viewModelScope.launch { container.sessionStore.saveAutoOpenPlayerOnLaunch(enabled) }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch { container.sessionStore.saveAutoCheckUpdates(enabled) }
    }

    fun checkForUpdates(silent: Boolean = false) {
        if (_updateChecking.value) return
        viewModelScope.launch {
            _updateChecking.value = true
            if (!silent) _updateMessage.value = "正在检查更新…"
            runCatching { UpdateChecker.check(BuildConfig.VERSION_NAME) }
                .onSuccess { info ->
                    _updateInfo.value = info
                    _updateMessage.value = if (info != null) "发现新版本 v${info.version}" else "已是最新版本 v${BuildConfig.VERSION_NAME}"
                }
                .onFailure {
                    if (!silent) _updateMessage.value = "检查更新失败，请检查网络后重试"
                }
            _updateChecking.value = false
        }
    }

    fun dismissUpdate() {
        _updateInfo.value = null
    }

    fun setPulseGain(gain: Float) {
        viewModelScope.launch { container.sessionStore.savePulseGain(gain.coerceIn(0f, 2.5f)) }
    }

    fun setPulseDiffusion(diffusion: Float) {
        viewModelScope.launch { container.sessionStore.savePulseDiffusion(diffusion.coerceIn(0.4f, 2.0f)) }
    }

    fun setShowTranslation(show: Boolean) {
        viewModelScope.launch { container.sessionStore.saveShowTranslation(show) }
    }

    fun setShowTransliteration(show: Boolean) {
        viewModelScope.launch { container.sessionStore.saveShowTransliteration(show) }
    }

    fun setLyricAnchor(anchor: Float) {
        viewModelScope.launch { container.sessionStore.saveLyricAnchor(anchor) }
    }

    fun setLyricScale(scale: Float) {
        viewModelScope.launch { container.sessionStore.saveLyricScale(scale) }
    }

    fun setLyricHighlightScale(scale: Float) {
        viewModelScope.launch { container.sessionStore.saveLyricHighlightScale(scale) }
    }

    fun setLyricOffsetMs(offsetMs: Int) {
        viewModelScope.launch { container.sessionStore.saveLyricOffset(offsetMs.coerceIn(-5000, 5000)) }
    }

    fun setImmersiveDelaySeconds(seconds: Int) {
        viewModelScope.launch { container.sessionStore.saveImmersiveDelay(seconds.coerceIn(0, 30)) }
    }

    fun setQuality(level: String) {
        container.updateQuality(level)
        _quality.value = level
        player.reloadCurrentForQuality()
    }

    fun setShuffle(enabled: Boolean) = player.setShuffle(enabled)

    fun setRepeatMode(mode: Int) = player.setRepeatMode(mode)

    fun togglePlay() {
        player.toggle()
    }

    fun seekTo(positionMs: Long) = player.seekTo(positionMs)

    fun next() {
        if (_queueImport.value.active) {
            _queueNotice.value = "播放列表还没有统计完 (｡•́︿•̀｡) 稍微等一会叭"
            return
        }
        player.next()
    }

    fun previous() {
        if (_queueImport.value.active) {
            _queueNotice.value = "播放列表还没有统计完 (｡•́︿•̀｡) 稍微等一会叭"
            return
        }
        player.previous()
    }

    fun dismissPlayerError() = player.clearError()

    fun toggleLike(songId: Long) {
        val uid = _auth.value.profile?.userId ?: return
        val wasLiked = songId in _likedIds.value
        val target = !wasLiked
        _likedIds.value = if (target) _likedIds.value + songId else _likedIds.value - songId
        viewModelScope.launch {
            runCatching { api.setSongLike(songId, uid, target) }
                .onFailure {
                    _likedIds.value = if (wasLiked) _likedIds.value + songId else _likedIds.value - songId
                }
        }
    }

    fun loadLikedSongs() {
        val uid = _auth.value.profile?.userId ?: return
        viewModelScope.launch {
            val ids = runCatching { api.likedSongIds(uid) }.getOrDefault(emptySet())
            if (ids.isNotEmpty()) _likedIds.value = ids
        }
    }

    fun addToQueue(song: Song) = player.addToQueue(song)

    fun removeFromQueue(songId: Long) = player.removeFromQueue(songId)

    fun pinQueueToTop(songId: Long) = player.pinToTop(songId)

    fun playQueueIndex(index: Int) = player.playQueueIndex(index)

    fun clearQueue() {
        cancelQueueImport()
        player.finishQueuePreparation()
        player.stop()
        viewModelScope.launch { container.sessionStore.clearLastPlayback() }
    }

    fun consumeQueueNotice() {
        _queueNotice.value = null
    }

    private fun cancelQueueImport() {
        playlistPlayJob?.cancel()
        playlistPlayJob = null
        _queueImport.value = QueueImportState()
        player.finishQueuePreparation()
    }

    fun playPlaylist(playlistId: Long, selected: Song?, shuffle: Boolean) {
        val detail = _playlist.value.detail?.takeIf { it.playlist.id == playlistId } ?: return
        val loaded = detail.songs
        if (loaded.isEmpty()) return
        val first: Song = selected
            ?: (if (shuffle) loaded.randomOrNull() else loaded.firstOrNull())
            ?: return
        playlistPlayJob?.cancel()
        _queueImport.value = QueueImportState(active = true, loaded = 1, total = detail.total)
        player.setShuffle(shuffle)
        player.beginQueuePreparation()
        player.play(listOf(first), 0, autoPlay = true)
        playlistPlayJob = viewModelScope.launch {
            val all = mutableListOf<Song>()
            var offset = 0
            while (all.size < detail.total) {
                val page = runCatching { api.playlistTracks(playlistId, offset, 50) }
                    .getOrDefault(emptyList())
                if (page.isEmpty()) break
                all += page
                offset += page.size
                _queueImport.value = QueueImportState(
                    active = true,
                    loaded = all.size.coerceAtMost(detail.total),
                    total = detail.total,
                )
            }
            if (all.isNotEmpty()) {
                player.appendToQueue(all.filter { it.id != first.id })
            }
            player.finishQueuePreparation()
            _queueImport.value = QueueImportState(
                active = false,
                loaded = all.size.coerceAtMost(detail.total),
                total = detail.total,
            )
        }
    }

    fun loadMoreComments() {
        if (_commentsLoading.value || !_commentsHasMore.value) return
        val songId = commentSongId
        if (songId <= 0) return
        _commentsLoading.value = true
        commentJob = viewModelScope.launch {
            runCatching {
                api.comments(container.baseUrl, container.cookie, songId, 50, _comments.value.size)
            }.onSuccess { page ->
                _comments.value = _comments.value + page.comments
                _commentsTotal.value = page.total
                _commentsHasMore.value = page.hasMore
            }.also { _commentsLoading.value = false }
        }
    }

    /**
     * 网易云客户端会把播放记录通过 clientlog eapi 上报：
     * 开始播放发 startplay，实际听满阈值后发 play（听歌排行/时长）。
     * 这里不阻塞 UI，也不影响离线播放；失败时下一次歌曲继续尝试。
     */
    private fun observePlaybackHistory() {
        viewModelScope.launch {
            player.state.collect { state ->
                val song = state.current
                val position = state.positionMs.coerceAtLeast(0L)
                if (song == null) {
                    finalizeScrobble()
                    resetScrobble()
                    return@collect
                }
                if (song.id != scrobbleSongId) {
                    finalizeScrobble()
                    resetScrobble()
                    scrobbleSongId = song.id
                    scrobbleThresholdMs = minOf(
                        30_000L,
                        (song.durationMs / 2L).coerceAtLeast(15_000L),
                    )
                }
                val delta = position - scrobbleLastPositionMs
                if (state.isPlaying && delta in 1L..2_000L) {
                    scrobbleListenedMs += delta
                }
                scrobbleLastPositionMs = position
                if (state.isPlaying && !scrobbleStarted &&
                    container.session.value.cookie.isNotBlank()
                ) {
                    scrobbleStarted = true
                    val id = scrobbleSongId
                    val source = scrobbleSourceId
                    launch { runCatching { api.scrobbleStart(id, source) } }
                }
                if (scrobbleStarted && !scrobbleReported &&
                    scrobbleListenedMs >= scrobbleThresholdMs
                ) {
                    scrobbleReported = true
                    val id = scrobbleSongId
                    val source = scrobbleSourceId
                    val listened = scrobbleListenedMs
                    launch { runCatching { api.scrobblePlay(id, source, listened) } }
                }
            }
        }
    }

    private fun finalizeScrobble() {
        if (!scrobbleStarted || scrobbleReported || scrobbleSongId <= 0L) return
        if (scrobbleListenedMs < scrobbleThresholdMs) return
        scrobbleReported = true
        val id = scrobbleSongId
        val source = scrobbleSourceId
        val listened = scrobbleListenedMs
        viewModelScope.launch { runCatching { api.scrobblePlay(id, source, listened) } }
    }

    private fun resetScrobble() {
        scrobbleSongId = 0L
        scrobbleSourceId = 0L
        scrobbleStarted = false
        scrobbleReported = false
        scrobbleListenedMs = 0L
        scrobbleLastPositionMs = 0L
    }

    private fun observeCurrentSong() {
        viewModelScope.launch {
            player.state
                .map { it.current?.id }
                .distinctUntilChanged()
                .collectLatest { songId ->
                    if (songId == null) {
                        _lyrics.value = emptyList()
                        _comments.value = emptyList()
                        _commentsTotal.value = 0
                        _commentsHasMore.value = false
                        commentSongId = 0L
                        return@collectLatest
                    }
                    commentSongId = songId
                    _comments.value = emptyList()
                    _commentsTotal.value = 0
                    _commentsHasMore.value = false
                    commentJob?.cancel()
                    commentJob = launch {
                        _commentsLoading.value = true
                        runCatching {
                            api.comments(container.baseUrl, container.cookie, songId, 50, 0)
                        }.onSuccess { page ->
                            _comments.value = page.comments
                            _commentsTotal.value = page.total
                            _commentsHasMore.value = page.hasMore
                        }
                        _commentsLoading.value = false
                    }
                    val cached = lyricCache[songId]
                        ?: container.offlineAssets.readLyrics(songId)
                    if (cached != null) {
                        lyricCache[songId] = cached
                        _lyrics.value = cached
                    } else {
                        _lyrics.value = emptyList()
                        val lyrics = runCatching {
                            api.lyric(container.baseUrl, container.cookie, songId)
                        }.getOrDefault(emptyList())
                        lyricCache[songId] = lyrics
                        if (lyrics.isNotEmpty()) container.offlineAssets.writeLyrics(songId, lyrics)
                        _lyrics.value = lyrics
                    }
                }
        }
    }

    private fun humanError(error: Throwable): String {
        val message = generateSequence(error as Throwable) { it.cause }
            .mapNotNull { it.message }
            .firstOrNull { it.isNotBlank() && it != "Source error" }
        return message ?: error::class.simpleName ?: "未知错误"
    }
}
