package com.sandolpin.xivpin.ui.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandolpin.xivpin.data.model.BookmarkTag
import com.sandolpin.xivpin.data.model.TrendTag
import com.sandolpin.xivpin.data.repository.SearchHistoryRepository
import com.sandolpin.xivpin.data.repository.SearchRepository
import com.sandolpin.xivpin.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 検索トップ。入力中の文字、候補、履歴、人気タグ、自分のブックマークの分類を持つ。
 * 結果画面を開いている間もこのViewModelは生きているので、戻ると入力が残っている。
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: SearchRepository,
    private val history: SearchHistoryRepository,
    users: UserRepository,
) : ViewModel() {

    val query = MutableStateFlow("")

    val historyWords: StateFlow<List<String>> = history.words
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 入力が止まってから候補を取る(1文字ごとに通信しない)。失敗したら候補なし。 */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val suggestions: StateFlow<List<String>> = query
        .map { it.trim() }
        .debounce(250)
        .distinctUntilChanged()
        .flatMapLatest { word ->
            if (word.isEmpty()) {
                flowOf(emptyList())
            } else {
                flow {
                    emit(
                        try {
                            repository.autocomplete(word)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            emptyList()
                        },
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _trendIllust = MutableStateFlow<Loadable<List<TrendTag>>>(Loadable.Loading)
    val trendIllust: StateFlow<Loadable<List<TrendTag>>> = _trendIllust.asStateFlow()

    private val _trendNovel = MutableStateFlow<Loadable<List<TrendTag>>>(Loadable.Loading)
    val trendNovel: StateFlow<Loadable<List<TrendTag>>> = _trendNovel.asStateFlow()

    private val _bookmarkTags = MutableStateFlow<Loadable<List<BookmarkTag>>>(Loadable.Loading)
    val bookmarkTags: StateFlow<Loadable<List<BookmarkTag>>> = _bookmarkTags.asStateFlow()

    init {
        loadTrending()
        // 自分のIDが分かってから(ログイン直後は少し遅れる)
        viewModelScope.launch {
            val me = users.me.filterNotNull().let { flow -> flow.map { it.id }.distinctUntilChanged() }
            me.collect { id -> loadBookmarkTags(id) }
        }
    }

    fun loadTrending() {
        _trendIllust.value = Loadable.Loading
        _trendNovel.value = Loadable.Loading
        viewModelScope.launch { _trendIllust.value = load { repository.trendingTags(novel = false) } }
        viewModelScope.launch { _trendNovel.value = load { repository.trendingTags(novel = true) } }
    }

    private suspend fun loadBookmarkTags(userId: Long) {
        _bookmarkTags.value = Loadable.Loading
        _bookmarkTags.value = load { repository.bookmarkTags(userId) }
    }

    private suspend fun <T> load(block: suspend () -> T): Loadable<T> =
        try {
            Loadable.Loaded(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Loadable.Failed
        }

    /** 検索する(履歴に残し、入力欄もその語にそろえる)。 */
    fun submit(word: String) {
        val trimmed = word.trim()
        if (trimmed.isEmpty()) return
        query.value = trimmed
        viewModelScope.launch { history.add(trimmed) }
    }

    fun clearHistory() {
        viewModelScope.launch { history.clear() }
    }
}
