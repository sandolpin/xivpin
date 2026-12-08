package com.sandolpin.xivpin.ui.feature.viewer

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.size.Size
import com.sandolpin.xivpin.core.datastore.ViewerMode
import com.sandolpin.xivpin.ui.components.LocalAppSettings
import com.sandolpin.xivpin.ui.feature.download.DownloadViewModel
import com.sandolpin.xivpin.ui.feature.download.rememberDownloadStarter
import com.sandolpin.xivpin.ui.components.ErrorView
import com.sandolpin.xivpin.ui.components.ZoomableContainer

/**
 * 全画面ビューア。黒い背景に、作品の全ページを常にオリジナル画質で表示する。
 *
 * - 1枚の作品: 画面の中央に、画面に収まる大きさで表示
 * - 複数枚の作品: 設定の「全画面時の複数枚表示方法」に従い、縦の連続スクロール or 横のページ送り
 *
 * - ピンチ・ダブルタップで拡大(→ [ZoomableContainer])
 * - 画面を1回タップで、上の操作バー(戻る・ページ番号)とステータスバーの表示を切り替える
 * - 背景は、ライト・ダークに関係なく常に黒
 *
 * @param startPage 最初に出すページ(0始まり)
 */
@Composable
fun ViewerScreen(
    startPage: Int,
    onBack: () -> Unit,
    viewModel: ViewerViewModel = hiltViewModel(),
    downloadViewModel: DownloadViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var chromeVisible by remember { mutableStateOf(true) }
    ImmersiveMode(hideBars = !chromeVisible)
    val startDownload = rememberDownloadStarter(downloadViewModel)
    val viewerMode = LocalAppSettings.current.viewerMode

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        when (val current = state) {
            ViewerUiState.Loading -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = Color.White,
            )

            // 背景が黒なので、文字は白にする(ライトテーマでも読める)
            is ViewerUiState.Error -> CompositionLocalProvider(LocalContentColor provides Color.White) {
                ErrorView(message = current.message, onRetry = viewModel::load)
            }

            is ViewerUiState.Success -> {
                val pageCount = current.pages.size
                val start = startPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                val onTap = { chromeVisible = !chromeVisible }
                // 1枚だけの作品は、並べる方向に関係なく、中央に1枚だけ出す(ページ送りの仕組みで足りる)
                val currentPage: Int
                if (pageCount > 1 && viewerMode == ViewerMode.VERTICAL) {
                    val listState = rememberLazyListState(initialFirstVisibleItemIndex = start)
                    ZoomableContainer(
                        onTap = onTap,
                        modifier = Modifier.fillMaxSize(),
                        listState = listState,
                    ) {
                        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(current.pages, key = { index, _ -> index }) { _, url ->
                                ViewerPage(url = url, fit = false)
                            }
                        }
                    }
                    currentPage = remember { derivedStateOf { listState.firstVisibleItemIndex + 1 } }.value
                } else {
                    val pagerState = rememberPagerState(initialPage = start, pageCount = { pageCount })
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        key = { it },
                    ) { index ->
                        // 拡大の状態はページごと。ページを離れると元の大きさに戻る
                        ZoomableContainer(onTap = onTap, modifier = Modifier.fillMaxSize()) {
                            ViewerPage(url = current.pages[index], fit = true)
                        }
                    }
                    currentPage = pagerState.currentPage + 1
                }

                AnimatedVisibility(
                    visible = chromeVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopStart),
                ) {
                    ViewerTopBar(
                        onBack = onBack,
                        label = if (pageCount > 1) "$currentPage / $pageCount" else "",
                        onDownload = { startDownload(current.detail) },
                    )
                }
            }
        }

        // 読み込み中・失敗のときも戻れるように
        if (state !is ViewerUiState.Success) {
            ViewerTopBar(onBack = onBack, label = "", modifier = Modifier.align(Alignment.TopStart))
        }
    }
}

/**
 * 1ページ。常にオリジナル画質で読み込む(Size.ORIGINAL。指定しないと、表示サイズに縮めて読み込まれてしまう)。
 *
 * @param fit true: 画面に収まる大きさで中央に置く(1枚・横ページ送り)。false: 幅いっぱいにして縦に並べる
 */
@Composable
private fun ViewerPage(url: String, fit: Boolean) {
    val context = LocalContext.current
    val request = remember(url) {
        ImageRequest.Builder(context).data(url).size(Size.ORIGINAL).build()
    }
    // 再試行のたびに作り直して、読み込みをやり直す
    var attempt by remember { mutableIntStateOf(0) }
    key(attempt) {
        SubcomposeAsyncImage(
            model = request,
            contentDescription = null,
            contentScale = if (fit) ContentScale.Fit else ContentScale.FillWidth,
            alignment = Alignment.Center,
            modifier = if (fit) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
            loading = {
                Box(
                    modifier = placeholderModifier(fit),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(32.dp))
                }
            },
            error = {
                Box(
                    modifier = placeholderModifier(fit).clickable { attempt++ },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "読み込めませんでした。タップで再試行",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
        )
    }
}

private fun placeholderModifier(fit: Boolean): Modifier =
    if (fit) Modifier.fillMaxSize() else Modifier.fillMaxWidth().aspectRatio(PLACEHOLDER_ASPECT)

/** 縦長の絵が多いので、読み込み前の枠は少し縦長にしておく(幅÷高さ)。 */
private const val PLACEHOLDER_ASPECT = 0.7f

@Composable
private fun ViewerTopBar(
    onBack: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    onDownload: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent)))
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.4f))
                .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る", tint = Color.White)
        }
        if (label.isNotEmpty()) {
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        if (onDownload != null) {
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable(role = Role.Button, onClick = onDownload),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Download, contentDescription = "ダウンロード", tint = Color.White)
            }
        }
    }
}

/**
 * ビューアの間だけ、ステータスバーの文字を白にし、操作バーを隠すときはシステムバーも隠す(画面を端まで使う)。
 * 隠したバーは、画面の端からのスワイプで一時的に出せる。離れるときに元へ戻す。
 */
@Composable
private fun ImmersiveMode(hideBars: Boolean) {
    val view = LocalView.current
    val window = (view.context.findActivity())?.window
    val controller = remember(window, view) {
        window?.let { WindowCompat.getInsetsController(it, view) }
    }

    DisposableEffect(controller) {
        val previousLight = controller?.isAppearanceLightStatusBars
        // 背景が黒なので、ステータスバーの文字は白に
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            if (previousLight != null) controller.isAppearanceLightStatusBars = previousLight
        }
    }
    DisposableEffect(controller, hideBars) {
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hideBars) {
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {}
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
