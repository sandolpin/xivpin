package com.sandolpin.xivpin.ui.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.compose.collectAsLazyPagingItems
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.ui.components.AvatarImage
import com.sandolpin.xivpin.ui.components.NovelList
import com.sandolpin.xivpin.ui.components.TabbedWorkScreen
import com.sandolpin.xivpin.ui.components.WorkGrid
import com.sandolpin.xivpin.ui.components.WorkTab
import com.sandolpin.xivpin.ui.navigation.Origin

private val HomeTabs = listOf(
    WorkTab("イラスト", Icons.Outlined.Image),
    WorkTab("マンガ", Icons.AutoMirrored.Outlined.MenuBook),
    WorkTab("小説", Icons.Outlined.AutoStories),
)

/**
 * ホーム。イラスト / マンガ / 小説 の3タブにおすすめを出す。
 * 右上に通知ベルと自分のアバター(押すとマイ画面)。
 *
 * @param avatarUrl 自分のアバター画像。取得できるまでは null(灰色の丸)
 * @param onOpenWork 作品を開く。第2引数は共有要素アニメーションのキーに使う、開いた元の画面名
 */
@Composable
fun HomeScreen(
    avatarUrl: String?,
    onOpenWork: (WorkItem, String) -> Unit,
    onOpenMy: () -> Unit,
    onOpenNotifications: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    // タブを切り替えるとそのページのComposableは破棄される。
    // スクロール位置が消えないよう、状態は外側(ここ)で持つ
    val illustState = rememberLazyStaggeredGridState()
    val mangaState = rememberLazyStaggeredGridState()
    val novelState = rememberLazyListState()

    TabbedWorkScreen(
        title = "ホーム",
        titleIcon = { Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(28.dp)) },
        tabs = HomeTabs,
        actions = {
            IconButton(onClick = onOpenNotifications) {
                Icon(Icons.Outlined.Notifications, contentDescription = "通知")
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = "マイアカウント", onClick = onOpenMy),
                contentAlignment = Alignment.Center,
            ) {
                AvatarImage(url = avatarUrl, size = 40.dp)
            }
        },
    ) { page ->
        when (page) {
            0 -> WorkGrid(
                items = viewModel.illusts.collectAsLazyPagingItems(),
                origin = Origin.HOME_ILLUST,
                onWorkClick = { onOpenWork(it, Origin.HOME_ILLUST) },
                state = illustState,
            )

            1 -> WorkGrid(
                items = viewModel.manga.collectAsLazyPagingItems(),
                origin = Origin.HOME_MANGA,
                onWorkClick = { onOpenWork(it, Origin.HOME_MANGA) },
                state = mangaState,
            )

            else -> NovelList(
                items = viewModel.novels.collectAsLazyPagingItems(),
                origin = Origin.HOME_NOVEL,
                onWorkClick = { onOpenWork(it, Origin.HOME_NOVEL) },
                state = novelState,
            )
        }
    }
}
