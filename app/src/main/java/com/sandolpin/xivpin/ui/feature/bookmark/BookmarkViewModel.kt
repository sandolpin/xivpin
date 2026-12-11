package com.sandolpin.xivpin.ui.feature.bookmark

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import androidx.paging.map
import com.sandolpin.xivpin.data.repository.BookmarkRepository
import com.sandolpin.xivpin.core.network.PixivApiService
import com.sandolpin.xivpin.data.repository.IllustRepository
import com.sandolpin.xivpin.data.repository.NovelRepository
import com.sandolpin.xivpin.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/** 公開 / 非公開。非公開のブックマークは自分のものだけ見られる。 */
enum class BookmarkRestrict(val label: String, val api: String) {
    PUBLIC("公開", PixivApiService.RESTRICT_PUBLIC),
    PRIVATE("非公開", PixivApiService.RESTRICT_PRIVATE),
}

/**
 * 自分のブックマーク。公開/非公開を切り替えると、一覧を最初から読み直す。
 * 自分のユーザーIDは、マイ画面と同じ情報(UserRepository.me)が読み込まれるのを待って使う。
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BookmarkViewModel @Inject constructor(
    users: UserRepository,
    illustRepository: IllustRepository,
    novelRepository: NovelRepository,
    private val bookmarks: BookmarkRepository,
) : ViewModel() {

    private val _restrict = MutableStateFlow(BookmarkRestrict.PUBLIC)
    val restrict: StateFlow<BookmarkRestrict> = _restrict.asStateFlow()

    fun setRestrict(value: BookmarkRestrict) {
        _restrict.value = value
    }

    private val target = combine(users.me.map { it?.id }.filterNotNull().distinctUntilChanged(), _restrict) { id, r -> id to r }

    val illusts = target
        .flatMapLatest { (id, r) ->
            illustRepository.userBookmarksPaged(id, r.api).map { data ->
                // この一覧が非公開なら、並んでいる作品は非公開ブックマーク(ロック付きのハートで表示するため記録)
                data.map { it.also { w -> bookmarks.recordRestrict(w, r == BookmarkRestrict.PRIVATE) } }
            }
        }
        .cachedIn(viewModelScope)

    val novels = target
        .flatMapLatest { (id, r) ->
            novelRepository.userBookmarksPaged(id, r.api).map { data ->
                data.map { it.also { w -> bookmarks.recordRestrict(w, r == BookmarkRestrict.PRIVATE) } }
            }
        }
        .cachedIn(viewModelScope)
}
