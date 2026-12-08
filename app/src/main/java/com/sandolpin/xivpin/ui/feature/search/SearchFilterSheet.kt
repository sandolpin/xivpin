package com.sandolpin.xivpin.ui.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Gif
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sandolpin.xivpin.core.datastore.SearchSort
import com.sandolpin.xivpin.core.datastore.SearchTarget
import com.sandolpin.xivpin.data.model.SearchFilter
import com.sandolpin.xivpin.data.model.WorkKindFilter
import com.sandolpin.xivpin.ui.feature.settings.SwitchRow
import com.sandolpin.xivpin.ui.theme.Xivpin
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * フィルターのボトムシート(設計画像)。中で条件を選び、「この条件を適用」を押したときだけ検索に反映する。
 *
 * 関係のある項目どうしは、矛盾しないように連動させる:
 * - 「R-18のみ」をオンにすると「R-18を表示」もオン。「R-18を表示」をオフにすると「R-18のみ」もオフ
 * - 種類で「GIFのみ」を選ぶと「GIFの表示」はオン(「コミックのみ」も同様)。「GIFの表示」をオフにすると、「GIFのみ」は「すべて」に戻る
 *
 * @param isNovelTab 小説タブから開いたとき。GIF・コミックは小説に関係ないので、その項目を隠す
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchFilterSheet(
    initial: SearchFilter,
    isNovelTab: Boolean,
    onApply: (SearchFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf(initial) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Xivpin.colors.background,
        contentColor = Xivpin.colors.onBackground,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Text(
                text = "フィルター",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )

            // 検索対象
            FlowRow(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchTarget.entries.forEach { target ->
                    FilterPill(
                        label = target.label,
                        selected = draft.target == target,
                        onClick = { draft = draft.copy(target = target) },
                        icon = when (target) {
                            SearchTarget.TAG_PARTIAL -> Icons.Filled.Sell
                            SearchTarget.TAG_EXACT -> Icons.Outlined.Sell
                            SearchTarget.TITLE_CAPTION -> Icons.Outlined.Description
                        },
                    )
                }
            }

            // 並び順
            FlowRow(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchSort.entries.forEach { sort ->
                    FilterPill(
                        label = sort.label,
                        selected = draft.sort == sort,
                        onClick = { draft = draft.copy(sort = sort) },
                    )
                }
            }

            if (!isNovelTab) {
                SearchSectionHeader(title = "作品の種類")
                FlowRow(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WorkKindFilter.entries.forEach { kind ->
                        FilterPill(
                            label = kind.label,
                            selected = draft.kind == kind,
                            onClick = {
                                draft = draft.copy(
                                    kind = kind,
                                    showGif = draft.showGif || kind == WorkKindFilter.GIF_ONLY,
                                    showComic = draft.showComic || kind == WorkKindFilter.COMIC_ONLY,
                                )
                            },
                            icon = when (kind) {
                                WorkKindFilter.ALL -> null
                                WorkKindFilter.GIF_ONLY -> Icons.Outlined.Gif
                                WorkKindFilter.COMIC_ONLY -> Icons.AutoMirrored.Outlined.MenuBook
                            },
                        )
                    }
                }
            }

            SwitchRow(
                title = "AI生成を表示",
                checked = draft.showAi,
                onCheckedChange = { draft = draft.copy(showAi = it) },
            )
            SwitchRow(
                title = "R-18を表示",
                checked = draft.showR18,
                onCheckedChange = { draft = draft.copy(showR18 = it, r18Only = draft.r18Only && it) },
            )
            SwitchRow(
                title = "R-18のみ",
                checked = draft.r18Only,
                onCheckedChange = { draft = draft.copy(r18Only = it, showR18 = draft.showR18 || it) },
            )
            if (!isNovelTab) {
                SwitchRow(
                    title = "GIFの表示",
                    checked = draft.showGif,
                    onCheckedChange = {
                        draft = draft.copy(
                            showGif = it,
                            kind = if (!it && draft.kind == WorkKindFilter.GIF_ONLY) WorkKindFilter.ALL else draft.kind,
                        )
                    },
                )
                SwitchRow(
                    title = "コミックの表示",
                    checked = draft.showComic,
                    onCheckedChange = {
                        draft = draft.copy(
                            showComic = it,
                            kind = if (!it && draft.kind == WorkKindFilter.COMIC_ONLY) WorkKindFilter.ALL else draft.kind,
                        )
                    },
                )
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { onApply(draft) },
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("この条件を適用", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * 投稿時期を期間で選ぶカレンダー。開始日だけ選んだときは、その1日だけを指定したことにする。
 * 「クリア」で期間の指定を外す。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangeDialog(
    start: LocalDate?,
    end: LocalDate?,
    onConfirm: (LocalDate?, LocalDate?) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = start?.toPickerMillis(),
        initialSelectedEndDateMillis = end?.toPickerMillis(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val from = state.selectedStartDateMillis?.toPickerDate()
                    val to = state.selectedEndDateMillis?.toPickerDate() ?: from
                    onConfirm(from, to)
                },
            ) { Text("適用") }
        },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onConfirm(null, null) }) { Text("クリア") }
                TextButton(onClick = onDismiss) { Text("キャンセル") }
            }
        },
    ) {
        DateRangePicker(state = state, modifier = Modifier.height(500.dp))
    }
}

// カレンダーの部品は、日付をUTCの0時のミリ秒で扱う
private fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toPickerDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
