package com.cloudisle.music.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import android.graphics.Bitmap

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlin.math.roundToInt
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.cloudisle.music.QueueImportState
import com.cloudisle.music.data.ArtistRef
import com.cloudisle.music.data.Comment
import com.cloudisle.music.data.LyricLine
import com.cloudisle.music.data.PlaybackQualityInfo
import com.cloudisle.music.data.Quality
import com.cloudisle.music.data.Song
import com.cloudisle.music.data.formatCount
import com.cloudisle.music.data.formatDuration
import com.cloudisle.music.playback.AudioPulse
import com.cloudisle.music.playback.BydLightController
import com.cloudisle.music.playback.PlayerUiState
import com.cloudisle.music.ui.PlayerWindowState
import com.cloudisle.music.ui.components.CoverImage
import com.cloudisle.music.ui.components.MarqueeText
import com.cloudisle.music.ui.components.QualityPill
import com.cloudisle.music.ui.components.SlimSeekBar
import com.cloudisle.music.ui.components.SoftChip
import com.cloudisle.music.ui.theme.Ink
import com.cloudisle.music.ui.theme.Lilac
import com.cloudisle.music.ui.theme.Mint
import com.cloudisle.music.ui.theme.Mist
import com.cloudisle.music.ui.theme.Peach
import com.cloudisle.music.ui.theme.Sky
import com.cloudisle.music.ui.theme.Snow
import com.cloudisle.music.ui.theme.Surface1
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlin.random.Random

@Composable
fun NowPlayingScreen(
    state: PlayerUiState,
    lyrics: List<LyricLine>,
    comments: List<Comment>,
    commentsTotal: Int,
    commentsLoading: Boolean,
    commentsHasMore: Boolean,
    quality: String,
    actualQuality: PlaybackQualityInfo?,
    isLiked: Boolean,
    showTranslation: Boolean,
    showTransliteration: Boolean,
    lyricAnchor: Float,
    lyricScale: Float,
    lyricHighlightScale: Float,
    lyricOffsetMs: Int,
    immersiveDelaySeconds: Int,
    pulseGain: Float,
    pulseDiffusion: Float,
    onPulseGainChange: (Float) -> Unit,
    onPulseDiffusionChange: (Float) -> Unit,
    onLyricAnchorChange: (Float) -> Unit,
    onLyricScaleChange: (Float) -> Unit,
    onLyricHighlightScaleChange: (Float) -> Unit,
    onLyricOffsetChange: (Int) -> Unit,
    onImmersiveDelayChange: (Int) -> Unit,
    onToggleTranslation: () -> Unit,
    onToggleTransliteration: () -> Unit,
    onToggleLike: () -> Unit,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onSetShuffle: (Boolean) -> Unit,
    onSetRepeatMode: (Int) -> Unit,
    onQualityClick: () -> Unit,
    onLoadMoreComments: () -> Unit,
    onArtistClick: (List<ArtistRef>) -> Unit,
    queue: List<Song>,
    queueImport: QueueImportState,
    onClearQueue: () -> Unit,
    onRemoveFromQueue: (Long) -> Unit,
    onPinQueueToTop: (Long) -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
) {
    val song = state.current ?: return
    var qualityWaitTimedOut by remember(state.current?.id) { mutableStateOf(false) }
    LaunchedEffect(state.current?.id, actualQuality) {
        if (actualQuality == null) {
            delay(6_000L)
            qualityWaitTimedOut = true
        } else {
            qualityWaitTimedOut = false
        }
    }
    var lyricMode by rememberSaveable { mutableStateOf(false) }
    var immersive by rememberSaveable { mutableStateOf(false) }
    var showComments by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showImmersiveHint by remember { mutableStateOf(false) }
    var localScale by rememberSaveable { mutableFloatStateOf(lyricScale) }
    var localHighlightScale by rememberSaveable { mutableFloatStateOf(lyricHighlightScale) }
    var anchor by rememberSaveable { mutableFloatStateOf(lyricAnchor) }
    var immersiveDelay by rememberSaveable { mutableIntStateOf(immersiveDelaySeconds) }
    var lastInteraction by remember { mutableLongStateOf(System.currentTimeMillis()) }

    fun markInteraction() {
        lastInteraction = System.currentTimeMillis()
    }

    LaunchedEffect(immersive) {
        if (immersive) {
            showImmersiveHint = true
            delay(5_000)
            showImmersiveHint = false
        } else {
            showImmersiveHint = false
        }
    }
    val view = LocalView.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val coverPalette = rememberCoverPalette(song.coverUrl)
    val rawAccent = coverPalette.firstOrNull() ?: Sky
    val accent by animateColorAsState(rawAccent, tween(900), label = "cover-accent")
    LaunchedEffect(accent) {
        BydLightController.setAccentColor(accent.toArgb())
    }
    DisposableEffect(immersive, activity) {
        view.keepScreenOn = immersive
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val multiWindow = activity?.isInMultiWindowMode == true
        PlayerWindowState.immersive = immersive && !multiWindow
        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
        }
        if (controller != null && !multiWindow) {
            if (immersive) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
                // 根布局切换后系统栏可能被重新显示，布局完成后再隐藏一次
                window?.decorView?.postDelayed({
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }, 250)
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            view.keepScreenOn = false
            PlayerWindowState.immersive = false
            if (controller != null && !multiWindow) {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler(enabled = !showComments && (immersive || lyricMode)) {
        if (immersive) immersive = false else lyricMode = false
        markInteraction()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .clipToBounds(),
    ) {
        val landscape = maxWidth > maxHeight
        val short = maxHeight < 520.dp
        val compact = maxWidth < 500.dp

        LaunchedEffect(landscape, lyricMode, immersive, showComments, lastInteraction, immersiveDelay) {
            if (immersiveDelay <= 0) return@LaunchedEffect
            if (!immersive && !showComments && (landscape || lyricMode)) {
                val waitMs = immersiveDelay * 1_000L
                delay(waitMs)
                if (isActive && System.currentTimeMillis() - lastInteraction >= waitMs) {
                    immersive = true
                }
            }
        }

        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.56f), accent.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.24f, size.height * 0.18f),
                    radius = size.maxDimension * 0.78f,
                )
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.76f),
                    radius = size.maxDimension * 0.62f,
                )
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Ink.copy(alpha = 0.52f), Ink.copy(alpha = 0.90f), Ink)
                    )
                )
        )

        if (immersive) {
            val audioBands by AudioPulse.bands.collectAsStateWithLifecycle()
            val fallback = androidx.compose.animation.core.rememberInfiniteTransition(label = "immersive-fallback")
            val fallbackPulse by fallback.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                    animation = tween(1_600, easing = FastOutSlowInEasing),
                    repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
                ),
                label = "immersive-fallback-alpha",
            )
            val zoneX = androidx.compose.runtime.remember {
                List(5) { Animatable(0.15f + Random.nextFloat() * 0.70f) }
            }
            val zoneY = androidx.compose.runtime.remember {
                List(5) { Animatable(0.20f + Random.nextFloat() * 0.60f) }
            }
            androidx.compose.runtime.LaunchedEffect(immersive, state.isPlaying) {
                if (immersive) {
                    while (isActive) {
                        // 每 5 秒换一批目标点，用 6 秒缓动，区域会一直在背景里慢慢漂移
                        delay(5_000)
                        zoneX.forEach { anim ->
                            launch {
                                anim.animateTo(
                                    targetValue = 0.10f + Random.nextFloat() * 0.80f,
                                    animationSpec = tween(6_000, easing = LinearEasing),
                                )
                            }
                        }
                        zoneY.forEach { anim ->
                            launch {
                                anim.animateTo(
                                    targetValue = 0.16f + Random.nextFloat() * 0.68f,
                                    animationSpec = tween(6_000, easing = LinearEasing),
                                )
                            }
                        }
                    }
                }
            }
            val hasAudio = audioBands.any { it > 0.01f }
            // 直接使用从封面提取的多组主色，每个频段一个颜色
            val zoneColors = coverPalette
            Canvas(Modifier.fillMaxSize()) {
                zoneX.forEachIndexed { index, xAnim ->
                    val level = audioBands.getOrElse(index) { 0f }.coerceIn(0f, 1f)
                    val alpha = when {
                        !state.isPlaying -> 0.012f
                        hasAudio -> 0.012f + level * 0.16f * pulseGain
                        else -> 0.012f + fallbackPulse * 0.025f * pulseGain
                    }.coerceIn(0f, 0.38f)
                    val center = Offset(
                        xAnim.value * size.width,
                        zoneY[index].value * size.height,
                    )
                    val radius = size.minDimension * (0.36f + 0.24f * level) *
                        pulseDiffusion.coerceIn(0.4f, 2.0f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                zoneColors[index % zoneColors.size].copy(alpha = alpha * 0.55f),
                                zoneColors[index % zoneColors.size].copy(alpha = alpha * 0.22f),
                                zoneColors[index % zoneColors.size].copy(alpha = alpha * 0.06f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                }
            }
        }

        AdaptivePlayer(
            state = state,
            lyrics = lyrics,
            song = song,
            quality = quality,
            actualQuality = actualQuality,
            qualityTimedOut = qualityWaitTimedOut,
            isLiked = isLiked,
            accent = accent,
            commentsTotal = commentsTotal,
            landscape = landscape,
            short = short,
            compact = compact,
            lyricMode = lyricMode,
            immersive = immersive,
            showTranslation = showTranslation,
            showTransliteration = showTransliteration,
            lyricScale = localScale,
            lyricHighlightScale = localHighlightScale,
            lyricAnchor = anchor,
            lyricOffsetMs = lyricOffsetMs,
            immersiveDelaySeconds = immersiveDelay,
            onToggleLike = { onToggleLike(); markInteraction() },
            onClose = onClose,
            onToggle = { onToggle(); markInteraction() },
            onNext = { onNext(); markInteraction() },
            onPrevious = { onPrevious(); markInteraction() },
            onSeek = { onSeek(it); markInteraction() },
            onSetShuffle = { onSetShuffle(it); markInteraction() },
            onSetRepeatMode = { onSetRepeatMode(it); markInteraction() },
            onQualityClick = { onQualityClick(); markInteraction() },
            onOpenComments = { showComments = true; markInteraction() },
            onEnterLyrics = { lyricMode = true; markInteraction() },
            onExitLyrics = { lyricMode = false; markInteraction() },
            onEnterImmersive = { immersive = true; markInteraction() },
            onExitImmersive = { immersive = false; markInteraction() },
            onLyricAnchorChange = { anchor = it },
            onLyricOffsetChange = onLyricOffsetChange,
            onLyricAnchorCommit = { onLyricAnchorChange(anchor); markInteraction() },
            onImmersiveDelayChange = { immersiveDelay = it },
            onImmersiveDelayCommit = { onImmersiveDelayChange(immersiveDelay); markInteraction() },
            onToggleTranslation = { onToggleTranslation(); markInteraction() },
            onToggleTransliteration = { onToggleTransliteration(); markInteraction() },
            onScaleChange = { localScale = it; markInteraction() },
            onScaleCommit = { onLyricScaleChange(localScale) },
            onHighlightScaleChange = { localHighlightScale = it; markInteraction() },
            onHighlightScaleCommit = { onLyricHighlightScaleChange(localHighlightScale) },
            onArtistClick = { onArtistClick(it); markInteraction() },
            onLoadMoreComments = onLoadMoreComments,
            onQueueClick = { showQueue = true },
            pulseGain = pulseGain,
            pulseDiffusion = pulseDiffusion,
            onPulseGainChange = onPulseGainChange,
            onPulseDiffusionChange = onPulseDiffusionChange,
            showImmersiveHint = showImmersiveHint,
        )
    }

    if (showComments) {
        CommentsSheet(
            comments = comments,
            total = commentsTotal,
            loading = commentsLoading,
            hasMore = commentsHasMore,
            onLoadMore = onLoadMoreComments,
            onDismiss = { showComments = false },
        )
    }

    if (showQueue) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth > maxHeight) {
                QueueSidePanel(
                    queue = queue,
                    queueImport = queueImport,
                    onClearQueue = onClearQueue,
                    currentIndex = state.currentIndex,
                    onPlayIndex = onPlayQueueIndex,
                    onRemove = onRemoveFromQueue,
                    onPin = onPinQueueToTop,
                    onDismiss = { showQueue = false },
                )
            } else {
                QueueSheet(
                    queue = queue,
                    queueImport = queueImport,
                    onClearQueue = onClearQueue,
                    currentIndex = state.currentIndex,
                    onPlayIndex = onPlayQueueIndex,
                    onRemove = onRemoveFromQueue,
                    onPin = onPinQueueToTop,
                    onDismiss = { showQueue = false },
                )
            }
        }
    }
}

@Composable
private fun AdaptivePlayer(
    state: PlayerUiState,
    lyrics: List<LyricLine>,
    song: com.cloudisle.music.data.Song,
    quality: String,
    actualQuality: PlaybackQualityInfo?,
    qualityTimedOut: Boolean,
    isLiked: Boolean,
    accent: Color,
    commentsTotal: Int,
    landscape: Boolean,
    short: Boolean,
    compact: Boolean,
    lyricMode: Boolean,
    immersive: Boolean,
    showTranslation: Boolean,
    showTransliteration: Boolean,
    lyricScale: Float,
    lyricHighlightScale: Float,
    lyricAnchor: Float,
    lyricOffsetMs: Int,
    immersiveDelaySeconds: Int,
    pulseGain: Float,
    pulseDiffusion: Float,
    onPulseGainChange: (Float) -> Unit,
    onPulseDiffusionChange: (Float) -> Unit,
    onToggleLike: () -> Unit,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onSetShuffle: (Boolean) -> Unit,
    onSetRepeatMode: (Int) -> Unit,
    onQualityClick: () -> Unit,
    onOpenComments: () -> Unit,
    onEnterLyrics: () -> Unit,
    onExitLyrics: () -> Unit,
    onEnterImmersive: () -> Unit,
    onExitImmersive: () -> Unit,
    onToggleTranslation: () -> Unit,
    onToggleTransliteration: () -> Unit,
    onScaleChange: (Float) -> Unit,
    onScaleCommit: () -> Unit,
    onHighlightScaleChange: (Float) -> Unit,
    onHighlightScaleCommit: () -> Unit,
    onLyricAnchorChange: (Float) -> Unit,
    onLyricOffsetChange: (Int) -> Unit,
    onLyricAnchorCommit: () -> Unit,
    onImmersiveDelayChange: (Int) -> Unit,
    onImmersiveDelayCommit: () -> Unit,
    onArtistClick: (List<ArtistRef>) -> Unit,
    onLoadMoreComments: () -> Unit,
    onQueueClick: () -> Unit,
    showImmersiveHint: Boolean,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // 播放页空白处也要消费触摸，避免穿透到后面的迷你播放器点歌
        Box(
            Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {}
        )
        val w = maxWidth
        val h = maxHeight
        val pad = if (compact) 12.dp else 16.dp
        val topBarH = 48.dp

        val leftWidth = if (short) 250.dp else 300.dp
        val portraitHeader = !landscape && !immersive && lyricMode
        val landscapeControlsHeight = if (short) 136.dp else 182.dp
        val landscapeAvailable = (h - landscapeControlsHeight - 2.dp - topBarH).coerceAtLeast(1.dp)
        val landscapeInfoHeight = if (short) 66.dp else 78.dp
        val landscapeCoverDefault = if (short) 90.dp else 170.dp
        val coverTarget = when {
            immersive -> 38.dp
            // 横屏高度不够时先缩封面，保证封面 + 信息组不会压到下方进度条
            landscape -> minOf(
                landscapeCoverDefault,
                (landscapeAvailable - landscapeInfoHeight - 8.dp).coerceAtLeast(48.dp),
            )
            portraitHeader -> 46.dp
            else -> minOf(w * 0.68f, h * 0.34f)
        }
        val coverXTarget = when {
            immersive -> pad
            landscape -> pad + (leftWidth - coverTarget) / 2
            portraitHeader -> pad + 46.dp
            else -> (w - coverTarget) / 2
        }
        val landscapeControlsTop = h - landscapeControlsHeight - 2.dp
        val coverYTarget = when {
            immersive -> 12.dp
            // 封面和信息作为一组在空白区垂直居中
            landscape -> topBarH + (
                (landscapeAvailable - (coverTarget + 8.dp + landscapeInfoHeight)) / 2
            ).coerceAtLeast(0.dp)
            portraitHeader -> 4.dp
            else -> topBarH + 10.dp
        }
        val infoWidth = when {
            immersive -> w - coverTarget - pad * 3
            landscape -> leftWidth
            portraitHeader -> (w - (coverXTarget + coverTarget + 8.dp) - 104.dp).coerceAtLeast(72.dp)
            else -> w - pad * 2
        }
        val infoXTarget = when {
            immersive -> coverXTarget + coverTarget + 10.dp
            portraitHeader -> coverXTarget + coverTarget + 8.dp
            else -> pad
        }
        val infoYTarget = when {
            immersive -> 14.dp
            landscape -> coverYTarget + coverTarget + 8.dp
            portraitHeader -> 2.dp
            else -> coverYTarget + coverTarget + 10.dp
        }
        val controlsHeight = when {
            landscape -> landscapeControlsHeight
            else -> 190.dp
        }
        val controlsWidth = if (landscape) leftWidth else w - pad * 2
        val controlsXTarget = pad
        val controlsYTarget = if (landscape) h - controlsHeight - 2.dp else h - controlsHeight - 8.dp
        val previewTopTarget = infoYTarget + 82.dp
        val previewHeightTarget = (controlsYTarget - previewTopTarget - 12.dp).coerceAtLeast(96.dp)
        val lyricsXTarget = when {
            immersive -> 0.dp
            landscape -> pad + leftWidth + 14.dp
            else -> pad
        }
        val lyricsYTarget = when {
            immersive -> 0.dp
            landscape -> topBarH + 2.dp
            else -> topBarH + 4.dp
        }
        val lyricsWidthTarget = when {
            immersive -> w
            landscape -> w - (pad + leftWidth + 14.dp) - pad
            else -> w - pad * 2
        }
        val lyricsHeightTarget = when {
            immersive -> h
            landscape -> h - lyricsYTarget - pad
            lyricMode -> (controlsYTarget - lyricsYTarget - 8.dp).coerceAtLeast(1.dp)
            else -> 1.dp
        }

        // 播放页在所有方向都保留封面；只有播放列表面板在横屏隐藏封面
        val showCover = true
        val coverAlphaTarget = 1f
        val infoAlphaTarget = 1f
        val lyricsAlphaTarget = if (immersive || landscape || lyricMode) 1f else 0f
        val previewVisible = !landscape && !lyricMode && !immersive

        val coverX by animateDpAsState(coverXTarget, spring(0.58f, 360f), label = "cover-x")
        val coverY by animateDpAsState(coverYTarget, spring(0.58f, 360f), label = "cover-y")
        val coverSize by animateDpAsState(coverTarget, spring(0.55f, 340f), label = "cover-size")
        val coverAlpha by animateFloatAsState(coverAlphaTarget, spring(0.7f, 500f), label = "cover-alpha")
        val coverScale by animateFloatAsState(if (coverAlphaTarget > 0f) 1f else 0.78f, spring(0.5f, 300f), label = "cover-scale")
        val infoX by animateDpAsState(infoXTarget, spring(0.58f, 340f), label = "info-x")
        val infoY by animateDpAsState(infoYTarget, spring(0.58f, 340f), label = "info-y")
        val infoW by animateDpAsState(infoWidth, spring(0.58f, 340f), label = "info-w")
        val infoAlpha by animateFloatAsState(infoAlphaTarget, spring(0.7f, 500f), label = "info-alpha")
        val lyricsAlpha by animateFloatAsState(lyricsAlphaTarget, spring(0.7f, 500f), label = "lyrics-alpha")
        val lyricsX by animateDpAsState(lyricsXTarget, spring(0.58f, 340f), label = "lyrics-x")
        val lyricsY by animateDpAsState(lyricsYTarget, spring(0.58f, 340f), label = "lyrics-y")
        val lyricsW by animateDpAsState(lyricsWidthTarget, spring(0.58f, 340f), label = "lyrics-w")
        val lyricsH by animateDpAsState(lyricsHeightTarget, spring(0.58f, 340f), label = "lyrics-h")
        val controlsY by animateDpAsState(controlsYTarget, spring(0.58f, 340f), label = "controls-y")
        val controlsW by animateDpAsState(controlsWidth, spring(0.58f, 340f), label = "controls-w")

        // 让每个元件独立移动；不再整页切换
        AnimatedVisibility(
            visible = !immersive,
            enter = fadeIn(tween(200)) + slideInVertically(tween(280)) { -it / 3 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(240)) { -it / 2 },
        ) {
            PlayerTopBar(
                song = song,
                quality = quality,
                actualQuality = actualQuality,
                showSongInfo = false,
                onQualityClick = onQualityClick,
                onClose = onClose,
                modifier = Modifier
                    .zIndex(4f)
                    .padding(horizontal = pad),
            )
        }

        if (showCover) Box(
            modifier = Modifier
                .offset(coverX, coverY)
                .size(coverSize)
                .zIndex(2f)
                .graphicsLayer {
                    alpha = coverAlpha
                    scaleX = coverScale
                    scaleY = coverScale
                }
                .clip(RoundedCornerShape(if (immersive) 12.dp else 30.dp))
                .clickable(enabled = coverAlpha > 0.5f) {
                    when {
                        immersive -> onExitImmersive()
                        landscape -> onEnterImmersive()
                        lyricMode -> onExitLyrics()
                        else -> onEnterLyrics()
                    }
                },
        ) {
            CoverImage(
                url = remember(song.coverUrl) {
                    song.coverUrl.replace(Regex("param=\\d+y\\d+"), "param=1080y1080")
                },
                modifier = Modifier.fillMaxSize(),
                corner = if (immersive) 12.dp else 30.dp,
                contentDescription = song.name,
                requestSize = 1080,
            )
            if (!immersive && !landscape) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Transparent, Ink.copy(alpha = 0.22f))
                            )
                        )
                )
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Ink.copy(alpha = 0.65f))
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = actualQuality?.actualLabel ?: Quality.label(quality),
                        style = MaterialTheme.typography.labelSmall,
                        color = Peach,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .offset(infoX, infoY)
                .width(infoW.coerceAtLeast(1.dp))
                .zIndex(2f)
                .graphicsLayer { alpha = infoAlpha },
            horizontalAlignment = if (immersive || portraitHeader) Alignment.Start else Alignment.CenterHorizontally,
        ) {
            if (!immersive && !portraitHeader) {
                Text(
                    text = song.name,
                    style = when {
                        landscape && short -> MaterialTheme.typography.titleMedium
                        landscape -> MaterialTheme.typography.headlineSmall
                        else -> MaterialTheme.typography.headlineMedium
                    },
                    color = Snow,
                    textAlign = TextAlign.Center,
                    maxLines = if (landscape) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                MarqueeText(
                    text = song.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = Snow,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = song.artists,
                style = if (immersive || portraitHeader) MaterialTheme.typography.bodySmall else MaterialTheme.typography.titleMedium,
                color = Mist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (immersive || portraitHeader) TextAlign.Start else TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onArtistClick(song.artistRefs) },
            )
            if (!immersive && !portraitHeader && !(landscape && short)) {
                Text(
                    text = buildQualityLine(quality, actualQuality, qualityTimedOut),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (actualQuality?.trial == true) Peach else Mist,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Box(
            modifier = Modifier
                .offset(lyricsX, lyricsY)
                .size(lyricsW.coerceAtLeast(1.dp), lyricsH.coerceAtLeast(1.dp))
                .graphicsLayer { alpha = lyricsAlpha }
                .clipToBounds(),
        ) {
            LyricsPanel(
                modifier = Modifier.fillMaxSize(),
                lyrics = lyrics,
                positionMs = state.positionMs,
                showTranslation = showTranslation,
                showTransliteration = showTransliteration,
                scale = lyricScale,
                highlightScale = lyricHighlightScale,
                accent = accent,
                lyricAnchor = lyricAnchor,
                lyricOffsetMs = lyricOffsetMs,
                immersiveDelaySeconds = immersiveDelaySeconds,
                onLyricAnchorChange = onLyricAnchorChange,
                onLyricAnchorCommit = onLyricAnchorCommit,
                onLyricOffsetChange = onLyricOffsetChange,
                onScaleCommit = onScaleCommit,
                onHighlightScaleCommit = onHighlightScaleCommit,
                onImmersiveDelayChange = onImmersiveDelayChange,
                onImmersiveDelayCommit = onImmersiveDelayCommit,
                pulseGain = pulseGain,
                pulseDiffusion = pulseDiffusion,
                onPulseGainChange = onPulseGainChange,
                onPulseDiffusionChange = onPulseDiffusionChange,
                onRequestImmersive = onEnterImmersive,
                showToolbar = !immersive,
                showSideExit = !landscape && !immersive && lyricMode,
                lineClickEnabled = !immersive,
                contentTopPadding = if (immersive) 24.dp else 0.dp,
                onSeek = onSeek,
                onExit = onExitLyrics,
                onToggleTranslation = onToggleTranslation,
                onToggleTransliteration = onToggleTransliteration,
                onScaleChange = onScaleChange,
                onHighlightScaleChange = onHighlightScaleChange,
                onTouch = {},
            )
        }

        if (!landscape && !immersive) {
            // 用底部渐隐盖住歌词列表可能超过控制区的一点点内容
            Box(
                modifier = Modifier
                    .offset(0.dp, (controlsY - 14.dp).coerceAtLeast(0.dp))
                    .fillMaxWidth()
                    .height((h - controlsY + 14.dp).coerceAtLeast(1.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Ink, Ink)
                        )
                    ),
            )
        }

        AnimatedVisibility(
            visible = previewVisible,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.94f),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.92f),
        ) {
            CoverLyrics(
                lyrics = lyrics,
                positionMs = state.positionMs,
                showTranslation = showTranslation,
                accent = accent,
                offsetMs = lyricOffsetMs,
                onClick = onEnterLyrics,
                modifier = Modifier
                    .offset(pad, previewTopTarget)
                    .width(w - pad * 2)
                    .height(previewHeightTarget),
            )
        }

        AnimatedVisibility(
            visible = !immersive,
            enter = fadeIn(tween(220)) + slideInVertically(tween(320)) { it / 3 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(260)) { it / 2 },
        ) {
            Column(
                modifier = Modifier
                    .offset(controlsXTarget, controlsY)
                    .width(controlsW),
            ) {
                SeekBar(
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    songId = song.id,
                    compact = landscape && short,
                    accentColor = accent,
                    cacheProgress = state.cacheProgress,
                    onSeek = onSeek,
                )
                TransportControls(
                    state = state,
                    compact = landscape && short,
                    onToggle = onToggle,
                    onNext = onNext,
                    onPrevious = onPrevious,
                )
                Spacer(Modifier.height(if (landscape && short) 2.dp else 4.dp))
                PlayerActions(
                    state = state,
                    commentsTotal = commentsTotal,
                    isLiked = isLiked,
                    compact = landscape && short,
                    onOpenQueue = onQueueClick,
                    onToggleLike = onToggleLike,
                    onOpenComments = onOpenComments,
                    onSetShuffle = onSetShuffle,
                    onSetRepeatMode = onSetRepeatMode,
                )
            }
        }

        if (immersive) {
            // 覆盖在歌词之上、封面/歌手信息之下；点空白/歌词退出，点歌手仍可跳转
            Box(
                Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .clickable(onClick = onExitImmersive)
            )
            if (showImmersiveHint) {
                Text(
                    text = "点击屏幕退出沉浸式",
                    style = MaterialTheme.typography.labelSmall,
                    color = Mist.copy(alpha = 0.7f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .zIndex(3f)
                        .padding(top = 22.dp, end = 22.dp),
                )
            }
        }
    }
}

@Composable
private fun PlayerTopBar(
    song: com.cloudisle.music.data.Song,
    quality: String,
    actualQuality: PlaybackQualityInfo?,
    showSongInfo: Boolean,
    onQualityClick: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = "收起播放页",
                tint = Snow,
                modifier = Modifier.size(24.dp),
            )
        }
        if (showSongInfo) {
            Spacer(Modifier.width(9.dp))
            CoverImage(
                url = song.coverUrl,
                modifier = Modifier.size(32.dp),
                corner = 9.dp,
                contentDescription = song.name,
            )
            Spacer(Modifier.width(9.dp))
            MarqueeText(
                text = song.name,
                style = MaterialTheme.typography.titleSmall,
                color = Snow,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        QualityPill(
            level = quality,
            actualLevel = actualQuality?.actualLevel,
            onClick = onQualityClick,
        )
    }
}

@Composable
private fun CoverLyrics(
    lyrics: List<LyricLine>,
    positionMs: Long,
    showTranslation: Boolean,
    accent: Color,
    offsetMs: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (lyrics.isEmpty()) {
            Text(
                text = "暂无歌词",
                style = MaterialTheme.typography.bodyMedium,
                color = Mist,
            )
            return@Box
        }
        val active = activeLyricIndex(lyrics, (positionMs + offsetMs).coerceAtLeast(0L))
        val start = (active - 2).coerceAtLeast(0)
        val end = (active + 3).coerceAtMost(lyrics.size)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            for (index in start until end) {
                val line = lyrics[index]
                val current = index == active
                val past = index < active
                Text(
                    text = line.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = if (current) 17.sp else 13.sp,
                        lineHeight = if (current) 24.sp else 19.sp,
                        fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = when {
                        current -> accent
                        past -> Mist.copy(alpha = 0.34f)
                        else -> Mist.copy(alpha = 0.65f)
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (current && showTranslation && !line.translation.isNullOrBlank()) {
                    Text(
                        text = line.translation,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = accent.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricPreview(
    lyrics: List<LyricLine>,
    positionMs: Long,
    showTranslation: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = activeLyricIndex(lyrics, positionMs)
    val current = lyrics.getOrNull(active)
    val second = when {
        current == null -> null
        showTranslation && !current.translation.isNullOrBlank() -> current.translation
        else -> lyrics.getOrNull(active + 1)?.text
    }
    Crossfade(
        targetState = current?.text.orEmpty() to second.orEmpty(),
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "lyric-preview",
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) { (lineText, secondText) ->
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = lineText.ifBlank { "暂无歌词，点击查看" },
                style = MaterialTheme.typography.bodyMedium,
                color = accent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = secondText,
                style = MaterialTheme.typography.bodySmall,
                color = Mist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LyricsPanel(
    modifier: Modifier,
    lyrics: List<LyricLine>,
    positionMs: Long,
    showTranslation: Boolean,
    showTransliteration: Boolean,
    scale: Float,
    highlightScale: Float,
    accent: Color,
    lyricAnchor: Float,
    lyricOffsetMs: Int,
    immersiveDelaySeconds: Int,
    onLyricAnchorChange: (Float) -> Unit,
    onLyricOffsetChange: (Int) -> Unit,
    onLyricAnchorCommit: () -> Unit,
    onScaleCommit: () -> Unit,
    onHighlightScaleCommit: () -> Unit,
    onImmersiveDelayChange: (Int) -> Unit,
    onImmersiveDelayCommit: () -> Unit,
    pulseGain: Float,
    pulseDiffusion: Float,
    onPulseGainChange: (Float) -> Unit,
    onPulseDiffusionChange: (Float) -> Unit,
    onRequestImmersive: () -> Unit,
    showToolbar: Boolean,
    showSideExit: Boolean,
    lineClickEnabled: Boolean,
    contentTopPadding: Dp,
    onSeek: (Long) -> Unit,
    onExit: () -> Unit,
    onToggleTranslation: () -> Unit,
    onToggleTransliteration: () -> Unit,
    onScaleChange: (Float) -> Unit,
    onHighlightScaleChange: (Float) -> Unit,
    onTouch: () -> Unit,
) {
    var showAnchorEditor by remember { mutableStateOf(false) }
    val anchorInteraction = remember { MutableInteractionSource() }
    val isAnchorDragged by anchorInteraction.collectIsDraggedAsState()
    var showDelayEditor by remember { mutableStateOf(false) }
    var showFontEditor by remember { mutableStateOf(false) }
    var showPulseEditor by remember { mutableStateOf(false) }
    var lastAdjustAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var toolbarVisible by remember { mutableStateOf(true) }
    var toolbarExpanded by remember { mutableStateOf(false) }
    var toolbarTimerStarted by remember { mutableStateOf(false) }
    var lastToolbarActionAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    fun markAdjust() {
        lastAdjustAt = System.currentTimeMillis()
    }
    fun startToolbarTimer() {
        toolbarVisible = true
        toolbarTimerStarted = true
        lastToolbarActionAt = System.currentTimeMillis()
    }
    fun pauseToolbarTimer() {
        toolbarTimerStarted = false
    }
    var sliderAnchor by remember(lyricAnchor) { mutableFloatStateOf(lyricAnchor) }
    var sliderDelay by remember(immersiveDelaySeconds) { mutableIntStateOf(immersiveDelaySeconds) }
    var sliderFont by remember(scale) { mutableFloatStateOf(scale) }
    var sliderHighlight by remember(highlightScale) { mutableFloatStateOf(highlightScale) }
    var sliderPulse by remember { mutableFloatStateOf(pulseGain) }
    var sliderDiffusion by remember { mutableFloatStateOf(pulseDiffusion) }
    LaunchedEffect(showToolbar) {
        if (showToolbar) {
            toolbarVisible = true
            toolbarExpanded = false
            toolbarTimerStarted = false
        }
    }
    LaunchedEffect(toolbarVisible, toolbarTimerStarted, lastToolbarActionAt) {
        if (toolbarVisible && toolbarTimerStarted) {
            delay(3_000)
            if (System.currentTimeMillis() - lastToolbarActionAt >= 3_000) {
                toolbarVisible = false
                toolbarExpanded = false
            }
        }
    }
    LaunchedEffect(showAnchorEditor, showFontEditor, showDelayEditor, showPulseEditor, lastAdjustAt, isAnchorDragged) {
        if (!isAnchorDragged && (showAnchorEditor || showFontEditor || showDelayEditor || showPulseEditor)) {
            delay(3_000)
            if (!isAnchorDragged && System.currentTimeMillis() - lastAdjustAt >= 3_000) {
                showAnchorEditor = false
                showFontEditor = false
                showDelayEditor = false
                showPulseEditor = false
            }
        }
    }
    Column(modifier = modifier.padding(top = contentTopPadding)) {
        if (showToolbar && toolbarVisible) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { toolbarExpanded = !toolbarExpanded }) {
                    Icon(
                        imageVector = if (toolbarExpanded) Icons.Rounded.Close else Icons.Rounded.Tune,
                        contentDescription = if (toolbarExpanded) "收起歌词工具" else "歌词工具",
                        tint = Sky,
                        modifier = Modifier.size(21.dp),
                    )
                }
                AnimatedVisibility(
                    visible = toolbarExpanded,
                    enter = expandHorizontally(
                        animationSpec = spring(dampingRatio = 0.7f, stiffness = 350f),
                        expandFrom = Alignment.Start,
                    ) + fadeIn(tween(180)),
                    exit = shrinkHorizontally(
                        animationSpec = tween(220),
                        shrinkTowards = Alignment.Start,
                    ) + fadeOut(tween(140)),
                ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                SoftChip(text = "译", selected = showTranslation, onClick = {
                    onToggleTranslation(); onTouch(); startToolbarTimer()
                })
                SoftChip(text = "音", selected = showTransliteration, onClick = {
                    onToggleTransliteration(); onTouch(); startToolbarTimer()
                })
                Spacer(Modifier.width(2.dp))
                IconButton(onClick = {
                    onRequestImmersive()
                    markAdjust()
                    pauseToolbarTimer()
                    showAnchorEditor = true
                }) {
                    Icon(
                        Icons.Rounded.SwapVert,
                        contentDescription = "歌词位置",
                        tint = Sky,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = {
                    markAdjust()
                    pauseToolbarTimer()
                    showFontEditor = true
                }) {
                    Icon(
                        Icons.Rounded.FormatSize,
                        contentDescription = "字体大小",
                        tint = if (scale != 1f) Sky else Mist,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = {
                    markAdjust()
                    pauseToolbarTimer()
                    showPulseEditor = true
                }) {
                    Icon(
                        Icons.Rounded.GraphicEq,
                        contentDescription = "低频律动增益",
                        tint = if (pulseGain != 1f || pulseDiffusion != 1f) Sky else Mist,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = {
                    markAdjust()
                    pauseToolbarTimer()
                    showDelayEditor = true
                }) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = "自动进入沉浸式时间",
                        tint = if (immersiveDelaySeconds > 0) Sky else Mist,
                        modifier = Modifier.size(20.dp),
                    )
                }
                }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onRequestImmersive) {
                    Icon(
                        Icons.Rounded.Fullscreen,
                        contentDescription = "立即进入沉浸式",
                        tint = Sky,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
        if (showAnchorEditor) {
            Popup(
                alignment = Alignment.Center,
                onDismissRequest = { showAnchorEditor = false },
                properties = PopupProperties(focusable = true),
            ) {
                Surface(
                    color = Surface1.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 8.dp,
                ) {
                    Column(Modifier.width(280.dp).padding(20.dp)) {
                        Text(
                            text = "高亮行位置",
                            style = MaterialTheme.typography.titleMedium,
                            color = Snow,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${(sliderAnchor * 100).roundToInt()}% · 拖动时实时对齐",
                            style = MaterialTheme.typography.bodySmall,
                            color = Mist,
                        )
                        Slider(
                            value = sliderAnchor,
                            interactionSource = anchorInteraction,
                            onValueChange = {
                                sliderAnchor = it
                                onLyricAnchorChange(it)
                            },
                            onValueChangeFinished = {
                                markAdjust()
                                startToolbarTimer()
                                onLyricAnchorCommit()
                            },
                            valueRange = 0f..0.46f,
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                            ),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("靠上", color = Mist, style = MaterialTheme.typography.labelSmall)
                            Text("靠下", color = Mist, style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "歌词进度 ${String.format(java.util.Locale.US, "%+.1f", lyricOffsetMs / 1000f)}s",
                                style = MaterialTheme.typography.bodySmall,
                                color = Mist,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onLyricOffsetChange((lyricOffsetMs - 500).coerceIn(-5000, 5000)) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "歌词提前 0.5 秒", tint = accent)
                            }
                            IconButton(onClick = { onLyricOffsetChange((lyricOffsetMs + 500).coerceIn(-5000, 5000)) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "歌词延后 0.5 秒", tint = accent)
                            }
                        }
                    }
                }
            }
        }

        if (showFontEditor) {
            Popup(
                alignment = Alignment.Center,
                onDismissRequest = { showFontEditor = false },
                properties = PopupProperties(focusable = true),
            ) {
                Surface(
                    color = Surface1.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 8.dp,
                ) {
                    Column(Modifier.width(280.dp).padding(20.dp)) {
                        Text(
                            text = "字体大小",
                            style = MaterialTheme.typography.titleMedium,
                            color = Snow,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${(sliderFont * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = Mist,
                        )
                        Slider(
                            value = sliderFont,
                            onValueChange = {
                                markAdjust()
                                sliderFont = it
                                onScaleChange(it)
                            },
                            onValueChangeFinished = {
                                markAdjust()
                                startToolbarTimer()
                                onScaleCommit()
                            },
                            valueRange = 0.6f..3.2f,
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                            ),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("小", color = Mist, style = MaterialTheme.typography.labelSmall)
                            Text("大", color = Mist, style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "高亮放大",
                            style = MaterialTheme.typography.titleSmall,
                            color = Snow,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (sliderHighlight <= 0.01f) {
                                "0% · 只高亮，不放大"
                            } else {
                                "${(sliderHighlight * 100).roundToInt()}% · 当前行额外放大"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Mist,
                        )
                        Slider(
                            value = sliderHighlight,
                            onValueChange = {
                                markAdjust()
                                sliderHighlight = it
                                onHighlightScaleChange(it)
                            },
                            onValueChangeFinished = {
                                markAdjust()
                                startToolbarTimer()
                                onHighlightScaleCommit()
                            },
                            valueRange = 0f..1.5f,
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                            ),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("只高亮", color = Mist, style = MaterialTheme.typography.labelSmall)
                            Text("150%", color = Mist, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        if (showPulseEditor) {
            Popup(
                alignment = Alignment.Center,
                onDismissRequest = { showPulseEditor = false },
                properties = PopupProperties(focusable = true),
            ) {
                Surface(
                    color = Surface1.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 8.dp,
                ) {
                    Column(Modifier.width(280.dp).padding(20.dp)) {
                        Text(
                            text = "低频律动增益",
                            style = MaterialTheme.typography.titleMedium,
                            color = Snow,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${(sliderPulse * 100).roundToInt()}% · 沉浸式背景闪烁强度",
                            style = MaterialTheme.typography.bodySmall,
                            color = Mist,
                        )
                        Slider(
                            value = sliderPulse,
                            onValueChange = {
                                markAdjust()
                                sliderPulse = it
                            },
                            onValueChangeFinished = {
                                markAdjust()
                                startToolbarTimer()
                                onPulseGainChange(sliderPulse)
                            },
                            valueRange = 0f..2.5f,
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                            ),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("关", color = Mist, style = MaterialTheme.typography.labelSmall)
                            Text("250%", color = Mist, style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "扩散范围",
                            style = MaterialTheme.typography.titleSmall,
                            color = Snow,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${(sliderDiffusion * 100).roundToInt()}% · 光斑越大越柔和",
                            style = MaterialTheme.typography.bodySmall,
                            color = Mist,
                        )
                        Slider(
                            value = sliderDiffusion,
                            onValueChange = {
                                markAdjust()
                                sliderDiffusion = it
                            },
                            onValueChangeFinished = {
                                markAdjust()
                                startToolbarTimer()
                                onPulseDiffusionChange(sliderDiffusion)
                            },
                            valueRange = 0.4f..2.0f,
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                            ),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("聚拢", color = Mist, style = MaterialTheme.typography.labelSmall)
                            Text("弥散", color = Mist, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        if (showDelayEditor) {
            Popup(
                alignment = Alignment.Center,
                onDismissRequest = { showDelayEditor = false },
                properties = PopupProperties(focusable = true),
            ) {
                Surface(
                    color = Surface1.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 8.dp,
                ) {
                    Column(Modifier.width(280.dp).padding(20.dp)) {
                        Text(
                            text = "自动进入沉浸式",
                            style = MaterialTheme.typography.titleMedium,
                            color = Snow,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (sliderDelay == 0) "0 秒 · 不自动进入" else "${sliderDelay} 秒",
                            style = MaterialTheme.typography.bodySmall,
                            color = Mist,
                        )
                        Slider(
                            value = sliderDelay.toFloat(),
                            onValueChange = {
                                markAdjust()
                                sliderDelay = it.roundToInt().coerceIn(0, 30)
                                onImmersiveDelayChange(sliderDelay)
                            },
                            onValueChangeFinished = {
                                markAdjust()
                                startToolbarTimer()
                                onImmersiveDelayCommit()
                            },
                            valueRange = 0f..30f,
                            steps = 29,
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                            ),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("不自动", color = Mist, style = MaterialTheme.typography.labelSmall)
                            Text("30 秒", color = Mist, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        Row(Modifier.fillMaxSize()) {
            if (showSideExit) {
                Box(
                    Modifier
                        .width(24.dp)
                        .fillMaxHeight()
                        .clickable(onClick = onExit)
                )
            }
            LyricsView(
                lyrics = lyrics,
                positionMs = positionMs,
                showTranslation = showTranslation,
                showTransliteration = showTransliteration,
                scale = scale,
                highlightScale = highlightScale,
                accent = accent,
                scrollAnchor = lyricAnchor,
                offsetMs = lyricOffsetMs,
                userScrollEnabled = true,
                lineClickEnabled = lineClickEnabled,
                onSeek = { onSeek(it); onTouch(); startToolbarTimer() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            if (showSideExit) {
                Box(
                    Modifier
                        .width(24.dp)
                        .fillMaxHeight()
                        .clickable(onClick = onExit)
                )
            }
        }
    }
}

private suspend fun scrollLyricsToAnchor(
    state: LazyListState,
    index: Int,
    anchor: Float,
    animate: Boolean,
) {
    val viewport = state.layoutInfo.viewportSize.height
    if (viewport <= 0) return
    val targetTop = (viewport * anchor.coerceIn(0f, 0.46f)).toInt()
    val visible = state.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
    if (visible != null) {
        val delta = visible.offset - targetTop
        if (delta == 0) return
        if (animate) {
            state.animateScrollBy(
                value = delta.toFloat(),
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            )
        } else {
            state.scrollBy(delta.toFloat())
        }
    } else {
        // 目标行不在可视区时用一次单段滚动，避免“先到顶再退回”
        if (animate) {
            state.animateScrollToItem(index, -targetTop)
        } else {
            state.scrollToItem(index, -targetTop)
        }
    }
}

@Composable
fun LyricsView(
    lyrics: List<LyricLine>,
    positionMs: Long,
    showTranslation: Boolean,
    showTransliteration: Boolean,
    scale: Float,
    highlightScale: Float,
    accent: Color,
    scrollAnchor: Float,
    offsetMs: Int,
    userScrollEnabled: Boolean,
    lineClickEnabled: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (lyrics.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "暂无歌词\n如果这是纯音乐，就安静地听吧",
                style = MaterialTheme.typography.bodyMedium,
                color = Mist,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
            )
        }
        return
    }
    val effectivePosition = (positionMs + offsetMs).coerceAtLeast(0L)
    val activeIndex = activeLyricIndex(lyrics, effectivePosition)
    val listState = rememberLazyListState()
    var selectedLyricTime by remember { mutableStateOf<Long?>(null) }
    val isListDragged by listState.interactionSource.collectIsDraggedAsState()
    var manualInteractionAt by remember { mutableLongStateOf(0L) }
    var anchorInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(lyrics) { selectedLyricTime = null }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start ||
                interaction is DragInteraction.Stop ||
                interaction is DragInteraction.Cancel
            ) {
                manualInteractionAt = System.currentTimeMillis()
            }
        }
    }
    // 拖动“位置”滑块时立即跟随，不能等松手
    LaunchedEffect(scrollAnchor) {
        if (anchorInitialized) {
            manualInteractionAt = System.currentTimeMillis()
        } else {
            anchorInitialized = true
        }
        snapshotFlow { listState.layoutInfo.viewportSize.height }.first { it > 0 }
        scrollLyricsToAnchor(
            state = listState,
            index = activeIndex.coerceAtLeast(0) + 1,
            anchor = scrollAnchor,
            animate = false,
        )
    }
    // 用户拖动歌词/调整位置后先不跟随；3 秒没有新拖动再缓动到当前行
    LaunchedEffect(activeIndex, lyrics.size, scale, isListDragged, manualInteractionAt) {
        delay(80)
        if (isListDragged) return@LaunchedEffect
        val idle = System.currentTimeMillis() - manualInteractionAt
        if (manualInteractionAt > 0L && idle < 3_000L) {
            delay(3_000L - idle)
        }
        if (isListDragged) return@LaunchedEffect
        scrollLyricsToAnchor(
            state = listState,
            index = activeIndex.coerceAtLeast(0) + 1,
            anchor = scrollAnchor,
            animate = true,
        )
    }
    BoxWithConstraints(modifier = modifier) {
        // 顶部留出可滚动空间，保证高亮行位置在 0–46% 都有实际效果
        val topPadding = (maxHeight * 0.46f).coerceAtLeast(80.dp)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            userScrollEnabled = userScrollEnabled,
        ) {
            item(key = "top-spacer") {
                Spacer(Modifier.height(topPadding))
            }
        itemsIndexed(lyrics) { index, line ->
            val active = index == activeIndex
            val past = index < activeIndex
            val olderPast = index < activeIndex - 1
            val color by animateColorAsState(
                targetValue = when {
                    active -> accent
                    olderPast -> Mist.copy(alpha = 0.16f)
                    past -> Mist.copy(alpha = 0.34f)
                    else -> Mist.copy(alpha = 0.68f)
                },
                label = "lyric-color",
            )
            val targetSize = when {
                active -> 15f + 10f * highlightScale
                olderPast -> 12f
                past -> 13f
                else -> 15f
            }
            val animatedSize by animateFloatAsState(
                targetValue = targetSize,
                animationSpec = tween(300, easing = FastOutSlowInEasing),
                label = "lyric-font-size",
            )
            val lift by animateDpAsState(
                targetValue = if (active) (-7f * highlightScale).dp else 0.dp,
                animationSpec = spring(dampingRatio = 0.5f, stiffness = 300f),
                label = "lyric-lift",
            )
            val selected = lineClickEnabled && selectedLyricTime == line.timeMs
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationY = lift.toPx() }
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) Color.White.copy(alpha = 0.09f) else Color.Transparent)
                    .border(
                        width = 1.dp,
                        color = if (selected) Color.White.copy(alpha = 0.18f) else Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .then(
                        if (lineClickEnabled) {
                            Modifier.clickable { selectedLyricTime = line.timeMs }
                        } else Modifier
                    )
                    .padding(horizontal = 24.dp, vertical = 2.dp),
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = if (selected) 34.dp else 0.dp),
            ) {
                val nextTime = lyrics.getOrNull(index + 1)?.timeMs ?: (line.timeMs + 3_000L)
                val rawProgress = if (active && nextTime > line.timeMs) {
                    ((effectivePosition - line.timeMs).toFloat() / (nextTime - line.timeMs).toFloat())
                        .coerceIn(0f, 1f)
                } else 0f
                // 位置每 500ms 才更新一次；用线性动画补间，逐字填充不会一顿一顿
                val smoothProgress by animateFloatAsState(
                    targetValue = rawProgress,
                    animationSpec = tween(durationMillis = 560, easing = LinearEasing),
                    label = "lyric-char-progress",
                )
                val fillPosition = smoothProgress * line.text.length
                val text = if (active) {
                    buildAnnotatedString {
                        line.text.forEachIndexed { charIndex, char ->
                            val local = (fillPosition - charIndex).coerceIn(0f, 1f)
                            withStyle(
                                SpanStyle(
                                    color = lerp(
                                        Snow.copy(alpha = 0.55f),
                                        accent,
                                        local,
                                    )
                                )
                            ) { append(char) }
                        }
                    }
                } else {
                    AnnotatedString(line.text)
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = (animatedSize * scale).sp,
                        // 固定行高，字号连续变化时不会让整行高度瞬间跳动
                        lineHeight = (30f * scale).sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = color,
                    softWrap = true,
                    maxLines = Int.MAX_VALUE,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth(),
                )
                if (!past && showTranslation && !line.translation.isNullOrBlank()) {
                    Text(
                        text = line.translation,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = (12f * scale).sp,
                            lineHeight = (19f * scale).sp,
                        ),
                        color = if (active) accent.copy(alpha = 0.85f) else Mist.copy(alpha = 0.45f),
                        softWrap = true,
                        maxLines = Int.MAX_VALUE,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                    )
                }
                if (!past && showTransliteration && !line.transliteration.isNullOrBlank()) {
                    Text(
                        text = line.transliteration,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = (12f * scale).sp,
                            lineHeight = (19f * scale).sp,
                        ),
                        color = if (active) Lilac.copy(alpha = 0.85f) else Mist.copy(alpha = 0.4f),
                        softWrap = true,
                        maxLines = Int.MAX_VALUE,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                    )
                }
            }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 4.dp)
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f))
                            .border(1.dp, accent.copy(alpha = 0.4f), CircleShape)
                            .clickable {
                                selectedLyricTime = null
                                onSeek((line.timeMs - offsetMs).coerceAtLeast(0L))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "跳转到这句歌词",
                            tint = accent,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun SeekBar(
    positionMs: Long,
    durationMs: Long,
    songId: Long,
    compact: Boolean = false,
    accentColor: Color = Sky,
    cacheProgress: Float = 0f,
    onSeek: (Long) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SlimSeekBar(
            positionMs = positionMs,
            durationMs = durationMs,
            onSeek = onSeek,
            activeColor = accentColor,
            cacheProgress = cacheProgress,
            modifier = Modifier.height(if (compact) 18.dp else 22.dp),
        )
        if (!compact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDuration(positionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Mist,
                )
                Text(
                    text = formatDuration(durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Mist,
                )
            }
        }
    }
}

@Composable
private fun TransportControls(
    state: PlayerUiState,
    compact: Boolean = false,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        androidx.compose.material3.IconButton(
            onClick = onPrevious,
            modifier = Modifier.size(if (compact) 42.dp else 54.dp),
        ) {
            Icon(
                Icons.Rounded.SkipPrevious,
                contentDescription = "上一首",
                tint = Snow,
                modifier = Modifier.size(if (compact) 26.dp else 34.dp),
            )
        }
        Box(
            modifier = Modifier
                .size(if (compact) 56.dp else 76.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Sky, Mint)))
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (state.isPlaying) "暂停" else "播放",
                tint = Ink,
                modifier = Modifier.size(if (compact) 30.dp else 40.dp),
            )
        }
        androidx.compose.material3.IconButton(
            onClick = onNext,
            modifier = Modifier.size(if (compact) 42.dp else 54.dp),
        ) {
            Icon(
                Icons.Rounded.SkipNext,
                contentDescription = "下一首",
                tint = Snow,
                modifier = Modifier.size(if (compact) 26.dp else 34.dp),
            )
        }
    }
}

@Composable
private fun PlayerActions(
    state: PlayerUiState,
    commentsTotal: Int,
    isLiked: Boolean,
    compact: Boolean,
    onOpenQueue: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onSetShuffle: (Boolean) -> Unit,
    onSetRepeatMode: (Int) -> Unit,
) {
    val random = state.shuffle
    val single = !state.shuffle && state.repeatMode == Player.REPEAT_MODE_ONE
    val modeLabel = when {
        random -> "随机"
        single -> "单曲"
        else -> "列表"
    }
    val modeIcon = when {
        random -> Icons.Rounded.Shuffle
        single -> Icons.Rounded.RepeatOne
        else -> Icons.Rounded.Repeat
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerAction(
            icon = Icons.Rounded.QueueMusic,
            label = "列表",
            tint = Sky,
            compact = compact,
            onClick = onOpenQueue,
        )
        PlayerAction(
            icon = Icons.Rounded.Favorite,
            label = if (isLiked) "已喜欢" else "喜欢",
            tint = if (isLiked) Peach else Mist,
            compact = compact,
            onClick = onToggleLike,
        )
        PlayerAction(
            icon = Icons.Rounded.ChatBubbleOutline,
            label = "评论",
            badge = formatCommentCount(commentsTotal),
            tint = Mist,
            compact = compact,
            onClick = onOpenComments,
        )
        PlayerAction(
            icon = modeIcon,
            label = modeLabel,
            tint = if (random || single) Mint else Mist,
            compact = compact,
            onClick = {
                when {
                    random -> {
                        onSetShuffle(false)
                        onSetRepeatMode(Player.REPEAT_MODE_ALL)
                    }
                    single -> {
                        onSetShuffle(true)
                        onSetRepeatMode(Player.REPEAT_MODE_ALL)
                    }
                    else -> {
                        onSetShuffle(false)
                        onSetRepeatMode(Player.REPEAT_MODE_ONE)
                    }
                }
            },
        )
    }
}

@Composable
private fun PlayerAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    compact: Boolean,
    badge: String? = null,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = if (compact) 3.dp else 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(if (compact) 19.dp else 22.dp),
        )
        if (!badge.isNullOrBlank()) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = Mint,
                fontSize = if (compact) 8.sp else 9.sp,
                maxLines = 1,
            )
        } else if (!compact) {
            Spacer(Modifier.height(10.dp))
        }
        if (!compact) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Mist,
                maxLines = 1,
            )
        }
    }
}

private fun formatCommentCount(count: Int): String = when {
    count <= 0 -> ""
    count <= 999 -> count.toString()
    count < 100_000 -> "999+"
    else -> "${(count / 100_000) * 10}w+"
}

@Composable
private fun QueueSidePanel(
    queue: List<Song>,
    queueImport: QueueImportState,
    onClearQueue: () -> Unit,
    currentIndex: Int,
    onPlayIndex: (Int) -> Unit,
    onRemove: (Long) -> Unit,
    onPin: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var confirmClear by remember { mutableStateOf(false) }
    LaunchedEffect(currentIndex, queue.size) {
        if (currentIndex in queue.indices) listState.scrollToItem(currentIndex)
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Ink.copy(alpha = 0.62f))
            .clickable(onClick = onDismiss),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.46f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {}
                .padding(horizontal = 14.dp, vertical = 14.dp),
            color = Surface1,
            shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
        ) {
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "播放列表 ${queue.size}",
                            style = MaterialTheme.typography.titleLarge,
                            color = Snow,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.weight(1f))
                        if (queue.isNotEmpty()) {
                            TextButton(onClick = { confirmClear = true }) {
                                Text("清空", color = Peach, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "关闭播放列表", tint = Mist)
                        }
                    }
                    if (queueImport.active) {
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = {
                                if (queueImport.total <= 0) 0f
                                else (queueImport.loaded.toFloat() / queueImport.total).coerceIn(0f, 1f)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            color = Sky,
                            trackColor = Color.White.copy(alpha = 0.08f),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "正在整理歌单 ${queueImport.loaded}/${queueImport.total}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Mist,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    if (queue.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("播放列表是空的", color = Mist)
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            itemsIndexed(queue, key = { _, song -> song.id }) { index, song ->
                                val current = index == currentIndex
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (current) accentColorForQueue() else Color.Transparent)
                                        .animateContentSize()
                                        .clickable { onPlayIndex(index) }
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (current) "▶" else (index + 1).toString().padStart(2, '0'),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (current) Sky else Mist,
                                        modifier = Modifier.width(20.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = song.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (current) Sky else Snow,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = song.artists,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Mist,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(onClick = { onPin(song.id) }, modifier = Modifier.size(30.dp)) {
                                        Icon(
                                            Icons.Rounded.VerticalAlignTop,
                                            contentDescription = "置顶",
                                            tint = Mist,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    IconButton(onClick = { onRemove(song.id) }, modifier = Modifier.size(30.dp)) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "移除",
                                            tint = Peach,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (currentIndex in queue.indices) {
                    FloatingActionButton(
                        onClick = { scope.launch { listState.animateScrollToItem(currentIndex) } },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        containerColor = Sky,
                        contentColor = Ink,
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = "定位当前歌曲")
                    }
                }
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("清空播放列表") },
            text = { Text("会停止当前播放并清空整个播放列表，确定吗？") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearQueue()
                }) { Text("清空", color = Peach) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("取消", color = Mist) }
            },
            containerColor = Surface1,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueSheet(
    queue: List<Song>,
    queueImport: QueueImportState,
    onClearQueue: () -> Unit,
    currentIndex: Int,
    onPlayIndex: (Int) -> Unit,
    onRemove: (Long) -> Unit,
    onPin: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var confirmClear by remember { mutableStateOf(false) }
    LaunchedEffect(currentIndex, queue.size) {
        if (currentIndex in queue.indices) listState.scrollToItem(currentIndex)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Surface1,
        dragHandle = null,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = Sky,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "播放列表 ${queue.size}",
                        style = MaterialTheme.typography.titleLarge,
                        color = Snow,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.weight(1f))
                    if (queue.isNotEmpty()) {
                        TextButton(onClick = { confirmClear = true }) {
                            Text("清空", color = Peach, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text("下滑关闭", style = MaterialTheme.typography.labelSmall, color = Mist)
                }
                if (queueImport.active) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = {
                            if (queueImport.total <= 0) 0f
                            else (queueImport.loaded.toFloat() / queueImport.total).coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        color = Sky,
                        trackColor = Color.White.copy(alpha = 0.08f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "正在整理歌单 ${queueImport.loaded}/${queueImport.total}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Mist,
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (queue.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("播放列表是空的", color = Mist)
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        itemsIndexed(queue, key = { _, song -> song.id }) { index, song ->
                            val current = index == currentIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (current) accentColorForQueue() else Color.Transparent)
                                    .animateContentSize()
                                    .clickable { onPlayIndex(index) }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (current) {
                                    Icon(
                                        Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = Sky,
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else {
                                    Text(
                                        text = (index + 1).toString().padStart(2, '0'),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Mist,
                                        modifier = Modifier.width(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = song.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (current) Sky else Snow,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = song.artists,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Mist,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(onClick = { onPin(song.id) }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Rounded.VerticalAlignTop,
                                        contentDescription = "置顶",
                                        tint = Mist,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                                IconButton(onClick = { onRemove(song.id) }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "从播放列表移除",
                                        tint = Peach,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (currentIndex in queue.indices) {
                FloatingActionButton(
                    onClick = {
                        scope.launch { listState.animateScrollToItem(currentIndex) }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp),
                    containerColor = Sky,
                    contentColor = Ink,
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = "定位当前歌曲")
                }
            }
        }
        if (confirmClear) {
            AlertDialog(
                onDismissRequest = { confirmClear = false },
                title = { Text("清空播放列表") },
                text = { Text("会停止当前播放并清空整个播放列表，确定吗？") },
                confirmButton = {
                    TextButton(onClick = {
                        confirmClear = false
                        onClearQueue()
                    }) { Text("清空", color = Peach) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmClear = false }) { Text("取消", color = Mist) }
                },
                containerColor = Surface1,
            )
        }
    }
}

private fun accentColorForQueue(): Color = Sky.copy(alpha = 0.08f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsSheet(
    comments: List<Comment>,
    total: Int,
    loading: Boolean,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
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
                .fillMaxHeight(0.92f)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.ChatBubbleOutline,
                    contentDescription = null,
                    tint = Sky,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (total > 0) "评论 $total" else "评论",
                    style = MaterialTheme.typography.titleLarge,
                    color = Snow,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.weight(1f))
                Text("下滑关闭", style = MaterialTheme.typography.labelSmall, color = Mist)
            }
            Spacer(Modifier.height(10.dp))
            if (comments.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (loading) CircularProgressIndicator(color = Sky)
                    else Text("还没有评论", color = Mist)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    itemsIndexed(comments) { _, comment -> CommentRow(comment) }
                    if (hasMore || loading) {
                        item {
                            TextButton(
                                onClick = onLoadMore,
                                enabled = !loading,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                if (loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Sky,
                                    )
                                } else {
                                    Text("加载更多评论", color = Sky)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentRow(comment: Comment) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CoverImage(
            url = comment.avatarUrl,
            modifier = Modifier.size(34.dp),
            corner = 17.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = comment.user,
                    style = MaterialTheme.typography.labelMedium,
                    color = Sky,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Rounded.FavoriteBorder,
                    contentDescription = null,
                    tint = Mist.copy(alpha = 0.6f),
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = formatCount(comment.likedCount.toLong()),
                    style = MaterialTheme.typography.labelSmall,
                    color = Mist,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = comment.content,
                style = MaterialTheme.typography.bodySmall,
                color = Snow.copy(alpha = 0.9f),
                lineHeight = 20.sp,
            )
        }
    }
}

@Composable
private fun rememberCoverPalette(url: String): List<Color> {
    val context = LocalContext.current
    var palette by remember(url) { mutableStateOf(listOf(Sky)) }
    LaunchedEffect(url) {
        if (url.isBlank()) return@LaunchedEffect
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(96, 96)
            .allowHardware(false)
            .build()
        val result = runCatching { context.imageLoader.execute(request) }.getOrNull()
        val drawable = (result as? SuccessResult)?.drawable ?: return@LaunchedEffect
        val bitmap = runCatching { drawable.toBitmap(64, 64) }.getOrNull() ?: return@LaunchedEffect
        palette = extractCoverPalette(bitmap)
    }
    return palette
}

private fun extractCoverPalette(bitmap: Bitmap): List<Color> {
    if (bitmap.width <= 0 || bitmap.height <= 0) return listOf(Sky)
    val stepX = (bitmap.width / 48).coerceAtLeast(1)
    val stepY = (bitmap.height / 48).coerceAtLeast(1)
    val buckets = HashMap<Int, LongArray>()
    var y = 0
    while (y < bitmap.height) {
        var x = 0
        while (x < bitmap.width) {
            val pixel = bitmap.getPixel(x, y)
            val alpha = (pixel ushr 24) and 0xFF
            if (alpha >= 128) {
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                val lum = (r + g + b) / 3
                if (lum in 14..246) {
                    val key = ((r / 24) shl 8) or ((g / 24) shl 4) or (b / 24)
                    val bucket = buckets.getOrPut(key) { LongArray(4) }
                    bucket[0]++
                    bucket[1] += r.toLong()
                    bucket[2] += g.toLong()
                    bucket[3] += b.toLong()
                }
            }
            x += stepX
        }
        y += stepY
    }
    data class Candidate(val color: Color, val score: Float)
    val candidates = buckets.values.mapNotNull { bucket ->
        val count = bucket[0].coerceAtLeast(1)
        val r = bucket[1] / count
        val g = bucket[2] / count
        val b = bucket[3] / count
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val saturation = (max - min).toFloat() / 255f
        val luminance = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        if (luminance < 0.08f || luminance > 0.96f) return@mapNotNull null
        val score = bucket[0] * (0.6f + saturation * 2.0f)
        var color = Color(r.toInt(), g.toInt(), b.toInt())
        if (luminance < 0.42f) color = lerp(color, Color.White, 0.32f)
        Candidate(color, score)
    }.sortedByDescending { it.score }
    if (candidates.isEmpty()) return listOf(Sky)
    val picked = mutableListOf<Color>()
    for (candidate in candidates) {
        val distinct = picked.none { existing ->
            val dr = (existing.red - candidate.color.red) * 255f
            val dg = (existing.green - candidate.color.green) * 255f
            val db = (existing.blue - candidate.color.blue) * 255f
            kotlin.math.sqrt(dr * dr + dg * dg + db * db) > 46f
        }
        if (distinct) picked += candidate.color
        if (picked.size == 5) break
    }
    // 封面本身颜色很少时，用已经提取到的颜色做同色系深浅补足，仍不引入固定色
    val base = picked.firstOrNull() ?: Sky
    while (picked.size < 5) {
        val i = picked.size
        picked += when (i) {
            1 -> lerp(base, Color.White, 0.22f)
            2 -> lerp(base, Color.Black, 0.16f)
            3 -> lerp(base, Color.White, 0.38f)
            else -> lerp(base, Color.Black, 0.30f)
        }
    }
    return picked
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun activeLyricIndex(lyrics: List<LyricLine>, positionMs: Long): Int {
    if (lyrics.isEmpty()) return -1
    return lyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
}

private fun buildQualityLine(
    quality: String,
    actual: PlaybackQualityInfo?,
    timedOut: Boolean = false,
): String {
    if (actual == null) {
        return if (timedOut) "音质未知 · 当前为缓存/试听播放" else "音质确认中…"
    }
    return buildString {
        append(actual.actualLabel)
        if (actual.bitrateLabel.isNotBlank()) append(" · ").append(actual.bitrateLabel)
        if (actual.type.isNotBlank()) append(" · ").append(actual.type.uppercase())
        if (actual.trial) append(" · 试听")
    }
}
