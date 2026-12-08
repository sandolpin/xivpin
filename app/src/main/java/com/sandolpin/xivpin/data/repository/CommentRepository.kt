package com.sandolpin.xivpin.data.repository

import com.sandolpin.xivpin.core.network.PixivApiService
import com.sandolpin.xivpin.data.model.Comment
import com.sandolpin.xivpin.data.model.toComment
import com.sandolpin.xivpin.data.remote.dto.CommentListResponse
import javax.inject.Inject
import javax.inject.Singleton

/** コメントの1ページ分。 */
data class CommentPage(
    val comments: List<Comment>,
    val nextUrl: String?,
    val total: Int?,
)

/** コメントの取得・投稿・削除。イラストと小説で、呼ぶAPIだけが違う。 */
@Singleton
class CommentRepository @Inject constructor(
    private val api: PixivApiService,
) {
    suspend fun first(workId: Long, isNovel: Boolean): CommentPage =
        (if (isNovel) api.novelComments(workId) else api.illustComments(workId)).toPage()

    suspend fun next(url: String): CommentPage = api.commentsByUrl(url).toPage()

    suspend fun replies(commentId: Long, isNovel: Boolean): List<Comment> =
        (if (isNovel) api.novelReplies(commentId) else api.illustReplies(commentId)).comments.map { it.toComment() }

    /** テキストか、スタンプのどちらかを送る。parentCommentId があれば返信。 */
    suspend fun add(
        workId: Long,
        isNovel: Boolean,
        text: String?,
        stampId: Long?,
        parentCommentId: Long?,
    ): Comment? {
        val response = if (isNovel) {
            api.addNovelComment(workId, text, stampId, parentCommentId)
        } else {
            api.addIllustComment(workId, text, stampId, parentCommentId)
        }
        return response.comment?.toComment()
    }

    suspend fun delete(commentId: Long, isNovel: Boolean) {
        if (isNovel) api.deleteNovelComment(commentId) else api.deleteIllustComment(commentId)
    }

    private fun CommentListResponse.toPage() =
        CommentPage(comments.map { it.toComment() }, nextUrl, totalComments)
}
