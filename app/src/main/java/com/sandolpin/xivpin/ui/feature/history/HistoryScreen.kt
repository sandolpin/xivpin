package com.sandolpin.xivpin.ui.feature.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.pager.rememberPagerState
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sandolpin.xivpin.core.datastore.GridColumnOptions
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.data.repository.HistoryEntry
import com.sandolpin.xivpin.ui.components.scrollbar
import com.sandolpin.xivpin.ui.components.IllustCard
import com.sandolpin.xivpin.ui.components.LocalAppSettings
import com.sandolpin.xivpin.ui.components.NovelCard
import com.sandolpin.xivpin.ui.components.TabbedPager
import com.sandolpin.xivpin.ui.components.WorkCardCorner
import com.sandolpin.xivpin.ui.components.WorkTab
import com.sandolpin.xivpin.ui.components.floatingBarContentPadding
import com.sandolpin.xivpin.ui.navigation.Origin
import com.sandolpin.xivpin.ui.theme.Xivpin
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private val HistoryTabs = listOf(
    WorkTab("イラスト", Icons.Outlined.Image),
    WorkTab("小説", Icons.AutoMirrored.Outlined.MenuBook),
)

/** 一覧に並べる行。日付の見出しか、作品。 */
private sealed interface HistoryRow {
    data class Header(val date: LocalDate) : HistoryRow
    data class Work(val item: WorkItem) : HistoryRow
}

/**
 * 履歴画面(設計画像なし。仕様メモに合わせた仮のUI)。
 * 上にタブ(イラスト/小説。マンガはイラストに含む)、一覧は日ごとに区切る。
 * カードを長押しすると選択モードになり、選んだ履歴をまとめて削除できる。
 */
@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    onOpenWork: (WorkItem, String) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val illusts by viewModel.illusts.collectAsStateWithLifecycle()
    val novels by viewModel.novels.collectAsStateWithLifecycle()
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState { HistoryTabs.size }
    var confirmDelete by remember { mutableStateOf(false) }

    val selecting = selected.isNotEmpty()
    BackHandler(enabled = selecting) { viewModel.clearSelection() }

    // 別のタブへ移ったら、選択は解除する(見えていないものを消してしまわないように)
    androidx.compose.runtime.LaunchedEffect(pagerState.currentPage) { viewModel.clearSelection() }

    Column(modifier = Modifier.fillMaxSize().background(Xivpin.colors.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 8.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selecting) {
                IconButton(onClick = viewModel::clearSelection) {
                    Icon(Icons.Filled.Close, contentDescription = "選択をやめる")
                }
                Text(
                    "${selected.size}件選択中",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                    val all = (if (pagerState.currentPage == 0) illusts else novels).orEmpty().map { it.item.stableKey }
                    viewModel.select(all)
                }) { Icon(Icons.Filled.SelectAll, contentDescription = "すべて選択") }
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = "削除")
                }
            } else {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
                }
                Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Text("履歴", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }

        TabbedPager(tabs = HistoryTabs, modifier = Modifier.weight(1f), pagerState = pagerState) { page ->
            if (page == 0) {
                HistoryIllustGrid(
                    entries = illusts,
                    selected = selected,
                    onClick = { item ->
                        if (selecting) viewModel.toggle(item.stableKey) else onOpenWork(item, Origin.HISTORY_ILLUST)
                    },
                    onLongClick = { viewModel.toggle(it.stableKey) },
                )
            } else {
                HistoryNovelList(
                    entries = novels,
                    selected = selected,
                    onClick = { item ->
                        if (selecting) viewModel.toggle(item.stableKey) else onOpenWork(item, Origin.HISTORY_NOVEL)
                    },
                    onLongClick = { viewModel.toggle(it.stableKey) },
                )
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("履歴を削除しますか?") },
            text = { Text("選んだ${selected.size}件を履歴から消します。作品そのものは消えません。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.deleteSelected()
                }) { Text("削除") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("キャンセル") } },
        )
    }
}

@Composable
private fun HistoryIllustGrid(
    entries: List<HistoryEntry>?,
    selected: Set<String>,
    onClick: (WorkItem) -> Unit,
    onLongClick: (WorkItem) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val rows = remember(entries) { buildRows(entries.orEmpty()) }
    val columnSetting = LocalAppSettings.current.gridColumns
    val columns = if (columnSetting == GridColumnOptions.AUTO) {
        StaggeredGridCells.Adaptive(minSize = 170.dp)
    } else {
        StaggeredGridCells.Fixed(columnSetting)
    }

    if (entries != null && entries.isEmpty()) {
        EmptyHistory()
        return
    }
    val gridState = androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState()
    LazyVerticalStaggeredGrid(
        columns = columns,
        state = gridState,
        contentPadding = floatingBarContentPadding(),
        verticalItemSpacing = 16.dp,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().scrollbar(gridState),
    ) {
        items(
            count = rows.size,
            key = { index ->
                when (val row = rows[index]) {
                    is HistoryRow.Header -> "h_${row.date}"
                    is HistoryRow.Work -> "w_${row.item.stableKey}"
                }
            },
            span = { index ->
                if (rows[index] is HistoryRow.Header) StaggeredGridItemSpan.FullLine else StaggeredGridItemSpan.SingleLane
            },
        ) { index ->
            when (val row = rows[index]) {
                is HistoryRow.Header -> DateHeader(row.date)
                is HistoryRow.Work -> SelectableBox(selected = row.item.stableKey in selected, isCard = true) {
                    IllustCard(
                        item = row.item,
                        origin = Origin.HISTORY_ILLUST,
                        onClick = { onClick(row.item) },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongClick(row.item)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryNovelList(
    entries: List<HistoryEntry>?,
    selected: Set<String>,
    onClick: (WorkItem) -> Unit,
    onLongClick: (WorkItem) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val rows = remember(entries) { buildRows(entries.orEmpty()) }
    if (entries != null && entries.isEmpty()) {
        EmptyHistory()
        return
    }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LazyColumn(state = listState, contentPadding = floatingBarContentPadding(), modifier = Modifier.fillMaxSize().scrollbar(listState)) {
        items(
            count = rows.size,
            key = { index ->
                when (val row = rows[index]) {
                    is HistoryRow.Header -> "h_${row.date}"
                    is HistoryRow.Work -> "w_${row.item.stableKey}"
                }
            },
        ) { index ->
            when (val row = rows[index]) {
                is HistoryRow.Header -> DateHeader(row.date)
                is HistoryRow.Work -> SelectableBox(selected = row.item.stableKey in selected, isCard = false) {
                    NovelCard(
                        item = row.item,
                        origin = Origin.HISTORY_NOVEL,
                        onClick = { onClick(row.item) },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongClick(row.item)
                        },
                    )
                }
            }
        }
    }
}

/** 選ばれているカードに、青い枠と薄い青の膜、左上のチェックを重ねる。 */
@Composable
private fun SelectableBox(selected: Boolean, isCard: Boolean, content: @Composable () -> Unit) {
    Box {
        content()
        if (selected) {
            val shape = RoundedCornerShape(if (isCard) WorkCardCorner else 20.dp)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(if (isCard) Modifier else Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                    .background(Xivpin.colors.accent.copy(alpha = 0.18f), shape)
                    .border(3.dp, Xivpin.colors.accent, shape),
            )
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "選択中",
                tint = Xivpin.colors.onAccent,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(if (isCard) 10.dp else 26.dp)
                    .size(26.dp)
                    .background(Xivpin.colors.accent, CircleShape)
                    .padding(4.dp),
            )
        }
    }
}

@Composable
private fun DateHeader(date: LocalDate) {
    Text(
        text = dateLabel(date),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

@Composable
private fun EmptyHistory() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("履歴はありません", style = MaterialTheme.typography.bodyMedium, color = Xivpin.colors.subText)
    }
}

/** 新しい順の履歴を、日ごとに「日付の見出し + 作品」へ並べ直す。 */
private fun buildRows(entries: List<HistoryEntry>): List<HistoryRow> {
    val zone = ZoneId.systemDefault()
    val rows = ArrayList<HistoryRow>(entries.size + 8)
    var current: LocalDate? = null
    for (entry in entries) {
        val date = Instant.ofEpochMilli(entry.viewedAt).atZone(zone).toLocalDate()
        if (date != current) {
            rows += HistoryRow.Header(date)
            current = date
        }
        rows += HistoryRow.Work(entry.item)
    }
    return rows
}

private fun dateLabel(date: LocalDate): String {
    val today = LocalDate.now()
    return when (date) {
        today -> "今日"
        today.minusDays(1) -> "昨日"
        else -> "${date.year}/${date.monthValue}/${date.dayOfMonth}"
    }
}
