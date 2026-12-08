package com.sandolpin.xivpin.data.repository

import androidx.paging.PagingData
import com.sandolpin.xivpin.core.network.PixivApiService
import com.sandolpin.xivpin.data.model.IllustDetail
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.data.model.WorkType
import com.sandolpin.xivpin.data.model.toDetail
import com.sandolpin.xivpin.data.model.toPage
import com.sandolpin.xivpin.data.model.toWorkItem
import com.sandolpin.xivpin.data.remote.dto.IllustListResponse
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** イラスト・マンガの一覧。段階3以降で、新着・検索・ブックマークなどの一覧をここに足していく。 */
@Singleton
class IllustRepository @Inject constructor(
    private val api: PixivApiService,
    private val pagers: WorkPagerFactory,
) {
    fun recommendedIllusts(): Flow<PagingData<WorkItem>> =
        illustPager { api.recommendedIllusts() }

    fun recommendedManga(): Flow<PagingData<WorkItem>> =
        illustPager { api.recommendedManga() }

    fun newIllusts(): Flow<PagingData<WorkItem>> =
        illustPager { api.newIllusts(PixivApiService.CONTENT_ILLUST) }

    fun newManga(): Flow<PagingData<WorkItem>> =
        illustPager { api.newIllusts(PixivApiService.CONTENT_MANGA) }

    /**
     * フォロー新着。APIはイラストとマンガを分けてくれないので、種類で絞り込む。
     * (マンガの割合が低いと、条件に合う作品を探して何ページか先まで読むことがある)
     */
    fun followIllusts(): Flow<PagingData<WorkItem>> =
        illustPager(extraFilter = { it.type != WorkType.MANGA }) { api.followIllusts() }

    fun followManga(): Flow<PagingData<WorkItem>> =
        illustPager(extraFilter = { it.type == WorkType.MANGA }) { api.followIllusts() }

    // ---- 閲覧画面 ----

    /** 直近に開いた作品の詳細。全画面ビューアが、同じ作品を取り直さずに済むようにする(古いものから捨てる)。 */
    private val detailCache = object : LinkedHashMap<Long, IllustDetail>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, IllustDetail>): Boolean = size > DETAIL_CACHE_SIZE
    }

    suspend fun detail(illustId: Long): IllustDetail =
        api.illustDetail(illustId).illust.toDetail().also { synchronized(detailCache) { detailCache[illustId] = it } }

    fun cachedDetail(illustId: Long): IllustDetail? = synchronized(detailCache) { detailCache[illustId] }

    fun related(illustId: Long): Flow<PagingData<WorkItem>> =
        illustPager { api.relatedIllusts(illustId) }

    /** 関連作品を数件(ブックマークしたときの「関連作品はいかがですか?」用)。 */
    suspend fun relatedPreview(illustId: Long, limit: Int): List<WorkItem> =
        previewOf(limit) { api.relatedIllusts(illustId) }

    /** そのユーザーの最近の作品を数件。R-18・AIの設定は一覧と同じように守る。 */
    suspend fun userWorks(userId: Long, limit: Int): List<WorkItem> =
        previewOf(limit) { api.userIllusts(userId) }

    // ---- ユーザー詳細 ----

    /** ユーザーの投稿作品(全件一覧)。type は PixivApiService.CONTENT_ILLUST か CONTENT_MANGA。 */
    fun userWorksPaged(userId: Long, type: String): Flow<PagingData<WorkItem>> =
        illustPager { api.userIllusts(userId, type) }

    /** ユーザーのブックマーク(全件一覧)。 */
    fun userBookmarksPaged(
        userId: Long,
        restrict: String = PixivApiService.RESTRICT_PUBLIC,
    ): Flow<PagingData<WorkItem>> =
        illustPager { api.userBookmarks(userId, restrict) }

    /** ユーザー詳細の見本表示用に、先頭の数件だけ取る。R-18・AIの設定は一覧と同じように守る。 */
    suspend fun userWorksPreview(userId: Long, type: String, limit: Int): List<WorkItem> =
        previewOf(limit) { api.userIllusts(userId, type) }

    suspend fun userBookmarksPreview(userId: Long, limit: Int): List<WorkItem> =
        previewOf(limit) { api.userBookmarks(userId) }

    private suspend fun previewOf(limit: Int, request: suspend () -> IllustListResponse): List<WorkItem> {
        val filter = pagers.currentFilter()
        return request().illusts.map { it.toWorkItem() }.filter(filter::accepts).take(limit)
    }

    private fun illustPager(
        extraFilter: (WorkItem) -> Boolean = { true },
        first: suspend () -> IllustListResponse,
    ): Flow<PagingData<WorkItem>> =
        pagers.create(
            first = { first().toPage() },
            next = { url -> api.illustsByUrl(url).toPage() },
            extraFilter = extraFilter,
        )

    private companion object {
        const val DETAIL_CACHE_SIZE = 8
    }
}
