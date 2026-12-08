package com.sandolpin.xivpin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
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
