package com.sandolpin.xivpin.ui.components

import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import com.sandolpin.xivpin.data.model.WorkItem

/**
 * 作品・ユーザーの状態(ブックマーク、フォロー)と、スナックバー表示を、全画面のカードやボタンから
 * 読み書きするための窓口。状態の本体は BookmarkRepository / FollowRepository。ここはComposeから触るための橋渡し。
 *
 * カードごとにViewModelを作ると重いので、アプリ最上位で1つだけ作ってCompositionLocalで配る。
 */
@Stable
class WorkStateHolder(
    /** 作品のstableKey → 最新のブックマーク状態 */
    val overrides: State<Map<String, Boolean>>,
    val onToggleBookmark: (WorkItem) -> Unit,
    /** ハートの長押し。第2引数は、ハートの画面上の位置(ポップアップの吹き出しを向ける先) */
    val onLongPressBookmark: (WorkItem, Rect) -> Unit,
    /** ユーザーID → 最新のフォロー状態 */
    val followOverrides: State<Map<Long, Boolean>>,
    /** 第2引数は、画面が持っているフォロー状態 */
    val onToggleFollow: (userId: Long, serverValue: Boolean) -> Unit,
    val onShowMessage: (String) -> Unit,
)

val LocalWorkState = staticCompositionLocalOf<WorkStateHolder> {
    error("LocalWorkState が提供されていません。XivpinNavHost の内側で使ってください")
}
