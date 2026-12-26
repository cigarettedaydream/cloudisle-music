package com.cloudisle.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudisle.music.HomeUiState
import com.cloudisle.music.data.ArtistRef
import com.cloudisle.music.data.Profile
import com.cloudisle.music.data.Song
import com.cloudisle.music.ui.components.CoverImage
import com.cloudisle.music.ui.components.ErrorState
import com.cloudisle.music.ui.components.PageHeader
import com.cloudisle.music.ui.components.PlaylistCard
import com.cloudisle.music.ui.components.SectionHeader
import com.cloudisle.music.ui.components.SongRow
import com.cloudisle.music.ui.theme.Amber
import com.cloudisle.music.ui.theme.Ink
import com.cloudisle.music.ui.theme.Mint
import com.cloudisle.music.ui.theme.Mist
import com.cloudisle.music.ui.theme.Peach
import com.cloudisle.music.ui.theme.Sky
import com.cloudisle.music.ui.theme.Snow
import com.cloudisle.music.ui.theme.Surface2
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    home: HomeUiState,
    profile: Profile?,
    currentSongId: Long?,
    isPlaying: Boolean,
    onPlayAll: (List<Song>) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onOpenPlaylist: (Long, String) -> Unit,
    onArtistClick: (List<ArtistRef>) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    if (home.loading && home.dailySongs.isEmpty() && home.playlists.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Sky)
        }
        return
    }
    if (home.error != null && home.dailySongs.isEmpty() && home.playlists.isEmpty()) {
        ErrorState(home.error, onRetry)
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val compact = maxWidth < 600.dp
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = if (compact) 16.dp else 28.dp,
            vertical = if (compact) 16.dp else 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(if (compact) 18.dp else 26.dp),
    ) {
        item {
            val hour = LocalTime.now().hour
            val greeting = when {
                hour < 6 -> "夜深了"
                hour < 12 -> "早上好"
                hour < 18 -> "下午好"
                else -> "晚上好"
            }
            val date = LocalDate.now().format(
                DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA)
            )
            PageHeader(
                title = "$greeting，${profile?.nickname ?: "听歌的人"}",
                subtitle = "$date · 今天想听点什么？",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (profile?.isVip == true) {
                            Text(
                                text = "SVIP",
                                style = MaterialTheme.typography.labelSmall,
                                color = Ink,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Amber)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        ProfileAvatar(profile, onOpenSettings)
                    }
                },
            )
        }

        item {
            DailyHero(
                songs = home.dailySongs,
                compact = compact,
                onPlayAll = { onPlayAll(home.dailySongs) },
            )
        }

        if (home.playlists.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "为你推荐",
                    subtitle = "根据最近的收听口味生成",
                    actionLabel = "刷新",
                    onAction = onRetry,
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(horizontal = 1.dp),
                ) {
                    items(home.playlists, key = { it.id }) { playlist ->
                        PlaylistCard(
                            playlist = playlist,
                            onClick = { onOpenPlaylist(playlist.id, playlist.name) },
                            width = if (compact) 136.dp else 168.dp,
                        )
                    }
                }
            }
        }

        if (home.dailySongs.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "今日歌曲",
                    subtitle = "每天 6 点更新 · 共 ${home.dailySongs.size} 首",
                    actionLabel = "播放全部",
                    onAction = { onPlayAll(home.dailySongs) },
                )
            }
            items(home.dailySongs.take(10), key = { "daily-${it.id}" }) { song ->
                SongRow(
                    song = song,
                    index = home.dailySongs.indexOf(song),
                    isPlaying = currentSongId == song.id && isPlaying,
                    onClick = { onPlaySong(song, home.dailySongs) },
                    onArtistClick = onArtistClick,
                    onAddToQueue = { onAddToQueue(song) },
                )
            }
            if (home.dailySongs.size > 10) {
                item {
                    SeeAllRow("播放今日全部 ${home.dailySongs.size} 首") {
                        onPlayAll(home.dailySongs)
                    }
                }
            }
        }

        if (home.userPlaylists.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "我的歌单",
                    subtitle = "登录账号同步的歌单",
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(horizontal = 1.dp),
                ) {
                    items(home.userPlaylists, key = { "mine-${it.id}" }) { playlist ->
                        PlaylistCard(
                            playlist = playlist,
                            onClick = { onOpenPlaylist(playlist.id, playlist.name) },
                            width = if (compact) 136.dp else 168.dp,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(18.dp)) }
    }
    }
}

@Composable
private fun DailyHero(
    songs: List<Song>,
    compact: Boolean,
    onPlayAll: () -> Unit,
) {
    val first = songs.firstOrNull()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF10222E),
                        Color(0xFF13212B),
                        Color(0xFF1A1A2A),
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(30.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 20.dp else 28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Mint)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "DAILY MIX",
                        style = MaterialTheme.typography.labelSmall,
                        color = Mint,
                        letterSpacing = 2.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "每日推荐",
                    style = if (compact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium,
                    color = Snow,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (songs.isEmpty()) {
                        "正在根据你的口味准备今天的歌单"
                    } else {
                        "为你准备了 ${songs.size} 首歌，从 ${first?.artists ?: "熟悉的声音"} 开始"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Mist,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Sky)
                        .clickable(enabled = songs.isNotEmpty(), onClick = onPlayAll)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Ink,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "播放全部",
                        style = MaterialTheme.typography.labelLarge,
                        color = Ink,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (!compact && first != null) {
                Box(
                    modifier = Modifier
                        .size(170.dp)
                        .offset(x = 6.dp),
                ) {
                    CoverImage(
                        url = songs.getOrNull(2)?.coverUrl.orEmpty(),
                        modifier = Modifier
                            .size(112.dp)
                            .align(Alignment.TopEnd)
                            .offset(x = 18.dp, y = (-6).dp),
                        corner = 22.dp,
                    )
                    CoverImage(
                        url = songs.getOrNull(1)?.coverUrl.orEmpty(),
                        modifier = Modifier
                            .size(120.dp)
                            .align(Alignment.BottomStart)
                            .offset(x = (-10).dp, y = 6.dp),
                        corner = 24.dp,
                    )
                    CoverImage(
                        url = first.coverUrl,
                        modifier = Modifier
                            .size(132.dp)
                            .align(Alignment.Center),
                        corner = 26.dp,
                        contentDescription = first.name,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileAvatar(profile: Profile?, onClick: () -> Unit) {
    if (profile == null || profile.avatarUrl.isBlank()) {
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Surface2)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Headphones,
                contentDescription = null,
                tint = Sky,
                modifier = Modifier.size(20.dp),
            )
        }
    } else {
        CoverImage(
            url = profile.avatarUrl,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick),
            corner = 21.dp,
            contentDescription = profile.nickname,
        )
    }
}

@Composable
private fun SeeAllRow(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = Sky)
        Spacer(Modifier.width(5.dp))
        Icon(
            imageVector = Icons.Rounded.ArrowForward,
            contentDescription = null,
            tint = Sky,
            modifier = Modifier.size(14.dp),
        )
    }
}
