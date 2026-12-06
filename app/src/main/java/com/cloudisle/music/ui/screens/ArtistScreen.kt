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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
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
import com.cloudisle.music.ArtistUiState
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
fun ArtistScreen(
    state: ArtistUiState,
    currentSongId: Long?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayAll: (List<Song>) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onArtistClick: (List<ArtistRef>) -> Unit,
    onAddToQueue: (Song) -> Unit,
) {
    when {
        state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Sky)
        }

        state.error != null -> ErrorState(state.error, onBack)

        state.detail != null -> {
            val detail = state.detail
            val songs = detail.songs
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val compact = maxWidth < 700.dp
                LazyColumn(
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
                                .padding(bottom = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .border(1.dp, Color.White.copy(alpha = 0.07f), CircleShape)
                                    .clickable(onClick = onBack),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.ArrowBack,
                                    contentDescription = "返回",
                                    tint = Snow,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text("歌手", style = MaterialTheme.typography.labelMedium, color = Mist)
                        }
                    }

                    item {
                        if (compact) {
                            Column {
                                CoverImage(
                                    url = detail.artist.avatarUrl,
                                    modifier = Modifier.size(150.dp),
                                    corner = 75.dp,
                                    contentDescription = detail.artist.name,
                                )
                                Spacer(Modifier.height(14.dp))
                                ArtistMeta(detail, songs, compact = true, onPlayAll = onPlayAll)
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CoverImage(
                                    url = detail.artist.avatarUrl,
                                    modifier = Modifier.size(190.dp),
                                    corner = 95.dp,
                                    contentDescription = detail.artist.name,
                                )
                                Spacer(Modifier.width(26.dp))
                                ArtistMeta(detail, songs, compact = false, onPlayAll = onPlayAll)
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(24.dp))
                        SectionHeader(
                            title = "热门歌曲",
                            subtitle = if (detail.artist.musicSize > 0) "共 ${detail.artist.musicSize} 首" else "${songs.size} 首",
                        )
                        Spacer(Modifier.height(6.dp))
                    }

                    itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                        SongRow(
                            song = song,
                            index = index,
                            isPlaying = currentSongId == song.id && isPlaying,
                            onClick = { onPlaySong(song, songs) },
                            onArtistClick = onArtistClick,
                            onAddToQueue = { onAddToQueue(song) },
                        )
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ArtistMeta(
    detail: com.cloudisle.music.data.ArtistDetail,
    songs: List<Song>,
    compact: Boolean,
    onPlayAll: (List<Song>) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "ARTIST",
            style = MaterialTheme.typography.labelSmall,
            color = Mint,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = detail.artist.name,
            style = if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displayMedium,
            color = Snow,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Headphones, contentDescription = null, tint = Mist, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = "${detail.artist.musicSize} 首歌曲 · 热门 ${songs.size} 首",
                style = MaterialTheme.typography.bodySmall,
                color = Mist,
            )
        }
        if (detail.artist.description.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = detail.artist.description,
                style = MaterialTheme.typography.bodySmall,
                color = Mist.copy(alpha = 0.8f),
                maxLines = if (compact) 3 else 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(Sky, Mint)))
                .clickable(enabled = songs.isNotEmpty()) { onPlayAll(songs) }
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Ink, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                "播放热门歌曲",
                style = MaterialTheme.typography.labelLarge,
                color = Ink,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
