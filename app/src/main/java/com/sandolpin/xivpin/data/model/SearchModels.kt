package com.sandolpin.xivpin.data.model

import androidx.compose.runtime.Immutable
import com.sandolpin.xivpin.core.datastore.AppSettings
import com.sandolpin.xivpin.core.datastore.HiddenWorkDisplay
import com.sandolpin.xivpin.core.datastore.SearchSort
import com.sandolpin.xivpin.core.datastore.SearchTarget
import com.sandolpin.xivpin.data.remote.dto.TrendTagDto
import java.time.LocalDate

/** フィルターの「作品の種類」。 */
enum class WorkKindFilter(val label: String) {
    ALL("すべて"),
    GIF_ONLY("GIFのみ"),
    COMIC_ONLY("コミックのみ"),
}

/**
 * 検索の絞り込み条件(フィルターのボトムシートの中身)。
 *
 * 対象・順・期間はPixivに送る(サーバー側で絞る)。
 * それ以外(AI・R-18・GIF・コミック)は、Pixivの検索に条件が無いので、届いた結果をアプリ側で絞る。
 */
@Immutable
data class SearchFilter(
    val target: SearchTarget,
    val sort: SearchSort,
    val kind: WorkKindFilter = WorkKindFilter.ALL,
    val showAi: Boolean,
    val showR18: Boolean,
    val r18Only: Boolean = false,
    val showR18G: Boolean = false,
    val hiddenDisplay: HiddenWorkDisplay = HiddenWorkDisplay.HIDE,
    val showGif: Boolean = true,
    val showComic: Boolean = true,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
) {
    /** アプリ側の絞り込み。小説には、種類(GIF・コミック)の条件は関係しない。 */
    fun accepts(item: WorkItem): Boolean {
        if (!showAi && item.isAi) return false
        val blocked = if (item.isR18G) !showR18G else if (item.isR18) !showR18 else false
        if (blocked && (item.isNovel || hiddenDisplay == HiddenWorkDisplay.HIDE)) return false
        if (r18Only && !item.isR18) return false
        if (item.isNovel) return true
        return when (kind) {
            WorkKindFilter.GIF_ONLY -> item.type == WorkType.UGOIRA
            WorkKindFilter.COMIC_ONLY -> item.type == WorkType.MANGA
            WorkKindFilter.ALL ->
                (showGif || item.type != WorkType.UGOIRA) && (showComic || item.type != WorkType.MANGA)
        }
    }

    /** 初期値(設定の検索設定)から変えられているか。フィルターのアイコンの色づけに使う。 */
    fun isCustomized(defaults: SearchFilter): Boolean = this != defaults.copy(startDate = startDate, endDate = endDate)

    companion object {
        /** 設定の「検索設定」から作る、検索を始めるときの条件。 */
        fun fromSettings(s: AppSettings) = SearchFilter(
            target = s.searchTarget,
            sort = s.searchSort,
            showAi = s.showAi,
            showR18 = s.searchShowR18,
            showR18G = s.showR18G,
            hiddenDisplay = s.hiddenWorkDisplay,
        )
    }
}

/** 人気タグ1件。サムネイルは代表の作品。 */
@Immutable
data class TrendTag(
    val tag: String,
    val translatedName: String?,
    val thumbnailUrl: String?,
)

fun TrendTagDto.toTrendTag() = TrendTag(
    tag = tag,
    translatedName = translatedName,
    thumbnailUrl = illust?.imageUrls?.squareMedium ?: illust?.imageUrls?.medium
        ?: novel?.imageUrls?.medium ?: novel?.imageUrls?.squareMedium,
)

/** 自分のブックマークの分類1件。 */
@Immutable
data class BookmarkTag(val name: String, val count: Int)
