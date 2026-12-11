package com.sandolpin.xivpin.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.data.repository.BookmarkRepository
import com.sandolpin.xivpin.data.repository.BookmarkResult
import com.sandolpin.xivpin.data.repository.FollowRepository
import com.sandolpin.xivpin.data.repository.FollowResult
import com.sandolpin.xivpin.data.repository.BookmarkDetail
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.compose.ui.geometry.Rect
import com.sandolpin.xivpin.core.network.PixivApiService
import com.sandolpin.xivpin.data.repository.IllustRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 作品・ユーザーの状態(ブックマーク、フォロー)を全画面で共有するためのViewModel。アプリ最上位で1つだけ作る。
 * 操作の結果を、スナックバー用のメッセージとして流す。
 */
@HiltViewModel
class WorkStateViewModel @Inject constructor(
    private val bookmarks: BookmarkRepository,
    private val follows: FollowRepository,
    private val illusts: IllustRepository,
    private val readLater: com.sandolpin.xivpin.data.repository.ReadLaterRepository,
) : ViewModel() {

    val overrides: StateFlow<Map<String, Boolean>> = bookmarks.overrides
    val followOverrides: StateFlow<Map<Long, Boolean>> = follows.overrides

    val readLaterKeys: StateFlow<Set<String>> = readLater.observeKeys().stateIn(
        viewModelScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, emptySet(),
    )

    /** 「あとで読む」ボタン。入っていれば外し、無ければ読書リストに足す。 */
    fun toggleReadLater(item: WorkItem) {
        viewModelScope.launch {
            val added = readLater.toggle(item, currentlyIn = item.stableKey in readLaterKeys.value)
            _messages.tryEmit(if (added) "読書リストに追加しました" else "読書リストから外しました")
        }
    }

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    /** 非公開でブックマークしている作品(ロック付きのハートを出す) */
    val privateKeys: StateFlow<Set<String>> = bookmarks.privateKeys

    private val _overlay = MutableStateFlow<BookmarkOverlay?>(null)

    /** いま出しているブックマークの吹き出し・ダイアログ。null は何も出していない。 */
    val overlay: StateFlow<BookmarkOverlay?> = _overlay.asStateFlow()

    /**
     * ハートのタップ。未登録なら登録して「登録しました」のダイアログを出し、
     * 登録済みなら「解除しますか」の確認ダイアログを出す(まだ解除はしない)。
     */
    fun toggleBookmark(item: WorkItem) {
        if (bookmarks.isBookmarked(item)) {
            _overlay.value = BookmarkOverlay.ConfirmRemove(item)
            return
        }
        viewModelScope.launch {
            when (val result = bookmarks.set(item, bookmark = true)) {
                is BookmarkResult.Changed -> {
                    _overlay.value = BookmarkOverlay.Added(item, isPrivate = result.restrict == PixivApiService.RESTRICT_PRIVATE)
                    if (!item.isNovel) loadRelated(item)
                }

                is BookmarkResult.Failed -> _messages.tryEmit("ブックマークの更新に失敗しました")
                BookmarkResult.Ignored -> Unit
            }
        }
    }

    private fun loadRelated(item: WorkItem) {
        viewModelScope.launch {
            val related = runCatching { illusts.relatedPreview(item.id, RELATED_COUNT) }.getOrDefault(emptyList())
            _overlay.update { o ->
                if (o is BookmarkOverlay.Added && o.item.stableKey == item.stableKey) o.copy(related = related) else o
            }
        }
    }

    /** 「登録しました」ダイアログの、公開 ⇔ 非公開の切り替え。 */
    fun changeRestrictAfterAdd(item: WorkItem) {
        val current = _overlay.value as? BookmarkOverlay.Added ?: return
        val toPrivate = !current.isPrivate
        viewModelScope.launch {
            val restrict = if (toPrivate) PixivApiService.RESTRICT_PRIVATE else PixivApiService.RESTRICT_PUBLIC
            when (bookmarks.set(item, bookmark = true, restrict = restrict)) {
                is BookmarkResult.Changed -> _overlay.update { o ->
                    if (o is BookmarkOverlay.Added && o.item.stableKey == item.stableKey) o.copy(isPrivate = toPrivate) else o
                }

                is BookmarkResult.Failed -> _messages.tryEmit("ブックマークの更新に失敗しました")
                BookmarkResult.Ignored -> Unit
            }
        }
    }

    /** ハートの長押し。タグ・公開範囲の吹き出しを開き、いまの状態を取りに行く。 */
    fun openTagEditor(item: WorkItem, anchor: Rect) {
        _overlay.value = BookmarkOverlay.TagEditor(item, anchor, detail = null, loading = true)
        viewModelScope.launch {
            val detail = runCatching { bookmarks.detail(item) }.getOrNull()
            if (detail == null) _messages.tryEmit("タグの情報を取得できませんでした")
            _overlay.update { o ->
                if (o is BookmarkOverlay.TagEditor && o.item.stableKey == item.stableKey) o.copy(detail = detail, loading = false) else o
            }
        }
    }

    /** 吹き出しのハート(公開 / 非公開)を押したとき。選んだタグつきで登録・更新する。 */
    fun saveFromEditor(item: WorkItem, isPrivate: Boolean, tags: List<String>) {
        _overlay.value = null
        viewModelScope.launch {
            val restrict = if (isPrivate) PixivApiService.RESTRICT_PRIVATE else PixivApiService.RESTRICT_PUBLIC
            when (bookmarks.set(item, bookmark = true, restrict = restrict, tags = tags)) {
                is BookmarkResult.Changed ->
                    _messages.tryEmit(if (isPrivate) "非公開でブックマークしました" else "ブックマークしました")

                is BookmarkResult.Failed -> _messages.tryEmit("ブックマークの更新に失敗しました")
                BookmarkResult.Ignored -> Unit
            }
        }
    }

    /** 吹き出しの「お気に入りから削除」。確認ダイアログに切り替える。 */
    fun requestRemove(item: WorkItem) {
        _overlay.value = BookmarkOverlay.ConfirmRemove(item)
    }

    fun confirmRemove(item: WorkItem) {
        _overlay.value = null
        viewModelScope.launch {
            when (bookmarks.set(item, bookmark = false)) {
                is BookmarkResult.Changed -> _messages.tryEmit("ブックマークを解除しました")
                is BookmarkResult.Failed -> _messages.tryEmit("ブックマークの更新に失敗しました")
                BookmarkResult.Ignored -> Unit
            }
        }
    }

    fun dismissOverlay() {
        _overlay.value = null
    }

    /** フォローボタン。未フォローならすぐフォロー、フォロー中なら確認ダイアログを出す(まだ解除しない)。 */
    fun toggleFollow(userId: Long, serverValue: Boolean, name: String?, avatarUrl: String?) {
        if (follows.isFollowed(userId, serverValue)) {
            _overlay.value = BookmarkOverlay.ConfirmUnfollow(userId, serverValue, name, avatarUrl)
            return
        }
        performFollowToggle(userId, serverValue)
    }

    fun confirmUnfollow(userId: Long, serverValue: Boolean) {
        _overlay.value = null
        performFollowToggle(userId, serverValue)
    }

    private fun performFollowToggle(userId: Long, serverValue: Boolean) {
        viewModelScope.launch {
            when (val result = follows.toggle(userId, serverValue)) {
                is FollowResult.Changed ->
                    _messages.tryEmit(if (result.followed) "フォローしました" else "フォローを解除しました")

                is FollowResult.Failed ->
                    _messages.tryEmit("フォローの更新に失敗しました")

                FollowResult.Ignored -> Unit
            }
        }
    }

    /** 画面から任意のメッセージをスナックバーに出す。 */
    fun showMessage(message: String) {
        _messages.tryEmit(message)
    }

    fun reset() {
        _overlay.value = null
        bookmarks.reset()
        follows.reset()
    }
}

private const val RELATED_COUNT = 12

/** ブックマークの操作で出す、吹き出し・ダイアログの種類。 */
sealed interface BookmarkOverlay {
    /** 登録したあとのダイアログ。related: null は読み込み中、空は出さない */
    data class Added(
        val item: WorkItem,
        val isPrivate: Boolean,
        val related: List<WorkItem>? = null,
    ) : BookmarkOverlay

    /** 解除の確認 */
    data class ConfirmRemove(val item: WorkItem) : BookmarkOverlay

    /** フォロー解除の確認 */
    data class ConfirmUnfollow(
        val userId: Long,
        val serverValue: Boolean,
        val name: String?,
        val avatarUrl: String?,
    ) : BookmarkOverlay

    /** 長押しの吹き出し。anchor はハートの位置(画面全体の座標) */
    data class TagEditor(
        val item: WorkItem,
        val anchor: Rect,
        val detail: BookmarkDetail?,
        val loading: Boolean,
    ) : BookmarkOverlay
}
