package com.sandolpin.xivpin.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.toRoute
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.data.repository.DeepLink
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.sandolpin.xivpin.ui.DeepLinkViewModel
import com.sandolpin.xivpin.ui.components.LocalAppSettings
import com.sandolpin.xivpin.ui.components.StaggerReplay
import com.sandolpin.xivpin.ui.theme.Xivpin
import com.sandolpin.xivpin.ui.MeViewModel
import com.sandolpin.xivpin.ui.WorkStateViewModel
import com.sandolpin.xivpin.ui.components.BookmarkOverlayHost
import com.sandolpin.xivpin.ui.components.BottomBarItem
import com.sandolpin.xivpin.ui.components.FloatingBottomBar
import com.sandolpin.xivpin.ui.components.FloatingBottomBarHeight
import com.sandolpin.xivpin.ui.components.WorkStateHolder
import com.sandolpin.xivpin.ui.components.LocalWorkState
import com.sandolpin.xivpin.ui.components.NewIcon
import com.sandolpin.xivpin.ui.feature.detail.DetailPlaceholderScreen
import com.sandolpin.xivpin.ui.feature.detail.DetailScreen
import com.sandolpin.xivpin.ui.feature.home.HomeScreen
import com.sandolpin.xivpin.ui.feature.my.MyScreen
import com.sandolpin.xivpin.ui.feature.newest.NewScreen
import com.sandolpin.xivpin.ui.feature.search.SearchResultScreen
import com.sandolpin.xivpin.ui.feature.search.SearchScreen
import com.sandolpin.xivpin.ui.feature.comment.CommentsScreen
import com.sandolpin.xivpin.ui.feature.bookmark.BookmarkScreen
import com.sandolpin.xivpin.ui.feature.follow.FollowListScreen
import com.sandolpin.xivpin.ui.feature.notification.NotificationScreen
import com.sandolpin.xivpin.ui.feature.history.HistoryScreen
import com.sandolpin.xivpin.ui.feature.readinglist.ReadingListScreen
import com.sandolpin.xivpin.ui.feature.download.DownloadViewModel
import com.sandolpin.xivpin.ui.feature.download.DownloadsScreen
import com.sandolpin.xivpin.ui.feature.novel.NovelScreen
import com.sandolpin.xivpin.ui.feature.novel.NovelSeriesScreen
import com.sandolpin.xivpin.ui.feature.settings.SettingsCategory
import com.sandolpin.xivpin.ui.feature.settings.SettingsCategoryScreen
import com.sandolpin.xivpin.ui.feature.settings.SettingsScreen
import com.sandolpin.xivpin.core.datastore.NavTab
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Person
import com.sandolpin.xivpin.ui.feature.user.UserDetailScreen
import com.sandolpin.xivpin.ui.feature.viewer.ViewerScreen
import com.sandolpin.xivpin.ui.feature.user.UserWorksScreen
import kotlin.reflect.KClass

/** 下部バーに並べる1つの画面。 */
private class BarTab(
    val route: Route,
    val routeClass: KClass<out Route>,
    val item: BottomBarItem,
)

private val HomeBarTab = BarTab(
    Route.Home,
    Route.Home::class,
    BottomBarItem("ホーム") { tint -> Icon(Icons.Filled.Home, contentDescription = null, tint = tint) },
)
private val SearchBarTab = BarTab(
    Route.Search,
    Route.Search::class,
    BottomBarItem("検索") { tint -> Icon(Icons.Filled.Search, contentDescription = null, tint = tint) },
)

private fun NavTab.toBarTab(): BarTab = when (this) {
    NavTab.BOOKMARK -> BarTab(
        Route.Bookmark,
        Route.Bookmark::class,
        BottomBarItem("ブックマーク") { tint -> Icon(Icons.Filled.Bookmark, contentDescription = null, tint = tint) },
    )
    NavTab.NEW -> BarTab(
        Route.New,
        Route.New::class,
        BottomBarItem("新着") { tint -> NewIcon(tint) },
    )
    NavTab.MY -> BarTab(
        Route.My,
        Route.My::class,
        BottomBarItem("自分") { tint -> Icon(Icons.Filled.Person, contentDescription = null, tint = tint) },
    )
}

private const val FADE_MILLIS = 220

/** 「もう一度戻る」を受け付ける時間 */
private const val DOUBLE_BACK_MILLIS = 2_000L

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * ログイン後の画面全体。次の3つをここで組み立てる。
 * 1. 共有要素アニメーションの枠(SharedTransitionProvider)
 * 2. 画面遷移(NavHost)と、その上に重ねる浮いた下部バー
 * 3. ブックマークなど作品の状態の共有(LocalWorkState)とスナックバー
 */
@Composable
fun XivpinNavHost(userId: String) {
    val navController = rememberNavController()

    val workState: WorkStateViewModel = hiltViewModel()
    val overrides = workState.overrides.collectAsStateWithLifecycle()
    val followOverrides = workState.followOverrides.collectAsStateWithLifecycle()
    val privateKeys = workState.privateKeys.collectAsStateWithLifecycle()
    val readLaterKeys = workState.readLaterKeys.collectAsStateWithLifecycle()
    val holder = remember(workState, overrides, followOverrides, privateKeys, readLaterKeys) {
        WorkStateHolder(
            overrides = overrides,
            privateKeys = privateKeys,
            onToggleBookmark = workState::toggleBookmark,
            onLongPressBookmark = workState::openTagEditor,
            followOverrides = followOverrides,
            onToggleFollow = workState::toggleFollow,
            onShowMessage = workState::showMessage,
            readLaterKeys = readLaterKeys,
            onToggleReadLater = workState::toggleReadLater,
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(workState) {
        workState.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    // ダウンロードの完了・失敗の知らせも、同じスナックバーに出す
    val downloadViewModel: DownloadViewModel = hiltViewModel()
    LaunchedEffect(downloadViewModel) {
        downloadViewModel.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    // 自分の情報(ホームのアバター、マイ画面)
    val meViewModel: MeViewModel = hiltViewModel()
    val me by meViewModel.me.collectAsStateWithLifecycle()
    LaunchedEffect(userId) { meViewModel.load(userId) }

    // ログアウトなどでこの画面を離れるとき、前のアカウントの状態を持ち越さない
    DisposableEffect(workState, meViewModel) {
        onDispose {
            workState.reset()
            meViewModel.reset()
        }
    }

    // 外部のリンク(pixiv.net/artworks/123 など)から開かれたら、その作品・ユーザーを開く
    val deepLinks: DeepLinkViewModel = hiltViewModel()
    val pendingLink by deepLinks.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingLink) {
        val link = pendingLink ?: return@LaunchedEffect
        when (link) {
            is DeepLink.Work -> navController.navigate(
                Route.Detail(workId = link.id, isNovel = link.isNovel, origin = Origin.DEEP_LINK),
            )
            is DeepLink.User -> navController.navigate(
                Route.UserDetail(userId = link.id, origin = Origin.DEEP_LINK),
            )
        }
        deepLinks.consume()
    }

    CompositionLocalProvider(LocalWorkState provides holder) {
        SharedTransitionProvider {
            val backStackEntry by navController.currentBackStackEntryAsState()
            val destination = backStackEntry?.destination

            // バーの項目: ホーム・検索のあとに、設定で選んだ画面を、選んだ順に並べる
            val navTabs = LocalAppSettings.current.navTabs
            val barTabs = remember(navTabs) { listOf(HomeBarTab, SearchBarTab) + navTabs.map { it.toBarTab() } }

            val isMy = destination?.hasRoute(Route.My::class) == true
            // 「自分」をバーに出していないときは、マイ画面はホームから開く画面なので、バーではホームが選ばれた状態にする(設計画像どおり)
            val selectedIndex = barTabs.indexOfFirst { destination?.hasRoute(it.routeClass) == true }
                .let { found -> if (found < 0 && isMy) 0 else found }
            val barVisible = selectedIndex >= 0

            // ホームで戻る操作をしても、すぐにはアプリを閉じない。2回続けたときだけホーム画面へ戻る
            val isHomeRoot = destination?.hasRoute(Route.Home::class) == true
            val activity = LocalContext.current.findActivity()
            var lastBackMillis by remember { mutableLongStateOf(0L) }
            BackHandler(enabled = isHomeRoot) {
                val now = SystemClock.elapsedRealtime()
                if (now - lastBackMillis < DOUBLE_BACK_MILLIS) {
                    activity?.finish()
                } else {
                    lastBackMillis = now
                    holder.onShowMessage("もう一度戻る操作をしてホームへ")
                }
            }

            // Liquid Glass: バーの背後に見える画面(NavHost)を、バーが透かして使えるように記録する。
            // 画面が透明な部分は背景色で埋める(バーに穴が空いて見えないように)
            val backgroundColor = Xivpin.colors.background
            val glassBackdrop = rememberLayerBackdrop {
                drawRect(backgroundColor)
                drawContent()
            }
            val liquidGlass = LocalAppSettings.current.liquidGlassNav
            val glassAlpha = LocalAppSettings.current.glassOpacity / 100f

            Box(Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    modifier = Modifier.layerBackdrop(glassBackdrop),
                    startDestination = Route.Home,
                    enterTransition = { fadeIn(tween(FADE_MILLIS)) },
                    exitTransition = { fadeOut(tween(FADE_MILLIS)) },
                    // 戻る操作の途中(予測型戻る)で、指の動きに合わせて前の画面が見えてくる。
                    // 縮みながら消えると、戻っていることが分かりやすい
                    popEnterTransition = { fadeIn(tween(FADE_MILLIS)) + scaleIn(tween(FADE_MILLIS), initialScale = 0.96f) },
                    popExitTransition = { fadeOut(tween(FADE_MILLIS)) + scaleOut(tween(FADE_MILLIS), targetScale = 0.92f) },
                ) {
                    screen<Route.Home> {
                        HomeScreen(
                            avatarUrl = me?.profileImageUrls?.medium,
                            onOpenWork = { work, origin -> navController.openWork(work, origin) },
                            onOpenMy = { navController.navigate(Route.My) },
                            onOpenNotifications = { navController.navigate(Route.Notifications) },
                        )
                    }
                    screen<Route.Search> {
                        SearchScreen(
                            avatarUrl = me?.profileImageUrls?.medium,
                            onOpenMy = { navController.navigate(Route.My) },
                            onSearch = { word -> navController.navigate(Route.SearchResult(word)) },
                            onOpenSoon = { title -> navController.navigate(Route.Soon(title)) },
                        )
                    }
                    screen<Route.SearchResult> {
                        SearchResultScreen(
                            onBack = { navController.popBackStack() },
                            onEditQuery = {
                                // 検索トップから来たなら戻る(入力が残っている)。タグから来たなら検索トップへ
                                if (navController.previousBackStackEntry?.destination?.hasRoute(Route.Search::class) == true) {
                                    navController.popBackStack()
                                } else {
                                    navController.switchTab(Route.Search)
                                }
                            },
                            onOpenWork = { work, origin -> navController.openWork(work, origin) },
                        )
                    }
                    screen<Route.New> {
                        NewScreen(
                            avatarUrl = me?.profileImageUrls?.medium,
                            onOpenMy = { navController.navigate(Route.My) },
                            onOpenWork = { work, origin -> navController.openWork(work, origin) },
                        )
                    }
                    screen<Route.My> {
                        MyScreen(
                            me = me,
                            onBack = { navController.popBackStack() },
                            onOpenSoon = { title -> navController.navigate(Route.Soon(title)) },
                            onOpenReadingList = { navController.navigate(Route.ReadingList) },
                            onOpenFollowList = { isFollower ->
                                me?.let { navController.navigate(Route.FollowList(it.id, isFollower)) }
                            },
                            onOpenBookmark = { navController.navigate(Route.Bookmark) },
                            onOpenHistory = { navController.navigate(Route.History) },
                            onOpenSettings = { navController.navigate(Route.Settings) },
                            onOpenMyProfile = {
                                me?.let {
                                    navController.openUser(it.id, Origin.AVATAR_MY, it.profileImageUrls?.medium, it.name)
                                }
                            },
                        )
                    }
                    screen<Route.Settings> {
                        SettingsScreen(
                            onBack = { navController.popBackStack() },
                            onOpenCategory = { category -> navController.navigate(Route.SettingsDetail(category.name)) },
                        )
                    }
                    screen<Route.SettingsDetail> { entry ->
                        SettingsCategoryScreen(
                            category = SettingsCategory.fromKey(entry.toRoute<Route.SettingsDetail>().category),
                            onBack = { navController.popBackStack() },
                            onOpenDownloads = { navController.navigate(Route.Downloads) },
                        )
                    }
                    screen<Route.Downloads> {
                        DownloadsScreen(onBack = { navController.popBackStack() })
                    }
                    screen<Route.Soon> { entry ->
                        PlaceholderScreen(
                            name = entry.toRoute<Route.Soon>().title,
                            onBack = { navController.popBackStack() },
                        )
                    }
                    screen<Route.Detail> { entry ->
                        val route = entry.toRoute<Route.Detail>()
                        if (route.isNovel) {
                            NovelScreen(
                                route = route,
                                onBack = { navController.popBackStack() },
                                onOpenUser = { author ->
                                    navController.openUser(author.id, Origin.AVATAR_DETAIL, author.avatarUrl, author.name)
                                },
                                onOpenTag = { tag -> navController.navigate(Route.SearchResult(tag)) },
                                onOpenWork = { work, origin -> navController.openWork(work, origin) },
                                onOpenComments = { navController.navigate(Route.Comments(route.workId, true)) },
                                onOpenSeries = { id, title -> navController.navigate(Route.NovelSeries(id, title)) },
                            )
                        } else {
                            // 開いた一覧の並びがあるときは、横にスライドして、前後の作品へページごと切り替える
                            val pagerData: DetailPagerViewModel = hiltViewModel()
                            if (pagerData.pages == null) {
                                val pages = WorkSequence.pagesFor(route.workId)
                                pagerData.pages = pages
                                pagerData.page = pages.indexOfFirst { it.id == route.workId }.coerceAtLeast(0)
                            }
                            val pages = pagerData.pages.orEmpty()

                            @Composable
                            fun DetailPage(pageRoute: Route.Detail) {
                                DetailScreen(
                                    route = pageRoute,
                                    onBack = { navController.popBackStack() },
                                    onOpenWork = { work, origin -> navController.openWork(work, origin) },
                                    onOpenUser = { author ->
                                        navController.openUser(author.id, Origin.AVATAR_DETAIL, author.avatarUrl, author.name)
                                    },
                                    onOpenComments = { navController.navigate(Route.Comments(pageRoute.workId, pageRoute.isNovel)) },
                                    onOpenTag = { tag -> navController.navigate(Route.SearchResult(tag)) },
                                    onOpenViewer = { workId, page -> navController.navigate(Route.Viewer(workId, page)) },
                                )
                            }

                            if (pages.size <= 1) {
                                DetailPage(route)
                            } else {
                                val pagerState = rememberPagerState(initialPage = pagerData.page) { pages.size }
                                LaunchedEffect(pagerState) {
                                    snapshotFlow { pagerState.currentPage }.collect { pagerData.page = it }
                                }
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxSize(),
                                    // 動いている間だけ隣のページを作る(読み込みを増やさない)
                                    beyondViewportPageCount = 0,
                                    key = { pages[it].id },
                                ) { index ->
                                    val work = pages[index]
                                    androidx.compose.runtime.CompositionLocalProvider(
                                        com.sandolpin.xivpin.ui.navigation.LocalSharedTargetEnabled provides
                                            (index == pagerState.currentPage),
                                    ) {
                                    DetailPage(
                                        if (work.id == route.workId) {
                                            route
                                        } else {
                                            route.copy(
                                                workId = work.id,
                                                isNovel = false,
                                                thumbnailUrl = work.thumbnailUrl,
                                                aspectRatio = work.aspectRatio,
                                            )
                                        },
                                    )
                                    }
                                }
                            }
                        }
                    }
                    screen<Route.Bookmark> {
                        BookmarkScreen(
                            avatarUrl = me?.profileImageUrls?.medium,
                            onOpenWork = { work, origin -> navController.openWork(work, origin) },
                            onOpenMy = {
                                // マイ画面から開いたときは戻る。バーから開いたときは、マイ画面を開く
                                if (navController.previousBackStackEntry?.destination?.hasRoute(Route.My::class) == true) {
                                    navController.popBackStack()
                                } else {
                                    navController.navigate(Route.My)
                                }
                            },
                        )
                    }
                    screen<Route.Notifications> {
                        NotificationScreen(
                            onBack = { navController.popBackStack() },
                            onOpenWork = { workId, isNovel, thumb ->
                                navController.navigate(
                                    Route.Detail(
                                        workId = workId,
                                        isNovel = isNovel,
                                        origin = scopedOrigin(Origin.NOTIFICATION, navController.currentBackStackEntry?.id),
                                        thumbnailUrl = thumb,
                                    ),
                                )
                            },
                            onOpenUser = { userId -> navController.openUser(userId, Origin.AVATAR_DETAIL, null, null) },
                        )
                    }
                    screen<Route.FollowList> {
                        FollowListScreen(
                            onBack = { navController.popBackStack() },
                            onOpenUser = { user ->
                                navController.openUser(user.id, Origin.AVATAR_DETAIL, user.avatarUrl, user.name)
                            },
                            onOpenWork = { work, origin -> navController.openWork(work, origin) },
                        )
                    }
                    screen<Route.NovelSeries> {
                        NovelSeriesScreen(
                            onBack = { navController.popBackStack() },
                            onOpenWork = { work, origin -> navController.openWork(work, origin) },
                        )
                    }
                    screen<Route.ReadingList> {
                        ReadingListScreen(
                            onBack = { navController.popBackStack() },
                            onOpenWork = { work, origin -> navController.openWork(work, origin) },
                        )
                    }
                    screen<Route.History> {
                        HistoryScreen(
                            onBack = { navController.popBackStack() },
                            onOpenWork = { work, origin -> navController.openWork(work, origin) },
                        )
                    }
                    screen<Route.Comments> {
                        CommentsScreen(
                            myUserId = me?.id,
                            onBack = { navController.popBackStack() },
                            onOpenUser = { userId, avatarUrl, name ->
                                navController.openUser(userId, Origin.AVATAR_DETAIL, avatarUrl, name)
                            },
                        )
                    }
                    screen<Route.Viewer> { entry ->
                        ViewerScreen(
                            startPage = entry.toRoute<Route.Viewer>().startPage,
                            onBack = { navController.popBackStack() },
                        )
                    }
                    screen<Route.UserDetail> { entry ->
                        val route = entry.toRoute<Route.UserDetail>()
                        UserDetailScreen(
                            route = route,
                            isMe = route.userId == userId.toLongOrNull(),
                            onBack = { navController.popBackStack() },
                            onOpenWork = { work, origin -> navController.openWork(work, origin) },
                            onOpenList = { kind, title ->
                                navController.navigate(Route.UserWorks(route.userId, kind, title))
                            },
                        )
                    }
                    screen<Route.UserWorks> { entry ->
                        UserWorksScreen(
                            route = entry.toRoute<Route.UserWorks>(),
                            onBack = { navController.popBackStack() },
                            onOpenWork = { work, origin -> navController.openWork(work, origin) },
                        )
                    }
                }

                AnimatedVisibility(
                    visible = barVisible,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        // 共有要素(動いているカード)より手前に描く
                        .aboveSharedElements(),
                    enter = fadeIn() + slideInVertically { it },
                    exit = fadeOut() + slideOutVertically { it },
                ) {
                    FloatingBottomBar(
                        items = barTabs.map { it.item },
                        selectedIndex = selectedIndex,
                        onSelect = { index -> navController.switchTab(barTabs[index].route) },
                        backdrop = if (liquidGlass) glassBackdrop else null,
                        glassAlpha = glassAlpha,
                    )
                }

                // ブックマークの吹き出し・ダイアログ(バーの上、スナックバーの下に重ねる)
                val bookmarkOverlay by workState.overlay.collectAsStateWithLifecycle()
                BackHandler(enabled = bookmarkOverlay != null) { workState.dismissOverlay() }
                BookmarkOverlayHost(
                    overlay = bookmarkOverlay,
                    onDismiss = workState::dismissOverlay,
                    onConfirmRemove = workState::confirmRemove,
                    onConfirmUnfollow = workState::confirmUnfollow,
                    onRequestRemove = workState::requestRemove,
                    onChangeRestrict = workState::changeRestrictAfterAdd,
                    onSaveFromEditor = workState::saveFromEditor,
                    onOpenBookmarkScreen = {
                        workState.dismissOverlay()
                        navController.navigate(Route.Bookmark) { launchSingleTop = true }
                    },
                    onOpenWork = { work ->
                        workState.dismissOverlay()
                        navController.openWork(work, Origin.BOOKMARK_DIALOG)
                    },
                )

                SnackbarHost(
                    hostState = snackbarHostState,
                    snackbar = { data -> Snackbar(data, shape = RoundedCornerShape(16.dp)) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = if (barVisible) FloatingBottomBarHeight else 0.dp),
                )
            }
        }
    }
}

/**
 * 画面を1つ登録する。登録した画面の中身に、共有要素アニメーション用の「いまの遷移の枠」を配る。
 */
private inline fun <reified T : Any> NavGraphBuilder.screen(
    noinline content: @Composable (NavBackStackEntry) -> Unit,
) {
    composable<T> { entry ->
        CompositionLocalProvider(
            LocalNavAnimatedScope provides this,
            LocalScreenId provides entry.id,
        ) {
            content(entry)
        }
    }
}

private fun NavController.openUser(userId: Long, origin: String, avatarUrl: String?, name: String?) {
    // 開いた画面の印を足す(共有要素が、開いた画面のアイコンとだけつながるように)
    val scoped = scopedOrigin(origin, currentBackStackEntry?.id)
    navigate(Route.UserDetail(userId = userId, origin = scoped, avatarUrl = avatarUrl, name = name))
}

private fun NavController.openWork(work: WorkItem, origin: String) {
    navigate(
        Route.Detail(
            workId = work.id,
            isNovel = work.isNovel,
            // 開いた画面の印を足す(共有要素が、開いた画面のサムネイルとだけつながるように)
            origin = scopedOrigin(origin, currentBackStackEntry?.id),
            thumbnailUrl = work.thumbnailUrl,
            aspectRatio = work.aspectRatio,
        ),
    )
}

/** 下部バーでのタブ切り替え。各タブのスクロール位置などを保存し、戻ったときに復元する。 */
private fun NavController.switchTab(route: Route) {
    // 下のバーで画面を切り替えたときは、開いた画面の一覧がもう一度、順番に出るようにする
    StaggerReplay.bump()
    // マイ画面(ホームから開く画面)が開いたまま切り替えると、そのタブの履歴に残り、
    // あとでそのタブへ戻ったときにマイ画面が出てしまう。先に閉じて、タブの一番上の画面だけを残す
    val onMy = currentBackStackEntry?.destination?.hasRoute(Route.My::class) == true
    // いまマイ画面で「自分」のタブを押したときは、何もしない
    if (onMy && route == Route.My) return
    if (onMy) {
        popBackStack()
    }
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
