package com.cloudisle.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.cloudisle.music.data.ArtistRef
import com.cloudisle.music.data.Playlist
import com.cloudisle.music.data.Song
import com.cloudisle.music.ui.theme.Ink
import com.cloudisle.music.ui.theme.Mint
import com.cloudisle.music.ui.theme.Mist
import com.cloudisle.music.ui.theme.Sky
import com.cloudisle.music.ui.theme.Snow
import com.cloudisle.music.ui.theme.Surface2

@Composable
fun SongRow(
    song: Song,
    index: Int? = null,
    isPlaying: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onArtistClick: ((List<ArtistRef>) -> Unit)? = null,
    onAddToQueue: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isPlaying) Sky.copy(alpha = 0.075f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.width(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isPlaying) {
                PlayingBars()
            } else if (index != null) {
                Text(
                    text = (index + 1).toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelSmall,
                    color = Mist,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Mist,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        CoverImage(
            url = song.coverUrl,
            modifier = Modifier.size(48.dp),
            corner = 12.dp,
            contentDescription = song.name,
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MarqueeText(
                    text = song.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isPlaying) Sky else Snow,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (song.isVip) {
                    Spacer(Modifier.width(6.dp))
                    VipTag()
                }
                if (onAddToQueue != null) {
                    IconButton(
                        onClick = onAddToQueue,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            Icons.Rounded.PlaylistAdd,
                            contentDescription = "添加到播放列表",
                            tint = Mist,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${song.artists} · ${song.album}",
                style = MaterialTheme.typography.bodySmall,
                color = Mist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (onArtistClick != null) {
                    Modifier.clickable { onArtistClick(song.artistRefs) }
                } else Modifier,
            )
        }

        if (trailing != null) {
            trailing()
        } else {
            Text(
                text = song.durationLabel,
                style = MaterialTheme.typography.labelSmall,
                color = Mist,
            )
        }
    }
}

@Composable
fun PlaylistCard(
    playlist: Playlist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: androidx.compose.ui.unit.Dp = 168.dp,
) {
    Column(
        modifier = modifier
            .width(width)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Box {
            CoverImage(
                url = playlist.coverUrl,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(width),
                corner = 20.dp,
                contentDescription = playlist.name,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .clip(CircleShape)
                    .background(Ink.copy(alpha = 0.72f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = Mint,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = if (playlist.playCount > 0) {
                            playlist.playCountLabel
                        } else {
                            "${playlist.trackCount} 首"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Snow,
                    )
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = playlist.name,
            style = MaterialTheme.typography.titleSmall,
            color = Snow,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = playlist.creator.ifBlank { "${playlist.trackCount} 首" },
            style = MaterialTheme.typography.bodySmall,
            color = Mist,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PlaylistBanner(
    playlist: Playlist,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Surface2, Color(0xFF142434), Color(0xFF102A36))
                )
            )
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoverImage(
                url = playlist.coverUrl,
                modifier = Modifier.size(74.dp),
                corner = 18.dp,
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Snow,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${playlist.trackCount} 首 · ${playlist.playCountLabel} 次播放",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist,
                )
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Sky)
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "播放",
                    tint = Ink,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
