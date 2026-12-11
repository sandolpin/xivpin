package com.sandolpin.xivpin.ui.feature.follow

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.ui.components.SquareWorkThumb
import com.sandolpin.xivpin.ui.navigation.Origin
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.sandolpin.xivpin.core.util.toUserMessage
import com.sandolpin.xivpin.data.model.FollowUser
import com.sandolpin.xivpin.ui.components.AvatarImage
import com.sandolpin.xivpin.ui.components.EmptyView
import com.sandolpin.xivpin.ui.components.ErrorView
import com.sandolpin.xivpin.ui.components.FollowButton
import com.sandolpin.xivpin.ui.components.LoadingFooter
import com.sandolpin.xivpin.ui.components.RefreshBox
import com.sandolpin.xivpin.ui.components.floatingBarContentPadding
import com.sandolpin.xivpin.ui.components.scrollbar
import com.sandolpin.xivpin.ui.theme.Xivpin

/**
 * フォロー中 / フォロワーの一覧(仮のUI。あとで差し替える前提で、1人1行の単純なリストにしている)。
 * フォロー中の画面だけ、右上のフィルターで「公開 / 非公開」を切り替えられる。
 */
@Composable
fun FollowListScreen(
    onBack: () -> Unit,
    onOpenUser: (FollowUser) -> Unit,
    onOpenWork: (WorkItem, String) -> Unit,
    viewModel: FollowListViewModel = hiltViewModel(),
) {
    val isFollower = viewModel.route.isFollower
    val isPrivate by viewModel.isPrivate.collectAsStateWithLifecycle()
    val users = viewModel.users.collectAsLazyPagingItems()
    val listState = rememberLazyListState()
    var menuOpen by remember { mutableStateOf(false) }

    Column(Modifier.statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
            }
            Text(
                text = if (isFollower) "フォロワー" else if (isPrivate) "フォロー(非公開)" else "フォロー",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (!isFollower) {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(
                            Icons.Outlined.FilterAlt,
                            contentDescription = "公開・非公開の切り替え",
                            tint = if (isPrivate) Xivpin.colors.accent else LocalContentColor.current,
                        )
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        listOf(false to "公開", true to "非公開").forEach { (value, label) ->
                            DropdownMenuItem(
                                text = { Text("${label}のフォロー") },
                                trailingIcon = {
                                    if (value == isPrivate) Icon(Icons.Filled.Check, contentDescription = "選択中")
                                },
                                onClick = {
                                    viewModel.setPrivate(value)
                                    menuOpen = false
                                },
                            )
                        }
                    }
                }
            }
        }

        val refresh = users.loadState.refresh
        RefreshBox(
            isRefreshing = refresh is LoadState.Loading && users.itemCount > 0,
            onRefresh = { users.refresh() },
            modifier = Modifier.weight(1f),
        ) {
            LazyColumn(
                state = listState,
                contentPadding = floatingBarContentPadding(),
                modifier = Modifier.fillMaxSize().scrollbar(listState),
            ) {
                when {
                    users.itemCount == 0 && refresh is LoadState.Loading -> item(key = "loading") { LoadingFooter() }
                    users.itemCount == 0 && refresh is LoadState.Error -> item(key = "error") {
                        ErrorView(message = refresh.error.toUserMessage(), onRetry = { users.retry() })
                    }
                    users.itemCount == 0 -> item(key = "empty") {
                        EmptyView(message = if (isFollower) "フォロワーはいません" else "フォロー中のユーザーはいません")
                    }

                    else -> {
                        items(count = users.itemCount, key = users.itemKey { it.id }) { index ->
                            val user = users[index]
                            if (user != null) UserCard(user, onOpenUser = { onOpenUser(user) }, onOpenWork = { onOpenWork(it, Origin.FOLLOW_LIST) })
                        }
                        if (users.loadState.append is LoadState.Loading) item(key = "append") { LoadingFooter() }
                    }
                }
            }
        }
    }
}

/** ユーザー1人分のカード。上段にアイコン・名前・フォローボタン、下段に最近の作品(最大3枚)を並べる。 */
@Composable
private fun UserCard(
    user: FollowUser,
    onOpenUser: () -> Unit,
    onOpenWork: (WorkItem) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .shadow(4.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Xivpin.colors.card)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpenUser),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AvatarImage(url = user.avatarUrl, size = 40.dp)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(user.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(user.account, style = MaterialTheme.typography.bodySmall, color = Xivpin.colors.subText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            FollowButton(userId = user.id, serverFollowed = user.isFollowed, userName = user.name, avatarUrl = user.avatarUrl)
        }
        if (user.works.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            // 3枚分の枠を取り、作品が少ないときは右側を空けて、大きさをそろえる
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { i ->
                    val work = user.works.getOrNull(i)
                    if (work != null) {
                        SquareWorkThumb(
                            work = work,
                            origin = Origin.FOLLOW_LIST,
                            onClick = { onOpenWork(work) },
                            modifier = Modifier.weight(1f).aspectRatio(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}
