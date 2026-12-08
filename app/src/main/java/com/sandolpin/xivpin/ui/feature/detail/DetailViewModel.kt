package com.sandolpin.xivpin.ui.feature.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.cachedIn
import com.sandolpin.xivpin.core.util.toUserMessage
import com.sandolpin.xivpin.data.model.IllustDetail
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.data.repository.HistoryRepository
import com.sandolpin.xivpin.data.repository.IllustRepository
import com.sandolpin.xivpin.ui.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Error(val message: String) : DetailUiState
    data class Success(val detail: IllustDetail) : DetailUiState
}

/** 閲覧画面(イラスト・マンガ・うごイラ)。開いた作品のIDは、画面遷移の引数から受け取る。 */
@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: IllustRepository,
    private val history: HistoryRepository,
) : ViewModel() {

    private val workId: Long = savedStateHandle.toRoute<Route.Detail>().workId

    private val _state = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    /** 作者の最近の作品(ユーザーカードに4件)。詳細とは別に読み込み、失敗しても画面は止めない。 */
    private val _userWorks = MutableStateFlow<List<WorkItem>>(emptyList())
    val userWorks: StateFlow<List<WorkItem>> = _userWorks.asStateFlow()

    /** 関連作品(画面下の一覧)。 */
    val related = repository.related(workId).cachedIn(viewModelScope)

    init {
        load()
    }

    fun load() {
        _state.value = DetailUiState.Loading
        viewModelScope.launch {
            try {
                val detail = repository.detail(workId)
                _state.value = DetailUiState.Success(detail)
                recordHistory(detail.item)
                loadUserWorks(detail.author.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = DetailUiState.Error(e.toUserMessage())
            }
        }
    }

    /** 履歴に残す。失敗しても閲覧には関係ないので、握りつぶす。 */
    private suspend fun recordHistory(item: WorkItem) {
        try {
            history.record(item)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
        }
    }

    private suspend fun loadUserWorks(userId: Long) {
        try {
            _userWorks.value = repository.userWorks(userId, USER_WORKS_COUNT)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // ユーザーカードの作品が出ないだけなので、握りつぶす
        }
    }

    private companion object {
        const val USER_WORKS_COUNT = 4
    }
}
