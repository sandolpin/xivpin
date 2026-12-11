package com.sandolpin.xivpin.ui.feature.novel

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.ui.components.CollapsibleText
import com.sandolpin.xivpin.ui.components.LocalAppSettings
import com.sandolpin.xivpin.ui.components.NovelCard
import com.sandolpin.xivpin.ui.components.SpecialTagChip
import com.sandolpin.xivpin.ui.components.splitSpecialTags
import com.sandolpin.xivpin.ui.feature.detail.AuthorCard
import com.sandolpin.xivpin.ui.feature.detail.CommentRow
import com.sandolpin.xivpin.ui.navigation.Origin
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sandolpin.xivpin.data.model.NovelBlock
import com.sandolpin.xivpin.data.model.NovelDetail
import com.sandolpin.xivpin.data.model.WorkAuthor
import com.sandolpin.xivpin.ui.components.AvatarImage
import com.sandolpin.xivpin.ui.components.ErrorView
import com.sandolpin.xivpin.ui.components.LocalWorkState
import com.sandolpin.xivpin.ui.components.HeartWithLock
import com.sandolpin.xivpin.ui.components.bookmarkClickable
import com.sandolpin.xivpin.ui.components.rememberIsPrivate
import com.sandolpin.xivpin.ui.components.rememberIsBookmarked
import com.sandolpin.xivpin.ui.navigation.Route
import com.sandolpin.xivpin.ui.navigation.workSharedElementTarget
import com.sandolpin.xivpin.ui.theme.Xivpin
import java.text.NumberFormat

private val NumberFmt = NumberFormat.getIntegerInstance()

/**
 * 小説の閲覧画面。設計画像どおり、上に 表紙・タイトル・作者・シリーズ・数字・タグ・概要、
 * その下に本文を同じ画面で続けて表示し、画面下の進捗バーに読んだ位置(%)を出す。
 * 本文は横書きのみ(縦書きは未対応)。
 */
@Composable
fun NovelScreen(
    route: Route.Detail,
    onBack: () -> Unit,
    onOpenUser: (WorkAuthor) -> Unit,
    onOpenTag: (String) -> Unit,
    onOpenWork: (WorkItem, String) -> Unit,
    onOpenComments: () -> Unit,
    onOpenSeries: (seriesId: Long, title: String) -> Unit,
    viewModel: NovelViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val body by viewModel.body.collectAsStateWithLifecycle()
    val userWorks by viewModel.userWorks.collectAsStateWithLifecycle()
    val related = viewModel.related.collectAsLazyPagingItems()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val settings = LocalAppSettings.current

    // 本文が終わる位置(一覧の何番目か)。0番が上の情報、その次から本文、そのあとに「本文の終わり」の印が入る
    val bodyEndIndex = 1 + ((body as? NovelBodyState.Success)?.blocks?.size ?: 1)

    // 読み進めた割合(%)。上の情報から本文の終わりまでを0〜100%とする(関連作品などは含めない)
    val progress by remember(bodyEndIndex) {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            if (first >= bodyEndIndex) {
                100
            } else {
                val info = listState.layoutInfo.visibleItemsInfo.firstOrNull()
                val fraction = if (info != null && info.size > 0) (-info.offset.toFloat() / info.size).coerceIn(0f, 1f) else 0f
                (((first + fraction) / bodyEndIndex) * 100).toInt().coerceIn(0, 100)
            }
        }
    }
    // 本文を通り過ぎて、関連作品などに移ったら、進捗バーは隠す
    val showPill by remember(bodyEndIndex) {
        derivedStateOf {
            state is NovelUiState.Success && body is NovelBodyState.Success && listState.firstVisibleItemIndex < bodyEndIndex
        }
    }

    // バーのスライド操作。0〜1の位置を、一覧のスクロール位置に直す
    val onSeek: (Float) -> Unit = { fraction ->
        val target = fraction.coerceIn(0f, 1f) * bodyEndIndex
        val index = target.toInt().coerceAtMost(bodyEndIndex - 1)
        val rest = target - index
        scope.launch {
            val size = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.size ?: 0
            listState.scrollToItem(index, (size * rest).toInt())
        }
    }

    // 進捗バーのガラスが映す、本文の画面
    val backdrop = rememberLayerBackdrop()

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().layerBackdrop(backdrop).background(Xivpin.colors.background)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp),
            ) {
                when (val current = state) {
                    is NovelUiState.Success -> item(key = "header") {
                        Header(route, current.detail, onOpenUser, onOpenTag)
                    }

                    is NovelUiState.Error -> {
                        item(key = "header_cover") { Cover(route, Modifier.statusBarsPadding().padding(top = 48.dp)) }
                        item(key = "error") { ErrorView(message = current.message, onRetry = viewModel::load) }
                    }

                    NovelUiState.Loading -> item(key = "header_cover") {
                        Cover(route, Modifier.statusBarsPadding().padding(top = 48.dp))
                    }
                }

                val current = state
                if (current is NovelUiState.Success) {
                    bodyItems(body, viewModel::loadBody)
                    item(key = "body_end") { Spacer(Modifier.height(32.dp)) }
                    footerItems(
                        detail = current.detail,
                        userWorks = userWorks,
                        related = related,
                        onOpenUser = onOpenUser,
                        onOpenWork = onOpenWork,
                        onOpenComments = onOpenComments,
                        onOpenSeries = onOpenSeries,
                    )
                }
            }
        }

        IconButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(4.dp),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る", tint = Xivpin.colors.onBackground)
        }

        AnimatedVisibility(
            visible = showPill,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            ProgressPill(
                percent = progress,
                backdrop = backdrop,
                glass = settings.liquidGlassNav,
                glassAlpha = settings.glassOpacity / 100f,
                onSeek = onSeek,
            )
        }
    }
}

/** 本文の下に並べるもの: シリーズ、ユーザーのボックス、コメント、関連作品。 */
private fun androidx.compose.foundation.lazy.LazyListScope.footerItems(
    detail: NovelDetail,
    userWorks: List<WorkItem>,
    related: androidx.paging.compose.LazyPagingItems<WorkItem>,
    onOpenUser: (WorkAuthor) -> Unit,
    onOpenWork: (WorkItem, String) -> Unit,
    onOpenComments: () -> Unit,
    onOpenSeries: (Long, String) -> Unit,
) {
    val seriesId = detail.seriesId
    val seriesTitle = detail.seriesTitle
    if (seriesId != null && seriesTitle != null) {
        item(key = "series") {
            SeriesCard(
                item = detail.item,
                seriesTitle = seriesTitle,
                prev = detail.seriesPrev,
                next = detail.seriesNext,
                onOpenSeries = { onOpenSeries(seriesId, seriesTitle) },
                onOpenWork = { onOpenWork(it, Origin.NOVEL_SERIES) },
            )
        }
    }
    item(key = "author") {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            AuthorCard(
                author = detail.author,
                userWorks = userWorks,
                onOpenUser = onOpenUser,
                onOpenWork = onOpenWork,
                panelColor = Xivpin.colors.panel,
                subTextColor = Xivpin.colors.subText,
            )
        }
    }
    item(key = "comments") {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            CommentRow(count = detail.commentCount, lineColor = Xivpin.colors.divider, onClick = onOpenComments)
        }
    }
    item(key = "related_header") {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("関連作品", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(12.dp))
            HorizontalDivider(modifier = Modifier.weight(1f), thickness = 2.dp, color = Xivpin.colors.divider)
        }
    }
    items(count = related.itemCount, key = related.itemKey { it.stableKey }) { index ->
        val work = related[index]
        if (work != null) {
            NovelCard(item = work, origin = Origin.DETAIL_RELATED, onClick = { onOpenWork(work, Origin.DETAIL_RELATED) })
        }
    }
}

/** シリーズ小説のカード。シリーズ名を押すとシリーズの一覧、次の話・前の話・読書リストへの追加ができる。 */
@Composable
private fun SeriesCard(
    item: WorkItem,
    seriesTitle: String,
    prev: WorkItem?,
    next: WorkItem?,
    onOpenSeries: () -> Unit,
    onOpenWork: (WorkItem) -> Unit,
) {
    val holder = LocalWorkState.current
    val inList = item.stableKey in holder.readLaterKeys.value
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(28.dp),
        color = Xivpin.colors.card,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("シリーズ", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = seriesTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onOpenSeries)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            if (next != null) SeriesButton(label = "次の話", title = next.title, filled = true) { onOpenWork(next) }
            if (prev != null) SeriesButton(label = "前の話", title = prev.title, filled = false) { onOpenWork(prev) }
            SeriesButton(label = null, title = if (inList) "読書リストから外す" else "読書リストに追加", filled = false) {
                holder.onToggleReadLater(item)
            }
        }
    }
}

/** シリーズカードの横長ボタン。label があれば、題名の左に小さく添える。 */
@Composable
private fun SeriesButton(label: String?, title: String, filled: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val contentColor = if (filled) MaterialTheme.colorScheme.onPrimary else Xivpin.colors.onBackground
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .then(
                if (filled) Modifier.background(accent) else Modifier.border(BorderStroke(1.5.dp, Xivpin.colors.onBackground.copy(alpha = 0.8f)), CircleShape),
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (label == null) Arrangement.Center else Arrangement.Start,
    ) {
        if (label != null) {
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = contentColor)
            Spacer(Modifier.width(14.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun Cover(route: Route.Detail, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        AsyncImage(
            model = route.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(140.dp)
                .height(186.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Xivpin.colors.placeholder)
                .workSharedElementTarget(route.workId, route.isNovel, route.origin),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Header(
    route: Route.Detail,
    detail: NovelDetail,
    onOpenUser: (WorkAuthor) -> Unit,
    onOpenTag: (String) -> Unit,
) {
    val item = detail.item
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Cover(route, Modifier.statusBarsPadding().padding(top = 48.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            text = item.title,
            style = com.sandolpin.xivpin.ui.components.workTitleStyle(MaterialTheme.typography.titleLarge).copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .clickable(role = Role.Button) { onOpenUser(detail.author) }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AvatarImage(url = detail.author.avatarUrl, size = 28.dp)
            Text(detail.author.name, style = MaterialTheme.typography.bodyMedium, color = Xivpin.colors.subText)
        }
        detail.seriesTitle?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = Xivpin.colors.subText, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            HeartStat(item, detail.bookmarkCount)
            Stat(Icons.Filled.Visibility, NumberFmt.format(detail.viewCount))
            Stat(Icons.Filled.Description, "${NumberFmt.format(detail.textLength)}文字")
        }
        Spacer(Modifier.height(16.dp))
        if (detail.tags.isNotEmpty() || item.isR18) {
            val (special, normalTags) = remember(item, detail.tags) { splitSpecialTags(item, detail.tags) }
            val savedModel = androidx.hilt.navigation.compose.hiltViewModel<com.sandolpin.xivpin.ui.components.SavedTagsViewModel>()
            val saved by savedModel.saved.collectAsStateWithLifecycle()
            val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                special.forEach { SpecialTagChip(it) { onOpenTag(it.label) } }
                normalTags.forEach { tag ->
                    val isSaved = tag in saved
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Xivpin.colors.panel)
                            .combinedClickable(
                                role = Role.Button,
                                onClick = { onOpenTag(tag) },
                                onLongClick = {
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                    savedModel.toggle(tag)
                                },
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(if (isSaved) Icons.Filled.Bookmark else Icons.Filled.LocalOffer, null, tint = Xivpin.colors.subText, modifier = Modifier.size(16.dp))
                        Text(tag, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        if (detail.caption.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = Xivpin.colors.background,
                border = BorderStroke(1.dp, Xivpin.colors.divider),
            ) {
                // 3行を超える概要は折りたたむ(タップで全文)
                CollapsibleText(
                    text = detail.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Xivpin.colors.subText,
                    modifier = Modifier.padding(12.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
        }
        // タグ・概要と本文のあいだの区切り線
        HorizontalDivider(color = Xivpin.colors.divider)
        Spacer(Modifier.height(16.dp))
    }
}

/** 数字の1つ。 */
@Composable
private fun Stat(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, null, tint = Xivpin.colors.subText)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Xivpin.colors.subText)
    }
}

/** ハートの数字。押すとブックマークの切り替え(設計画像にボタンが無いので、ここを兼ねさせている)。 */
@Composable
private fun HeartStat(item: com.sandolpin.xivpin.data.model.WorkItem, count: Int) {
    val holder = LocalWorkState.current
    val bookmarked by rememberIsBookmarked(item)
    // 自分が押した分は、数にも反映する
    val shown = count + (if (bookmarked && !item.isBookmarked) 1 else 0) - (if (!bookmarked && item.isBookmarked) 1 else 0)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .bookmarkClickable(item)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HeartWithLock(
            bookmarked = bookmarked,
            isPrivate = rememberIsPrivate(item).value,
            tint = if (bookmarked) Xivpin.colors.heart else Xivpin.colors.subText,
            size = 24.dp,
            contentDescription = if (bookmarked) "ブックマークを解除" else "ブックマーク",
        )
        Text(NumberFmt.format(shown.coerceAtLeast(0)), style = MaterialTheme.typography.bodyMedium, color = Xivpin.colors.subText)
    }
}

/** 本文の部分。読み込み中・失敗のときも、その場所に出す。 */
private fun androidx.compose.foundation.lazy.LazyListScope.bodyItems(body: NovelBodyState, onRetry: () -> Unit) {
    when (body) {
        NovelBodyState.Loading -> item(key = "body_loading") {
            Text(
                text = "本文を読み込み中…",
                style = MaterialTheme.typography.bodyMedium,
                color = Xivpin.colors.subText,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
        }

        is NovelBodyState.Error -> item(key = "body_error") {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(body.message, style = MaterialTheme.typography.bodyMedium, color = Xivpin.colors.error)
                TextButton(onClick = onRetry) { Text("再試行") }
            }
        }

        is NovelBodyState.Success -> {
            items(body.blocks.size, key = { "block_$it" }) { index ->
                when (val block = body.blocks[index]) {
                    is NovelBlock.Text -> Text(
                        text = block.text,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = MaterialTheme.typography.bodyLarge.fontSize * 1.8f),
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )

                    is NovelBlock.Chapter -> Text(
                        text = block.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    )

                    NovelBlock.PageBreak -> HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
                        color = Xivpin.colors.divider,
                    )

                    is NovelBlock.Image -> AsyncImage(
                        model = block.url,
                        contentDescription = null,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

/**
 * 画面下に浮かぶ進捗バー(Liquid Glass)。背後の本文を透かして、ぼかし・屈折させる。
 * バーの上をなぞる(タップ・ドラッグ)と、その位置まで本文がスクロールする。
 * 設定で Liquid Glass をオフにしているときは、ふつうの白い(黒い)バー。
 */
@Composable
private fun ProgressPill(
    percent: Int,
    backdrop: Backdrop,
    glass: Boolean,
    glassAlpha: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(26.dp)
    val tint = Xivpin.colors.background
    var pressed by remember { mutableStateOf(false) }
    val press by animateFloatAsState(if (pressed) 1f else 0f, label = "pillPress")
    val seek by rememberUpdatedState(onSeek)
    val trackColor = Xivpin.colors.onBackground.copy(alpha = 0.25f)
    val fillColor = Xivpin.colors.onBackground

    val base = modifier
        .navigationBarsPadding()
        .padding(bottom = 16.dp)
        .fillMaxWidth(0.72f)
        .height(52.dp + 6.dp * press)
    val surface = if (glass) {
        base.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(8.dp.toPx())
                lens(16.dp.toPx(), 16.dp.toPx())
            },
            onDrawSurface = { drawRect(tint.copy(alpha = glassAlpha)) },
        )
    } else {
        base
            .shadow(4.dp, shape)
            .background(Xivpin.colors.card, shape)
            .border(BorderStroke(1.dp, Xivpin.colors.divider), shape)
    }

    Row(
        modifier = surface.padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "$percent%",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.width(44.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(36.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset -> seek((offset.x / size.width).coerceIn(0f, 1f)) }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset -> pressed = true; seek((offset.x / size.width).coerceIn(0f, 1f)) },
                        onDragEnd = { pressed = false },
                        onDragCancel = { pressed = false },
                    ) { change, _ ->
                        change.consume()
                        seek((change.position.x / size.width).coerceIn(0f, 1f))
                    }
                }
                .drawBehind {
                    val h = 4.dp.toPx()
                    val y = size.height / 2
                    val fillW = size.width * percent / 100f
                    drawRoundRect(trackColor, Offset(0f, y - h / 2), Size(size.width, h), CornerRadius(h / 2))
                    drawRoundRect(fillColor, Offset(0f, y - h / 2), Size(fillW, h), CornerRadius(h / 2))
                    // 指で触れているあいだは、つまみが大きくなる
                    drawCircle(fillColor, radius = (6.dp.toPx() + 3.dp.toPx() * press), center = Offset(fillW, y))
                },
        )
    }
}
