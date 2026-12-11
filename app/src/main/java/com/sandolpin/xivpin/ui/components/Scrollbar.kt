package com.sandolpin.xivpin.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sandolpin.xivpin.ui.theme.Xivpin

/**
 * 右端に出す、細いスクロールバー。見えている間にバーをつまんで上下に動かすと、高速でスクロールできる。
 * スクロールしている間だけ現れ、止まると少し待って消える。
 * 一覧の項目の高さがまちまちなので、位置は「何番目の項目まで来たか」からの見積もり。
 */
@Composable
fun Modifier.scrollbar(state: LazyListState): Modifier =
    scrollbarImpl(
        scrolling = state.isScrollInProgress,
        fraction = {
            val info = state.layoutInfo
            val visible = info.visibleItemsInfo
            val first = visible.firstOrNull()
            val total = info.totalItemsCount
            if (first == null || total == 0) {
                null
            } else {
                val offsetFraction = if (first.size > 0) (-first.offset).toFloat().coerceAtLeast(0f) / first.size else 0f
                ScrollPosition(first.index + offsetFraction, visible.size.toFloat(), total.toFloat())
            }
        },
        scrollToFraction = { f ->
            val info = state.layoutInfo
            val range = (info.totalItemsCount - info.visibleItemsInfo.size).coerceAtLeast(0)
            state.scrollToItem((f * range).roundToInt())
        },
    )

@Composable
fun Modifier.scrollbar(state: LazyStaggeredGridState): Modifier =
    scrollbarImpl(
        scrolling = state.isScrollInProgress,
        fraction = {
            val info = state.layoutInfo
            val visible = info.visibleItemsInfo
            val first = visible.minByOrNull { it.index }
            val total = info.totalItemsCount
            if (first == null || total == 0) {
                null
            } else {
                val h = first.size.height
                val offsetFraction = if (h > 0) (-first.offset.y).toFloat().coerceAtLeast(0f) / h else 0f
                ScrollPosition(first.index + offsetFraction, visible.size.toFloat(), total.toFloat())
            }
        },
        scrollToFraction = { f ->
            val info = state.layoutInfo
            val range = (info.totalItemsCount - info.visibleItemsInfo.size).coerceAtLeast(0)
            state.scrollToItem((f * range).roundToInt())
        },
    )

private class ScrollPosition(val firstIndex: Float, val visibleCount: Float, val totalCount: Float)

@Composable
private fun Modifier.scrollbarImpl(
    scrolling: Boolean,
    fraction: () -> ScrollPosition?,
    scrollToFraction: suspend (Float) -> Unit,
): Modifier {
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (scrolling || dragging) 1f else 0f,
        // 止まってから少し待って、ゆっくり消える
        animationSpec = if (scrolling || dragging) tween(120) else tween(durationMillis = 400, delayMillis = 800),
        label = "scrollbarAlpha",
    )
    val color = Xivpin.colors.onBackground
    val currentAlpha by rememberUpdatedState(alpha)
    val currentFraction by rememberUpdatedState(fraction)
    val currentScroll by rememberUpdatedState(scrollToFraction)

    // 右端のバーをつかんで上下に動かすと、その位置まで一気にスクロールする(高速スクロール)
    val drag = Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            // バーが見えているときだけ、つかめる
            if (currentAlpha < 0.3f) return@awaitEachGesture
            val pos = currentFraction() ?: return@awaitEachGesture
            if (pos.totalCount <= pos.visibleCount) return@awaitEachGesture
            val viewport = size.height.toFloat()
            val thumb = (viewport * pos.visibleCount / pos.totalCount).coerceIn(36.dp.toPx(), viewport)
            val range = (pos.totalCount - pos.visibleCount).coerceAtLeast(1f)
            val top = (viewport - thumb) * (pos.firstIndex / range).coerceIn(0f, 1f)
            val grab = 28.dp.toPx()
            val slop = 12.dp.toPx()
            if (down.position.x < size.width - grab) return@awaitEachGesture
            if (down.position.y < top - slop || down.position.y > top + thumb + slop) return@awaitEachGesture

            down.consume()
            dragging = true
            val grabOffset = (down.position.y - top).coerceIn(0f, thumb)
            val travel = (viewport - thumb).coerceAtLeast(1f)
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                change.consume()
                if (!change.pressed) break
                val f = ((change.position.y - grabOffset) / travel).coerceIn(0f, 1f)
                scope.launch { currentScroll(f) }
            }
            dragging = false
        }
    }

    return this.then(drag).drawWithContent {
        drawContent()
        if (alpha <= 0.01f) return@drawWithContent
        val pos = fraction() ?: return@drawWithContent
        if (pos.totalCount <= pos.visibleCount) return@drawWithContent

        val viewport = size.height
        val minThumb = 36.dp.toPx()
        val thumb = (viewport * pos.visibleCount / pos.totalCount).coerceIn(minThumb, viewport)
        val range = (pos.totalCount - pos.visibleCount).coerceAtLeast(1f)
        val progress = (pos.firstIndex / range).coerceIn(0f, 1f)
        val top = (viewport - thumb) * progress
        // つかんでいる間は、太く見せる
        val width = if (dragging) 8.dp.toPx() else 4.dp.toPx()
        drawRoundRect(
            color = Color(color.red, color.green, color.blue, alpha = 0.45f * alpha),
            topLeft = Offset(size.width - width - 2.dp.toPx(), top),
            size = Size(width, thumb),
            cornerRadius = CornerRadius(width / 2),
        )
    }
}
