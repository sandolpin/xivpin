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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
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
    squareImages: Boolean = GridColumnOptions.isSquare(columnSetting),
    stagger: Boolean = true,
) {
    val refresh = items.loadState.refresh
    val append = items.loadState.append

    // 列数は設定(オートなら画面の幅から決める)
    val columns = StaggeredGridCells.Fixed(GridColumnOptions.columns(columnSetting))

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
    val perRow = GridColumnOptions.columns(columnSetting)

    // 最初の表示: 先頭の画像が読み込まれるまで、カードの枠は出さず、中央にローディングを出す。
    // 読み込めたら、カードを順番に出す(スタッガー)。いちど出した一覧は、戻ってきたときにまた待たない
    var revealed by rememberSaveable(origin) { mutableStateOf(false) }
    val hasItems = items.itemCount > 0
    val context = LocalContext.current
    LaunchedEffect(hasItems) {
        if (!stagger || revealed || !hasItems) return@LaunchedEffect
        val urls = items.itemSnapshotList.items.take(PRELOAD_COUNT).mapNotNull { it.thumbnailUrl }
        val loader = SingletonImageLoader.get(context)
        // 画像が来ないときも、最大6秒で出す(ずっとローディングのままにならないように)
        withTimeoutOrNull(PRELOAD_TIMEOUT_MILLIS) {
            coroutineScope {
                urls.map { url -> async { loader.execute(ImageRequest.Builder(context).data(url).build()) } }.awaitAll()
            }
        }
        revealed = true
    }
    val showLoader = stagger && ((!hasItems && refresh is LoadState.Loading) || (hasItems && !revealed))

    // 引っ張って更新したときは、新しい内容が来たら、もう一度順番に出す
    var pulled by remember { mutableStateOf(false) }
    LaunchedEffect(refresh) {
        if (pulled && refresh !is LoadState.Loading) {
            pulled = false
            staggerState.endReplay()
        }
    }

    RefreshContainer(
        enabled = pullToRefresh,
        // 初回読み込み(スケルトン表示中)は、引っ張り更新のくるくるを出さない
        isRefreshing = refresh is LoadState.Loading && items.itemCount > 0,
        onRefresh = {
            if (stagger) {
                pulled = true
                staggerState.beginReplay()
            }
            items.refresh()
        },
        modifier = modifier,
    ) {
        Box(Modifier.fillMaxSize()) {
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
                showLoader -> Unit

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
                                onClick = {
                                    // 作品画面で横にスワイプしたとき、この一覧の前後の作品へ切り替えられるように、並びを渡す
                                    com.sandolpin.xivpin.ui.navigation.WorkSequence.set(items.itemSnapshotList.items)
                                    onWorkClick(work)
                                },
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
        if (showLoader) {
            ShapeLoadingIndicator(Modifier.align(Alignment.Center))
        }
        }
    }
}

/** 最初に画像を先読みする枚数と、待つ時間の上限。 */
private const val PRELOAD_COUNT = 8
private const val PRELOAD_TIMEOUT_MILLIS = 6_000L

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
