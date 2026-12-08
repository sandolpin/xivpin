package com.sandolpin.xivpin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.sandolpin.xivpin.ui.navigation.workSharedElement
import com.sandolpin.xivpin.ui.theme.Xivpin
import java.text.NumberFormat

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
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(20.dp),
        color = Xivpin.colors.card,
        shadowElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(12.dp),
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
                Row(
                    modifier = Modifier.fillMaxWidth().cardChromeFade(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (item.isR18) "R-18 ${item.postedDate}" else item.postedDate,
                        style = MaterialTheme.typography.labelMedium,
                        color = Xivpin.colors.subText,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.Outlined.MoreTime,
                        contentDescription = "あとで読む",
                        tint = Xivpin.colors.subText,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(role = Role.Button) { holder.onShowMessage("読書リストは準備中です") }
                            .padding(6.dp),
                    )
                    BookmarkButton(item = item, overlay = false, buttonSize = 36.dp)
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
