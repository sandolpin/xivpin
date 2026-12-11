package com.sandolpin.xivpin.data.model

import com.sandolpin.xivpin.data.paging.NextUrlPage
import com.sandolpin.xivpin.data.remote.dto.IllustDto
import com.sandolpin.xivpin.data.remote.dto.IllustListResponse
import com.sandolpin.xivpin.data.remote.dto.NovelDto
import com.sandolpin.xivpin.data.remote.dto.NovelListResponse

/** 極端に細長い・平たい画像でレイアウトが崩れないよう、縦横比の範囲を制限する。 */
private const val MIN_RATIO = 0.5f
private const val MAX_RATIO = 2f
private const val NOVEL_RATIO = 0.75f

/** Pixivの illust_ai_type は 2 が「AI生成」。 */
private const val AI_GENERATED = 2

fun IllustDto.toWorkItem(): WorkItem = WorkItem(
    id = id,
    type = when (type) {
        "manga" -> WorkType.MANGA
        "ugoira" -> WorkType.UGOIRA
        else -> WorkType.ILLUST
    },
    title = title,
    // 一覧は元の縦横比で出すので、正方形に切り抜かれる square_medium ではなく medium を使う
    thumbnailUrl = imageUrls?.medium ?: imageUrls?.large ?: imageUrls?.squareMedium,
    aspectRatio = if (width > 0 && height > 0) {
        (width.toFloat() / height).coerceIn(MIN_RATIO, MAX_RATIO)
    } else {
        1f
    },
    pageCount = pageCount,
    isBookmarked = isBookmarked,
    isR18 = xRestrict > 0,
    isR18G = xRestrict == 2,
    isAi = illustAiType == AI_GENERATED,
    authorId = user?.id ?: 0L,
    authorName = user?.name.orEmpty(),
    authorAvatarUrl = user?.profileImageUrls?.medium,
    tags = tags.map { it.name }.take(5),
    totalBookmarks = totalBookmarks,
)

fun NovelDto.toWorkItem(): WorkItem = WorkItem(
    id = id,
    type = WorkType.NOVEL,
    title = title,
    thumbnailUrl = imageUrls?.medium ?: imageUrls?.large ?: imageUrls?.squareMedium,
    aspectRatio = NOVEL_RATIO,
    pageCount = pageCount,
    isBookmarked = isBookmarked,
    isR18 = xRestrict > 0,
    isR18G = xRestrict == 2,
    isAi = novelAiType == AI_GENERATED,
    authorId = user?.id ?: 0L,
    authorName = user?.name.orEmpty(),
    authorAvatarUrl = user?.profileImageUrls?.medium,
    tags = tags.map { it.name }.take(5),
    totalBookmarks = totalBookmarks,
    textLength = textLength,
    seriesTitle = series?.title?.takeIf { it.isNotBlank() },
    postedDate = formatPostedDate(createDate),
)

fun IllustListResponse.toPage(): NextUrlPage<WorkItem> =
    NextUrlPage(items = illusts.map { it.toWorkItem() }, nextUrl = nextUrl)

fun NovelListResponse.toPage(): NextUrlPage<WorkItem> =
    NextUrlPage(items = novels.map { it.toWorkItem() }, nextUrl = nextUrl)

private val PostedFormat: java.time.format.DateTimeFormatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-M-d")

/** "2026-12-05T19:26:00+09:00" → "2026-12-5"(月・日の0は付けない)。読み取れなければ空。 */
private fun formatPostedDate(iso: String): String = try {
    java.time.OffsetDateTime.parse(iso).atZoneSameInstant(java.time.ZoneId.systemDefault()).format(PostedFormat)
} catch (e: Exception) {
    ""
}
