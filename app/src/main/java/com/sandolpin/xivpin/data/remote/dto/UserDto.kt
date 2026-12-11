package com.sandolpin.xivpin.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserDetailResponse(
    val user: UserDto,
    val profile: UserProfileDto? = null,
)

/** user/detail の profile 部分のうち、使うものだけ。 */
@Serializable
data class UserProfileDto(
    @SerialName("total_follow_users") val totalFollowUsers: Int = 0,
    @SerialName("total_illusts") val totalIllusts: Int = 0,
    @SerialName("total_manga") val totalManga: Int = 0,
    @SerialName("total_novels") val totalNovels: Int = 0,
    /** ユーザーが pixiv で設定しているヘッダー(背景)画像。未設定は null か空 */
    @SerialName("background_image_url") val backgroundImageUrl: String? = null,
)

@Serializable
data class UserDto(
    val id: Long,
    val name: String,
    val account: String = "",
    @SerialName("profile_image_urls") val profileImageUrls: ProfileImageUrls? = null,
    /** ユーザーの自己紹介(HTMLを含むことがある)。user/detail でのみ入る */
    val comment: String = "",
    @SerialName("is_followed") val isFollowed: Boolean = false,
)

@Serializable
data class ProfileImageUrls(
    val medium: String? = null,
)
