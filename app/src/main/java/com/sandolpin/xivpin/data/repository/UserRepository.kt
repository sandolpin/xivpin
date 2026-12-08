package com.sandolpin.xivpin.data.repository

import com.sandolpin.xivpin.core.network.PixivApiService
import com.sandolpin.xivpin.data.model.UserProfile
import com.sandolpin.xivpin.data.model.toProfile
import com.sandolpin.xivpin.data.remote.dto.UserDto
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.sandolpin.xivpin.data.model.FollowUser
import com.sandolpin.xivpin.data.model.toPage
import com.sandolpin.xivpin.data.paging.NextUrlPagingSource
import com.sandolpin.xivpin.data.remote.dto.UserPreviewListResponse
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** ユーザー情報。ログイン中の自分の情報と、ユーザー詳細用のプロフィール。 */
@Singleton
class UserRepository @Inject constructor(
    private val api: PixivApiService,
) {
    private val _me = MutableStateFlow<UserDto?>(null)

    /** ログイン中の自分。取得できるまでは null。 */
    val me: StateFlow<UserDto?> = _me.asStateFlow()

    /** 失敗しても画面は動くので(アバターが灰色の丸のままになるだけ)、例外は出さず結果だけ返す。 */
    suspend fun loadMe(userId: String): Boolean {
        val id = userId.toLongOrNull() ?: return false
        return try {
            _me.value = api.userDetail(id).user
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    suspend fun profile(userId: Long): UserProfile = api.userDetail(userId).toProfile()

    /** フォロー中のユーザー(全件、next_urlでたどる)。restrict は RESTRICT_PUBLIC / RESTRICT_PRIVATE。 */
    fun following(userId: Long, restrict: String): Flow<PagingData<FollowUser>> =
        userPager(alwaysFollowed = true, first = { api.following(userId, restrict) })

    fun followers(userId: Long): Flow<PagingData<FollowUser>> =
        userPager(alwaysFollowed = false, first = { api.followers(userId) })

    private fun userPager(
        alwaysFollowed: Boolean,
        first: suspend () -> UserPreviewListResponse,
    ): Flow<PagingData<FollowUser>> =
        Pager(PagingConfig(pageSize = 30, enablePlaceholders = false)) {
            NextUrlPagingSource(
                first = { first().toPage(alwaysFollowed) },
                next = { url -> api.userPreviewsByUrl(url).toPage(alwaysFollowed) },
                keySelector = { it.id },
            )
        }.flow

    fun reset() {
        _me.value = null
    }
}
