package com.sandolpin.xivpin.ui.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import com.sandolpin.xivpin.data.repository.IllustRepository
import com.sandolpin.xivpin.data.repository.NovelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * ホーム。段階2では、一覧部品の動作確認のため「おすすめ」を3タブに出すだけ。
 * 段階3で、本来の構成(フォロー中・ランキングなど)と上部バーの操作を足す。
 *
 * cachedIn: 読み込んだページをViewModelに保持する。画面を離れて戻っても、最初から読み直さずに済む。
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    illustRepository: IllustRepository,
    novelRepository: NovelRepository,
) : ViewModel() {

    val illusts = illustRepository.recommendedIllusts().cachedIn(viewModelScope)
    val manga = illustRepository.recommendedManga().cachedIn(viewModelScope)
    val novels = novelRepository.recommendedNovels().cachedIn(viewModelScope)
}
