package com.sandolpin.xivpin.core.datastore

/** ダークモード。 */
enum class DarkMode(val label: String) {
    SYSTEM("システムに合わせる"),
    LIGHT("オフ"),
    DARK("オン"),
}

/** 閲覧画面の画像の品質。 */
enum class PreviewQuality(val label: String) {
    MEDIUM("中"),
    HIGH("高"),
    ORIGINAL("オリジナル"),
}

/** 全画面表示で、複数枚の作品を並べる方向。 */
enum class ViewerMode(val label: String) {
    VERTICAL("縦スクロール"),
    HORIZONTAL("横スクロール"),
}

enum class SearchTarget(val label: String) {
    TAG_PARTIAL("タグ(部分一致)"),
    TAG_EXACT("タグ(完全一致)"),
    TITLE_CAPTION("タイトルと説明"),
}

enum class SearchSort(val label: String) {
    DATE_DESC("新しい順"),
    DATE_ASC("古い順"),
    POPULAR_DESC("人気順"),
}

enum class SearchPaging(val label: String) {
    INFINITE("無限スクロール"),
    MANUAL("手動ページ送り"),
}

/** ダウンロードするファイル名に入れる要素。 */
enum class DownloadNamePart(val label: String, val example: String) {
    ILLUST_ID("作品ID", "12345678"),
    TITLE("タイトル", "作品名"),
    USER_ID("ユーザーID", "9876"),
    USER_NAME("ユーザー名", "ユーザー名"),
}

/** 列数。0 は「オート」(画面の幅から決める)。 */
object GridColumnOptions {
    const val AUTO = 0
    val work = listOf(AUTO, 2, 3, 4)
    val search = listOf(AUTO, 2, 3)

    fun label(value: Int): String = if (value == AUTO) "オート" else "${value}列"
}

/**
 * アプリの設定すべて。画面は [LocalAppSettings] から読む。
 * 初期値は、設計メモの方針(R-18は出さない、AIは出す、など)に合わせている。
 */
data class AppSettings(
    // 外観
    val darkMode: DarkMode = DarkMode.SYSTEM,
    /** ボタンや選択中の青を、端末の壁紙の色にする(Android 12以降) */
    val useWallpaperColor: Boolean = false,
    /** 下部のナビゲーションバーを、背景を透かして屈折させるガラス風にする */
    val liquidGlassNav: Boolean = true,
    /** バーのガラスに重ねる背景色の濃さ(0〜60%)。0 でほぼ完全な透明 */
    val glassOpacity: Int = 10,

    // 閲覧
    val gridColumns: Int = GridColumnOptions.AUTO,
    val searchGridColumns: Int = GridColumnOptions.AUTO,
    val previewQuality: PreviewQuality = PreviewQuality.HIGH,
    /** 全画面表示で複数枚を並べる方向 */
    val viewerMode: ViewerMode = ViewerMode.VERTICAL,
    val dynamicBackground: Boolean = false,
    /** 5〜100(%) */
    val dynamicStrength: Int = 60,
    val dynamicTextShadow: Boolean = true,
    val dynamicAutoTextColor: Boolean = true,

    // 検索
    val searchTarget: SearchTarget = SearchTarget.TAG_PARTIAL,
    val searchSort: SearchSort = SearchSort.DATE_DESC,
    val searchPaging: SearchPaging = SearchPaging.INFINITE,
    val searchShowR18: Boolean = false,
    val showAi: Boolean = true,

    // プライバシー
    val showR18: Boolean = false,
    val privateBookmark: Boolean = false,

    // ダウンロード。選ばれた要素を、この順に「_」でつなぐ
    val downloadName: List<DownloadNamePart> = listOf(DownloadNamePart.ILLUST_ID, DownloadNamePart.TITLE),
)
