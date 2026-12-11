package com.sandolpin.xivpin.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.filled.Lock
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.ui.theme.Xivpin

/**
 * この作品がいまブックマーク済みか。他の作品のハートが変わってもこのカードは再描画しないよう、
 * この作品の値だけを監視する。ハートを出す部品はこれを使う。
 */
@Composable
fun rememberIsBookmarked(item: WorkItem): State<Boolean> {
    val holder = LocalWorkState.current
    return remember(item.stableKey, item.isBookmarked, holder) {
        derivedStateOf { holder.overrides.value[item.stableKey] ?: item.isBookmarked }
    }
}

/**
 * ハートのボタン。状態は [LocalWorkState] から読むので、どの画面に置いても同じ作品なら同じ表示になる。
 *
 * @param overlay true: 画像の上に重ねる用(半透明の黒い丸の上に白いハート)
 * @param buttonSize ボタンの大きさ。小さい画像の上に置くときは小さくする
 */
@Composable
fun BookmarkButton(
    item: WorkItem,
    modifier: Modifier = Modifier,
    overlay: Boolean = true,
    buttonSize: Dp = 40.dp,
) {
    val holder = LocalWorkState.current
    val bookmarked by rememberIsBookmarked(item)

    val tint by animateColorAsState(
        targetValue = when {
            bookmarked -> Xivpin.colors.heart
            overlay -> Color.White
            else -> Xivpin.colors.subText
        },
        label = "bookmarkTint",
    )

    Box(
        modifier = modifier
            .size(buttonSize)
            .clip(CircleShape)
            .background(if (overlay) Color.Black.copy(alpha = 0.35f) else Color.Transparent)
            .bookmarkClickable(item),
        contentAlignment = Alignment.Center,
    ) {
        HeartWithLock(
            bookmarked = bookmarked,
            isPrivate = rememberIsPrivate(item).value,
            tint = tint,
            size = buttonSize * 0.55f,
            contentDescription = if (bookmarked) "ブックマークを解除" else "ブックマーク",
        )
    }
}

/**
 * ハートを押す・長押しする動き。タップでブックマークの切り替え(登録・解除のダイアログつき)、
 * 長押しでタグ保存・公開/非公開の吹き出しを開く。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.bookmarkClickable(item: WorkItem): Modifier {
    val holder = LocalWorkState.current
    val haptic = LocalHapticFeedback.current
    var bounds by remember { mutableStateOf(Rect.Zero) }
    return this
        .onGloballyPositioned { bounds = it.boundsInRoot() }
        .combinedClickable(
            role = Role.Button,
            onClick = { holder.onToggleBookmark(item) },
            onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                holder.onLongPressBookmark(item, bounds)
            },
        )
}

/** この作品を非公開でブックマークしているか(分かっている範囲で。分からないものは公開扱い)。 */
@Composable
fun rememberIsPrivate(item: WorkItem): State<Boolean> {
    val holder = LocalWorkState.current
    return remember(item.stableKey, holder) {
        derivedStateOf { item.stableKey in holder.privateKeys.value }
    }
}

/**
 * ハートの絵。ブックマーク済みで非公開のときは、右下に鍵のしるしをつける。
 * @param size ハート本体の大きさ
 */
@Composable
fun HeartWithLock(
    bookmarked: Boolean,
    isPrivate: Boolean,
    tint: Color,
    size: Dp,
    contentDescription: String?,
) {
    Box(Modifier.size(size)) {
        Icon(
            imageVector = if (bookmarked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.fillMaxSize(),
        )
        if (bookmarked && isPrivate) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = size * 0.18f, y = size * 0.18f)
                    .size(size * 0.55f)
                    .clip(CircleShape)
                    .background(Xivpin.colors.heart)
                    .border(1.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Lock, contentDescription = "非公開", tint = Color.White, modifier = Modifier.size(size * 0.32f))
            }
        }
    }
}

/**
 * カードの長押しの動き。呼び出し側が決めていなければ(履歴の選択モードなど以外は)、
 * ハートの長押しと同じ、タグ保存・公開/非公開の吹き出しを開く。
 */
@Composable
fun rememberCardLongClick(item: WorkItem, custom: (() -> Unit)?): () -> Unit {
    if (custom != null) return custom
    val holder = LocalWorkState.current
    val haptic = LocalHapticFeedback.current
    return {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val bounds = CardBounds.get(item.stableKey)
        // 吹き出しはカードの中央の点に向ける(大きなカードでも画面外に出ないように)
        if (bounds != null) {
            holder.onLongPressBookmark(item, Rect(bounds.center.x - 1f, bounds.center.y - 1f, bounds.center.x + 1f, bounds.center.y + 1f))
        }
    }
}
