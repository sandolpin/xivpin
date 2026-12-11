package com.sandolpin.xivpin.ui.feature.newest

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Public
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.compose.collectAsLazyPagingItems
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.ui.components.NewIcon
import com.sandolpin.xivpin.ui.components.NovelList
import com.sandolpin.xivpin.ui.components.TabbedPager
import com.sandolpin.xivpin.ui.components.AvatarAction
import com.sandolpin.xivpin.ui.components.TabbedWorkScreen
import com.sandolpin.xivpin.ui.components.WorkGrid
import com.sandolpin.xivpin.ui.components.WorkTab
import com.sandolpin.xivpin.ui.navigation.Origin
import com.sandolpin.xivpin.ui.theme.Xivpin

private val SourceTabs = listOf(
    WorkTab("フォロー新着", Icons.Outlined.People),
    WorkTab("全体新着", Icons.Outlined.Public),
)

private val TypeTabs = listOf(
    WorkTab("イラスト", Icons.Outlined.Image),
    WorkTab("マンガ", Icons.AutoMirrored.Outlined.MenuBook),
    WorkTab("小説", Icons.Outlined.AutoStories),
)

/**
 * 新着。上段のタブで「フォロー新着 / 全体新着」、下段のタブで「イラスト / マンガ / 小説」を切り替える。
 *
 * @param onOpenWork 作品を開く。第2引数は共有要素アニメーションのキーに使う、開いた元の画面名
 */
@Composable
fun NewScreen(
    avatarUrl: String?,
    onOpenMy: () -> Unit,
    onOpenWork: (WorkItem, String) -> Unit,
    viewModel: NewViewModel = hiltViewModel(),
) {
    // タブを切り替えるとそのページのComposableは破棄されるので、
    // スクロール位置は外側(ここ)で持つ。上段2×下段3で6つ
    val followIllustState = rememberLazyStaggeredGridState()
    val followMangaState = rememberLazyStaggeredGridState()
    val followNovelState = rememberLazyListState()
    val allIllustState = rememberLazyStaggeredGridState()
    val allMangaState = rememberLazyStaggeredGridState()
    val allNovelState = rememberLazyListState()

    TabbedWorkScreen(
        title = "新着",
        titleIcon = { NewIcon(tint = Xivpin.colors.onBackground, modifier = Modifier.size(width = 30.dp, height = 22.dp)) },
        tabs = SourceTabs,
        actions = { AvatarAction(url = avatarUrl, onClick = onOpenMy) },
    ) { source ->
        TabbedPager(tabs = TypeTabs) { type ->
            when (source to type) {
                0 to 0 -> WorkGrid(
                    items = viewModel.followIllusts.collectAsLazyPagingItems(),
                    origin = Origin.NEW_FOLLOW_ILLUST,
                    onWorkClick = { onOpenWork(it, Origin.NEW_FOLLOW_ILLUST) },
                    state = followIllustState,
                )

                0 to 1 -> WorkGrid(
                    items = viewModel.followManga.collectAsLazyPagingItems(),
                    origin = Origin.NEW_FOLLOW_MANGA,
                    onWorkClick = { onOpenWork(it, Origin.NEW_FOLLOW_MANGA) },
                    state = followMangaState,
                )

                0 to 2 -> NovelList(
                    items = viewModel.followNovels.collectAsLazyPagingItems(),
                    origin = Origin.NEW_FOLLOW_NOVEL,
                    onWorkClick = { onOpenWork(it, Origin.NEW_FOLLOW_NOVEL) },
                    state = followNovelState,
                )

                1 to 0 -> WorkGrid(
                    items = viewModel.allIllusts.collectAsLazyPagingItems(),
                    origin = Origin.NEW_ALL_ILLUST,
                    onWorkClick = { onOpenWork(it, Origin.NEW_ALL_ILLUST) },
                    state = allIllustState,
                )

                1 to 1 -> WorkGrid(
                    items = viewModel.allManga.collectAsLazyPagingItems(),
                    origin = Origin.NEW_ALL_MANGA,
                    onWorkClick = { onOpenWork(it, Origin.NEW_ALL_MANGA) },
                    state = allMangaState,
                )

                else -> NovelList(
                    items = viewModel.allNovels.collectAsLazyPagingItems(),
                    origin = Origin.NEW_ALL_NOVEL,
                    onWorkClick = { onOpenWork(it, Origin.NEW_ALL_NOVEL) },
                    state = allNovelState,
                )
            }
        }
    }
}
