package com.sandolpin.xivpin.ui.feature.novel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.sandolpin.xivpin.ui.components.bookmarkClickable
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
    viewModel: NovelViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val body by viewModel.body.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    // 読み進めた割合(%)。一番下まで来たら100%
    val progress by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            when {
                total == 0 -> 0
                !listState.canScrollForward -> 100
                else -> {
                    val first = info.visibleItemsInfo.firstOrNull()
                    val fraction = if (first != null && first.size > 0) {
                        -first.offset.toFloat() / first.size
                    } else {
                        0f
                    }
                    (((listState.firstVisibleItemIndex + fraction.coerceIn(0f, 1f)) / total) * 100).toInt().coerceIn(0, 99)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Xivpin.colors.background)) {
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

            if (state is NovelUiState.Success) bodyItems(body, viewModel::loadBody)
        }

        IconButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(4.dp),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る", tint = Xivpin.colors.onBackground)
        }

        ProgressPill(progress, Modifier.align(Alignment.BottomCenter))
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
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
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
        if (detail.tags.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                detail.tags.forEach { tag ->
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Xivpin.colors.panel)
                            .clickable(role = Role.Button) { onOpenTag(tag) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.LocalOffer, null, tint = Xivpin.colors.subText, modifier = Modifier.size(16.dp))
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
                Text(
                    text = detail.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Xivpin.colors.subText,
                    modifier = Modifier.padding(12.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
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
        Icon(
            imageVector = if (bookmarked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (bookmarked) "ブックマークを解除" else "ブックマーク",
            tint = if (bookmarked) Xivpin.colors.heart else Xivpin.colors.subText,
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

/** 画面下に浮かぶ進捗バー。 */
@Composable
private fun ProgressPill(percent: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.navigationBarsPadding().padding(bottom = 16.dp).fillMaxWidth(0.72f),
        shape = RoundedCornerShape(14.dp),
        color = Xivpin.colors.card,
        border = BorderStroke(1.dp, Xivpin.colors.divider),
        shadowElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("$percent%", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            LinearProgressIndicator(
                progress = { percent / 100f },
                modifier = Modifier.weight(1f),
                color = Xivpin.colors.onBackground,
                trackColor = Xivpin.colors.divider,
            )
        }
    }
}
