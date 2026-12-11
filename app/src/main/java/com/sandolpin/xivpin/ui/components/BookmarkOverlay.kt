package com.sandolpin.xivpin.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.ui.BookmarkOverlay
import com.sandolpin.xivpin.ui.theme.Xivpin
import kotlin.math.roundToInt

/**
 * ブックマークの吹き出し・ダイアログを、画面全体の上に重ねて出す(窓は作らず、同じ画面の中に描く)。
 * - Added: 登録したあとのダイアログ(お気に入り画面へ / 非公開で登録 / 関連作品)
 * - ConfirmRemove: 解除の確認
 * - TagEditor: ハート長押しの吹き出し(タグ保存 / 公開・非公開 / 削除)
 */
@Composable
fun BookmarkOverlayHost(
    overlay: BookmarkOverlay?,
    onDismiss: () -> Unit,
    onConfirmRemove: (WorkItem) -> Unit,
    onConfirmUnfollow: (userId: Long, serverValue: Boolean) -> Unit,
    onRequestRemove: (WorkItem) -> Unit,
    onChangeRestrict: (WorkItem) -> Unit,
    onSaveFromEditor: (WorkItem, Boolean, List<String>) -> Unit,
    onOpenBookmarkScreen: () -> Unit,
    onOpenWork: (WorkItem) -> Unit,
) {
    // 消えるときのアニメーション中も中身を保つため、最後の内容を覚えておく
    val last = remember { arrayOfNulls<BookmarkOverlay>(1) }
    if (overlay != null) last[0] = overlay
    val shown = overlay ?: last[0]

    AnimatedVisibility(
        visible = overlay != null,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(120)),
    ) {
        var origin by remember { mutableStateOf(Offset.Zero) }
        // 長押しのときは、対象のカードだけ暗くせず(くり抜いて)目立たせる
        val spotlight = (shown as? BookmarkOverlay.TagEditor)?.let { editor ->
            CardBounds.get(editor.item.stableKey)?.takeIf { it.contains(editor.anchor.center) }
        }
        val cornerPx = with(LocalDensity.current) { 20.dp.toPx() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { origin = it.positionInRoot() }
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawRect(Color.Black.copy(alpha = 0.45f))
                    if (spotlight != null) {
                        drawRoundRect(
                            color = Color.Black,
                            topLeft = Offset(spotlight.left - origin.x, spotlight.top - origin.y),
                            size = Size(spotlight.width, spotlight.height),
                            cornerRadius = CornerRadius(cornerPx),
                            blendMode = BlendMode.Clear,
                        )
                    }
                    drawContent()
                }
                .pointerInput(Unit) { detectTapGestures { onDismiss() } },
        ) {
            // 登録・解除・フォロー解除のカードは、画面の下側に、フェードしながら下から上がってくる
            val cardMotion = Modifier.animateEnterExit(
                enter = fadeIn(tween(200)) + slideInVertically(tween(260)) { it / 2 },
                exit = fadeOut(tween(140)) + slideOutVertically(tween(200)) { it / 2 },
            )
            when (shown) {
                is BookmarkOverlay.TagEditor -> TagEditorPopup(
                    state = shown,
                    origin = origin,
                    onSave = onSaveFromEditor,
                    onRemove = onRequestRemove,
                )

                is BookmarkOverlay.Added -> BottomCard(cardMotion) {
                    AddedContent(
                        state = shown,
                        onOpenBookmarkScreen = onOpenBookmarkScreen,
                        onChangeRestrict = { onChangeRestrict(shown.item) },
                        onOpenWork = onOpenWork,
                    )
                }

                is BookmarkOverlay.ConfirmRemove -> BottomCard(cardMotion) {
                    ConfirmRemoveContent(
                        item = shown.item,
                        onCancel = onDismiss,
                        onConfirm = { onConfirmRemove(shown.item) },
                    )
                }

                is BookmarkOverlay.ConfirmUnfollow -> BottomCard(cardMotion) {
                    ConfirmUnfollowContent(
                        state = shown,
                        onCancel = onDismiss,
                        onConfirm = { onConfirmUnfollow(shown.userId, shown.serverValue) },
                    )
                }

                null -> Unit
            }
        }
    }
}

/** 画面の下側に出す、角丸のカード。カードの中のタップで閉じないよう、タップは受け止める。 */
@Composable
private fun BottomCard(motion: Modifier, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = motion
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(Xivpin.colors.background)
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(16.dp),
        ) { content() }
    }
}

// ---- 登録したあと ----

@Composable
private fun AddedContent(
    state: BookmarkOverlay.Added,
    onOpenBookmarkScreen: () -> Unit,
    onChangeRestrict: () -> Unit,
    onOpenWork: (WorkItem) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ThumbWithBadge(state.item, badge = { HeartBadge(Xivpin.colors.heart) { Icon(Icons.Filled.Favorite, null, tint = Color.White, modifier = Modifier.size(14.dp)) } })
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (state.isPrivate) "お気に入りに非公開で登録しました" else "お気に入りに登録しました",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillOutlinedButton("お気に入り画面", onOpenBookmarkScreen, Modifier.weight(1f))
                PillOutlinedButton(
                    label = if (state.isPrivate) "公開に変更" else "非公開で登録",
                    onClick = onChangeRestrict,
                    modifier = Modifier.weight(1f),
                    leading = {
                        if (!state.isPrivate) {
                            Box(Modifier.size(20.dp).clip(CircleShape).background(Xivpin.colors.heart), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Lock, null, tint = Color.White, modifier = Modifier.size(12.dp))
                            }
                        }
                    },
                )
            }
        }
    }

    // 関連作品(小説では出さない。null は読み込み中、空は出さない)
    val related = state.related
    if (!state.item.isNovel && (related == null || related.isNotEmpty())) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("関連作品", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("はいかがですか?", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f).height(1.dp).background(Xivpin.colors.divider))
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (related == null) {
                items(4) { Box(Modifier.size(76.dp).clip(RoundedCornerShape(10.dp)).background(Xivpin.colors.placeholder)) }
            } else {
                items(related, key = { it.stableKey }) { work ->
                    AsyncImage(
                        model = work.thumbnailUrl,
                        contentDescription = work.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Xivpin.colors.placeholder)
                            .clickable { onOpenWork(work) },
                    )
                }
            }
        }
    }
}

// ---- 解除の確認 ----

@Composable
private fun ConfirmRemoveContent(item: WorkItem, onCancel: () -> Unit, onConfirm: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        ThumbWithBadge(
            item,
            size = 88.dp,
            badge = {
                HeartBadge(Xivpin.colors.placeholder) {
                    Icon(Icons.Filled.HeartBroken, null, tint = Xivpin.colors.subText, modifier = Modifier.size(14.dp))
                }
            },
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "お気に入りから削除しようとしています",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillOutlinedButton("キャンセル", onCancel, Modifier.weight(1f))
            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f).height(40.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Xivpin.colors.heart, contentColor = Color.White),
            ) {
                Icon(Icons.Filled.HeartBroken, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("削除", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ConfirmUnfollowContent(
    state: BookmarkOverlay.ConfirmUnfollow,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            AvatarImage(url = state.avatarUrl, size = 72.dp)
            Box(Modifier.align(Alignment.BottomEnd)) {
                HeartBadge(Xivpin.colors.placeholder) {
                    Icon(Icons.Filled.PersonRemove, null, tint = Xivpin.colors.subText, modifier = Modifier.size(14.dp))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (state.name != null) "${state.name}さんのフォローを解除しようとしています" else "フォローを解除しようとしています",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillOutlinedButton("キャンセル", onCancel, Modifier.weight(1f))
            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f).height(40.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Xivpin.colors.heart, contentColor = Color.White),
            ) {
                Icon(Icons.Filled.PersonRemove, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("解除", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ---- 長押しの吹き出し ----

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagEditorPopup(
    state: BookmarkOverlay.TagEditor,
    origin: Offset,
    onSave: (WorkItem, Boolean, List<String>) -> Unit,
    onRemove: (WorkItem) -> Unit,
) {
    val density = LocalDensity.current
    val detail = state.detail
    // 選んでいるタグ。詳細が取れたとき、登録済みのものを選んだ状態で始める
    val selected = remember(detail) {
        mutableStateListOf<String>().apply { detail?.tags?.filter { it.registered }?.forEach { add(it.name) } }
    }
    val bookmarked = detail?.isBookmarked == true
    val isPrivate = detail?.isPrivate == true
    // 「保存したタグ」に入っているタグは、色を変えて見せる
    val savedTags by androidx.hilt.navigation.compose.hiltViewModel<SavedTagsViewModel>().saved.collectAsStateWithLifecycle()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxWpx = with(density) { maxWidth.toPx() }
        val maxHpx = with(density) { maxHeight.toPx() }
        val margin = with(density) { 16.dp.toPx() }
        val popupW = minOf(maxWidth - 32.dp, 340.dp)
        val popupWpx = with(density) { popupW.toPx() }
        val arrowW = 18.dp
        val arrowH = 10.dp

        // ハートの位置を、この重ね層の座標に直す
        val anchorCenterX = state.anchor.center.x - origin.x
        val anchorTop = state.anchor.top - origin.y
        val anchorBottom = state.anchor.bottom - origin.y
        val anchorCenterY = state.anchor.center.y - origin.y
        val x = (anchorCenterX - popupWpx / 2).coerceIn(margin, (maxWpx - popupWpx - margin).coerceAtLeast(margin))
        // ハートが画面の下半分にあれば、吹き出しは上に出す
        val above = anchorCenterY > maxHpx / 2
        val arrowOffset = with(density) {
            (anchorCenterX - x).coerceIn(24.dp.toPx(), popupWpx - 24.dp.toPx()).toDp() - arrowW / 2
        }
        val gap = with(density) { 2.dp.toPx() }
        // 吹き出しを出せる高さ(上か下の空き)から、タグ以外の部分(約270dp)を引いた残りが、タグの欄の最大の高さ
        val availableDp = with(density) { (if (above) anchorTop else maxHpx - anchorBottom).toDp() }
        val tagAreaMax = (availableDp - 290.dp).coerceIn(64.dp, 220.dp)

        Column(
            modifier = Modifier
                .width(popupW)
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val y = if (above) anchorTop - placeable.height - gap else anchorBottom + gap
                    // 画面の上下からはみ出さないように収める
                    val maxY = (maxHpx - placeable.height).coerceAtLeast(0f)
                    layout(placeable.width, placeable.height) {
                        placeable.place(IntOffset(x.roundToInt(), y.coerceIn(0f, maxY).roundToInt()))
                    }
                }
                .pointerInput(Unit) { detectTapGestures { } },
        ) {
            if (!above) Arrow(up = true, color = Xivpin.colors.background, width = arrowW, height = arrowH, offset = arrowOffset)
            Column(
                modifier = Modifier
                    .shadow(8.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .background(Xivpin.colors.background)
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("タグを保存", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                when {
                    state.loading -> Text("読み込み中…", style = MaterialTheme.typography.bodySmall, color = Xivpin.colors.subText)
                    detail == null || detail.tags.isEmpty() ->
                        Text("登録できるタグがありません", style = MaterialTheme.typography.bodySmall, color = Xivpin.colors.subText)

                    // タグが多いときは、この部分だけ縦にスクロールさせて、画面からはみ出さないようにする
                    else -> FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.heightIn(max = tagAreaMax).verticalScroll(rememberScrollState()),
                    ) {
                        detail.tags.forEach { tag ->
                            val on = tag.name in selected
                            TagChip(tag.name, on, saved = tag.name in savedTags) { if (on) selected.remove(tag.name) else selected.add(tag.name) }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Xivpin.colors.divider))
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("お気に入り", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    RestrictCircle(isPrivate = false, active = bookmarked && !isPrivate, enabled = !state.loading) {
                        onSave(state.item, false, selected.toList())
                    }
                    Spacer(Modifier.width(12.dp))
                    RestrictCircle(isPrivate = true, active = bookmarked && isPrivate, enabled = !state.loading) {
                        onSave(state.item, true, selected.toList())
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { onRemove(state.item) },
                    enabled = bookmarked,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Xivpin.colors.divider),
                ) {
                    Icon(Icons.Filled.HeartBroken, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("お気に入りから削除")
                }
            }
            if (above) Arrow(up = false, color = Xivpin.colors.background, width = arrowW, height = arrowH, offset = arrowOffset)
        }
    }
}

@Composable
private fun TagChip(name: String, selected: Boolean, saved: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                when {
                    selected -> Xivpin.colors.accent
                    saved -> Xivpin.colors.heart.copy(alpha = 0.22f)
                    else -> Xivpin.colors.placeholder
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Sell,
            contentDescription = null,
            tint = if (selected) Xivpin.colors.onAccent else if (saved) Xivpin.colors.heart else Xivpin.colors.subText,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = name,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Xivpin.colors.onAccent else if (saved) Xivpin.colors.heart else Xivpin.colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 200.dp),
        )
    }
}

/** 公開(♡)/ 非公開(♡+鍵)の丸いボタン。いまの状態のときは赤。 */
@Composable
private fun RestrictCircle(isPrivate: Boolean, active: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (active) Xivpin.colors.heart else Xivpin.colors.placeholder)
            .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Filled.Favorite,
            contentDescription = if (isPrivate) "非公開でお気に入り" else "公開でお気に入り",
            tint = Color.White,
            modifier = Modifier.size(26.dp),
        )
        if (isPrivate) {
            Icon(
                Icons.Filled.Lock,
                contentDescription = null,
                tint = if (active) Color.White else Xivpin.colors.subText,
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(12.dp),
            )
        }
    }
}

/** 吹き出しの三角。up=true なら上向き(カードの上に付ける)。 */
@Composable
private fun Arrow(up: Boolean, color: Color, width: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp, offset: androidx.compose.ui.unit.Dp) {
    androidx.compose.foundation.Canvas(
        Modifier
            .padding(start = offset)
            .size(width, height),
    ) {
        val path = Path().apply {
            if (up) {
                moveTo(0f, size.height); lineTo(size.width / 2, 0f); lineTo(size.width, size.height)
            } else {
                moveTo(0f, 0f); lineTo(size.width / 2, size.height); lineTo(size.width, 0f)
            }
            close()
        }
        drawPath(path, color)
    }
}

// ---- 共通の部品 ----

@Composable
private fun ThumbWithBadge(
    item: WorkItem,
    size: androidx.compose.ui.unit.Dp = 72.dp,
    badge: @Composable () -> Unit,
) {
    Box(Modifier.size(size)) {
        AsyncImage(
            model = item.thumbnailUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
                .background(Xivpin.colors.placeholder),
        )
        Box(Modifier.align(Alignment.BottomEnd)) { badge() }
    }
}

@Composable
private fun HeartBadge(background: Color, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(background)
            .border(2.dp, Xivpin.colors.background, CircleShape),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun PillOutlinedButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit = {},
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(36.dp),
        shape = CircleShape,
        border = BorderStroke(1.dp, Xivpin.colors.divider),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
    ) {
        leading()
        Text(label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
