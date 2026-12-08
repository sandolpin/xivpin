@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.sandolpin.xivpin.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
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
    sharedWork(workId, isNovel, scopedOrigin(origin, LocalScreenId.current))

/**
 * 【移動先】閲覧画面の1枚目に付ける。origin は開くときに渡された値(画面の印つき)をそのまま使う。
 */
@Composable
fun Modifier.workSharedElementTarget(workId: Long, isNovel: Boolean, scopedOrigin: String): Modifier =
    sharedWork(workId, isNovel, scopedOrigin)

@Composable
private fun Modifier.sharedWork(workId: Long, isNovel: Boolean, origin: String): Modifier {
    val transitionScope = LocalSharedTransitionScope.current ?: return this
    val visibilityScope = LocalNavAnimatedScope.current ?: return this
    val screenWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) {
        LocalConfiguration.current.screenWidthDp.dp.toPx()
    }
    return with(transitionScope) {
        val state = rememberSharedContentState(WorkSharedKey(workId, isNovel, origin))
        if (isNovel) {
            // 小説の表紙は形が違うので、角丸の指定はしない
            this@sharedWork.sharedElement(state, visibilityScope)
        } else {
            this@sharedWork.sharedElement(
                state,
                visibilityScope,
                clipInOverlayDuringTransition = WorkCornerClip(screenWidthPx),
            )
        }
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
        val maxRadius = with(density) { WorkCardRadius.toPx() }
        val t = ((screenWidthPx - bounds.width) / (screenWidthPx * 0.5f)).coerceIn(0f, 1f)
        val radius = maxRadius * t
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
