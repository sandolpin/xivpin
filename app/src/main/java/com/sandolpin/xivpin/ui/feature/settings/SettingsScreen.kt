package com.sandolpin.xivpin.ui.feature.settings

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
import com.sandolpin.xivpin.core.datastore.DarkMode
import com.sandolpin.xivpin.core.datastore.DownloadNamePart
import com.sandolpin.xivpin.core.datastore.GridColumnOptions
import com.sandolpin.xivpin.core.datastore.PreviewQuality
import com.sandolpin.xivpin.core.datastore.ViewerMode
import com.sandolpin.xivpin.core.datastore.SearchPaging
import com.sandolpin.xivpin.core.datastore.SearchSort
import com.sandolpin.xivpin.core.datastore.SearchTarget
import com.sandolpin.xivpin.ui.components.floatingBarContentPadding
import com.sandolpin.xivpin.ui.theme.Xivpin

private const val SEARCH_NOTE = "検索機能ができてから使われます"
private const val DYNAMIC_NOTE = "作品の画像の色で、閲覧画面の背景をゆっくり動かします"

/**
 * 設定画面。項目はテキスト(xivpin設定.txt)の順。
 * 機能がまだ無い項目は、設定の保存と画面だけ用意し、補足にそう書いている。
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenApiTest: () -> Unit,
    onOpenSoon: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val update = viewModel::update
    var confirmLogout by remember { mutableStateOf(false) }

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
            Text("設定", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        AppearanceSection(settings, update)
        NetworkSection(onOpenApiTest)
        BrowseSection(settings, update)
        SearchSection(settings, update)
        PrivacySection(settings, update)
        DownloadSection(settings, update, onOpenDownloads)

        SettingsSection("アカウント") {
            DisabledRow("アカウントの切り替え", "準備中(複数アカウントの保存が必要なため、別の段階で作ります)")
            NavRow("ログアウト", onClick = { confirmLogout = true })
        }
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
            onSelect = { v -> update { it.copy(darkMode = v) } },
        )
        SwitchRow(
            title = "ナビゲーションバーをLiquid Glass仕様にする",
            summary = "背景を透かしてぼかすガラス風のバー。屈折の表現はAndroid 13以降のみ(それ以前はぼかしだけ)",
            checked = settings.liquidGlassNav,
            onCheckedChange = { v -> update { it.copy(liquidGlassNav = v) } },
        )
        if (settings.liquidGlassNav) {
            SliderRow(
                title = "バーのガラスの濃さ(0で透明、大きいほど背景色が濃くなる)",
                value = settings.glassOpacity,
                range = 0..60,
                onValueChangeFinished = { v -> update { it.copy(glassOpacity = v) } },
            )
        }
    }
}

@Composable
private fun NetworkSection(onOpenApiTest: () -> Unit) {
    val context = LocalContext.current
    SettingsSection("ネットワーク・リンク") {
        NavRow("APIテスト", onClick = onOpenApiTest, summary = "開発用の動作確認画面")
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
            options = GridColumnOptions.work,
            selected = settings.gridColumns,
            label = GridColumnOptions::label,
            onSelect = { v -> update { it.copy(gridColumns = v) } },
        )
        ChoiceRow(
            title = "イラスト検索結果のレイアウト",
            summary = "2・3列は正方形で表示。$SEARCH_NOTE",
            options = GridColumnOptions.search,
            selected = settings.searchGridColumns,
            label = GridColumnOptions::label,
            onSelect = { v -> update { it.copy(searchGridColumns = v) } },
        )
        ChoiceRow(
            title = "プレビュー画像の品質",
            summary = "閲覧画面の画像。全画面表示は、この設定に関係なく常にオリジナル画質です",
            options = PreviewQuality.entries,
            selected = settings.previewQuality,
            label = { it.label },
            onSelect = { v -> update { it.copy(previewQuality = v) } },
        )
        ChoiceRow(
            title = "全画面時の複数枚表示方法",
            summary = "全画面表示で、複数枚の作品を並べる方向",
            options = ViewerMode.entries,
            selected = settings.viewerMode,
            label = { it.label },
            onSelect = { v -> update { it.copy(viewerMode = v) } },
        )
        SwitchRow(
            title = "閲覧画面を動的アニメーション背景にする",
            summary = DYNAMIC_NOTE,
            checked = settings.dynamicBackground,
            onCheckedChange = { v -> update { it.copy(dynamicBackground = v) } },
        )
        if (settings.dynamicBackground) {
            SliderRow(
                title = "強さ",
                value = settings.dynamicStrength,
                range = 5..100,
                onValueChangeFinished = { v -> update { it.copy(dynamicStrength = v) } },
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
    }
}

@Composable
private fun SearchSection(settings: AppSettings, update: ((AppSettings) -> AppSettings) -> Unit) {
    SettingsSection("検索設定") {
        ChoiceRow(
            title = "デフォルトの検索対象",
            summary = SEARCH_NOTE,
            options = SearchTarget.entries,
            selected = settings.searchTarget,
            label = { it.label },
            onSelect = { v -> update { it.copy(searchTarget = v) } },
        )
        ChoiceRow(
            title = "デフォルトの検索順",
            summary = SEARCH_NOTE,
            options = SearchSort.entries,
            selected = settings.searchSort,
            label = { it.label },
            onSelect = { v -> update { it.copy(searchSort = v) } },
        )
        ChoiceRow(
            title = "検索結果の表示",
            summary = SEARCH_NOTE,
            options = SearchPaging.entries,
            selected = settings.searchPaging,
            label = { it.label },
            onSelect = { v -> update { it.copy(searchPaging = v) } },
        )
        SwitchRow(
            title = "検索結果でR-18を表示",
            summary = SEARCH_NOTE,
            checked = settings.searchShowR18,
            onCheckedChange = { v -> update { it.copy(searchShowR18 = v) } },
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
            title = "ブックマーク時に非公開にする",
            summary = "ハートを押したとき、非公開ブックマークとして保存します",
            checked = settings.privateBookmark,
            onCheckedChange = { v -> update { it.copy(privateBookmark = v) } },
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
