package com.sandolpin.xivpin.data.repository

import androidx.paging.PagingData
import com.sandolpin.xivpin.core.datastore.SearchSort
import com.sandolpin.xivpin.core.datastore.SearchTarget
import com.sandolpin.xivpin.core.network.PixivApiService
import com.sandolpin.xivpin.data.model.BookmarkTag
import com.sandolpin.xivpin.data.model.SearchFilter
import com.sandolpin.xivpin.data.model.TrendTag
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.data.model.toPage
import com.sandolpin.xivpin.data.model.toTrendTag
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** 検索(候補、人気タグ、結果)と、検索トップに出す自分のブックマークの分類。 */
@Singleton
class SearchRepository @Inject constructor(
    private val api: PixivApiService,
    private val pagers: WorkPagerFactory,
) {
    suspend fun autocomplete(word: String): List<String> =
        api.autocomplete(word).tags.map { it.name }

    suspend fun trendingTags(novel: Boolean): List<TrendTag> {
        val response = if (novel) api.trendingTagsNovel() else api.trendingTagsIllust()
        return response.trendTags.map { it.toTrendTag() }
    }

    suspend fun bookmarkTags(userId: Long): List<BookmarkTag> =
        api.bookmarkTags(userId).bookmarkTags
            .filter { it.name.isNotBlank() }
            .map { BookmarkTag(it.name, it.count) }

    /** イラスト・マンガ・うごイラの検索結果。条件が変わったら、別の一覧として最初から読み直す。 */
    fun searchIllusts(word: String, filter: SearchFilter): Flow<PagingData<WorkItem>> =
        pagers.createFiltered(
            first = {
                api.searchIllust(
                    word = word,
                    target = filter.target.apiValue(),
                    sort = filter.sort.apiValue(),
                    startDate = filter.startDate?.toString(),
                    endDate = filter.endDate?.toString(),
                ).toPage()
            },
            next = { url -> api.illustsByUrl(url).toPage() },
            accept = filter::accepts,
        )

    fun searchNovels(word: String, filter: SearchFilter): Flow<PagingData<WorkItem>> =
        pagers.createFiltered(
            first = {
                api.searchNovel(
                    word = word,
                    target = filter.target.apiValue(),
                    sort = filter.sort.apiValue(),
                    startDate = filter.startDate?.toString(),
                    endDate = filter.endDate?.toString(),
                ).toPage()
            },
            next = { url -> api.novelsByUrl(url).toPage() },
            accept = filter::accepts,
        )

    private fun SearchTarget.apiValue() = when (this) {
        SearchTarget.TAG_PARTIAL -> "partial_match_for_tags"
        SearchTarget.TAG_EXACT -> "exact_match_for_tags"
        SearchTarget.TITLE_CAPTION -> "title_and_caption"
    }

    private fun SearchSort.apiValue() = when (this) {
        SearchSort.DATE_DESC -> "date_desc"
        SearchSort.DATE_ASC -> "date_asc"
        SearchSort.POPULAR_DESC -> "popular_desc"
    }
}
