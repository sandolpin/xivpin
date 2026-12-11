package com.sandolpin.xivpin.ui.feature.user

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.compose.collectAsLazyPagingItems
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.ui.components.NovelList
import com.sandolpin.xivpin.ui.components.WorkGrid
import com.sandolpin.xivpin.ui.navigation.UserWorksKind
import com.sandolpin.xivpin.ui.navigation.Origin
import com.sandolpin.xivpin.ui.navigation.Route

/** ユーザー詳細の矢印から開く、全件の作品一覧(ステージャードグリッド+無限スクロール)。 */
@Composable
fun UserWorksScreen(
    route: Route.UserWorks,
    onBack: () -> Unit,
    onOpenWork: (WorkItem, String) -> Unit,
    viewModel: UserWorksViewModel = hiltViewModel(),
) {
    val works = viewModel.works.collectAsLazyPagingItems()

    Column(Modifier.statusBarsPadding()) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
            }
            Text(route.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        if (route.kind == UserWorksKind.NOVEL) {
            // 小説は、ほかの小説一覧と同じ縦のカード
            NovelList(
                items = works,
                origin = Origin.USER_NOVEL_LIST,
                onWorkClick = { work -> onOpenWork(work, Origin.USER_NOVEL_LIST) },
            )
        } else {
            WorkGrid(
                items = works,
                origin = Origin.USER_WORKS_LIST,
                onWorkClick = { work -> onOpenWork(work, Origin.USER_WORKS_LIST) },
            )
        }
    }
}
