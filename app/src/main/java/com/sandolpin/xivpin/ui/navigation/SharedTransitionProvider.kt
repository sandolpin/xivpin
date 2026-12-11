@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.sandolpin.xivpin.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/**
 * 共有要素アニメーション(一覧のカード ⇔ 閲覧画面)の土台。
 *
 * 仕組み: 共有要素アニメーションには「SharedTransitionScope(アプリ全体を包む枠)」と
 * 「AnimatedVisibilityScope(いま遷移中の画面ごとの枠)」の2つが必要。
 * 各画面の奥深くにあるカードまでこれらを引数で渡すのは大変なので、CompositionLocalで配る。
 */
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalNavAnimatedScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** アプリ最上位を包む。NavHostはこの内側に置く。 */
@Composable
fun SharedTransitionProvider(content: @Composable () -> Unit) {
    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            content()
        }
    }
}

/**
 * 「同じ作品」を一覧側と閲覧画面側で結びつけるキー。
 * 作品IDに加えて「どの画面から開いたか(origin)」を含める。
 * ホームと新着に同じ作品が出ていても、開いた側のカードだけが動くようにするため。
 */
data class WorkSharedKey(
    val workId: Long,
    val isNovel: Boolean,
    val origin: String,
)

/**
 * いま組み立てている画面(NavHostの画面1つ)を区別する印。画面ごとに違う値になる。
 * 共有要素のキーに混ぜて、「開いた画面のサムネイルだけ」が移動先とつながるようにする。
 * (混ぜないと、開いた先の画面に同じ作品の別のサムネイルがあるとき、そちらに吸い込まれてしまう)
 */
val LocalScreenId = staticCompositionLocalOf<String?> { null }

/** 開いた元の画面名(origin)に、画面の印を足す。開くとき(NavController側)と、サムネイル側で同じ式を使う。 */
fun scopedOrigin(origin: String, screenId: String?): String =
    if (screenId == null) origin else "$origin@$screenId"

/**
 * 【移動元】一覧のサムネイルなどに付ける。遷移時に、開いた先の画像と位置・大きさが滑らかにつながる。
 * 共有要素の枠が無い場所(プレビューなど)では、何もしない。
 */
@Composable
fun Modifier.workSharedElement(workId: Long, isNovel: Boolean, origin: String): Modifier =
    sharedWork(workId, isNovel, scopedOrigin(origin, LocalScreenId.current), isTarget = false)

/**
 * 【移動先】閲覧画面の1枚目に付ける。origin は開くときに渡された値(画面の印つき)をそのまま使う。
 */
@Composable
fun Modifier.workSharedElementTarget(workId: Long, isNovel: Boolean, scopedOrigin: String): Modifier =
    sharedWork(workId, isNovel, scopedOrigin, isTarget = true)

/** 閉じる動きの共有要素の動き。「跳ねる」のときの閉じる動きだけ、速さの変化つきの短い動きにする。 */
@Composable
private fun rememberWorkBounds(isTarget: Boolean, visibilityScope: AnimatedVisibilityScope): BoundsTransform {
    val bounce = com.sandolpin.xivpin.ui.components.rememberBounceEnabled()
    return BoundsTransform { _, _ ->
        // 閉じる動き = 一覧側は「現れる」(Visibleへ)、閲覧画面側は「消える」(Visible以外へ)
        val visibleNext = visibilityScope.transition.targetState == androidx.compose.animation.EnterExitState.Visible
        val closing = if (isTarget) !visibleNext else visibleNext
        if (bounce && closing) {
            // 機械的にならないよう、バネの動きにする。減衰を強めにして、行き過ぎるのは1回だけ(小さく)にする
            spring<Rect>(
                dampingRatio = 0.72f,
                stiffness = 170f,
                visibilityThreshold = Rect.VisibilityThreshold,
            )
        } else {
            spring<Rect>(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow, visibilityThreshold = Rect.VisibilityThreshold)
        }
    }
}

@Composable
private fun Modifier.sharedWork(workId: Long, isNovel: Boolean, origin: String, isTarget: Boolean): Modifier {
    // 横スワイプで隣のページが作られているとき、そのページは共有要素にしない(2枚のカードが同時に戻る動きになるため)
    if (isTarget && !LocalSharedTargetEnabled.current) return this
    val transitionScope = LocalSharedTransitionScope.current ?: return this
    val visibilityScope = LocalNavAnimatedScope.current ?: return this
    val screenWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) {
        LocalConfiguration.current.screenWidthDp.dp.toPx()
    }
    val bounce = com.sandolpin.xivpin.ui.components.rememberBounceEnabled()
    val bounds = rememberWorkBounds(isTarget, visibilityScope)
    return with(transitionScope) {
        val state = rememberSharedContentState(WorkSharedKey(workId, isNovel, origin))
        // 閲覧画面側(移動先)には、カードの箱の移動先も付ける。画像より外側にして、画像を包む。
        // 箱自身は何も描かない(動く箱は一覧側が描く)。
        val withBox = if (isTarget && bounce) {
            this@sharedWork.sharedBounds(
                rememberSharedContentState(WorkBoxKey(WorkSharedKey(workId, isNovel, origin))),
                visibilityScope,
                enter = androidx.compose.animation.EnterTransition.None,
                exit = androidx.compose.animation.ExitTransition.None,
                boundsTransform = bounds,
                renderInOverlayDuringTransition = false,
            )
        } else {
            this@sharedWork
        }
        if (isNovel) {
            // 小説の表紙は形が違うので、角丸の指定はしない
            withBox.sharedElement(
                state,
                visibilityScope,
                boundsTransform = bounds,
                clipInOverlayDuringTransition = NovelCoverClip,
            )
        } else {
            withBox.sharedElement(
                state,
                visibilityScope,
                boundsTransform = bounds,
                clipInOverlayDuringTransition = WorkCornerClip(screenWidthPx),
            )
        }
    }
}

/** カードの箱(背景)の共有要素のキー。画像のキーを包んだもの。 */
data class WorkBoxKey(val image: WorkSharedKey)

/**
 * 【移動元】一覧のカードの箱(背景)に付ける。「跳ねる」のときだけ働く。
 * 作品を閉じるとき、画像と同じ動きで、箱も閲覧画面の画像の位置から、カードの位置へ動く。
 * 画像より奥に描かれ、行き過ぎて戻る動きも画像と同じになる。
 */
@Composable
fun Modifier.workBoxShared(workId: Long, isNovel: Boolean, origin: String): Modifier {
    if (!com.sandolpin.xivpin.ui.components.rememberBounceEnabled()) return this
    val transitionScope = LocalSharedTransitionScope.current ?: return this
    val visibilityScope = LocalNavAnimatedScope.current ?: return this
    // 一覧が「現れる」(閉じて戻る)とき・ふだんだけ、箱を共有要素にする。作品を開くときは付けない
    // (付けると、開くときにカードが画像の奥へ潜り込むように縮んで見えるため)
    if (visibilityScope.transition.targetState != androidx.compose.animation.EnterExitState.Visible) return this
    val bounds = rememberWorkBounds(isTarget = false, visibilityScope = visibilityScope)
    val scoped = scopedOrigin(origin, LocalScreenId.current)
    return with(transitionScope) {
        this@workBoxShared.sharedBounds(
            rememberSharedContentState(WorkBoxKey(WorkSharedKey(workId, isNovel, scoped))),
            visibilityScope,
            enter = androidx.compose.animation.EnterTransition.None,
            exit = androidx.compose.animation.ExitTransition.None,
            boundsTransform = bounds,
            // 中身は、閉じ終わったあとの幅のまま並べて、大きさだけ変える(動いている間に、タイトルの折り返しが変わらないように)
            resizeMode = SharedTransitionScope.ResizeMode.ScaleToBounds(
                androidx.compose.ui.layout.ContentScale.FillWidth,
                androidx.compose.ui.Alignment.TopStart,
            ),
            zIndexInOverlay = -1f,
            // 動いている間は、カードの下側を、いまの大きさで切る。下の部分(題名・ハートなど)が、閉じながら少しずつ現れる
            clipInOverlayDuringTransition = CardBoxClip,
        )
    }
}

/**
 * 共有要素が動いている間の、画像の角丸。
 * 画面いっぱいの幅のとき(閲覧画面)は角なし、一覧のカードの幅(画面の半分ほど)のときは一覧と同じ丸み、
 * その間は幅に比例して変える。こうすると、閉じながら少しずつ丸くなり、最後にいきなり丸くならない。
 * (動いている間の画像は、一覧のカードの外に描かれるため、カードの角丸が効かない)
 */
@OptIn(ExperimentalSharedTransitionApi::class)
private class WorkCornerClip(private val screenWidthPx: Float) : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path? {
        val maxRadiusPx = with(density) { WorkCardRadius.toPx() }
        val t = ((screenWidthPx - bounds.width) / (screenWidthPx * 0.5f)).coerceIn(0f, 1f)
        val radius = maxRadiusPx * t
        // 上の2つの角だけ丸くする(カードの下は白い帯が続くため)
        val top = CornerRadius(radius)
        return Path().apply {
            addRoundRect(RoundRect(bounds, top, top, CornerRadius.Zero, CornerRadius.Zero))
        }
    }
}

/** 一覧のカードの角の丸み(IllustCard の WorkCardCorner と同じ値)。 */
private val WorkCardRadius = 24.dp

/**
 * 画面が現れる・消えるときに、カードの小さな飾り(ハート・バッジ・下の帯)をフェードさせる。
 * 共有要素の画像だけが動いて、飾りが一瞬で出る・消えるのを防ぐ。
 */
@Composable
fun Modifier.cardChromeFade(): Modifier {
    val scope = LocalNavAnimatedScope.current ?: return this
    return with(scope) {
        this@cardChromeFade.animateEnterExit(
            enter = fadeIn(tween(CHROME_FADE_IN_MILLIS)),
            exit = fadeOut(tween(CHROME_FADE_OUT_MILLIS)),
        )
    }
}

/** 動いている間も切り抜かない(カードの箱の影が切れないようにする)。 */
@OptIn(ExperimentalSharedTransitionApi::class)
private object NoOverlayClip : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path? = null
}

/**
 * 動いているカードの箱の切り抜き。左右と上は影が切れない余白をとり、下だけを、いまの大きさで丸く切る。
 * カードの中身は閉じ終わったときの大きさで並べてあるので、大きさが小さい間は、下の部分は見えない。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
private object CardBoxClip : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path {
        val margin = with(density) { 48.dp.toPx() }
        val radius = CornerRadius(with(density) { WorkCardRadius.toPx() })
        return Path().apply {
            addRoundRect(
                RoundRect(
                    left = bounds.left - margin,
                    top = bounds.top - margin,
                    right = bounds.right + margin,
                    bottom = bounds.bottom,
                    topLeftCornerRadius = CornerRadius.Zero,
                    topRightCornerRadius = CornerRadius.Zero,
                    bottomRightCornerRadius = radius,
                    bottomLeftCornerRadius = radius,
                ),
            )
        }
    }
}

/** 動いている間も、小説の表紙の角丸(一覧・閲覧画面とも12dp)を保つ。 */
@OptIn(ExperimentalSharedTransitionApi::class)
private object NovelCoverClip : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path {
        val radius = CornerRadius(with(density) { 12.dp.toPx() })
        return Path().apply { addRoundRect(RoundRect(bounds, radius)) }
    }
}

/**
 * 共有要素が動いている間も、このバーを共有要素の手前に描く。
 * 動いている間のカードは最前面に描かれるので、そのままだとバーの手前に出てしまい、動き終わったときにバーの奥へ急に移る。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.aboveSharedElements(): Modifier {
    val scope = LocalSharedTransitionScope.current ?: return this
    return with(scope) { this@aboveSharedElements.renderInSharedTransitionScopeOverlay(zIndexInOverlay = 10f) }
}

private const val CHROME_FADE_IN_MILLIS = 350
private const val CHROME_FADE_OUT_MILLIS = 120

/** ユーザーのアバター用の共有要素のキー。 */
data class AvatarSharedKey(
    val userId: Long,
    val origin: String,
)

/** 【移動元】アバター画像に付ける。 */
@Composable
fun Modifier.avatarSharedElement(userId: Long, origin: String): Modifier =
    sharedAvatar(userId, scopedOrigin(origin, LocalScreenId.current))

/** 【移動先】ユーザー詳細のアバターに付ける。origin は開くときに渡された値(画面の印つき)。 */
@Composable
fun Modifier.avatarSharedElementTarget(userId: Long, scopedOrigin: String): Modifier =
    sharedAvatar(userId, scopedOrigin)

/** ユーザーアイコンには共有要素アニメーションを付けない(何もしない)。 */
@Composable
@Suppress("UNUSED_PARAMETER")
private fun Modifier.sharedAvatar(userId: Long, origin: String): Modifier = this




/** 閲覧画面のページが、共有要素アニメーションの移動先になれるか。横スワイプのページ送りで、いま表示中のページだけ true */
val LocalSharedTargetEnabled = androidx.compose.runtime.compositionLocalOf { true }
