package com.cloudisle.music.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cloudisle.music.playback.BydLightController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cloudisle.music.data.PlaybackQualityInfo
import com.cloudisle.music.data.Quality
import com.cloudisle.music.ui.components.SoftChip
import com.cloudisle.music.ui.theme.Amber
import com.cloudisle.music.ui.theme.Ink
import com.cloudisle.music.ui.theme.Line
import com.cloudisle.music.ui.theme.Mint
import com.cloudisle.music.ui.theme.Mist
import com.cloudisle.music.ui.theme.Peach
import com.cloudisle.music.ui.theme.Sky
import com.cloudisle.music.ui.theme.Snow
import com.cloudisle.music.ui.theme.Surface1
import com.cloudisle.music.ui.theme.Surface2

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QualitySheet(
    quality: String,
    actualQuality: PlaybackQualityInfo?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Surface1,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Amber.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = Amber,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column {
                    Text(
                        text = "当前歌曲音质",
                        style = MaterialTheme.typography.titleLarge,
                        color = Snow,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = actualQuality?.let {
                            "正在播放：${it.actualLabel}" +
                                if (it.bitrateLabel.isNotBlank()) " · ${it.bitrateLabel}" else ""
                        } ?: "正在确认当前歌曲的实际音质…",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (actualQuality != null) Mint else Mist,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "可切换音质",
                style = MaterialTheme.typography.labelMedium,
                color = Mist,
                modifier = Modifier.padding(bottom = 8.dp),
            )

            Quality.options.forEach { option ->
                val selected = option.key == quality
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (selected) Sky.copy(alpha = 0.10f)
                            else Color.Transparent
                        )
                        .border(
                            1.dp,
                            if (selected) Sky.copy(alpha = 0.30f) else Color.Transparent,
                            RoundedCornerShape(16.dp),
                        )
                        .clickable {
                            onSelect(option.key)
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) Sky else Snow,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (option.key == Quality.JYMASTER) {
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = "最高",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Ink,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Amber)
                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                            if (actualQuality?.actualLevel == option.key) {
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = "当前",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Ink,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Mint)
                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                        Text(
                            text = option.hint,
                            style = MaterialTheme.typography.labelSmall,
                            color = Mist,
                        )
                    }
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Sky),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Ink,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            Spacer(Modifier.height(12.dp))
            val actual = actualQuality
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.035f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Mint,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (actual != null) {
                        "当前实际播放：${actual.actualLabel} · ${actual.bitrateLabel.ifBlank { "未知码率" }}"
                    } else {
                        "当前没有在播放，或音质信息尚未返回"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist,
                )
            }
            Spacer(Modifier.height(9.dp))
            Text(
                text = "超清母带、沉浸环绕声需要对应会员权益；没有权限时接口会返回可播放的较低音质，这属于正常降级。",
                style = MaterialTheme.typography.labelSmall,
                color = Mist.copy(alpha = 0.7f),
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    quality: String,
    prefetchCount: Int,
    autoPlayOnLaunch: Boolean,
    autoOpenPlayerOnLaunch: Boolean,
    autoCheckUpdates: Boolean,
    updateStatus: String,
    updateChecking: Boolean,
    cacheSizeBytes: Long,
    cacheLimitGb: Int,
    cacheTasks: List<com.cloudisle.music.playback.CacheTaskStatus>,
    onRefreshCacheTasks: () -> Unit,
    profileName: String,
    onQualityClick: () -> Unit,
    onPrefetchCountChange: (Int) -> Unit,
    onAutoPlayOnLaunchChange: (Boolean) -> Unit,
    onAutoOpenPlayerOnLaunchChange: (Boolean) -> Unit,
    onAutoCheckUpdatesChange: (Boolean) -> Unit,
    onCheckUpdate: () -> Unit,
    onClearCache: () -> Unit,
    onCacheLimitChange: (Int) -> Unit,
    onLogout: () -> Unit,
    onDismiss: () -> Unit,
) {
    LaunchedEffect(Unit) {
        while (true) {
            delay(250L)
            onRefreshCacheTasks()
        }
    }
    val context = LocalContext.current
    val lightStatus by BydLightController.status.collectAsStateWithLifecycle()
    val lightEnabled by BydLightController.enabled.collectAsStateWithLifecycle()
    val lightMode by BydLightController.mode.collectAsStateWithLifecycle()
    var showAdbDialog by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Surface1,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Sky.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = Sky,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column {
                    Text(
                        text = "设置",
                        style = MaterialTheme.typography.titleLarge,
                        color = Snow,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = profileName,
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            SettingRow(
                icon = Icons.Rounded.Wifi,
                title = "连接方式",
                value = "App 内置加密 · 直连网易云，无需本地服务",
                onClick = null,
            )
            Spacer(Modifier.height(8.dp))
            SettingRow(
                icon = Icons.Rounded.Wifi,
                title = "ADB 氛围灯",
                value = if (lightMode == 0) "车机原生律动（不依赖 ADB）" else if (lightEnabled) "$lightStatus · ${BydLightController.color()} 号色" else "ADB 亮度律动 · 未开启 · 点击设置",
                onClick = { showAdbDialog = true },
            )
            Spacer(Modifier.height(8.dp))
            SettingRow(
                icon = Icons.Rounded.Download,
                title = "检查更新",
                value = if (updateChecking) "正在检查更新…" else updateStatus.ifBlank { "更新源：GitHub Releases" },
                onClick = if (updateChecking) null else onCheckUpdate,
            )
            Spacer(Modifier.height(8.dp))
            SettingRow(
                icon = Icons.Rounded.GraphicEq,
                title = "默认音质",
                value = Quality.label(quality),
                onClick = onQualityClick,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.035f))
                    .border(1.dp, Line.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "启动时自动播放",
                        style = MaterialTheme.typography.titleSmall,
                        color = Snow,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "App 启动恢复上次歌曲后自动继续播放",
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist,
                    )
                }
                Switch(
                    checked = autoPlayOnLaunch,
                    onCheckedChange = onAutoPlayOnLaunchChange,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.035f))
                    .border(1.dp, Line.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "启动自动进入播放页",
                        style = MaterialTheme.typography.titleSmall,
                        color = Snow,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "App 启动恢复上次歌曲后直接打开播放页",
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist,
                    )
                }
                Switch(
                    checked = autoOpenPlayerOnLaunch,
                    onCheckedChange = onAutoOpenPlayerOnLaunchChange,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.035f))
                    .border(1.dp, Line.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "启动自动检查更新",
                        style = MaterialTheme.typography.titleSmall,
                        color = Snow,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "从 GitHub Releases 检查新版本，只读公开接口",
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist,
                    )
                }
                Switch(
                    checked = autoCheckUpdates,
                    onCheckedChange = onAutoCheckUpdatesChange,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.035f))
                    .border(1.dp, Line.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "歌曲缓存",
                        style = MaterialTheme.typography.titleSmall,
                        color = Snow,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "当前占用 ${formatCacheSize(cacheSizeBytes)} · 上限 ${cacheLimitGb}GB（重启后调整生效）",
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist,
                    )
                }
                TextButton(onClick = onClearCache) {
                    Text("清除", color = Peach, style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(Modifier.height(7.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 2, 4, 8).forEach { gb ->
                    SoftChip(
                        text = "${gb}GB",
                        selected = cacheLimitGb == gb,
                        onClick = { onCacheLimitChange(gb) },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Spacer(Modifier.height(12.dp))
            Text(
                text = "预缓存接下来要播放的歌曲",
                style = MaterialTheme.typography.titleSmall,
                color = Snow,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "当前歌曲会整曲缓存，再按设置缓存接下来 0-5 首。会消耗流量和存储。",
                style = MaterialTheme.typography.bodySmall,
                color = Mist,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0..5).forEach { count ->
                    SoftChip(
                        text = if (count == 0) "关" else count.toString(),
                        selected = prefetchCount == count,
                        onClick = { onPrefetchCountChange(count) },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "当前缓存任务",
                style = MaterialTheme.typography.titleSmall,
                color = Snow,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            if (cacheTasks.isEmpty()) {
                Text(
                    text = "暂无缓存任务",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist,
                )
            } else {
                cacheTasks.forEach { task ->
                    CacheTaskRow(task)
                    Spacer(Modifier.height(6.dp))
                }
            }

            Spacer(Modifier.height(14.dp))
            SettingRow(
                icon = Icons.Rounded.Logout,
                title = "退出登录",
                value = "清除本机 Cookie，返回登录页",
                danger = true,
                onClick = onLogout,
            )

            Spacer(Modifier.height(18.dp))
            Text(
                text = "云屿音乐 1.8.23 · 非官方客户端，与网易云音乐、比亚迪无关联。\n加密逻辑基于社区逆向成果，仅限个人学习与自用。ADB 氛围灯模式需授权本机 ADB，请驻车时配置，使用风险自负。请尊重版权，不要传播或商业使用。",
                style = MaterialTheme.typography.labelSmall,
                color = Mist.copy(alpha = 0.62f),
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(18.dp))
        }
    }
    if (showAdbDialog) {
        AdbLightDialog(onDismiss = { showAdbDialog = false })
    }
}

@Composable
private fun AdbLightDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val status by BydLightController.status.collectAsStateWithLifecycle()
    val enabled by BydLightController.enabled.collectAsStateWithLifecycle()
    val currentMode by BydLightController.mode.collectAsStateWithLifecycle()
    var selectedMode by remember { mutableIntStateOf(currentMode) }
    var host by remember { mutableStateOf(BydLightController.host()) }
    var portText by remember { mutableStateOf(BydLightController.port().toString()) }
    var color by remember { mutableIntStateOf(BydLightController.color()) }
    var followLyrics by remember { mutableStateOf(BydLightController.followLyrics()) }
    val applyConfig = {
        BydLightController.setConfig(
            context, host, portText.toIntOrNull() ?: 5555, color,
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface2,
        title = { Text("ADB 氛围灯", color = Snow) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "通过车机本机 ADB 调试端口控制氛围灯；首次连接需要在车机上允许 USB 调试。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist,
                )
                Text("状态：$status", style = MaterialTheme.typography.labelMedium, color = Sky)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftChip(text = "车机自带", selected = selectedMode == 0, onClick = { selectedMode = 0 })
                    SoftChip(text = "ADB 亮度", selected = selectedMode == 1, onClick = { selectedMode = 1 })
                }
                if (selectedMode == 0) {
                    Text(
                        "无需 ADB。请在车机 设置 → 灯光 → 氛围灯 中开启“音乐律动”；系统会按音乐自动变化亮度与颜色。",
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist,
                    )
                } else {
                    OutlinedTextField(
                    value = host, onValueChange = { host = it }, singleLine = true,
                    label = { Text("ADB 主机") },
                )
                OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it.filter { c -> c.isDigit() }.take(5) },
                    singleLine = true,
                    label = { Text("端口") },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("颜色跟随歌词", color = Snow, modifier = Modifier.weight(1f))
                    Switch(checked = followLyrics, onCheckedChange = { followLyrics = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (followLyrics) "手动颜色（当前跟随歌词）" else "灯光颜色", color = Snow, modifier = Modifier.weight(1f))
                    TextButton(onClick = { color = if (color <= 1) 127 else color - 1 }) { Text("−") }
                    Text("$color 号", color = Sky, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { color = if (color >= 127) 1 else color + 1 }) { Text("+") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (selectedMode == 0) {
                    BydLightController.setMode(context, 0)
                    onDismiss()
                } else {
                    BydLightController.setMode(context, 1)
                    applyConfig()
                    BydLightController.setFollowLyrics(context, followLyrics)
                    BydLightController.setEnabled(context, true)
                    if (enabled) BydLightController.reconnect(context)
                    onDismiss()
                }
            }) { Text(if (selectedMode == 0) "使用车机自带" else if (enabled) "保存并重连" else "保存并开启") }
        },
        dismissButton = {
            Row {
                if (enabled && selectedMode == 1) TextButton(onClick = { BydLightController.setEnabled(context, false); onDismiss() }) { Text("关闭 ADB 灯光") }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        },
    )
}

@Composable
private fun CacheTaskRow(task: com.cloudisle.music.playback.CacheTaskStatus) {
    val accent = when (task.state) {
        com.cloudisle.music.playback.CacheTaskState.DONE -> Mint
        com.cloudisle.music.playback.CacheTaskState.FAILED -> Peach
        com.cloudisle.music.playback.CacheTaskState.DOWNLOADING -> Sky
        else -> Mist
    }
    val stateLabel = when {
        task.state == com.cloudisle.music.playback.CacheTaskState.DONE -> "已完成"
        task.state == com.cloudisle.music.playback.CacheTaskState.FAILED -> "失败，等待重试"
        task.state == com.cloudisle.music.playback.CacheTaskState.DOWNLOADING &&
            task.cachedBytes <= 0L -> "正在获取播放地址…"
        task.state == com.cloudisle.music.playback.CacheTaskState.DOWNLOADING -> "缓存中"
        else -> "排队中"
    }
    val animatedProgress by animateFloatAsState(
        targetValue = task.progress,
        animationSpec = tween(durationMillis = 700),
        label = "cache-task-progress",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.035f))
            .border(1.dp, Line.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.Download,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Snow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${task.artist} · $stateLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (task.state == com.cloudisle.music.playback.CacheTaskState.DOWNLOADING &&
                task.cachedBytes <= 0L
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = accent,
                    strokeWidth = 1.6.dp,
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = if (task.totalBytes > 0) {
                    "${formatCacheSize(task.cachedBytes)} / ${formatCacheSize(task.totalBytes)} · ${(animatedProgress * 100).toInt()}%"
                } else {
                    formatCacheSize(task.cachedBytes)
                },
                style = MaterialTheme.typography.labelSmall,
                color = Mist,
            )
        }
        Spacer(Modifier.height(7.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.10f)),
        ) {
            if (animatedProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .background(accent),
                )
            }
        }
        if (task.state == com.cloudisle.music.playback.CacheTaskState.DOWNLOADING) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (task.speedBytesPerSecond > 0L) {
                    "${formatCacheSize(task.speedBytesPerSecond)}/s"
                } else {
                    "等待网络数据…"
                },
                style = MaterialTheme.typography.labelSmall,
                color = Mist,
            )
        }
    }
}

private fun formatCacheSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / 1024.0 / 1024.0
    return if (mb >= 1024.0) {
        String.format(java.util.Locale.US, "%.1f GB", mb / 1024.0)
    } else {
        String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}

@Composable
private fun SettingRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    danger: Boolean = false,
    onClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.035f))
            .border(1.dp, Line.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (danger) Peach else Sky,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (danger) Peach else Snow,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = Mist,
                maxLines = 2,
            )
        }
    }
}
