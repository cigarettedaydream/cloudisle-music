package com.cloudisle.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudisle.music.data.Playlist
import com.cloudisle.music.data.Profile
import com.cloudisle.music.data.Quality
import com.cloudisle.music.ui.components.CoverImage
import com.cloudisle.music.ui.components.PageHeader
import com.cloudisle.music.ui.components.PlaylistCard
import com.cloudisle.music.ui.components.SectionHeader
import com.cloudisle.music.ui.theme.Amber
import com.cloudisle.music.ui.theme.Ink
import com.cloudisle.music.ui.theme.Line
import com.cloudisle.music.ui.theme.Mint
import com.cloudisle.music.ui.theme.Mist
import com.cloudisle.music.ui.theme.Peach
import com.cloudisle.music.ui.theme.Sky
import com.cloudisle.music.ui.theme.Snow
import com.cloudisle.music.ui.theme.Surface2

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    profile: Profile?,
    playlists: List<Playlist>,
    onOpenPlaylist: (Long, String) -> Unit,
    onOpenSettings: () -> Unit,
    onLogout: () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val compact = maxWidth < 600.dp
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = if (compact) 16.dp else 28.dp,
            vertical = if (compact) 16.dp else 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(if (compact) 16.dp else 22.dp),
    ) {
        item {
            PageHeader(
                title = "我的",
                subtitle = "账号、音质与直连设置",
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoundIconButton(Icons.Rounded.Settings, "设置", onOpenSettings)
                        RoundIconButton(Icons.Rounded.Logout, "退出登录", onLogout)
                    }
                },
            )
        }

        item { ProfileHero(profile) }

        item {
            SectionHeader(
                title = "我的歌单",
                subtitle = "共 ${playlists.size} 个",
            )
        }

        if (playlists.isEmpty()) {
            item {
                Text(
                    text = "账号下没有读取到歌单，确认车机网络正常后再试。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist,
                )
            }
        } else {
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    maxItemsInEachRow = if (compact) 2 else 6,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    playlists.forEach { playlist ->
                        PlaylistCard(
                            playlist = playlist,
                            onClick = { onOpenPlaylist(playlist.id, playlist.name) },
                            width = 156.dp,
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "云屿音乐 1.8.10 · 非官方客户端 · 仅限个人使用",
                style = MaterialTheme.typography.labelSmall,
                color = Mist.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    }
}

@Composable
private fun ProfileHero(profile: Profile?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF13222D), Color(0xFF151C2A), Color(0xFF221A24))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(28.dp))
            .padding(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (profile?.avatarUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .background(Surface2),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = Sky,
                        modifier = Modifier.size(34.dp),
                    )
                }
            } else {
                CoverImage(
                    url = profile?.avatarUrl.orEmpty(),
                    modifier = Modifier.size(78.dp),
                    corner = 39.dp,
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = profile?.nickname ?: "云屿用户",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Snow,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(8.dp))
                    if (profile?.isVip == true) {
                        Text(
                            text = "SVIP",
                            style = MaterialTheme.typography.labelSmall,
                            color = Ink,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Amber)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = profile?.signature?.ifBlank { "在云屿上，听自己的歌。" }
                        ?: "在云屿上，听自己的歌。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist,
                    maxLines = 2,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "UID",
                    style = MaterialTheme.typography.labelSmall,
                    color = Mist.copy(alpha = 0.6f),
                )
                Text(
                    text = profile?.userId?.toString() ?: "—",
                    style = MaterialTheme.typography.titleSmall,
                    color = Snow,
                )
            }
        }
    }
}

@Composable
private fun QualityOptionCard(
    label: String,
    hint: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Sky.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.03f))
            .border(
                1.dp,
                if (selected) Sky.copy(alpha = 0.45f) else Line,
                RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 11.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) Sky else Snow,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Mint)
                )
            }
        }
        Text(hint, style = MaterialTheme.typography.labelSmall, color = Mist, maxLines = 1)
    }
}

@Composable
private fun RoundIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (contentDescription == "退出登录") Peach else Sky,
            modifier = Modifier.size(19.dp),
        )
    }
}
