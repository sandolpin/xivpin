package com.sandolpin.xivpin.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CommentStampDto(
    @SerialName("stamp_id") val stampId: Long? = null,
    @SerialName("stamp_url") val stampUrl: String? = null,
)

@Serializable
data class CommentDto(
    val id: Long,
    val comment: String = "",
    val date: String = "",
    val user: UserDto? = null,
    @SerialName("has_replies") val hasReplies: Boolean = false,
    val stamp: CommentStampDto? = null,
)

@Serializable
data class CommentListResponse(
    val comments: List<CommentDto> = emptyList(),
    @SerialName("next_url") val nextUrl: String? = null,
    @SerialName("total_comments") val totalComments: Int? = null,
)

/** コメント投稿の応答。 */
@Serializable
data class AddCommentResponse(
    val comment: CommentDto? = null,
)
