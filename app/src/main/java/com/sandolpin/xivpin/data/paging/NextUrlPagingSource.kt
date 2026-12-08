package com.sandolpin.xivpin.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.CancellationException

/** 1ページ分の結果。Pixivの一覧APIは、次のページのURL(next_url)をレスポンスに入れて返す。 */
class NextUrlPage<T>(
    val items: List<T>,
    val nextUrl: String?,
)

/**
 * next_url をたどるPagingSource。ページ番号ではなくURLそのものを「次のキー」にする。
 *
 * - 最初のページは [first]、2ページ目以降は [next](前のページが返した next_url を渡す)で取る
 * - [accept] で除外した結果、ページが空になった場合は、続きを最大 [MAX_SKIPPED_PAGES] ページ読み進める。
 *   (R-18やAIを隠す設定で1ページ丸ごと消えると、表示される項目がなくなり、
 *   スクロールによる追加読み込みが発動しなくなるため)
 * - [keySelector] を渡すと、すでに出した項目と重複するものを捨てる。
 *   おすすめ一覧は別のページに同じ作品が混ざることがあり、LazyGridのkeyや共有要素のキーが衝突するのを防ぐ。
 */
class NextUrlPagingSource<T : Any>(
    private val first: suspend () -> NextUrlPage<T>,
    private val next: suspend (String) -> NextUrlPage<T>,
    private val accept: (T) -> Boolean = { true },
    private val keySelector: ((T) -> Any)? = null,
) : PagingSource<String, T>() {

    private val seen = HashSet<Any>()

    // 更新時は必ず最初のページから読み直す
    override fun getRefreshKey(state: PagingState<String, T>): String? = null

    override suspend fun load(params: LoadParams<String>): LoadResult<String, T> {
        return try {
            var page = params.key?.let { next(it) } ?: first()
            var items = filter(page.items)
            var skipped = 0
            while (items.isEmpty() && skipped < MAX_SKIPPED_PAGES) {
                val url = page.nextUrl ?: break
                page = next(url)
                items = filter(page.items)
                skipped++
            }
            LoadResult.Page(data = items, prevKey = null, nextKey = page.nextUrl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    private fun filter(list: List<T>): List<T> {
        val accepted = list.filter(accept)
        val selector = keySelector ?: return accepted
        return synchronized(seen) { accepted.filter { seen.add(selector(it)) } }
    }

    private companion object {
        const val MAX_SKIPPED_PAGES = 8
    }
}
