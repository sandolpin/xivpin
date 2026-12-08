package com.sandolpin.xivpin.ui.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandolpin.xivpin.data.repository.HistoryEntry
import com.sandolpin.xivpin.data.repository.HistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 履歴画面。イラスト(マンガ含む)と小説の2つの一覧と、選択モード(長押しで入る)の選択状態を持つ。 */
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: HistoryRepository,
) : ViewModel() {

    val illusts: StateFlow<List<HistoryEntry>?> = repository.observe(isNovel = false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val novels: StateFlow<List<HistoryEntry>?> = repository.observe(isNovel = true)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 選択中の作品(stableKey)。空なら選択モードではない。 */
    private val _selected = MutableStateFlow<Set<String>>(emptySet())
    val selected: StateFlow<Set<String>> = _selected

    fun toggle(key: String) {
        _selected.update { if (key in it) it - key else it + key }
    }

    fun select(keys: Collection<String>) {
        _selected.value = keys.toSet()
    }

    fun clearSelection() {
        _selected.value = emptySet()
    }

    fun deleteSelected() {
        val keys = _selected.value
        _selected.value = emptySet()
        viewModelScope.launch { repository.delete(keys) }
    }
}
