package com.sandolpin.xivpin.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.data.model.WorkType

/** 閲覧履歴の1件。カードを描くのに必要な項目だけを保存する(タグなどは持たない)。 */
@Entity(tableName = "history")
data class HistoryEntity(
    /** [WorkItem.stableKey]。同じ作品を開き直したら、この行を上書きして「いつ見たか」だけ更新する */
    @PrimaryKey val workKey: String,
    val workId: Long,
    val type: String,
    val isNovel: Boolean,
    val title: String,
    val thumbnailUrl: String?,
    val aspectRatio: Float,
    val pageCount: Int,
    val isR18: Boolean,
    val isAi: Boolean,
    val authorId: Long,
    val authorName: String,
    val authorAvatarUrl: String?,
    val textLength: Int,
    val seriesTitle: String?,
    val postedDate: String,
    /** 最後に見た時刻(ミリ秒) */
    val viewedAt: Long,
)

fun WorkItem.toHistory(viewedAt: Long) = HistoryEntity(
    workKey = stableKey,
    workId = id,
    type = type.name,
    isNovel = isNovel,
    title = title,
    thumbnailUrl = thumbnailUrl,
    aspectRatio = aspectRatio,
    pageCount = pageCount,
    isR18 = isR18,
    isAi = isAi,
    authorId = authorId,
    authorName = authorName,
    authorAvatarUrl = authorAvatarUrl,
    textLength = textLength,
    seriesTitle = seriesTitle,
    postedDate = postedDate,
    viewedAt = viewedAt,
)

fun HistoryEntity.toWorkItem() = WorkItem(
    id = workId,
    type = runCatching { WorkType.valueOf(type) }.getOrDefault(if (isNovel) WorkType.NOVEL else WorkType.ILLUST),
    title = title,
    thumbnailUrl = thumbnailUrl,
    aspectRatio = aspectRatio,
    pageCount = pageCount,
    isBookmarked = false, // 状態は BookmarkRepository が持つ(カードがそちらを優先して表示する)
    isR18 = isR18,
    isAi = isAi,
    authorId = authorId,
    authorName = authorName,
    authorAvatarUrl = authorAvatarUrl,
    textLength = textLength,
    seriesTitle = seriesTitle,
    postedDate = postedDate,
)
