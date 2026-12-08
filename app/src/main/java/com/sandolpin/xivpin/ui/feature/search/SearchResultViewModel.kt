package com.sandolpin.xivpin.ui.feature.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.sandolpin.xivpin.core.datastore.SettingsDataStore
import com.sandolpin.xivpin.data.model.SearchFilter
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.data.repository.SearchRepository
import com.sandolpin.xivpin.ui.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

/**
 * 検索結果。検索語は画面の引数、絞り込み条件は設定の検索設定を初期値にして、画面の中で変えられる。
 * 条件が変わると、イラスト・小説の両方が最初から読み直される。
 */
@HiltViewModel
class SearchResultViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: SearchRepository,
    settings: SettingsDataStore,
) : ViewModel() {

    val word: String = savedStateHandle.toRoute<Route.SearchResult>().word

    /** 設定を読み終えるまでは null。 */
    private val _filter = MutableStateFlow<SearchFilter?>(null)
    val filter: StateFlow<SearchFilter?> = _filter.asStateFlow()

    /** 設定どおりの初期条件。「条件が変えられているか」の判定に使う。 */
    private val _defaults = MutableStateFlow<SearchFilter?>(null)
    val defaults: StateFlow<SearchFilter?> = _defaults.asStateFlow()

    init {
        viewModelScope.launch {
            val initial = SearchFilter.fromSettings(settings.settings.first())
            _defaults.value = initial
            _filter.value = initial
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val illusts: Flow<PagingData<WorkItem>> = _filter.filterNotNull()
        .flatMapLatest { repository.searchIllusts(word, it) }
        .cachedIn(viewModelScope)

    @OptIn(ExperimentalCoroutinesApi::class)
    val novels: Flow<PagingData<WorkItem>> = _filter.filterNotNull()
        .flatMapLatest { repository.searchNovels(word, it) }
        .cachedIn(viewModelScope)

    fun applyFilter(filter: SearchFilter) {
        _filter.value = filter
    }
}
