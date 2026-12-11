package com.sandolpin.xivpin.ui.feature.novel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.cachedIn
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.core.util.toUserMessage
import com.sandolpin.xivpin.data.model.NovelBlock
import com.sandolpin.xivpin.data.model.NovelDetail
import com.sandolpin.xivpin.data.novel.NovelTextParser
import com.sandolpin.xivpin.data.repository.HistoryRepository
import com.sandolpin.xivpin.data.repository.NovelRepository
import com.sandolpin.xivpin.ui.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface NovelUiState {
    data object Loading : NovelUiState
    data class Error(val message: String) : NovelUiState
    data class Success(val detail: NovelDetail) : NovelUiState
}

sealed interface NovelBodyState {
    data object Loading : NovelBodyState
    data class Error(val message: String) : NovelBodyState
    data class Success(val blocks: List<NovelBlock>) : NovelBodyState
}

/** 小説の閲覧画面。情報と本文は別々に読み込む(本文が遅い・失敗しても、上の情報は先に出す)。 */
@HiltViewModel
class NovelViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: NovelRepository,
    private val history: HistoryRepository,
) : ViewModel() {

    private val novelId: Long = savedStateHandle.toRoute<Route.Detail>().workId

    private val _state = MutableStateFlow<NovelUiState>(NovelUiState.Loading)
    val state: StateFlow<NovelUiState> = _state.asStateFlow()

    private val _body = MutableStateFlow<NovelBodyState>(NovelBodyState.Loading)
    val body: StateFlow<NovelBodyState> = _body.asStateFlow()

    /** 関連作品(本文の下の一覧)。 */
    val related = repository.related(novelId).cachedIn(viewModelScope)

    /** 作者の最近の小説(ユーザーのボックスに4件)。詳細とは別に読み込み、失敗しても画面は止めない。 */
    private val _userWorks = MutableStateFlow<List<WorkItem>>(emptyList())
    val userWorks: StateFlow<List<WorkItem>> = _userWorks.asStateFlow()

    init {
        load()
        loadBody()
    }

    fun load() {
        _state.value = NovelUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                val detail = repository.detail(novelId)
                try {
                    history.record(detail.item)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // 履歴に残せなくても、閲覧には関係ない
                }
                launch {
                    _userWorks.value = try {
                        repository.userNovelsPreview(detail.author.id, 4)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        emptyList()
                    }
                }
                NovelUiState.Success(detail)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                NovelUiState.Error(e.toUserMessage())
            }
        }
    }

    fun loadBody() {
        _body.value = NovelBodyState.Loading
        viewModelScope.launch {
            _body.value = try {
                NovelBodyState.Success(repository.body(novelId))
            } catch (e: CancellationException) {
                throw e
            } catch (e: NovelTextParser.ParseException) {
                NovelBodyState.Error(e.message ?: "本文を読み取れませんでした")
            } catch (e: Exception) {
                NovelBodyState.Error(e.toUserMessage())
            }
        }
    }
}
