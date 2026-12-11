package com.sandolpin.xivpin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.MoreTime
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.ui.navigation.cardChromeFade
import com.sandolpin.xivpin.ui.navigation.workBoxShared
import com.sandolpin.xivpin.ui.navigation.workSharedElement
import com.sandolpin.xivpin.ui.theme.Xivpin
import java.text.NumberFormat

/** 小説カードの左右の余白。ほかの一覧のカードより小さくして、横幅を広くとっている。 */
val NovelCardSideMargin = 6.dp

/**
 * 小説の横長カード(影つき)。左に表紙、右に シリーズ名・タイトル・作者・文字数・投稿日、
 * 右下に「あとで読む」とハート。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NovelCard(
    item: WorkItem,
    origin: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val holder = LocalWorkState.current
    val cardLongClick = rememberCardLongClick(item, onLongClick)
    val maskMode = rememberMaskMode(item)
    val guardedClick = rememberGuardedClick(item, maskMode, onClick)
    val cardShape = RoundedCornerShape(20.dp)
    // 箱(背景)は、Surface の奥に別に置く。「跳ねる」のとき、作品を閉じる動きで、画像(表紙)と一緒に動く共有要素になる
    Box(
        modifier = modifier
            .fillMaxWidth()
            // 左右の余白を小さくして、カードの横幅を広くとる
            .padding(horizontal = NovelCardSideMargin, vertical = 10.dp)
            .trackCardBounds(item.stableKey)
            // カード全体(箱・文字・ボタン)を、1つの共有要素にする。表紙は、その中でさらに別の共有要素になる
            .workBoxShared(item.id, item.isNovel, origin),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .shadow(4.dp, cardShape)
                .background(Xivpin.colors.card, cardShape),
        )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = Color.Transparent,
    ) {
        Row(
            modifier = Modifier.combinedClickable(onClick = guardedClick, onLongClick = cardLongClick).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = item.thumbnailUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(84.dp)
                    .height(112.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Xivpin.colors.placeholder)
                    .maskedImage(maskMode, item)
                    .workSharedElement(item.id, item.isNovel, origin),
            )

            Column(modifier = Modifier.weight(1f)) {
                item.seriesTitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = Xivpin.colors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                IconText(Icons.Filled.Person, item.authorName)
                Spacer(Modifier.height(2.dp))
                IconText(Icons.Filled.Description, "${NumberFormat.getIntegerInstance().format(item.textLength)}文字")
                if (item.tags.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    // タグ。長いときは2行で省略する
                    Text(
                        text = item.tags.joinToString("  ") { "#$it" },
                        style = MaterialTheme.typography.labelSmall,
                        color = Xivpin.colors.accent,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().cardChromeFade(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (item.isR18) "${if (item.isR18G) "R-18G" else "R-18"} ${item.postedDate}" else item.postedDate,
                        style = MaterialTheme.typography.labelMedium,
                        color = Xivpin.colors.subText,
                        modifier = Modifier.weight(1f),
                    )
    ReadLaterButton(item)
                    BookmarkButton(item = item, overlay = false, buttonSize = 36.dp)
                }
            }
        }
    }
    }
}

@Composable
private fun IconText(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, tint = Xivpin.colors.subText, modifier = Modifier.size(18.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = Xivpin.colors.subText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
