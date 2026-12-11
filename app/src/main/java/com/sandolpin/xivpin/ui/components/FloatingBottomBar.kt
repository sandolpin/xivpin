package com.sandolpin.xivpin.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.IntOffset
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.roundToInt
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.sandolpin.xivpin.ui.theme.Xivpin

/** 一覧の上に浮かべている部品(ガラスのタブ)の高さ。一覧の先頭の余白に足して、先頭の作品が隠れないようにする。 */
val LocalTopOverlayInset = androidx.compose.runtime.compositionLocalOf { 0.dp }

/**
 * @param icon アイコンの描画。引数は、選択状態に応じて決まるアイコンの色
 *   (「NEW」のように、ベクター画像ではない独自のアイコンも置けるよう、描画ごと受け取る)
 */
data class BottomBarItem(
    val label: String,
    val icon: @Composable (tint: Color) -> Unit,
)

/** 下部バーの「NEW」アイコン。色つきの角丸の板に、抜き文字で NEW と入れる。 */
@Composable
fun NewIcon(tint: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(tint)
            .padding(horizontal = 3.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "NEW",
            color = Xivpin.colors.background,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 9.sp,
        )
    }
}

/**
 * 画面下に浮かぶ丸い形のナビゲーションバー(Kyant0 の LiquidBottomTabs と同じ考え方)。
 * 同じ幅の項目が並び、選ばれている項目の上に、カプセル形の「ガラスの印」が乗る。
 * - 項目をタップすると、印がその項目へ弾むように動く
 * - 印を指でつかんで左右にスライドでき、離したところの項目に切り替わる
 * - つかんでいる間は、バー全体が少し大きくなり、印はバーの上下にはみ出すほど大きくなって、ガラスのレンズになる
 *
 * 重なりの順(下から): ①バー本体(ぼかしたガラス) ②印 ③項目の絵と文字。
 * 項目を一番上に描くので、印のレンズが項目を屈折させて「2重に見える」ことがない。
 *
 * @param selectedIndex 選択中の項目。どれも選ばない画面では -1(印は消える)
 * @param backdrop 渡すと、バーの背後の画面を透かして、ぼかし・屈折させるガラス風になる(Liquid Glass)。
 *   null のときは、従来の白い(ダークでは濃い灰色の)バーと、色つきの印
 */
@Composable
fun FloatingBottomBar(
    items: List<BottomBarItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    /** ガラスに重ねる背景色の濃さ(0〜1) */
    glassAlpha: Float = 0.1f,
) {
    val count = items.size
    val view = LocalView.current
    val density = LocalDensity.current
    val tabWidthPx = with(density) { TabWidth.toPx() }
    val barPaddingPx = with(density) { BarPadding.toPx() }
    val accent = Xivpin.colors.accent
    val tint = Xivpin.colors.background

    var pressed by remember { mutableStateOf(false) }
    // 印の「行き先」(項目の番号。小数は項目の間)。指でつかんでいる間は指の位置、離したら最も近い項目
    var target by remember { mutableFloatStateOf(selectedIndex.coerceAtLeast(0).toFloat()) }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0 && !pressed) target = selectedIndex.toFloat()
    }
    // 行き先へ、バネで少し弾みながら追いかける(指に少し遅れてついてくる)
    val position by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "indicatorPosition",
    )
    // 0(離している)〜1(つかんでいる)
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "press",
    )
    val indicatorAlpha by animateFloatAsState(if (selectedIndex >= 0) 1f else 0f, label = "indicatorAlpha")

    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentSelected by rememberUpdatedState(selectedIndex)
    val nearest = position.roundToInt().coerceIn(0, (count - 1).coerceAtLeast(0))
    val glass = backdrop != null
    // 印のレンズが覗く「中身」。ぼかしたバーのガラスと、項目の絵・文字だけを記録する(画面の生の絵は含めない)
    val tabsBackdrop = rememberLayerBackdrop()

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = BarBottomMargin)
            .width(TabWidth * count + BarPadding * 2)
            .height(BarHeight)
            .pointerInput(count) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    pressed = true
                    // 触れた瞬間の振動
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    val max = (count - 1).toFloat()
                    fun toIndex(x: Float) = ((x - barPaddingPx) / tabWidthPx - 0.5f).coerceIn(0f, max)
                    var last = toIndex(down.position.x)
                    target = last
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val x = toIndex(change.position.x)
                        if (x.roundToInt() != last.roundToInt()) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        last = x
                        target = x
                        change.consume()
                    }
                    val index = last.roundToInt()
                    pressed = false
                    target = index.toFloat()
                    // 別の項目に切り替わるときは、少し強めの振動
                    if (index != currentSelected) {
                        view.performHapticFeedback(
                            if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS,
                        )
                    }
                    currentOnSelect(index)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // ① バー本体。つかむと、横に少し大きくなる
        // 拡大は graphicsLayer の拡大ではなく、実際の大きさを変えて行う
        // (graphicsLayer で拡大すると、ガラスに映る背景や文字まで大きく写ってしまう)
        val barScaleModifier = Modifier.requiredSize(
            width = TabWidth * count + BarPadding * 2 + 16.dp * press,
            height = BarHeight + 6.dp * press,
        )
        if (backdrop != null) {
            Box(
                modifier = barScaleModifier.drawBackdrop(
                    backdrop = backdrop,
                    shape = { CircleShape },
                    effects = {
                        vibrancy()
                        blur(8.dp.toPx())
                        lens(24.dp.toPx(), 24.dp.toPx())
                    },
                    // 文字が読めるよう、背景色を重ねる(完全な透明だと見づらい)
                    onDrawSurface = { drawRect(tint.copy(alpha = glassAlpha)) },
                ),
            )
        } else {
            Surface(
                modifier = barScaleModifier,
                shape = CircleShape,
                color = Xivpin.colors.card,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
            ) {}
        }

        // ② 印。つかむと、バーより大きく(上下にはみ出す)なり、ガラスのレンズになる
        val indicatorHeight = IndicatorHeight + (PressedIndicatorHeight - IndicatorHeight) * press
        val indicatorWidth = TabWidth + 8.dp * press
        val indicatorBase = Modifier
            .align(Alignment.CenterStart)
            .padding(start = BarPadding)
            .graphicsLayer {
                translationX = position * tabWidthPx - 4.dp.toPx() * press // 幅の増え分の半分、左へ
                alpha = indicatorAlpha
            }
            // 大きさは実際のサイズで変える(はみ出して見える)。中心は項目の中心のまま
            .requiredSize(indicatorWidth, indicatorHeight)
        // ③ 項目の絵と文字(バーの上に描く)
        TabsRow(items, selectedIndex, nearest, accent, currentOnSelect, Modifier.padding(horizontal = BarPadding), scale = 1f)

        // ④ 印のレンズが覗く中身(画面には出さず記録だけする)。
        //    レンズより一回り広く取るので、はみ出した部分にも中身がある。
        if (backdrop != null) {
            Box(
                modifier = Modifier
                    .requiredSize(
                        width = TabWidth * count + BarPadding * 2 + LensMargin * 2,
                        height = LensLayerHeight,
                    )
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { RectangleShape },
                        effects = {
                            vibrancy()
                            blur(8.dp.toPx())
                        },
                        onDrawSurface = { drawRect(tint.copy(alpha = glassAlpha)) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                TabsRow(items, selectedIndex, nearest, accent, currentOnSelect, Modifier, scale = 1f)
            }
        }

        // ⑤ 印。ふだんは平らな色つきのカプセル
        Box(
            modifier = indicatorBase
                .graphicsLayer { alpha = 1f - press }
                .background(accent.copy(alpha = if (glass) 0.16f else 0.18f), CircleShape),
        )
        // つかんでいる間は、ガラスのレンズ。④の中身だけを屈折させて映すので、画面の生の絵は透けない
        if (backdrop != null) {
            Box(
                modifier = indicatorBase
                    .graphicsLayer { alpha = press }
                    .drawBackdrop(
                        backdrop = tabsBackdrop,
                        shape = { CircleShape },
                        effects = { lens(10.dp.toPx() * press, 14.dp.toPx() * press) },
                        onDrawSurface = { drawRect(accent.copy(alpha = 0.08f)) },
                    ),
            )
        }
    }
}

@Composable
private fun TabsRow(
    items: List<BottomBarItem>,
    selectedIndex: Int,
    nearest: Int,
    accent: Color,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
    /** つかんでいる間の、絵と文字の拡大(各項目の中心を基準に拡大する) */
    scale: Float = 1f,
) {
    Row(modifier = modifier.height(IndicatorHeight)) {
        items.forEachIndexed { index, item ->
            val active = index == nearest && selectedIndex >= 0
            val color by animateColorAsState(
                targetValue = if (active) accent else Xivpin.colors.subText,
                label = "tabColor",
            )
            Column(
                modifier = Modifier
                    .width(TabWidth)
                    .fillMaxHeight()
                    .semantics {
                        contentDescription = item.label
                        role = Role.Tab
                        selected = index == selectedIndex
                        onClick { onSelect(index); true }
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                item.icon(color)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.label,
                    color = color,
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}

/** 項目1つの幅と、印の高さ。バーの高さは 印の高さ + 余白×2 = 64dp。 */
private val TabWidth = 88.dp
private val IndicatorHeight = 56.dp
private val BarPadding = 4.dp
private val BarHeight = 64.dp
private val LensMargin = 24.dp
private val LensLayerHeight = 100.dp
/** つかんでいる間の印の高さ(バーより高く、はみ出す)。 */
private val PressedIndicatorHeight = 78.dp
private val BarBottomMargin = 12.dp

/** バー本体の高さ(64dp)に、下の余白を足したもの。システムのナビゲーションバーは含まない。 */
val FloatingBottomBarHeight: Dp = 76.dp

/**
 * 一覧の contentPadding に使う。下に「浮いたバー+システムのナビゲーションバー」の分の余白を取り、
 * 一番下の作品がバーに隠れないようにする。
 */
@Composable
fun floatingBarContentPadding(): PaddingValues {
    val topInset = LocalTopOverlayInset.current
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return PaddingValues(
        start = 12.dp,
        end = 12.dp,
        top = 12.dp + topInset,
        bottom = FloatingBottomBarHeight + navigationBar + 12.dp,
    )
}
