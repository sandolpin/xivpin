package com.sandolpin.xivpin.ui.feature.detail

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.shadow
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.sandolpin.xivpin.ui.feature.download.DownloadViewModel
import com.sandolpin.xivpin.ui.feature.download.rememberDownloadStarter
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import com.sandolpin.xivpin.data.model.IllustDetail
import com.sandolpin.xivpin.data.model.WorkAuthor
import com.sandolpin.xivpin.data.model.pageUrlsFor
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.ui.components.AvatarImage
import com.sandolpin.xivpin.ui.components.BookmarkButton
import com.sandolpin.xivpin.ui.components.HeartWithLock
import com.sandolpin.xivpin.ui.components.bookmarkClickable
import com.sandolpin.xivpin.ui.components.rememberIsPrivate
import com.sandolpin.xivpin.ui.components.DynamicBackdrop
import com.sandolpin.xivpin.ui.components.SpecialTagChip
import com.sandolpin.xivpin.ui.components.splitSpecialTags
import com.sandolpin.xivpin.ui.components.DynamicStyle
import com.sandolpin.xivpin.ui.components.ErrorView
import com.sandolpin.xivpin.ui.components.FloatingBottomBarHeight
import com.sandolpin.xivpin.ui.components.FollowButton
import com.sandolpin.xivpin.ui.components.LoadingFooter
import com.sandolpin.xivpin.ui.components.LocalAppSettings
import com.sandolpin.xivpin.ui.components.LocalCardAlpha
import com.sandolpin.xivpin.ui.components.LocalWorkState
import com.sandolpin.xivpin.ui.components.SquareWorkThumb
import com.sandolpin.xivpin.ui.components.CollapsibleText
import com.sandolpin.xivpin.ui.components.WorkGrid
import com.sandolpin.xivpin.ui.components.floatingBarContentPadding
import com.sandolpin.xivpin.ui.components.dynamicStyleFor
import com.sandolpin.xivpin.ui.components.fullBleed
import com.sandolpin.xivpin.ui.components.rememberImagePalette
import com.sandolpin.xivpin.ui.components.rememberIsBookmarked
import com.sandolpin.xivpin.ui.components.withDynamic
import com.sandolpin.xivpin.ui.navigation.Origin
import com.sandolpin.xivpin.ui.navigation.Route
import com.sandolpin.xivpin.ui.navigation.avatarSharedElement
import com.sandolpin.xivpin.ui.navigation.workSharedElementTarget
import com.sandolpin.xivpin.ui.theme.Xivpin

/** 複数枚の作品で、最初から縦に並べて見せる枚数。これを超える分は「残りを表示」を押すと出る。 */

/** 一覧の左右の余白。先頭の画像だけは、この余白を無視して画面の端まで広げる。 */
private val GridSideInset = 8.dp

/**
 * 閲覧画面(イラスト・マンガ・うごイラ)。
 * 上から: 画像(複数枚は縦に並べる)、題名、閲覧数・ブックマーク数・投稿日時、説明、タグ、
 * ユーザーカード(フォロー、最近の作品)、コメント欄、関連作品の一覧。
 * 下には、ダウンロード・共有・ブックマークの浮いたバーを重ねる。
 *
 * @param onOpenWork 作品を開く。第2引数は共有要素アニメーションのキーに使う、開いた元の画面名
 * @param onOpenUser ユーザー詳細を開く(作者の情報ごと渡す。名前とアイコンを先に表示するため)
 * @param onOpenTag タグを押したとき、そのタグで検索する
 * @param onOpenViewer 画像をタップしたとき、全画面ビューアをそのページから開く
 * @param onOpenComments コメント画面を開く
 */
@Composable
fun DetailScreen(
    route: Route.Detail,
    onBack: () -> Unit,
    onOpenWork: (WorkItem, String) -> Unit,
    onOpenUser: (WorkAuthor) -> Unit,
    onOpenComments: () -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenViewer: (workId: Long, page: Int) -> Unit,
    // 作品ごとに別の ViewModel(横にスワイプして切り替えるとき、隣のページが別の作品を読み込めるように)
    viewModel: DetailViewModel = hiltViewModel(key = "detail_${route.workId}"),
) {
    androidx.compose.runtime.LaunchedEffect(route.workId) { viewModel.bind(route.workId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val startDownload = rememberDownloadStarter(hiltViewModel<DownloadViewModel>())

    // 動的アニメーション背景(設定がオンのときだけ)。色は、一覧で読み込み済みの小さい画像から取るので、すぐ出る
    val appSettings = LocalAppSettings.current
    val dynamicOn = appSettings.dynamicBackground
    val paletteColors = if (dynamicOn) rememberImagePalette(route.thumbnailUrl) else emptyList()
    val baseColor = Xivpin.colors.background
    val dynamic = remember(dynamicOn, paletteColors, appSettings, baseColor) {
        if (dynamicOn) {
            dynamicStyleFor(
                colors = paletteColors,
                strength = appSettings.dynamicStrength,
                base = baseColor,
                autoTextColor = appSettings.dynamicAutoTextColor,
                textShadow = appSettings.dynamicTextShadow,
            )
        } else {
            DynamicStyle.Off
        }
    }

    // 下のバー(ダウンロードなど)のガラスが映す、本文の画面
    val backdrop = rememberLayerBackdrop()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    // うごイラ: コマを読み込めたら再生を始める
    val ugoira by viewModel.ugoira.collectAsStateWithLifecycle()
    val player = (ugoira as? UgoiraUiState.Ready)?.data?.let { data -> remember(data) { UgoiraPlayer(data) } }
    if (player != null) LaunchedEffect(player) { player.run() }

    Box(modifier = Modifier.fillMaxSize()) {
      Box(modifier = Modifier.fillMaxSize().layerBackdrop(backdrop)) {
        if (dynamicOn) {
            DynamicBackdrop(
                colors = paletteColors,
                strength = appSettings.dynamicStrength,
                speed = appSettings.dynamicSpeed,
                pattern = appSettings.dynamicPattern,
            )
        }
        when (val current = state) {
            is DetailUiState.Success -> {
                val related = viewModel.related.collectAsLazyPagingItems()
                val userWorks by viewModel.userWorks.collectAsStateWithLifecycle()
                val multiPage = current.detail.pageUrlsFor(appSettings.previewQuality).size > 1
                val header: @Composable (Boolean, Boolean, DynamicStyle) -> Unit = { images, info, style ->
                    DetailHeader(
                        route = route,
                        detail = current.detail,
                        userWorks = userWorks,
                        onOpenWork = onOpenWork,
                        onOpenUser = onOpenUser,
                        onOpenComments = onOpenComments,
                        onOpenTag = onOpenTag,
                        onOpenViewer = { page -> onOpenViewer(current.detail.item.id, page) },
                        dynamic = style,
                        showImages = images,
                        showInfo = info,
                        ugoiraFrame = player?.bitmap,
                    )
                }
                if (multiPage && appSettings.multiPageLayout == com.sandolpin.xivpin.core.datastore.MultiPageLayout.SHEET) {
                    // 複数枚の作品: 画像は画面いっぱいに縦に並べ、題名以降は下から引き出すボトムシートに入れる
                    MultiPageDetail(
                        related = related,
                        onOpenWork = onOpenWork,
                        header = header,
                        dynamic = dynamic,
                        paletteColors = paletteColors,
                    )
                } else {
                // 動的背景のときは、関連作品のカードを半透明にし、文字も背景に合わせた色にする
                CompositionLocalProvider(
                    LocalCardAlpha provides (if (dynamic.enabled) DynamicPanelAlpha else 1f),
                    LocalContentColor provides (dynamic.textColor ?: LocalContentColor.current),
                ) {
                WorkGrid(
                    items = related,
                    origin = Origin.DETAIL_RELATED,
                    onWorkClick = { onOpenWork(it, Origin.DETAIL_RELATED) },
                    contentPadding = PaddingValues(
                        start = GridSideInset,
                        end = GridSideInset,
                        // 画像がステータスバーに重ならないよう、その高さだけ空ける
                        top = statusTop,
                        bottom = floatingBarContentPadding().calculateBottomPadding(),
                    ),
                    // 上に別の内容がある一覧なので、引っ張って更新はしない
                    pullToRefresh = false,
                    stagger = false,
                    header = { header(true, true, dynamic) },
                )
                }
                }
            }

            // 読み込み中・失敗: 一覧の小さい画像を先頭に出しておく(開くアニメーションがつながる)
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState()),
            ) {
                HeroImage(route = route, largeUrl = null, aspect = route.aspectRatio, onClick = null)
                if (current is DetailUiState.Error) {
                    ErrorView(message = current.message, onRetry = viewModel::load)
                } else {
                    LoadingFooter()
                }
            }
        }

      }

        // ステータスバーの場所は、画像が見えないよう、背景色でふさぐ(スクロールで画像が下から潜り込むのも隠す)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .height(statusTop)
                .background(Xivpin.colors.background),
        )

        BackButton(onBack = onBack, modifier = Modifier.align(Alignment.TopStart))

        // 下のバー。うごイラのときは、その上にシークバーを重ねる
        (state as? DetailUiState.Success)?.let { current ->
            Column(
                modifier = Modifier.align(Alignment.BottomCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (player != null) {
                    UgoiraSeekBar(
                        player = player,
                        backdrop = backdrop,
                        glass = appSettings.liquidGlassNav,
                        glassAlpha = appSettings.glassOpacity / 100f,
                    )
                }
                DetailActionBar(
                    item = current.detail.item,
                    onDownload = { startDownload(current.detail) },
                    backdrop = backdrop,
                    glass = appSettings.liquidGlassNav,
                    glassAlpha = appSettings.glassOpacity / 100f,
                )
            }
        }
    }
}

/**
 * 複数枚の作品の画面。上は画像を縦に並べたスクロール、下から引き出すボトムシートに
 * 題名・数字・概要・タグ・ユーザー・コメント・関連作品を入れる。
 * シートは、画面が開いたときに下から、控えめに行き過ぎて戻る動きで出てくる。
 */
/**
 * 複数枚の作品の画面。上は画像を縦に並べたスクロール。
 * その上に、自作のシート(題名・数字・概要・タグ・ユーザー・コメント・関連作品)を重ねる。
 * 最初は、題名と数字だけが見えている。画像を最後までスクロールして、さらに続けると、
 * スクロールと同時にシートが上へ広がる。広げたあとは、シートの中の一覧を先頭で下へ引くか、
 * 上の取っ手を下へ引くと、戻せる。
 */
@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
private fun MultiPageDetail(
    related: androidx.paging.compose.LazyPagingItems<WorkItem>,
    onOpenWork: (WorkItem, String) -> Unit,
    header: @Composable (Boolean, Boolean, DynamicStyle) -> Unit,
    dynamic: DynamicStyle,
    paletteColors: List<Color>,
) {
    val appSettings = LocalAppSettings.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val relatedGridState = androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    // 0 = 題名と数字だけが見えている、1 = 画面いっぱいに広がった
    var progress by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    // 画像を上へ送った量(px)。画像のスクロールでシートを広げたときだけ増える(シートだけを動かしても、画像は動かさない)
    var imageShift by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }

    // 開いたときに、下から控えめに行き過ぎて戻る動きで出てくる
    // 一覧から開く動き(共有要素アニメーション)が終わってから出す。それまでは、画像だけが見える
    var started by remember { mutableStateOf(false) }
    val transitionActive = com.sandolpin.xivpin.ui.navigation.LocalSharedTransitionScope.current?.isTransitionActive == true
    androidx.compose.runtime.LaunchedEffect(Unit) {
        // 動きが始まるのを少し待ち、終わるまで待つ。終わりが分からなくても、最大0.3秒で出す(シートが出ないままにならないように)
        kotlinx.coroutines.withTimeoutOrNull(300) {
            androidx.compose.runtime.snapshotFlow { transitionActive }.first { !it }
        }
        started = true
    }
    val entrance by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = com.sandolpin.xivpin.ui.components.DURATION_MILLIS,
            easing = com.sandolpin.xivpin.ui.components.GentleOvershoot,
        ),
        label = "sheetEntrance",
    )

    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val sheetHeightPx = with(density) { (maxHeight - statusTop).toPx() }
        val peekPx = with(density) { SheetPeekHeight.toPx() }
        // 広げるときに動かす距離
        val distance = (sheetHeightPx - peekPx).coerceAtLeast(1f)

        // シートは、指を離した位置でそのまま止まる(自動では動かさない)。
        // シート側だけを動かしたときは、画像を動かした量が、シートの位置を超えないようにそろえる
        fun clampShift() {
            imageShift = imageShift.coerceIn(0f, (progress * distance).coerceAtLeast(0f))
        }

        val imageScroll = rememberScrollState()

        // 直前に、シートを広げる向きに動かしていたか、戻す向きに動かしていたか
        var movingDown by remember { mutableStateOf(false) }
        fun setProgress(next: Float) {
            if (next != progress) movingDown = next < progress
            progress = next
        }

        // 指を離したとき(勢いのスクロールの終わりも含む):
        // - 戻す向きに動かしていたなら、条件に関係なく、自動でたたむ
        // - 広げる向きなら、作品(画像)をスクロールしきる前は、自動で全開にする。スクロールしきったあとは、離した位置で止める
        fun release() {
            if (progress <= 0f || progress >= 1f) return
            val imagesAtEnd = imageScroll.maxValue <= 0 || imageScroll.value >= imageScroll.maxValue - 2
            val target = when {
                movingDown -> 0f
                !imagesAtEnd -> 1f
                else -> return
            }
            scope.launch {
                androidx.compose.animation.core.animate(
                    initialValue = progress,
                    targetValue = target,
                    animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 400f),
                ) { value, _ ->
                    // バネの動きは0〜1を少し超えることがあるので、範囲に収める
                    progress = value.coerceIn(0f, 1f)
                    clampShift()
                }
            }
        }

        // シートが開いているときの「戻る」は、まずシートをたたむ(作品は閉じない)
        androidx.activity.compose.BackHandler(enabled = progress > 0f) {
            movingDown = true
            // 関連作品を下までスクロールしていたら、一番上(題名のところ)に戻しながらたたむ
            scope.launch { relatedGridState.animateScrollToItem(0) }
            scope.launch {
                androidx.compose.animation.core.animate(
                    initialValue = progress,
                    targetValue = 0f,
                    animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 400f),
                ) { value, _ ->
                    progress = value.coerceIn(0f, 1f)
                    clampShift()
                }
            }
        }

        // 画像のスクロール: 一番下まで行ってさらに上へ進むと、その分だけシートが広がる。戻すときは逆
        val imageConnection = remember {
            object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                override fun onPreScroll(
                    available: androidx.compose.ui.geometry.Offset,
                    source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
                ): androidx.compose.ui.geometry.Offset {
                    if (available.y > 0f && progress > 0f) {
                        val next = (progress - available.y / distance).coerceAtLeast(0f)
                        val used = (progress - next) * distance
                        setProgress(next)
                        // 画像側で戻すときは、画像も一緒に戻す
                        imageShift = (imageShift - used).coerceAtLeast(0f)
                        clampShift()
                        return androidx.compose.ui.geometry.Offset(0f, used)
                    }
                    return androidx.compose.ui.geometry.Offset.Zero
                }

                override fun onPostScroll(
                    consumed: androidx.compose.ui.geometry.Offset,
                    available: androidx.compose.ui.geometry.Offset,
                    source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
                ): androidx.compose.ui.geometry.Offset {
                    if (available.y < 0f && progress < 1f) {
                        val next = (progress - available.y / distance).coerceAtMost(1f)
                        val used = (next - progress) * distance
                        setProgress(next)
                        // 画像のスクロールで広げたぶんだけ、画像を上へ送る
                        imageShift += used
                        clampShift()
                        return androidx.compose.ui.geometry.Offset(0f, -used)
                    }
                    return androidx.compose.ui.geometry.Offset.Zero
                }

                override suspend fun onPostFling(
                    consumed: androidx.compose.ui.unit.Velocity,
                    available: androidx.compose.ui.unit.Velocity,
                ): androidx.compose.ui.unit.Velocity {
                    release()
                    return androidx.compose.ui.unit.Velocity.Zero
                }
            }
        }

        // シートの中の一覧: 広がりきっていない間は、上へのスクロールをまずシートの拡大に使う。
        // 戻すのは、一覧が先頭にあるときに指で下へ引いたときだけ(勢いのスクロールでは戻らない)
        val sheetConnection = remember {
            object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                // シートを広げている途中で始まった操作かどうか
                var expandingGesture = false

                override fun onPreScroll(
                    available: androidx.compose.ui.geometry.Offset,
                    source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
                ): androidx.compose.ui.geometry.Offset {
                    if (available.y < 0f && progress < 1f) {
                        expandingGesture = true
                        val next = (progress - available.y / distance).coerceAtMost(1f)
                        val used = (next - progress) * distance
                        setProgress(next)
                        return androidx.compose.ui.geometry.Offset(0f, -used)
                    }
                    return androidx.compose.ui.geometry.Offset.Zero
                }

                override fun onPostScroll(
                    consumed: androidx.compose.ui.geometry.Offset,
                    available: androidx.compose.ui.geometry.Offset,
                    source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
                ): androidx.compose.ui.geometry.Offset {
                    if (available.y > 0f && progress > 0f &&
                        source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput
                    ) {
                        val next = (progress - available.y / distance).coerceAtLeast(0f)
                        val used = (progress - next) * distance
                        setProgress(next)
                        clampShift()
                        return androidx.compose.ui.geometry.Offset(0f, used)
                    }
                    return androidx.compose.ui.geometry.Offset.Zero
                }

                // シートを広げた操作の勢いは、中の一覧に渡さない(渡すと、開いた直後に一覧が大きくスクロールしてしまう)
                override suspend fun onPreFling(
                    available: androidx.compose.ui.unit.Velocity,
                ): androidx.compose.ui.unit.Velocity {
                    val consume = expandingGesture || progress < 1f
                    expandingGesture = false
                    return if (consume) available else androidx.compose.ui.unit.Velocity.Zero
                }

                override suspend fun onPostFling(
                    consumed: androidx.compose.ui.unit.Velocity,
                    available: androidx.compose.ui.unit.Velocity,
                ): androidx.compose.ui.unit.Velocity {
                    release()
                    return androidx.compose.ui.unit.Velocity.Zero
                }
            }
        }

        // 画像(下の層)
        Column(
            modifier = Modifier
                .fillMaxSize()
                // シートが広がるのに合わせて、画像も同じだけ上へ送る(取っ手・シートの一覧・画像のどこから動かしても同じ)
                .graphicsLayer { translationY = -(progress * distance).coerceAtLeast(0f) }
                .statusBarsPadding()
                .nestedScroll(imageConnection)
                .verticalScroll(imageScroll),
        ) {
            header(true, false, DynamicStyle.Off)
            // 最後の画像が、シートに隠れないように
            Spacer(Modifier.height(SheetPeekHeight))
        }

        // シート(上の層)。高さは画面いっぱいのまま、下へずらして、題名と数字だけを見せる
        val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(maxHeight - statusTop)
                .graphicsLayer {
                    val visible = peekPx * entrance + distance * progress
                    translationY = (sheetHeightPx - visible).coerceAtLeast(0f)
                    shadowElevation = 12.dp.toPx()
                    shape = sheetShape
                    clip = true
                }
                .background(Xivpin.colors.background),
        ) {
            // 動的アニメーションの背景(シートの全面)
            Box(Modifier.fillMaxSize()) {
                if (dynamic.enabled) {
                    DynamicBackdrop(
                        colors = paletteColors,
                        strength = appSettings.dynamicStrength,
                        speed = appSettings.dynamicSpeed,
                        pattern = appSettings.dynamicPattern,
                    )
                }
                Column(Modifier.fillMaxSize()) {
                    // 取っ手。ここを上下にドラッグしても、タップしても、広げ縮めできる
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .pointerInput(distance) {
                                detectVerticalDragGestures(
                                    onDragEnd = { release() },
                                    onDragCancel = { release() },
                                ) { change, dy ->
                                    change.consume()
                                    setProgress((progress - dy / distance).coerceIn(0f, 1f))
                                    clampShift()
                                }
                            }
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null,
                            ) {
                                scope.launch {
                                    androidx.compose.animation.core.animate(
                                        initialValue = progress,
                                        targetValue = if (progress > 0.5f) 0f else 1f,
                                        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 400f),
                                    ) { value, _ ->
                                        // バネの動きは0〜1を少し超えることがあるので、範囲に収める
                    progress = value.coerceIn(0f, 1f)
                                        clampShift()
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .width(32.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Xivpin.colors.subText.copy(alpha = 0.5f)),
                        )
                    }
                    Box(Modifier.weight(1f).nestedScroll(sheetConnection)) {
                        CompositionLocalProvider(
                            LocalCardAlpha provides (if (dynamic.enabled) DynamicPanelAlpha else 1f),
                            LocalContentColor provides (dynamic.textColor ?: Xivpin.colors.onBackground),
                        ) {
                            WorkGrid(
                                items = related,
                                origin = Origin.DETAIL_RELATED,
                                onWorkClick = { onOpenWork(it, Origin.DETAIL_RELATED) },
                                contentPadding = PaddingValues(
                                    start = GridSideInset,
                                    end = GridSideInset,
                                    top = 0.dp,
                                    bottom = floatingBarContentPadding().calculateBottomPadding(),
                                ),
                                pullToRefresh = false,
                                stagger = false,
                                state = relatedGridState,
                                header = { header(false, true, dynamic) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val SheetExpandThresholdPx = 4f

/** 概要・コメントの囲み、関連作品の文字・区切り線の、若干の透明さ */
private const val LineAlpha = 0.6f

/** 複数枚の作品で、ボトムシートが最初に見えている高さ(題名と数字まで見える) */
private val SheetPeekHeight = 190.dp

@Composable
private fun DetailHeader(
    route: Route.Detail,
    detail: IllustDetail,
    userWorks: List<WorkItem>,
    onOpenWork: (WorkItem, String) -> Unit,
    onOpenUser: (WorkAuthor) -> Unit,
    onOpenComments: () -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenViewer: (page: Int) -> Unit,
    dynamic: DynamicStyle,
    /** 画像の部分を出すか(複数枚の作品では、画像とそれ以外を別々の場所に出す) */
    showImages: Boolean = true,
    /** 題名以降の部分を出すか */
    showInfo: Boolean = true,
    /** うごイラの、いま表示するコマ(読み込めるまでは null で、一覧の画像のまま) */
    ugoiraFrame: androidx.compose.ui.graphics.ImageBitmap? = null,
) {
    val item = detail.item
    val pages = detail.pageUrlsFor(LocalAppSettings.current.previewQuality)
    val shownPages = pages

    Column(modifier = Modifier.fullBleed(GridSideInset)) {
        if (showImages) {
        // 1枚目。一覧のカードと共有要素アニメーションでつながる
        HeroImage(
            route = route,
            largeUrl = pages.firstOrNull(),
            aspect = detail.firstPageAspect,
            onClick = { onOpenViewer(0) },
            overlay = ugoiraFrame,
        )

        // 2枚目以降は縦に並べる
        shownPages.drop(1).forEachIndexed { index, url ->
            Spacer(Modifier.height(4.dp))
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Xivpin.colors.placeholder)
                    .clickable { onOpenViewer(index + 1) },
            )
        }
        }

        if (showInfo) Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(4.dp))

            // 動的背景の上に置かれる部分は、自動調整した文字色・影・区切り線の色に合わせる
            val textColor = dynamic.textColor
            val lineColor = when (textColor) {
                Color.White -> Color.White
                Color.Black -> LineGray
                else -> Xivpin.colors.divider
            }
            val panelColor = if (dynamic.enabled) {
                Xivpin.colors.panel.copy(alpha = DynamicPanelAlpha)
            } else {
                Xivpin.colors.panel
            }
            val baseText = textColor ?: LocalContentColor.current
            CompositionLocalProvider(LocalContentColor provides baseText) {
                Text(
                    text = item.title,
                    style = com.sandolpin.xivpin.ui.components.workTitleStyle(MaterialTheme.typography.headlineSmall).withDynamic(dynamic),
                    fontWeight = FontWeight.Bold,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Stat(Icons.Filled.Visibility, detail.viewCount.toString(), dynamic)
                    Stat(Icons.Filled.Favorite, detail.bookmarkCount.toString(), dynamic)
                    Stat(Icons.Filled.CalendarMonth, detail.createdAt, dynamic)
                }

                if (detail.caption.isNotBlank()) {
                    // 小説の作品画面と同じ、縁取りの長方形で囲む
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, lineColor.copy(alpha = LineAlpha)),
                    ) {
                        // 3行を超える概要は折りたたむ(タップで全文)
                        CollapsibleText(
                            text = detail.caption,
                            style = MaterialTheme.typography.bodyMedium.withDynamic(dynamic),
                            color = baseText.copy(alpha = SubtleTextAlpha),
                            modifier = Modifier.padding(12.dp),
                            linkColor = Color.White,
                        )
                    }
                }

                if (detail.tags.isNotEmpty() || detail.item.isR18) {
                    TagList(item = detail.item, tags = detail.tags, panelColor = panelColor, onTagClick = onOpenTag)
                }

                AuthorCard(
                    author = detail.author,
                    userWorks = userWorks,
                    onOpenUser = onOpenUser,
                    onOpenWork = onOpenWork,
                    panelColor = panelColor,
                    subTextColor = baseText.copy(alpha = SubtleTextAlpha),
                )

                CommentRow(count = detail.commentCount, lineColor = lineColor.copy(alpha = LineAlpha), onClick = onOpenComments)

                Row(
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "関連作品",
                    style = MaterialTheme.typography.titleMedium.withDynamic(dynamic),
                    fontWeight = FontWeight.Bold,
                    color = baseText.copy(alpha = LineAlpha),
                )
                Spacer(Modifier.width(12.dp))
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    thickness = 2.dp,
                    color = lineColor.copy(alpha = LineAlpha),
                )
            }
            }
        }
    }
}

/**
 * 1枚目の画像。小さい画像(一覧で読み込み済み)を下に敷き、大きい画像が読み込めたら上に重ねる。
 * 先に高さが決まるので、読み込み中も下の内容が動かない。
 */
@Composable
private fun HeroImage(
    route: Route.Detail,
    largeUrl: String?,
    aspect: Float,
    onClick: (() -> Unit)?,
    overlay: androidx.compose.ui.graphics.ImageBitmap? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect.coerceIn(0.1f, 10f))
            .background(Xivpin.colors.placeholder)
            .workSharedElementTarget(route.workId, route.isNovel, route.origin)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        AsyncImage(
            model = route.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (largeUrl != null) {
            AsyncImage(
                model = largeUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // うごイラの、いまのコマ
        if (overlay != null) {
            androidx.compose.foundation.Image(
                bitmap = overlay,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .statusBarsPadding()
            .padding(8.dp)
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.4f))
            .clickable(role = Role.Button, onClick = onBack),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "戻る",
            tint = Color.White,
        )
    }
}

@Composable
private fun Stat(icon: ImageVector, text: String, dynamic: DynamicStyle) {
    // 動的背景のときは、自動調整した文字色を少し薄めて使う
    val color = (dynamic.textColor ?: LocalContentColor.current).copy(alpha = SubtleTextAlpha)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium.withDynamic(dynamic), color = color)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagList(item: WorkItem, tags: List<String>, panelColor: Color, onTagClick: (String) -> Unit) {
    val (special, normalTags) = remember(item, tags) { splitSpecialTags(item, tags) }
    val savedModel = androidx.hilt.navigation.compose.hiltViewModel<com.sandolpin.xivpin.ui.components.SavedTagsViewModel>()
    val saved by savedModel.saved.collectAsStateWithLifecycle()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        special.forEach { SpecialTagChip(it) { onTagClick(it.label) } }
        normalTags.forEach { tag ->
            val isSaved = tag in saved
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(panelColor)
                    .combinedClickable(
                        onClick = { onTagClick(tag) },
                        onLongClick = {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            savedModel.toggle(tag)
                        },
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (isSaved) Icons.Filled.Bookmark else Icons.Filled.Sell,
                    contentDescription = if (isSaved) "保存済み" else null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(text = tag, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** 作者のカード。アイコン・名前・フォローボタンと、最近の作品4件。 */
@Composable
internal fun AuthorCard(
    author: WorkAuthor,
    userWorks: List<WorkItem>,
    onOpenUser: (WorkAuthor) -> Unit,
    onOpenWork: (WorkItem, String) -> Unit,
    panelColor: Color,
    subTextColor: Color,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(panelColor)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenUser(author) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AvatarImage(
                    url = author.avatarUrl,
                    size = 48.dp,
                    modifier = Modifier.avatarSharedElement(author.id, Origin.AVATAR_DETAIL),
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = author.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = author.account,
                        style = MaterialTheme.typography.bodySmall,
                        color = subTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            FollowButton(userId = author.id, serverFollowed = author.isFollowed, userName = author.name, avatarUrl = author.avatarUrl)
        }

        if (userWorks.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(USER_WORK_SLOTS) { index ->
                    Box(modifier = Modifier.weight(1f).aspectRatio(1f)) {
                        userWorks.getOrNull(index)?.let { work ->
                            SquareWorkThumb(
                                work = work,
                                origin = Origin.DETAIL_USER,
                                onClick = { onOpenWork(work, Origin.DETAIL_USER) },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val USER_WORK_SLOTS = 4

/** 動的背景のとき、タグ・ユーザーカード・関連作品の面の濃さ(30%)。背景の色が透けて見える */
private const val DynamicPanelAlpha = 0.3f

/** 動的背景の上に出す、概要・日付などの文字の濃さ(80%) */
private const val SubtleTextAlpha = 0.8f

/** 文字色が白のときの区切り線の色は白、黒のときは灰色。自動調整がオフなら、いつもの線の色 */
private val LineGray = Color(0xFF9E9E9E)

@Composable
internal fun CommentRow(count: Int, lineColor: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(BorderStroke(1.dp, lineColor), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.AutoMirrored.Filled.Comment, contentDescription = null)
        Spacer(Modifier.width(12.dp))
        Text(text = "コメント:${count}件", style = MaterialTheme.typography.bodyLarge)
    }
}

/** 画面下に浮かぶ、ダウンロード・共有・ブックマークのバー(Liquid Glass。設定でオフなら、ふつうの面)。 */
@Composable
private fun DetailActionBar(
    item: WorkItem,
    onDownload: () -> Unit,
    backdrop: Backdrop,
    glass: Boolean,
    glassAlpha: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val tint = Xivpin.colors.background
    val base = modifier
        .navigationBarsPadding()
        .padding(bottom = (FloatingBottomBarHeight - 60.dp).coerceAtLeast(0.dp))
    val surface = if (glass) {
        base.drawBackdrop(
            backdrop = backdrop,
            shape = { CircleShape },
            effects = {
                vibrancy()
                blur(8.dp.toPx())
                lens(16.dp.toPx(), 16.dp.toPx())
            },
            onDrawSurface = { drawRect(tint.copy(alpha = glassAlpha)) },
        )
    } else {
        base.shadow(8.dp, CircleShape).background(Xivpin.colors.card, CircleShape)
    }

    Row(
        modifier = surface.padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onDownload) {
                Icon(Icons.Filled.Download, contentDescription = "ダウンロード")
            }
            IconButton(
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "https://www.pixiv.net/artworks/${item.id}")
                    }
                    context.startActivity(Intent.createChooser(send, null))
                },
            ) {
                Icon(Icons.Filled.Share, contentDescription = "共有")
            }
            BookmarkPill(item = item)
        }
}

/** バー右端の、横長のハートのボタン。ブックマーク済みは濃い色で塗りつぶす。 */
@Composable
private fun BookmarkPill(item: WorkItem) {
    val holder = LocalWorkState.current
    val bookmarked by rememberIsBookmarked(item)
    val heart = Xivpin.colors.heart

    Box(
        modifier = Modifier
            .width(76.dp)
            .height(44.dp)
            .clip(CircleShape)
            .background(if (bookmarked) heart else heart.copy(alpha = 0.3f))
            .bookmarkClickable(item),
        contentAlignment = Alignment.Center,
    ) {
        HeartWithLock(
            bookmarked = bookmarked,
            isPrivate = rememberIsPrivate(item).value,
            tint = if (bookmarked) Color.White else heart,
            size = 24.dp,
            contentDescription = if (bookmarked) "ブックマークを解除" else "ブックマーク",
        )
    }
}
