package com.cloudisle.music.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.cloudisle.music.ui.theme.Sky

@Composable
fun SlimSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = Sky,
    cacheProgress: Float = 0f,
) {
    val max = durationMs.coerceAtLeast(1L).toFloat()
    var widthPx by remember { mutableStateOf(1) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(positionMs, dragging) {
        if (!dragging) dragValue = positionMs.toFloat()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(18.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(max, widthPx) {
                detectTapGestures { offset ->
                    val value = (offset.x / widthPx * max).coerceIn(0f, max)
                    dragValue = value
                    onSeek(value.toLong())
                }
            }
            .pointerInput(max, widthPx) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        dragValue = (offset.x / widthPx * max).coerceIn(0f, max)
                    },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        dragValue = (dragValue + amount / widthPx * max).coerceIn(0f, max)
                    },
                    onDragEnd = {
                        onSeek(dragValue.toLong())
                        dragging = false
                    },
                    onDragCancel = { dragging = false },
                )
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val trackHeight = 3.dp.toPx()
            val radius = 4.5.dp.toPx()
            drawRoundRect(
                color = Color.White.copy(alpha = 0.14f),
                topLeft = Offset(0f, cy - trackHeight / 2f),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f),
            )
            val raw = if (dragging) dragValue else positionMs.toFloat()
            val progress = raw.coerceIn(0f, max) / max
            val cached = cacheProgress.coerceIn(0f, 1f)
            if (cached > progress) {
                // 只画在当前进度到缓存进度之间，并且与主轨道同高。
                // 不能再画 6dp 高的底层轨道，否则灰色封面主色会露出一圈“黑边”。
                drawRoundRect(
                    color = activeColor.copy(alpha = 0.34f),
                    topLeft = Offset(size.width * progress, cy - trackHeight / 2f),
                    size = Size(size.width * (cached - progress), trackHeight),
                    cornerRadius = CornerRadius(trackHeight / 2f),
                )
            }
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(0f, cy - trackHeight / 2f),
                size = Size(size.width * progress, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f),
            )
            drawCircle(
                color = activeColor,
                radius = radius,
                center = Offset(
                    x = (size.width * progress).coerceIn(radius, size.width - radius),
                    y = cy,
                ),
            )
        }
    }
}
