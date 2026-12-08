package com.sandolpin.xivpin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.data.model.WorkType
import com.sandolpin.xivpin.ui.navigation.cardChromeFade
import com.sandolpin.xivpin.ui.navigation.workSharedElement
import com.sandolpin.xivpin.ui.theme.Xivpin

/**
 * カードの下の帯の塗りの濃さ(0〜1)。通常は1(ライトは白、ダークは濃い灰色)。
 * 閲覧画面の動的背景のときだけ、関連作品のカードを半透明にするために下げる。
 */
val LocalCardAlpha = compositionLocalOf { 1f }

/** カードの角の丸み。スケルトンも同じ値にそろえる。 */
val WorkCardCorner = 24.dp

private val PageBadgeBackground = Color(0xFF00838F).copy(alpha = 0.9f)
private val DarkBadgeBackground = Color.Black.copy(alpha = 0.55f)
private val R18Red = Color(0xFFE53935)

/**
 * イラスト・マンガ・うごイラのカード(設計画像どおり)。
 * 上に画像(縦横比どおりの高さ)、下に白い帯でタイトル・ユーザー名・ハート。
 * 画像の左上に複数枚バッジ、右上にR-18とうごイラの印を重ねる。
 *
 * @param origin 共有要素アニメーションのキーに使う「この一覧がある画面の名前」
 * @param squareImage true なら、画像を正方形に切り抜く(検索結果の2・3列表示)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IllustCard(
    item: WorkItem,
    origin: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    squareImage: Boolean = false,
    /** 長押しの操作(履歴の選択モードなど)。null なら長押しは何もしない */
    onLongClick: (() -> Unit)? = null,
) {
    val cardAlpha = LocalCardAlpha.current
    val translucent = cardAlpha < 1f
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(WorkCardCorner),
        color = Xivpin.colors.card.copy(alpha = cardAlpha),
        // 半透明のときは、文字色は呼び出し側が決めた色(動的背景の文字色)を使い、影は付けない(透けて汚く見えるため)
        contentColor = if (translucent) LocalContentColor.current else contentColorFor(Xivpin.colors.card),
        shadowElevation = if (translucent) 0.dp else 3.dp,
    ) {
        Column(modifier = Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
            Box {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(if (squareImage) 1f else item.aspectRatio)
                        .background(Xivpin.colors.placeholder)
                        .workSharedElement(item.id, item.isNovel, origin),
                )

                if (item.pageCount > 1) {
                    Badge(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .cardChromeFade(),
                        background = PageBadgeBackground,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileCopy,
                            contentDescription = "${item.pageCount}枚",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = item.pageCount.toString(),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .cardChromeFade(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (item.type == WorkType.UGOIRA) {
                        Badge {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "うごイラ",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    if (item.isR18) {
                        Badge(background = R18Red) {
                            Text("R-18", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // 画像の下の白い帯
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                    .cardChromeFade(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.authorName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (translucent) LocalContentColor.current.copy(alpha = 0.7f) else Xivpin.colors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BookmarkButton(item = item, overlay = false)
            }
        }
    }
}

@Composable
private fun Badge(
    modifier: Modifier = Modifier,
    background: Color = DarkBadgeBackground,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}
