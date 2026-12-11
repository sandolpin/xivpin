package com.sandolpin.xivpin.ui.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sandolpin.xivpin.data.model.BookmarkTag
import com.sandolpin.xivpin.data.model.TrendTag
import com.sandolpin.xivpin.ui.components.AvatarImage
import com.sandolpin.xivpin.ui.components.PillTabRow
import com.sandolpin.xivpin.ui.components.Staggered
import com.sandolpin.xivpin.ui.components.scrollbar
import com.sandolpin.xivpin.ui.components.rememberStagger
import com.sandolpin.xivpin.ui.components.WorkTab
import com.sandolpin.xivpin.ui.components.floatingBarContentPadding
import com.sandolpin.xivpin.ui.theme.Xivpin

private val TrendTabs = listOf(
    WorkTab("イラスト", Icons.Outlined.Image),
    WorkTab("小説", Icons.Outlined.AutoStories),
)

/** 検索トップで出す履歴の件数。 */
private const val HISTORY_COUNT = 3

/** 入力中に出す検索候補の件数。 */
private const val SUGGESTION_COUNT = 10

private const val TREND_COLUMNS = 3

/**
 * 検索トップ(設計画像)。上に入力欄と自分のアバター。
 * 入力が空のときは「履歴(3件)・ブックマークタブ・人気タグ」、文字を入れると「検索候補(10件)」に切り替わる。
 *
 * @param onSearch 検索する(結果画面を開く)
 * @param onOpenSoon まだ作っていない画面を開く。引数は見出し
 */
@Composable
fun SearchScreen(
    avatarUrl: String?,
    onOpenMy: () -> Unit,
    onSearch: (String) -> Unit,
    onOpenSoon: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val historyWords by viewModel.historyWords.collectAsStateWithLifecycle()
    val savedTags by viewModel.savedTags.collectAsStateWithLifecycle()
    val trendIllust by viewModel.trendIllust.collectAsStateWithLifecycle()
    val trendNovel by viewModel.trendNovel.collectAsStateWithLifecycle()
    var trendTab by rememberSaveable { mutableIntStateOf(0) }

    val search = { word: String ->
        if (word.isNotBlank()) {
            viewModel.submit(word)
            onSearch(word.trim())
        }
    }

    Column(modifier = Modifier.statusBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchInputField(
                value = query,
                onValueChange = { viewModel.query.value = it },
                onSearch = { search(query) },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = "マイアカウント", onClick = onOpenMy),
                contentAlignment = Alignment.Center,
            ) {
                AvatarImage(url = avatarUrl, size = 40.dp)
            }
        }
        HorizontalDivider(color = Xivpin.colors.divider)

        // 検索トップの要素は、開いたとき最初に見えている分だけ、上から順に出す
        val topStagger = rememberStagger("search_top")
        // 検索候補は入力のたびに入れ替わるので、新しく出た候補がいつでも順に出る
        val suggestStagger = rememberStagger("search_suggest", continuous = true)

        val searchListState = androidx.compose.foundation.lazy.rememberLazyListState()
        LazyColumn(
            state = searchListState,
            modifier = Modifier.weight(1f).scrollbar(searchListState),
            contentPadding = floatingBarContentPadding(),
        ) {
            if (query.isBlank()) {
                var order = 0
                // 履歴
                item(key = "history_header") {
                    Staggered(topStagger, 0) {
                        SearchSectionHeader(
                            title = "履歴",
                            icon = Icons.Filled.History,
                            trailing = {
                                if (historyWords.isNotEmpty()) {
                                    TextButton(onClick = viewModel::clearHistory) { Text("全削除") }
                                }
                            },
                        )
                    }
                }
                order++
                if (historyWords.isEmpty()) {
                    val o = order++
                    item(key = "history_empty") { Staggered(topStagger, o) { MutedText("検索した語がここに並びます") } }
                } else {
                    val shown = historyWords.take(HISTORY_COUNT)
                    val base = order
                    order += shown.size
                    itemsIndexed(shown, key = { _, word -> "history_$word" }) { i, word ->
                        Staggered(topStagger, base + i) { SearchWordRow(text = word, onClick = { search(word) }) }
                    }
                }

                // ブックマークタグ(作品のタグを長押しして保存したもの)
                val bookmarkHeaderOrder = order++
                item(key = "bookmark_header") {
                    Staggered(topStagger, bookmarkHeaderOrder) { SearchSectionHeader(title = "ブックマークタグ") }
                }
                val bookmarkBodyOrder = order++
                item(key = "bookmark_body") {
                    Staggered(topStagger, bookmarkBodyOrder) {
                        SavedTagsBody(
                            tags = savedTags,
                            onClick = { name -> search(name) },
                            onLongClick = viewModel::removeSavedTag,
                        )
                    }
                }

                // 人気タグ
                val trendHeaderOrder = order++
                item(key = "trend_header") {
                    Staggered(topStagger, trendHeaderOrder) { SearchSectionHeader(title = "人気タグ") }
                }
                val trendTabsOrder = order++
                item(key = "trend_tabs") {
                    Staggered(topStagger, trendTabsOrder) {
                        PillTabRow(tabs = TrendTabs, selectedIndex = trendTab, onSelect = { trendTab = it })
                    }
                }
                trendItems(
                    state = if (trendTab == 0) trendIllust else trendNovel,
                    keyPrefix = if (trendTab == 0) "ti" else "tn",
                    onRetry = viewModel::loadTrending,
                    onClick = { search(it) },
                    stagger = topStagger,
                    firstOrder = order,
                )
            } else {
                item(key = "suggest_header") {
                    Staggered(suggestStagger, 0) { SearchSectionHeader(title = "検索候補") }
                }
                itemsIndexed(suggestions.take(SUGGESTION_COUNT), key = { _, word -> "suggest_$word" }) { i, word ->
                    Staggered(suggestStagger, i + 1) { SearchWordRow(text = word, onClick = { search(word) }) }
                }
            }
        }
    }
}

@Composable
private fun MutedText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = Xivpin.colors.subText,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
    )
}

/** 保存したタグ。無いときは設計画像どおり「まだコンテンツがありません」。タップで検索、長押しで保存を解除。 */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SavedTagsBody(
    tags: List<String>,
    onClick: (String) -> Unit,
    onLongClick: (String) -> Unit,
) {
    if (tags.isEmpty()) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(12.dp))
            Text("まだコンテンツがありません", style = MaterialTheme.typography.bodyLarge)
        }
    } else {
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        FlowRow(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tags.forEach { tag ->
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(1.dp, Xivpin.colors.divider, CircleShape)
                        .combinedClickable(
                            role = Role.Button,
                            onClick = { onClick(tag) },
                            onLongClick = {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                onLongClick(tag)
                            },
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** 人気タグを3列で並べる(LazyColumnの中なので、3つずつの行にして出す)。 */
private fun LazyListScope.trendItems(
    state: Loadable<List<TrendTag>>,
    keyPrefix: String,
    onRetry: () -> Unit,
    onClick: (String) -> Unit,
    stagger: com.sandolpin.xivpin.ui.components.StaggerState,
    firstOrder: Int,
) {
    when (state) {
        Loadable.Loading -> item(key = "${keyPrefix}_loading") { MutedText("読み込み中…") }
        Loadable.Failed -> item(key = "${keyPrefix}_failed") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MutedText("読み込めませんでした")
                TextButton(onClick = onRetry) { Text("再試行") }
            }
        }

        is Loadable.Loaded -> {
            if (state.value.isEmpty()) {
                item(key = "${keyPrefix}_empty") { MutedText("人気タグがありません") }
            } else {
                itemsIndexed(state.value.chunked(TREND_COLUMNS), key = { _, row -> "${keyPrefix}_${row.first().tag}" }) { rowIndex, row ->
                    com.sandolpin.xivpin.ui.components.Staggered(stagger, firstOrder + rowIndex) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { tag ->
                            TrendTagCard(tag = tag, onClick = { onClick(tag.tag) }, modifier = Modifier.weight(1f))
                        }
                        // 最後の行が3つに満たないとき、他のカードと同じ幅にそろえる
                        repeat(TREND_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                    }
                }
            }
        }
    }
}

/** 人気タグのカード。上に代表作品の正方形の画像、下に白い帯でタグ名。 */
@Composable
private fun TrendTagCard(tag: TrendTag, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Xivpin.colors.card,
        shadowElevation = 3.dp,
    ) {
        Column(modifier = Modifier.clickable(onClick = onClick)) {
            AsyncImage(
                model = tag.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(Xivpin.colors.placeholder),
            )
            Text(
                text = tag.tag,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}
