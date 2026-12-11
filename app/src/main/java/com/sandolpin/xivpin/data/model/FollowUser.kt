package com.sandolpin.xivpin.data.model

import androidx.compose.runtime.Immutable
import com.sandolpin.xivpin.data.paging.NextUrlPage
import com.sandolpin.xivpin.data.remote.dto.UserPreviewListResponse

/** フォロー中・フォロワーの一覧に出す、ユーザー1人分。 */
@Immutable
data class FollowUser(
    val id: Long,
    val name: String,
    val account: String,
    val avatarUrl: String?,
    val isFollowed: Boolean,
    /** 最近の作品(イラスト → 小説の順) */
    val works: List<WorkItem> = emptyList(),
)

/** @param alwaysFollowed フォロー中の一覧では、全員フォロー済みとして扱う(APIがis_followedを返さない場合の備え) */
fun UserPreviewListResponse.toPage(alwaysFollowed: Boolean): NextUrlPage<FollowUser> =
    NextUrlPage(
        items = userPreviews.map {
            FollowUser(
                id = it.user.id,
                name = it.user.name,
                account = it.user.account,
                avatarUrl = it.user.profileImageUrls?.medium,
                isFollowed = alwaysFollowed || it.user.isFollowed,
                works = (it.illusts.map { d -> d.toWorkItem() } + it.novels.map { d -> d.toWorkItem() }).take(3),
            )
        },
        nextUrl = nextUrl,
    )
