package com.sandolpin.xivpin.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** ブックマークの詳細(v2/illust/bookmark/detail, v2/novel/bookmark/detail)。タグの登録状態を知るために使う。 */
@Serializable
data class BookmarkDetailResponse(
    @SerialName("bookmark_detail") val bookmarkDetail: BookmarkDetailDto,
)

@Serializable
data class BookmarkDetailDto(
    @SerialName("is_bookmarked") val isBookmarked: Boolean = false,
    val restrict: String = "public",
    val tags: List<BookmarkDetailTagDto> = emptyList(),
)

@Serializable
data class BookmarkDetailTagDto(
    val name: String,
    @SerialName("is_registered") val isRegistered: Boolean = false,
)
