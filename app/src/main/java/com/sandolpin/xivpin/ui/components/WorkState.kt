package com.sandolpin.xivpin.ui.components

import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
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
    /** 非公開でブックマークしている作品のstableKey */
    val privateKeys: State<Set<String>>,
    val onToggleBookmark: (WorkItem) -> Unit,
    /** ハートの長押し。第2引数は、ハートの画面上の位置(ポップアップの吹き出しを向ける先) */
    val onLongPressBookmark: (WorkItem, Rect) -> Unit,
    /** ユーザーID → 最新のフォロー状態 */
    val followOverrides: State<Map<Long, Boolean>>,
    /** serverValue は画面が持っているフォロー状態。name と avatarUrl は、解除の確認ダイアログに出す */
    val onToggleFollow: (userId: Long, serverValue: Boolean, name: String?, avatarUrl: String?) -> Unit,
    val onShowMessage: (String) -> Unit,
    /** 読書リスト(あとで読む)に入っている作品のstableKey */
    val readLaterKeys: State<Set<String>>,
    val onToggleReadLater: (WorkItem) -> Unit,
)

val LocalWorkState = staticCompositionLocalOf<WorkStateHolder> {
    error("LocalWorkState が提供されていません。XivpinNavHost の内側で使ってください")
}

/**
 * 一覧のカードの画面上の位置の記録。ハートを長押ししたとき、そのカードだけを暗くせずに目立たせるために使う。
 * 画面を離れたカードの古い位置が残ることがあるので、使う側で「ハートがその中にあるか」を確かめる。
 */
object CardBounds {
    private val map = HashMap<String, Rect>()
    fun put(key: String, rect: Rect) { map[key] = rect }
    fun get(key: String): Rect? = map[key]
}

fun Modifier.trackCardBounds(key: String): Modifier =
    this.onGloballyPositioned { CardBounds.put(key, it.boundsInRoot()) }
