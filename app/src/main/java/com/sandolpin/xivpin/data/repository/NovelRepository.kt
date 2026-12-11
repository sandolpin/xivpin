package com.sandolpin.xivpin.data.repository

import androidx.paging.PagingData
import com.sandolpin.xivpin.core.network.PixivApiService
import com.sandolpin.xivpin.data.model.NovelBlock
import com.sandolpin.xivpin.data.model.NovelDetail
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.data.model.toDetail
import com.sandolpin.xivpin.data.model.toWorkItem
import com.sandolpin.xivpin.data.model.toPage
import com.sandolpin.xivpin.data.novel.NovelTextParser
import com.sandolpin.xivpin.data.remote.dto.NovelListResponse
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** 小説の一覧、詳細、本文。 */
@Singleton
class NovelRepository @Inject constructor(
    private val api: PixivApiService,
    private val pagers: WorkPagerFactory,
    private val json: Json,
) {
    fun recommendedNovels(): Flow<PagingData<WorkItem>> =
        novelPager { api.recommendedNovels() }

    fun newNovels(): Flow<PagingData<WorkItem>> =
        novelPager { api.newNovels() }

    fun followNovels(): Flow<PagingData<WorkItem>> =
        novelPager { api.followNovels() }

    /** 小説のブックマーク一覧。restrict は PixivApiService.RESTRICT_PUBLIC / RESTRICT_PRIVATE。 */
    fun userBookmarksPaged(userId: Long, restrict: String): Flow<PagingData<WorkItem>> =
        novelPager { api.userNovelBookmarks(userId, restrict) }

    private fun novelPager(first: suspend () -> NovelListResponse): Flow<PagingData<WorkItem>> =
        pagers.create(
            first = { first().toPage() },
            next = { url -> api.novelsByUrl(url).toPage() },
        )

    suspend fun detail(novelId: Long): NovelDetail {
        val response = api.novelDetail(novelId)
        return response.novel.toDetail().copy(
            seriesPrev = response.seriesPrev?.takeIf { it.id > 0 }?.toWorkItem(),
            seriesNext = response.seriesNext?.takeIf { it.id > 0 }?.toWorkItem(),
        )
    }

    fun related(novelId: Long): Flow<PagingData<WorkItem>> = novelPager { api.relatedNovels(novelId) }

    /** シリーズの話の一覧(全件)。 */
    fun seriesPaged(seriesId: Long): Flow<PagingData<WorkItem>> = novelPager { api.novelSeries(seriesId) }

    /** そのユーザーの小説(全件一覧)。 */
    fun userNovelsPaged(userId: Long): Flow<PagingData<WorkItem>> = novelPager { api.userNovels(userId) }

    /** そのユーザーの最近の小説を数件(R-18・AIの設定は一覧と同じに守る)。 */
    suspend fun userNovelsPreview(userId: Long, limit: Int): List<WorkItem> {
        val filter = pagers.currentFilter()
        return api.userNovels(userId).novels.map { it.toWorkItem() }.filter(filter::accepts).take(limit)
    }

    /** 本文。大きなHTMLを読むので、解析は別のスレッドで行う。 */
    suspend fun body(novelId: Long): List<NovelBlock> {
        val html = withContext(Dispatchers.IO) { api.novelWebview(novelId).string() }
        return withContext(Dispatchers.Default) { NovelTextParser.parse(html, json) }
    }
}
