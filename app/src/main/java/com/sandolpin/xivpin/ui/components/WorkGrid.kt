package com.sandolpin.xivpin.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalConfiguration
import com.sandolpin.xivpin.ui.navigation.LocalSharedTransitionScope
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.sandolpin.xivpin.core.datastore.GridColumnOptions
import com.sandolpin.xivpin.core.util.toUserMessage
import com.sandolpin.xivpin.data.model.WorkItem

/**
 * 作品一覧のグリッド(ホーム、新着、検索、ブックマーク、履歴などで共通)。
 *
 * - 画像の縦横比に合わせて高さが変わる「ステージャードグリッド」。列数は画面幅から自動で決まる
 * - 初回読み込み: スケルトン / 失敗: 再試行 / 空: メッセージ / 追加読み込み: 末尾のローディングか再試行
 * - 上から引っ張って更新
 *
 * @param header 一覧の先頭にスクロールと一緒に動く見出し(全幅)を出したいときに渡す
 * @param columnSetting 列数。0はオート(画面の幅から決める)。省略すると設定の「作品の列数」
 * @param squareImages true なら、画像を正方形に切り抜く(列数が決まっているときの検索結果用)
* @param stagger false にすると、開いたときの順番に出るアニメーションを付けない(閲覧画面の関連作品など)
 * @param pullToRefresh false にすると、引っ張って更新する操作を無効にする(閲覧画面のように、上に別の内容がある一覧用)
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
fun WorkGrid(
    items: LazyPagingItems<WorkItem>,
    origin: String,
    onWorkClick: (WorkItem) -> Unit,
    modifier: Modifier = Modifier,
    state: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    contentPadding: PaddingValues = floatingBarContentPadding(),
    header: (@Composable () -> Unit)? = null,
    pullToRefresh: Boolean = true,
    columnSetting: Int = LocalAppSettings.current.gridColumns,
    squareImages: Boolean = false,
    stagger: Boolean = true,
) {
    val refresh = items.loadState.refresh
    val append = items.loadState.append

    // 列数は設定(オートなら画面の幅から決める)
    val columns = if (columnSetting == GridColumnOptions.AUTO) {
        StaggeredGridCells.Adaptive(minSize = 170.dp)
    } else {
        StaggeredGridCells.Fixed(columnSetting)
    }

    // 共有要素アニメーションの最中は、スクロールさせない(動いている途中で位置がずれて、1枚目の動きが乱れるため)
    val transitionActive = LocalSharedTransitionScope.current?.isTransitionActive == true

    // 開いたときの、最初に見えている領域だけの順番アニメーション
    val staggerState = rememberStagger(name = origin, enabled = stagger)
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.first { it }
        staggerState.freeze()
    }
    // 1行に並ぶ数(行ごとに少しずつ遅らせるため。オートのときは画面の幅から見積もる)
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val perRow = if (columnSetting == GridColumnOptions.AUTO) {
        (((screenWidth - 12.dp) / (170.dp + GridSpacing)).toInt()).coerceAtLeast(1)
    } else {
        columnSetting
    }

    RefreshContainer(
        enabled = pullToRefresh,
        // 初回読み込み(スケルトン表示中)は、引っ張り更新のくるくるを出さない
        isRefreshing = refresh is LoadState.Loading && items.itemCount > 0,
        onRefresh = { items.refresh() },
        modifier = modifier,
    ) {
        LazyVerticalStaggeredGrid(
            columns = columns,
            state = state,
            contentPadding = contentPadding,
            verticalItemSpacing = GridSpacing + 4.dp,
            horizontalArrangement = Arrangement.spacedBy(GridSpacing),
            userScrollEnabled = !transitionActive,
            modifier = Modifier.fillMaxSize().scrollbar(state),
        ) {
            if (header != null) {
                item(key = "header", span = StaggeredGridItemSpan.FullLine) { header() }
            }

            when {
                items.itemCount == 0 && refresh is LoadState.Loading -> {
                    items(
                        count = SKELETON_COUNT,
                        key = { "skeleton_$it" },
                    ) { index ->
                        SkeletonCard(aspectRatio = SkeletonRatios[index % SkeletonRatios.size])
                    }
                }

                items.itemCount == 0 && refresh is LoadState.Error -> {
                    item(key = "error", span = StaggeredGridItemSpan.FullLine) {
                        ErrorView(
                            message = refresh.error.toUserMessage(),
                            onRetry = { items.retry() },
                        )
                    }
                }

                items.itemCount == 0 && refresh is LoadState.NotLoading -> {
                    item(key = "empty", span = StaggeredGridItemSpan.FullLine) { EmptyView() }
                }

                else -> {
                    items(
                        count = items.itemCount,
                        key = items.itemKey { it.stableKey },
                        contentType = { "work" },
                    ) { index ->
                        val work = items[index]
                        if (work != null) {
                            IllustCard(
                                item = work,
                                origin = origin,
                                onClick = { onWorkClick(work) },
                                squareImage = squareImages,
                                modifier = Modifier.staggerIn(staggerState, index / perRow),
                            )
                        }
                    }

                    when (append) {
                        is LoadState.Loading -> item(
                            key = "append_loading",
                            span = StaggeredGridItemSpan.FullLine,
                        ) { LoadingFooter() }

                        is LoadState.Error -> item(
                            key = "append_error",
                            span = StaggeredGridItemSpan.FullLine,
                        ) {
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

private const val SKELETON_COUNT = 8

/** カードの横の間隔。縦はこれより少し広く取る。 */
private val GridSpacing = 12.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefreshContainer(
    enabled: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    if (enabled) {
        RefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = modifier) {
            content()
        }
    } else {
        Box(modifier = modifier) { content() }
    }
}
