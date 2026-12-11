package com.sandolpin.xivpin.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.sandolpin.xivpin.core.datastore.AppSettings
import com.sandolpin.xivpin.core.datastore.HiddenWorkDisplay
import com.sandolpin.xivpin.core.datastore.SettingsDataStore
import com.sandolpin.xivpin.data.model.WorkItem
import com.sandolpin.xivpin.data.paging.NextUrlPage
import com.sandolpin.xivpin.data.paging.NextUrlPagingSource
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * 設定(R-18・R-18G・AI生成の表示)に応じた絞り込み条件。
 * R-18などを「表示しない」以外(塗りつぶす・ぼかし)にしているときは、ここでは除かず、カード側で隠して見せる。
 */
data class WorkFilter(
    val showR18: Boolean,
    val showAi: Boolean,
    val showR18G: Boolean = false,
    val hiddenDisplay: HiddenWorkDisplay = HiddenWorkDisplay.HIDE,
) {
    fun accepts(item: WorkItem): Boolean {
        val blocked = if (item.isR18G) !showR18G else if (item.isR18) !showR18 else false
        if (blocked && (item.isNovel || hiddenDisplay == HiddenWorkDisplay.HIDE)) return false
        return showAi || !item.isAi
    }
}

private fun AppSettings.toWorkFilter() = WorkFilter(showR18, showAi, showR18G, hiddenWorkDisplay)

/**
 * 「作品一覧のFlow<PagingData>」を作る共通の仕組み。
 * ホーム・新着・ブックマークなど、next_url方式の一覧はすべてこれで作る。
 *
 * 設定(R-18・AI)が変わると、自動で最初から読み直した新しい一覧に切り替わる。
 * extraFilter は、その一覧だけの絞り込み(例: フォロー新着からマンガだけを残す)。
 */
@Singleton
class WorkPagerFactory @Inject constructor(
    private val settings: SettingsDataStore,
) {
    /** いまの設定での絞り込み条件。一覧(Pager)を通さず取得した作品に同じ絞り込みをかけるときに使う。 */
    suspend fun currentFilter(): WorkFilter =
        settings.settings.map { it.toWorkFilter() }.first()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun create(
        first: suspend () -> NextUrlPage<WorkItem>,
        next: suspend (String) -> NextUrlPage<WorkItem>,
        extraFilter: (WorkItem) -> Boolean = { true },
    ): Flow<PagingData<WorkItem>> =
        settings.settings.map { it.toWorkFilter() }
            .distinctUntilChanged()
            .flatMapLatest { filter ->
                Pager(PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false)) {
                    NextUrlPagingSource(
                        first = first,
                        next = next,
                        accept = { filter.accepts(it) && extraFilter(it) },
                        keySelector = { it.stableKey },
                    )
                }.flow
            }

    /**
     * 設定のR-18・AIの絞り込みを使わず、渡された条件だけで絞る一覧。
     * 検索結果用(検索には、検索専用のR-18設定とフィルターがあるため)。
     */
    fun createFiltered(
        first: suspend () -> NextUrlPage<WorkItem>,
        next: suspend (String) -> NextUrlPage<WorkItem>,
        accept: (WorkItem) -> Boolean,
    ): Flow<PagingData<WorkItem>> =
        Pager(PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false)) {
            NextUrlPagingSource(
                first = first,
                next = next,
                accept = accept,
                keySelector = { it.stableKey },
            )
        }.flow

    private companion object {
        /** Pixivは1ページ30件前後で返す。 */
        const val PAGE_SIZE = 30
    }
}
