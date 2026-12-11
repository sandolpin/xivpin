package com.sandolpin.xivpin.ui.feature.viewer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.sandolpin.xivpin.core.datastore.PreviewQuality
import com.sandolpin.xivpin.core.util.toUserMessage
import com.sandolpin.xivpin.data.model.IllustDetail
import com.sandolpin.xivpin.data.model.pageUrlsFor
import com.sandolpin.xivpin.data.model.WorkType
import com.sandolpin.xivpin.data.repository.IllustRepository
import com.sandolpin.xivpin.data.repository.UgoiraRepository
import com.sandolpin.xivpin.ui.feature.detail.UgoiraUiState
import com.sandolpin.xivpin.ui.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ViewerUiState {
    data object Loading : ViewerUiState
    data class Error(val message: String) : ViewerUiState

    /** @param pages 各ページのオリジナル画質の画像URL */
    data class Success(val detail: IllustDetail, val pages: List<String>) : ViewerUiState
}

/**
 * 全画面ビューア。表示する画像は常にオリジナル画質(設定のプレビュー画質は閲覧画面用)。
 * 直前に閲覧画面で開いた作品なら、詳細はキャッシュから出るので、通信なしで開く。
 */
@HiltViewModel
class ViewerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: IllustRepository,
    private val ugoiraRepository: UgoiraRepository,
) : ViewModel() {

    private val workId: Long = savedStateHandle.toRoute<Route.Viewer>().workId

    private val _state = MutableStateFlow<ViewerUiState>(ViewerUiState.Loading)
    val state: StateFlow<ViewerUiState> = _state.asStateFlow()

    /** うごイラのコマ。うごイラ以外の作品では None のまま。 */
    private val _ugoira = MutableStateFlow<UgoiraUiState>(UgoiraUiState.None)
    val ugoira: StateFlow<UgoiraUiState> = _ugoira.asStateFlow()

    init {
        load()
    }

    fun loadUgoira() {
        _ugoira.value = UgoiraUiState.Loading
        viewModelScope.launch {
            _ugoira.value = try {
                UgoiraUiState.Ready(ugoiraRepository.load(workId))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UgoiraUiState.Error(e.toUserMessage())
            }
        }
    }

    fun load() {
        _state.value = ViewerUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                val detail = repository.cachedDetail(workId) ?: repository.detail(workId)
                if (detail.item.type == WorkType.UGOIRA) loadUgoira()
                ViewerUiState.Success(detail, detail.pageUrlsFor(PreviewQuality.ORIGINAL))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ViewerUiState.Error(e.toUserMessage())
            }
        }
    }
}
