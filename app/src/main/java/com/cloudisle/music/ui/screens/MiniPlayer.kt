package com.cloudisle.music.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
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
import com.cloudisle.music.data.PlaybackQualityInfo
import com.cloudisle.music.playback.PlayerUiState
import com.cloudisle.music.ui.components.CoverImage
import com.cloudisle.music.ui.components.MarqueeText
import com.cloudisle.music.ui.components.QualityPill
import com.cloudisle.music.ui.components.SlimSeekBar
import com.cloudisle.music.ui.theme.Ink
import com.cloudisle.music.ui.theme.Mint
import com.cloudisle.music.ui.theme.Mist
import com.cloudisle.music.ui.theme.Sky
import com.cloudisle.music.ui.theme.Snow
import com.cloudisle.music.ui.theme.Surface1

@Composable
fun MiniPlayer(
    state: PlayerUiState,
    quality: String,
    actualQuality: PlaybackQualityInfo?,
    compact: Boolean,
    onExpand: () -> Unit,
    onToggle: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onQualityClick: () -> Unit,
) {
    val song = state.current ?: return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Surface1.copy(alpha = 0.98f), Ink.copy(alpha = 0.98f))
                )
            ),
    ) {
        SlimSeekBar(
            positionMs = state.positionMs,
            durationMs = state.durationMs,
            onSeek = onSeek,
            cacheProgress = state.cacheProgress,
            modifier = Modifier.height(18.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (compact) 12.dp else 18.dp, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onExpand),
            ) {
                CoverImage(
                    url = song.coverUrl,
                    modifier = Modifier.size(if (compact) 40.dp else 46.dp),
                    corner = 22.dp,
                    contentDescription = song.name,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onExpand),
            ) {
                MarqueeText(
                    text = song.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = Snow,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = song.artists,
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!compact) {
                QualityPill(
                    level = quality,
                    actualLevel = actualQuality?.actualLevel,
                    onClick = onQualityClick,
                )
                Spacer(Modifier.width(4.dp))
            }
            if (!compact) {
                IconButton(onClick = onPrevious, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", tint = Snow)
                }
            }
            Box(
                modifier = Modifier
                    .size(if (compact) 38.dp else 42.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Sky, Mint)))
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.isPlaying) "暂停" else "播放",
                    tint = Ink,
                    modifier = Modifier.size(if (compact) 22.dp else 24.dp),
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", tint = Snow)
            }
            IconButton(onClick = onExpand, modifier = Modifier.size(30.dp)) {
                Icon(
                    Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "打开正在播放",
                    tint = Mist,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
