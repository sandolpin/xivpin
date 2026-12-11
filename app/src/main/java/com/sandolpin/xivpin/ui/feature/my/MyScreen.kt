package com.sandolpin.xivpin.ui.feature.my

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.sandolpin.xivpin.ui.components.LocalAppSettings
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sandolpin.xivpin.data.remote.dto.UserDto
import com.sandolpin.xivpin.ui.components.AvatarImage
import com.sandolpin.xivpin.ui.components.floatingBarContentPadding
import com.sandolpin.xivpin.ui.navigation.Origin
import com.sandolpin.xivpin.ui.navigation.avatarSharedElement
import com.sandolpin.xivpin.ui.theme.Xivpin

/**
 * マイ画面(設計画像の「自分」)。
 * 遷移先の画面はまだ無いので、押すと仮画面(Soon)に進む。
 *
 * @param onOpenSoon 未作成の画面を開く。引数は見出し
 * @param onOpenMyProfile 自分のユーザー詳細を開く(ユーザーの枠を押したとき)
 * @param onOpenSettings 設定画面を開く
 */
@Composable
fun MyScreen(
    me: UserDto?,
    onBack: () -> Unit,
    onOpenSoon: (String) -> Unit,
    onOpenReadingList: () -> Unit,
    onOpenFollowList: (isFollower: Boolean) -> Unit,
    onOpenBookmark: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMyProfile: () -> Unit,
) {
    val bottomPadding = floatingBarContentPadding().calculateBottomPadding()
    val myViewModel: MyViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    androidx.compose.runtime.LaunchedEffect(me?.id) { me?.id?.let(myViewModel::load) }
    val headerImage by myViewModel.headerUrl.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = bottomPadding),
    ) {
        // ヘッダー: 設定で選んだ画像を背景にする(未設定のときは、これまでどおりの無地)
        Box(Modifier.fillMaxWidth()) {
            if (headerImage != null) {
                AsyncImage(
                    model = headerImage,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                // 文字や矢印が読めるよう、画像の上に薄い黒を重ねる
                Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.25f)))
            }
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = if (headerImage != null) 72.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "戻る",
                        tint = if (headerImage != null) Color.White else LocalContentColor.current,
                    )
                }
                Text(
                    "自分",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (headerImage != null) Color.White else Color.Unspecified,
                )
            }
        }

        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Xivpin.colors.panel)
                .clickable(enabled = me != null, onClick = onOpenMyProfile)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AvatarImage(
                url = me?.profileImageUrls?.medium,
                size = 56.dp,
                modifier = if (me != null) Modifier.avatarSharedElement(me.id, Origin.AVATAR_MY) else Modifier,
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = me?.name ?: "読み込み中…",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = me?.account.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = Xivpin.colors.subText,
                )
            }
        }

        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PillButton("フォロー中", Icons.Filled.PersonAdd, Modifier.weight(1f)) { onOpenFollowList(false) }
            PillButton("フォロワー", Icons.Filled.Group, Modifier.weight(1f)) { onOpenFollowList(true) }
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MenuRow("ブックマーク", Icons.Filled.Favorite) { onOpenBookmark() }
            MenuRow("読書リスト", Icons.AutoMirrored.Outlined.MenuBook) { onOpenReadingList() }
            MenuRow("履歴", Icons.Filled.History) { onOpenHistory() }
            Spacer(Modifier.height(8.dp))
            MenuRow("設定", Icons.Filled.Settings, onClick = onOpenSettings)
        }
    }
}

@Composable
private fun PillButton(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(32.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MenuRow(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(BorderStroke(1.dp, Xivpin.colors.divider), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Xivpin.colors.subText)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
