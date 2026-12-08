package com.sandolpin.xivpin.data.model

import androidx.compose.runtime.Immutable
import com.sandolpin.xivpin.core.datastore.PreviewQuality
import com.sandolpin.xivpin.core.util.formatPixivDate
import com.sandolpin.xivpin.core.util.htmlToPlainText
import com.sandolpin.xivpin.data.remote.dto.IllustDto

@Immutable
data class WorkAuthor(
    val id: Long,
    val name: String,
    val account: String,
    val avatarUrl: String?,
    val isFollowed: Boolean,
)

/** 閲覧画面に必要な、イラスト・マンガ・うごイラ1件の詳細。 */
@Immutable
data class IllustDetail(
    /** 一覧と同じ形の情報。ハートの操作などはこれを使う */
    val item: WorkItem,
    /** 各ページの画像(閲覧画面用の大きさ)。1枚の作品でも1件入る */
    val pageUrls: List<String>,
    /** 設定の「プレビュー画像の品質」が「中」のときの各ページ */
    val pageMediumUrls: List<String>,
    /** 「オリジナル」のとき。取れないページは大きさ「高」で代用している */
    val pageOriginalUrls: List<String>,
    /** 1枚目の縦横比(切り詰めなし)。画像の高さを先に決めるために使う */
    val firstPageAspect: Float,
    val caption: String,
    val tags: List<String>,
    val viewCount: Int,
    val bookmarkCount: Int,
    val commentCount: Int,
    val createdAt: String,
    val author: WorkAuthor,
)

fun IllustDto.toDetail(): IllustDetail {
    val pages = if (metaPages.isNotEmpty()) {
        metaPages.mapNotNull { it.imageUrls?.large ?: it.imageUrls?.medium }
    } else {
        listOfNotNull(imageUrls?.large ?: imageUrls?.medium)
    }
    val mediumPages = if (metaPages.isNotEmpty()) {
        metaPages.mapNotNull { it.imageUrls?.medium ?: it.imageUrls?.large }
    } else {
        listOfNotNull(imageUrls?.medium ?: imageUrls?.large)
    }
    val originalPages = if (metaPages.isNotEmpty()) {
        metaPages.mapNotNull { it.imageUrls?.original ?: it.imageUrls?.large ?: it.imageUrls?.medium }
    } else {
        listOfNotNull(metaSinglePage?.originalImageUrl ?: imageUrls?.large ?: imageUrls?.medium)
    }
    return IllustDetail(
        item = toWorkItem(),
        pageUrls = pages,
        pageMediumUrls = mediumPages,
        pageOriginalUrls = originalPages,
        firstPageAspect = if (width > 0 && height > 0) width.toFloat() / height else 1f,
        caption = caption.htmlToPlainText(),
        tags = tags.map { it.name },
        viewCount = totalView,
        bookmarkCount = totalBookmarks,
        commentCount = totalComments,
        createdAt = formatPixivDate(createDate),
        author = WorkAuthor(
            id = user?.id ?: 0L,
            name = user?.name.orEmpty(),
            account = user?.account.orEmpty(),
            avatarUrl = user?.profileImageUrls?.medium,
            isFollowed = user?.isFollowed ?: false,
        ),
    )
}

/** 設定の画質に合わせた各ページのURL。 */
fun IllustDetail.pageUrlsFor(quality: PreviewQuality): List<String> = when (quality) {
    PreviewQuality.MEDIUM -> pageMediumUrls
    PreviewQuality.HIGH -> pageUrls
    PreviewQuality.ORIGINAL -> pageOriginalUrls
}
