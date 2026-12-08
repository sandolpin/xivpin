package com.sandolpin.xivpin.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import com.sandolpin.xivpin.ui.navigation.LocalSharedTransitionScope
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.sandolpin.xivpin.core.util.toUserMessage
import com.sandolpin.xivpin.data.model.WorkItem

/** 小説の縦リスト。読み込み・空・エラーの表示は [WorkGrid] と同じ決まり。 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
fun NovelList(
    items: LazyPagingItems<WorkItem>,
    origin: String,
    onWorkClick: (WorkItem) -> Unit,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = floatingBarContentPadding(),
) {
    val refresh = items.loadState.refresh
    val append = items.loadState.append

    val transitionActive = LocalSharedTransitionScope.current?.isTransitionActive == true
    val staggerState = rememberStagger(name = origin)
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.first { it }
        staggerState.freeze()
    }

    RefreshBox(
        isRefreshing = refresh is LoadState.Loading && items.itemCount > 0,
        onRefresh = { items.refresh() },
        modifier = modifier,
    ) {
        LazyColumn(
            state = state,
            contentPadding = contentPadding,
            userScrollEnabled = !transitionActive,
            modifier = Modifier.fillMaxSize().scrollbar(state),
        ) {
            when {
                items.itemCount == 0 && refresh is LoadState.Loading -> {
                    items(count = SKELETON_ROWS, key = { "skeleton_$it" }) {
                        SkeletonCard(
                            aspectRatio = SKELETON_ROW_RATIO,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                items.itemCount == 0 && refresh is LoadState.Error -> {
                    item(key = "error") {
                        ErrorView(
                            message = refresh.error.toUserMessage(),
                            onRetry = { items.retry() },
                        )
                    }
                }

                items.itemCount == 0 && refresh is LoadState.NotLoading -> {
                    item(key = "empty") { EmptyView(message = "小説が見つかりませんでした") }
                }

                else -> {
                    items(
                        count = items.itemCount,
                        key = items.itemKey { it.stableKey },
                        contentType = { "novel" },
                    ) { index ->
                        val work = items[index]
                        if (work != null) {
                            NovelCard(
                                item = work,
                                origin = origin,
                                onClick = { onWorkClick(work) },
                                modifier = Modifier.staggerIn(staggerState, index),
                            )
                        }
                    }

                    when (append) {
                        is LoadState.Loading -> item(key = "append_loading") { LoadingFooter() }

                        is LoadState.Error -> item(key = "append_error") {
                            RetryFooter(
                                message = append.error.toUserMessage(),
                                onRetry = { items.retry() },
                            )
                        }

                        is LoadState.NotLoading -> Unit
                    }
                }
            }
        }
    }
}

private const val SKELETON_ROWS = 6

/** 小説カード(高さ96dp+余白)に近い横長の枠。 */
private const val SKELETON_ROW_RATIO = 3.6f
