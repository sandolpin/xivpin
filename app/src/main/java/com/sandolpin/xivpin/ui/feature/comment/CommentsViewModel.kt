package com.sandolpin.xivpin.ui.feature.comment

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.sandolpin.xivpin.core.util.toUserMessage
import com.sandolpin.xivpin.data.model.Comment
import com.sandolpin.xivpin.data.repository.CommentRepository
import com.sandolpin.xivpin.ui.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** あるコメントの返信の状態。 */
@Immutable
data class RepliesState(
    val loading: Boolean = false,
    val failed: Boolean = false,
    val items: List<Comment> = emptyList(),
)

@Immutable
data class CommentsUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val comments: List<Comment> = emptyList(),
    val total: Int = 0,
    val loadingMore: Boolean = false,
    val canLoadMore: Boolean = false,
    /** 開いている(表示中の)返信。キーは親コメントのID */
    val replies: Map<Long, RepliesState> = emptyMap(),
    /** 返信先(返信ボタンを押したコメント)。null なら新規コメント */
    val replyTarget: Comment? = null,
    val posting: Boolean = false,
)

/** コメント画面。ルート(作品ID・小説かどうか)から読み込む。 */
@HiltViewModel
class CommentsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: CommentRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<Route.Comments>()
    private val workId = route.workId
    private val isNovel = route.isNovel

    private val _state = MutableStateFlow(CommentsUiState())
    val state: StateFlow<CommentsUiState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var nextUrl: String? = null

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val page = repository.first(workId, isNovel)
                nextUrl = page.nextUrl
                _state.update {
                    it.copy(
                        loading = false,
                        comments = page.comments,
                        total = page.total ?: page.comments.size,
                        canLoadMore = page.nextUrl != null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.toUserMessage()) }
            }
        }
    }

    fun loadMore() {
        val url = nextUrl ?: return
        if (_state.value.loadingMore) return
        _state.update { it.copy(loadingMore = true) }
        viewModelScope.launch {
            try {
                val page = repository.next(url)
                nextUrl = page.nextUrl
                _state.update { s ->
                    val known = s.comments.map { it.id }.toSet()
                    s.copy(
                        loadingMore = false,
                        comments = s.comments + page.comments.filter { it.id !in known },
                        canLoadMore = page.nextUrl != null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loadingMore = false) }
                _messages.tryEmit("続きを読み込めませんでした")
            }
        }
    }

    /** 返信の表示/非表示を切り替える。初めて開くときに読み込む。 */
    fun toggleReplies(comment: Comment) {
        val current = _state.value.replies[comment.id]
        if (current != null && !current.failed) {
            _state.update { it.copy(replies = it.replies - comment.id) }
            return
        }
        loadReplies(comment.id)
    }

    private fun loadReplies(parentId: Long) {
        _state.update { it.copy(replies = it.replies + (parentId to RepliesState(loading = true))) }
        viewModelScope.launch {
            try {
                val items = repository.replies(parentId, isNovel)
                _state.update { it.copy(replies = it.replies + (parentId to RepliesState(items = items))) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(replies = it.replies + (parentId to RepliesState(failed = true))) }
            }
        }
    }

    /** 返信先を決める。もう一度同じコメントを押すと解除。 */
    fun setReplyTarget(comment: Comment?) {
        _state.update { it.copy(replyTarget = if (it.replyTarget?.id == comment?.id) null else comment) }
    }

    /** 返信先を、画面上の「親コメント」に直す(返信への返信は、親コメントへの返信になる)。 */
    private fun rootOf(target: Comment): Comment {
        val s = _state.value
        if (s.comments.any { it.id == target.id }) return target
        return s.comments.firstOrNull { parent -> s.replies[parent.id]?.items?.any { it.id == target.id } == true } ?: target
    }

    fun sendText(text: String, onSent: () -> Unit) {
        val body = text.trim()
        if (body.isEmpty()) return
        post(text = body, stampId = null, onSent = onSent)
    }

    fun sendStamp(stampId: Long) = post(text = null, stampId = stampId, onSent = {})

    private fun post(text: String?, stampId: Long?, onSent: () -> Unit) {
        if (_state.value.posting) return
        val target = _state.value.replyTarget?.let(::rootOf)
        _state.update { it.copy(posting = true) }
        viewModelScope.launch {
            try {
                val added = repository.add(workId, isNovel, text, stampId, target?.id)
                onSent()
                if (target == null) {
                    _state.update { s ->
                        s.copy(
                            posting = false,
                            comments = if (added != null) listOf(added) + s.comments else s.comments,
                            total = s.total + 1,
                        )
                    }
                    if (added == null) load() // 応答から投稿内容が読めないときは、読み直して反映
                } else {
                    _state.update {
                        it.copy(
                            posting = false,
                            replyTarget = null,
                            comments = it.comments.map { c -> if (c.id == target.id) c.copy(hasReplies = true) else c },
                            total = it.total + 1,
                        )
                    }
                    loadReplies(target.id)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(posting = false) }
                _messages.tryEmit("送信できませんでした: ${e.toUserMessage()}")
            }
        }
    }

    fun delete(comment: Comment) {
        viewModelScope.launch {
            try {
                repository.delete(comment.id, isNovel)
                _state.update { s ->
                    s.copy(
                        comments = s.comments.filter { it.id != comment.id },
                        replies = s.replies.mapValues { (_, r) -> r.copy(items = r.items.filter { it.id != comment.id }) } - comment.id,
                        total = (s.total - 1).coerceAtLeast(0),
                        replyTarget = s.replyTarget?.takeIf { it.id != comment.id },
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.tryEmit("削除できませんでした: ${e.toUserMessage()}")
            }
        }
    }
}
