package com.sandolpin.xivpin.ui.feature.user

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sandolpin.xivpin.data.model.UserProfile
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.ui.components.AvatarImage
import com.sandolpin.xivpin.ui.components.ErrorView
import com.sandolpin.xivpin.ui.components.FollowButton
import com.sandolpin.xivpin.ui.components.NovelCard
import com.sandolpin.xivpin.ui.components.NovelCardSideMargin
import com.sandolpin.xivpin.ui.components.SquareWorkThumb
import com.sandolpin.xivpin.ui.components.floatingBarContentPadding
import com.sandolpin.xivpin.ui.navigation.Origin
import com.sandolpin.xivpin.ui.navigation.Route
import com.sandolpin.xivpin.ui.navigation.UserWorksKind
import com.sandolpin.xivpin.ui.navigation.avatarSharedElementTarget
import com.sandolpin.xivpin.ui.theme.Xivpin

private val HeaderHeight = 120.dp
private val AvatarSize = 96.dp
private const val THUMB_COLUMNS = 4
private const val THUMB_ROWS = 2

/**
 * ユーザー詳細(設計画像 L29_4)。
 * 青いヘッダーに丸いアイコンを重ね、名前・フォロー数・自己紹介・作品欄(イラスト/マンガ/ブックマーク)を並べる。
 * 作品欄の矢印から全件一覧(無限スクロール)に進む。
 *
 * @param isMe 自分の画面ならフォローボタンを出さない
 */
@Composable
fun UserDetailScreen(
    route: Route.UserDetail,
    isMe: Boolean,
    onBack: () -> Unit,
    onOpenWork: (WorkItem, String) -> Unit,
    onOpenList: (kind: String, title: String) -> Unit,
    viewModel: UserDetailViewModel = hiltViewModel(),
) {
    val profileState by viewModel.profile.collectAsStateWithLifecycle()
    val illusts by viewModel.illustSection.collectAsStateWithLifecycle()
    val manga by viewModel.mangaSection.collectAsStateWithLifecycle()
    val novels by viewModel.novelSection.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarkSection.collectAsStateWithLifecycle()

    val profile = (profileState as? ProfileState.Success)?.profile
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            // 青いヘッダー + 重なるアイコン
            Box(Modifier.fillMaxWidth()) {
                // そのユーザーが pixiv で設定しているヘッダー画像。未設定(や読み込み前)は青
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(HeaderHeight + statusBar)
                        .background(Xivpin.colors.accent),
                ) {
                    profile?.backgroundImageUrl?.let { url ->
                        coil3.compose.AsyncImage(
                            model = url,
                            contentDescription = null,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                }
                AvatarImage(
                    url = profile?.avatarUrl ?: route.avatarUrl,
                    size = AvatarSize,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 0.dp)
                        .avatarSharedElementTarget(route.userId, route.origin)
                        .border(4.dp, Xivpin.colors.background, CircleShape),
                )
            }
            // アイコンの下半分(ヘッダーからはみ出す分)の場所
            Spacer(Modifier.height(AvatarSize / 2))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = profile?.name ?: route.name.orEmpty(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))

                when (val state = profileState) {
                    is ProfileState.Success -> ProfileInfo(state.profile, isMe)
                    is ProfileState.Error -> ErrorView(message = state.message, onRetry = viewModel::load)
                    ProfileState.Loading -> Text("読み込み中…", color = Xivpin.colors.subText)
                }
            }

            Spacer(Modifier.height(16.dp))

            val showIllust = profile == null || profile.illustCount > 0
            val showManga = profile == null || profile.mangaCount > 0

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                if (showIllust) {
                    WorkSection(
                        title = "イラスト",
                        count = profile?.illustCount,
                        state = illusts,
                        origin = Origin.USER_ILLUST,
                        onOpenAll = { onOpenList(UserWorksKind.ILLUST, "イラスト") },
                        onOpenWork = onOpenWork,
                    )
                }
                if (showManga) {
                    WorkSection(
                        title = "マンガ",
                        count = profile?.mangaCount,
                        state = manga,
                        origin = Origin.USER_MANGA,
                        onOpenAll = { onOpenList(UserWorksKind.MANGA, "マンガ") },
                        onOpenWork = onOpenWork,
                    )
                }
                if (profile == null || profile.novelCount > 0) {
                    NovelSection(
                        count = profile?.novelCount,
                        state = novels,
                        onOpenAll = { onOpenList(UserWorksKind.NOVEL, "小説") },
                        onOpenWork = onOpenWork,
                    )
                }
                WorkSection(
                    title = "ブックマーク",
                    count = null,
                    state = bookmarks,
                    origin = Origin.USER_BOOKMARK,
                    onOpenAll = { onOpenList(UserWorksKind.BOOKMARK, "ブックマーク") },
                    onOpenWork = onOpenWork,
                )
            }

            Spacer(Modifier.height(floatingBarContentPadding().calculateBottomPadding()))
        }

        // 戻るボタン(ヘッダーの青の上でも見えるよう、半透明の丸)
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .padding(start = 8.dp, top = statusBar + 4.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f)),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る", tint = Color.White)
        }
    }
}

@Composable
private fun ProfileInfo(profile: UserProfile, isMe: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "${profile.followCount}人フォロー中　${profile.account}",
            style = MaterialTheme.typography.bodyMedium,
            color = Xivpin.colors.subText,
        )
        if (!isMe) {
            Spacer(Modifier.height(12.dp))
            FollowButton(userId = profile.id, serverFollowed = profile.isFollowed, userName = profile.name, avatarUrl = profile.avatarUrl)
        }
        if (profile.comment.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = "概要",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = profile.comment,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** 見出し行(タイトル ──── 矢印)と、4列×2段のサムネイル。 */
@Composable
private fun WorkSection(
    title: String,
    count: Int?,
    state: SectionState,
    origin: String,
    onOpenAll: () -> Unit,
    onOpenWork: (WorkItem, String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = title, count = count, onClick = onOpenAll)

        when (state) {
            SectionState.Loading -> ThumbGrid(items = emptyList(), origin = origin, placeholders = true, onOpenWork = onOpenWork)
            is SectionState.Loaded ->
                if (state.items.isEmpty()) {
                    SectionMessage("作品がありません")
                } else {
                    ThumbGrid(items = state.items, origin = origin, placeholders = false, onOpenWork = onOpenWork)
                }
            SectionState.Private -> SectionMessage("非公開です")
            SectionState.Failed -> SectionMessage("読み込めませんでした")
        }
    }
}

/** 見出し行(タイトル ──── 矢印)。タップで全件一覧へ。 */
@Composable
private fun SectionHeader(title: String, count: Int?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (count != null) "$title : $count" else title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        HorizontalDivider(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            color = Xivpin.colors.divider,
        )
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "${title}をすべて見る")
    }
}

/** 小説の欄。見出しは他の欄と同じ形で、中は小説の横長カードを並べる。 */
@Composable
private fun NovelSection(
    count: Int?,
    state: SectionState,
    onOpenAll: () -> Unit,
    onOpenWork: (WorkItem, String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = "小説", count = count, onClick = onOpenAll)
        when (state) {
            SectionState.Loading -> SectionMessage("読み込み中…")
            is SectionState.Loaded ->
                if (state.items.isEmpty()) {
                    SectionMessage("作品がありません")
                } else {
                    // NovelCard は左右に余白を持つので、その分だけ幅を広げて、この欄の幅にそろえる
                    Column {
                        state.items.forEach { work ->
                            NovelCard(
                                item = work,
                                origin = Origin.USER_NOVEL,
                                onClick = { onOpenWork(work, Origin.USER_NOVEL) },
                                modifier = Modifier.layout { measurable, constraints ->
                                    val extra = (NovelCardSideMargin * 2).roundToPx()
                                    val placeable = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth + extra))
                                    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
                                },
                            )
                        }
                    }
                }
            SectionState.Private -> SectionMessage("非公開です")
            SectionState.Failed -> SectionMessage("読み込めませんでした")
        }
    }
}

@Composable
private fun SectionMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = Xivpin.colors.subText,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun ThumbGrid(
    items: List<WorkItem>,
    origin: String,
    placeholders: Boolean,
    onOpenWork: (WorkItem, String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(THUMB_ROWS) { row ->
            // 2段目が空になる(4件以下)ときは出さない
            if (placeholders || items.size > row * THUMB_COLUMNS) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(THUMB_COLUMNS) { col ->
                        val slot = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                        val work = items.getOrNull(row * THUMB_COLUMNS + col)
                        if (work != null) {
                            SquareWorkThumb(
                                work = work,
                                origin = origin,
                                onClick = { onOpenWork(work, origin) },
                                modifier = slot,
                            )
                        } else {
                            Box(
                                slot.clip(RoundedCornerShape(16.dp))
                                    .background(if (placeholders) Xivpin.colors.placeholder else Color.Transparent),
                            )
                        }
                    }
                }
            }
        }
    }
}
