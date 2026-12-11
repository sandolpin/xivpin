package com.sandolpin.xivpin.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.LongState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.pill
import androidx.graphics.shapes.star
import com.sandolpin.xivpin.ui.theme.Xivpin
import kotlin.math.floor

/**
 * 引っ張って更新する入れ物。更新中の印は、Material 3 Expressive の「ローディングインジケーター」と同じように、
 * いろいろな図形(丸み・星・ペンタゴン・ぷっくりした花形など)に形を変えながら回る。
 * (Material 3 Expressive 本体は、いまのCompose(BOM 2024.12)では使えないため、図形アニメーションを自前で作っている)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            ShapeRefreshIndicator(
                state = state,
                isRefreshing = isRefreshing,
                // 上にガラスのタブが浮いている画面では、その下に出す
                modifier = Modifier.align(Alignment.TopCenter).padding(top = LocalTopOverlayInset.current),
            )
        },
        content = content,
    )
}

private val IndicatorSize = 48.dp

/**
 * 引っ張って更新と同じ、図形が変わりながら回る読み込みの印(引っ張る操作なしで、ただ回り続ける)。
 * 全画面表示の読み込みなど、画面の真ん中に出す場所に使う。
 */
@Composable
fun ShapeLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = Xivpin.colors.accent,
    containerColor: Color = Xivpin.colors.background,
) {
    val morphs = remember { LoadingShapes.morphs }
    val clock = rememberLoadingClock(active = true)
    val path = remember { Path() }
    Box(
        modifier = modifier
            .size(IndicatorSize)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(28.dp)) {
            val cycle = loadingCycle(clock.longValue, morphs.size)
            val index = floor(cycle).toInt().coerceIn(0, morphs.size - 1)
            morphs[index].toComposePath((cycle - index).coerceIn(0f, 1f), size.minDimension, path)
            rotate(loadingSpin(clock.longValue)) { drawPath(path, color) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShapeRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier,
) {
    val morphs = remember { LoadingShapes.morphs }
    // 引っ張っている間も、更新中も、同じ時計で図形を変えながら回す(端末のアニメーション設定に左右されない)
    val clock = rememberLoadingClock(active = isRefreshing || state.distanceFraction > 0f)
    val color = Xivpin.colors.accent
    val containerColor = Xivpin.colors.background
    val path = remember { Path() }

    Box(
        modifier = modifier
            .size(IndicatorSize)
            .graphicsLayer {
                val fraction = state.distanceFraction
                // 引っ張った分だけ降りてくる(更新中は止まる)
                translationY = fraction.coerceAtMost(1.2f) * 80.dp.toPx() - size.height
                val s = fraction.coerceIn(0f, 1f)
                scaleX = s
                scaleY = s
                alpha = if (isRefreshing) 1f else s
            }
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(28.dp)) {
            val cycle = loadingCycle(clock.longValue, morphs.size)
            val index = floor(cycle).toInt().coerceIn(0, morphs.size - 1)
            morphs[index].toComposePath((cycle - index).coerceIn(0f, 1f), size.minDimension, path)
            rotate(loadingSpin(clock.longValue)) {
                drawPath(path, color)
            }
        }
    }
}

private const val MORPH_MILLIS = 650L
private const val SPIN_MILLIS = 2_400L

/**
 * 読み込み表示用の時計(経過ミリ秒)。フレームごとに進む。
 * rememberInfiniteTransition は、端末の「アニメーション無効」「省電力」の設定で止まってしまうため使わない。
 */
@Composable
private fun rememberLoadingClock(active: Boolean): LongState {
    val clock = remember { mutableLongStateOf(0L) }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        val start = withFrameNanos { it } - clock.longValue * 1_000_000L
        while (true) {
            withFrameNanos { clock.longValue = (it - start) / 1_000_000L }
        }
    }
    return clock
}

/** 0 〜 図形の数。整数部がいまの図形、小数部が次の図形への変形の進み具合。 */
private fun loadingCycle(millis: Long, count: Int): Float =
    (millis % (MORPH_MILLIS * count)).toFloat() / MORPH_MILLIS

private fun loadingSpin(millis: Long): Float = (millis % SPIN_MILLIS).toFloat() / SPIN_MILLIS * 360f

/** 変形の途中の形を、Composeの Path にする(androidx.graphics.shapes の公式サンプルと同じ作り方)。 */
private fun Morph.toComposePath(progress: Float, scale: Float, path: Path) {
    path.rewind()
    var first = true
    forEachCubic(progress) { c ->
        if (first) {
            path.moveTo(c.anchor0X * scale, c.anchor0Y * scale)
            first = false
        }
        path.cubicTo(
            c.control0X * scale, c.control0Y * scale,
            c.control1X * scale, c.control1Y * scale,
            c.anchor1X * scale, c.anchor1Y * scale,
        )
    }
    path.close()
}

/** 回りながら順に変わっていく図形。最後の図形から最初へも、つなげて繰り返す。 */
private object LoadingShapes {
    private val shapes: List<RoundedPolygon> by lazy {
        listOf(
            // ソフトバーストのようなギザギザの丸み
            RoundedPolygon.star(10, innerRadius = 0.72f, rounding = CornerRounding(0.2f), innerRounding = CornerRounding(0.2f)),
            // 9つのふくらみのクッキー形
            RoundedPolygon.star(9, innerRadius = 0.8f, rounding = CornerRounding(0.5f)),
            // 角を丸めたペンタゴン
            RoundedPolygon(5, rounding = CornerRounding(0.25f)),
            // ぷっくりした楕円(カプセル)
            RoundedPolygon.pill(width = 1.4f, height = 0.8f),
            // 太陽のような形
            RoundedPolygon.star(8, innerRadius = 0.82f, rounding = CornerRounding(0.15f)),
            // 4つのふくらみのクッキー形
            RoundedPolygon.star(4, innerRadius = 0.55f, rounding = CornerRounding(0.35f)),
        ).map { it.normalized() }
    }

    val morphs: List<Morph> by lazy {
        shapes.indices.map { i -> Morph(shapes[i], shapes[(i + 1) % shapes.size]) }
    }
}
