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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cloudisle.music.PlaylistUiState
import com.cloudisle.music.data.ArtistRef
import com.cloudisle.music.data.Song
import com.cloudisle.music.ui.components.CoverImage
import com.cloudisle.music.ui.components.ErrorState
import com.cloudisle.music.ui.components.SectionHeader
import com.cloudisle.music.ui.components.SongRow
import com.cloudisle.music.ui.theme.Ink
import com.cloudisle.music.ui.theme.Mint
import com.cloudisle.music.ui.theme.Mist
import com.cloudisle.music.ui.theme.Sky
import com.cloudisle.music.ui.theme.Snow

@Composable
fun PlaylistScreen(
    state: PlaylistUiState,
    currentSongId: Long?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onArtistClick: (List<ArtistRef>) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onLoadMore: () -> Unit,
) {
    when {
        state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Sky)
        }

        state.error != null -> ErrorState(state.error, onBack)

        state.detail != null -> {
            val detail = state.detail
            val songs = detail.songs
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val compact = maxWidth < 700.dp
            val listState = rememberLazyListState()
            LaunchedEffect(listState, songs.size, detail.hasMore) {
                if (!detail.hasMore) return@LaunchedEffect
                snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
                    .collect { last ->
                        if (last >= songs.size) onLoadMore()
                    }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = if (compact) 16.dp else 28.dp,
                    vertical = if (compact) 16.dp else 24.dp,
                ),
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.045f))
                                .border(1.dp, Color.White.copy(alpha = 0.07f), CircleShape)
                                .clickable(onClick = onBack),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowBack,
                                contentDescription = "返回",
                                tint = Snow,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "歌单",
                            style = MaterialTheme.typography.labelMedium,
                            color = Mist,
                        )
                    }
                }

                item {
                    if (compact) {
                        Column {
                            CoverImage(
                                url = detail.playlist.coverUrl,
                                modifier = Modifier.size(150.dp),
                                corner = 24.dp,
                                contentDescription = detail.playlist.name,
                            )
                            Spacer(Modifier.height(16.dp))
                            PlaylistMeta(
                                detail = detail,
                                songs = songs,
                                compact = true,
                                onPlayAll = onPlayAll,
                                onShuffleAll = onShuffleAll,
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CoverImage(
                                url = detail.playlist.coverUrl,
                                modifier = Modifier.size(210.dp),
                                corner = 26.dp,
                                contentDescription = detail.playlist.name,
                            )
                            Spacer(Modifier.width(26.dp))
                            PlaylistMeta(
                                detail = detail,
                                songs = songs,
                                compact = false,
                                onPlayAll = onPlayAll,
                                onShuffleAll = onShuffleAll,
                            )
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(28.dp))
                    SectionHeader(
                        title = "歌曲列表",
                        subtitle = "${songs.size} / ${detail.total} 首",
                    )
                    Spacer(Modifier.height(8.dp))
                }

                itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                    SongRow(
                        song = song,
                        index = index,
                        isPlaying = currentSongId == song.id && isPlaying,
                        onClick = { onPlaySong(song) },
                        onArtistClick = onArtistClick,
                        onAddToQueue = { onAddToQueue(song) },
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (state.loadingMore) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Sky,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("正在加载更多…", color = Mist, style = MaterialTheme.typography.bodySmall)
                        } else if (detail.hasMore) {
                            Text(
                                text = "上滑加载更多 · ${songs.size}/${detail.total} 首",
                                color = Mist,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        } else {
                            Text(
                                text = "已加载全部 ${detail.total} 首",
                                color = Mist,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
            }
        }
    }
}

@Composable
private fun PlaylistMeta(
    detail: com.cloudisle.music.data.PlaylistDetail,
    songs: List<Song>,
    compact: Boolean,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("PLAYLIST", style = MaterialTheme.typography.labelSmall, color = Mint)
        Spacer(Modifier.height(7.dp))
        Text(
            text = detail.playlist.name,
            style = if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displayMedium,
            color = Snow,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(7.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.Headphones,
                contentDescription = null,
                tint = Mist,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "${detail.playlist.creator.ifBlank { "网易云用户" }} · ${detail.total} 首 · ${detail.playlist.playCountLabel} 次播放",
                style = MaterialTheme.typography.bodySmall,
                color = Mist,
            )
        }
        if (detail.playlist.description.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = detail.playlist.description,
                style = MaterialTheme.typography.bodySmall,
                color = Mist.copy(alpha = 0.8f),
                maxLines = if (compact) 3 else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Sky)
                    .clickable(enabled = songs.isNotEmpty(), onClick = onPlayAll)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Ink, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text("播放全部", style = MaterialTheme.typography.labelLarge, color = Ink, fontWeight = FontWeight.Bold)
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.055f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                    .clickable(enabled = songs.isNotEmpty(), onClick = onShuffleAll)
                    .padding(horizontal = 15.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Snow, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("随机播放", style = MaterialTheme.typography.labelMedium, color = Snow)
            }
        }
    }
}
