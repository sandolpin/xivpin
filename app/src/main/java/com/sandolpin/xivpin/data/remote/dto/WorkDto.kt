package com.sandolpin.xivpin.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WorkImageUrls(
    @SerialName("square_medium") val squareMedium: String? = null,
    val medium: String? = null,
    val large: String? = null,
    val original: String? = null,
)

@Serializable
data class TagDto(
    val name: String,
    @SerialName("translated_name") val translatedName: String? = null,
)

@Serializable
data class MetaSinglePageDto(
    @SerialName("original_image_url") val originalImageUrl: String? = null,
)

@Serializable
data class MetaPageDto(
    @SerialName("image_urls") val imageUrls: WorkImageUrls? = null,
)

/** イラスト・マンガ・うごイラ共通。type で区別する("illust" / "manga" / "ugoira")。 */
@Serializable
data class IllustDto(
    val id: Long,
    val title: String = "",
    val type: String = "illust",
    @SerialName("image_urls") val imageUrls: WorkImageUrls? = null,
    val caption: String = "",
    val user: UserDto? = null,
    val tags: List<TagDto> = emptyList(),
    @SerialName("create_date") val createDate: String = "",
    @SerialName("page_count") val pageCount: Int = 1,
    val width: Int = 0,
    val height: Int = 0,
    @SerialName("x_restrict") val xRestrict: Int = 0,
    /** 0:未設定 1:AI不使用 2:AI生成 */
    @SerialName("illust_ai_type") val illustAiType: Int = 0,
    @SerialName("meta_single_page") val metaSinglePage: MetaSinglePageDto? = null,
    @SerialName("meta_pages") val metaPages: List<MetaPageDto> = emptyList(),
    @SerialName("total_view") val totalView: Int = 0,
    @SerialName("total_bookmarks") val totalBookmarks: Int = 0,
    @SerialName("total_comments") val totalComments: Int = 0,
    @SerialName("is_bookmarked") val isBookmarked: Boolean = false,
)

@Serializable
data class IllustDetailResponse(
    val illust: IllustDto,
)

@Serializable
data class IllustListResponse(
    val illusts: List<IllustDto> = emptyList(),
    @SerialName("next_url") val nextUrl: String? = null,
)

@Serializable
data class NovelSeriesDto(
    val id: Long? = null,
    val title: String? = null,
)

@Serializable
data class NovelDetailResponse(
    val novel: NovelDto,
    /** シリーズ小説の、前の話・次の話(非公式・未確認の項目名) */
    @SerialName("series_prev") val seriesPrev: NovelDto? = null,
    @SerialName("series_next") val seriesNext: NovelDto? = null,
)

@Serializable
data class NovelDto(
    val id: Long,
    val title: String = "",
    val caption: String = "",
    @SerialName("image_urls") val imageUrls: WorkImageUrls? = null,
    val user: UserDto? = null,
    val tags: List<TagDto> = emptyList(),
    @SerialName("create_date") val createDate: String = "",
    @SerialName("page_count") val pageCount: Int = 1,
    @SerialName("text_length") val textLength: Int = 0,
    @SerialName("x_restrict") val xRestrict: Int = 0,
    @SerialName("novel_ai_type") val novelAiType: Int = 0,
    val series: NovelSeriesDto? = null,
    @SerialName("total_view") val totalView: Int = 0,
    @SerialName("total_bookmarks") val totalBookmarks: Int = 0,
    @SerialName("is_bookmarked") val isBookmarked: Boolean = false,
    @SerialName("total_comments") val totalComments: Int = 0,
)

@Serializable
data class NovelListResponse(
    val novels: List<NovelDto> = emptyList(),
    @SerialName("next_url") val nextUrl: String? = null,
)
