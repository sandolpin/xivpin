package com.sandolpin.xivpin.ui.feature.comment

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Canvas
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sandolpin.xivpin.data.model.Comment
import com.sandolpin.xivpin.ui.components.AvatarImage
import com.sandolpin.xivpin.ui.components.ErrorView
import com.sandolpin.xivpin.ui.components.LocalWorkState
import com.sandolpin.xivpin.ui.theme.Xivpin

/**
 * コメント画面(設計画像)。上に戻る矢印と「コメント 件数」、中央にコメントの一覧、下にスタンプボタン+入力欄+送信。
 * スタンプボタンで吹き出しを開き、スタンプはタップですぐ送信する。自分のコメントには、返信の隣に削除ボタン。
 *
 * @param myUserId 自分のユーザーID(自分のコメントの判定に使う)
 */
@Composable
fun CommentsScreen(
    myUserId: Long?,
    onBack: () -> Unit,
    onOpenUser: (userId: Long, avatarUrl: String?, name: String) -> Unit,
    viewModel: CommentsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val holder = LocalWorkState.current
    val listState = rememberLazyListState()

    var input by rememberSaveable { mutableStateOf("") }
    var stampOpen by rememberSaveable { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Comment?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { holder.onShowMessage(it) }
    }

    // 一番下まで来たら、続きを読み込む
    val nearEnd by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd, state.canLoadMore) {
        if (nearEnd && state.canLoadMore) viewModel.loadMore()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Xivpin.colors.background)
            .statusBarsPadding(),
    ) {
        // 上部: ← コメント 件数
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
            }
            Text("コメント", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(12.dp))
            Text(state.total.toString(), style = MaterialTheme.typography.labelLarge)
        }
        HorizontalDivider(color = Xivpin.colors.divider)

        Box(modifier = Modifier.weight(1f)) {
            when {
                state.loading -> Text(
                    "読み込み中…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Xivpin.colors.subText,
                    modifier = Modifier.align(Alignment.Center),
                )

                state.error != null -> ErrorView(message = state.error!!, onRetry = viewModel::load)

                state.comments.isEmpty() -> Text(
                    "まだコメントがありません",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Xivpin.colors.subText,
                    modifier = Modifier.align(Alignment.Center),
                )

                else -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    items(state.comments, key = { it.id }) { comment ->
                        Column {
                            CommentItem(
                                comment = comment,
                                isMine = comment.authorId == myUserId,
                                onReply = { viewModel.setReplyTarget(comment) },
                                onDelete = { deleteTarget = comment },
                                onOpenUser = { onOpenUser(comment.authorId, comment.authorAvatarUrl, comment.authorName) },
                            )
                            if (comment.hasReplies) {
                                RepliesSection(
                                    state = state.replies[comment.id],
                                    onToggle = { viewModel.toggleReplies(comment) },
                                    myUserId = myUserId,
                                    onReply = { viewModel.setReplyTarget(comment) },
                                    onDelete = { deleteTarget = it },
                                    onOpenUser = onOpenUser,
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                color = Xivpin.colors.divider,
                            )
                        }
                    }
                    if (state.loadingMore) {
                        item(key = "more") {
                            Text(
                                "読み込み中…",
                                style = MaterialTheme.typography.bodySmall,
                                color = Xivpin.colors.subText,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // 下部: 返信先の表示、スタンプの吹き出し、入力欄
        Column(modifier = Modifier.imePadding().navigationBarsPadding()) {
            state.replyTarget?.let { target ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${target.authorName} さんに返信中",
                        style = MaterialTheme.typography.labelMedium,
                        color = Xivpin.colors.subText,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { viewModel.setReplyTarget(target) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "返信をやめる", modifier = Modifier.size(18.dp))
                    }
                }
            }

            AnimatedVisibility(
                visible = stampOpen,
                enter = fadeIn() + scaleIn(initialScale = 0.9f),
                exit = fadeOut() + scaleOut(targetScale = 0.9f),
            ) {
                StampBubble(
                    onPick = { id ->
                        stampOpen = false
                        viewModel.sendStamp(id)
                    },
                )
            }

            InputBar(
                value = input,
                onValueChange = { input = it },
                posting = state.posting,
                onToggleStamp = { stampOpen = !stampOpen },
                onSend = { viewModel.sendText(input) { input = "" } },
            )
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("コメントを削除しますか?") },
            text = { Text("削除したコメントは元に戻せません。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(target)
                    deleteTarget = null
                }) { Text("削除") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("キャンセル") } },
        )
    }
}

/** コメント1件。アイコン・名前・日時・本文(またはスタンプ)・返信ボタン(自分のコメントは削除ボタンも)。 */
@Composable
private fun CommentItem(
    comment: Comment,
    isMine: Boolean,
    onReply: () -> Unit,
    onDelete: () -> Unit,
    onOpenUser: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onOpenUser),
        ) {
            AvatarImage(url = comment.authorAvatarUrl, size = 36.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(comment.authorName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(comment.date, style = MaterialTheme.typography.labelSmall, color = Xivpin.colors.subText)
            Spacer(Modifier.height(6.dp))
            if (comment.stampUrl != null) {
                AsyncImage(
                    model = comment.stampUrl,
                    contentDescription = "スタンプ",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(StampSize)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Xivpin.colors.placeholder),
                )
            } else {
                Text(comment.text, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(label = "返信", filled = true, onClick = onReply, showReplyIcon = true)
                if (isMine) PillButton(label = "削除", filled = false, onClick = onDelete)
            }
        }
    }
}

/** 返信の開閉と、開いた返信の一覧(少しインデントして並べる)。設計画像に無いので、仮の見た目。 */
@Composable
private fun RepliesSection(
    state: RepliesState?,
    onToggle: () -> Unit,
    myUserId: Long?,
    onReply: () -> Unit,
    onDelete: (Comment) -> Unit,
    onOpenUser: (Long, String?, String) -> Unit,
) {
    Column(modifier = Modifier.padding(start = 58.dp)) {
        TextButton(onClick = onToggle) {
            Text(
                text = when {
                    state == null -> "返信を表示"
                    state.loading -> "読み込み中…"
                    state.failed -> "読み込めませんでした。タップで再試行"
                    else -> "返信を隠す"
                },
                style = MaterialTheme.typography.labelLarge,
            )
        }
        state?.items?.forEach { reply ->
            CommentItem(
                comment = reply,
                isMine = reply.authorId == myUserId,
                onReply = onReply,
                onDelete = { onDelete(reply) },
                onOpenUser = { onOpenUser(reply.authorId, reply.authorAvatarUrl, reply.authorName) },
                modifier = Modifier.padding(end = 0.dp),
            )
        }
    }
}

/** 「↳ 返信」のような、丸いボタン。filled は青の塗り、そうでなければ枠線だけ。 */
@Composable
private fun PillButton(label: String, filled: Boolean, onClick: () -> Unit, showReplyIcon: Boolean = false) {
    val foreground = if (filled) Xivpin.colors.onAccent else Xivpin.colors.onBackground
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .then(
                if (filled) Modifier.background(Xivpin.colors.accent)
                else Modifier.border(BorderStroke(1.dp, Xivpin.colors.divider), CircleShape),
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (showReplyIcon) {
            Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, tint = foreground, modifier = Modifier.size(16.dp))
        }
        Text(label, color = foreground, style = MaterialTheme.typography.labelLarge)
    }
}

/** 下の入力欄。左にスタンプボタン、真ん中に入力、右に送信ボタン。 */
@Composable
private fun InputBar(
    value: String,
    onValueChange: (String) -> Unit,
    posting: Boolean,
    onToggleStamp: () -> Unit,
    onSend: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = Xivpin.colors.card,
        border = BorderStroke(1.dp, Xivpin.colors.divider),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.SentimentSatisfiedAlt,
                contentDescription = "スタンプ",
                tint = Xivpin.colors.onBackground,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onToggleStamp)
                    .padding(4.dp),
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(color = Xivpin.colors.onBackground, fontSize = MaterialTheme.typography.bodyMedium.fontSize),
                cursorBrush = SolidColor(Xivpin.colors.onBackground),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                maxLines = 4,
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .border(1.dp, Xivpin.colors.divider, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            )
            val canSend = value.isNotBlank() && !posting
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "送信",
                tint = Xivpin.colors.onAccent,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (canSend) Xivpin.colors.accent else Xivpin.colors.accent.copy(alpha = 0.4f))
                    .clickable(enabled = canSend, role = Role.Button, onClick = onSend)
                    .padding(8.dp),
            )
        }
    }
}

/** スタンプの吹き出し(下のスタンプボタンの方向にしっぽが付く)。タップで送信。 */
@Composable
private fun StampBubble(onPick: (Long) -> Unit) {
    val bubbleColor = Xivpin.colors.card
    val lineColor = Xivpin.colors.divider
    Column(modifier = Modifier.padding(horizontal = 8.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(250.dp),
            shape = RoundedCornerShape(24.dp),
            color = bubbleColor,
            border = BorderStroke(1.dp, lineColor),
            shadowElevation = 4.dp,
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text("スタンプ", style = MaterialTheme.typography.bodyMedium, color = Xivpin.colors.subText)
                Spacer(Modifier.height(6.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    gridItems(StampIds, key = { it }) { id ->
                        AsyncImage(
                            model = stampUrl(id),
                            contentDescription = "スタンプ $id",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatioSquare()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Xivpin.colors.placeholder)
                                .clickable(role = Role.Button) { onPick(id) },
                        )
                    }
                }
            }
        }
        // しっぽ(吹き出しの下から、スタンプボタンの上へ)
        Canvas(modifier = Modifier.padding(start = 22.dp).size(width = 20.dp, height = 10.dp)) {
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path, bubbleColor)
            drawLine(lineColor, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = 2f)
            drawLine(lineColor, Offset(0f, size.height), Offset(size.width, 0f), strokeWidth = 2f)
        }
    }
}

private fun Modifier.aspectRatioSquare(): Modifier = this.then(Modifier.aspectRatio(1f))

private val StampSize = 88.dp

/**
 * 使えるスタンプのID。Pixivのスタンプ画像は、この規則の画像URL(s.pximg.net)で配られている。
 * 一覧を取るAPIが未確認なので、既知のID(101〜、201〜 …の各10個)を固定で並べている。実際に無いIDは、空の枠になる。
 */
private val StampIds: List<Long> =
    (1..7).flatMap { series -> (1..10).map { n -> (series * 100 + n).toLong() } }

private fun stampUrl(id: Long) = "https://s.pximg.net/common/images/stamp/generated-stamps/${id}_s.jpg"
