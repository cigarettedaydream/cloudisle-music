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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.cloudisle.music.SearchTab
import com.cloudisle.music.SearchUiState
import com.cloudisle.music.data.ArtistRef
import com.cloudisle.music.data.Song
import com.cloudisle.music.ui.components.EmptyState
import com.cloudisle.music.ui.components.ErrorState
import com.cloudisle.music.ui.components.PageHeader
import com.cloudisle.music.ui.components.PlaylistCard
import com.cloudisle.music.ui.components.SoftChip
import com.cloudisle.music.ui.components.SongRow
import com.cloudisle.music.ui.theme.Ink
import com.cloudisle.music.ui.theme.Line
import com.cloudisle.music.ui.theme.Mist
import com.cloudisle.music.ui.theme.Sky
import com.cloudisle.music.ui.theme.Snow

@Composable
fun SearchScreen(
    state: SearchUiState,
    currentSongId: Long?,
    isPlaying: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onQuickSearch: (String) -> Unit,
    onTab: (SearchTab) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onOpenPlaylist: (Long, String) -> Unit,
    onArtistClick: (List<ArtistRef>) -> Unit,
    onAddToQueue: (Song) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val compact = maxWidth < 600.dp
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (compact) 16.dp else 28.dp, vertical = if (compact) 16.dp else 24.dp),
    ) {
        PageHeader(
            title = "搜索",
            subtitle = "歌曲、歌手、专辑、歌单，一次搜完",
        )
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("搜点什么？例如：告五人、晴天、City Pop", color = Mist) },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = Mist)
            },
            trailingIcon = {
                if (state.query.isNotBlank()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "清空", tint = Mist)
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Sky.copy(alpha = 0.65f),
                unfocusedBorderColor = Line,
                focusedContainerColor = Color.White.copy(alpha = 0.04f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.025f),
                cursorColor = Sky,
                focusedTextColor = Snow,
                unfocusedTextColor = Snow,
                focusedLeadingIconColor = Sky,
                unfocusedLeadingIconColor = Mist,
            ),
        )

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SoftChip(
                text = "单曲 ${if (state.songs.isNotEmpty()) state.songs.size else ""}".trim(),
                selected = state.tab == SearchTab.SONGS,
                onClick = { onTab(SearchTab.SONGS) },
            )
            SoftChip(
                text = "歌单 ${if (state.playlists.isNotEmpty()) state.playlists.size else ""}".trim(),
                selected = state.tab == SearchTab.PLAYLISTS,
                onClick = { onTab(SearchTab.PLAYLISTS) },
            )
        }
        Spacer(Modifier.height(14.dp))

        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Sky)
            }

            state.error != null && state.songs.isEmpty() && state.playlists.isEmpty() ->
                ErrorState(state.error, onSubmit)

            !state.submitted -> DiscoveryPanel(compact = compact, onQuickSearch = onQuickSearch)

            state.tab == SearchTab.SONGS -> {
                if (state.songs.isEmpty()) {
                    EmptyState(
                        title = "没有找到歌曲",
                        subtitle = "换一个关键词试试，或者检查车机网络",
                        icon = Icons.Rounded.SearchOff,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 22.dp),
                    ) {
                        items(state.songs, key = { it.id }) { song ->
                            SongRow(
                                song = song,
                                isPlaying = currentSongId == song.id && isPlaying,
                                onClick = { onPlaySong(song, state.songs) },
                                onArtistClick = onArtistClick,
                                onAddToQueue = { onAddToQueue(song) },
                            )
                        }
                    }
                }
            }

            else -> {
                if (state.playlists.isEmpty()) {
                    EmptyState(
                        title = "没有找到歌单",
                        subtitle = "试试搜索风格、场景或歌手",
                        icon = Icons.Rounded.SearchOff,
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(156.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 22.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        items(state.playlists, key = { it.id }) { playlist ->
                            PlaylistCard(
                                playlist = playlist,
                                onClick = { onOpenPlaylist(playlist.id, playlist.name) },
                                width = 156.dp,
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun DiscoveryPanel(compact: Boolean, onQuickSearch: (String) -> Unit) {
    val suggestions = listOf(
        "周杰伦" to "华语",
        "告五人" to "独立",
        "City Pop" to "城市",
        "坂本龙一" to "纯音乐",
        "说唱" to "Hip-Hop",
        "睡眠" to "放松",
        "Live" to "现场",
        "电影原声" to "OST",
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(22.dp))
        Text("随便听听", style = MaterialTheme.typography.titleLarge, color = Snow)
        Spacer(Modifier.height(4.dp))
        Text(
            "选一个方向，或者直接在上方输入关键词",
            style = MaterialTheme.typography.bodySmall,
            color = Mist,
        )
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            suggestions.chunked(if (compact) 1 else 2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (keyword, tag) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(76.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.055f),
                                            Color.White.copy(alpha = 0.02f),
                                        )
                                    )
                                )
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = 0.06f),
                                    androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                                )
                                .clickable { onQuickSearch(keyword) }
                                .padding(14.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Column {
                                Text(
                                    keyword,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Snow,
                                )
                                Text(tag, style = MaterialTheme.typography.labelSmall, color = Mist)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(26.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                .background(Sky.copy(alpha = 0.07f))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = Sky,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "搜索由 App 内置接口直连网易云，结果与官方 App 基本一致。",
                style = MaterialTheme.typography.bodySmall,
                color = Mist,
            )
        }
    }
}
