package com.sandolpin.xivpin.ui.feature.newest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import com.sandolpin.xivpin.data.repository.IllustRepository
import com.sandolpin.xivpin.data.repository.NovelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** 新着。「フォロー / 全体」×「イラスト / マンガ / 小説」の6本の一覧を、それぞれ別に保持する。 */
@HiltViewModel
class NewViewModel @Inject constructor(
    illustRepository: IllustRepository,
    novelRepository: NovelRepository,
) : ViewModel() {

    val followIllusts = illustRepository.followIllusts().cachedIn(viewModelScope)
    val followManga = illustRepository.followManga().cachedIn(viewModelScope)
    val followNovels = novelRepository.followNovels().cachedIn(viewModelScope)

    val allIllusts = illustRepository.newIllusts().cachedIn(viewModelScope)
    val allManga = illustRepository.newManga().cachedIn(viewModelScope)
    val allNovels = novelRepository.newNovels().cachedIn(viewModelScope)
}
