package moe.susil.sonora.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import moe.susil.sonora.R

internal val PlaylistScrollbarWidth = 22.dp

/** A visible position indicator for a lazy list, with tap and drag to seek. */
@Composable
internal fun PlaylistScrollbar(
    state: LazyListState,
    color: Color,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val scrollable by remember(state) { derivedStateOf { state.canScrollBackward || state.canScrollForward } }
    if (!scrollable) return

    val label = stringResource(R.string.playlist_scroll_position)
    var dragFraction by remember(state) { mutableStateOf<Float?>(null) }
    val metrics by remember(state) { derivedStateOf { state.scrollMetrics() } }
    val accessibleProgress by remember(state) { derivedStateOf { (metrics.position * 100).roundToInt() } }
    val thumbMinimum = 28.dp

    Canvas(
        modifier
            .width(PlaylistScrollbarWidth)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(accessibleProgress / 100f, 0f..1f)
                setProgress { progress ->
                    state.seekPlaylist(progress, metrics)
                    true
                }
            }
            .pointerInput(state) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val height = size.height.toFloat()
                    val thumb = (height * metrics.visibleFraction).coerceIn(thumbMinimum.toPx().coerceAtMost(height), height)
                    val travel = height - thumb
                    if (travel <= 0f) return@awaitEachGesture
                    val top = metrics.position * travel
                    val grabOffset = (down.position.y - top).takeIf { it in 0f..thumb } ?: thumb / 2f

                    fun seek(y: Float) {
                        val fraction = ((y - grabOffset) / travel).coerceIn(0f, 1f)
                        dragFraction = fraction
                        state.seekPlaylist(fraction, metrics)
                    }

                    down.consume()
                    try {
                        // Grabbing the thumb should not move the list until the finger moves.
                        if (down.position.y - top !in 0f..thumb) seek(down.position.y)
                        else dragFraction = metrics.position
                        do {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed || !change.pressed) break
                            if (change.position.y != change.previousPosition.y) seek(change.position.y)
                            change.consume()
                        } while (true)
                    } finally {
                        dragFraction = null
                    }
                }
            },
    ) {
        val thumb = (size.height * metrics.visibleFraction)
            .coerceIn(thumbMinimum.toPx().coerceAtMost(size.height), size.height)
        val width = if (dragFraction == null) 3.dp.toPx() else 5.dp.toPx()
        val x = (size.width - width) / 2f
        val radius = CornerRadius(width / 2f)
        drawRoundRect(color.copy(alpha = 0.13f), Offset(x, 0f), Size(width, size.height), radius)
        val top = (dragFraction ?: metrics.position) * (size.height - thumb)
        drawRoundRect(
            color = if (dragFraction == null) color.copy(alpha = 0.62f) else accent,
            topLeft = Offset(x, top),
            size = Size(width, thumb),
            cornerRadius = radius,
        )
    }
}

private data class PlaylistScrollMetrics(val position: Float, val visibleFraction: Float, val averageSize: Float)

private fun LazyListState.scrollMetrics(): PlaylistScrollMetrics {
    val layout = layoutInfo
    val total = layout.totalItemsCount.coerceAtLeast(1)
    val first = firstVisibleItemIndex
    var measured = 0
    var measuredSize = 0L
    var firstSize = 0
    for (item in layout.visibleItemsInfo) {
        // Ignore the pinned Tracks bar when its natural position is above the viewport.
        if (item.index < first || item.size <= 0) continue
        measured++
        measuredSize += item.size
        if (item.index == first) firstSize = item.size
    }
    val average = if (measured > 0) measuredSize.toFloat() / measured else 1f
    val viewport = layout.viewportEndOffset - layout.viewportStartOffset - layout.afterContentPadding
    val visible = (viewport / average).coerceIn(1f, total.toFloat())
    val itemSize = if (firstSize > 0) firstSize.toFloat() else average
    val progress = when {
        !canScrollBackward -> 0f
        !canScrollForward -> 1f
        else -> ((first + firstVisibleItemScrollOffset / itemSize) / (total - visible).coerceAtLeast(1f))
            .coerceIn(0f, 1f)
    }
    return PlaylistScrollMetrics(progress, visible / total, average)
}

private fun LazyListState.seekPlaylist(fraction: Float, metrics: PlaylistScrollMetrics) {
    val count = layoutInfo.totalItemsCount
    if (count == 0) return
    val position = fraction.coerceIn(0f, 1f)
    if (position == 1f) {
        requestScrollToItem(count - 1)
        return
    }
    val target = position * (count * (1f - metrics.visibleFraction))
    val index = target.toInt().coerceIn(0, count - 1)
    val size = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.size?.toFloat() ?: metrics.averageSize
    requestScrollToItem(index, ((target - index) * size).roundToInt())
}
