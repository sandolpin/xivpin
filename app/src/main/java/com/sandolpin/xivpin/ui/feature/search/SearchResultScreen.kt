package com.sandolpin.xivpin.ui.feature.search

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.sandolpin.xivpin.core.datastore.GridColumnOptions
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.ui.components.LocalAppSettings
import com.sandolpin.xivpin.ui.components.NovelList
import com.sandolpin.xivpin.ui.components.TabbedPager
import com.sandolpin.xivpin.ui.components.WorkGrid
import com.sandolpin.xivpin.ui.components.WorkTab
import com.sandolpin.xivpin.ui.navigation.Origin
import com.sandolpin.xivpin.ui.theme.Xivpin

private val ResultTabs = listOf(
    WorkTab("イラスト", Icons.Outlined.Image),
    WorkTab("小説", Icons.Outlined.AutoStories),
)

/**
 * 検索結果(設計画像)。上に「戻る・検索語・カレンダー(投稿時期)・フィルター」、下に イラスト / 小説 のタブ。
 *
 * @param onEditQuery 検索語の欄を押したとき(検索の入力に戻る)
 * @param onOpenWork 作品を開く。第2引数は共有要素アニメーションのキーに使う、開いた元の画面名
 */
@Composable
fun SearchResultScreen(
    onBack: () -> Unit,
    onEditQuery: () -> Unit,
    onOpenWork: (WorkItem, String) -> Unit,
    viewModel: SearchResultViewModel = hiltViewModel(),
) {
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val defaults by viewModel.defaults.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState { ResultTabs.size }
    var showFilter by remember { mutableStateOf(false) }
    var showCalendar by remember { mutableStateOf(false) }

    val searchColumns = LocalAppSettings.current.searchGridColumns
    val activeColor = Xivpin.colors.accent

    Column(modifier = Modifier.statusBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
            }
            SearchWordField(word = viewModel.word, onClick = onEditQuery, modifier = Modifier.weight(1f))
            IconButton(onClick = { showCalendar = true }, enabled = filter != null) {
                val hasDate = filter?.startDate != null
                Icon(
                    Icons.Outlined.CalendarMonth,
                    contentDescription = "投稿時期",
                    tint = if (hasDate) activeColor else LocalContentColor.current,
                )
            }
            IconButton(onClick = { showFilter = true }, enabled = filter != null) {
                val customized = filter?.let { current -> defaults?.let { current.isCustomized(it) } } == true
                Icon(
                    Icons.Outlined.FilterAlt,
                    contentDescription = "フィルター",
                    tint = if (customized) activeColor else LocalContentColor.current,
                )
            }
        }

        androidx.compose.runtime.CompositionLocalProvider(
            com.sandolpin.xivpin.ui.components.LocalShowR18Override provides filter?.showR18,
        ) {
        TabbedPager(
            tabs = ResultTabs,
            modifier = Modifier.weight(1f),
            pagerState = pagerState,
        ) { page ->
            if (page == 0) {
                WorkGrid(
                    items = viewModel.illusts.collectAsLazyPagingItems(),
                    origin = Origin.SEARCH_ILLUST,
                    onWorkClick = { onOpenWork(it, Origin.SEARCH_ILLUST) },
                    columnSetting = searchColumns,
                    // 列数が決まっているとき(2・3列)は、正方形に切り抜く
                    squareImages = GridColumnOptions.isSquare(searchColumns),
                )
            } else {
                NovelList(
                    items = viewModel.novels.collectAsLazyPagingItems(),
                    origin = Origin.SEARCH_NOVEL,
                    onWorkClick = { onOpenWork(it, Origin.SEARCH_NOVEL) },
                )
            }
        }
        }
    }

    val current = filter
    if (showFilter && current != null) {
        SearchFilterSheet(
            initial = current,
            isNovelTab = pagerState.currentPage == 1,
            onApply = {
                viewModel.applyFilter(it)
                showFilter = false
            },
            onDismiss = { showFilter = false },
        )
    }
    if (showCalendar && current != null) {
        DateRangeDialog(
            start = current.startDate,
            end = current.endDate,
            onConfirm = { start, end ->
                viewModel.applyFilter(current.copy(startDate = start, endDate = end))
                showCalendar = false
            },
            onDismiss = { showCalendar = false },
        )
    }
}

