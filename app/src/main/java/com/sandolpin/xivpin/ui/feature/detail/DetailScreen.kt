package com.sandolpin.xivpin.ui.feature.detail

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import com.sandolpin.xivpin.ui.components.bookmarkClickable
import com.sandolpin.xivpin.ui.components.DynamicBackdrop
import com.sandolpin.xivpin.ui.components.DynamicStyle
import com.sandolpin.xivpin.ui.components.ErrorView
import com.sandolpin.xivpin.ui.components.FloatingBottomBarHeight
import com.sandolpin.xivpin.ui.components.FollowButton
import com.sandolpin.xivpin.ui.components.LoadingFooter
import com.sandolpin.xivpin.ui.components.LocalAppSettings
import com.sandolpin.xivpin.ui.components.LocalCardAlpha
import com.sandolpin.xivpin.ui.components.LocalWorkState
import com.sandolpin.xivpin.ui.components.SquareWorkThumb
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
private const val INITIAL_PAGE_COUNT = 5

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
    viewModel: DetailViewModel = hiltViewModel(),
) {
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

    Box(modifier = Modifier.fillMaxSize()) {
        if (dynamicOn) {
            DynamicBackdrop(colors = paletteColors, strength = appSettings.dynamicStrength)
        }
        when (val current = state) {
            is DetailUiState.Success -> {
                val related = viewModel.related.collectAsLazyPagingItems()
                val userWorks by viewModel.userWorks.collectAsStateWithLifecycle()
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
                        top = 0.dp,
                        bottom = floatingBarContentPadding().calculateBottomPadding(),
                    ),
                    // 上に別の内容がある一覧なので、引っ張って更新はしない
                    pullToRefresh = false,
                    stagger = false,
                    header = {
                        DetailHeader(
                            route = route,
                            detail = current.detail,
                            userWorks = userWorks,
                            onOpenWork = onOpenWork,
                            onOpenUser = onOpenUser,
                            onOpenComments = onOpenComments,
                            onOpenTag = onOpenTag,
                            onOpenViewer = { page -> onOpenViewer(current.detail.item.id, page) },
                            dynamic = dynamic,
                        )
                    },
                )
                }
                DetailActionBar(
                    item = current.detail.item,
                    onDownload = { startDownload(current.detail) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            // 読み込み中・失敗: 一覧の小さい画像を先頭に出しておく(開くアニメーションがつながる)
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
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

        BackButton(onBack = onBack, modifier = Modifier.align(Alignment.TopStart))
    }
}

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
) {
    val item = detail.item
    var expanded by rememberSaveable { mutableStateOf(false) }
    val pages = detail.pageUrlsFor(LocalAppSettings.current.previewQuality)
    val shownPages = if (expanded) pages else pages.take(INITIAL_PAGE_COUNT)

    Column(modifier = Modifier.fullBleed(GridSideInset)) {
        // 1枚目。一覧のカードと共有要素アニメーションでつながる
        HeroImage(
            route = route,
            largeUrl = pages.firstOrNull(),
            aspect = detail.firstPageAspect,
            onClick = { onOpenViewer(0) },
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
        if (!expanded && pages.size > INITIAL_PAGE_COUNT) {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text("残り${pages.size - INITIAL_PAGE_COUNT}枚を表示")
            }
        }

        Column(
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
                    style = MaterialTheme.typography.headlineSmall.withDynamic(dynamic),
                    fontWeight = FontWeight.Bold,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Stat(Icons.Filled.Visibility, detail.viewCount.toString(), dynamic)
                    Stat(Icons.Filled.Favorite, detail.bookmarkCount.toString(), dynamic)
                    Stat(Icons.Filled.CalendarMonth, detail.createdAt, dynamic)
                }

                if (detail.caption.isNotBlank()) {
                    Text(
                        text = detail.caption,
                        style = MaterialTheme.typography.bodyMedium.withDynamic(dynamic),
                        color = baseText.copy(alpha = SubtleTextAlpha),
                    )
                }

                if (detail.tags.isNotEmpty()) {
                    TagList(tags = detail.tags, panelColor = panelColor, onTagClick = onOpenTag)
                }

                AuthorCard(
                    detail = detail,
                    userWorks = userWorks,
                    onOpenUser = onOpenUser,
                    onOpenWork = onOpenWork,
                    panelColor = panelColor,
                    subTextColor = baseText.copy(alpha = SubtleTextAlpha),
                )

                CommentRow(count = detail.commentCount, lineColor = lineColor, onClick = onOpenComments)

                Row(
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "関連作品",
                    style = MaterialTheme.typography.titleMedium.withDynamic(dynamic),
                    fontWeight = FontWeight.Bold,
                    color = baseText,
                )
                Spacer(Modifier.width(12.dp))
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    thickness = 2.dp,
                    color = lineColor,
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
private fun TagList(tags: List<String>, panelColor: Color, onTagClick: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tags.forEach { tag ->
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(panelColor)
                    .clickable { onTagClick(tag) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Sell, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(text = tag, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** 作者のカード。アイコン・名前・フォローボタンと、最近の作品4件。 */
@Composable
private fun AuthorCard(
    detail: IllustDetail,
    userWorks: List<WorkItem>,
    onOpenUser: (WorkAuthor) -> Unit,
    onOpenWork: (WorkItem, String) -> Unit,
    panelColor: Color,
    subTextColor: Color,
) {
    val author = detail.author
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
            FollowButton(userId = author.id, serverFollowed = author.isFollowed)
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
private fun CommentRow(count: Int, lineColor: Color, onClick: () -> Unit) {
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

/** 画面下に浮かぶ、ダウンロード・共有・ブックマークのバー。 */
@Composable
private fun DetailActionBar(
    item: WorkItem,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Surface(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = (FloatingBottomBarHeight - 60.dp).coerceAtLeast(0.dp)),
        shape = CircleShape,
        color = Xivpin.colors.card,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier.padding(6.dp),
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
        Icon(
            imageVector = if (bookmarked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (bookmarked) "ブックマークを解除" else "ブックマーク",
            tint = if (bookmarked) Color.White else heart,
        )
    }
}
