package com.sandolpin.xivpin.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp

/**
 * 親が左右に余白(inset)を取っていても、その余白を無視して画面の端から端まで広げる。
 * 作品一覧の中に、画面幅いっぱいの画像を置きたいとき(閲覧画面の先頭)に使う。
 */
fun Modifier.fullBleed(inset: Dp): Modifier = layout { measurable, constraints ->
    val extra = (inset.roundToPx() * 2).coerceAtLeast(0)
    val placeable = measurable.measure(
        constraints.copy(
            minWidth = constraints.minWidth + extra,
            maxWidth = constraints.maxWidth + extra,
        ),
    )
    layout(constraints.maxWidth, placeable.height) {
        placeable.place(-extra / 2, 0)
    }
}
