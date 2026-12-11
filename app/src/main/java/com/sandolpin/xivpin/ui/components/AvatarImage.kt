package com.sandolpin.xivpin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.sandolpin.xivpin.ui.theme.Xivpin

/** 丸いユーザーアイコン。画像が取れるまでは灰色の丸を出す。 */
@Composable
fun AvatarImage(
    url: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Xivpin.colors.placeholder),
    )
}

/** 見出し右端のアバター(タップで、マイアカウントへ)。ホーム・新着・ブックマークなどで共通。 */
@Composable
fun AvatarAction(url: String?, onClick: () -> Unit, label: String = "マイアカウント") {
    androidx.compose.foundation.layout.Box(
        modifier = androidx.compose.ui.Modifier
            .size(48.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        AvatarImage(url = url, size = 40.dp)
    }
}
