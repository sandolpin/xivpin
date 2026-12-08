package com.sandolpin.xivpin.ui.feature.bookmark

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.ui.components.AvatarImage
import com.sandolpin.xivpin.ui.components.NovelList
import com.sandolpin.xivpin.ui.components.TabbedWorkScreen
import com.sandolpin.xivpin.ui.components.WorkGrid
import com.sandolpin.xivpin.ui.components.WorkTab
import com.sandolpin.xivpin.ui.navigation.Origin
import com.sandolpin.xivpin.ui.theme.Xivpin

private val BookmarkTabs = listOf(
    WorkTab("イラスト", Icons.Outlined.Image),
    WorkTab("小説", Icons.Outlined.AutoStories),
)

/**
 * 自分のブックマーク。ホームとほぼ同じ構成で、右上のフィルターから「公開 / 非公開」を切り替える。
 * 非公開を選んでいる間は、フィルターのアイコンが色づく。
 *
 * @param onOpenMy アバターを押したときの動き(マイ画面から来ているので、戻る)
 */
@Composable
fun BookmarkScreen(
    avatarUrl: String?,
    onOpenWork: (WorkItem, String) -> Unit,
    onOpenMy: () -> Unit,
    viewModel: BookmarkViewModel = hiltViewModel(),
) {
    val restrict by viewModel.restrict.collectAsStateWithLifecycle()
    val illustState = rememberLazyStaggeredGridState()
    val novelState = rememberLazyListState()
    var menuOpen by remember { mutableStateOf(false) }

    TabbedWorkScreen(
        title = "ブックマーク",
        titleIcon = {
            Icon(
                Icons.Filled.Favorite,
                contentDescription = null,
                tint = Xivpin.colors.heart,
                modifier = Modifier.size(28.dp),
            )
        },
        tabs = BookmarkTabs,
        actions = {
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        Icons.Outlined.FilterAlt,
                        contentDescription = "公開・非公開の切り替え",
                        tint = if (restrict == BookmarkRestrict.PRIVATE) Xivpin.colors.accent else LocalContentColor.current,
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    BookmarkRestrict.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text("${option.label}ブックマーク") },
                            trailingIcon = {
                                if (option == restrict) Icon(Icons.Filled.Check, contentDescription = "選択中")
                            },
                            onClick = {
                                viewModel.setRestrict(option)
                                menuOpen = false
                            },
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = "マイアカウントへ戻る", onClick = onOpenMy),
                contentAlignment = Alignment.Center,
            ) {
                AvatarImage(url = avatarUrl, size = 40.dp)
            }
        },
    ) { page ->
        if (page == 0) {
            WorkGrid(
                items = viewModel.illusts.collectAsLazyPagingItems(),
                origin = Origin.BOOKMARK_ILLUST,
                onWorkClick = { onOpenWork(it, Origin.BOOKMARK_ILLUST) },
                state = illustState,
            )
        } else {
            NovelList(
                items = viewModel.novels.collectAsLazyPagingItems(),
                origin = Origin.BOOKMARK_NOVEL,
                onWorkClick = { onOpenWork(it, Origin.BOOKMARK_NOVEL) },
                state = novelState,
            )
        }
    }
}
