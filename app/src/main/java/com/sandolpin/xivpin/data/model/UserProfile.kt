package com.sandolpin.xivpin.data.model

import androidx.compose.runtime.Immutable
import com.sandolpin.xivpin.core.util.htmlToPlainText
import com.sandolpin.xivpin.data.remote.dto.UserDetailResponse

/** ユーザー詳細画面に必要な、ユーザー1人分のプロフィール。 */
@Immutable
data class UserProfile(
    val id: Long,
    val name: String,
    val account: String,
    val avatarUrl: String?,
    /** 自己紹介(文字だけに直したもの)。空のこともある */
    val comment: String,
    val isFollowed: Boolean,
    val followCount: Int,
    val illustCount: Int,
    val mangaCount: Int,
    val novelCount: Int = 0,
    /** pixiv で設定しているヘッダー画像 */
    val backgroundImageUrl: String? = null,
)

fun UserDetailResponse.toProfile(): UserProfile = UserProfile(
    id = user.id,
    name = user.name,
    account = user.account,
    avatarUrl = user.profileImageUrls?.medium,
    comment = user.comment.htmlToPlainText(),
    isFollowed = user.isFollowed,
    followCount = profile?.totalFollowUsers ?: 0,
    illustCount = profile?.totalIllusts ?: 0,
    mangaCount = profile?.totalManga ?: 0,
    novelCount = profile?.totalNovels ?: 0,
    backgroundImageUrl = profile?.backgroundImageUrl?.takeIf { it.isNotBlank() },
)
