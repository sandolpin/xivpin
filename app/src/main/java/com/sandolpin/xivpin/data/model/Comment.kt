package com.sandolpin.xivpin.data.model

import androidx.compose.runtime.Immutable
import com.sandolpin.xivpin.data.remote.dto.CommentDto
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Immutable
data class Comment(
    val id: Long,
    val text: String,
    /** 表示用の日時(例: 2026/7/26 12:14) */
    val date: String,
    val authorId: Long,
    val authorName: String,
    val authorAvatarUrl: String?,
    /** スタンプのコメントのとき、その画像URL(テキストは空) */
    val stampUrl: String?,
    val hasReplies: Boolean,
)

private val CommentDateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy/M/d HH:mm")

fun CommentDto.toComment(): Comment = Comment(
    id = id,
    text = comment,
    date = try {
        OffsetDateTime.parse(date).atZoneSameInstant(ZoneId.systemDefault()).format(CommentDateFormat)
    } catch (e: Exception) {
        date
    },
    authorId = user?.id ?: 0L,
    authorName = user?.name.orEmpty(),
    authorAvatarUrl = user?.profileImageUrls?.medium,
    stampUrl = stamp?.stampUrl?.takeIf { it.isNotBlank() },
    hasReplies = hasReplies,
)
