package com.sandolpin.xivpin.ui.feature.follow

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.cachedIn
import com.sandolpin.xivpin.core.network.PixivApiService
import com.sandolpin.xivpin.data.repository.UserRepository
import com.sandolpin.xivpin.ui.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest

/** フォロー中(公開 / 非公開を切り替え可)とフォロワーの一覧。 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FollowListViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    userRepository: UserRepository,
) : ViewModel() {

    val route = savedStateHandle.toRoute<Route.FollowList>()

    private val _isPrivate = MutableStateFlow(false)
    val isPrivate: StateFlow<Boolean> = _isPrivate.asStateFlow()

    fun setPrivate(value: Boolean) {
        _isPrivate.value = value
    }

    val users = if (route.isFollower) {
        userRepository.followers(route.userId)
    } else {
        _isPrivate.flatMapLatest { private ->
            userRepository.following(
                route.userId,
                if (private) PixivApiService.RESTRICT_PRIVATE else PixivApiService.RESTRICT_PUBLIC,
            )
        }
    }.cachedIn(viewModelScope)
}
