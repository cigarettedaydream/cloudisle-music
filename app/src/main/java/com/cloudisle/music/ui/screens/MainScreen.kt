package com.cloudisle.music.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cloudisle.music.AppViewModel
import com.cloudisle.music.Destination
import com.cloudisle.music.ArtistUiState
import com.cloudisle.music.SearchTab
import com.cloudisle.music.data.ArtistRef
import com.cloudisle.music.data.PlaybackQualityInfo
import com.cloudisle.music.data.Quality
import com.cloudisle.music.ui.components.CoverImage
import com.cloudisle.music.ui.components.QualityPill
import com.cloudisle.music.ui.theme.Ink
import com.cloudisle.music.ui.theme.InkSoft
import com.cloudisle.music.ui.theme.Line
import com.cloudisle.music.ui.theme.Mint
import com.cloudisle.music.ui.theme.Mist
import com.cloudisle.music.ui.theme.Sky
import com.cloudisle.music.ui.theme.Snow
import com.cloudisle.music.ui.theme.Surface1

@Composable
fun MainScreen(vm: AppViewModel) {
    val auth by vm.auth.collectAsStateWithLifecycle()
    val destination by vm.destination.collectAsStateWithLifecycle()
    val home by vm.home.collectAsStateWithLifecycle()
    val search by vm.search.collectAsStateWithLifecycle()
    val playlist by vm.playlist.collectAsStateWithLifecycle()
    val artist by vm.artist.collectAsStateWithLifecycle()
    val artistPicker by vm.artistPicker.collectAsStateWithLifecycle()
    val playerState by vm.playerState.collectAsStateWithLifecycle()
    val queue by vm.queue.collectAsStateWithLifecycle()
    val queueImport by vm.queueImport.collectAsStateWithLifecycle()
    val autoPlayOnLaunch by vm.autoPlayOnLaunch.collectAsStateWithLifecycle()
    val autoOpenPlayerOnLaunch by vm.autoOpenPlayerOnLaunch.collectAsStateWithLifecycle()
    val autoCheckUpdates by vm.autoCheckUpdates.collectAsStateWithLifecycle()
    val updateStatus by vm.updateMessage.collectAsStateWithLifecycle()
    val updateChecking by vm.updateChecking.collectAsStateWithLifecycle()
    val pulseGain by vm.pulseGain.collectAsStateWithLifecycle()
    val pulseDiffusion by vm.pulseDiffusion.collectAsStateWithLifecycle()
    val cacheSizeBytes by vm.cacheSizeBytes.collectAsStateWithLifecycle()
    val cacheTasks by vm.cacheTasks.collectAsStateWithLifecycle()
    val cacheLimitGb by vm.cacheLimitGb.collectAsStateWithLifecycle()
    val actualQuality by vm.actualQuality.collectAsStateWithLifecycle()
    val quality by vm.quality.collectAsStateWithLifecycle()
    val lyrics by vm.lyrics.collectAsStateWithLifecycle()
    val comments by vm.comments.collectAsStateWithLifecycle()
    val commentsTotal by vm.commentsTotal.collectAsStateWithLifecycle()
    val commentsLoading by vm.commentsLoading.collectAsStateWithLifecycle()
    val commentsHasMore by vm.commentsHasMore.collectAsStateWithLifecycle()
    val likedIds by vm.likedIds.collectAsStateWithLifecycle()
    val prefetchCount by vm.prefetchCount.collectAsStateWithLifecycle()
    val showTranslation by vm.showTranslation.collectAsStateWithLifecycle()
    val showTransliteration by vm.showTransliteration.collectAsStateWithLifecycle()
    val lyricAnchor by vm.lyricAnchor.collectAsStateWithLifecycle()
    val lyricScale by vm.lyricScale.collectAsStateWithLifecycle()
    val lyricHighlightScale by vm.lyricHighlightScale.collectAsStateWithLifecycle()
    val lyricOffsetMs by vm.lyricOffsetMs.collectAsStateWithLifecycle()
    val immersiveDelaySeconds by vm.immersiveDelaySeconds.collectAsStateWithLifecycle()
    val currentQualityInfo = actualQuality?.takeIf { it.songId == playerState.current?.id }
    val showPlayer by vm.showPlayer.collectAsStateWithLifecycle()
    val settingsOpen by vm.settingsOpen.collectAsStateWithLifecycle()

    var qualitySheetOpen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    BackHandler(enabled = !settingsOpen && !qualitySheetOpen) {
        if (!vm.back()) (context as? Activity)?.finish()
    }

    LaunchedEffect(playerState.error) {
        val error = playerState.error ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(error)
        vm.dismissPlayerError()
    }

    val queueNotice by vm.queueNotice.collectAsStateWithLifecycle()
    LaunchedEffect(queueNotice) {
        val notice = queueNotice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(notice)
        vm.consumeQueueNotice()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        val compact = maxWidth < 600.dp
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                SideRail(
                    destination = destination,
                    profileName = auth.profile?.nickname,
                    avatarUrl = auth.profile?.avatarUrl,
                    onNavigate = vm::navigate,
                    onSettings = vm::openSettings,
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    DestinationContent(
                        modifier = Modifier.weight(1f),
                        vm = vm,
                        destination = destination,
                        home = home,
                        search = search,
                        playlist = playlist,
                        artist = artist,
                        currentSongId = playerState.current?.id,
                        isPlaying = playerState.isPlaying,
                        profile = auth.profile,
                        quality = quality,
                    )
                    if (playerState.current != null) {
                        MiniPlayer(
                            state = playerState,
                            quality = quality,
                            actualQuality = currentQualityInfo,
                            compact = compact,
                            onExpand = {
                                if (!playerState.isPlaying) vm.togglePlay()
                                vm.openPlayer()
                            },
                            onToggle = vm::togglePlay,
                            onSeek = vm::seekTo,
                            onNext = vm::next,
                            onPrevious = vm::previous,
                            onQualityClick = { qualitySheetOpen = true },
                        )
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                DestinationContent(
                    modifier = Modifier.weight(1f),
                    vm = vm,
                    destination = destination,
                    home = home,
                    search = search,
                    playlist = playlist,
                    artist = artist,
                    currentSongId = playerState.current?.id,
                    isPlaying = playerState.isPlaying,
                    profile = auth.profile,
                    quality = quality,
                )
                if (playerState.current != null) {
                    MiniPlayer(
                        state = playerState,
                        quality = quality,
                        actualQuality = currentQualityInfo,
                        compact = compact,
                        onExpand = {
                            if (!playerState.isPlaying) vm.togglePlay()
                            vm.openPlayer()
                        },
                        onToggle = vm::togglePlay,
                        onSeek = vm::seekTo,
                        onNext = vm::next,
                        onPrevious = vm::previous,
                        onQualityClick = { qualitySheetOpen = true },
                    )
                }
                BottomNav(
                    destination = destination,
                    onNavigate = vm::navigate,
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (wide) 92.dp else 132.dp),
        )

        AnimatedVisibility(
            visible = showPlayer,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            NowPlayingScreen(
                state = playerState,
                lyrics = lyrics,
                comments = comments,
                commentsTotal = commentsTotal,
                commentsLoading = commentsLoading,
                commentsHasMore = commentsHasMore,
                quality = quality,
                actualQuality = currentQualityInfo,
                isLiked = playerState.current?.id?.let { it in likedIds } == true,
                showTranslation = showTranslation,
                showTransliteration = showTransliteration,
                lyricAnchor = lyricAnchor,
                lyricScale = lyricScale,
                lyricHighlightScale = lyricHighlightScale,
                lyricOffsetMs = lyricOffsetMs,
                immersiveDelaySeconds = immersiveDelaySeconds,
                pulseGain = pulseGain,
                pulseDiffusion = pulseDiffusion,
                onPulseGainChange = vm::setPulseGain,
                onPulseDiffusionChange = vm::setPulseDiffusion,
                onToggleTranslation = { vm.setShowTranslation(!showTranslation) },
                onToggleTransliteration = { vm.setShowTransliteration(!showTransliteration) },
                onLyricAnchorChange = vm::setLyricAnchor,
                onLyricScaleChange = vm::setLyricScale,
                onLyricHighlightScaleChange = vm::setLyricHighlightScale,
                onLyricOffsetChange = vm::setLyricOffsetMs,
                onImmersiveDelayChange = vm::setImmersiveDelaySeconds,
                onToggleLike = {
                    playerState.current?.id?.let(vm::toggleLike)
                },
                onClose = vm::closePlayer,
                onToggle = vm::togglePlay,
                onNext = vm::next,
                onPrevious = vm::previous,
                onSeek = vm::seekTo,
                onSetShuffle = vm::setShuffle,
                onSetRepeatMode = vm::setRepeatMode,
                onQualityClick = { qualitySheetOpen = true },
                onLoadMoreComments = vm::loadMoreComments,
                onArtistClick = vm::openArtistFromSong,
                queue = queue,
                queueImport = queueImport,
                onClearQueue = vm::clearQueue,
                onRemoveFromQueue = vm::removeFromQueue,
                onPinQueueToTop = vm::pinQueueToTop,
                onPlayQueueIndex = vm::playQueueIndex,
            )
        }
    }

    if (qualitySheetOpen) {
        QualitySheet(
            quality = quality,
            actualQuality = currentQualityInfo,
            onSelect = { level ->
                vm.setQuality(level)
                qualitySheetOpen = false
            },
            onDismiss = { qualitySheetOpen = false },
        )
    }

    artistPicker?.let { refs ->
        AlertDialog(
            onDismissRequest = vm::dismissArtistPicker,
            containerColor = com.cloudisle.music.ui.theme.Surface2,
            title = { Text("选择歌手", color = com.cloudisle.music.ui.theme.Snow) },
            text = {
                Column {
                    refs.forEach { ref ->
                        Text(
                            text = ref.name,
                            color = com.cloudisle.music.ui.theme.Sky,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { vm.selectArtist(ref) }
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = vm::dismissArtistPicker) { Text("取消") }
            },
        )
    }

    if (settingsOpen) {
        SettingsSheet(
            quality = quality,
            prefetchCount = prefetchCount,
            autoPlayOnLaunch = autoPlayOnLaunch,
            autoOpenPlayerOnLaunch = autoOpenPlayerOnLaunch,
            autoCheckUpdates = autoCheckUpdates,
            updateStatus = updateStatus,
            updateChecking = updateChecking,
            cacheSizeBytes = cacheSizeBytes,
            cacheLimitGb = cacheLimitGb,
            cacheTasks = cacheTasks,
            onRefreshCacheTasks = vm::refreshCacheTaskProgress,
            profileName = auth.profile?.nickname ?: "云屿用户",
            onQualityClick = {
                vm.closeSettings()
                qualitySheetOpen = true
            },
            onPrefetchCountChange = vm::setPrefetchCount,
            onAutoPlayOnLaunchChange = vm::setAutoPlayOnLaunch,
            onAutoOpenPlayerOnLaunchChange = vm::setAutoOpenPlayerOnLaunch,
            onAutoCheckUpdatesChange = vm::setAutoCheckUpdates,
            onCheckUpdate = { vm.checkForUpdates() },
            onClearCache = vm::clearSongCache,
            onCacheLimitChange = vm::setCacheLimitGb,
            onLogout = {
                vm.closeSettings()
                vm.logout()
            },
            onDismiss = vm::closeSettings,
        )
    }
}

@Composable
private fun DestinationContent(
    modifier: Modifier,
    vm: AppViewModel,
    destination: Destination,
    home: com.cloudisle.music.HomeUiState,
    search: com.cloudisle.music.SearchUiState,
    playlist: com.cloudisle.music.PlaylistUiState,
    artist: ArtistUiState,
    currentSongId: Long?,
    isPlaying: Boolean,
    profile: com.cloudisle.music.data.Profile?,
    quality: String,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        when (destination) {
            is Destination.Home -> HomeScreen(
                home = home,
                profile = profile,
                currentSongId = currentSongId,
                isPlaying = isPlaying,
                onPlayAll = vm::playAll,
                onPlaySong = { song, queue -> vm.playSong(song, queue) },
                onOpenPlaylist = vm::openPlaylist,
                onArtistClick = vm::openArtistFromSong,
                onAddToQueue = vm::addToQueue,
                onRetry = vm::loadHome,
                onOpenSettings = vm::openSettings,
            )

            is Destination.Search -> SearchScreen(
                state = search,
                currentSongId = currentSongId,
                isPlaying = isPlaying,
                onQueryChange = vm::updateSearchQuery,
                onSubmit = vm::submitSearch,
                onQuickSearch = {
                    vm.updateSearchQuery(it)
                    vm.submitSearch()
                },
                onTab = { tab: SearchTab -> vm.selectSearchTab(tab) },
                onPlaySong = { song, queue -> vm.playSong(song, queue) },
                onOpenPlaylist = vm::openPlaylist,
                onArtistClick = vm::openArtistFromSong,
                onAddToQueue = vm::addToQueue,
            )

            is Destination.Library -> LibraryScreen(
                profile = profile,
                playlists = home.userPlaylists,
                onOpenPlaylist = vm::openPlaylist,
                onOpenSettings = vm::openSettings,
                onLogout = vm::logout,
            )

            is Destination.Playlist -> PlaylistScreen(
                state = playlist,
                currentSongId = currentSongId,
                isPlaying = isPlaying,
                onBack = { vm.back() },
                onPlayAll = {
                    playlist.detail?.let { vm.playPlaylist(it.playlist.id, null, false) }
                },
                onShuffleAll = {
                    playlist.detail?.let { vm.playPlaylist(it.playlist.id, null, true) }
                },
                onPlaySong = { song ->
                    playlist.detail?.let { vm.playPlaylist(it.playlist.id, song, false) }
                },
                onArtistClick = vm::openArtistFromSong,
                onLoadMore = vm::loadMorePlaylist,
                onAddToQueue = vm::addToQueue,
            )

            is Destination.Artist -> ArtistScreen(
                state = artist,
                currentSongId = currentSongId,
                isPlaying = isPlaying,
                onBack = { vm.back() },
                onPlayAll = vm::playAll,
                onPlaySong = { song, queue -> vm.playSong(song, queue) },
                onArtistClick = vm::openArtistFromSong,
                onAddToQueue = vm::addToQueue,
            )
        }
    }
}

@Composable
private fun SideRail(
    destination: Destination,
    profileName: String?,
    avatarUrl: String?,
    onNavigate: (Destination) -> Unit,
    onSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(104.dp)
            .fillMaxHeight()
            .background(InkSoft)
            .padding(horizontal = 9.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(6.dp))
        RailItem(
            icon = Icons.Rounded.Home,
            label = "首页",
            selected = destination is Destination.Home || destination is Destination.Playlist || destination is Destination.Artist,
            onClick = { onNavigate(Destination.Home) },
        )
        Spacer(Modifier.height(6.dp))
        RailItem(
            icon = Icons.Rounded.Search,
            label = "搜索",
            selected = destination is Destination.Search,
            onClick = { onNavigate(Destination.Search) },
        )
        Spacer(Modifier.height(6.dp))
        RailItem(
            icon = Icons.Rounded.LibraryMusic,
            label = "我的",
            selected = destination is Destination.Library,
            onClick = { onNavigate(Destination.Library) },
        )
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onSettings),
            contentAlignment = Alignment.Center,
        ) {
            if (!avatarUrl.isNullOrBlank()) {
                CoverImage(
                    url = avatarUrl,
                    modifier = Modifier.fillMaxSize(),
                    corner = 20.dp,
                    contentDescription = profileName,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "设置",
                    tint = Mist,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun RailItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Sky.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) Sky else Mist,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Sky else Mist,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun BottomNav(
    destination: Destination,
    onNavigate: (Destination) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .background(InkSoft),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BottomNavItem(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.Home,
            label = "首页",
            selected = destination is Destination.Home || destination is Destination.Playlist || destination is Destination.Artist,
            onClick = { onNavigate(Destination.Home) },
        )
        BottomNavItem(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.Search,
            label = "搜索",
            selected = destination is Destination.Search,
            onClick = { onNavigate(Destination.Search) },
        )
        BottomNavItem(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.LibraryMusic,
            label = "我的",
            selected = destination is Destination.Library,
            onClick = { onNavigate(Destination.Library) },
        )
    }
}

@Composable
private fun BottomNavItem(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) Sky else Mist,
            modifier = Modifier.size(21.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Sky else Mist,
        )
    }
}
