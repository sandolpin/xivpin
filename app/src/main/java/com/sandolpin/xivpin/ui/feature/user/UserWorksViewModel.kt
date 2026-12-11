package com.sandolpin.xivpin.ui.feature.user

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.cachedIn
import com.sandolpin.xivpin.core.network.PixivApiService
import com.sandolpin.xivpin.data.repository.IllustRepository
import com.sandolpin.xivpin.data.repository.NovelRepository
import com.sandolpin.xivpin.ui.navigation.Route
import com.sandolpin.xivpin.ui.navigation.UserWorksKind
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** ユーザー詳細の矢印から開く、全件一覧(イラスト・マンガ・ブックマーク)。 */
@HiltViewModel
class UserWorksViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repository: IllustRepository,
    novels: NovelRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<Route.UserWorks>()

    val works = when (route.kind) {
        UserWorksKind.MANGA -> repository.userWorksPaged(route.userId, PixivApiService.CONTENT_MANGA)
        UserWorksKind.NOVEL -> novels.userNovelsPaged(route.userId)
        UserWorksKind.BOOKMARK -> repository.userBookmarksPaged(route.userId)
        else -> repository.userWorksPaged(route.userId, PixivApiService.CONTENT_ILLUST)
    }.cachedIn(viewModelScope)
}
