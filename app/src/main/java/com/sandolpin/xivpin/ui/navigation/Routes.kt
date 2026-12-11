package com.sandolpin.xivpin.ui.navigation

import kotlinx.serialization.Serializable

/**
 * 画面の行き先。Navigation の型安全ルート(クラスそのものが行き先になり、引数も型付きで渡せる)。
 */
sealed interface Route {
    @Serializable data object Home : Route

    @Serializable data object Search : Route

    @Serializable data object New : Route

    /** マイアカウント。 */
    @Serializable data object My : Route

    /** 全画面ビューア。startPage は最初に出すページ(0始まり)。画像の一覧は作品IDから取り直す(件数が多いと引数に入らないため)。 */
    @Serializable data class Viewer(val workId: Long, val startPage: Int = 0) : Route

    /** 自分のブックマーク。マイ画面から開く。 */
    @Serializable data object Bookmark : Route

    /** フォロー中 / フォロワーの一覧。isFollower=true がフォロワー。 */
    @Serializable data class FollowList(val userId: Long, val isFollower: Boolean) : Route

    /** 通知一覧。 */
    @Serializable data object Notifications : Route

    /** 閲覧履歴。マイ画面から開く。 */
    @Serializable data object History : Route

    /** シリーズ小説の一覧。 */
    @Serializable data class NovelSeries(val seriesId: Long, val title: String) : Route

    /** 読書リスト(あとで読む)。マイ画面から開く。 */
    @Serializable data object ReadingList : Route

    /** コメント。作品IDと、小説かどうか。 */
    @Serializable data class Comments(val workId: Long, val isNovel: Boolean = false) : Route

    /** 検索結果。word は検索語(タグ)。 */
    @Serializable data class SearchResult(val word: String) : Route

    /** 設定。 */
    @Serializable data object Settings : Route

    /** ダウンロード管理。設定の「ダウンロード設定」から開く。 */
    @Serializable data object Downloads : Route

    /** 設定の1カテゴリの画面。category は SettingsCategory の名前。 */
    @Serializable data class SettingsDetail(val category: String) : Route

    /** まだ作っていない画面の仮置き。title がそのまま見出しになる。 */
    @Serializable data class Soon(val title: String) : Route

    /**
     * ユーザー詳細。avatarUrl / name は、読み込み前から表示するための引数
     * (開くアニメーションで、アバターが一覧側と同じ見た目のまま動くようにする)。
     */
    @Serializable
    data class UserDetail(
        val userId: Long,
        val origin: String,
        val avatarUrl: String? = null,
        val name: String? = null,
    ) : Route

    /** ユーザー詳細の矢印から開く全件一覧。kind は [UserWorksKind]。 */
    @Serializable
    data class UserWorks(
        val userId: Long,
        val kind: String,
        val title: String,
    ) : Route

    /**
     * 作品の閲覧画面。
     * thumbnailUrl / aspectRatio は、段階2の仮画面で共有要素アニメーションを確かめるためだけの引数。
     * 段階4で、作品IDからAPIで詳細を取る本物の閲覧画面に置き換えるときに外す。
     */
    @Serializable
    data class Detail(
        val workId: Long,
        val isNovel: Boolean,
        val origin: String,
        val thumbnailUrl: String? = null,
        val aspectRatio: Float = 1f,
    ) : Route
}

object UserWorksKind {
    const val ILLUST = "illust"
    const val MANGA = "manga"
    const val BOOKMARK = "bookmark"
    const val NOVEL = "novel"
}

/** 共有要素アニメーションのキーに使う「開いた元の画面名」。 */
object Origin {
    const val HOME_ILLUST = "home_illust"
    const val HOME_MANGA = "home_manga"
    const val HOME_NOVEL = "home_novel"
    const val NEW_FOLLOW_ILLUST = "new_follow_illust"
    const val NEW_FOLLOW_MANGA = "new_follow_manga"
    const val NEW_FOLLOW_NOVEL = "new_follow_novel"
    const val NEW_ALL_ILLUST = "new_all_illust"
    const val NEW_ALL_MANGA = "new_all_manga"
    const val NEW_ALL_NOVEL = "new_all_novel"
    const val DETAIL_RELATED = "detail_related"
    const val DETAIL_USER = "detail_user"
    const val USER_ILLUST = "user_illust"
    const val USER_MANGA = "user_manga"
    const val USER_NOVEL = "user_novel"
    const val USER_NOVEL_LIST = "user_novel_list"
    const val USER_BOOKMARK = "user_bookmark"
    const val USER_WORKS_LIST = "user_works_list"

    /** ユーザーのアバター(共有要素)の開いた元 */
    const val SEARCH_ILLUST = "search_illust"
    const val SEARCH_NOVEL = "search_novel"

    /** 外部のリンクから開いた */
    const val DEEP_LINK = "deep_link"
    /** ブックマーク登録ダイアログの「関連作品」から開いた */
    const val BOOKMARK_DIALOG = "bookmark_dialog"
    const val NOTIFICATION = "notification"
    const val FOLLOW_LIST = "follow_list"
    const val BOOKMARK_ILLUST = "bookmark_illust"
    const val BOOKMARK_NOVEL = "bookmark_novel"
    const val HISTORY_ILLUST = "history_illust"
    const val HISTORY_NOVEL = "history_novel"
    const val NOVEL_SERIES = "novel_series"
    const val READING_MANGA = "reading_manga"
    const val READING_NOVEL = "reading_novel"

    const val AVATAR_DETAIL = "avatar_detail"
    const val AVATAR_MY = "avatar_my"
}
