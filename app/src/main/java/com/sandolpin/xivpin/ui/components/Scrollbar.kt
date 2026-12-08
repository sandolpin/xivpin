package com.sandolpin.xivpin.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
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
 * 右端に出す、細いスクロールバー(表示だけ。つまんで動かすことはできない)。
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
    )

private class ScrollPosition(val firstIndex: Float, val visibleCount: Float, val totalCount: Float)

@Composable
private fun Modifier.scrollbarImpl(scrolling: Boolean, fraction: () -> ScrollPosition?): Modifier {
    val alpha by animateFloatAsState(
        targetValue = if (scrolling) 1f else 0f,
        // 止まってから少し待って、ゆっくり消える
        animationSpec = if (scrolling) tween(120) else tween(durationMillis = 400, delayMillis = 800),
        label = "scrollbarAlpha",
    )
    val color = Xivpin.colors.onBackground
    return drawWithContent {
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
        val width = 4.dp.toPx()
        drawRoundRect(
            color = Color(color.red, color.green, color.blue, alpha = 0.45f * alpha),
            topLeft = Offset(size.width - width - 2.dp.toPx(), top),
            size = Size(width, thumb),
            cornerRadius = CornerRadius(width / 2),
        )
    }
}
