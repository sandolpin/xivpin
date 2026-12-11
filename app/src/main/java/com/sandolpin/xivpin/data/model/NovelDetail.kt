package com.sandolpin.xivpin.data.model

import androidx.compose.runtime.Immutable
import com.sandolpin.xivpin.core.util.formatPixivDate
import com.sandolpin.xivpin.core.util.htmlToPlainText
import com.sandolpin.xivpin.data.remote.dto.NovelDto

/** 小説の詳細画面に必要な情報(本文は別。[NovelBlock])。 */
@Immutable
data class NovelDetail(
    val item: WorkItem,
    val caption: String,
    val tags: List<String>,
    val viewCount: Int,
    val bookmarkCount: Int,
    val textLength: Int,
    val seriesTitle: String?,
    val createdAt: String,
    val author: WorkAuthor,
    val commentCount: Int = 0,
    val seriesId: Long? = null,
    /** シリーズの前の話・次の話(無ければ null) */
    val seriesPrev: WorkItem? = null,
    val seriesNext: WorkItem? = null,
)

fun NovelDto.toDetail(): NovelDetail = NovelDetail(
    item = toWorkItem(),
    caption = caption.htmlToPlainText(),
    tags = tags.map { it.name },
    viewCount = totalView,
    bookmarkCount = totalBookmarks,
    textLength = textLength,
    seriesTitle = series?.title?.takeIf { it.isNotBlank() },
    createdAt = formatPixivDate(createDate),
    commentCount = totalComments,
    seriesId = series?.id?.takeIf { it > 0 },
    author = WorkAuthor(
        id = user?.id ?: 0L,
        name = user?.name.orEmpty(),
        account = user?.account.orEmpty(),
        avatarUrl = user?.profileImageUrls?.medium,
        isFollowed = user?.isFollowed ?: false,
    ),
)

/** 本文を、表示の単位に分けたもの。 */
sealed interface NovelBlock {
    /** 本文の一かたまり(長い本文を、画面に出る分だけ組むために分けている)。 */
    data class Text(val text: String) : NovelBlock

    /** [chapter:見出し] */
    data class Chapter(val title: String) : NovelBlock

    /** [newpage] */
    data object PageBreak : NovelBlock

    /** [uploadedimage:ID] で差し込まれた画像。 */
    data class Image(val url: String) : NovelBlock
}
