package com.sandolpin.xivpin.ui.feature.user

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.sandolpin.xivpin.core.network.PixivApiService
import com.sandolpin.xivpin.core.util.toUserMessage
import com.sandolpin.xivpin.data.model.UserProfile
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.data.repository.IllustRepository
import com.sandolpin.xivpin.data.repository.NovelRepository
import com.sandolpin.xivpin.data.repository.UserRepository
import com.sandolpin.xivpin.ui.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

sealed interface ProfileState {
    data object Loading : ProfileState
    data class Error(val message: String) : ProfileState
    data class Success(val profile: UserProfile) : ProfileState
}

/** ユーザー詳細の1セクション(イラスト・マンガ・ブックマーク)の表示状態。 */
sealed interface SectionState {
    data object Loading : SectionState
    data class Loaded(val items: List<WorkItem>) : SectionState

    /** 相手がブックマークを公開していない(APIが4xxで拒否した) */
    data object Private : SectionState
    data object Failed : SectionState
}

/**
 * ユーザー詳細。プロフィールと、3つのセクションの見本(各8件)を、別々に読み込む。
 * どれかが失敗しても、他の部分は表示できる。
 */
@HiltViewModel
class UserDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val users: UserRepository,
    private val illusts: IllustRepository,
    private val novels: NovelRepository,
) : ViewModel() {

    private val userId: Long = savedStateHandle.toRoute<Route.UserDetail>().userId

    private val _profile = MutableStateFlow<ProfileState>(ProfileState.Loading)
    val profile: StateFlow<ProfileState> = _profile.asStateFlow()

    private val _illustSection = MutableStateFlow<SectionState>(SectionState.Loading)
    val illustSection: StateFlow<SectionState> = _illustSection.asStateFlow()

    private val _mangaSection = MutableStateFlow<SectionState>(SectionState.Loading)
    val mangaSection: StateFlow<SectionState> = _mangaSection.asStateFlow()

    private val _novelSection = MutableStateFlow<SectionState>(SectionState.Loading)
    val novelSection: StateFlow<SectionState> = _novelSection.asStateFlow()

    private val _bookmarkSection = MutableStateFlow<SectionState>(SectionState.Loading)
    val bookmarkSection: StateFlow<SectionState> = _bookmarkSection.asStateFlow()

    init {
        load()
    }

    fun load() {
        _profile.value = ProfileState.Loading
        _illustSection.value = SectionState.Loading
        _mangaSection.value = SectionState.Loading
        _novelSection.value = SectionState.Loading
        _bookmarkSection.value = SectionState.Loading

        viewModelScope.launch {
            try {
                _profile.value = ProfileState.Success(users.profile(userId))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _profile.value = ProfileState.Error(e.toUserMessage())
            }
        }
        launchSection(_illustSection) {
            illusts.userWorksPreview(userId, PixivApiService.CONTENT_ILLUST, PREVIEW_COUNT)
        }
        launchSection(_mangaSection) {
            illusts.userWorksPreview(userId, PixivApiService.CONTENT_MANGA, PREVIEW_COUNT)
        }
        launchSection(_novelSection) {
            novels.userNovelsPreview(userId, NOVEL_PREVIEW_COUNT)
        }
        launchSection(_bookmarkSection) {
            illusts.userBookmarksPreview(userId, PREVIEW_COUNT)
        }
    }

    private fun launchSection(target: MutableStateFlow<SectionState>, request: suspend () -> List<WorkItem>) {
        viewModelScope.launch {
            target.value = try {
                SectionState.Loaded(request())
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                // 4xx は、相手が公開していない(または存在しない)ことが多い
                if (e.code() in 400..499) SectionState.Private else SectionState.Failed
            } catch (e: Exception) {
                SectionState.Failed
            }
        }
    }

    private companion object {
        /** 4列×2段 */
        const val PREVIEW_COUNT = 8

        /** 小説は横長のカードなので3件 */
        const val NOVEL_PREVIEW_COUNT = 3
    }
}
