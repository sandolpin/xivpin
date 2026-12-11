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

/** 動的アニメーション背景の見た目。 */
enum class DynamicPattern(val label: String) {
    /** 色の玉がゆっくり漂う */
    PATTERN1("パターン1"),

    /** 1色だけ取り出した、丸い光が画面のまわりを周回する */
    PATTERN2("パターン2"),
}

/** 隠す設定の作品(R-18など)を、一覧でどう見せるか。 */
enum class HiddenWorkDisplay(val label: String) {
    HIDE("表示しない"),
    FILL("塗りつぶす"),
    BLUR("ぼかし"),
}

/** 一覧のスタッガーアニメーションの動き方。 */
enum class StaggerType(val label: String) {
    /** なめらかに滑り込む(行き過ぎない) */
    SLIDE("スライド"),

    /** 終わり際に、控えめに行き過ぎて戻る */
    OVERSHOOT("オーバーシュート"),
}

/** スタッガーアニメーションで、項目が動き出す位置。 */
enum class StaggerFrom(val label: String) {
    BOTTOM("下から"),
    TOP("上から"),
}

/** 作品を閉じて一覧へ戻ったときの、カードの動き。 */
enum class CloseAnimation(val label: String) {
    NORMAL("通常"),

    /** カードが斜めに少し動いて、行き過ぎてから元の位置に戻る */
    BOUNCE("跳ねる"),
}

/** 複数枚の作品の、作品画面のつくり。 */
enum class MultiPageLayout(val label: String) {
    /** 画像を画面いっぱいに並べ、題名以降を下から引き出すボトムシートに入れる */
    SHEET("ボトムシート"),

    /** 画像も題名以降も、ひとつの縦スクロールに並べる */
    NORMAL("通常"),
}

/** 作品画面のタイトルの文字の大きさ。 */
enum class TitleSize(val label: String) {
    SMALL("小"),
    NORMAL("標準"),
}

/** 下部のナビゲーションバーに並べられる画面(ホーム・検索は常に先頭に並ぶ)。 */
enum class NavTab(val label: String) {
    BOOKMARK("ブックマーク"),
    NEW("新着"),
    MY("自分"),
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

/**
 * 作品一覧の並べ方。Int で保存する: 2・3 = その列数で、画像の縦横比のまま(オート)、
 * 12・13 = その列数で、正方形に切り抜く。
 */
object GridColumnOptions {
    const val SQUARE_OFFSET = 10
    val all = listOf(2, 3, 2 + SQUARE_OFFSET, 3 + SQUARE_OFFSET)

    fun columns(value: Int): Int = if (value % SQUARE_OFFSET == 3) 3 else 2
    fun isSquare(value: Int): Boolean = value >= SQUARE_OFFSET

    /** 以前の設定値(0=オート、4列など)を、いまの4種類のどれかに直す */
    fun normalize(value: Int): Int = if (value in all) value else 2

    fun label(value: Int): String = "${columns(value)}列" + if (isSquare(value)) "正方形" else "オート"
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
    /** バーのガラスに重ねる背景色の濃さ(0〜60%) */
    val glassOpacity: Int = 10,

    // 閲覧
    val gridColumns: Int = 2,
    val searchGridColumns: Int = 2,
    val previewQuality: PreviewQuality = PreviewQuality.HIGH,
    /** 全画面表示で複数枚を並べる方向 */
    val viewerMode: ViewerMode = ViewerMode.VERTICAL,
    val dynamicBackground: Boolean = false,
    /** 5〜100(%) */
    val dynamicStrength: Int = 60,
    /** 動く速さ(%)。100 が標準 */
    val dynamicSpeed: Int = 100,
    val dynamicPattern: DynamicPattern = DynamicPattern.PATTERN1,
    val staggerEnabled: Boolean = true,
    val staggerType: StaggerType = StaggerType.OVERSHOOT,
    val staggerFrom: StaggerFrom = StaggerFrom.BOTTOM,
    val closeAnimation: CloseAnimation = CloseAnimation.NORMAL,
    val multiPageLayout: MultiPageLayout = MultiPageLayout.SHEET,
    val titleSize: TitleSize = TitleSize.NORMAL,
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
    val showR18G: Boolean = false,
    val hiddenWorkDisplay: HiddenWorkDisplay = HiddenWorkDisplay.BLUR,
    val privateBookmark: Boolean = false,

    // ナビゲーションバー。表示する画面を、左から並べる順に持つ(ここに無い画面は非表示)
    val navTabs: List<NavTab> = listOf(NavTab.NEW),

    // ダウンロード。選ばれた要素を、この順に「_」でつなぐ
    val downloadName: List<DownloadNamePart> = listOf(DownloadNamePart.ILLUST_ID, DownloadNamePart.TITLE),
)
