package com.sandolpin.xivpin.ui.feature.settings

import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Sell
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sandolpin.xivpin.core.datastore.AppSettings
import com.sandolpin.xivpin.core.datastore.CloseAnimation
import com.sandolpin.xivpin.core.datastore.MultiPageLayout
import com.sandolpin.xivpin.core.datastore.NavTab
import com.sandolpin.xivpin.core.datastore.TitleSize
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.DarkMode as DarkModeIcon
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.sandolpin.xivpin.core.datastore.DarkBackground
import com.sandolpin.xivpin.core.datastore.DarkMode
import com.sandolpin.xivpin.core.datastore.DynamicPattern
import com.sandolpin.xivpin.core.datastore.HiddenWorkDisplay
import com.sandolpin.xivpin.core.datastore.StaggerFrom
import com.sandolpin.xivpin.core.datastore.StaggerType
import com.sandolpin.xivpin.core.datastore.DownloadNamePart
import com.sandolpin.xivpin.core.datastore.GridColumnOptions
import com.sandolpin.xivpin.core.datastore.PreviewQuality
import com.sandolpin.xivpin.core.datastore.ViewerMode
import com.sandolpin.xivpin.core.datastore.SearchPaging
import com.sandolpin.xivpin.core.datastore.SearchSort
import com.sandolpin.xivpin.core.datastore.SearchTarget
import com.sandolpin.xivpin.ui.components.floatingBarContentPadding
import com.sandolpin.xivpin.ui.theme.Xivpin

private const val DYNAMIC_NOTE = "作品の画像の色で、閲覧画面の背景をゆっくり動かします"

/** 設定のカテゴリ。設定のトップに並び、押すとそのカテゴリだけの画面が開く。 */
enum class SettingsCategory(val title: String, val summary: String) {
    APPEARANCE("外観", "ダークモード・壁紙の色・文字の大きさ"),
    NAVIGATION("ナビゲーションバー", "表示する項目と並び順・ガラス風の見た目"),
    BROWSE("閲覧設定", "列数・画質・アニメーション・背景"),
    SEARCH("検索設定", "検索対象・並び順・AI生成の表示"),
    PRIVACY("プライバシー設定", "R-18の表示・非表示作品の見せ方"),
    DOWNLOAD("ダウンロード設定", "ファイル名・ダウンロード管理"),
    LINK("リンク", "pixiv.net のリンクをこのアプリで開く"),
    ACCOUNT("アカウント", "アカウントの切り替え・ログアウト"),
    ;

    companion object {
        fun fromKey(key: String): SettingsCategory = entries.firstOrNull { it.name == key } ?: APPEARANCE
    }
}

/** 設定の1ページ分の枠(戻る矢印つきの見出しと、スクロールする本体)。 */
@Composable
private fun SettingsPage(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = floatingBarContentPadding().calculateBottomPadding()),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
            }
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        content()
    }
}

/** 設定のトップ。カテゴリの一覧だけを出す。 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenCategory: (SettingsCategory) -> Unit,
) {
    SettingsPage("設定", onBack) {
        SettingsCategory.entries.forEach { category ->
            NavRow(title = category.title, summary = category.summary, onClick = { onOpenCategory(category) })
        }
    }
}

/** 1つのカテゴリの設定画面。 */
@Composable
fun SettingsCategoryScreen(
    category: SettingsCategory,
    onBack: () -> Unit,
    onOpenDownloads: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val update = viewModel::update

    SettingsPage(category.title, onBack) {
        when (category) {
            SettingsCategory.APPEARANCE -> AppearanceSection(settings, update)
            SettingsCategory.NAVIGATION -> NavigationSection(settings, update)
            SettingsCategory.BROWSE -> BrowseSection(settings, update)
            SettingsCategory.SEARCH -> SearchSection(settings, update)
            SettingsCategory.PRIVACY -> PrivacySection(settings, update)
            SettingsCategory.DOWNLOAD -> DownloadSection(settings, update, onOpenDownloads)
            SettingsCategory.LINK -> LinkSection()
            SettingsCategory.ACCOUNT -> AccountSection(viewModel)
        }
    }
}

@Composable
private fun AccountSection(viewModel: SettingsViewModel) {
    var confirmLogout by remember { mutableStateOf(false) }
    var showAccounts by remember { mutableStateOf(false) }
    var switching by remember { mutableStateOf(false) }
    var accountError by remember { mutableStateOf<String?>(null) }
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val currentUserId by viewModel.currentUserId.collectAsStateWithLifecycle()

    SettingsSection("アカウント") {
        NavRow("アカウントの切り替え", onClick = { accountError = null; showAccounts = true })
        NavRow("ログアウト", onClick = { confirmLogout = true })
    }

    if (showAccounts) {
        AccountSwitchDialog(
            accounts = accounts,
            currentUserId = currentUserId,
            busy = switching,
            error = accountError,
            onSwitch = { id ->
                switching = true
                accountError = null
                viewModel.switchTo(id) { error ->
                    switching = false
                    if (error == null) showAccounts = false else accountError = error
                }
            },
            onAdd = {
                showAccounts = false
                viewModel.addAccount()
            },
            onDismiss = { showAccounts = false },
        )
    }

    if (confirmLogout) {
        ConfirmDialog(
            title = "ログアウト",
            message = "ログアウトしますか?",
            confirmLabel = "ログアウト",
            onConfirm = {
                confirmLogout = false
                viewModel.logout()
            },
            onDismiss = { confirmLogout = false },
        )
    }
}

@Composable
private fun AppearanceSection(settings: AppSettings, update: ((AppSettings) -> AppSettings) -> Unit) {
    val wallpaperSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    SettingsSection("外観") {
        SwitchRow(
            title = "壁紙の色を使う",
            summary = if (wallpaperSupported) {
                "ボタンや選択中の色だけが、端末の壁紙の色になります"
            } else {
                "Android 12以降で使えます"
            },
            checked = settings.useWallpaperColor && wallpaperSupported,
            enabled = wallpaperSupported,
            onCheckedChange = { v -> update { it.copy(useWallpaperColor = v) } },
        )
        ChoiceRow(
            title = "ダークモード",
            options = DarkMode.entries,
            selected = settings.darkMode,
            label = { it.label },
            pillIcon = {
                when (it) {
                    DarkMode.SYSTEM -> Icons.Filled.BrightnessAuto
                    DarkMode.LIGHT -> Icons.Filled.LightMode
                    DarkMode.DARK -> Icons.Filled.DarkModeIcon
                }
            },
            onSelect = { v -> update { it.copy(darkMode = v) } },
        )
        ChoiceRow(
            title = "ダークモード時の背景色",
            options = DarkBackground.entries,
            selected = settings.darkBackground,
            label = { it.label },
            leading = {
                Box(
                    Modifier
                        .size(width = 44.dp, height = 28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (it == DarkBackground.BLACK) Color(0xFF000000) else Color(0xFF4A4A4A)),
                )
            },
            onSelect = { v -> update { it.copy(darkBackground = v) } },
        )
        ChoiceRow(
            title = "作品画面のタイトルの文字サイズ",
            options = TitleSize.entries,
            selected = settings.titleSize,
            label = { it.label },
            illustration = { v, c -> TitleSizeIllustration(v, c) },
            onSelect = { v -> update { it.copy(titleSize = v) } },
        )
    }
}

@Composable
private fun NavigationSection(settings: AppSettings, update: ((AppSettings) -> AppSettings) -> Unit) {
    val shown = settings.navTabs
    val hidden = NavTab.entries.filter { it !in shown }
    SettingsSection("見た目") {
        SwitchRow(
            title = "ナビゲーションバーをLiquid Glass仕様にする",
            summary = "背景を透かしてぼかすガラス風のバー。屈折の表現はAndroid 13以降のみ(それ以前はぼかしだけ)",
            checked = settings.liquidGlassNav,
            onCheckedChange = { v -> update { it.copy(liquidGlassNav = v) } },
        )
        if (settings.liquidGlassNav) {
            SliderRow(
                title = "バーのガラスの濃さ",
                value = settings.glassOpacity,
                range = 0..60,
                onValueChangeFinished = { v -> update { it.copy(glassOpacity = v) } },
            )
        }
    }
    SettingsSection("表示する項目") {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                text = "ホーム・検索の右に、上から順に並びます。チェックを外すと、バーに出ません。矢印で並べ替えできます",
                style = MaterialTheme.typography.bodySmall,
                color = Xivpin.colors.subText,
            )
        }
        shown.forEachIndexed { index, tab ->
            NavTabRow(
                label = tab.label,
                checked = true,
                onToggle = { update { s -> s.copy(navTabs = s.navTabs - tab) } },
                onUp = if (index > 0) {
                    { update { s -> s.copy(navTabs = s.navTabs.moved(index, index - 1)) } }
                } else {
                    null
                },
                onDown = if (index < shown.lastIndex) {
                    { update { s -> s.copy(navTabs = s.navTabs.moved(index, index + 1)) } }
                } else {
                    null
                },
            )
        }
        hidden.forEach { tab ->
            NavTabRow(
                label = tab.label,
                checked = false,
                onToggle = { update { s -> s.copy(navTabs = s.navTabs + tab) } },
                onUp = null,
                onDown = null,
            )
        }
    }
}

@Composable
private fun NavTabRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
    onUp: (() -> Unit)?,
    onDown: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (checked) {
            IconButton(onClick = { onUp?.invoke() }, enabled = onUp != null) {
                Icon(Icons.Filled.ArrowUpward, contentDescription = "上へ")
            }
            IconButton(onClick = { onDown?.invoke() }, enabled = onDown != null) {
                Icon(Icons.Filled.ArrowDownward, contentDescription = "下へ")
            }
        }
    }
}

@Composable
private fun LinkSection() {
    val context = LocalContext.current
    SettingsSection("リンク") {
        NavRow(
            title = "デフォルトでリンクを開く",
            summary = "pixiv.net のリンクをこのアプリで開けるようにします。端末の設定画面で許可してください",
            onClick = { openLinkSettings(context) },
        )
    }
}

/** 端末の「デフォルトで開く」設定画面へ。Android 12未満では、アプリ情報の画面を開く。 */
private fun openLinkSettings(context: android.content.Context) {
    val packageUri = Uri.parse("package:${context.packageName}")
    val primary = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, packageUri)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
    }
    try {
        context.startActivity(primary.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        // 機種によっては前者の画面が無いので、アプリ情報に切り替える
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}

@Composable
private fun BrowseSection(settings: AppSettings, update: ((AppSettings) -> AppSettings) -> Unit) {
    SettingsSection("閲覧設定") {
        ChoiceRow(
            title = "作品の列数",
            options = GridColumnOptions.all,
            selected = settings.gridColumns,
            label = GridColumnOptions::label,
            onSelect = { v -> update { it.copy(gridColumns = v) } },
            illustration = { v, c -> GridIllustration(v, c) },
        )
        ChoiceRow(
            title = "イラスト検索結果のレイアウト",
            options = GridColumnOptions.all,
            selected = settings.searchGridColumns,
            label = GridColumnOptions::label,
            onSelect = { v -> update { it.copy(searchGridColumns = v) } },
            illustration = { v, c -> GridIllustration(v, c) },
        )
        ChoiceRow(
            title = "プレビュー画像の品質",
            summary = "閲覧画面の画像。全画面表示は、この設定に関係なく常にオリジナル画質です",
            options = PreviewQuality.entries,
            selected = settings.previewQuality,
            label = { it.label },
            onSelect = { v -> update { it.copy(previewQuality = v) } },
            illustration = { v, c -> QualityIllustration(v, c) },
        )
        ChoiceRow(
            title = "全画面時の複数枚表示方法",
            summary = "全画面表示で、複数枚の作品を並べる方向",
            options = ViewerMode.entries,
            selected = settings.viewerMode,
            label = { it.label },
            onSelect = { v -> update { it.copy(viewerMode = v) } },
            illustration = { v, c -> ViewerIllustration(v, c) },
        )
        SwitchRow(
            title = "閲覧画面を動的アニメーション背景にする",
            summary = DYNAMIC_NOTE,
            checked = settings.dynamicBackground,
            onCheckedChange = { v -> update { it.copy(dynamicBackground = v) } },
        )
        if (settings.dynamicBackground) {
            ChoiceRow(
                title = "表示パターン",
                options = DynamicPattern.entries,
                selected = settings.dynamicPattern,
                label = { it.label },
                onSelect = { v -> update { it.copy(dynamicPattern = v) } },
            )
            SliderRow(
                title = "色の濃さ",
                value = settings.dynamicStrength,
                range = 5..100,
                onValueChangeFinished = { v -> update { it.copy(dynamicStrength = v) } },
            )
            SliderRow(
                title = "速さ",
                value = settings.dynamicSpeed,
                range = 20..300,
                onValueChangeFinished = { v -> update { it.copy(dynamicSpeed = v) } },
            )
            SwitchRow(
                title = "文字に影をつける",
                checked = settings.dynamicTextShadow,
                onCheckedChange = { v -> update { it.copy(dynamicTextShadow = v) } },
            )
            SwitchRow(
                title = "文字の色を自動調整する",
                checked = settings.dynamicAutoTextColor,
                onCheckedChange = { v -> update { it.copy(dynamicAutoTextColor = v) } },
            )
        }
        ChoiceRow(
            title = "複数枚の作品の表示方法",
            summary = "「ボトムシート」は、画像を画面いっぱいに並べ、題名以降を下から引き出して見ます。「通常」は、ひとつの縦スクロールに並べます",
            options = MultiPageLayout.entries,
            selected = settings.multiPageLayout,
            label = { it.label },
            onSelect = { v -> update { it.copy(multiPageLayout = v) } },
        )
        ChoiceRow(
            title = "閉じるときのアニメーション",
            summary = "「跳ねる」は、作品を閉じて戻ったとき、カードが少し行き過ぎてから元の位置に戻ります。アニメーションの種類とは関係なく働きます",
            options = CloseAnimation.entries,
            selected = settings.closeAnimation,
            label = { it.label },
            onSelect = { v -> update { it.copy(closeAnimation = v) } },
        )
        SwitchRow(
            title = "スタッガーアニメーションを使う",
            summary = "一覧の作品が、順番に出てくる動き",
            checked = settings.staggerEnabled,
            onCheckedChange = { v -> update { it.copy(staggerEnabled = v) } },
        )
        if (settings.staggerEnabled) {
            ChoiceRow(
                title = "アニメーションの種類",
                options = StaggerType.entries,
                selected = settings.staggerType,
                label = { it.label },
                onSelect = { v -> update { it.copy(staggerType = v) } },
            )
            ChoiceRow(
                title = "アニメーションの開始位置",
                options = StaggerFrom.entries,
                selected = settings.staggerFrom,
                label = { it.label },
                onSelect = { v -> update { it.copy(staggerFrom = v) } },
            )
        }
    }
}

@Composable
private fun SearchSection(settings: AppSettings, update: ((AppSettings) -> AppSettings) -> Unit) {
    SettingsSection("検索設定") {
        ChoiceRow(
            title = "デフォルトの検索対象",
            options = SearchTarget.entries,
            selected = settings.searchTarget,
            label = { it.label },
            onSelect = { v -> update { it.copy(searchTarget = v) } },
            pillIcon = { if (it == SearchTarget.TITLE_CAPTION) Icons.Filled.Description else Icons.Filled.Sell },
        )
        ChoiceRow(
            title = "デフォルトの検索順",
            options = SearchSort.entries,
            selected = settings.searchSort,
            label = { it.label },
            onSelect = { v -> update { it.copy(searchSort = v) } },
        )
        ChoiceRow(
            title = "検索結果の表示",
            options = SearchPaging.entries,
            selected = settings.searchPaging,
            label = { it.label },
            illustration = { v, c -> SearchPagingIllustration(v, c) },
            onSelect = { v -> update { it.copy(searchPaging = v) } },
        )
        ChoiceRow(
            title = "1ページの表示件数",
            summary = "検索結果を「ページ送り」にしたときの、1ページに出す作品の数",
            options = com.sandolpin.xivpin.core.datastore.SearchPageSizes,
            selected = settings.searchPageSize,
            label = { "${it}件" },
            onSelect = { v -> update { it.copy(searchPageSize = v) } },
        )
        SwitchRow(
            title = "検索結果でR-18を表示",
            checked = settings.searchShowR18,
            onCheckedChange = { v -> update { it.copy(searchShowR18 = v) } },
        )
        SwitchRow(
            title = "検索結果でR-18Gを表示",
            checked = settings.searchShowR18G,
            onCheckedChange = { v -> update { it.copy(searchShowR18G = v) } },
        )
        SwitchRow(
            title = "AI生成の絵を表示",
            summary = "ホーム・新着・閲覧画面など、すべての一覧に効きます",
            checked = settings.showAi,
            onCheckedChange = { v -> update { it.copy(showAi = v) } },
        )
    }
}

@Composable
private fun PrivacySection(settings: AppSettings, update: ((AppSettings) -> AppSettings) -> Unit) {
    SettingsSection("プライバシー設定") {
        SwitchRow(
            title = "R-18を表示",
            summary = "ホーム・新着・ユーザー詳細などの一覧に効きます",
            checked = settings.showR18,
            onCheckedChange = { v -> update { it.copy(showR18 = v) } },
        )
        SwitchRow(
            title = "R-18Gを表示",
            summary = "グロテスクな表現を含む作品。通常はオフのままにしておくことをおすすめします",
            checked = settings.showR18G,
            onCheckedChange = { v -> update { it.copy(showR18G = v) } },
        )
        ChoiceRow(
            title = "非表示作品の表示",
            summary = "R-18・R-18Gを表示しない設定のとき、その作品を一覧でどう見せるか",
            options = HiddenWorkDisplay.entries,
            selected = settings.hiddenWorkDisplay,
            label = { it.label },
            leading = {
                when (it) {
                    HiddenWorkDisplay.HIDE -> Icon(Icons.Filled.VisibilityOff, null, tint = Xivpin.colors.onBackground, modifier = Modifier.size(28.dp))
                    HiddenWorkDisplay.FILL -> Box(Modifier.size(32.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF8E8E8E)))
                    HiddenWorkDisplay.BLUR -> Box(
                        Modifier.size(32.dp).clip(RoundedCornerShape(6.dp)).background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFFFF59D), Color(0xFFFFD54F))),
                        ),
                    )
                }
            },
            onSelect = { v -> update { it.copy(hiddenWorkDisplay = v) } },
        )
        SwitchRow(
            title = "ブックマーク時に非公開にする",
            summary = "ハートを押したとき、非公開ブックマークとして保存します",
            checked = settings.privateBookmark,
            onCheckedChange = { v -> update { it.copy(privateBookmark = v) } },
        )
        SwitchRow(
            title = "非公開ブックマークの表示に認証を求める",
            summary = "非公開のブックマークを開くとき、生体認証か端末のPIN(画面ロック)を求めます。Android 10以前では、生体認証のみです",
            checked = settings.lockPrivateBookmarks,
            onCheckedChange = { v -> update { it.copy(lockPrivateBookmarks = v) } },
        )
    }
}

@Composable
private fun DownloadSection(
    settings: AppSettings,
    update: ((AppSettings) -> AppSettings) -> Unit,
    onOpenDownloads: () -> Unit,
) {
    val selected = settings.downloadName
    val unselected = DownloadNamePart.entries.filter { it !in selected }
    val example = selected.joinToString("_") { it.example } + ".png"

    SettingsSection("ダウンロード設定") {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("保存するファイル名", style = MaterialTheme.typography.bodyLarge)
            Text(
                text = "チェックした要素を、上から順に「_」でつなぎます。矢印で並べ替えできます",
                style = MaterialTheme.typography.bodySmall,
                color = Xivpin.colors.subText,
            )
            Text(
                text = "例: $example",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                text = "複数枚の作品は、末尾に _p0、_p1 … が付きます。保存先: Pictures/Xivpin",
                style = MaterialTheme.typography.bodySmall,
                color = Xivpin.colors.subText,
            )
        }
        NavRow(title = "ダウンロード管理", summary = "進行中・完了・失敗の一覧", onClick = onOpenDownloads)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            selected.forEachIndexed { index, part ->
                NamePartRow(
                    part = part,
                    checked = true,
                    // 最後の1つは外せない(ファイル名が空になるため)
                    canUncheck = selected.size > 1,
                    onToggle = { update { s -> s.copy(downloadName = s.downloadName - part) } },
                    onUp = if (index > 0) {
                        { update { s -> s.copy(downloadName = s.downloadName.moved(index, index - 1)) } }
                    } else {
                        null
                    },
                    onDown = if (index < selected.lastIndex) {
                        { update { s -> s.copy(downloadName = s.downloadName.moved(index, index + 1)) } }
                    } else {
                        null
                    },
                )
            }
            unselected.forEach { part ->
                NamePartRow(
                    part = part,
                    checked = false,
                    canUncheck = true,
                    onToggle = { update { s -> s.copy(downloadName = s.downloadName + part) } },
                    onUp = null,
                    onDown = null,
                )
            }
        }
    }
}

@Composable
private fun NamePartRow(
    part: DownloadNamePart,
    checked: Boolean,
    canUncheck: Boolean,
    onToggle: () -> Unit,
    onUp: (() -> Unit)?,
    onDown: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() }, enabled = !checked || canUncheck)
        Text(part.label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (checked) {
            IconButton(onClick = { onUp?.invoke() }, enabled = onUp != null) {
                Icon(Icons.Filled.ArrowUpward, contentDescription = "上へ")
            }
            IconButton(onClick = { onDown?.invoke() }, enabled = onDown != null) {
                Icon(Icons.Filled.ArrowDownward, contentDescription = "下へ")
            }
        }
    }
}

/** from の要素を to の位置へ動かした新しいリスト。 */
private fun <T> List<T>.moved(from: Int, to: Int): List<T> =
    toMutableList().apply { add(to, removeAt(from)) }

