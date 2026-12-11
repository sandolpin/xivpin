package com.sandolpin.xivpin.data.repository

import com.sandolpin.xivpin.core.datastore.SettingsDataStore
import com.sandolpin.xivpin.core.network.PixivApiService
import com.sandolpin.xivpin.data.model.WorkItem
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

sealed interface BookmarkResult {
    data class Changed(val bookmarked: Boolean, val restrict: String? = null) : BookmarkResult

    /** 同じ作品の処理がまだ終わっていないため、今回の操作は無視した。 */
    data object Ignored : BookmarkResult

    data class Failed(val error: Throwable) : BookmarkResult
}

/** 作品のブックマークの詳細。タグは、作品のタグと自分が作ったタグを合わせたもの。 */
data class BookmarkDetail(
    val isBookmarked: Boolean,
    val isPrivate: Boolean,
    val tags: List<BookmarkDetailTag>,
)

data class BookmarkDetailTag(val name: String, val registered: Boolean)

/**
 * ブックマークの「いまの状態」を一元管理する(作品の状態ストア)。
 *
 * 一覧から取った作品の isBookmarked は、取得した時点の値で古くなる。
 * ハートを押した結果は [overrides] に持ち、全画面のカードがそれを優先して表示する。
 * そのため、ホームで押したハートが、同じ作品を出している別の画面にも即座に反映される。
 *
 * 楽観的更新: 通信の完了を待たずに表示を先に切り替え、失敗したら元に戻す。
 */
@Singleton
class BookmarkRepository @Inject constructor(
    private val api: PixivApiService,
    private val settings: SettingsDataStore,
) {
    private val _overrides = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    /** 作品のstableKey → 最新のブックマーク状態。載っていない作品は、一覧が持つ値のまま。 */
    val overrides: StateFlow<Map<String, Boolean>> = _overrides.asStateFlow()

    private val _privateKeys = MutableStateFlow<Set<String>>(emptySet())

    /**
     * 非公開でブックマークしている作品のstableKey。APIの作品情報には「非公開か」が入っていないので、
     * このアプリで登録したとき・非公開の一覧で見たとき・長押しで詳細を取ったときに分かったものだけを覚えている。
     */
    val privateKeys: StateFlow<Set<String>> = _privateKeys.asStateFlow()

    /** 一覧や詳細で、公開/非公開が分かったときに記録する。 */
    fun recordRestrict(item: WorkItem, isPrivate: Boolean) {
        val key = item.stableKey
        if (isPrivate == (key in _privateKeys.value)) return
        _privateKeys.update { if (isPrivate) it + key else it - key }
    }

    private val inFlight = ConcurrentHashMap.newKeySet<String>()

    fun isBookmarked(item: WorkItem): Boolean = _overrides.value[item.stableKey] ?: item.isBookmarked

    /**
     * ブックマークの状態を target にする(追加・更新・削除)。
     * @param restrict 追加・更新のときの公開範囲。null なら設定の「非公開ブックマーク」に従う
     * @param tags 追加・更新のときのブックマークタグ
     */
    suspend fun set(
        item: WorkItem,
        bookmark: Boolean,
        restrict: String? = null,
        tags: List<String>? = null,
    ): BookmarkResult {
        val key = item.stableKey
        if (!inFlight.add(key)) return BookmarkResult.Ignored

        val previous = _overrides.value[key]
        _overrides.update { it + (key to bookmark) }
        return try {
            val resolved = if (bookmark) restrict ?: defaultRestrict() else null
            send(item, bookmark, resolved, tags)
            recordRestrict(item, bookmark && resolved == PixivApiService.RESTRICT_PRIVATE)
            BookmarkResult.Changed(bookmark, resolved)
        } catch (e: CancellationException) {
            rollback(key, previous)
            throw e
        } catch (e: Exception) {
            rollback(key, previous)
            BookmarkResult.Failed(e)
        } finally {
            inFlight.remove(key)
        }
    }

    /** 公開/非公開と、タグの登録状況を取る。失敗したら例外。 */
    suspend fun detail(item: WorkItem): BookmarkDetail {
        val dto = if (item.isNovel) api.novelBookmarkDetail(item.id) else api.illustBookmarkDetail(item.id)
        val d = dto.bookmarkDetail
        if (d.isBookmarked) recordRestrict(item, d.restrict == PixivApiService.RESTRICT_PRIVATE)
        return BookmarkDetail(
            isBookmarked = d.isBookmarked,
            isPrivate = d.restrict == PixivApiService.RESTRICT_PRIVATE,
            tags = d.tags.map { BookmarkDetailTag(it.name, it.isRegistered) },
        )
    }

    /** ログアウト時などに、持っている状態を捨てる。 */
    fun reset() {
        _overrides.value = emptyMap()
        _privateKeys.value = emptySet()
    }

    private suspend fun defaultRestrict(): String =
        if (settings.settings.first().privateBookmark) PixivApiService.RESTRICT_PRIVATE else PixivApiService.RESTRICT_PUBLIC

    private suspend fun send(item: WorkItem, bookmark: Boolean, restrict: String?, tags: List<String>?) {
        val tagText = tags?.takeIf { it.isNotEmpty() }?.joinToString(" ")
        when {
            item.isNovel && bookmark -> api.addNovelBookmark(item.id, restrict ?: PixivApiService.RESTRICT_PUBLIC, tagText)
            item.isNovel -> api.deleteNovelBookmark(item.id)
            bookmark -> api.addIllustBookmark(item.id, restrict ?: PixivApiService.RESTRICT_PUBLIC, tagText)
            else -> api.deleteIllustBookmark(item.id)
        }
    }

    private fun rollback(key: String, previous: Boolean?) {
        _overrides.update { if (previous == null) it - key else it + (key to previous) }
    }
}
