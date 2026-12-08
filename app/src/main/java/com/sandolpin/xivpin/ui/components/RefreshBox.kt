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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
        content = content,
    )
}

private val IndicatorSize = 48.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShapeRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier,
) {
    val morphs = remember { LoadingShapes.morphs }
    val transition = rememberInfiniteTransition(label = "refreshShape")
    // 0 → 図形の数。整数部が「いまの図形」、小数部が「次の図形への変形の進み具合」
    val cycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = morphs.size.toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 650 * morphs.size, easing = LinearEasing), RepeatMode.Restart),
        label = "cycle",
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 2_400, easing = LinearEasing), RepeatMode.Restart),
        label = "spin",
    )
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
            val index = floor(cycle).toInt().coerceIn(0, morphs.size - 1)
            val local = if (isRefreshing) cycle - index else (state.distanceFraction * 1.5f).coerceIn(0f, 1f)
            val morph = if (isRefreshing) morphs[index] else morphs[0]
            val rotation = if (isRefreshing) spin else state.distanceFraction * 270f
            val scale = size.minDimension
            morph.toComposePath(local.coerceIn(0f, 1f), scale, path)
            rotate(rotation) {
                drawPath(path, color)
            }
        }
    }
}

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
