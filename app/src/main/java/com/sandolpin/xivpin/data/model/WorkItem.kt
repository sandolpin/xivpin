package com.sandolpin.xivpin.data.model

import androidx.compose.runtime.Immutable

enum class WorkType { ILLUST, MANGA, UGOIRA, NOVEL }

/**
 * 一覧に出す作品1件の共通表現。イラスト・マンガ・うごイラ・小説をこの型にそろえ、
 * カードやグリッドは API の違いを知らずに済むようにする。
 * 詳細画面用の情報(本文、全ページの画像など)は含めない。
 */
@Immutable
data class WorkItem(
    val id: Long,
    val type: WorkType,
    val title: String,
    val thumbnailUrl: String?,
    /** 幅÷高さ。カードの高さを先に決めるために使う。小説は表紙の比率が分からないので固定値。 */
    val aspectRatio: Float,
    val pageCount: Int,
    val isBookmarked: Boolean,
    val isR18: Boolean,
    /** R-18G(グロテスク)。isR18 も true になる */
    val isR18G: Boolean = false,
    val isAi: Boolean,
    val authorId: Long,
    val authorName: String,
    val authorAvatarUrl: String?,
    val tags: List<String> = emptyList(),
    val totalBookmarks: Int = 0,
    /** 小説のみ。文字数。 */
    val textLength: Int = 0,
    /** 小説のみ。シリーズ名(シリーズ作品でなければ null) */
    val seriesTitle: String? = null,
    /** 小説のみ。投稿日(一覧の表示用。例: 2026-12-5) */
    val postedDate: String = "",
) {
    val isNovel: Boolean get() = type == WorkType.NOVEL

    /**
     * 作品を一意に表す文字列。イラストと小説はIDの番号体系が別なので、種別を前に付ける。
     * LazyGridのkeyと、ブックマーク状態の対応づけに使う(keyはBundleに入る型である必要があるのでString)。
     */
    val stableKey: String get() = (if (isNovel) "n" else "i") + id
}
