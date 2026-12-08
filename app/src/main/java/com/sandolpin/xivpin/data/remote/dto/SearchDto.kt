package com.sandolpin.xivpin.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 検索候補(v2/search/autocomplete)。 */
@Serializable
data class AutocompleteResponse(
    val tags: List<AutocompleteTagDto> = emptyList(),
)

@Serializable
data class AutocompleteTagDto(
    val name: String,
    @SerialName("translated_name") val translatedName: String? = null,
)

/**
 * 人気タグ(v1/trending-tags/illust, novel)。代表の作品が1件ついてくる。
 * 作品のキー名は、イラストは illust。小説は novel だと推測している(実機で要確認)ので、両方とも受ける。
 */
@Serializable
data class TrendTagDto(
    val tag: String,
    @SerialName("translated_name") val translatedName: String? = null,
    val illust: IllustDto? = null,
    val novel: NovelDto? = null,
)

@Serializable
data class TrendTagsResponse(
    @SerialName("trend_tags") val trendTags: List<TrendTagDto> = emptyList(),
)

/** 自分のブックマークの分類(v1/user/bookmark-tags/illust)。 */
@Serializable
data class BookmarkTagDto(
    val name: String,
    val count: Int = 0,
)

@Serializable
data class BookmarkTagsResponse(
    @SerialName("bookmark_tags") val bookmarkTags: List<BookmarkTagDto> = emptyList(),
)
