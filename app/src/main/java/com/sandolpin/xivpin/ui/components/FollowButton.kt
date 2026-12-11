package com.sandolpin.xivpin.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * フォローのボタン。未フォローは青い「フォロー」、フォロー済みは枠だけの「フォロー中」。
 * 状態は [LocalWorkState] から読むので、どの画面に置いても同じユーザーなら同じ表示になる。
 *
 * @param serverFollowed 画面が持っている(取得した時点の)フォロー状態
 */
@Composable
fun FollowButton(
    userId: Long,
    serverFollowed: Boolean,
    modifier: Modifier = Modifier,
    /** 解除の確認ダイアログに出す、ユーザーの名前とアイコン(省略可) */
    userName: String? = null,
    avatarUrl: String? = null,
) {
    val holder = LocalWorkState.current
    val followed by remember(userId, serverFollowed) {
        derivedStateOf { holder.followOverrides.value[userId] ?: serverFollowed }
    }
    val onClick = { holder.onToggleFollow(userId, serverFollowed, userName, avatarUrl) }

    if (followed) {
        OutlinedButton(onClick = onClick, modifier = modifier) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("フォロー中", fontWeight = FontWeight.Bold)
        }
    } else {
        Button(onClick = onClick, modifier = modifier) {
            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("フォロー", fontWeight = FontWeight.Bold)
        }
    }
}
