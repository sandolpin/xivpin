package com.sandolpin.xivpin.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** フォロー中・フォロワーの一覧(v1/user/following, v1/user/follower)。作品の見本(illusts, novels)は使わない。 */
@Serializable
data class UserPreviewListResponse(
    @SerialName("user_previews") val userPreviews: List<UserPreviewDto> = emptyList(),
    @SerialName("next_url") val nextUrl: String? = null,
)

@Serializable
data class UserPreviewDto(
    val user: UserDto,
    /** そのユーザーの最近の作品(通常は3件ほど)。フォロー一覧のカードに並べる */
    val illusts: List<IllustDto> = emptyList(),
    val novels: List<NovelDto> = emptyList(),
)
