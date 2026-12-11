package com.sandolpin.xivpin.core.network

import com.sandolpin.xivpin.data.remote.dto.AutocompleteResponse
import com.sandolpin.xivpin.data.remote.dto.BookmarkDetailResponse
import com.sandolpin.xivpin.data.remote.dto.BookmarkTagsResponse
import com.sandolpin.xivpin.data.remote.dto.UserPreviewListResponse
import com.sandolpin.xivpin.data.remote.dto.IllustDetailResponse
import com.sandolpin.xivpin.data.remote.dto.IllustListResponse
import com.sandolpin.xivpin.data.remote.dto.AddCommentResponse
import com.sandolpin.xivpin.data.remote.dto.CommentListResponse
import com.sandolpin.xivpin.data.remote.dto.NovelDetailResponse
import com.sandolpin.xivpin.data.remote.dto.NovelListResponse
import com.sandolpin.xivpin.data.remote.dto.TrendTagsResponse
import com.sandolpin.xivpin.data.remote.dto.UserDetailResponse
import okhttp3.ResponseBody
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.QueryMap
import retrofit2.http.Url

/**
 * app-api.pixiv.net 向け。必要になった段階でエンドポイントを足していく。
 * 段階2では、おすすめ一覧(一覧部品の確認用)とブックマークの追加・解除を定義する。
 */
interface PixivApiService {

    @GET("v1/user/detail")
    suspend fun userDetail(@Query("user_id") userId: Long): UserDetailResponse

    // ---- 作品一覧(1ページ目) ----

    @GET("v1/illust/recommended")
    suspend fun recommendedIllusts(
        @Query("filter") filter: String = FILTER_ANDROID,
    ): IllustListResponse

    @GET("v1/manga/recommended")
    suspend fun recommendedManga(
        @Query("filter") filter: String = FILTER_ANDROID,
    ): IllustListResponse

    // ---- コメント(エンドポイント・項目名は非公式。未確認) ----

    @GET("v3/illust/comments")
    suspend fun illustComments(@Query("illust_id") illustId: Long): CommentListResponse

    @GET("v3/novel/comments")
    suspend fun novelComments(@Query("novel_id") novelId: Long): CommentListResponse

    @GET("v2/illust/comment/replies")
    suspend fun illustReplies(@Query("comment_id") commentId: Long): CommentListResponse

    @GET("v2/novel/comment/replies")
    suspend fun novelReplies(@Query("comment_id") commentId: Long): CommentListResponse

    @GET
    suspend fun commentsByUrl(@Url url: String): CommentListResponse

    @FormUrlEncoded
    @POST("v1/illust/comment/add")
    suspend fun addIllustComment(
        @Field("illust_id") illustId: Long,
        @Field("comment") comment: String? = null,
        @Field("stamp_id") stampId: Long? = null,
        @Field("parent_comment_id") parentCommentId: Long? = null,
    ): AddCommentResponse

    @FormUrlEncoded
    @POST("v1/novel/comment/add")
    suspend fun addNovelComment(
        @Field("novel_id") novelId: Long,
        @Field("comment") comment: String? = null,
        @Field("stamp_id") stampId: Long? = null,
        @Field("parent_comment_id") parentCommentId: Long? = null,
    ): AddCommentResponse

    @FormUrlEncoded
    @POST("v1/illust/comment/delete")
    suspend fun deleteIllustComment(@Field("comment_id") commentId: Long)

    @FormUrlEncoded
    @POST("v1/novel/comment/delete")
    suspend fun deleteNovelComment(@Field("comment_id") commentId: Long)

    /** 小説の情報(本文は含まない)。 */
    @GET("v2/novel/detail")
    suspend fun novelDetail(@Query("novel_id") novelId: Long): NovelDetailResponse

    /** 小説の本文。HTMLが返り、その中にJSONで本文が入っている(形式は非公式・未確認)。 */
    @GET("webview/v2/novel")
    suspend fun novelWebview(
        @Query("id") id: Long,
        @Query("viewer_version") viewerVersion: String = "20221031_ai",
    ): ResponseBody

    /** 小説の関連作品(非公式・未確認)。 */
    @GET("v1/novel/related")
    suspend fun relatedNovels(@Query("novel_id") novelId: Long): NovelListResponse

    /** そのユーザーの小説(非公式・未確認)。 */
    @GET("v1/user/novels")
    suspend fun userNovels(@Query("user_id") userId: Long): NovelListResponse

    /** シリーズ小説の話の一覧(非公式・未確認)。 */
    @GET("v2/novel/series")
    suspend fun novelSeries(@Query("series_id") seriesId: Long): NovelListResponse

    /** うごイラのコマ(zip)の場所と、コマごとの表示時間(非公式・未確認)。 */
    @GET("v1/ugoira/metadata")
    suspend fun ugoiraMetadata(@Query("illust_id") illustId: Long): com.sandolpin.xivpin.data.remote.dto.UgoiraMetadataResponse

    @GET("v1/novel/recommended")
    suspend fun recommendedNovels(): NovelListResponse

    /** 全体の新着。contentType は "illust" か "manga"。 */
    @GET("v1/illust/new")
    suspend fun newIllusts(
        @Query("content_type") contentType: String,
        @Query("filter") filter: String = FILTER_ANDROID,
    ): IllustListResponse

    @GET("v1/novel/new")
    suspend fun newNovels(): NovelListResponse

    /** フォロー中のユーザーの新着。イラスト・マンガ・うごイラが混ざって返る。 */
    @GET("v2/illust/follow")
    suspend fun followIllusts(
        @Query("restrict") restrict: String = RESTRICT_ALL,
    ): IllustListResponse

    @GET("v1/novel/follow")
    suspend fun followNovels(
        @Query("restrict") restrict: String = RESTRICT_ALL,
    ): NovelListResponse

    // ---- 閲覧画面 ----

    @GET("v1/illust/detail")
    suspend fun illustDetail(@Query("illust_id") illustId: Long): IllustDetailResponse

    @GET("v2/illust/related")
    suspend fun relatedIllusts(
        @Query("illust_id") illustId: Long,
        @Query("filter") filter: String = FILTER_ANDROID,
    ): IllustListResponse

    /** そのユーザーの投稿作品。type は "illust" か "manga"。 */
    @GET("v1/user/illusts")
    suspend fun userIllusts(
        @Query("user_id") userId: Long,
        @Query("type") type: String = CONTENT_ILLUST,
        @Query("filter") filter: String = FILTER_ANDROID,
    ): IllustListResponse

    /** そのユーザーのブックマーク。非公開のユーザーでは4xxで失敗することがある。 */
    @GET("v1/user/bookmarks/illust")
    suspend fun userBookmarks(
        @Query("user_id") userId: Long,
        @Query("restrict") restrict: String = RESTRICT_PUBLIC,
    ): IllustListResponse

    /** 小説のブックマーク。restrict は public / private(非公開は自分のものだけ)。 */
    @GET("v1/user/bookmarks/novel")
    suspend fun userNovelBookmarks(
        @Query("user_id") userId: Long,
        @Query("restrict") restrict: String = RESTRICT_PUBLIC,
    ): NovelListResponse

    /** フォロー中のユーザー。restrict は public / private(非公開は自分のものだけ)。 */
    @GET("v1/user/following")
    suspend fun following(
        @Query("user_id") userId: Long,
        @Query("restrict") restrict: String = RESTRICT_PUBLIC,
    ): UserPreviewListResponse

    @GET("v1/user/follower")
    suspend fun followers(@Query("user_id") userId: Long): UserPreviewListResponse

    @GET
    suspend fun userPreviewsByUrl(@Url url: String): UserPreviewListResponse

    /**
     * 通知の一覧。※エンドポイントと返ってくる形は未検証(推測)。形が分からないので JsonElement で受け、
     * NotificationRepository が、あり得そうなキーを探して読み取る。
     */
    @GET("v1/notification/list")
    suspend fun notifications(): kotlinx.serialization.json.JsonElement

    @GET
    suspend fun notificationsByUrl(@Url url: String): kotlinx.serialization.json.JsonElement

    @FormUrlEncoded
    @POST("v1/user/follow/add")
    suspend fun addFollow(
        @Field("user_id") userId: Long,
        @Field("restrict") restrict: String = RESTRICT_PUBLIC,
    )

    @FormUrlEncoded
    @POST("v1/user/follow/delete")
    suspend fun deleteFollow(@Field("user_id") userId: Long)

    // ---- 検索 ----

    @GET("v2/search/autocomplete")
    suspend fun autocomplete(
        @Query("word") word: String,
        @Query("merge_plain_keyword_results") merge: Boolean = true,
    ): AutocompleteResponse

    @GET("v1/trending-tags/illust")
    suspend fun trendingTagsIllust(
        @Query("filter") filter: String = FILTER_ANDROID,
    ): TrendTagsResponse

    @GET("v1/trending-tags/novel")
    suspend fun trendingTagsNovel(): TrendTagsResponse

    /** 自分のブックマークの分類(タグ)。 */
    @GET("v1/user/bookmark-tags/illust")
    suspend fun bookmarkTags(
        @Query("user_id") userId: Long,
        @Query("restrict") restrict: String = RESTRICT_PUBLIC,
    ): BookmarkTagsResponse

    /** target: partial_match_for_tags / exact_match_for_tags / title_and_caption。sort: date_desc / date_asc / popular_desc。日付は yyyy-MM-dd。 */
    @GET("v1/search/illust")
    suspend fun searchIllust(
        @Query("word") word: String,
        @Query("search_target") target: String,
        @Query("sort") sort: String,
        @Query("start_date") startDate: String? = null,
        @Query("end_date") endDate: String? = null,
        @Query("filter") filter: String = FILTER_ANDROID,
        @Query("include_translated_tag_results") includeTranslated: Boolean = true,
    ): IllustListResponse

    @GET("v1/search/novel")
    suspend fun searchNovel(
        @Query("word") word: String,
        @Query("search_target") target: String,
        @Query("sort") sort: String,
        @Query("start_date") startDate: String? = null,
        @Query("end_date") endDate: String? = null,
        @Query("include_translated_tag_results") includeTranslated: Boolean = true,
    ): NovelListResponse

    // ---- 作品一覧(2ページ目以降)。レスポンスの next_url をそのまま渡す ----

    @GET
    suspend fun illustsByUrl(@Url url: String): IllustListResponse

    @GET
    suspend fun novelsByUrl(@Url url: String): NovelListResponse

    // ---- ブックマーク。レスポンスの中身は使わない(失敗時は HttpException になる) ----

    @FormUrlEncoded
    @POST("v2/illust/bookmark/add")
    suspend fun addIllustBookmark(
        @Field("illust_id") illustId: Long,
        @Field("restrict") restrict: String = RESTRICT_PUBLIC,
        /** ブックマークタグ。複数は半角スペースでつなぐ(未検証の送り方)。 */
        @Field("tags[]") tags: String? = null,
    )

    /** その作品の、自分のブックマークの状態(公開/非公開、タグの登録状況)。 */
    @GET("v2/illust/bookmark/detail")
    suspend fun illustBookmarkDetail(@Query("illust_id") illustId: Long): BookmarkDetailResponse

    @GET("v2/novel/bookmark/detail")
    suspend fun novelBookmarkDetail(@Query("novel_id") novelId: Long): BookmarkDetailResponse

    @FormUrlEncoded
    @POST("v1/illust/bookmark/delete")
    suspend fun deleteIllustBookmark(@Field("illust_id") illustId: Long)

    @FormUrlEncoded
    @POST("v2/novel/bookmark/add")
    suspend fun addNovelBookmark(
        @Field("novel_id") novelId: Long,
        @Field("restrict") restrict: String = RESTRICT_PUBLIC,
        @Field("tags[]") tags: String? = null,
    )

    @FormUrlEncoded
    @POST("v1/novel/bookmark/delete")
    suspend fun deleteNovelBookmark(@Field("novel_id") novelId: Long)

    /**
     * 動作確認用。任意のパスとクエリでGETし、生のレスポンスを返す。
     * 段階0で調べたAPI(ウォッチリスト、小説本文など)を実機で試すのに使う。
     * 製品版では削除する。
     */
    @GET
    suspend fun raw(
        @Url path: String,
        @QueryMap query: Map<String, String>,
    ): ResponseBody

    companion object {
        const val FILTER_ANDROID = "for_android"
        const val RESTRICT_ALL = "all"
        const val CONTENT_ILLUST = "illust"
        const val CONTENT_MANGA = "manga"
        const val RESTRICT_PUBLIC = "public"
        const val RESTRICT_PRIVATE = "private"
    }
}
