package com.sandolpin.xivpin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.ui.navigation.workSharedElement
import com.sandolpin.xivpin.ui.theme.Xivpin

/**
 * 正方形に切り抜いた小さな作品サムネイル(右下にハート)。
 * 閲覧画面の作者カードと、ユーザー詳細の作品欄で共通に使う。
 * 呼び出し側が大きさ(例: `Modifier.weight(1f).aspectRatio(1f)`)を決める。
 *
 * @param origin 共有要素アニメーションのための「どの画面から開いたか」
 */
@Composable
fun SquareWorkThumb(
    work: WorkItem,
    origin: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val maskMode = rememberMaskMode(work)
    val guardedClick = rememberGuardedClick(work, maskMode, onClick)
    Box(
        modifier = modifier
            .trackCardBounds(work.stableKey)
            .clip(RoundedCornerShape(16.dp))
            .background(Xivpin.colors.card)
            .clickable(onClick = guardedClick),
    ) {
        AsyncImage(
            model = work.thumbnailUrl,
            contentDescription = work.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .workSharedElement(work.id, work.isNovel, origin)
                .maskedImage(maskMode, work),
        )
        BookmarkButton(
            item = work,
            buttonSize = 32.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(2.dp),
        )
    }
}
