package com.sandolpin.xivpin.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.launch
import com.sandolpin.xivpin.ui.theme.Xivpin

data class WorkTab(
    val label: String,
    val icon: ImageVector,
)

/**
 * 「見出し(アイコン+題名+右側の操作) + 丸型タブ + 左右スワイプで切り替わるページ」の共通の骨組み。
 * ホーム・新着・ブックマーク・履歴のように、上にタブが並ぶ画面で使う。
 *
 * @param titleIcon 題名の左のアイコン
 * @param actions 見出し右端の操作(例: ベル、アバター)
 * @param content 各タブの中身。page はタブの番号(0始まり)
 */
@Composable
fun TabbedWorkScreen(
    title: String,
    titleIcon: @Composable () -> Unit,
    tabs: List<WorkTab>,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    pagerState: PagerState = rememberPagerState { tabs.size },
    content: @Composable (page: Int) -> Unit,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            titleIcon()
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.weight(1f))
            actions()
        }
        TabbedPager(
            tabs = tabs,
            modifier = Modifier.weight(1f),
            pagerState = pagerState,
            content = content,
        )
    }
}

/**
 * 丸型タブ + スワイプで切り替わるページ。見出しを持たないので、2段目のタブ(新着のイラスト/マンガ/小説など)にも使う。
 */
@Composable
fun TabbedPager(
    tabs: List<WorkTab>,
    modifier: Modifier = Modifier,
    pagerState: PagerState = rememberPagerState { tabs.size },
    content: @Composable (page: Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val settings = LocalAppSettings.current
    if (settings.liquidGlassNav) {
        // ガラスのタブを、ページの上に重ねて浮かべる。一覧はタブの下までスクロールする
        val backdrop = rememberLayerBackdrop()
        val outerInset = LocalTopOverlayInset.current
        Box(modifier = modifier) {
            Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
                CompositionLocalProvider(LocalTopOverlayInset provides outerInset + GlassTabsSpace) {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                        content(page)
                    }
                }
            }
            GlassPillTabs(
                tabs = tabs,
                pagerState = pagerState,
                backdrop = backdrop,
                // ここだけ、ガラスの色を濃くする(一覧が下を通るので、文字を読みやすく)
                glassAlpha = (settings.glassOpacity / 100f + 0.4f).coerceAtMost(0.92f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = outerInset + 4.dp),
            )
        }
    } else {
        Column(modifier = modifier) {
            PillTabRow(
                tabs = tabs,
                selectedIndex = pagerState.currentPage,
                onSelect = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
            )
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
            ) { page ->
                content(page)
            }
        }
    }
}

/** 選ばれているタブだけ青い丸の背景になる、設計画像のタブ。 */
@Composable
fun PillTabRow(
    tabs: List<WorkTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            // 画面が狭くてタブが収まらないときは横にスクロールできるようにする
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEachIndexed { index, tab ->
            PillTab(tab = tab, selected = index == selectedIndex, onClick = { onSelect(index) })
        }
    }
}

@Composable
private fun PillTab(
    tab: WorkTab,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val background by animateColorAsState(
        targetValue = if (selected) Xivpin.colors.accent else Color.Transparent,
        label = "pillTabBackground",
    )
    val foreground = if (selected) {
        Xivpin.colors.onAccent
    } else {
        Xivpin.colors.subText
    }
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = tab.label,
            color = foreground,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}
